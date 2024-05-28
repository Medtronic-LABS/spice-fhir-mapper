package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.IQuery;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.CodeDetailsConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.BirthHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabourDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MotherDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MotherNeonateDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NeonateDTO;

import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.LabourService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.CodeDetailsConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabourDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MotherDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MotherNeonateDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NeonateDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.LabourService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

/**
 * Implementation of the {@code LabourService} interface.
 * Provides functionality related to labor and delivery.
 *
 * @author Nanthinee sugumar created on April 25, 2024
 */
@Service
public class LabourServiceImpl implements LabourService {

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
     * Creates a medical review for a labour.
     *
     * @param labourDTO The LabourDTO object containing information about the labour.
     */
    public void createLabourMedicalReview(LabourDTO labourDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        createPatient(labourDTO.getEncounter(), bundle);
        labourDTO.setVisitNumber(labourDTO.getEncounter().getVisitNumber());
        String encounter = fhirAssessmentMapper.createEncounter(labourDTO.getEncounter(), bundle,
                Constants.PREGNANCY_ANC_LABOUR_MEDICAL_REVIEW, null);
        labourDTO.getEncounter().setId(encounter);
        String urlSign = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL);
        Observation observation = fhirAssessmentMapper.setObservation(labourDTO.getEncounter(),
                Constants.PREGNANCY_ANC_LABOUR_MEDICAL_REVIEW, Constants.PREGNANCY_ANC_LABOUR_MEDICAL_REVIEW);

        fhirAssessmentMapper.createObservationComponent(labourDTO.getDateAndTimeOfDelivery(),
                CodeDetailsConstants.DATE_AND_TIME_OF_DELIVERY,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(labourDTO.getDateAndTimeOfLabourOnset(),
                CodeDetailsConstants.DATE_AND_TIME_OF_LABOUR_ONSET,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(labourDTO.getDeliveryType(),
                CodeDetailsConstants.DELIVERY_TYPE,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(labourDTO.getDeliveryBy(),
                CodeDetailsConstants.DELIVERY_BY,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(labourDTO.getDeliveryAt(),
                CodeDetailsConstants.DELIVERY_AT,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(labourDTO.getDeliveryStatus(),
                CodeDetailsConstants.DELIVERY_STATUS,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(labourDTO.getNoOfNeoNates(),
                CodeDetailsConstants.NO_OF_NEONATES,
                observation.getComponent());

        patientService.updatePregnancyStatus(bundle,
                Boolean.FALSE,
                labourDTO.getEncounter().getProvenance(),
                labourDTO.getEncounter().getPatientId());

        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL), Bundle.HTTPVerb.POST,
                observation, bundle, labourDTO.getEncounter().getProvenance());
        labourDTO.getEncounter().setPatientReference(
                fhirUtils.getIdFromResourceUrl(labourDTO.getEncounter().getPatientReference()));
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        labourDTO.setId(!Objects.isNull(response.get(String.valueOf(ResourceType.Encounter))) &&
                !response.get(String.valueOf(ResourceType.Encounter)).isEmpty() ?
                response.get(String.valueOf(ResourceType.Encounter)).getFirst() : null);
        labourDTO.setPatientReference(
                !Objects.isNull(response.get(String.valueOf(ResourceType.Patient))) &&
                        !response.get(String.valueOf(ResourceType.Patient)).isEmpty() ?
                        response.get(String.valueOf(ResourceType.Patient)).getFirst() :
                        fhirUtils.getIdFromReference(labourDTO.getEncounter().getPatientReference()));

    }

    /**
     * Creates a medical review for a mother.
     *
     * @param motherDTO The MotherDTO object containing information about the mother.
     */
    public void createMotherMedicalReview(MotherDTO motherDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        createPatient(motherDTO.getEncounter(), bundle);
        motherDTO.setVisitNumber(motherDTO.getEncounter().getVisitNumber());
        String encounter = fhirAssessmentMapper.createEncounter(motherDTO.getEncounter(), bundle,
                Constants.PREGNANCY_ANC_MOTHER_MEDICAL_REVIEW, null);
        motherDTO.getEncounter().setId(encounter);
        String urlSign = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL);
        Observation observation = fhirAssessmentMapper.setObservation(motherDTO.getEncounter(),
                Constants.PREGNANCY_ANC_MOTHER_MEDICAL_REVIEW, Constants.PREGNANCY_ANC_MOTHER_MEDICAL_REVIEW);

        Observation signs = fhirAssessmentMapper.createSignObservation(motherDTO.getSigns(), motherDTO.getEncounter().getPatientReference(),
                motherDTO.getEncounter().getId(), Constants.SIGNS);
        if (!Objects.isNull(signs)) {
            String signsRef = fhirAssessmentMapper.addObservationToBundle(signs, bundle,
                    motherDTO.getEncounter().getProvenance());
            observation.addHasMember(new Reference(signsRef));
        }

        fhirAssessmentMapper.createObservationComponent(motherDTO.getGeneralConditions(),
                CodeDetailsConstants.GENERAL_CONDITION_OF_MOTHER,
                observation.getComponent());

        fhirAssessmentMapper.setQuantityToObservation(observation,
                new Quantity(motherDTO.getTtDoseTaken()),
                Constants.TTDOSE);

        fhirAssessmentMapper.createObservationComponent(motherDTO.getStateOfPerineum(),
                CodeDetailsConstants.STATE_OF_THE_PERINEUM,
                observation.getComponent());

        Observation riskFactors = fhirAssessmentMapper.createSignObservation(motherDTO.getRiskFactors(),
                motherDTO.getEncounter().getPatientReference(),
                motherDTO.getEncounter().getId(), Constants.RISK_FACTORS);
        if (!Objects.isNull(riskFactors)) {
            String riskFactorsRef = fhirAssessmentMapper.addObservationToBundle(riskFactors, bundle, motherDTO.getEncounter().getProvenance());
            observation.addHasMember(new Reference(riskFactorsRef));
        }

        Observation status = fhirAssessmentMapper.createSignObservation(motherDTO.getStatus(),
                motherDTO.getEncounter().getPatientReference(),
                motherDTO.getEncounter().getId(), Constants.STATUS);
        if (!Objects.isNull(status)) {
            String statusRef = fhirAssessmentMapper.addObservationToBundle(status, bundle, motherDTO.getEncounter().getProvenance());
            observation.addHasMember(new Reference(statusRef));
        }

        fhirAssessmentMapper.createObservationComponent(motherDTO.getTear(),
                CodeDetailsConstants.TEAR,
                observation.getComponent());

        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL),
                Bundle.HTTPVerb.POST,
                observation,
                bundle,
                motherDTO.getEncounter().getProvenance());
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        response.get(String.valueOf(ResourceType.Encounter));
        motherDTO.setId(!Objects.isNull(response.get(String.valueOf(ResourceType.Encounter)))
                && !response.get(String.valueOf(ResourceType.Encounter)).isEmpty()
                ? response.get(String.valueOf(ResourceType.Encounter)).getFirst()
                : null);

    }

    /**
     * Creates a medical review for a neonate.
     *
     * @param neonateDTO The NeonateDTO object containing information about the neonate.
     */
    public void createNeonateMedicalReview(NeonateDTO neonateDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        createPatient(neonateDTO.getEncounter(), bundle);
        neonateDTO.setVisitNumber(neonateDTO.getEncounter().getVisitNumber());
        String encounter = fhirAssessmentMapper.createEncounter(neonateDTO.getEncounter(), bundle,
                Constants.PREGNANCY_ANC_NEONATE_MEDICAL_REVIEW, null);
        neonateDTO.getEncounter().setId(encounter);
        String urlSign = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL);
        Observation observation = fhirAssessmentMapper.setObservation(neonateDTO.getEncounter(),
                Constants.PREGNANCY_ANC_NEONATE_MEDICAL_REVIEW, Constants.PREGNANCY_ANC_NEONATE_MEDICAL_REVIEW);
        
        Observation signs = fhirAssessmentMapper.createSignObservation(neonateDTO.getSigns(), neonateDTO.getEncounter().getPatientReference(),
                neonateDTO.getEncounter().getId(), Constants.SIGNS);
        if (!Objects.isNull(signs)) {
            String signsRef = fhirAssessmentMapper.addObservationToBundle(signs, bundle,
                    neonateDTO.getEncounter().getProvenance());
            observation.addHasMember(new Reference(signsRef));
        }

        fhirAssessmentMapper.createObservationComponent(neonateDTO.getNeonateOutcome(),
                CodeDetailsConstants.NEONATE_OUTCOME,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(neonateDTO.getBirthWeight(),
                CodeDetailsConstants.BIRTHWEIGHT,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(neonateDTO.getGender(),
                CodeDetailsConstants.GENDER,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(neonateDTO.getGestationalAge(),
                CodeDetailsConstants.GESTATIONAL_AGE,
                observation.getComponent());

        Observation apgarScoreOneMinute = fhirAssessmentMapper.createApgarOneMinuteObservationComponent(neonateDTO.getApgarScoreOneMinuteDTO(), neonateDTO.getEncounter().getPatientReference(),
                neonateDTO.getEncounter().getId(), Constants.APGAR_SCORE_ONE_MINUTE);
        if (!Objects.isNull(apgarScoreOneMinute)) {
            String apgarScoreRef = fhirAssessmentMapper.addObservationToBundle(apgarScoreOneMinute, bundle,
                    neonateDTO.getEncounter().getProvenance());
            observation.addHasMember(new Reference(apgarScoreRef));

        }

        Observation apgarScoreFiveMinute = fhirAssessmentMapper.createApgarFiveMinuteObservationComponent(neonateDTO.getApgarScoreFiveMinuteDTO(), neonateDTO.getEncounter().getPatientReference(),
                neonateDTO.getEncounter().getId(), Constants.APGAR_SCORE_FIVE_MINUTE);
        if (!Objects.isNull(apgarScoreFiveMinute)) {
            String apgarScoreRef = fhirAssessmentMapper.addObservationToBundle(apgarScoreFiveMinute, bundle,
                    neonateDTO.getEncounter().getProvenance());
            observation.addHasMember(new Reference(apgarScoreRef));
        }

        Observation apgarScoreTenMinute = fhirAssessmentMapper.createApgarTenMinuteObservationComponent(neonateDTO.getApgarScoreTenMinuteDTO(), neonateDTO.getEncounter().getPatientReference(),
                neonateDTO.getEncounter().getId(), Constants.APGAR_SCORE_TEN_MINUTE);
        if (!Objects.isNull(apgarScoreTenMinute)) {
            String apgarScoreRef = fhirAssessmentMapper.addObservationToBundle(apgarScoreTenMinute, bundle,
                    neonateDTO.getEncounter().getProvenance());
            observation.addHasMember(new Reference(apgarScoreRef));
        }

        fhirAssessmentMapper.createObservationComponent(neonateDTO.getStateOfBaby(),
                CodeDetailsConstants.STATE_OF_BABY,
                observation.getComponent());

        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL), Bundle.HTTPVerb.POST,
                observation, bundle, neonateDTO.getEncounter().getProvenance());
        neonateDTO.getEncounter().setPatientReference(
                fhirUtils.getIdFromResourceUrl(neonateDTO.getEncounter().getPatientReference()));
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        neonateDTO.setId(!Objects.isNull(response.get(String.valueOf(ResourceType.Encounter))) &&
                !response.get(String.valueOf(ResourceType.Encounter)).isEmpty() ?
                response.get(String.valueOf(ResourceType.Encounter)).getFirst() : null);
        neonateDTO.setPatientReference(
                !Objects.isNull(response.get(String.valueOf(ResourceType.Patient))) &&
                        !response.get(String.valueOf(ResourceType.Patient)).isEmpty() ?
                        response.get(String.valueOf(ResourceType.Patient)).getFirst() :
                        fhirUtils.getIdFromReference(neonateDTO.getEncounter().getPatientReference()));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public MotherNeonateDTO createLabourMotherAndNeonateMedicalReview(MotherNeonateDTO motherNeonateDTO) {
        createMotherMedicalReview(motherNeonateDTO.getMotherDTO());
        createNeonateMedicalReview(motherNeonateDTO.getNeonateDTO());
        createLabourMedicalReview(motherNeonateDTO.getLabourDTO());
        return motherNeonateDTO;
    }

    /**
     * Sets the labour details from a FHIR Bundle object to a LabourDTO object.
     *
     * @param bundle    The FHIR Bundle object containing labour details.
     * @param labourDTO The LabourDTO object to which labour details will be set.
     */
    private void setLabourDetails(Bundle bundle, LabourDTO labourDTO) {
        bundle.getEntry().forEach(entry -> {
            String resourceType = String.valueOf(entry.getResource().getResourceType());
            if (String.valueOf(ResourceType.Encounter).equals(resourceType)) {
                Encounter encounter = (Encounter) entry.getResource();
                encounter.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem())) {
                        labourDTO.setPatientStatus(identifier.getValue());
                    } else if (FhirIdentifierConstants.VISIT_NUMBER_SYSTEM_URL.equals(identifier.getSystem())) {
                        labourDTO.setVisitNumber(Integer.parseInt(identifier.getValue()));
                    }
                });
            }
            if (String.valueOf(ResourceType.Observation).equals(resourceType)) {
                Observation observation = (Observation) entry.getResource();
                observation.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {
                        if (Constants.PREGNANCY_ANC_LABOUR_MEDICAL_REVIEW.equals(identifier.getValue())) {
                            observation.getComponent().forEach(component -> {
                                if (Constants.DATE_AND_TIME_OF_DELIVERY.equals(component.getCode().getText())) {
                                    labourDTO.setDateAndTimeOfDelivery(component.getValueDateTimeType().getValue());
                                }
                            });

                            observation.getComponent().forEach(component -> {
                                if (Constants.DATE_AND_TIME_OF_LABOUR_ONSET.equals(component.getCode().getText())) {
                                    labourDTO.setDateAndTimeOfLabourOnset(component.getValueDateTimeType().getValue());

                                }
                            });

                            observation.getComponent().forEach(component -> {
                                if (Constants.DELIVERY_TYPE.equals(component.getCode().getText())) {
                                    labourDTO.setDeliveryType(component.getValueCodeableConcept().getText());

                                }
                            });
                        }
                    }
                });

            }
        });
    }

    /**
     * Sets the mother details from a FHIR Bundle object to a MotherDTO object.
     *
     * @param bundle    The FHIR Bundle object containing mother details.
     * @param motherDTO The MotherDTO object to which mother details will be set.
     */
    private void setMotherDetails(Bundle bundle, MotherDTO motherDTO) {
        bundle.getEntry().forEach(entry -> {
            String resourceType = String.valueOf(entry.getResource().getResourceType());
            if (String.valueOf(ResourceType.Encounter).equals(resourceType)) {
                Encounter encounter = (Encounter) entry.getResource();
                encounter.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem())) {
                        motherDTO.setPatientStatus(identifier.getValue());
                    } else if (FhirIdentifierConstants.VISIT_NUMBER_SYSTEM_URL.equals(identifier.getSystem())) {
                        motherDTO.setVisitNumber(Integer.parseInt(identifier.getValue()));
                    }
                });
            }
            if (String.valueOf(ResourceType.Observation).equals(resourceType)) {
                Observation observation = (Observation) entry.getResource();
                observation.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {

                        if (Constants.PREGNANCY_ANC_MOTHER_MEDICAL_REVIEW.equals(identifier.getValue())) {
                            motherDTO.setStatus(getSignsFromObservation(observation, Map.of()));

                            observation.getComponent().forEach(component -> {
                                if (Constants.TEAR.equals(component.getCode().getText())) {
                                    motherDTO.setTear(component.getValueCodeableConcept().getText());
                                }
                            });

                            observation.getComponent().forEach(component -> {
                                if (Constants.STATE_OF_THE_PERINEUM.equals(component.getCode().getText())) {
                                    motherDTO.setStateOfPerineum(component.getValueCodeableConcept().getText());
                                }
                            });

                            observation.getComponent().forEach(component -> {
                                if (Constants.GENERAL_CONDITION_OF_MOTHER.equals(component.getCode().getText())) {
                                    motherDTO.setGeneralConditions(component.getValueCodeableConcept().getText());

                                }
                            });
                        }

                    }
                });

            }
        });
    }

    /**
     * Sets the neonate details from a FHIR Bundle object to a NeonateDTO object.
     *
     * @param bundle     The FHIR Bundle object containing neonate details.
     * @param neonateDTO The NeonateDTO object to which neonate details will be set.
     */
    public void setNeonateDetails(Bundle bundle, NeonateDTO neonateDTO) {
        bundle.getEntry().forEach(entry -> {
            String resourceType = String.valueOf(entry.getResource().getResourceType());
            if (String.valueOf(ResourceType.Encounter).equals(resourceType)) {
                Encounter encounter = (Encounter) entry.getResource();
                encounter.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem())) {
                        neonateDTO.setPatientStatus(identifier.getValue());
                    } else if (FhirIdentifierConstants.VISIT_NUMBER_SYSTEM_URL.equals(identifier.getSystem())) {
                        neonateDTO.setVisitNumber(Integer.parseInt(identifier.getValue()));
                    }
                });
            }
            if (String.valueOf(ResourceType.Observation).equals(resourceType)) {
                Observation observation = (Observation) entry.getResource();
                observation.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {

                        if (Constants.PREGNANCY_ANC_NEONATE_MEDICAL_REVIEW.equals(identifier.getValue())) {
                            neonateDTO.setSigns(getSignsFromObservation(observation, Map.of()));

                            observation.getComponent().forEach(component -> {
                                if (Constants.NEONATE_OUTCOME.equals(component.getCode().getText())) {
                                    neonateDTO.setNeonateOutcome(component.getValueCodeableConcept().getText());
                                }
                            });

                            observation.getComponent().forEach(component -> {
                                if (Constants.GENDER.equals(component.getCode().getText())) {
                                    neonateDTO.setGender(component.getValueCodeableConcept().getText());
                                }
                            });

                            observation.getComponent().forEach(component -> {
                                if (Constants.BIRTHWEIGHT.equals(component.getCode().getText())) {
                                    neonateDTO.setBirthWeight(component.getValueCodeableConcept().getText());

                                }
                            });

                            observation.getComponent().forEach(component -> {
                                if (Constants.STATE_OF_BABY.equals(component.getCode().getText())) {
                                    neonateDTO.setStateOfBaby(component.getValueCodeableConcept().getText());
                                }
                            });

                            observation.getComponent().forEach(component -> {
                                if ((Constants.GESTATIONAL_AGE.equals(component.getCode().getText()))) {
                                    neonateDTO.setGestationalAge(component.getValueQuantity().getValue().intValue());
                                }

                            });

                            observation.getComponent().forEach(component -> {
                                if ((Constants.GESTATIONAL_AGE.equals(component.getCode().getText()))) {
                                    neonateDTO.setGestationalAge(component.getValueQuantity().getValue().intValue());

                                }
                            });
                        }
                        if (Constants.APGAR_SCORE_FIVE_MINUTE.equals(identifier.getValue())) {
                            observation.getComponent().forEach(component -> {
                                if ((Constants.TOTAL.equals(component.getCode().getText()))) {
                                    neonateDTO.setTotal(component.getValueQuantity().getValue().intValue());
                                }
                            });
                        }
                    }
                });
            }
        });
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public MotherNeonateDTO getLabourMotherAndNeonateDetails(String motherId, String labourId, String neonateId) {
        Bundle bundleMother = getEncounterDetails(motherId, Boolean.TRUE);
        Bundle bundleLabour = getEncounterDetails(labourId, Boolean.TRUE);
        Bundle bundleNeonate = getEncounterDetails(neonateId, Boolean.TRUE);
        MotherNeonateDTO motherNeonateDTO = new MotherNeonateDTO();
        MotherDTO motherDTO = new MotherDTO();
        LabourDTO labourDTO = new LabourDTO();
        NeonateDTO neonateDTO = new NeonateDTO();
        setMotherDetails(bundleMother, motherDTO);
        setLabourDetails(bundleLabour, labourDTO);
        setNeonateDetails(bundleNeonate, neonateDTO);
        motherNeonateDTO.setMotherDTO(motherDTO);
        motherNeonateDTO.setLabourDTO(labourDTO);
        motherNeonateDTO.setNeonateDTO(neonateDTO);
        return motherNeonateDTO;
    }

    /**
     * Get Birth-History Details
     *
     * @param encounterId encounter id
     * @return BirthHistoryDTO Details
     */
    @Override
    public BirthHistoryDTO getBirthHistory(String encounterId) {
        Bundle bundle = getEncounterDetails(encounterId, true);
        BirthHistoryDTO birthHistoryDTO = new BirthHistoryDTO();
        bundle.getEntry().forEach(entry -> {
            if (entry.getResource() instanceof Observation observation) {
                observation.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {

                        if (Constants.SIGNS.equals(identifier.getValue())) {
                            if (observation.getComponent()
                                    .stream()
                                    .map(component -> component.getCode().getText())
                                    .anyMatch(sign -> sign.equals(Constants.DIFFICULTY_BREATHING) ||
                                            sign.equals(Constants.RESCUSSITATED_PROBLEM))) {
                                List<String> breathingProblems = getBreathingProblemsFromObservation(observation);
                                birthHistoryDTO.setBreathingProblem(breathingProblems);
                            }

                        }
                        if (Constants.PREGNANCY_ANC_NEONATE_MEDICAL_REVIEW.equals(identifier.getValue())) {
                            observation.getComponent().forEach(component -> {
                                if (Constants.BIRTHWEIGHT.equals(component.getCode().getText())) {
                                    birthHistoryDTO.setBirthWeight(component.getValueCodeableConcept().getText());

                                }
                            });
                            observation.getComponent().forEach(component -> {
                                if ((Constants.GESTATIONAL_AGE.equals(component.getCode().getText()))) {
                                    birthHistoryDTO.setGestationalAge(component.getValueQuantity().getValue().intValue());
                                }
                            });
                        }
                    }
                });
            }
        });

        return birthHistoryDTO;
    }

    /**
     * Get Breathing problems Details
     *
     * @param observation Observation
     * @return List<String>
     */
    private List<String> getBreathingProblemsFromObservation(Observation observation) {

        return observation.getComponent()
                .stream()
                .map(component -> component.getCode().getText())
                .filter(signs-> signs.equals(Constants.DIFFICULTY_BREATHING) || signs.equals(Constants.RESCUSSITATED_PROBLEM))
                .collect(Collectors.toList());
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
     * @param mappingValues Fields
     * @return List of signs
     */
    private List<String> getSignsFromObservation(Observation observation, Map<String, String> mappingValues) {
        return observation.getComponent()
                .stream()
                .map(component -> component.getCode().getText())
                .collect(Collectors.toList());
    }
}