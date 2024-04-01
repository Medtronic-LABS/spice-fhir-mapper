package com.mdtlabs.coreplatform.fhirmapper.medicalReview.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import org.checkerframework.checker.units.qual.A;
import org.hl7.fhir.r4.model.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;

import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.medicalReview.service.MedicalReviewPregnancyANCService;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import org.springframework.stereotype.Service;

/**
 * Implementation of the MedicalReviewService interface.
 * This class provides methods to handle medical review-related operations.
 *
 * @author Nanthinee sugumar created on Mar 27, 2024
 */
@Service
public class MedicalReviewPregnancyANCServiceImpl implements MedicalReviewPregnancyANCService {

    @Autowired
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Autowired
    private FhirUtils fhirUtils;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    @Autowired
    private RestApiUtil restApiUtil;

    @Autowired
    private PatientService patientService;

    /**
     * Creates a new value observation in the FHIR database.
     * This method constructs an observation resource with the provided observation DTO
     * and saves it to the FHIR server using a bundle transaction.
     *
     * @param observationDto The observation DTO containing details of the observation to be created.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @Override
    public ResponseEntity<FhirResponseDTO> createValueObservation(ObservationDTO observationDto) {
        // Create a new bundle for transaction
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        // Generate a unique identifier for the observation
        String uuidSign = fhirUtils.getUniqueId();

        // Create a new observation resource
        Observation observation = new Observation();

        // Set identifier for the observation
        observation.addIdentifier().setSystem(Constants.FHIR_OBSERVATION_ID_CODE).setValue(observationDto.getType());

        // Set status of the observation
        observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
        observation.setEncounter(new Reference(observationDto.getEncounterReference()));
        observation.setSubject(new Reference(observationDto.getPatientReference()));

        // Create observation component (value)
        fhirAssessmentMapper.createObservationComponent(observationDto.getValue());
        String urlSign = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, uuidSign);
        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL, uuidSign), Bundle.HTTPVerb.POST,
                observation, bundle);
        return restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public MedicalReviewDTO createMedicalReview(MedicalReviewDTO medicalReviewDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        //Create Patient
        if (Objects.isNull(medicalReviewDTO.getPatientReference())) {
            Map<String, String> patientRefDetails = patientService.createPatient(medicalReviewDTO.getPatientId(),
                    bundle, medicalReviewDTO.getProvenance());
            medicalReviewDTO.setMemberId(patientRefDetails.get(Constants.MEMBER_ID));
            medicalReviewDTO.setPatientReference(patientRefDetails.get(Constants.FHIR_RESOURCE_PATIENT));
        } else {
            medicalReviewDTO.setPatientReference(StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT,
                    Constants.FORWARD_SLASH,
                    medicalReviewDTO.getPatientReference()));
        }

        String uuid = fhirUtils.getUniqueId();
        Encounter encounter = fhirAssessmentMapper.setEncounter(new Encounter(),
                medicalReviewDTO.getEncounter(), Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW);

        medicalReviewDTO.setId(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER,
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                uuid));

        fhirUtils.setBundle(medicalReviewDTO.getId(),
                StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                Bundle.HTTPVerb.POST,
                encounter,
                bundle,
                medicalReviewDTO.getProvenance());

        String urlSign = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL);
        Observation observation = fhirAssessmentMapper.setObservation(medicalReviewDTO.getEncounter(),
                Constants.PREGNANCY_ANC_MEDICAL_REVIEW, Constants.PREGNANCY_ANC_MEDICAL_REVIEW);
        Observation presentingComplains = createSignsObservation(medicalReviewDTO.getPresentingComplaints(), medicalReviewDTO.getEncounter().getPatientReference(),
                medicalReviewDTO.getId(), Constants.PRESENTING_COMPLAINTS, medicalReviewDTO.getPresentingComplaintsNotes());
        String presentingComplainsRef = fhirAssessmentMapper.addObservationToBundle(presentingComplains, bundle, medicalReviewDTO.getProvenance());
        Observation obstetricExamination = createSignsObservation(medicalReviewDTO.getObstetricExamination(),
                medicalReviewDTO.getEncounter().getPatientReference(),
                medicalReviewDTO.getId(), Constants.SYSTEMIC_EXAMINATIONS, medicalReviewDTO.getObstetricExaminationNotes());
        String systemicExaminationRef = fhirAssessmentMapper.addObservationToBundle(obstetricExamination, bundle, medicalReviewDTO.getProvenance());
        observation.addHasMember(new Reference(presentingComplainsRef));
        observation.addHasMember(new Reference(systemicExaminationRef));
        fhirAssessmentMapper.createObservationComponent(medicalReviewDTO.getClinicalNotes(),
                Constants.CLINICAL_NOTES, observation.getComponent());
        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL),
                Bundle.HTTPVerb.POST,
                observation,
                bundle,
                medicalReviewDTO.getProvenance());
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        response.get(Constants.FHIR_RESOURCE_ENCOUNTER);
        medicalReviewDTO.setId(!Objects.isNull(response.get(Constants.FHIR_RESOURCE_ENCOUNTER))
                && !response.get(Constants.FHIR_RESOURCE_ENCOUNTER).isEmpty()
                ? response.get(Constants.FHIR_RESOURCE_ENCOUNTER).getFirst()
                : null);
        return medicalReviewDTO;
    }

    /**
     * Adds patient reference to the observation based on medical review data.
     * This method constructs an observation resource and adds patient reference if the patient is referred,
     * and adds performer reference for the related person.
     *
     * @param medicalReviewDTO The medical review DTO containing the data for adding patient reference.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @Override
    public ResponseEntity<FhirResponseDTO> addPatientReference(MedicalReviewDTO medicalReviewDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Observation observation = new Observation();
        String uuidSign = fhirUtils.getUniqueId();
        if (medicalReviewDTO.isReferred()) {
            observation.setSubject(new Reference(medicalReviewDTO.getPatientReference()));
        }
        observation.addPerformer(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_RELATED_PERSON,
                Constants.FORWARD_SLASH, medicalReviewDTO.getMemberId())));
        String urlSign = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, uuidSign);
        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL, uuidSign), Bundle.HTTPVerb.POST,
                observation, bundle);
        return restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
    }

    /**
     * Creates an observation for signs exhibited by a patient during a medical encounter.
     * @param signs List of signs exhibited by the patient.
     * @param patient The patient related to the observation.
     * @param encounterReference Reference to the medical encounter.
     * @param identifier Identifier for the observation.
     * @param note Additional notes or comments related to the observation.
     * @return The created observation object.
     */
    private Observation createSignsObservation(List<String> signs, String patient,
                                               String encounterReference, String identifier, String note) {

        Observation observation = new Observation();
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(identifier);
        observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
        observation.setEncounter(new Reference(encounterReference));
        observation.addNote(new Annotation().setText(note));
        observation.getCode().setText(identifier);
        observation.setSubject(new Reference(patient));
        signs.forEach(sign -> {
            fhirAssessmentMapper.createObservationComponent(Boolean.TRUE, sign, observation.getComponent());
        });
        return observation;
    }
}
