package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.Objects;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Provenance;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.ServicesException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirPartitionConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;

import lombok.RequiredArgsConstructor;

/**
 * <p>
 * Single seam every FHIR-server write bundle is POSTed through. Centralizes the base-URL lookup
 * (previously duplicated across ~24 call sites, each holding its own copy of
 * {@code app.fhir-server-url}) and, once {@code app.fhir-partition-mode-enabled} is on, routes
 * each bundle to its HAPI DB Partition Mode tenant: the shared {@code DEFAULT} partition for
 * master-data resources, or the writing facility's district for clinical resources
 * (UHIS-1882/UHIS-1883).
 * </p>
 * <p>
 * Every role works within exactly one district, so the district partition is resolved from the
 * acting user's own ambient {@link UserContextDTO#getDistrictCode()} (server-resolved once at
 * login from the user's own villages/health-facilities - see auth-service's
 * {@code AuthenticationSuccess.resolveDistrictCode}) whenever that's available, in preference to
 * the bundle's own embedded {@link Provenance} organization reference (added by
 * {@link FhirUtils#setBundle}/{@code setCreatedBy}) - the latter is client-supplied in the
 * request JSON in nearly every flow and so is no longer trusted as the primary source once a
 * server-side ambient value exists. The organization-based resolution remains as a fallback for
 * the one case with no ambient context: the RabbitMQ async offline-sync consumer runs as the
 * shared JOB_USER account. {@code JobUserDistrictOverrideFilter} normalizes JOB_USER's district
 * before any of this class's methods run - overriding it to the real target user's own district
 * when known (via {@code X-Spice-User-Id}), or explicitly clearing it otherwise - so this class
 * itself stays agnostic of JOB_USER, and the organization-based fallback below only actually
 * engages for genuinely-unresolved cases, exactly as it already did before JOB_USER existed as a
 * caller at all.
 * </p>
 */
@Component
@RequiredArgsConstructor
public class FhirBundlePoster {

    private final RestApiUtil restApiUtil;

    private final FhirUtils fhirUtils;

    private final DistrictPartitionResolver districtPartitionResolver;

    @Value("${app.fhir-partition-mode-enabled:false}")
    private boolean partitionModeEnabled;

    public ResponseEntity<FhirResponseDTO> post(Bundle bundle) {
        String baseUrl = partitionModeEnabled ? partitionedBaseUrl(bundle) : fhirUtils.getFhirBaseUrl();
        return restApiUtil.postBatchRequest(baseUrl, restApiUtil.constructRequestEntity(bundle));
    }

    /**
     * Resolves the district partition a just-posted clinical bundle landed in, for a follow-up
     * read against the same tenant (e.g. cql-service's post-write CQL evaluation) to target that
     * district directly instead of falling back to cross-partition search. Returns {@code null}
     * when partition mode is off, so callers can pass it straight through to a read side that
     * already treats a missing district as "use the unscoped default".
     */
    public String resolveDistrictCode(Bundle bundle) {
        if (!partitionModeEnabled) {
            return null;
        }
        String ambientDistrictCode = ambientDistrictCode();
        return StringUtil.isNotBlank(ambientDistrictCode) ? ambientDistrictCode : resolveDistrictCode(getOrganizationId(bundle));
    }

    /**
     * Same resolution the write path applies, exposed directly for read call sites that already
     * hold an organization id in scope (e.g. a {@code ProvenanceDTO} on the same request a
     * nearby write also uses) - see {@code RestApiUtil.getBatchRequest(String, String)}. Returns
     * {@code null} when partition mode is off or {@code organizationId} is unavailable, so
     * callers can pass the result straight through to a read side that already treats a missing
     * district as "use the unscoped default".
     */
    public String resolveDistrictCode(String organizationId) {
        if (!partitionModeEnabled) {
            return null;
        }
        String ambientDistrictCode = ambientDistrictCode();
        if (StringUtil.isNotBlank(ambientDistrictCode)) {
            return ambientDistrictCode;
        }
        return Objects.isNull(organizationId) ? null : districtPartitionResolver.resolveDistrictCode(organizationId);
    }

    /**
     * The acting user's own district, resolved once at login (see the class javadoc) - {@code null}
     * when there is none. For JOB_USER, {@code JobUserDistrictOverrideFilter} has already
     * normalized this value before this method ever runs (see the class javadoc), so this method
     * itself doesn't need to know anything about JOB_USER - it just trusts whatever is on the
     * context by the time it runs.
     */
    private String ambientDistrictCode() {
        UserContextDTO userDto = UserContextHolder.getUserDto();
        return Objects.nonNull(userDto) ? userDto.getDistrictCode() : null;
    }

    private String partitionedBaseUrl(Bundle bundle) {
        boolean hasMasterData = false;
        boolean hasClinical = false;
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            Resource resource = entry.getResource();
            if (Objects.isNull(resource) || resource.getResourceType() == ResourceType.Provenance) {
                continue; // request metadata, not primary data - excluded from classification
            }
            if (FhirPartitionConstants.MASTER_DATA_RESOURCE_TYPES.contains(resource.getResourceType().toString())) {
                hasMasterData = true;
            } else {
                hasClinical = true;
            }
        }
        if (hasMasterData && hasClinical) {
            throw new ServicesException(1006,
                    "FHIR bundle mixes master-data and clinical resource types; it cannot be assigned a single partition - split into separate bundles before posting");
        }
        if (hasClinical) {
            String ambientDistrictCode = ambientDistrictCode();
            String districtCode = StringUtil.isNotBlank(ambientDistrictCode)
                    ? ambientDistrictCode
                    : districtPartitionResolver.resolveDistrictCode(getOrganizationId(bundle));
            return StringUtil.concatString(baseUrlWithoutTrailingSlash(), Constants.FORWARD_SLASH, districtCode);
        }
        return StringUtil.concatString(baseUrlWithoutTrailingSlash(), Constants.FORWARD_SLASH, FhirPartitionConstants.DEFAULT_PARTITION);
    }

    /**
     * {@code app.fhir-server-url} (e.g. {@code http://fhirserver:8091/fhir/}) conventionally
     * carries a trailing slash - the rest of the codebase relies on that to concatenate resource
     * paths directly (see {@code RestApiUtil}). Strip it here so the tenant segment gets exactly
     * one separator regardless of whether the configured value happens to have one.
     */
    private String baseUrlWithoutTrailingSlash() {
        String base = fhirUtils.getFhirBaseUrl();
        return base.endsWith(Constants.FORWARD_SLASH) ? base.substring(0, base.length() - 1) : base;
    }

    private String getOrganizationId(Bundle bundle) {
        return bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Provenance.class::isInstance)
                .map(Provenance.class::cast)
                .filter(provenance -> !provenance.getAgent().isEmpty())
                .map(provenance -> provenance.getAgent().getFirst().getOnBehalfOf())
                .filter(Objects::nonNull)
                .map(Reference::getReference)
                .map(fhirUtils::getIdFromReference)
                .filter(Objects::nonNull)
                .findFirst()
                .orElseThrow(() -> new ServicesException(1006,
                        "Clinical FHIR write has no Provenance/organization to resolve a district partition from"));
    }
}
