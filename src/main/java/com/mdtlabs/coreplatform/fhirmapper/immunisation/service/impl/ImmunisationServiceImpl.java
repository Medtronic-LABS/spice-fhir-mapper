package com.mdtlabs.coreplatform.fhirmapper.immunisation.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Immunization;
import org.hl7.fhir.r4.model.IntegerType;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.hl7.fhir.r4.model.StringType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ChildVaccinationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ImmunisationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ImmunisationRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ImmunisationSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.immunisation.service.ImmunisationService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

/**
 * <p>
 * This class is a service class to perform operation on Immunisation operations.
 * </p>
 *
 * @author Premkalyan Sekar created on Feb 14, 2025
 */
@Service
public class ImmunisationServiceImpl implements ImmunisationService {

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    ObjectMapper mapper = new ObjectMapper();

    private final PatientService patientService;

    private final FhirAssessmentMapper fhirAssessmentMapper;

    private final FhirUtils fhirUtils;

    private final RestApiUtil restApiUtil;

    public ImmunisationServiceImpl(PatientService patientService, FhirAssessmentMapper fhirAssessmentMapper,
                                   FhirUtils fhirUtils, RestApiUtil restApiUtil) {
        this.patientService = patientService;
        this.fhirAssessmentMapper = fhirAssessmentMapper;
        this.fhirUtils = fhirUtils;
        this.restApiUtil = restApiUtil;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createOrUpdateImmunisation(ImmunisationRequestDTO requestDTO) {
        List<ImmunisationDTO> immunisationList = Objects.nonNull(requestDTO.getImmunisationList()) ?
                requestDTO.getImmunisationList() : new ArrayList<>();

        if (immunisationList.isEmpty()) {
            throw new DataNotAcceptableException(1018);
        }
        List<String> vaccinatedDose = new ArrayList<>();
        List<String> missedDose = new ArrayList<>();
        Map<String, String> response = new HashMap<>();
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        patientService.setPatientReferenceInEncounterDetails(requestDTO.getEncounter(), bundle);
        createEncounter(requestDTO.getEncounter(), bundle);
        String encounterId = requestDTO.getEncounter().getId();
        String patientId = requestDTO.getEncounter().getPatientReference();
        String missedReason = requestDTO.getMissedReason();

        for (ImmunisationDTO immunisation : immunisationList) {
            bundle = Objects.isNull(immunisation.getId())
                    ? createImmunisation(immunisation, bundle, requestDTO.getEncounter().getProvenance(),
                    encounterId, patientId, vaccinatedDose, missedDose, missedReason)
                    : updateImmunisation(immunisation, bundle, requestDTO.getEncounter().getProvenance(), encounterId,
                    vaccinatedDose, missedDose, missedReason);
        }
        createSummaryObservation(bundle, encounterId, patientId, requestDTO.getEncounter(),
                missedReason, vaccinatedDose, missedDose, immunisationList.getLast().getScheduledDate());
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirUtils.getFhirBaseUrl(),
                restApiUtil.constructRequestEntity(bundle));
        Map<String, List<String>> fhirResponse = fhirUtils.getFhirIdsFromResponse(Objects.requireNonNull(responseEntity.getBody()));
        return mapResponseDetails(fhirResponse, response, encounterId, patientId);
    }

    /**
     * <p>
     *     Method used to create or update the encounter based on id in the object
     * </p>
     *
     * @param encounterDetails - Encounter details
     * @param bundle           - Transaction bundle
     */
    private void createEncounter(EncounterDetailsDTO encounterDetails, Bundle bundle) {
        if (StringUtils.isEmpty(encounterDetails.getId())) {
            encounterDetails.setStartTime(new Date());
            encounterDetails.setEndTime(new Date());
            encounterDetails.setId(fhirAssessmentMapper.createEncounter(encounterDetails, bundle,
                    Constants.FHIR_RESOURCE_IMMUNIZATION, encounterDetails.getVisitId()));
        } else {
            encounterDetails.setStartTime(null);
            encounterDetails.setEndTime(new Date());
            fhirAssessmentMapper.updateEncounter(encounterDetails, bundle, Constants.FHIR_RESOURCE_IMMUNIZATION, null);
            encounterDetails.setId(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER,
                    Constants.FORWARD_SLASH, encounterDetails.getId()));
        }
    }

    /**
     * <p>
     *     Method used to create immunisation resource and set into bundle resource.
     * </p>
     *
     * @param immunisationDTO - Immunisation data transfer object
     * @param bundle          - Bundle component
     * @param provenanceDTO   - Transaction Provenance
     * @param encounterId     - Encounter ID
     * @param patientId       - Patient ID
     * @return                - Returns the updated transaction bundle.
     */
    private Bundle createImmunisation(ImmunisationDTO immunisationDTO, Bundle bundle, ProvenanceDTO provenanceDTO,
                                      String encounterId, String patientId, List<String> vaccinatedDose, List<String> missedDose,
                                      String missedReason) {
        String uuid = fhirUtils.getUniqueId();
        String id = StringUtil.concatString(Constants.FHIR_RESOURCE_IMMUNIZATION,
                Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
        Immunization immunization = mapImmunization(immunisationDTO, encounterId, patientId, vaccinatedDose, missedDose, missedReason);
        fhirUtils.setBundle(id, StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                Bundle.HTTPVerb.POST, immunization, bundle, provenanceDTO);
        return bundle;
    }

    /**
     * <p>
     *     Method used to Map the Immunisation DTO details to Immunization Resource
     * </p>
     *
     * @param immunisationDTO - Immunisation data transfer object
     * @param encounterId     - Encounter ID
     * @param patientId       - Patient ID
     * @return                - Returns the mapped Immunization resource.
     */
    private Immunization mapImmunization(ImmunisationDTO immunisationDTO, String encounterId, String patientId,
                                         List<String> vaccinatedDose, List<String> missedDose, String missedReason) {
        if (Objects.isNull(immunisationDTO)) {
            return new Immunization();
        }
        ChildVaccinationDTO vaccination = new ChildVaccinationDTO();
        vaccination.setVaccineName(immunisationDTO.getVaccineName());
        vaccination.setStatus(immunisationDTO.getStatus());
        vaccination.setVaccinatedDate(immunisationDTO.getVaccinatedDate());
        vaccination.setReason(missedReason);
        Immunization immunization = buildCoreImmunization(vaccination, encounterId, patientId, vaccinatedDose, missedDose);
        //Extension to save additional Info.
        immunization.addExtension().setUrl(FhirIdentifierConstants.EXTENSION_AGE_GROUP_TYPE)
                .setValue(new StringType(immunisationDTO.getType()));
        immunization.addExtension().setUrl(FhirIdentifierConstants.EXTENSION_AGE_GROUP_VALUE)
                .setValue(new IntegerType(immunisationDTO.getValue()));
        immunization.addExtension().setUrl(FhirIdentifierConstants.EXTENSION_SCHEDULED_DATE)
                .setValue(new DateTimeType(immunisationDTO.getScheduledDate()));
        return immunization;
    }

    /**
     * <p>
     *     Method used to build the core Immunization resource fields shared by both the EPI-schedule
     *     create path and any other caller building a plain historical vaccination record (no
     *     age-group/scheduled-date extensions).
     * </p>
     *
     * @param vaccination    - Vaccine name/status/date/reason for this dose
     * @param encounterId    - Encounter ID
     * @param patientId      - Patient ID
     * @param vaccinatedDose - Accumulator list of vaccinated vaccine names
     * @param missedDose     - Accumulator list of missed vaccine names
     * @return               - Returns the built Immunization resource.
     */
    private Immunization buildCoreImmunization(ChildVaccinationDTO vaccination, String encounterId, String patientId,
                                               List<String> vaccinatedDose, List<String> missedDose) {
        String vaccineName = vaccination.getVaccineName();
        String status = vaccination.getStatus();
        Immunization immunization = new Immunization();
        immunization.setStatus(mapStatus(status));
        immunization.setEncounter(new Reference(encounterId));
        immunization.setPatient(new Reference(patientId));

        if (Constants.VACCINATED.equals(status)) {
            vaccinatedDose.add(vaccineName);
        } else if (Constants.MISSED.equals(status)) {
            missedDose.add(vaccineName);
            if (StringUtil.isNotBlank(vaccination.getReason())) {
                createStatusReason(vaccination.getReason(), immunization);
            }
        }

        if (Objects.nonNull(vaccination.getVaccinatedDate())) {
            immunization.setOccurrence(new DateTimeType(vaccination.getVaccinatedDate()));
        }
        CodeableConcept vaccineCode = new CodeableConcept()
                .addCoding(new Coding().setSystem(FhirIdentifierConstants.IMMUNIZATION).setCode(vaccineName));
        immunization.setVaccineCode(vaccineCode);
        return immunization;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void addImmunizationEntry(Bundle bundle, ProvenanceDTO provenanceDTO, String encounterId, String patientId,
                                     ChildVaccinationDTO vaccination, List<String> vaccinatedDose,
                                     List<String> missedDose) {
        Immunization immunization = buildCoreImmunization(vaccination, encounterId, patientId, vaccinatedDose,
                missedDose);
        String uuid = fhirUtils.getUniqueId();
        String id = StringUtil.concatString(Constants.FHIR_RESOURCE_IMMUNIZATION,
                Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
        fhirUtils.setBundle(id, StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                Bundle.HTTPVerb.POST, immunization, bundle, provenanceDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void addImmunizationSummaryObservation(Bundle bundle, String encounterId, String patientId,
                                                  EncounterDetailsDTO encounterDetailsDTO,
                                                  List<String> vaccinatedDose, List<String> missedDose) {
        createSummaryObservation(bundle, encounterId, patientId, encounterDetailsDTO, null, vaccinatedDose,
                missedDose, null);
    }

    /**
     * <p>
     *     Method used to create the status reason for missed immunisation vaccines.
     * </p>
     *
     * @param reason       - Missed reason.
     * @param immunization - Immunization resource.
     */
    private void createStatusReason(String reason, Immunization immunization) {
        CodeableConcept statusReason = new CodeableConcept();
        statusReason.addCoding()
                .setSystem(FhirIdentifierConstants.IMMUNIZATION_REASON) // Replace with appropriate system
                            .setCode(reason);
        immunization.setStatusReason(statusReason);
    }

    /**
     * <p>
     *     Helper method for status conversion in Immunisation.
     * </p>
     *
     * @param dtoStatus - Input status
     * @return          - Returns thr mapped status
     */
    private Immunization.ImmunizationStatus mapStatus(String dtoStatus) {
        if (Objects.isNull(dtoStatus)) {
            return null;
        }

        return switch (dtoStatus) {
            case Constants.VACCINATED -> Immunization.ImmunizationStatus.COMPLETED;
            case Constants.MISSED -> Immunization.ImmunizationStatus.ENTEREDINERROR;
            case Constants.UPCOMING -> Immunization.ImmunizationStatus.NOTDONE;
            default -> throw new IllegalArgumentException(dtoStatus);
        };
    }

    /**
     * <p>
     *     Map thr fhir response details to the string
     * </p>
     *
     * @param fhirResponse - Fhir response entity
     * @param response     - Response entity
     * @param encounterId  - Encounter ID
     * @param patientId    - Patient ID
     * @return             - Returns the mapped status
     */
    private Map<String, String> mapResponseDetails(Map<String, List<String>> fhirResponse,
                                                   Map<String, String> response, String encounterId, String patientId) {
        response.put(Constants.KEY_ENCOUNTER_ID, Objects.nonNull(fhirResponse.get(Constants.FHIR_RESOURCE_ENCOUNTER))
                && !fhirResponse.get(Constants.FHIR_RESOURCE_ENCOUNTER).isEmpty()
                ? fhirResponse.get(Constants.FHIR_RESOURCE_ENCOUNTER).getFirst()
                : fhirUtils.getIdFromReference(encounterId));
        response.put(Constants.KEY_PATIENT_REFERENCE, Objects.nonNull(fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT))
                && !fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT).isEmpty()
                ? fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT).getFirst()
                : fhirUtils.getIdFromReference(patientId));
        return response;
    }

    /**
     * <p>
     *     Method used to update immunisation resource and set into bundle resource.
     * </p>
     *
     * @param immunisationDTO - Immunisation data transfer object
     * @param bundle          - Bundle component
     * @param provenance   - Transaction Provenance
     * @param encounterId     - Encounter ID
     * @return                - Returns the updated transaction bundle.
     */
    private Bundle updateImmunisation(ImmunisationDTO immunisationDTO, Bundle bundle, ProvenanceDTO provenance,
                                      String encounterId, List<String> vaccinatedDose, List<String> missedDose, String missedReason) {
        Bundle immunisationBundle = restApiUtil.getBatchRequest(String.format(Constants.IMMUNIZATION_REPORT_QUERY,
                immunisationDTO.getId()));
        Immunization immunization = (Immunization) immunisationBundle.getEntryFirstRep().getResource();
        immunization.setEncounter(new Reference(encounterId));
        immunization.setStatus(mapStatus(immunisationDTO.getStatus()));

        if (immunisationDTO.getStatus().equals(Constants.VACCINATED)) {
            vaccinatedDose.add(immunisationDTO.getVaccineName());
        } else if (immunisationDTO.getStatus().equals(Constants.MISSED)) {
            missedDose.add(immunisationDTO.getVaccineName());
            if (StringUtil.isNotBlank(missedReason)) {
                createStatusReason(missedReason, immunization);
            }
        }

        if (Objects.nonNull(immunisationDTO.getVaccinatedDate())) {
            immunization.setOccurrence(new DateTimeType(immunisationDTO.getVaccinatedDate()));
        }
        fhirUtils.setBundle(Constants.FHIR_RESOURCE_IMMUNIZATION.concat(Constants.FORWARD_SLASH)
                        .concat(immunisationDTO.getId()), Constants.EMPTY_SPACE, Bundle.HTTPVerb.PUT,
                immunization, bundle, provenance);
        return bundle;
    }

    /**
     * <p>
     *     Method used to create the summary details in the observation resource
     * </p>
     *
     * @param bundle              - Bundle component
     * @param encounterId         - Encounter id
     * @param patientId           - Patient id
     * @param encounterDetailsDTO - Encounter details
     * @param reason              - Vaccination missed reason
     * @param vaccinatedDose      - List of vaccinated dose
     * @param missedDose          - List of missed dose
     * @param lastScheduledDate   - Last scheduled date of the immunisation
     */
    private void createSummaryObservation(Bundle bundle, String encounterId, String patientId, EncounterDetailsDTO encounterDetailsDTO,
                                          String reason, List<String> vaccinatedDose, List<String> missedDose, Date lastScheduledDate) {
            Observation observation = new Observation();
            observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(Constants.SUMMARY);
            observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
            observation.setSubject(new Reference(patientId));
            observation.addPerformer(new Reference(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                    Constants.FORWARD_SLASH, encounterDetailsDTO.getMemberId())));
            observation.setEncounter(new Reference(encounterId));
            observation.setCode(fhirUtils.setCodes(Constants.SUMMARY));
            fhirAssessmentMapper.createObservationComponent(observation, vaccinatedDose,
                    Constants.KEY_VACCINATED);
            fhirAssessmentMapper.createObservationComponent(observation, missedDose,
                    Constants.KEY_MISSED_VACCINE);
            fhirAssessmentMapper.createObservationComponent(reason,
                Constants.KEY_MISSED_REASON, observation.getComponent());
            fhirAssessmentMapper.createObservationComponent(lastScheduledDate, Constants.KEY_LAST_SCHEDULED_DATE,
                    observation.getComponent());
            addResourceToBundle(bundle, encounterDetailsDTO.getProvenance(), observation, ResourceType.Observation);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ImmunisationDTO> getImmunisation(RequestDTO requestDTO) {
        List<ImmunisationDTO> immunisationList = new ArrayList<>();

        if (Objects.nonNull(requestDTO.getPatientReference()) && Objects.nonNull(requestDTO.getBirthDate())) {
            Bundle immunisationBundle = restApiUtil.getBatchRequest(
                    String.format(Constants.IMMUNIZATION_BY_PATIENT_REFERENCE, requestDTO.getPatientReference()));

            if (Objects.nonNull(immunisationBundle.getEntry())) {
                for (Bundle.BundleEntryComponent entry : immunisationBundle.getEntry()) {

                    if (Constants.FHIR_RESOURCE_IMMUNIZATION.equals(entry.getResource().getResourceType().toString())) {
                        ImmunisationDTO immunisationDTO = getImmunisationDTO(entry);
                        //Adding Immunisation to list
                        immunisationList.add(immunisationDTO);
                    }
                }
            }
        }
        return immunisationList;
    }

    /**
     * <p>
     *     Method gets data from immunization and map it to DTO
     * </p>
     *
     * @param entry - Bundle entry component
     * @return      - Returns the immunisation dto.
     */
    private ImmunisationDTO getImmunisationDTO(Bundle.BundleEntryComponent entry) {
        Immunization immunization = (Immunization) entry.getResource();
        ImmunisationDTO immunisationDTO = new ImmunisationDTO();
        // Map fields
        immunisationDTO.setId(immunization.getIdPart());
        immunisationDTO.setType(String.valueOf(immunization.getExtensionByUrl(
                FhirIdentifierConstants.EXTENSION_AGE_GROUP_TYPE).getValue()));
        immunisationDTO.setValue(((IntegerType) immunization.getExtensionByUrl(
                FhirIdentifierConstants.EXTENSION_AGE_GROUP_VALUE).getValue()).getValue());
        immunisationDTO.setStatus(mapStatusToDto(immunization.getStatus()));

        if (immunisationDTO.getStatus().equals(Constants.MISSED)) {
            immunisationDTO.setReason(immunization.getStatusReason().getCodingFirstRep().getCode());
        }
        immunisationDTO.setVaccineName(immunization.getVaccineCode().getCodingFirstRep().getCode());
        immunisationDTO.setVaccinatedDate((immunization.getOccurrence() instanceof DateTimeType)
                ? ((DateTimeType) immunization.getOccurrence()).getValue() : null);
        immunisationDTO.setScheduledDate(((DateTimeType) immunization.getExtensionByUrl(
                FhirIdentifierConstants.EXTENSION_SCHEDULED_DATE).getValue()).getValue());
        return immunisationDTO;
    }

    /**
     * <p>
     *     Method to map ImmunizationStatus back to string
     * </p>
     *
     * @param status - Immunization status
     * @return - Returns the string status
     */
    private String mapStatusToDto(Immunization.ImmunizationStatus status) {
        if (Objects.isNull(status)) {
            return null;
        }

        return switch (status) {
            case Immunization.ImmunizationStatus.COMPLETED -> Constants.VACCINATED;
            case Immunization.ImmunizationStatus.ENTEREDINERROR -> Constants.MISSED;
            case Immunization.ImmunizationStatus.NOTDONE -> Constants.UPCOMING;
            default -> throw new IllegalArgumentException(status.toString());
        };
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ImmunisationSummaryDTO getImmunisationSummary(RequestDTO requestDTO) {
        ImmunisationSummaryDTO summaryDTO = new ImmunisationSummaryDTO();

        if (Objects.nonNull(requestDTO.getEncounterId())) {
            Observation observation = (Observation) restApiUtil.getBatchRequest(String.format(
                    Constants.GET_OBSERVATION_BY_ENCOUNTER_ID, requestDTO.getEncounterId())).getEntry().getFirst().getResource();

            if (Objects.isNull(observation)) {
                throw new DataNotAcceptableException(1018);
            }
            // Extract references
            extractReferences(observation, summaryDTO);
            // Extract components
            extractComponents(observation, summaryDTO);
        }
        return summaryDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createImmunisationSummary(ImmunisationSummaryDTO request) {
        if (Objects.isNull(request.getEncounterId()) || Objects.isNull(request.getPatientReference())) {
            throw new DataNotAcceptableException(1018);
        }
        Map<String, String> response = new HashMap<>();
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        ProvenanceDTO provenanceDTO = request.getProvenance();
        //Service Request
        createServiceRequest(request, bundle, provenanceDTO);
        //Observation
        if (Objects.nonNull(request.getNextVaccinationDate())) {
            updateObservation(request, bundle, provenanceDTO);
        }
        restApiUtil.postBatchRequest(fhirUtils.getFhirBaseUrl(), restApiUtil.constructRequestEntity(bundle));
        response.put(Constants.KEY_ENCOUNTER_ID, request.getEncounterId());
        response.put(Constants.KEY_PATIENT_REFERENCE, request.getPatientReference());
        return response;
    }

    /**
     * <p>
     *     Create service request for the immunisation summary.
     * </p>
     *
     * @param request       - Immunisation summary dto
     * @param bundle        - Bundle entry component
     * @param provenanceDTO - Provenance dto
     */
    private void createServiceRequest(ImmunisationSummaryDTO request, Bundle bundle, ProvenanceDTO provenanceDTO) {
        ServiceRequest serviceRequest = new ServiceRequest();

        serviceRequest.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.FHIR_RESOURCE_IMMUNIZATION);
        serviceRequest.setRequisition(new Identifier().setSystem(FhirIdentifierConstants.TICKET_TYPE_SYSTEM_URL)
                .setValue(Constants.MEDICAL_REVIEW));
        serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.ACTIVE);
        serviceRequest.setSubject(new Reference(StringUtil.concatString(Constants.PATIENT,
                Constants.FORWARD_SLASH, request.getPatientReference())));
        serviceRequest.setEncounter(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER,
                Constants.FORWARD_SLASH, request.getEncounterId())));
        serviceRequest.setOccurrence(new DateTimeType(request.getNextVaccinationDate()));
        serviceRequest.setAuthoredOn(provenanceDTO.getModifiedDate());
        //Add current organization
        serviceRequest.setRequester(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Organization),
                Constants.FORWARD_SLASH, provenanceDTO.getOrganizationId())));
        serviceRequest.addPerformer(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Organization),
                Constants.FORWARD_SLASH, provenanceDTO.getOrganizationId())));
        serviceRequest.addPerformer(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Practitioner),
                Constants.FORWARD_SLASH, provenanceDTO.getUserId())));
        serviceRequest.addPerformer(new Reference(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson)
                , Constants.FORWARD_SLASH, request.getMemberId())));
        addResourceToBundle(bundle, provenanceDTO, serviceRequest, ResourceType.ServiceRequest);
    }

    /**
     * <p>
     *     Create Observation for the immunisation summary dto
     * </p>
     *
     * @param request       - Immunisation summary dto
     * @param bundle        - Bundle entry component
     * @param provenanceDTO - Provenance dto
     */
    private void updateObservation(ImmunisationSummaryDTO request, Bundle bundle, ProvenanceDTO provenanceDTO) {
        Observation observation = (Observation) restApiUtil.getBatchRequest(String.format(
                Constants.GET_OBSERVATION_BY_ENCOUNTER_ID, request.getEncounterId())).getEntry().getFirst().getResource();
        fhirAssessmentMapper.createObservationComponent(request.getLastScheduledDateReason(),
                Constants.KEY_LAST_SCHEDULED_DATE_REASON, observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(request.getNextVaccinationDuration(),
                Constants.KEY_NEXT_VACCINATION_DURATION, observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(observation, request.getNextVaccinationDose(),
                Constants.KEY_NEXT_VACCINATION_DOSE);
        fhirAssessmentMapper.createObservationComponent(request.getNextVaccinationDate(),
                Constants.KEY_NEXT_VACCINATION_DATE, observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(request.getLastScheduledDate(), Constants.KEY_LAST_SCHEDULED_DATE,
                observation.getComponent());
        fhirUtils.setBundle(Constants.OBSERVATION.concat(Constants.FORWARD_SLASH)
                        .concat(observation.getIdPart()), Constants.EMPTY_SPACE, Bundle.HTTPVerb.PUT,
                observation, bundle, provenanceDTO);
    }

    /**
     * <p>
     *     Method used to set the resource to bundle.
     * </p>
     * @param bundle        - Bundle to set the resource
     * @param provenanceDTO - Provenance dto
     * @param object        - Resource object
     */
    private void addResourceToBundle(Bundle bundle, ProvenanceDTO provenanceDTO, Resource object, ResourceType resourceType) {
        String uuid = fhirUtils.getUniqueId();
        String id = StringUtil.concatString(String.valueOf(resourceType),
                Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
        fhirUtils.setBundle(id, StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                Bundle.HTTPVerb.POST, object, bundle, provenanceDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ImmunisationSummaryDTO getImmunisationHistory(String encounterId) {
        ImmunisationSummaryDTO summaryDTO = new ImmunisationSummaryDTO();
        Observation observation = (Observation) restApiUtil.getBatchRequest(String.format(
                Constants.GET_OBSERVATION_BY_ENCOUNTER_ID, encounterId)).getEntry().getFirst().getResource();

        if (Objects.isNull(observation)) {
            throw new DataNotAcceptableException(1018);
        }
        // Extract references
        extractReferences(observation, summaryDTO);
        // Extract components
        extractComponents(observation, summaryDTO);
        return summaryDTO;
    }

    /**
     * <p>
     *     Method used to extract the reference from the observation resource
     * </p>
     *
     * @param observation - Observation resource
     * @param summaryDTO  - Summary dto
     */
    private void extractReferences(Observation observation, ImmunisationSummaryDTO summaryDTO) {
        summaryDTO.setPatientReference(observation.getSubject().getReference());
        summaryDTO.setMemberId(observation.getPerformerFirstRep().getReference());
        summaryDTO.setEncounterId(observation.getEncounter().getReference());
    }

    /**
     * <p>
     *     Method used to set the components from the observation resource
     * </p>
     *
     * @param observation - Observation resource
     * @param summaryDTO  - Summary dto
     */
    private void extractComponents(Observation observation, ImmunisationSummaryDTO summaryDTO) {
        List<String> vaccinated = new ArrayList<>();
        List<String> missedVaccine = new ArrayList<>();
        List<String> missedReason = new ArrayList<>();
        List<String> nextVaccineDose = new ArrayList<>();

        for (Observation.ObservationComponentComponent component : observation.getComponent()) {
            CodeableConcept code = component.getCode();
            String text = Objects.nonNull(code) ? code.getText() : null;

            if (Objects.nonNull(text)) {
                switch (text) {
                    case Constants.KEY_VACCINATED:
                        addValueToList(component, vaccinated);
                        break;
                    case Constants.KEY_MISSED_VACCINE:
                        addValueToList(component, missedVaccine);
                        break;
                    case Constants.KEY_MISSED_REASON:
                        setStringValue(component, summaryDTO::setMissedReason);
                        break;
                    case Constants.KEY_LAST_SCHEDULED_DATE:
                        setDateValue(component, summaryDTO::setLastScheduledDate);
                        break;
                    case Constants.KEY_LAST_SCHEDULED_DATE_REASON:
                        setStringValue(component, summaryDTO::setLastScheduledDateReason);
                        break;
                    case Constants.KEY_NEXT_VACCINATION_DURATION:
                        setStringValue(component, summaryDTO::setNextVaccinationDuration);
                        break;
                    case Constants.KEY_NEXT_VACCINATION_DOSE:
                        addValueToList(component, nextVaccineDose);
                        break;
                    case Constants.KEY_NEXT_VACCINATION_DATE:
                        setDateValue(component, summaryDTO::setNextVaccinationDate);
                        break;
                    default:
                        break;
                }
            }
        }
        // Set extracted lists to DTO
        summaryDTO.setVaccinated(vaccinated);
        summaryDTO.setMissedVaccine(missedVaccine);
        summaryDTO.setNextVaccinationDose(nextVaccineDose);
    }

    /**
     * <p>
     *     Method add the value to the list from observation component.
     * </p>
     *
     * @param component - Observation component
     * @param list      - Input string list
     */
    private void addValueToList(Observation.ObservationComponentComponent component, List<String> list) {
        if (component.hasValue() && component.getValueCodeableConcept() != null) {
            list.add(component.getValueCodeableConcept().getText());
        }
    }

    /**
     * <p>
     *     Method add the date value to the setter from observation component.
     * </p>
     * @param component - Observation component
     * @param setter    - Date object to set data
     */
    private void setDateValue(Observation.ObservationComponentComponent component, Consumer<Date> setter) {
        if (component.hasValue() && component.getValue() instanceof DateTimeType) {
            setter.accept(((DateTimeType) component.getValue()).getValue());
        }
    }

    /**
     * <p>
     *     Method add the string value to the setter from observation component.
     * </p>
     *
     * @param component - Observation component
     * @param setter    - String object to set data
     */
    private void setStringValue(Observation.ObservationComponentComponent component, Consumer<String> setter) {
        if (component.hasValue() && component.getValue() instanceof CodeableConcept) {
            setter.accept(((CodeableConcept) component.getValue()).getText());
        }
    }
}
