package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.IQuery;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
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

    public LabourDTO createLabourMedicalReview(MotherNeonateDTO motherNeonateDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        //Create Patient
        if (Objects.isNull(motherNeonateDTO.getPatientReference())) {
            Map<String, String> patientRefDetails = patientService.createPatient(motherNeonateDTO.getPatientId(),
                    bundle, motherNeonateDTO.getEncounter().getProvenance());
            motherNeonateDTO.getEncounter().setMemberId(patientRefDetails.get(Constants.MEMBER_ID));
            motherNeonateDTO.setPatientReference(patientRefDetails.get(Constants.FHIR_RESOURCE_PATIENT));
            motherNeonateDTO.getEncounter().setPatientReference(patientRefDetails.get(Constants.FHIR_RESOURCE_PATIENT));
        } else {
            motherNeonateDTO.setPatientReference(StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT,
                    Constants.FORWARD_SLASH,
                    motherNeonateDTO.getPatientReference()));
        }

        String uuid = fhirUtils.getUniqueId();
        Encounter encounter = fhirAssessmentMapper.setEncounter(new Encounter(),
                motherNeonateDTO.getEncounter(), Constants.PREGNANCY_ANC_LABOUR_MEDICAL_REVIEW);

        motherNeonateDTO.setId(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER,
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                uuid));

        fhirUtils.setBundle(motherNeonateDTO.getId(),
                StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                Bundle.HTTPVerb.POST,
                encounter,
                bundle,
                motherNeonateDTO.getEncounter().getProvenance());

        String urlSign = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL);
        Observation observation = fhirAssessmentMapper.setObservation(motherNeonateDTO.getEncounter(),
                Constants.PREGNANCY_ANC_LABOUR_MEDICAL_REVIEW, Constants.PREGNANCY_ANC_LABOUR_MEDICAL_REVIEW);

        fhirAssessmentMapper.createObservationComponentDate(motherNeonateDTO.getLabourDTO().getDateOfDelivery(),
                CodeDetailsConstants.DATE_OF_DELIVERY,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(motherNeonateDTO.getLabourDTO().getTimeOfDelivery(),
                CodeDetailsConstants.TIME_OF_DELIVERY,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponentDate(motherNeonateDTO.getLabourDTO().getDateOfLabourOnset(),
                CodeDetailsConstants.DATE_OF_LABOUR_ONSET,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(motherNeonateDTO.getLabourDTO().getTimeOfLabourOnset(),
                CodeDetailsConstants.TIME_OF_LABOUR_ONSET,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(motherNeonateDTO.getLabourDTO().getDeliveryType(),
                CodeDetailsConstants.DELIVERY_TYPE,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(motherNeonateDTO.getLabourDTO().getDeliveryBy(),
                CodeDetailsConstants.DELIVERY_BY,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(motherNeonateDTO.getLabourDTO().getDeliveryAt(),
                CodeDetailsConstants.DELIVERY_AT,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(motherNeonateDTO.getLabourDTO().getDeliveryStatus(),
                CodeDetailsConstants.DELIVERY_STATUS,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(motherNeonateDTO.getLabourDTO().getNoOfNeoNates(),
                CodeDetailsConstants.NO_OF_NEONATES,
                observation.getComponent());

        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL),
                Bundle.HTTPVerb.POST,
                observation,
                bundle,
                motherNeonateDTO.getEncounter().getProvenance());
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        response.get(Constants.FHIR_RESOURCE_ENCOUNTER);
        motherNeonateDTO.setId(!Objects.isNull(response.get(Constants.FHIR_RESOURCE_ENCOUNTER))
                && !response.get(Constants.FHIR_RESOURCE_ENCOUNTER).isEmpty()
                ? response.get(Constants.FHIR_RESOURCE_ENCOUNTER).getFirst()
                : null);
        return motherNeonateDTO.getLabourDTO();
    }

    public MotherDTO createMotherMedicalReview(MotherNeonateDTO motherNeonateDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        //Create Patient
        if (Objects.isNull(motherNeonateDTO.getPatientReference())) {
            Map<String, String> patientRefDetails = patientService.createPatient(motherNeonateDTO.getPatientId(),
                    bundle, motherNeonateDTO.getEncounter().getProvenance());
            motherNeonateDTO.getEncounter().setMemberId(patientRefDetails.get(Constants.MEMBER_ID));
            motherNeonateDTO.setPatientReference(patientRefDetails.get(Constants.FHIR_RESOURCE_PATIENT));
            motherNeonateDTO.getEncounter().setPatientReference(patientRefDetails.get(Constants.FHIR_RESOURCE_PATIENT));
        } else {
            motherNeonateDTO.setPatientReference(StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT,
                    Constants.FORWARD_SLASH,
                    motherNeonateDTO.getPatientReference()));
            motherNeonateDTO.getEncounter().setPatientReference(motherNeonateDTO.getPatientReference());
        }

        String uuid = fhirUtils.getUniqueId();
        Encounter encounter = fhirAssessmentMapper.setEncounter(new Encounter(),
                motherNeonateDTO.getEncounter(), Constants.PREGNANCY_ANC_MOTHER_MEDICAL_REVIEW);

        motherNeonateDTO.setId(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER,
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                uuid));

        fhirUtils.setBundle(motherNeonateDTO.getId(),
                StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                Bundle.HTTPVerb.POST,
                encounter,
                bundle,
                motherNeonateDTO.getEncounter().getProvenance());

        String urlSign = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL);
        Observation observation = fhirAssessmentMapper.setObservation(motherNeonateDTO.getEncounter(),
                Constants.PREGNANCY_ANC_MOTHER_MEDICAL_REVIEW, Constants.PREGNANCY_ANC_MOTHER_MEDICAL_REVIEW);

        Observation signs = fhirAssessmentMapper.createPregnancyHistoryObservation(motherNeonateDTO.getMotherDTO().getSigns(), motherNeonateDTO.getEncounter().getPatientReference(),
                motherNeonateDTO.getId(), Constants.SIGNS);
        if (!Objects.isNull(signs)) {
            String signsRef = fhirAssessmentMapper.addObservationToBundle(signs, bundle,
                    motherNeonateDTO.getEncounter().getProvenance());
            observation.addHasMember(new Reference(signsRef));
        }

        fhirAssessmentMapper.createObservationComponent(motherNeonateDTO.getMotherDTO().getGeneralConditions(),
                CodeDetailsConstants.GENERAL_CONDITION_OF_MOTHER,
                observation.getComponent());

        fhirAssessmentMapper.setQuantityToObservation(observation,
                new Quantity(motherNeonateDTO.getMotherDTO().getTtDoseTaken()),
                Constants.TTDOSE);

        fhirAssessmentMapper.createObservationComponent(motherNeonateDTO.getMotherDTO().getStateOfPerineum(),
                CodeDetailsConstants.STATE_OF_THE_PERINEUM,
                observation.getComponent());

        Observation riskFactors = fhirAssessmentMapper.createPregnancyHistoryObservation(motherNeonateDTO.getMotherDTO().getRiskFactors(),
                motherNeonateDTO.getEncounter().getPatientReference(),
                motherNeonateDTO.getId(), Constants.RISK_FACTORS);
        if (!Objects.isNull(riskFactors)) {
            String riskFactorsRef = fhirAssessmentMapper.addObservationToBundle(riskFactors, bundle, motherNeonateDTO.getEncounter().getProvenance());
            observation.addHasMember(new Reference(riskFactorsRef));
        }

        Observation status = fhirAssessmentMapper.createPregnancyHistoryObservation(motherNeonateDTO.getMotherDTO().getStatus(),
                motherNeonateDTO.getEncounter().getPatientReference(),
                motherNeonateDTO.getId(), Constants.STATUS);
        if (!Objects.isNull(status)) {
            String statusRef = fhirAssessmentMapper.addObservationToBundle(status, bundle, motherNeonateDTO.getEncounter().getProvenance());
            observation.addHasMember(new Reference(statusRef));
        }

        fhirAssessmentMapper.createObservationComponent(motherNeonateDTO.getMotherDTO().getTear(),
                CodeDetailsConstants.TEAR,
                observation.getComponent());

        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL),
                Bundle.HTTPVerb.POST,
                observation,
                bundle,
                motherNeonateDTO.getEncounter().getProvenance());
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        response.get(Constants.FHIR_RESOURCE_ENCOUNTER);
        motherNeonateDTO.setId(!Objects.isNull(response.get(Constants.FHIR_RESOURCE_ENCOUNTER))
                && !response.get(Constants.FHIR_RESOURCE_ENCOUNTER).isEmpty()
                ? response.get(Constants.FHIR_RESOURCE_ENCOUNTER).getFirst()
                : null);
        return motherNeonateDTO.getMotherDTO();
    }

    public NeonateDTO createNeonateMedicalReview(MotherNeonateDTO motherNeonateDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        //Create Patient
        if (Objects.isNull(motherNeonateDTO.getPatientReference())) {
            Map<String, String> patientRefDetails = patientService.createPatient(motherNeonateDTO.getPatientId(),
                    bundle, motherNeonateDTO.getEncounter().getProvenance());
            motherNeonateDTO.getEncounter().setMemberId(patientRefDetails.get(Constants.MEMBER_ID));
            motherNeonateDTO.setPatientReference(patientRefDetails.get(Constants.FHIR_RESOURCE_PATIENT));
            motherNeonateDTO.getEncounter().setPatientReference(patientRefDetails.get(Constants.FHIR_RESOURCE_PATIENT));
        } else {
            motherNeonateDTO.setPatientReference(StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT,
                    Constants.FORWARD_SLASH,
                    motherNeonateDTO.getPatientReference()));
        }

        String uuid = fhirUtils.getUniqueId();
        Encounter encounter = fhirAssessmentMapper.setEncounter(new Encounter(),
                motherNeonateDTO.getEncounter(), Constants.PREGNANCY_ANC_NEONATE_MEDICAL_REVIEW);

        motherNeonateDTO.setId(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER,
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                uuid));

        fhirUtils.setBundle(motherNeonateDTO.getId(),
                StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                Bundle.HTTPVerb.POST,
                encounter,
                bundle,
                motherNeonateDTO.getEncounter().getProvenance());

        String urlSign = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL);
        Observation observation = fhirAssessmentMapper.setObservation(motherNeonateDTO.getEncounter(),
                Constants.PREGNANCY_ANC_NEONATE_MEDICAL_REVIEW, Constants.PREGNANCY_ANC_NEONATE_MEDICAL_REVIEW);

        Observation signs = fhirAssessmentMapper.createPregnancyHistoryObservation(motherNeonateDTO.getNeonateDTO().getSigns(), motherNeonateDTO.getEncounter().getPatientReference(),
                motherNeonateDTO.getId(), Constants.SIGNS);
        if (!Objects.isNull(signs)) {
            String signsRef = fhirAssessmentMapper.addObservationToBundle(signs, bundle,
                    motherNeonateDTO.getEncounter().getProvenance());
            observation.addHasMember(new Reference(signsRef));
        }

        fhirAssessmentMapper.createObservationComponent(motherNeonateDTO.getNeonateDTO().getNeonateOutcome(),
                CodeDetailsConstants.NEONATE_OUTCOME,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(motherNeonateDTO.getNeonateDTO().getBirthWeight(),
                CodeDetailsConstants.BIRTHWEIGHT,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(motherNeonateDTO.getNeonateDTO().getGender(),
                CodeDetailsConstants.GENDER,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(motherNeonateDTO.getNeonateDTO().getGestationalAge(),
                CodeDetailsConstants.GESTATIONAL_AGE,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(motherNeonateDTO.getNeonateDTO().getGestationalAge(),
                CodeDetailsConstants.GESTATIONAL_AGE,
                observation.getComponent());

        fhirAssessmentMapper.createObservationComponent(motherNeonateDTO.getNeonateDTO().getStateOfBaby(),
                CodeDetailsConstants.STATE_OF_BABY,
                observation.getComponent());

        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL),
                Bundle.HTTPVerb.POST,
                observation,
                bundle,
                motherNeonateDTO.getEncounter().getProvenance());
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        response.get(Constants.FHIR_RESOURCE_ENCOUNTER);
        motherNeonateDTO.setId(!Objects.isNull(response.get(Constants.FHIR_RESOURCE_ENCOUNTER))
                && !response.get(Constants.FHIR_RESOURCE_ENCOUNTER).isEmpty()
                ? response.get(Constants.FHIR_RESOURCE_ENCOUNTER).getFirst()
                : null);
        return motherNeonateDTO.getNeonateDTO();
    }

    /**
     * Creates medical reviews for both mother and neonate as part of the labor process.
     *
     * @param motherNeonateDTO The DTO containing data about the mother and neonate.
     * @return The DTO representing the result after creating medical reviews.
     */
    @Override
    public MotherNeonateDTO createLabourMotherAndNeonateMedicalReview(MotherNeonateDTO motherNeonateDTO) {
        createMotherMedicalReview(motherNeonateDTO);
        createNeonateMedicalReview(motherNeonateDTO);
        createLabourMedicalReview(motherNeonateDTO);
        return motherNeonateDTO;
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public NeonateDTO getNeonateDetails(String id) {
        Bundle bundle = getEncounterDetails(id, Boolean.TRUE);
        NeonateDTO neonateDTO = new NeonateDTO();
        neonateDTO.setId(id);
        bundle.getEntry().forEach(entry -> {
            String resourceType = String.valueOf(entry.getResource().getResourceType());
            if (Constants.FHIR_RESOURCE_OBSERVATION.equals(resourceType)) {
                Observation observation = (Observation) entry.getResource();
                observation.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {
                        if (Constants.NEONATE_MEDICAL_REVIEW.equals(identifier.getValue())) {
                            observation.getComponent().forEach(component -> {
                                if (Constants.GENDER.equals(component.getCode().getText())) {
                                    neonateDTO.setGender(component.getValueCodeableConcept().getText());
                                }
                            });
                        }

                        if (Constants.NEONATE_MEDICAL_REVIEW.equals(identifier.getValue())) {
                            observation.getComponent().forEach(component -> {
                                if (Constants.BIRTHWEIGHT.equals(component.getCode().getText())) {
                                    neonateDTO.setBirthWeight(component.getValueCodeableConcept().getText());

                                }
                            });
                        }
                    }
                });

            }
        });
        return neonateDTO;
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
