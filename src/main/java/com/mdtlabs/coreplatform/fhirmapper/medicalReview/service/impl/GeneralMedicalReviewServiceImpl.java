package com.mdtlabs.coreplatform.fhirmapper.medicalReview.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.IQuery;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.medicalReview.service.GeneralMedicalReviewService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

/**
 * <p>
 * This class is a service class to perform operation on GeneralMedicalReview
 * operations.
 * </p>
 *
 * @author Nandhakumar Karthikeyan created on Mar 20, 2024
 */
@Service
public class GeneralMedicalReviewServiceImpl implements GeneralMedicalReviewService {

    @Autowired
    FhirAssessmentMapper fhirAssessmentMapper;

    @Autowired
    FhirUtils fhirUtils;

    @Autowired
    RestApiUtil restApiUtil;

    @Autowired
    PatientService patientService;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;


    /**
     * {@inheritDoc}
     */
    @Override
    public GeneralMedicalReviewDTO createGeneralMedicalReview(GeneralMedicalReviewDTO generalMedicalReviewDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        //Create Patient
        if (Objects.isNull(generalMedicalReviewDTO.getPatientReference())) {
            Map<String, String> patientRefDetails = patientService.createPatient(generalMedicalReviewDTO.getPatientId(),
                    bundle, generalMedicalReviewDTO.getProvenance());
            generalMedicalReviewDTO.setMemberId(patientRefDetails.get(Constants.MEMBER_ID));
            generalMedicalReviewDTO.setPatientReference(patientRefDetails.get(Constants.FHIR_RESOURCE_PATIENT));
        } else {
            generalMedicalReviewDTO.setPatientReference(StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT,
                    Constants.FORWARD_SLASH,
                    generalMedicalReviewDTO.getPatientReference()));
        }

        String uuid = fhirUtils.getUniqueId();
        Encounter encounter = fhirAssessmentMapper.setEncounter(new Encounter(),
                generalMedicalReviewDTO.getEncounter(), Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW);

        generalMedicalReviewDTO.setId(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER,
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                uuid));

        fhirUtils.setBundle(generalMedicalReviewDTO.getId(),
                StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                Bundle.HTTPVerb.POST,
                encounter,
                bundle,
                generalMedicalReviewDTO.getProvenance());

        String urlSign = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL);
        Observation observation = fhirAssessmentMapper.setObservation(generalMedicalReviewDTO.getEncounter(),
                Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW,  Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW);

        Observation presentingComplains = fhirAssessmentMapper.createSignsObservation(generalMedicalReviewDTO.getPresentingComplaints(), generalMedicalReviewDTO.getEncounter().getPatientReference(),
                generalMedicalReviewDTO.getId(), Constants.PRESENTING_COMPLAINTS, generalMedicalReviewDTO.getPresentingComplaintsNotes());
        if (!Objects.isNull(presentingComplains)) {
            String presentingComplainsRef = fhirAssessmentMapper.addObservationToBundle(presentingComplains, bundle,
                    generalMedicalReviewDTO.getProvenance());
            observation.addHasMember(new Reference(presentingComplainsRef));
        }

        Observation systemicExamination =  fhirAssessmentMapper.createSignsObservation(generalMedicalReviewDTO.getSystemicExaminations(),
                generalMedicalReviewDTO.getEncounter().getPatientReference(),
                generalMedicalReviewDTO.getId(), Constants.SYSTEMIC_EXAMINATIONS, generalMedicalReviewDTO.getSystemicExaminationsNotes());
        if (!Objects.isNull(systemicExamination)) {
            String systemicExaminationRef = fhirAssessmentMapper.addObservationToBundle(systemicExamination, bundle,
                    generalMedicalReviewDTO.getProvenance());
            observation.addHasMember(new Reference(systemicExaminationRef));
        }

        fhirAssessmentMapper.createObservationComponent(generalMedicalReviewDTO.getClinicalNotes(),
                Constants.CLINICAL_NOTES, observation.getComponent());
        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL),
                Bundle.HTTPVerb.POST,
                observation,
                bundle,
                generalMedicalReviewDTO.getProvenance());
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        response.get(Constants.FHIR_RESOURCE_ENCOUNTER);
        generalMedicalReviewDTO.setId(!Objects.isNull(response.get(Constants.FHIR_RESOURCE_ENCOUNTER))
                && !response.get(Constants.FHIR_RESOURCE_ENCOUNTER).isEmpty()
                ? response.get(Constants.FHIR_RESOURCE_ENCOUNTER).getFirst()
                : null);
        return generalMedicalReviewDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public GeneralMedicalReviewSummaryDetailsDTO getGeneralMedicalReviewDetails(String id) {
        Bundle bundle = getEncounterDetails(id, Boolean.TRUE);
        GeneralMedicalReviewSummaryDetailsDTO generalMedicalReviewDTO = new GeneralMedicalReviewSummaryDetailsDTO();
        generalMedicalReviewDTO.setId(id);
        bundle.getEntry().forEach(entry -> {
            String resourceType = String.valueOf(entry.getResource().getResourceType());
            if (Constants.FHIR_RESOURCE_OBSERVATION.equals(resourceType)) {
                Observation observation = (Observation) entry.getResource();
                observation.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {

                        if (Constants.PRESENTING_COMPLAINTS.equals(identifier.getValue())) {
                            generalMedicalReviewDTO.setPresentingComplaints(getSignsFromObservation(observation, Map.of()));
                            generalMedicalReviewDTO.setPresentingComplaintsNotes(
                                    !(observation.getNote().isEmpty()) ? observation.getNote().getFirst().getText() : null);
                        }

                        if (Constants.SYSTEMIC_EXAMINATIONS.equals(identifier.getValue())) {
                            generalMedicalReviewDTO.setSystemicExaminations(getSignsFromObservation(observation, Map.of()));
                            generalMedicalReviewDTO.setSystemicExaminationsNotes(
                                    !(observation.getNote().isEmpty()) ? observation.getNote().getFirst().getText() : null);
                        }

                        if (Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW.equals(identifier.getValue())) {
                            observation.getComponent().forEach(component -> {
                                if (Constants.CLINICAL_NOTES.equals(component.getCode().getText())) {
                                    generalMedicalReviewDTO.setClinicalNotes(component.getValueStringType().getValue());
                                }
                            });
                        }
                    }
                });

            }
        });
        return generalMedicalReviewDTO;
    }

    /**
     * Get Signs from Observation
     * @param observation Observation Object
     * @param mappingValues Fields
     * @return List of signs
     */
    private List<String> getSignsFromObservation(Observation observation, Map<String, String> mappingValues) {
        return observation.getComponent()
                .stream()
                .map(component -> component.getCode().getText())
                .collect(Collectors.toList());
    }

    /**
     * Get Encounter using EncounterId
     * @param id id
     * @return Bundle Object
     */
    private Bundle getEncounterDetails(String id, boolean includeObservation) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        IQuery<?> query =
                client.search().forResource(Encounter.class).where(Encounter.RES_ID.exactly().identifier(id));
        if (includeObservation) {
            query = query.revInclude(Observation.INCLUDE_ENCOUNTER);
        }
        return query.returnBundle(Bundle.class).execute();
    }

    /**
     * Save summary Details
     * @param summaryDTO summary Details
     * @return Summary Object
     */
    public GeneralMedicalReviewSummaryDTO saveSummaryDetails(GeneralMedicalReviewSummaryDTO summaryDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Observation observation = fhirAssessmentMapper.setObservation(summaryDTO.getEncounter(),
                Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW,  Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW);
        String observationRef = fhirAssessmentMapper.addObservationToBundle(observation, bundle,
                summaryDTO.getProvenance());
        if (!Objects.isNull(summaryDTO.getReferralDetails())) {
            fhirAssessmentMapper.createReferralTicket(summaryDTO.getReferralDetails(),
                    summaryDTO.getPatientStatus(), summaryDTO.getNextVisitDate(), Constants.MEDICAL_REVIEW, bundle);
        }
        return summaryDTO;
    }

}
