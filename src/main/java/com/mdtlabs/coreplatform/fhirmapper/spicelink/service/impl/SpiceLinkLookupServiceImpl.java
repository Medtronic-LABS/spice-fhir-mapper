package com.mdtlabs.coreplatform.fhirmapper.spicelink.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpiceOrganizationLookupDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpiceOrganizationLookupRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpicePatientLookupDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpicePatientLookupRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.UserContextAsync;
import com.mdtlabs.coreplatform.fhirmapper.spicelink.service.SpiceLinkLookupService;

/**
 * <p>
 * Looks a district's SPICE patients up the same way as the member lookup by national id: a RelatedPerson search on the
 * {@code base-entity-id} identifier with the linking Patients included, in chunks of
 * {@link Constants#SPICE_LINK_LOOKUP_BATCH_SIZE} that run a few at a time. Unlike that lookup it keeps every Patient per id
 * (two Patients for one SPICE patient is a multiple match, not the first one) and it is scoped to the requested district,
 * not to the caller's.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Service
public class SpiceLinkLookupServiceImpl implements SpiceLinkLookupService {

    private static final int ERROR_DISTRICT_REQUIRED = 20401;
    private static final int ERROR_TOO_MANY_IDENTIFIERS = 1038;

    private final RestApiUtil restApiUtil;
    private final int maxConcurrentChunks;

    public SpiceLinkLookupServiceImpl(RestApiUtil restApiUtil,
            @Value("${app.spice-link-lookup-max-concurrent-chunks:4}") int maxConcurrentChunks) {
        this.restApiUtil = restApiUtil;
        this.maxConcurrentChunks = Math.max(1, maxConcurrentChunks);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SpicePatientLookupDTO patientsByBaseEntityId(SpicePatientLookupRequestDTO request) {
        if (Objects.isNull(request) || StringUtils.isBlank(request.getDistrictCode())) {
            throw new BadRequestException(ERROR_DISTRICT_REQUIRED);
        }
        String districtCode = request.getDistrictCode().trim();
        List<String> ids = normalized(request.getBaseEntityIds());
        Map<String, Set<String>> patients = new ConcurrentHashMap<>();
        Map<String, Set<String>> nationalIds = new ConcurrentHashMap<>();
        inParallel(chunks(ids), chunk -> mergePatients(chunk, districtCode, patients, nationalIds));
        return new SpicePatientLookupDTO(new HashMap<>(patients), new HashMap<>(nationalIds));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SpiceOrganizationLookupDTO liveOrganizations(SpiceOrganizationLookupRequestDTO request) {
        List<String> ids = normalized(Objects.isNull(request) ? null : request.getOrganizationIds());
        Set<String> live = ConcurrentHashMap.newKeySet();
        // A few chunks at a time, not one after another: a 1000-id request is 10 searches in 3 rounds, within the caller's timeout.
        inParallel(chunks(ids, Constants.SPICE_LINK_ORGANIZATION_BATCH_SIZE), chunk -> mergeLiveOrganizations(chunk, live));
        return new SpiceOrganizationLookupDTO(new HashSet<>(live));
    }

    private void mergeLiveOrganizations(List<String> chunk, Set<String> live) {
        String url = String.format(Constants.SPICE_LINK_LIVE_ORGANIZATIONS, String.join(Constants.COMMA, chunk),
                Constants.SPICE_LINK_LOOKUP_PAGE_SIZE);
        // Intentionally cross-district: an Organization id is unique on the server, and a facility's Organization is not
        // guaranteed to be stored in its district's partition. An _id-only search (at most the organization batch of ids,
        // resolved by id, not a scan), so it is not the all-partition search pattern of UHIS-3039. The page is larger than
        // the batch, so one page is the whole answer.
        Bundle bundle = restApiUtil.getBatchRequest(url);
        if (Objects.nonNull(bundle)) {
            bundle.getEntry().stream()
                    .filter(entry -> entry.getResource() instanceof Organization)
                    .map(entry -> entry.getResource().getIdElement().getIdPart())
                    .filter(StringUtils::isNotBlank)
                    .forEach(live::add);
        }
    }

    private void mergePatients(List<String> chunk, String districtCode, Map<String, Set<String>> patients,
            Map<String, Set<String>> nationalIds) {
        String tokens = chunk.stream()
                .map(id -> FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL + Constants.VERTICAL_BAR + id)
                .collect(Collectors.joining(Constants.COMMA));
        String url = String.format(Constants.SPICE_LINK_MEMBERS_BY_BASE_ENTITY_IDS, tokens, Constants.SPICE_LINK_LOOKUP_PAGE_SIZE);
        Bundle bundle = restApiUtil.getAllPages(url, districtCode);
        if (Objects.isNull(bundle)) {
            return;
        }
        Map<String, Set<String>> idsByMember = idsByMember(bundle, new HashSet<>(chunk));
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (entry.getResource() instanceof Patient patient) {
                mergePatient(patient, idsByMember, patients, nationalIds);
            }
        }
    }

    /** The requested base-entity-ids each RelatedPerson of the bundle carries, by member id. */
    private static Map<String, Set<String>> idsByMember(Bundle bundle, Set<String> requested) {
        Map<String, Set<String>> idsByMember = new HashMap<>();
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (entry.getResource() instanceof RelatedPerson member) {
                Set<String> carried = values(member.getIdentifier(), FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL);
                carried.retainAll(requested);
                if (!carried.isEmpty()) {
                    idsByMember.computeIfAbsent(member.getIdElement().getIdPart(), key -> new HashSet<>()).addAll(carried);
                }
            }
        }
        return idsByMember;
    }

    /** Records the patient against every requested id its linked members carry, and its national ids when it matched. */
    private static void mergePatient(Patient patient, Map<String, Set<String>> idsByMember, Map<String, Set<String>> patients,
            Map<String, Set<String>> nationalIds) {
        String patientId = patient.getIdElement().getIdPart();
        Set<String> matchedIds = linkedIds(patient, idsByMember);
        matchedIds.forEach(id -> patients.computeIfAbsent(id, key -> ConcurrentHashMap.newKeySet()).add(patientId));
        Set<String> national = values(patient.getIdentifier(), FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID);
        if (!matchedIds.isEmpty() && !national.isEmpty()) {
            nationalIds.computeIfAbsent(patientId, key -> ConcurrentHashMap.newKeySet()).addAll(national);
        }
    }

    /** The requested ids carried by the RelatedPersons the patient links to. */
    private static Set<String> linkedIds(Patient patient, Map<String, Set<String>> idsByMember) {
        Set<String> ids = new HashSet<>();
        for (Patient.PatientLinkComponent link : patient.getLink()) {
            if (link.hasOther() && ResourceType.RelatedPerson.name().equals(link.getOther().getReferenceElement().getResourceType())) {
                ids.addAll(idsByMember.getOrDefault(link.getOther().getReferenceElement().getIdPart(), Set.of()));
            }
        }
        return ids;
    }

    /** Runs the chunks {@code maxConcurrentChunks} at a time with the caller's user context; a failure fails the lookup. */
    private void inParallel(List<List<String>> chunks, Consumer<List<String>> work) {
        for (int start = 0; start < chunks.size(); start += maxConcurrentChunks) {
            List<CompletableFuture<Void>> batch = chunks.subList(start, Math.min(start + maxConcurrentChunks, chunks.size()))
                    .stream()
                    .map(chunk -> UserContextAsync.<Void>supplyAsync(() -> {
                        work.accept(chunk);
                        return null;
                    }))
                    .toList();
            try {
                CompletableFuture.allOf(batch.toArray(new CompletableFuture[0])).join();
            } catch (CompletionException e) {
                Throwable cause = Objects.nonNull(e.getCause()) ? e.getCause() : e;
                if (cause instanceof RuntimeException runtime) {
                    throw runtime;
                }
                throw e;
            }
        }
    }

    private static List<String> normalized(List<String> ids) {
        if (Objects.isNull(ids)) {
            return List.of();
        }
        List<String> distinct = ids.stream().filter(StringUtils::isNotBlank).map(String::trim).distinct().toList();
        if (distinct.size() > Constants.SPICE_LINK_LOOKUP_MAX_REQUEST_SIZE) {
            throw new BadRequestException(ERROR_TOO_MANY_IDENTIFIERS, String.valueOf(distinct.size()),
                    String.valueOf(Constants.SPICE_LINK_LOOKUP_MAX_REQUEST_SIZE));
        }
        return distinct;
    }

    private static List<List<String>> chunks(List<String> ids) {
        return chunks(ids, Constants.SPICE_LINK_LOOKUP_BATCH_SIZE);
    }

    private static List<List<String>> chunks(List<String> ids, int size) {
        List<List<String>> chunks = new ArrayList<>();
        for (int from = 0; from < ids.size(); from += size) {
            chunks.add(ids.subList(from, Math.min(from + size, ids.size())));
        }
        return chunks;
    }

    private static Set<String> values(List<Identifier> identifiers, String system) {
        Set<String> values = new HashSet<>();
        for (Identifier identifier : identifiers) {
            if (system.equals(identifier.getSystem()) && StringUtils.isNotBlank(identifier.getValue())) {
                values.add(identifier.getValue().trim());
            }
        }
        return values;
    }
}
