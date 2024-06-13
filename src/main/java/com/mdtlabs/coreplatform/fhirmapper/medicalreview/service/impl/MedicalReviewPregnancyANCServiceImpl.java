package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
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
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.CqlApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.common.CodeDetailsConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewPregnancyDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewPregnancySummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyAncDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.MedicalReviewPregnancyANCService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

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
    
    @Value("${app.smart-anc}")
    private Boolean isSmartAnc;

    @Autowired
    private CqlApiInterface cqlApiInterface;

    /**
     * Creates a new value observation in the FHIR database.
     * This method constructs an observation resource with the provided observation DTO
     * and saves it to the FHIR server using a bundle transaction.
     *
     * @param observationDto The observation DTO containing details of the observation to be created.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @Override
    public ObservationDTO createValueObservation(ObservationDTO observationDto) {
        fhirUtils.initiateCodesMap();
        // Create a new bundle for transaction
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        if (Objects.isNull(observationDto.getPatientReference())) {
            Map<String, String> patientRefDetails = patientService.createPatient(observationDto.getEncounter().getPatientId(),
                    bundle, observationDto.getEncounter().getProvenance());
            observationDto.getEncounter().setMemberId(patientRefDetails.get(Constants.MEMBER_ID));
            observationDto.getEncounter().setPatientReference(patientRefDetails.get(String.valueOf(ResourceType.Patient)));
        } else {
            observationDto.getEncounter().setPatientReference(StringUtil.concatString(String.valueOf(ResourceType.Patient),
                    Constants.FORWARD_SLASH,
                    observationDto.getPatientReference()));
        }

        fhirAssessmentMapper.createValueObservation(observationDto, bundle);
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        response.get(String.valueOf(ResourceType.Encounter));
        observationDto.setPatientReference(!Objects.isNull(response.get(String.valueOf(ResourceType.Patient)))
                && !response.get(String.valueOf(ResourceType.Patient)).isEmpty()
                ? response.get(String.valueOf(ResourceType.Patient)).getFirst()
                : fhirUtils.getIdFromResourceUrl(observationDto.getEncounter().getPatientReference()));
        return observationDto;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Double> getPatientWeight(RequestDTO requestDTO) {
        Map<String, Double> responseMap = new HashMap<>();
        List<String> types = new ArrayList<>();
        types.add(requestDTO.getType());
        Bundle basicDetails = fhirAssessmentMapper.getPatientBasicDetails(requestDTO.getMemberId(),
                types);
        if (basicDetails.getTotal() > Constants.ZERO) {
            Observation observation = (Observation) basicDetails.getEntry().getFirst().getResource();
            responseMap.put(observation.getCode().getText(), observation.getValueQuantity().getValue().doubleValue());
        }
        return responseMap;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Double> getPatientBp(RequestDTO requestDTO) {
        Map<String, Double> responseMap = new HashMap<>();
        List<String> types = new ArrayList<>();
        types.add(requestDTO.getType());
        Bundle basicDetails = fhirAssessmentMapper.getPatientBasicDetails(requestDTO.getMemberId(),
                types);
        if (basicDetails.getTotal() > Constants.ZERO) {
            Observation observation = (Observation) basicDetails.getEntry().getFirst().getResource();
            observation.getComponent().forEach(component -> {
                responseMap.put(component.getCode().getText(), component.getValueQuantity().getValue().doubleValue());
            });
        }
        return responseMap;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createMedicalReview(MedicalReviewPregnancyDTO medicalReviewDTO) {
        fhirUtils.initiateCodesMap();
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        createPatient(medicalReviewDTO.getEncounter(), bundle);
       // medicalReviewDTO.setVisitNumber(medicalReviewDTO.getEncounter().getVisitNumber());
        String encounter = fhirAssessmentMapper.createEncounter(medicalReviewDTO.getEncounter(), bundle,
                Constants.PREGNANCY_ANC_MEDICAL_REVIEW, null);
        medicalReviewDTO.getEncounter().setId(encounter);
        String urlSign = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL);
        Observation observation = fhirAssessmentMapper.setObservation(medicalReviewDTO.getEncounter(),
                Constants.PREGNANCY_ANC_MEDICAL_REVIEW, Constants.PREGNANCY_ANC_MEDICAL_REVIEW);

        observation.setComponent(createComponentsForPregnancySummary(observation, medicalReviewDTO.getPregnancyDetails()));
        if (!Objects.isNull(medicalReviewDTO.getPregnancyDetails().getWeight())) {
            fhirAssessmentMapper.createVitalObservation(bundle, medicalReviewDTO.getEncounter(), Constants.WEIGHT,
                    medicalReviewDTO.getPregnancyDetails().getWeight(), medicalReviewDTO.getEncounter().getPatientReference());
        }

        if (!Objects.isNull(medicalReviewDTO.getPregnancyDetails().getDiastolic()) ||
                !Objects.isNull(medicalReviewDTO.getPregnancyDetails().getSystolic()) ||
                !Objects.isNull(medicalReviewDTO.getPregnancyDetails().getPulse())) {
            fhirAssessmentMapper.createVitalObservation(bundle, medicalReviewDTO.getEncounter(),
                    medicalReviewDTO.getPregnancyDetails().getSystolic(),
                    medicalReviewDTO.getPregnancyDetails().getDiastolic(),
                    medicalReviewDTO.getPregnancyDetails().getPulse());
        }

        if (!Objects.isNull(medicalReviewDTO.getPregnancyDetails().getLastMenstrualPeriod())) {
            fhirAssessmentMapper.createVitalObservation(bundle, medicalReviewDTO.getEncounter(),
                    Constants.LAST_MENSTRUAL_PERIOD,
                    medicalReviewDTO.getPregnancyDetails().getLastMenstrualPeriod(),
                    medicalReviewDTO.getEncounter().getPatientReference());
        }

        Observation presentingComplaints = fhirAssessmentMapper.createSignsObservation(medicalReviewDTO.getPresentingComplaints(), medicalReviewDTO.getEncounter(),
                Constants.PRESENTING_COMPLAINTS, medicalReviewDTO.getPresentingComplaintsNotes());
        if (!Objects.isNull(presentingComplaints)) {
            String presentingComplainsRef = fhirAssessmentMapper.addObservationToBundle(presentingComplaints, bundle,
                    medicalReviewDTO.getEncounter().getProvenance());
            observation.addHasMember(new Reference(presentingComplainsRef));
        }

        Observation obstetricExamination = fhirAssessmentMapper.createSignsObservation(medicalReviewDTO.getObstetricExaminations(),
                medicalReviewDTO.getEncounter(), Constants.OBSTETRIC_EXAMINATION, medicalReviewDTO.getObstetricExaminationNotes());
        if (!Objects.isNull(obstetricExamination)) {
            String obstetricExaminationRef = fhirAssessmentMapper.addObservationToBundle(obstetricExamination, bundle,
                    medicalReviewDTO.getEncounter().getProvenance());
            observation.addHasMember(new Reference(obstetricExaminationRef));
        }

        if (null != medicalReviewDTO.getPregnancyHistory()) {
            Observation pregnancyHistory = fhirAssessmentMapper.createSignsObservation(medicalReviewDTO.getPregnancyHistory(),
                    medicalReviewDTO.getEncounter(),
                    Constants.PREGNANCY_HISTORY, medicalReviewDTO.getPregnancyHistoryNotes());
            if (!Objects.isNull(pregnancyHistory)) {
                String pregnancyHistoryRef = fhirAssessmentMapper.addObservationToBundle(pregnancyHistory, bundle, medicalReviewDTO.getEncounter().getProvenance());
                observation.addHasMember(new Reference(pregnancyHistoryRef));
            }
        }
        fhirAssessmentMapper.createObservationComponent(medicalReviewDTO.getFundalHeight(),
                CodeDetailsConstants.FUNDAL_HEIGHT,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(medicalReviewDTO.getFetalHeartRate(),
                CodeDetailsConstants.FETAL_HEART_RATE,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(medicalReviewDTO.getClinicalNotes(),
                Constants.CLINICAL_NOTES, observation.getComponent());

        patientService.updatePregnancyStatus(bundle,
                Boolean.TRUE,
                medicalReviewDTO.getEncounter().getProvenance(),
                medicalReviewDTO.getEncounter().getPatientId());

        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL), Bundle.HTTPVerb.POST,
                observation, bundle, medicalReviewDTO.getEncounter().getProvenance());
        medicalReviewDTO.getEncounter().setPatientReference(
                fhirUtils.getIdFromResourceUrl(medicalReviewDTO.getEncounter().getPatientReference()));
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, String> responseMap = new HashMap<>();
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        responseMap.put(Constants.KEY_ENCOUNTER_ID, !Objects.isNull(response.get(String.valueOf(ResourceType.Encounter))) &&
                !response.get(String.valueOf(ResourceType.Encounter)).isEmpty() ?
                response.get(String.valueOf(ResourceType.Encounter)).getFirst() : null);
        responseMap.put(Constants.KEY_PATIENT_REFERENCE,
                !Objects.isNull(response.get(String.valueOf(ResourceType.Patient))) &&
                        !response.get(String.valueOf(ResourceType.Patient)).isEmpty() ?
                        response.get(String.valueOf(ResourceType.Patient)).getFirst() :
                        fhirUtils.getIdFromReference(medicalReviewDTO.getEncounter().getPatientReference()));
        if (Boolean.TRUE.equals(isSmartAnc) && Objects.nonNull(medicalReviewDTO.getPregnancyDetails()) &&
                Objects.nonNull(medicalReviewDTO.getPregnancyDetails().getLastMenstrualPeriod()) &&
                Objects.nonNull(medicalReviewDTO.getPregnancyDetails().getEstimatedDeliveryDate()) &&
                medicalReviewDTO.getVisitNumber() == Constants.ONE) {
            cqlApiInterface.evaluateByEncounterId(responseMap.get(Constants.KEY_ENCOUNTER_ID),
                    CommonUtil.getAuthToken(),
                    CommonUtil.getClient());
        }
        return responseMap;
    }

    /**
     * Creates a list of components to observation for ANC.
     *
     * @param pregnancyDetails Anc Details
     * @return List<ObservationComponentComponent>
     */
    private List<Observation.ObservationComponentComponent> createComponentsForPregnancySummary(Observation observation, PregnancyAncDetailsDTO pregnancyDetails) {
        if (null != pregnancyDetails) {
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getLastMenstrualPeriod(),
                    CodeDetailsConstants.LAST_MENSTRUAL_PERIOD,
                    observation.getComponent());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getBmi(),
                    CodeDetailsConstants.BMI,
                    observation.getComponent());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getEstimatedDeliveryDate(),
                    CodeDetailsConstants.ESTIMATED_DELIVERY_DATE,
                    observation.getComponent());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getNoOfFetus(),
                    CodeDetailsConstants.NO_OF_FETUS,
                    observation.getComponent());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getGravida(),
                    CodeDetailsConstants.GRAVIDA,
                    observation.getComponent());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getParity(),
                    CodeDetailsConstants.PARITY,
                    observation.getComponent());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getPatientBloodGroup(),
                    CodeDetailsConstants.PATIENT_BLOOD_GROUP,
                    observation.getComponent());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getGestationalAge(),
                    CodeDetailsConstants.GESTATIONAL_AGE,
                    observation.getComponent());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getHeight(),
                    CodeDetailsConstants.HEIGHT,
                    observation.getComponent());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getPulse(),
                    CodeDetailsConstants.PULSE,
                    observation.getComponent());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getSystolic(),
                    CodeDetailsConstants.SYSTOLIC,
                    observation.getComponent());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getDiastolic(),
                    CodeDetailsConstants.DIASTOLIC,
                    observation.getComponent());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getWeight(),
                    CodeDetailsConstants.WEIGHT,
                    observation.getComponent());
        }
        return observation.getComponent();
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public MedicalReviewPregnancySummaryDetailsDTO getPregnancyMedicalReviewDetails(String id, String patientReference) {
        fhirUtils.initiateCodesMap();
        Bundle bundle = getEncounterDetails(id, Boolean.TRUE);
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientReference(patientReference);
        requestDTO.setType(Constants.PREGNANCY_ANC_MEDICAL_REVIEW);
        MedicalReviewPregnancySummaryDetailsDTO medicalReviewPregnancySummaryDetailsDTO = new MedicalReviewPregnancySummaryDetailsDTO();
        medicalReviewPregnancySummaryDetailsDTO.setId(id);
        bundle.getEntry().forEach(entry -> {
            String resourceType = String.valueOf(entry.getResource().getResourceType());
            if (String.valueOf(ResourceType.Encounter).equals(resourceType)) {
                Encounter encounter = (Encounter) entry.getResource();
                encounter.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem())) {
                        medicalReviewPregnancySummaryDetailsDTO.setPatientStatus(identifier.getValue());
                    } else if (FhirIdentifierConstants.VISIT_NUMBER_SYSTEM_URL.equals(identifier.getSystem())) {
                        medicalReviewPregnancySummaryDetailsDTO.setVisitNumber(Integer.parseInt(identifier.getValue()));
                    }
                });
            }
            if (String.valueOf(ResourceType.Observation).equals(resourceType)) {
                Observation observation = (Observation) entry.getResource();
                if (Objects.isNull(medicalReviewPregnancySummaryDetailsDTO.getMemberId())) {
                    for (Reference performer : observation.getPerformer()) {
                        if (performer.getReference().contains(String.valueOf(ResourceType.RelatedPerson))) {
                            medicalReviewPregnancySummaryDetailsDTO.setMemberId(fhirUtils.getIdFromResourceUrl(performer.getReference()));
                        }
                    }
                }
                observation.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {

                        if (Constants.PRESENTING_COMPLAINTS.equals(identifier.getValue())) {
                            medicalReviewPregnancySummaryDetailsDTO.setPresentingComplaints(
                                    getSignsFromObservation(observation));
                            medicalReviewPregnancySummaryDetailsDTO.setPresentingComplaintsNotes(
                                    !(observation.getNote().isEmpty()) ? observation.getNote().getFirst().getText() :
                                            null);
                        }

                        if (Constants.OBSTETRIC_EXAMINATION.equals(identifier.getValue())) {
                            medicalReviewPregnancySummaryDetailsDTO.setObstetricExaminations(
                                    getSignsFromObservation(observation));
                            medicalReviewPregnancySummaryDetailsDTO.setObstetricExaminationNotes(
                                    !(observation.getNote().isEmpty()) ? observation.getNote().getFirst().getText() :
                                            null);
                        }

                        if (Constants.PREGNANCY_ANC_MEDICAL_REVIEW.equals(identifier.getValue())) {
                            observation.getComponent().forEach(component -> {
                                if (Constants.CLINICAL_NOTES.equals(component.getCode().getText())) {
                                    medicalReviewPregnancySummaryDetailsDTO.setClinicalNotes(
                                            component.getValueCodeableConcept().getText());
                                } else if (Constants.BMI.equals(component.getCode().getText())) {
                                    medicalReviewPregnancySummaryDetailsDTO.setBmi(
                                            component.getValueQuantity().getValue().doubleValue());
                                } else if (Constants.FUNDAL_HEIGHT.equals(component.getCode().getText())) {
                                    medicalReviewPregnancySummaryDetailsDTO.setFundalHeight(
                                            component.getValueQuantity().getValue().doubleValue());
                                } else if (Constants.FETAL_HEART_RATE.equals(component.getCode().getText())) {
                                    medicalReviewPregnancySummaryDetailsDTO.setFetalHeartRate(
                                            component.getValueQuantity().getValue().doubleValue());
                                }
                            });
                        }
                    }
                });
            }
        });
        setVitalInformation(medicalReviewPregnancySummaryDetailsDTO);
        medicalReviewPregnancySummaryDetailsDTO.setDiagnosis(patientService.getPatientDiagnosis(requestDTO));
        return medicalReviewPregnancySummaryDetailsDTO;
    }

    /**
     * Set Vital information to the DTO
     *
     * @param summaryDetailsDTO summary Details
     */
    private void setVitalInformation(MedicalReviewPregnancySummaryDetailsDTO summaryDetailsDTO) {
        List<String> types = new ArrayList<>();
        types.add(Constants.BP);
        types.add(Constants.WEIGHT);
        Bundle basicDetails = fhirAssessmentMapper.getPatientBasicDetails(summaryDetailsDTO.getMemberId(), types);
        if (basicDetails.getTotal() > Constants.ZERO) {
            basicDetails.getEntry().forEach(resource -> {
                Observation observation = (Observation) resource.getResource();
                if (Constants.WEIGHT.equalsIgnoreCase(observation.getCode().getText())) {
                    summaryDetailsDTO.setWeight(observation.getValueQuantity().getValue().doubleValue());
                } else if (Constants.BP.equalsIgnoreCase(observation.getCode().getText())) {
                    observation.getComponent().forEach(component -> {
                        if (Constants.SYSTOLIC.equalsIgnoreCase(component.getCode().getText())) {
                            summaryDetailsDTO.setSystolic(component.getValueQuantity().getValue().doubleValue());
                        } else if (Constants.DIASTOLIC.equalsIgnoreCase(component.getCode().getText())) {
                            summaryDetailsDTO.setDiastolic(component.getValueQuantity().getValue().doubleValue());
                        } else if (Constants.PULSE.equalsIgnoreCase(component.getCode().getText())) {
                            summaryDetailsDTO.setPulse(component.getValueQuantity().getValue().doubleValue());
                        }
                    });
                }
            });
        }
    }

    /**
     * Create Patient If patientReference Not Exists
     *
     * @param encounterDetailsDTO Encounter Details
     * @param bundle              Bundle Object
     */
    private void createPatient(EncounterDetailsDTO encounterDetailsDTO, Bundle bundle) {
        //Create Patient
        if (Objects.isNull(encounterDetailsDTO.getPatientReference()) ||
                Objects.isNull(encounterDetailsDTO.getMemberId())) {
            Map<String, String> patientRefDetails = patientService.createPatient(encounterDetailsDTO.getPatientId(),
                    bundle, encounterDetailsDTO.getProvenance());
            encounterDetailsDTO.setMemberId(patientRefDetails.get(Constants.MEMBER_ID));
            encounterDetailsDTO.setPatientReference(patientRefDetails.get(String.valueOf(ResourceType.Patient)));
        } else {
            encounterDetailsDTO.setPatientReference(
                    StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH,
                            encounterDetailsDTO.getPatientReference()));
        }
    }

    /**
     * Get Encounter using EncounterId
     *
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
     * Get Signs from Observation
     *
     * @param observation   Observation Object
     * @return List of signs
     */
    private List<String> getSignsFromObservation(Observation observation) {
        return observation.getComponent()
                .stream()
                .map(component -> fhirUtils.getText(component.getCode().getText()))
                .collect(Collectors.toList());
    }


    /**
     * {@inheritDoc}
     */
    public MedicalReviewPregnancySummaryDetailsDTO getLatestEncounter(RequestDTO request) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        Bundle bundle = client.search().forResource(Encounter.class).where(Encounter.IDENTIFIER.exactly().systemAndValues(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, Constants.PREGNANCY_ANC_MEDICAL_REVIEW))
                .where(Encounter.SUBJECT.hasId(request.getPatientReference())).sort().descending(Encounter.DATE).count(1).returnBundle(Bundle.class).execute();
        MedicalReviewPregnancySummaryDetailsDTO pregnancySummary = null;
        if (!Objects.isNull(bundle) && !bundle.getEntry().isEmpty()) {
            Encounter encounter = (Encounter) bundle.getEntry().getFirst().getResource();
            pregnancySummary = getPregnancyMedicalReviewDetails(encounter.getId(), request.getPatientReference());
            pregnancySummary.setDateOfReview(encounter.getPeriod().getStart());
        }
        return pregnancySummary;
    }

}

