package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.Objects;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Provenance;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.exception.ServicesException;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirPartitionConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;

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
 * The organization id used to resolve the district is read off the bundle's own
 * {@link Provenance} entry (added by {@link FhirUtils#setBundle}/{@code setCreatedBy}), not
 * passed in by callers - every existing write call site already stamps Provenance, so callers
 * only need to swap their {@code restApiUtil.postBatchRequest(...)} call for
 * {@code fhirBundlePoster.post(bundle)}.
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
        return post(bundle, null);
    }

    /**
     * Same as {@link #post(Bundle)}, but {@code districtCodeOverride} - when non-blank - is used
     * directly as the write's target partition instead of resolving it from the acting facility.
     * For a Field Organizer whose health facility sits in one district but who is registering a
     * record for a village in another, the facility-based resolution alone would write into the
     * wrong partition; the caller resolves the correct district from the record's own village
     * (e.g. {@code ProvenanceDTO.districtCode}, populated by the client - see UHIS-2073/UHIS-2075)
     * and passes it here. This value is never persisted anywhere in the FHIR resource/bundle
     * itself - it only ever affects which partition URL this specific write is POSTed to.
     */
    public ResponseEntity<FhirResponseDTO> post(Bundle bundle, String districtCodeOverride) {
        String baseUrl = partitionModeEnabled ? partitionedBaseUrl(bundle, districtCodeOverride) : fhirUtils.getFhirBaseUrl();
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
        return resolveDistrictCode(getOrganizationId(bundle));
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
        if (!partitionModeEnabled || Objects.isNull(organizationId)) {
            return null;
        }
        return districtPartitionResolver.resolveDistrictCode(organizationId);
    }

    /**
     * Same resolution {@link #post(Bundle, String)} applies, exposed for a read that needs to
     * stay consistent with a create it's immediately following (e.g. reading back a household
     * right after creating it) - prefers {@code provenance.districtCode} when present, otherwise
     * falls back to the organizationId-derived facility district exactly as {@link
     * #resolveDistrictCode(String)} does. Returns {@code null} when partition mode is off.
     */
    public String resolveDistrictCode(ProvenanceDTO provenance) {
        if (!partitionModeEnabled) {
            return null;
        }
        if (StringUtils.isNotBlank(provenance.getDistrictCode())) {
            return provenance.getDistrictCode();
        }
        return resolveDistrictCode(provenance.getOrganizationId());
    }

    private String partitionedBaseUrl(Bundle bundle, String districtCodeOverride) {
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
            String districtCode = StringUtils.isNotBlank(districtCodeOverride)
                    ? districtCodeOverride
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
