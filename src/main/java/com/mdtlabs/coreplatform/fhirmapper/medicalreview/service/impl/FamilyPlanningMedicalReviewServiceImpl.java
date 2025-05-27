package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FamilyPlanningContraceptiveDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.FamilyPlanningMedicalReviewService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

/**
 * Service implementation for managing FamilyPlanning operations.
 * <p>
 * This class provides the business logic for creating, retrieving FamilyPlanning records.
 * </p>
 *
 * @author Ragul Venkatesan
 * Created on May 12, 2025.
 */
@Service
public class FamilyPlanningMedicalReviewServiceImpl implements FamilyPlanningMedicalReviewService {

    private final FhirUtils fhirUtils;

    private final PatientService patientService;

    private final FhirAssessmentMapper fhirAssessmentMapper;

    private final RestApiUtil restApiUtil;

    public FamilyPlanningMedicalReviewServiceImpl(FhirUtils fhirUtils, PatientService patientService,
                                                  FhirAssessmentMapper fhirAssessmentMapper, RestApiUtil restApiUtil) {
        this.fhirUtils = fhirUtils;
        this.patientService = patientService;
        this.fhirAssessmentMapper = fhirAssessmentMapper;
        this.restApiUtil = restApiUtil;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createFamilyPlanningMedicalReview(FamilyPlanningContraceptiveDTO request) {
        fhirUtils.initiateCodesMap();
        request.getEncounter().setType(Constants.MEDICAL_REVIEW);
        request.getEncounter().setDiagnosisType(Constants.FAMILY_PLANNING);
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        patientService.setPatientReferenceInEncounterDetails(request.getEncounter(), bundle);
        String encounterId = patientService.createOrUpdateMedicalReviewEncounter(request.getId(),
                request.getEncounter(), request.getAssessmentName(), null, bundle);
        request.setId(encounterId);
        createContraceptive(request, bundle);
        if (Objects.nonNull(request.getContraceptive())) {
            fhirAssessmentMapper.createVitalObservation(bundle, request.getEncounter(),
                    Constants.MARITAL_STATUS, request.getContraceptive().getMaritalStatus(), request.getEncounter().getPatientReference());
        }
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirUtils.getFhirBaseUrl(),
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, String> response = new HashMap<>();
        Map<String, List<String>> fhirResponse = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        response.put(Constants.KEY_ENCOUNTER_ID, !Objects.isNull(fhirResponse.get(String.valueOf(ResourceType.Encounter)))
                && !fhirResponse.get(String.valueOf(ResourceType.Encounter)).isEmpty()
                ? fhirResponse.get(String.valueOf(ResourceType.Encounter)).getFirst()
                : fhirUtils.getIdFromReference(request.getId()));

        response.put(Constants.KEY_PATIENT_REFERENCE, !Objects.isNull(fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT)) &&
                !fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT).isEmpty() ?
                fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT).getFirst() :
                fhirUtils.getIdFromReference(request.getEncounter().getPatientReference()));
        return response;
    }

    /**
     * Adds contraceptive and clinical notes observations to the given bundle.
     *
     * @param request the {@link FamilyPlanningContraceptiveDTO} with contraceptive and clinical notes data
     * @param bundle  the FHIR {@link Bundle} to which observations will be added
     */
    private void createContraceptive(FamilyPlanningContraceptiveDTO request, Bundle bundle) {
        if (!Objects.isNull(request.getContraceptive())) {
            addObservationToBundle(constructContraceptive(request), bundle, request);
        }
        if (!Objects.isNull(request.getClinicalNotes())) {
            Observation observation = createNotes(Constants.CLINICAL_NOTES,
                    request.getClinicalNotes(), request);
            addObservationToBundle(observation, bundle, request);
        }
    }

    /**
     * Adds an {@link Observation} resource to the provided bundle, setting subject and encounter references.
     *
     * @param observation the {@link Observation} to add
     * @param bundle      the FHIR {@link Bundle} to which the observation is added
     * @param request     the original request object for encounter and patient references
     * @return the generated Observation resource URL
     */
    private String addObservationToBundle(Observation observation, Bundle bundle, FamilyPlanningContraceptiveDTO request) {
        String uuid = fhirUtils.getUniqueId();
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        String url = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
        observation.setEncounter(new Reference(request.getId()));
        observation.setSubject(new Reference(request.getEncounter().getPatientReference()));
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle, request.getEncounter().getProvenance());
        return url;
    }

    /**
     * Constructs a FHIR {@link Observation} resource for the contraceptive data in the DTO.
     *
     * @param request the {@link FamilyPlanningContraceptiveDTO} containing contraceptive information
     * @return the constructed {@link Observation} resource
     */
    private Observation constructContraceptive(FamilyPlanningContraceptiveDTO request) {
        FamilyPlanningContraceptiveDTO.Contraceptive contraceptive = request.getContraceptive();
        Observation observation = fhirAssessmentMapper.setObservation(
                request.getEncounter(),
                Constants.OBSERVATION_FAMILY_PLANNING,
                Constants.OBSERVATION_FAMILY_PLANNING
        );
        List<Observation.ObservationComponentComponent> components = new ArrayList<>();
        addBasicComponents(contraceptive, components);
        addContraceptiveMethods(contraceptive, components);
        observation.setComponent(components);
        return observation;
    }

    /**
     * Adds basic components like occupation, marital status, client type, and postpartum info
     * to the observation components list.
     *
     * @param contraceptive the contraceptive data
     * @param components    the list to which components are added
     */
    private void addBasicComponents(FamilyPlanningContraceptiveDTO.Contraceptive contraceptive,
                                    List<Observation.ObservationComponentComponent> components) {
        fhirAssessmentMapper.createObservationComponent(contraceptive.getOccupation(), Constants.OCCUPATION, components);
        fhirAssessmentMapper.createObservationComponent(contraceptive.getMaritalStatus(), Constants.MARITAL_STATUS, components);
        fhirAssessmentMapper.createObservationComponent(contraceptive.getClientType(), Constants.CLIENT_TYPE, components);
        fhirAssessmentMapper.createObservationComponent(contraceptive.getPostPartum(), Constants.POST_PARTUM, components);
    }

    /**
     * Adds various contraceptive method components to the observation.
     *
     * @param contraceptive the contraceptive data
     * @param components    the list to which components are added
     */
    private void addContraceptiveMethods(FamilyPlanningContraceptiveDTO.Contraceptive contraceptive,
                                         List<Observation.ObservationComponentComponent> components) {
        addFamilyPlanningComponentIfPresent(contraceptive.getCombinedOralContraceptive(), Constants.COMBINED_ORAL_CONTRACEPTIVE, components);
        addFamilyPlanningComponentIfPresent(contraceptive.getOtherCombinedOralContraceptive(), Constants.OTHER_COMBINED_ORAL_CONTRACEPTIVE, components);
        addFamilyPlanningComponentIfPresent(contraceptive.getProgestinOnlyOrals(), Constants.PROGESTIN_ONLY_ORALS, components);
        addFamilyPlanningComponentIfPresent(contraceptive.getOtherProgestinOnlyOrals(), Constants.OTHER_PROGESTIN_ONLY_ORALS, components);
        addFamilyPlanningComponentIfPresent(contraceptive.getMicrolutQuantity(), Constants.MICROLUT_QUANTITY, components);
        addFamilyPlanningComponentIfPresent(contraceptive.getInjectables(), Constants.INJECTABLES, components);
        addFamilyPlanningComponentIfPresent(contraceptive.getOtherInjectables(), Constants.OTHER_INJECTABLES, components);
        if (!Objects.isNull(contraceptive.getIucd())) {
            addFamilyPlanningComponentIfPresent(String.join(",", contraceptive.getIucd()), Constants.IUCD, components);
        }
        addFamilyPlanningComponentIfPresent(contraceptive.getImplants(), Constants.IMPLANTS, components);
        addFamilyPlanningComponentIfPresent(contraceptive.getOtherImplants(), Constants.OTHER_IMPLANTS, components);
        addFamilyPlanningComponentIfPresent(contraceptive.getCondoms(), Constants.CONDOMS, components);
        addFamilyPlanningComponentIfPresent(contraceptive.getEmergencyContraceptive(), Constants.EMERGENCY_CONTRACEPTIVE, components);
        addFamilyPlanningComponentIfPresent(contraceptive.getPermanentMethod(), Constants.PERMANENT_METHOD, components);
        addFamilyPlanningComponentIfPresent(contraceptive.getOtherPermanentMethod(), Constants.OTHER_PERMANENT_METHOD, components);
    }

    /**
     * Adds an ObservationComponentComponent to the list if the given value is not null.
     * Converts the value to a string before passing it to the FHIR mapper.
     *
     * @param value      The value to be added as a component; can be any object.
     *                   If null, no component is added.
     * @param code       The code representing the type of observation component.
     * @param components The list of ObservationComponentComponent to which the new component is added.
     */
    private void addFamilyPlanningComponentIfPresent(Object value, String code, List<Observation.ObservationComponentComponent> components) {
        if (!Objects.isNull(value)) {
            String stringValue = (value instanceof String) ? (String) value : String.valueOf(value);
            fhirAssessmentMapper.createObservationComponent(stringValue, code, components);
        }
    }

    /**
     * Creates a clinical notes observation.
     *
     * @param title   the title/code of the observation
     * @param notes   the actual notes text
     * @param request the original request for encounter context
     * @return the constructed {@link Observation}
     */
    private Observation createNotes(String title, String notes, FamilyPlanningContraceptiveDTO request) {
        Observation observation = fhirAssessmentMapper.setObservation(request.getEncounter(), title, title);
        CodeableConcept codeableConcept = new CodeableConcept();
        codeableConcept.setText(notes);
        observation.setValue(codeableConcept);
        return observation;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public FamilyPlanningContraceptiveDTO getFamilyPlanningDetails(FamilyPlanningContraceptiveDTO request) {
        fhirUtils.initiateCodesMap();
        Bundle bundle = fhirAssessmentMapper.getEncounterDetails(request.getId(), Boolean.TRUE);
        FamilyPlanningContraceptiveDTO dto = new FamilyPlanningContraceptiveDTO();
        dto.setId(fhirUtils.getIdFromHistoryUrl(request.getId()));
        if (Objects.isNull(dto.getContraceptive())) {
            dto.setContraceptive(new FamilyPlanningContraceptiveDTO.Contraceptive());
        }
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (Objects.equals(entry.getResource().getResourceType(), ResourceType.Observation)) {
                processObservation((Observation) entry.getResource(), dto);
            } else if (ResourceType.Encounter.equals(entry.getResource().getResourceType())) {
                Encounter encounter = (Encounter) entry.getResource();
                encounter.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem()) && !Objects.isNull(identifier.getValue())) {
                        dto.setPatientStatus(Constants.PATIENT_STATUS_DISPLAY_NAMES.get(identifier.getValue().toLowerCase()));
                    }
                });
            }
        }
        return dto;
    }

    /**
     * Processes a single {@link Observation} resource and updates the DTO accordingly.
     *
     * @param observation the FHIR Observation resource to process
     * @param dto         the DTO to populate with extracted data
     */
    private void processObservation(Observation observation, FamilyPlanningContraceptiveDTO dto) {
        for (Identifier identifier : observation.getIdentifier()) {
            if (FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {
                String value = identifier.getValue();
                if (Constants.CLINICAL_NOTES.equals(value)) {
                    dto.setClinicalNotes(observation.getValueCodeableConcept().getText());
                } else if (Constants.OBSERVATION_FAMILY_PLANNING.equals(value)) {
                    extractContraceptiveComponents(observation, dto.getContraceptive());
                }
            }
        }
    }

    /**
     * Extracts all contraceptive method values from the observation components
     * and populates the respective fields in the DTO.
     *
     * @param observation   the Observation containing contraceptive data
     * @param contraceptive the DTO object to be updated
     */
    private void extractContraceptiveComponents(Observation observation, FamilyPlanningContraceptiveDTO.Contraceptive contraceptive) {
        for (Observation.ObservationComponentComponent component : observation.getComponent()) {
            String codeText = component.getCode().getText();
            String valueText = (component.hasValueCodeableConcept() && component.getValueCodeableConcept().hasText())
                    ? component.getValueCodeableConcept().getText()
                    : null;
            switch (codeText) {
                case Constants.OCCUPATION -> contraceptive.setOccupation(fhirUtils.getText(valueText));
                case Constants.MARITAL_STATUS -> contraceptive.setMaritalStatus(fhirUtils.getText(valueText));
                case Constants.CLIENT_TYPE -> contraceptive.setClientType(fhirUtils.getText(valueText));
                case Constants.POST_PARTUM -> contraceptive.setPostPartum(fhirUtils.getText(valueText));
                case Constants.COMBINED_ORAL_CONTRACEPTIVE -> contraceptive.setCombinedOralContraceptive(fhirUtils.getText(valueText));
                case Constants.PROGESTIN_ONLY_ORALS -> contraceptive.setProgestinOnlyOrals(fhirUtils.getText(valueText));
                case Constants.OTHER_PROGESTIN_ONLY_ORALS -> contraceptive.setOtherProgestinOnlyOrals(fhirUtils.getText(valueText));
                case Constants.MICROLUT_QUANTITY -> {
                    if (!Objects.isNull(valueText)) {
                        contraceptive.setMicrolutQuantity(Integer.parseInt(fhirUtils.getText(valueText)));
                    }
                }
                case Constants.INJECTABLES -> contraceptive.setInjectables(fhirUtils.getText(valueText));
                case Constants.IUCD -> contraceptive.setIucd(Collections.singletonList(fhirUtils.getText(valueText)));
                case Constants.IMPLANTS -> contraceptive.setImplants(fhirUtils.getText(valueText));
                case Constants.CONDOMS -> contraceptive.setCondoms(fhirUtils.getText(valueText));
                case Constants.EMERGENCY_CONTRACEPTIVE -> contraceptive.setEmergencyContraceptive(fhirUtils.getText(valueText));
                case Constants.PERMANENT_METHOD -> contraceptive.setPermanentMethod(fhirUtils.getText(valueText));
            }
        }
    }
}
