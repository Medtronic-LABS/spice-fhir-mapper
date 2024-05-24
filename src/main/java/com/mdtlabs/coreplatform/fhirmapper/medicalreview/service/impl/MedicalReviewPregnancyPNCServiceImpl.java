package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.IQuery;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Identifier;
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
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncChildMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncMotherMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.MedicalReviewPregnancyPNCService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

/**
 * Implementation of the MedicalReviewService interface.
 * This class provides methods to handle medical review-related operations.
 *
 * @author Nandhakumar created on Mar 27, 2024
 */
@Service
public class MedicalReviewPregnancyPNCServiceImpl implements MedicalReviewPregnancyPNCService {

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
     * Get Encounter using EncounterId
     *
     * @param id encounter id
     * @return Bundle Object
     */
    private Bundle getEncounterDetails(String id, boolean includeObservation) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        IQuery<?> query = client.search().forResource(Encounter.class).where(Encounter.RES_ID.exactly().identifier(id));
        if (includeObservation) {
            query = query.revInclude(Observation.INCLUDE_ENCOUNTER);
        }
        return query.returnBundle(Bundle.class).execute();
    }

    /**
     * Get Signs from Observation
     *
     * @param observation   Observation Object
     * @param mappingValues Fields
     * @return List of signs
     */
    private List<String> getSignsFromObservation(Observation observation, Map<String, String> mappingValues) {
        return observation.getComponent().stream().map(component -> component.getCode().getText())
                .collect(Collectors.toList());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> savePncMedicalReview(PncMedicalReviewDTO pncMedicalReviewDTO) {
        Map<String, String> response = createPncMotherReview(pncMedicalReviewDTO.getPncMother());
        createPncChildReview(pncMedicalReviewDTO.getPncChild(),
                pncMedicalReviewDTO.getPncMother().getId(), response);
        return response;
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
     * Create Pnc MedicalReview for Mother
     *
     * @param pncMedicalReviewDTO pnc Medical Review Details
     */
    private Map<String, String> createPncMotherReview(PncMotherMedicalReviewDTO pncMedicalReviewDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        createPatient(pncMedicalReviewDTO.getEncounter(), bundle);
        pncMedicalReviewDTO.setVisitNumber(pncMedicalReviewDTO.getEncounter().getVisitNumber());
        String encounter = fhirAssessmentMapper.createEncounter(pncMedicalReviewDTO.getEncounter(), bundle,
                Constants.PNC_MOTHER_MEDICAL_REVIEW, null);
        pncMedicalReviewDTO.getEncounter().setId(encounter);
        String urlSign = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL);
        Observation observation = fhirAssessmentMapper.setObservation(pncMedicalReviewDTO.getEncounter(),
                Constants.PNC_MOTHER_MEDICAL_REVIEW, Constants.PNC_MOTHER_MEDICAL_REVIEW);
        Observation presentingComplains = fhirAssessmentMapper.createSignsObservation(
                pncMedicalReviewDTO.getPresentingComplaints(), pncMedicalReviewDTO.getEncounter().getPatientReference(),
                pncMedicalReviewDTO.getEncounter().getId(), Constants.PRESENTING_COMPLAINTS,
                pncMedicalReviewDTO.getPresentingComplaintsNotes());
        if (!Objects.isNull(presentingComplains)) {
            observation.addHasMember(new Reference(
                    fhirAssessmentMapper.addObservationToBundle(presentingComplains, bundle,
                            pncMedicalReviewDTO.getEncounter().getProvenance())));
        }
        Observation systemicExamination = fhirAssessmentMapper.createSignsObservation(
                pncMedicalReviewDTO.getSystemicExaminations(), pncMedicalReviewDTO.getEncounter().getPatientReference(),
                pncMedicalReviewDTO.getEncounter().getId(), Constants.SYSTEMIC_EXAMINATIONS,
                pncMedicalReviewDTO.getSystemicExaminationsNotes());
        if (!Objects.isNull(systemicExamination)) {
            observation.addHasMember(new Reference(
                    fhirAssessmentMapper.addObservationToBundle(systemicExamination, bundle,
                            pncMedicalReviewDTO.getEncounter().getProvenance())));
        }
        if (!Objects.isNull(pncMedicalReviewDTO.getBreastCondition()) ||
                !Objects.isNull(pncMedicalReviewDTO.getInvolutionsOfTheUterus())) {
            createSystemicExaminationQuestion(pncMedicalReviewDTO, observation, bundle);
        }
        patientService.updatePregnancyStatus(bundle,
                Boolean.FALSE,
                pncMedicalReviewDTO.getEncounter().getProvenance(),
                pncMedicalReviewDTO.getEncounter().getPatientId());
        fhirAssessmentMapper.createObservationComponent(pncMedicalReviewDTO.getIsMotherAlive(), Constants.MOTHER_ALIVE,
                observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(pncMedicalReviewDTO.getClinicalNotes(),
                Constants.CLINICAL_NOTES, observation.getComponent());
        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL), Bundle.HTTPVerb.POST,
                observation, bundle, pncMedicalReviewDTO.getEncounter().getProvenance());
        pncMedicalReviewDTO.getEncounter().setPatientReference(
                fhirUtils.getIdFromResourceUrl(pncMedicalReviewDTO.getEncounter().getPatientReference()));
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        Map<String, String> responseMap = new HashMap<>();
        responseMap.put(Constants.KEY_ENCOUNTER_ID, !Objects.isNull(response.get(String.valueOf(ResourceType.Encounter))) &&
                !response.get(String.valueOf(ResourceType.Encounter)).isEmpty() ?
                response.get(String.valueOf(ResourceType.Encounter)).getFirst() : null);
        responseMap.put(Constants.KEY_PATIENT_REFERENCE,
                !Objects.isNull(response.get(String.valueOf(ResourceType.Patient))) &&
                        !response.get(String.valueOf(ResourceType.Patient)).isEmpty() ?
                        response.get(String.valueOf(ResourceType.Patient)).getFirst() :
                        fhirUtils.getIdFromReference(pncMedicalReviewDTO.getEncounter().getPatientReference()));
        return responseMap;
    }

    /**
     * Create Systemic Examination Other question
     *
     * @param pncMedicalReviewDTO Review Details
     * @param observation         Observation
     * @param bundle              Bundle object
     */
    private void createSystemicExaminationQuestion(PncMotherMedicalReviewDTO pncMedicalReviewDTO,
                                                   Observation observation, Bundle bundle) {
        Observation observationPncSystem = fhirAssessmentMapper.setObservation(pncMedicalReviewDTO.getEncounter(),
                Constants.PNC_MOTHER_SYSTEMIC_EXAMINATION, Constants.PNC_MOTHER_SYSTEMIC_EXAMINATION);
        fhirAssessmentMapper.createObservationComponent(pncMedicalReviewDTO.getBreastCondition(),
                Constants.BREAST_CONDITION, observationPncSystem.getComponent());
        fhirAssessmentMapper.createObservationComponent(pncMedicalReviewDTO.getBreastConditionNotes(),
                Constants.BREAST_CONDITION_NOTES, observationPncSystem.getComponent());
        fhirAssessmentMapper.createObservationComponent(pncMedicalReviewDTO.getInvolutionsOfTheUterus(),
                Constants.INVOLUTIONS_OF_THE_UTERUS, observationPncSystem.getComponent());
        fhirAssessmentMapper.createObservationComponent(pncMedicalReviewDTO.getInvolutionsOfTheUterusNotes(),
                Constants.INVOLUTIONS_OF_THE_UTERUS_NOTES, observationPncSystem.getComponent());
        observation.addHasMember(new Reference(fhirAssessmentMapper.addObservationToBundle(observationPncSystem, bundle,
                pncMedicalReviewDTO.getEncounter().getProvenance())));
    }

    /**
     * Create Pnc MedicalReview for Child
     *
     * @param pncMedicalReviewDTO pnc Medical Review Details
     */
    private void createPncChildReview(PncChildMedicalReviewDTO pncMedicalReviewDTO, String motherEncounterId, Map<String, String> responseMap) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        //Create Patient
        createPatient(pncMedicalReviewDTO.getEncounter(), bundle);
        pncMedicalReviewDTO.setVisitNumber(pncMedicalReviewDTO.getEncounter().getVisitNumber());
        String encounter = fhirAssessmentMapper.createEncounter(pncMedicalReviewDTO.getEncounter(), bundle,
                Constants.PNC_CHILD_MEDICAL_REVIEW, motherEncounterId);
        pncMedicalReviewDTO.getEncounter().setId(encounter);

        String urlSign = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL);
        Observation observation = fhirAssessmentMapper.setObservation(pncMedicalReviewDTO.getEncounter(),
                Constants.PNC_CHILD_MEDICAL_REVIEW, Constants.PNC_CHILD_MEDICAL_REVIEW);

        Observation presentingComplains = fhirAssessmentMapper.createSignsObservation(
                pncMedicalReviewDTO.getPresentingComplaints(), pncMedicalReviewDTO.getEncounter().getPatientReference(),
                pncMedicalReviewDTO.getEncounter().getId(), Constants.PRESENTING_COMPLAINTS,
                pncMedicalReviewDTO.getPresentingComplaintsNotes());
        if (!Objects.isNull(presentingComplains)) {
            observation.addHasMember(new Reference(
                    fhirAssessmentMapper.addObservationToBundle(presentingComplains, bundle,
                            pncMedicalReviewDTO.getEncounter().getProvenance())));
        }

        Observation systemicExamination = fhirAssessmentMapper.createSignsObservation(
                pncMedicalReviewDTO.getPhysicalExaminations(), pncMedicalReviewDTO.getEncounter().getPatientReference(),
                pncMedicalReviewDTO.getEncounter().getId(), Constants.PHYSICAL_EXAMINATIONS, pncMedicalReviewDTO.getPhysicalExaminationNotes());
        if (!Objects.isNull(systemicExamination)) {
            observation.addHasMember(new Reference(
                    fhirAssessmentMapper.addObservationToBundle(systemicExamination, bundle,
                            pncMedicalReviewDTO.getEncounter().getProvenance())));
        }

        if (!Objects.isNull(pncMedicalReviewDTO.getBreastFeeding()) ||
                !Objects.isNull(pncMedicalReviewDTO.getCongenitalDetect()) ||
                !Objects.isNull(pncMedicalReviewDTO.getCordExamination())) {
            createPhysicalExaminationQuestion(pncMedicalReviewDTO, observation, bundle);
        }
        fhirAssessmentMapper.createObservationComponent(pncMedicalReviewDTO.getIsChildAlive(), Constants.CHILD_ALIVE,
                observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(pncMedicalReviewDTO.getClinicalNotes(),
                Constants.CLINICAL_NOTES, observation.getComponent());
        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL), Bundle.HTTPVerb.POST,
                observation, bundle, pncMedicalReviewDTO.getEncounter().getProvenance());
        pncMedicalReviewDTO.getEncounter().setPatientReference(
                fhirUtils.getIdFromResourceUrl(pncMedicalReviewDTO.getEncounter().getPatientReference()));
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        responseMap.put(Constants.KEY_CHILD_ENCOUNTER_ID, !Objects.isNull(response.get(String.valueOf(ResourceType.Encounter))) &&
                !response.get(String.valueOf(ResourceType.Encounter)).isEmpty() ?
                response.get(String.valueOf(ResourceType.Encounter)).getFirst() : null);
        responseMap.put(Constants.KEY_CHILD_PATIENT_REFERENCE,
                !Objects.isNull(response.get(String.valueOf(ResourceType.Patient))) &&
                        !response.get(String.valueOf(ResourceType.Patient)).isEmpty() ?
                        response.get(String.valueOf(ResourceType.Patient)).getFirst() :
                        fhirUtils.getIdFromReference(pncMedicalReviewDTO.getEncounter().getPatientReference()));
    }


    /**
     * Create Physical Examination Other question
     *
     * @param pncMedicalReviewDTO Review Details
     * @param observation         Observation
     * @param bundle              Bundle object
     */
    private void createPhysicalExaminationQuestion(PncChildMedicalReviewDTO pncMedicalReviewDTO,
                                                   Observation observation, Bundle bundle) {
        Observation observationPncSystem = fhirAssessmentMapper.setObservation(pncMedicalReviewDTO.getEncounter(),
                Constants.PNC_CHILD_PHYSICAL_EXAMINATIONS, Constants.PNC_CHILD_PHYSICAL_EXAMINATIONS);
        fhirAssessmentMapper.createObservationComponent(pncMedicalReviewDTO.getBreastFeeding(),
                Constants.BREAST_FEEDING, observationPncSystem.getComponent());
        fhirAssessmentMapper.createObservationComponent(pncMedicalReviewDTO.getExclusiveBreastFeeding(),
                Constants.EXCLUSIVE_BREAST_FEEDING, observationPncSystem.getComponent());
        fhirAssessmentMapper.createObservationComponent(pncMedicalReviewDTO.getCongenitalDetect(),
                Constants.CONGENITAL_DETECT, observationPncSystem.getComponent());
        fhirAssessmentMapper.createObservationComponent(pncMedicalReviewDTO.getCordExamination(),
                Constants.CORD_EXAMINATION, observationPncSystem.getComponent());
        observation.addHasMember(new Reference(fhirAssessmentMapper.addObservationToBundle(observationPncSystem, bundle,
                pncMedicalReviewDTO.getEncounter().getProvenance())));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PncMedicalReviewDTO getPNCMedicalReviewDetails(String motherId, String childId) {
        Bundle bundleMother = getEncounterDetails(motherId, Boolean.TRUE);
        Bundle bundleChild = getEncounterDetails(childId, Boolean.TRUE);
        PncMedicalReviewDTO pncMedicalReviewDTO = new PncMedicalReviewDTO();
        PncMotherMedicalReviewDTO pncMotherMedicalReviewDTO = new PncMotherMedicalReviewDTO();
        PncChildMedicalReviewDTO pncChildMedicalReviewDTO = new PncChildMedicalReviewDTO();
        setPncMotherReviewDetails(bundleMother, pncMotherMedicalReviewDTO);
        setPncChildReviewDetails(bundleChild, pncChildMedicalReviewDTO);
        pncMedicalReviewDTO.setPncChild(pncChildMedicalReviewDTO);
        pncMedicalReviewDTO.setPncMother(pncMotherMedicalReviewDTO);
        return pncMedicalReviewDTO;
    }

    /**
     * set Pnc Child Details
     *
     * @param bundle                    Bundle Object
     * @param pncMotherMedicalReviewDTO Details DTO
     */
    private void setPncMotherReviewDetails(Bundle bundle, PncMotherMedicalReviewDTO pncMotherMedicalReviewDTO) {
        bundle.getEntry().forEach(entry -> {
            String resourceType = String.valueOf(entry.getResource().getResourceType());
            if (String.valueOf(ResourceType.Encounter).equals(resourceType)) {
                Encounter encounter = (Encounter) entry.getResource();
                pncMotherMedicalReviewDTO.setPatientReference(encounter.getSubject().getReference());
                encounter.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem())) {
                        pncMotherMedicalReviewDTO.setPatientStatus(identifier.getValue());
                    } else if (FhirIdentifierConstants.VISIT_NUMBER_SYSTEM_URL.equals(identifier.getSystem())) {
                        pncMotherMedicalReviewDTO.setVisitNumber(Integer.parseInt(identifier.getValue()));
                    }
                });
            }
            if (String.valueOf(ResourceType.Observation).equals(resourceType)) {
                Observation observation = (Observation) entry.getResource();
                observation.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {
                        if (Constants.PRESENTING_COMPLAINTS.equals(identifier.getValue())) {
                            pncMotherMedicalReviewDTO.setPresentingComplaints(
                                    getSignsFromObservation(observation, Map.of()));
                            pncMotherMedicalReviewDTO.setPresentingComplaintsNotes(
                                    !(observation.getNote().isEmpty()) ? observation.getNote().getFirst().getText() :
                                            null);
                        } else if (Constants.SYSTEMIC_EXAMINATIONS.equals(identifier.getValue())) {
                            pncMotherMedicalReviewDTO.setSystemicExaminations(
                                    getSignsFromObservation(observation, Map.of()));
                            pncMotherMedicalReviewDTO.setSystemicExaminationsNotes(
                                    !(observation.getNote().isEmpty()) ? observation.getNote().getFirst().getText() :
                                            null);
                        } else if (Constants.PNC_MOTHER_MEDICAL_REVIEW.equals(identifier.getValue())) {
                            observation.getComponent().forEach(component -> {
                                if (Constants.CLINICAL_NOTES.equals(component.getCode().getText())) {
                                    pncMotherMedicalReviewDTO.setClinicalNotes(
                                            component.getValueCodeableConcept().getText());
                                } else if (Constants.MOTHER_ALIVE.equals(component.getCode().getText())) {
                                    pncMotherMedicalReviewDTO.setIsMotherAlive(Constants.YES.equalsIgnoreCase(
                                            component.getValueCodeableConcept().getText()));
                                }
                            });
                        }
                        setPncMotherSystemicOtherValues(observation, identifier, pncMotherMedicalReviewDTO);
                    }
                });
            }
        });
    }

    /**
     * set Pnc Child Details
     *
     * @param bundle                   Bundle Object
     * @param pncChildMedicalReviewDTO Details DTO
     */
    private void setPncChildReviewDetails(Bundle bundle, PncChildMedicalReviewDTO pncChildMedicalReviewDTO) {
        bundle.getEntry().forEach(entry -> {
            String resourceType = String.valueOf(entry.getResource().getResourceType());
            if (String.valueOf(ResourceType.Encounter).equals(resourceType)) {
                Encounter encounter = (Encounter) entry.getResource();
                pncChildMedicalReviewDTO.setPatientReference(encounter.getSubject().getReference());
                encounter.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem())) {
                        pncChildMedicalReviewDTO.setPatientStatus(identifier.getValue());
                    } else if (FhirIdentifierConstants.VISIT_NUMBER_SYSTEM_URL.equals(identifier.getSystem())) {
                        pncChildMedicalReviewDTO.setVisitNumber(Integer.parseInt(identifier.getValue()));
                    }
                });
            }
            if (String.valueOf(ResourceType.Observation).equals(resourceType)) {
                Observation observation = (Observation) entry.getResource();
                observation.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {
                        if (Constants.PRESENTING_COMPLAINTS.equals(identifier.getValue())) {
                            pncChildMedicalReviewDTO.setPresentingComplaints(
                                    getSignsFromObservation(observation, Map.of()));
                            pncChildMedicalReviewDTO.setPresentingComplaintsNotes(
                                    !observation.getNote().isEmpty() ? observation.getNote().getFirst().getText() :
                                            null);
                        } else if (Constants.PHYSICAL_EXAMINATIONS.equals(identifier.getValue())) {
                            pncChildMedicalReviewDTO.setPhysicalExaminations(
                                    getSignsFromObservation(observation, Map.of()));
                            pncChildMedicalReviewDTO.setPhysicalExaminationNotes(
                                    !observation.getNote().isEmpty() ? observation.getNote().getFirst().getText() :
                                            null);
                        } else if (Constants.PNC_CHILD_MEDICAL_REVIEW.equals(identifier.getValue())) {
                            observation.getComponent().forEach(component -> {
                                if (Constants.CLINICAL_NOTES.equals(component.getCode().getText())) {
                                    pncChildMedicalReviewDTO.setClinicalNotes(
                                            component.getValueCodeableConcept().getText());
                                }
                                if (Constants.CHILD_ALIVE.equals(component.getCode().getText())) {
                                    pncChildMedicalReviewDTO.setIsChildAlive(Constants.YES.equalsIgnoreCase(
                                            component.getValueCodeableConcept().getText()));
                                }
                            });
                        }
                        setPncChildPhysicalOtherValues(observation, identifier, pncChildMedicalReviewDTO);
                    }
                });
            }
        });
    }

    /**
     * Set PncMother Details from Observation
     *
     * @param observation               Observation Values
     * @param identifier                identifier
     * @param pncMotherMedicalReviewDTO ChildDto
     */
    private void setPncMotherSystemicOtherValues(Observation observation, Identifier identifier,
                                                 PncMotherMedicalReviewDTO pncMotherMedicalReviewDTO) {
        if (Constants.PNC_MOTHER_SYSTEMIC_EXAMINATION.equals(identifier.getValue())) {
            observation.getComponent().forEach(component -> {
                if (Constants.BREAST_CONDITION.equals(component.getCode().getText())) {
                    pncMotherMedicalReviewDTO.setBreastCondition(component.getValueCodeableConcept().getText());
                } else if (Constants.BREAST_CONDITION_NOTES.equals(component.getCode().getText())) {
                    pncMotherMedicalReviewDTO.setBreastConditionNotes(component.getValueCodeableConcept().getText());
                } else if (Constants.INVOLUTIONS_OF_THE_UTERUS.equals(component.getCode().getText())) {
                    pncMotherMedicalReviewDTO.setInvolutionsOfTheUterus(component.getValueCodeableConcept().getText());
                } else if (Constants.INVOLUTIONS_OF_THE_UTERUS_NOTES.equals(component.getCode().getText())) {
                    pncMotherMedicalReviewDTO.setInvolutionsOfTheUterusNotes(
                            component.getValueCodeableConcept().getText());
                }
            });
        }
    }

    /**
     * Set PncChild Details from Observation
     *
     * @param observation              Observation Values
     * @param identifier               identifier
     * @param pncChildMedicalReviewDTO ChildDto
     */
    private void setPncChildPhysicalOtherValues(Observation observation, Identifier identifier,
                                                PncChildMedicalReviewDTO pncChildMedicalReviewDTO) {
        if (Constants.PNC_CHILD_PHYSICAL_EXAMINATIONS.equals(identifier.getValue())) {
            observation.getComponent().forEach(component -> {
                if (Constants.CORD_EXAMINATION.equals(component.getCode().getText())) {
                    pncChildMedicalReviewDTO.setCordExamination(component.getValueCodeableConcept().getText());
                } else if (Constants.CONGENITAL_DETECT.equals(component.getCode().getText())) {
                    pncChildMedicalReviewDTO.setCongenitalDetect(component.getValueCodeableConcept().getText());
                } else if (Constants.BREAST_FEEDING.equals(component.getCode().getText())) {
                    pncChildMedicalReviewDTO.setBreastFeeding(
                            Constants.YES.equalsIgnoreCase(component.getValueCodeableConcept().getText()));
                } else if (Constants.EXCLUSIVE_BREAST_FEEDING.equals(component.getCode().getText())) {
                    pncChildMedicalReviewDTO.setExclusiveBreastFeeding(
                            Constants.YES.equalsIgnoreCase(component.getValueCodeableConcept().getText()));
                }
            });
        }
    }
}
