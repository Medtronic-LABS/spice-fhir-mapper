package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.Resource;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ServicesException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Finds the FHIR partition (district) a patient really lives in, for a TeleCounsellor write.
 * <p>
 * A TeleCounsellor has no ambient district and reads through {@code _ALL}, but a write must go to the
 * patient's own partition (HAPI-0960 otherwise). Candidates, in order, each <b>verified</b> by a read of the
 * patient in that partition and restricted to the TC's assigned districts:
 * </p>
 * <ol>
 *   <li>the district already pinned by the {@code X-Upazila-Id} header (if sent),</li>
 *   <li>the patient's village-id, then union-id identifier -&gt; {@code Village.districtId},</li>
 *   <li>{@code Patient.managingOrganization} (the registering facility) -&gt; its district,</li>
 *   <li>last resort: probe every assigned district.</li>
 * </ol>
 * Verified results are cached per patient (positive only). Never falls back to the TC's default facility
 * district. Infrastructure failures (timeout, 5xx) propagate and are never read as "not in this partition".
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PatientPartitionResolver {

    public static final int PATIENT_PARTITION_NOT_FOUND_CODE = 20505;
    public static final int PATIENT_PARTITION_AMBIGUOUS_CODE = 20506;

    /** {@code patientId} is the business identifier (patient-id system), not the FHIR resource id. */
    private static final String PATIENT_BY_ID = String.format(Constants.GET_PATIENT_BY_ID,
            FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, "%s");
    private static final String PATIENT_BY_MEMBER = "Patient?link=RelatedPerson/%s";
    private static final String RELATED_PERSON_BY_ID = "RelatedPerson?_id=%s";

    private final DistrictPartitionResolver districtPartitionResolver;

    private final RestApiUtil restApiUtil;

    /**
     * Pins {@code UserContextDTO.districtCode} to the patient's verified partition for a TeleCounsellor
     * request; a no-op for every other user. After this, {@code FhirBundlePoster} reads and writes in that
     * partition.
     *
     * @param memberId  RelatedPerson id (may be blank when only the patient id is known)
     * @param patientId Patient id (may be blank for a member without a Patient resource)
     * @throws BadRequestException if the patient is in none, or more than one, assigned partition
     */
    public void scopeTelecounselorToPatientPartition(String memberId, String patientId) {
        if (!districtPartitionResolver.isTelecounselor()) {
            return;
        }
        String patientKey = StringUtils.isNotBlank(memberId) ? memberId : patientId;
        if (StringUtils.isBlank(patientKey)) {
            return;
        }
        UserContextDTO userDto = UserContextHolder.getUserDto();
        String hintedDistrict = userDto.getDistrictCode();
        // Never leave a partition pinned that was not verified for this patient.
        userDto.setDistrictCode(null);
        Set<String> assigned = districtPartitionResolver.findAssignedDistrictCodes();
        // The member id is a real FHIR resource id, so prefer it; patientId is only a business identifier.
        String verifyUrl = StringUtils.isNotBlank(memberId)
                ? String.format(RELATED_PERSON_BY_ID, memberId)
                : String.format(PATIENT_BY_ID, patientId);

        if (resolveFromCache(userDto, patientKey, verifyUrl, assigned)) {
            return;
        }
        Set<String> tried = new LinkedHashSet<>();
        if (StringUtils.isNotBlank(hintedDistrict) && assigned.contains(hintedDistrict)
                && tried.add(hintedDistrict) && isInPartition(verifyUrl, hintedDistrict)) {
            accept(userDto, patientKey, hintedDistrict);
            return;
        }
        Resource source = readUnscoped(memberId, patientId);
        for (String candidate : candidateDistricts(source)) {
            if (assigned.contains(candidate) && tried.add(candidate) && isInPartition(verifyUrl, candidate)) {
                accept(userDto, patientKey, candidate);
                return;
            }
        }
        String match = probeRemainingDistricts(verifyUrl, assigned, tried);
        accept(userDto, patientKey, match);
    }

    /**
     * Uses the cached partition when it is still assigned and still holds the patient; otherwise evicts it.
     */
    private boolean resolveFromCache(UserContextDTO userDto, String patientKey, String verifyUrl,
            Set<String> assigned) {
        String cached = districtPartitionResolver.getCachedPatientPartition(patientKey);
        if (Objects.isNull(cached)) {
            return false;
        }
        if (assigned.contains(cached) && isInPartition(verifyUrl, cached)) {
            pin(userDto, cached);
            return true;
        }
        districtPartitionResolver.evictPatientPartition(patientKey);
        return false;
    }

    /**
     * Last resort: probes every assigned district not tried yet. Exactly one match is required.
     */
    private String probeRemainingDistricts(String verifyUrl, Set<String> assigned, Set<String> tried) {
        List<String> matches = new ArrayList<>();
        for (String districtCode : assigned) {
            if (!tried.contains(districtCode) && isInPartition(verifyUrl, districtCode)) {
                matches.add(districtCode);
            }
        }
        if (matches.size() == 1) {
            return matches.getFirst();
        }
        if (matches.isEmpty()) {
            log.warn("[PatientPartition] patient not found in any of {} assigned partitions", assigned.size());
            throw new BadRequestException(PATIENT_PARTITION_NOT_FOUND_CODE);
        }
        log.warn("[PatientPartition] patient found in {} assigned partitions: {}", matches.size(), matches);
        throw new BadRequestException(PATIENT_PARTITION_AMBIGUOUS_CODE);
    }

    private void accept(UserContextDTO userDto, String patientKey, String districtCode) {
        districtPartitionResolver.cachePatientPartition(patientKey, districtCode);
        pin(userDto, districtCode);
    }

    private void pin(UserContextDTO userDto, String districtCode) {
        log.info("[PatientPartition] resolved patient partition {}", districtCode);
        userDto.setDistrictCode(districtCode);
    }

    /**
     * A 404 comes back as an empty bundle (see {@code RestApiUtil.fetchBundle}); any other failure throws.
     */
    private boolean isInPartition(String url, String districtCode) {
        Bundle bundle = restApiUtil.getBatchRequest(url, districtCode);
        return Objects.nonNull(bundle) && !bundle.getEntry().isEmpty();
    }

    /**
     * Reads the patient across partitions ({@code _ALL}); {@code fetchPatientByMemberId} is deliberately not
     * used because it is scoped to the TC facility's district. Falls back to the RelatedPerson, which carries
     * the same union/village identifiers, when the member has no Patient.
     */
    private Resource readUnscoped(String memberId, String patientId) {
        if (StringUtils.isBlank(memberId)) {
            return firstResource(restApiUtil.getBatchRequest(String.format(PATIENT_BY_ID, patientId)));
        }
        Resource patient = firstResource(restApiUtil.getBatchRequest(String.format(PATIENT_BY_MEMBER, memberId)));
        return Objects.nonNull(patient) ? patient
                : firstResource(restApiUtil.getBatchRequest(String.format(RELATED_PERSON_BY_ID, memberId)));
    }

    private Resource firstResource(Bundle bundle) {
        return Objects.nonNull(bundle) && !bundle.getEntry().isEmpty() ? bundle.getEntry().getFirst().getResource() : null;
    }

    private List<String> candidateDistricts(Resource source) {
        Set<String> districts = new LinkedHashSet<>();
        if (Objects.isNull(source)) {
            return List.of();
        }
        List<Identifier> identifiers = identifiersOf(source);
        for (String system : List.of(FhirIdentifierConstants.VILLAGE_SYSTEM_URL, FhirIdentifierConstants.UNION_SYSTEM_URL)) {
            identifiers.stream().filter(identifier -> system.equals(identifier.getSystem()))
                    .map(Identifier::getValue).map(this::parseId).filter(Objects::nonNull)
                    .map(districtPartitionResolver::resolveDistrictCodeByVillageId)
                    .filter(StringUtils::isNotBlank).forEach(districts::add);
        }
        if (source instanceof Patient patient && patient.hasManagingOrganization()) {
            String organizationId = patient.getManagingOrganization().getReferenceElement().getIdPart();
            if (StringUtils.isNotBlank(organizationId)) {
                try {
                    districts.add(districtPartitionResolver.resolveDistrictCode(organizationId));
                } catch (ServicesException _) {
                    log.warn("[PatientPartition] managing organization has no resolvable district, skipping candidate");
                }
            }
        }
        return new ArrayList<>(districts);
    }

    private List<Identifier> identifiersOf(Resource source) {
        if (source instanceof Patient patient) {
            return patient.getIdentifier();
        }
        if (source instanceof RelatedPerson person) {
            return person.getIdentifier();
        }
        return List.of();
    }

    private Long parseId(String value) {
        try {
            return StringUtils.isBlank(value) ? null : Long.valueOf(value.trim());
        } catch (NumberFormatException _) {
            return null;
        }
    }
}
