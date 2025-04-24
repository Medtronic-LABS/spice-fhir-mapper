package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.impl;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.*;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.CommonUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.labtest.service.InvestigationService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.TbMedicalReviewService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewTBDTO;
import com.mdtlabs.coreplatform.fhirmapper.prescription.service.PrescriptionRequestService;
import org.hl7.fhir.r4.model.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class TbMedicalReviewServiceImpl implements TbMedicalReviewService {

    private final FhirAssessmentMapper fhirAssessmentMapper;

    private final FhirUtils fhirUtils;

    private final PrescriptionRequestService prescriptionService;

    private final InvestigationService investigationService;

    private final PatientService patientService;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    private final RestApiUtil restApiUtil;

    public TbMedicalReviewServiceImpl(FhirAssessmentMapper fhirAssessmentMapper, FhirUtils fhirUtils, PrescriptionRequestService prescriptionService, InvestigationService investigationService, PatientService patientService, RestApiUtil restApiUtil) {
        this.fhirAssessmentMapper = fhirAssessmentMapper;
        this.fhirUtils = fhirUtils;
        this.prescriptionService = prescriptionService;
        this.investigationService = investigationService;
        this.patientService = patientService;
        this.restApiUtil = restApiUtil;
    }

    @Override
    public Map<String, Double> getPatientHeight(RequestDTO requestDTO) {
        Map<String, Double> responseMap = new HashMap<>();
        List<String> types = new ArrayList<>();
        types.add(Constants.HEIGHT);
        Bundle basicDetails = fhirAssessmentMapper.getPatientBasicDetails(requestDTO.getMemberId(), types);
        if (basicDetails.getTotal() > Constants.ZERO) {
            Observation observation = (Observation) basicDetails.getEntry().getFirst().getResource();
            responseMap.put(observation.getCode().getText(), observation.getValueQuantity().getValue().doubleValue());
        }
        return responseMap;
    }

    @Override
    public Map<String, String> getPatientType(RequestDTO requestDTO) {
        Map<String, String> responseMap = new HashMap<>();
        List<String> types = new ArrayList<>();
        types.add(Constants.PATIENT_TYPE);
        Bundle basicDetails = fhirAssessmentMapper.getPatientBasicDetails(requestDTO.getMemberId(), types);
        if (basicDetails.getTotal() > Constants.ZERO) {
            Observation observation = (Observation) basicDetails.getEntry().getFirst().getResource();
            responseMap.put(observation.getCode().getText(), observation.getValueStringType().getValue());
        }
        return responseMap;
    }

    @Override
    public ObservationDTO createBMIObservation(ObservationDTO observationDto) {
        fhirUtils.initiateCodesMap();
        Double bmi = CommonUtils.calculateBMI(observationDto.getHeight(), observationDto.getWeight());
        observationDto.setBmi(bmi);
        if (!Objects.isNull(observationDto.getEncounter().getPatientReference()) && (!observationDto.getEncounter().getPatientReference().contains(Constants.PATIENT))) {
            observationDto.getEncounter().setPatientReference(StringUtil.concatString(Constants.PATIENT, Constants.FORWARD_SLASH, observationDto.getEncounter().getPatientReference()));
        }
        Observation observation = fhirAssessmentMapper.setObservation(observationDto.getEncounter(),
                Constants.BMI_DETAILS, Constants.BMI_DETAILS);
        String id = fhirUtils.getUniqueId();
        String urlSign = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, id);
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
        fhirAssessmentMapper.createObservationComponent(observation.getEffectiveDateTimeType().getValue(),
                Constants.DATE, observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(observationDto.getHeight(),
                Constants.HEIGHT, observation.getComponent(), Constants.CM);
        fhirAssessmentMapper.createObservationComponent(observationDto.getWeight(),
                Constants.WEIGHT, observation.getComponent(), Constants.KG);
        fhirAssessmentMapper.createObservationComponent(observationDto.getBmi(),
                Constants.BMI,
                observation.getComponent(), Constants.KGM2);
        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL, id), Bundle.HTTPVerb.POST,
                observation, bundle, observationDto.getEncounter().getProvenance());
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

    @Override
    public Map<String, Double> getPatientBMI(RequestDTO requestDTO) {
        Map<String, Double> responseMap = new HashMap<>();
        List<String> types = new ArrayList<>();
        types.add(Constants.BMI);
        Bundle basicDetails = fhirAssessmentMapper.getPatientBasicDetails(requestDTO.getMemberId(), types);
        if (basicDetails.getTotal() > Constants.ZERO) {
            Observation observation = (Observation) basicDetails.getEntry().getFirst().getResource();
            responseMap.put(observation.getCode().getText(), observation.getValueQuantity().getValue().doubleValue());
        }
        return responseMap;
    }

    @Override
    public List<ObservationDTO> getPatientBMIHistory(RequestDTO requestDTO) {
        String url = String.format(Constants.PATIENT_BMI_HISTORY,
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL, Constants.BMI_DETAILS, requestDTO.getMemberId());
        Bundle bundle = restApiUtil.getBatchRequest(url);
        List<ObservationDTO> response = new ArrayList<>();
        for (Bundle.BundleEntryComponent bundleComponent : bundle.getEntry()) {
            ObservationDTO observationDTO = new ObservationDTO();
            Observation observation = (Observation) bundleComponent.getResource();
            observation.getComponent().forEach(component -> {
                if (Constants.BMI.equals(component.getCode().getText())) {
                    observationDTO.setBmi(
                            component.getValueQuantity().getValue().doubleValue());
                } else if (Constants.HEIGHT.equals(component.getCode().getText())) {
                    observationDTO.setHeight(
                            component.getValueQuantity().getValue().doubleValue());
                } else if (Constants.WEIGHT.equals(component.getCode().getText())) {
                    observationDTO.setWeight(
                            component.getValueQuantity().getValue().doubleValue());
                }
            });
            observationDTO.setDateValue(observation.getEffectiveDateTimeType().getValue());
            response.add(observationDTO);
        }
        return response;
    }

    /**
     * {@inheritDoc}
     */
    public TBSummaryDetailsDTO getTBMedicalReviewSummaryDetails(RequestDTO request) {
        fhirUtils.initiateCodesMap();
        TBSummaryDetailsDTO tbSummaryDetails = new TBSummaryDetailsDTO();
        if (!Objects.isNull(request.getPatientReference())) {
            String url = String.format(Constants.GET_LATEST_ENCOUNTER, FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL,
                    Constants.TB, request.getPatientReference());
            Bundle bundle = restApiUtil.getBatchRequest(url);

            if (!Objects.isNull(bundle) && !bundle.getEntry().isEmpty()) {
                Encounter encounter = (Encounter) bundle.getEntry().getFirst().getResource();
                TbDTO tbDTOResponse = getTBLatestAssessmentDetails(encounter.getIdPart());
                tbSummaryDetails.setTbSummary(tbDTOResponse);
            }
        }
        if (Objects.isNull(request.getId()) && (!Objects.isNull(request.getPatientReference()))) {
            String url = String.format(Constants.GET_LATEST_ENCOUNTER, FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL,
                    Constants.TB_MEDICAL_REVIEW, request.getPatientReference());
            Bundle bundle = restApiUtil.getBatchRequest(url);
            if (!Objects.isNull(bundle) && !bundle.getEntry().isEmpty()) {
                Encounter encounter = (Encounter) bundle.getEntry().getFirst().getResource();
                Bundle encounterBundle = fhirAssessmentMapper.getEncounterDetails(encounter.getIdPart(), Boolean.TRUE);
                getTBMedicalReviewDetails(encounterBundle, tbSummaryDetails, request, Boolean.FALSE);
                Map<String, String> tbResult = patientService.checkTbPatientForSummary(request.getPatientReference());
                tbSummaryDetails.setTbInvestigationStatus(tbResult.get(Constants.TB_INVESTIGATION_STATUS));
                tbSummaryDetails.setPrescriptions(prescriptionService.getPrescriptionsByEncounter(encounter.getIdPart(), request.getPatientReference()));
                tbSummaryDetails.setInvestigations(investigationService.getInvestigationsByEncounter(encounter.getIdPart(), request.getPatientReference()));
                return tbSummaryDetails;
            }
        } else if (!Objects.isNull(request.getId())) {
            Bundle bundle = fhirAssessmentMapper.getEncounterDetails(request.getId(), Boolean.TRUE);
            tbSummaryDetails.setId(fhirUtils.getIdFromHistoryUrl(request.getId()));
            getTBMedicalReviewDetails(bundle, tbSummaryDetails, request, Boolean.TRUE);
            Map<String, String> tbResult = patientService.checkTbPatientForSummary(request.getPatientReference());
            tbSummaryDetails.setTbInvestigationStatus(tbResult.get(Constants.TB_INVESTIGATION_STATUS));
            tbSummaryDetails.setPrescriptions(prescriptionService.getPrescriptionsByEncounter(request.getId(), request.getPatientReference()));
            tbSummaryDetails.setInvestigations(investigationService.getInvestigationsByEncounter(request.getId(), request.getPatientReference()));
        }
        return tbSummaryDetails;
    }

    private TbDTO getTBLatestAssessmentDetails(String id) {
        Bundle bundle = fhirAssessmentMapper.getEncounterDetails(id, Boolean.TRUE);
        TbDTO tbDTO = new TbDTO();
        TBScreeningDTO screening = new TBScreeningDTO();
        bundle.getEntry().forEach(entry -> {
            ResourceType resourceType = entry.getResource().getResourceType();
            if (ResourceType.Observation.equals(resourceType)) {
                Observation observation = (Observation) entry.getResource();
                observation.getComponent().forEach(component -> {
                    if (Constants.HAS_COUGH.equals(component.getCode().getText())) {
                        screening.setHasCough(
                                Constants.YES.equalsIgnoreCase(component.getValueCodeableConcept().getText()));
                    } else if (Constants.COUGH_LASTED_THAN_2_WEEKS.equals(component.getCode().getText())) {
                        screening.setHasCoughLastedLonger(
                                Constants.YES.equalsIgnoreCase(component.getValueCodeableConcept().getText()));
                    } else if (Constants.HAS_FEVER.equals(component.getCode().getText())) {
                        screening.setHasFever(
                                Constants.YES.equalsIgnoreCase(component.getValueCodeableConcept().getText()));
                    } else if (Constants.HAS_NIGHT_SWEATS.equals(component.getCode().getText())) {
                        screening.setHasNightSweats(
                                Constants.YES.equalsIgnoreCase(component.getValueCodeableConcept().getText()));
                    } else if (Constants.WEIGHT_LOSS.equals(component.getCode().getText())) {
                        screening.setHasWeightLoss(
                                Constants.YES.equalsIgnoreCase(component.getValueCodeableConcept().getText()));
                    }
                    tbDTO.setTbScreening(screening);
                });
            }
        });
        return tbDTO;
    }

    /**
     * Get Signs from Observation
     *
     * @param observation Observation Object
     * @return List of signs
     */
    private List<String> getSignsFromObservation(Observation observation) {
        return observation.getComponent()
                .stream()
                .map(component -> fhirUtils.getText(component.getCode().getText()))
                .collect(Collectors.toList());
    }

    /**
     * Get Signs from ObservationComponen
     *
     * @param observation Observation Object
     * @return List of SystemicExaminationDTO
     */
    private List<SystemicExaminationDTO> getSignsFromObservationComponent(Observation observation) {
        List<SystemicExaminationDTO> systemicExaminationDTOList = new ArrayList<>();
        if (observation.getComponent() != null) {
            for (Observation.ObservationComponentComponent component : observation.getComponent()) {
                if (component.getCode() != null && component.getCode().getText() != null) {
                    SystemicExaminationDTO systemicExaminationDTO = new SystemicExaminationDTO();
                    systemicExaminationDTO.setName(fhirUtils.getText(component.getCode().getText()));
                    systemicExaminationDTO.setValue(component.hasValueCodeableConcept() ? component.getValueCodeableConcept().getText() : "");
                    systemicExaminationDTOList.add(systemicExaminationDTO);
                }
            }
        }
        return systemicExaminationDTOList;
    }

    private void getTBMedicalReviewDetails(Bundle bundle, TBSummaryDetailsDTO tbSummaryDetails, RequestDTO requestDTO, Boolean isEncounterDiagnosis) {
        List<DiagnosisDTO.DiseaseDTO> diseases = new ArrayList<>();
        bundle.getEntry().forEach(entry -> {
            ResourceType resourceType = entry.getResource().getResourceType();
            if (ResourceType.Encounter.equals(resourceType)) {
                Encounter encounter = (Encounter) entry.getResource();
                encounter.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem()) && !Objects.isNull(identifier.getValue())) {
                        tbSummaryDetails.setPatientStatus(Constants.PATIENT_STATUS_DISPLAY_NAMES.get(identifier.getValue().toLowerCase()));
                    }
                });
            } else if (ResourceType.Observation.equals(resourceType)) {
                Observation observation = (Observation) entry.getResource();
                observation.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {
                        if (Constants.PRESENTING_COMPLAINTS.equals(identifier.getValue())) {
                            tbSummaryDetails.setPresentingComplaints(
                                    getSignsFromObservation(observation));
                            tbSummaryDetails.setPresentingComplaintsNotes(
                                    !(observation.getNote().isEmpty()) ? observation.getNote().getFirst().getText() :
                                            null);
                        }
                        if (Constants.SYSTEMIC_EXAMINATIONS.equals(identifier.getValue())) {
                            tbSummaryDetails.setSystemicExaminations(getSignsFromObservationComponent(observation));
                        }
                        if (Constants.COMORBIDITIES.equals(identifier.getValue())) {
                            tbSummaryDetails.setComorbidities(getSignsFromObservation(observation));
                            tbSummaryDetails.setComorbiditiesNotes(!(observation.getNote().isEmpty()) ? observation.getNote().getFirst().getText() :
                                    null);
                        }
                        if (Constants.CLINICAL_NOTES.equals(observation.getCode().getText())) {
                            tbSummaryDetails.setClinicalNotes(
                                    observation.getValueCodeableConcept().getText());
                        }
                    }
                });
            } else if (ResourceType.Patient.equals(entry.getResource().getResourceType())) {
                Patient patient = (Patient) entry.getResource();
                tbSummaryDetails.setSummaryStatus(patientService.getSummaryStatus(patient, null, Boolean.TRUE));
            } else if (ResourceType.Condition.equals(resourceType) && isEncounterDiagnosis.equals(Boolean.TRUE)) {
                diseases.add(fhirAssessmentMapper.mapToDiagnosis((Condition) entry.getResource(), Boolean.TRUE,
                        Constants.TB));
            }
        });
        requestDTO.setType(Constants.TB);
        tbSummaryDetails.setDiagnosis(isEncounterDiagnosis.equals(Boolean.TRUE) ? diseases : patientService.getPatientDiagnosis(requestDTO, Boolean.TRUE, Boolean.TRUE));
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createTBMedicalReview(MedicalReviewTBDTO medicalReviewTBDTO) {
        fhirUtils.initiateCodesMap();
        medicalReviewTBDTO.getEncounter().setType(Constants.MEDICAL_REVIEW);
        medicalReviewTBDTO.getEncounter().setDiagnosisType(Constants.TB_MEDICAL_REVIEW);
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        patientService.setPatientReferenceInEncounterDetails(medicalReviewTBDTO.getEncounter(), bundle);
        String encounterId = patientService.createOrUpdateMedicalReviewEncounter(medicalReviewTBDTO.getId(),
                medicalReviewTBDTO.getEncounter(), Constants.TB_MEDICAL_REVIEW, null, bundle);
        String urlSign = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL);
        medicalReviewTBDTO.setId(encounterId);
        Observation observation = fhirAssessmentMapper.createNotes(Constants.CLINICAL_NOTES,
                medicalReviewTBDTO.getClinicalNotes(), medicalReviewTBDTO.getEncounter());
        Observation presentingComplains = fhirAssessmentMapper.createSignsObservation(medicalReviewTBDTO.getPresentingComplaints(), medicalReviewTBDTO.getEncounter(),
                Constants.PRESENTING_COMPLAINTS, medicalReviewTBDTO.getPresentingComplaintsNotes());
        if (!Objects.isNull(presentingComplains)) {
            fhirAssessmentMapper.addObservationToBundle(presentingComplains, bundle,
                    medicalReviewTBDTO.getEncounter().getProvenance());
        }
        Observation comorbidities = fhirAssessmentMapper.createSignsObservation(medicalReviewTBDTO.getComorbidities(), medicalReviewTBDTO.getEncounter(),
                Constants.COMORBIDITIES, medicalReviewTBDTO.getComorbiditiesNotes());
        if (!Objects.isNull(comorbidities)) {
            fhirAssessmentMapper.addObservationToBundle(comorbidities, bundle,
                    medicalReviewTBDTO.getEncounter().getProvenance());
        }
        if (Objects.nonNull(medicalReviewTBDTO.getSystemicExaminations())) {
            Observation systemicExamination = fhirAssessmentMapper.setObservation(medicalReviewTBDTO.getEncounter(),
                    Constants.SYSTEMIC_EXAMINATIONS, Constants.SYSTEMIC_EXAMINATIONS);
            medicalReviewTBDTO.getSystemicExaminations().forEach(systemicExaminationDTO -> {
                if (systemicExaminationDTO != null && systemicExaminationDTO.getName() != null) {
                    fhirAssessmentMapper.createObservationComponent(
                            systemicExaminationDTO.getValue(),
                            systemicExaminationDTO.getName(),
                            systemicExamination.getComponent()
                    );
                }
            });
            fhirAssessmentMapper.addObservationToBundle(systemicExamination, bundle, medicalReviewTBDTO.getEncounter().getProvenance());
        }
        if (Objects.nonNull(medicalReviewTBDTO.getPresumptiveTbNo())) {
            fhirAssessmentMapper.createVitalObservation(bundle, medicalReviewTBDTO.getEncounter(), Constants.TB_PRESUMPTIVE_NO,
                    medicalReviewTBDTO.getPresumptiveTbNo(), medicalReviewTBDTO.getEncounter().getPatientReference());
        }
        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL),
                Bundle.HTTPVerb.POST,
                observation,
                bundle,
                medicalReviewTBDTO.getEncounter().getProvenance());
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        Map<String, String> responseMap = new HashMap<>();
        responseMap.put(Constants.KEY_ENCOUNTER_ID, !Objects.isNull(response.get(String.valueOf(ResourceType.Encounter)))
                && !response.get(String.valueOf(ResourceType.Encounter)).isEmpty()
                ? response.get(String.valueOf(ResourceType.Encounter)).getFirst()
                : fhirUtils.getIdFromReference(medicalReviewTBDTO.getId()));
        responseMap.put(Constants.KEY_PATIENT_REFERENCE,
                !Objects.isNull(response.get(Constants.FHIR_RESOURCE_PATIENT)) &&
                        !response.get(Constants.FHIR_RESOURCE_PATIENT).isEmpty() ?
                        response.get(Constants.FHIR_RESOURCE_PATIENT).getFirst() :
                        fhirUtils.getIdFromReference(medicalReviewTBDTO.getEncounter().getPatientReference()));
        return responseMap;

    }

}
