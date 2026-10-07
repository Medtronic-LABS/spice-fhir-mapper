package com.mdtlabs.coreplatform.fhirmapper.patientvisit.service.impl;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.Bundle.BundleType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientVisitDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.converter.EncounterConverter;
import com.mdtlabs.coreplatform.fhirmapper.patientvisit.service.PatientVisitService;

/**
 * <p>
 * This class is a service class to perform operation on Patient visit.
 * </p>
 *
 * @author Karthick M created on Aug 19, 2024
 */
@Service
public class PatientVisitServiceImpl implements PatientVisitService {


    private final FhirUtils fhirUtils;

    private final RestApiUtil restApiUtil;
    private final FhirBundlePoster fhirBundlePoster;

    private final EncounterConverter encounterConverter;

    @Autowired
    public PatientVisitServiceImpl(FhirUtils fhirUtils, RestApiUtil restApiUtil, EncounterConverter encounterConverter, FhirBundlePoster fhirBundlePoster) {
        this.fhirBundlePoster = fhirBundlePoster;
        this.fhirUtils = fhirUtils;
        this.restApiUtil = restApiUtil;
        this.encounterConverter = encounterConverter;
    }

    private static final String  VISIT_ENCOUNTER = "Encounter?participant=RelatedPerson/%s&identifier=%s|%s&date=ge%s&date=le%s";
    private static final String  GET_ENCOUNTER_BY_ID = "Encounter?_id=%s";
    private static final String IS_INITIAL_REVIEWED = "Encounter?participant=RelatedPerson/%s&identifier=%s|%s";


    /**
     * {@inheritDoc}
     */
    public Map<String, Object> createPatientVisit(PatientVisitDTO patientVisit) {
        Date visitDate = resolveVisitDate(patientVisit.getProvenance());
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(VISIT_ENCOUNTER, patientVisit.getMemberReference(),
                FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, Constants.MEDICAL_REVIEW_VISIT_ENCOUNTER_TYPE,
                DateUtil.getStartOfDay(visitDate).toInstant().toString(), DateUtil.getEndOfDay(visitDate).toInstant().toString()));

        if (bundle.getEntry().isEmpty()) {
            Bundle transcationBundle = new Bundle().setType(BundleType.TRANSACTION);
            String uuid = fhirUtils.getUniqueId();
            String id = StringUtil.concatString(String.valueOf(ResourceType.Encounter),
                    Constants.FORWARD_SLASH,
                    Constants.FHIR_BASE_URL,
                    uuid);

            String villageId = null;
            Bundle relatedPersonBundle = restApiUtil.getBatchRequestForCurrentUser(
                    String.format(Constants.GET_MEMBER_ID, patientVisit.getMemberReference()));
            if (!relatedPersonBundle.getEntry().isEmpty()) {
                RelatedPerson relatedPerson = (RelatedPerson) relatedPersonBundle.getEntry().getFirst().getResource();
                if (Objects.nonNull(relatedPerson.getIdentifier())) {
                    villageId = relatedPerson.getIdentifier().stream()
                            .filter(identifier -> FhirIdentifierConstants.VILLAGE_SYSTEM_URL.equals(identifier.getSystem()))
                            .findFirst()
                            .map(Identifier::getValue)
                            .orElse(null);
                }
            }

            Encounter encounter = encounterConverter.createEncounter(patientVisit.getPatientReference(), patientVisit.getMemberReference(),
                FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, Constants.MEDICAL_REVIEW_VISIT_ENCOUNTER_TYPE, patientVisit.getProvenance(), villageId);
            
            fhirUtils.setBundle(id,
                    StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                    Bundle.HTTPVerb.POST,
                    encounter,
                    transcationBundle,
                    patientVisit.getProvenance());
            markPatientAsRecentlyServed(patientVisit, transcationBundle);
            ResponseEntity<FhirResponseDTO> responseEntity = fhirBundlePoster.post(transcationBundle);
            Map<String, List<String>> fhirResponse = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
            return Map.of(Constants.KEY_ENCOUNTER_REFERENCE, fhirResponse.get(String.valueOf(ResourceType.Encounter)).getFirst(),
                    Constants.INITIAL_REVIEWED, getPatientMedicalReviewStatus(patientVisit.getMemberReference()));

        } else {
            Encounter encounter = (Encounter) bundle.getEntry().getFirst().getResource();
            return Map.of(Constants.KEY_ENCOUNTER_REFERENCE, encounter.getIdPart(),
                    Constants.INITIAL_REVIEWED, getPatientMedicalReviewStatus(patientVisit.getMemberReference()));
        }   
    }

    private void markPatientAsRecentlyServed(PatientVisitDTO patientVisit, Bundle transactionBundle) {
        if (Objects.isNull(patientVisit.getPatientReference())) {
            return;
        }
        Bundle patientBundle = restApiUtil.getBatchRequestForCurrentUser(
                String.format(Constants.GET_PATIENT_BY_PATIENT_REFERENCE, patientVisit.getPatientReference()));
        if (Objects.isNull(patientBundle) || patientBundle.getEntry().isEmpty()) {
            return;
        }
        Patient patient = (Patient) patientBundle.getEntry().getFirst().getResource();
        fhirUtils.markLastServiceDate(patient);
        fhirUtils.setBundle(StringUtil.concatString(ResourceType.Patient.toString(), Constants.FORWARD_SLASH,
                        patient.getIdPart()), StringUtil.concatString(Constants.FHIR_BASE_URL, patient.getIdPart()),
                Bundle.HTTPVerb.PUT, patient, transactionBundle, patientVisit.getProvenance());
    }

    private Date resolveVisitDate(ProvenanceDTO provenance) {
        if (Objects.nonNull(provenance) && Objects.nonNull(provenance.getModifiedDate())) {
            return provenance.getModifiedDate();
        }
        return new Date();
    }

    /**
     * {@inheritDoc}
     */
    public Encounter updatePatientVisitStatus(String encounterId, boolean isPrescription, boolean isMedicalReview, boolean isInvestication, String patientReference) {
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(GET_ENCOUNTER_BY_ID, encounterId));
        if (bundle.isEmpty()) {
            return null;
        }
        Encounter encounter = (Encounter) bundle.getEntry().getFirst().getResource();
        addIdentifierIfMissing(encounter, isPrescription, FhirIdentifierConstants.PRESCRIPTION_STATUS_SYSTEM_URL, Constants.PRESCRIBED);
        addIdentifierIfMissing(encounter, isInvestication, FhirIdentifierConstants.INVESTIGATION_STATUS_SYSTEM_URL, Constants.INVESTIGATED);
        addIdentifierIfMissing(encounter, isMedicalReview, FhirIdentifierConstants.NCD_MEDICAL_REVIEW_STATUS_SYSTEM_URL, Constants.NCD_MEDICAL_REVIEWED);
        encounter.setSubject(fhirUtils.getReferenceUrl(ResourceType.Patient, patientReference));
        return encounter;
    }

    private void addIdentifierIfMissing(Encounter encounter, boolean shouldAdd, String systemUrl, String value) {
        if (shouldAdd && encounter.getIdentifier().stream().noneMatch(identifier -> identifier.getSystem().equals(systemUrl))) {
            encounter.addIdentifier().setSystem(systemUrl).setValue(value);
        }
    }

    /**
     * {@inheritDoc}
     */
    public boolean getPatientMedicalReviewStatus(String memberReference) {
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(IS_INITIAL_REVIEWED, memberReference, FhirIdentifierConstants.NCD_MEDICAL_REVIEW_STATUS_SYSTEM_URL, Constants.NCD_MEDICAL_REVIEWED));
        return Objects.nonNull(bundle) && Objects.nonNull(bundle.getEntry()) && !bundle.getEntry().isEmpty();
    }
}
