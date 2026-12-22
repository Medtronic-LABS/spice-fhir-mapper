package com.mdtlabs.coreplatform.fhirmapper.fhirMapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.hl7.fhir.r4.model.Address;
import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Consent;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.DeviceRequest;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.DomainResource;
import org.hl7.fhir.r4.model.Dosage;
import org.hl7.fhir.r4.model.Duration;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.MedicationDispense;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Observation.ObservationComponentComponent;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.Practitioner;
import org.hl7.fhir.r4.model.Provenance;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.hl7.fhir.r4.model.StringType;
import org.hl7.fhir.r4.model.Timing;
import org.hl7.fhir.r4.model.Procedure;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.APGARScoreDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BirthHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ConfirmDiagnosisDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiagnosisDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AncServicesBirthPreparednessDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DangerSignsRiskIdentificationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FormVersionRefDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EyeCareDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HIVScreeningDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalHistoryPhysicalExaminationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PointOfCareInvestigationsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyOutcomeAbortionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyOutcomeDeliveryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyOutcomeMaternalDeathDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyOutcomeNewbornDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.VaccinationAndSupplementsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.CommonUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirAttribute;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirAttributes;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.MaritalStatusMapper;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.user.service.UserService;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GlucoseLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.CataractDTO;
import io.micrometer.common.util.StringUtils;

import static org.apache.commons.lang3.StringUtils.isNotBlank;

/**
 * <p>
 * mapper file is utilized to convert requests into FHIR resources.
 * </p>
 *
 * @author Nandhakumar created on Jun 30, 2022
 */
@Component
public class FhirAssessmentMapper {

    @Autowired
    private FhirUtils fhirUtils;

    @Autowired
    private UserService userService;

    @Autowired
    private RedisTemplate<String, Map<String, List<MetaDataDTO>>> redisTemplate;

    @Autowired
    private RestApiUtil restApiUtil;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    /**
     * Map FHIR Patient from SPICE PatientDTO
     *
     * @param patient            FHIR patient object
     * @param householdMemberDTO SPICE household member dto.
     * @return FHIR Patient Object
     */
    public Patient setPatient(Patient patient, HouseholdMemberDTO householdMemberDTO, String userId) {
        applyPatientDemographics(patient, householdMemberDTO);
        ensureGeneralPractitionerReference(patient, userId);
        ensurePatientSeeAlsoLink(patient, householdMemberDTO);
        applyPatientIdentifiersFromHouseholdMember(patient, householdMemberDTO);
        if (org.apache.commons.lang3.StringUtils.isNotBlank(householdMemberDTO.getMaritalStatus())) {
            patient.setMaritalStatus(MaritalStatusMapper.toCodeableConcept(householdMemberDTO.getMaritalStatus()));
        }
        setPregnancyStatus(null, patient);
        return patient;
    }

    private void applyPatientDemographics(Patient patient, HouseholdMemberDTO householdMemberDTO) {
        Address address = new Address();
        address.setCity(householdMemberDTO.getSubVillage());
        patient.setActive(Objects.isNull(householdMemberDTO.getIsActive()) || householdMemberDTO.getIsActive());
        patient.setBirthDate(householdMemberDTO.getDateOfBirth());
        ContactPoint contactPoint = new ContactPoint();
        contactPoint.setSystem(ContactPoint.ContactPointSystem.PHONE);
        contactPoint.setUse(ContactPoint.ContactPointUse.MOBILE);
        contactPoint.setValue(householdMemberDTO.getPhoneNumber());
        patient.setTelecom(List.of(contactPoint));
        patient.setAddress(List.of(address));
        patient.setGender(Enumerations.AdministrativeGender.fromCode(householdMemberDTO.getGender()));
        HumanName name = new HumanName();
        name.setText(householdMemberDTO.getName());
        patient.setName(List.of(name));
    }

    private void ensureGeneralPractitionerReference(Patient patient, String userId) {
        if (patient.getGeneralPractitioner().isEmpty()) {
            if (org.apache.commons.lang3.StringUtils.isBlank(userId)) {
                Logger.logWarn("Skipping Patient.generalPractitioner: practitioner userId is null/blank; "
                        + "avoiding an invalid Practitioner/null reference.");
                return;
            }
            patient.addGeneralPractitioner(new Reference(
                    StringUtil.concatString(String.valueOf(ResourceType.Practitioner), Constants.FORWARD_SLASH, userId)));
        }
    }

    private void ensurePatientSeeAlsoLink(Patient patient, HouseholdMemberDTO householdMemberDTO) {
        if (patient.getLink().isEmpty()) {
            Patient.PatientLinkComponent patientLink = new Patient.PatientLinkComponent();
            patientLink.setOther(new Reference(
                    StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH,
                            householdMemberDTO.getId())));
            patientLink.setType(Patient.LinkType.SEEALSO);
            patient.addLink(patientLink);
        }
    }

    private void applyPatientIdentifiersFromHouseholdMember(Patient patient, HouseholdMemberDTO householdMemberDTO) {
        if (patient.getIdentifier().isEmpty()) {
            addInitialPatientIdentifiers(patient, householdMemberDTO);
        } else {
            patient.getIdentifier().forEach(identifier -> mergePatientIdentifierFromHouseholdMember(identifier, householdMemberDTO));
        }
    }

    private void addInitialPatientIdentifiers(Patient patient, HouseholdMemberDTO householdMemberDTO) {
        patient.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL)
                .setValue(householdMemberDTO.getPatientId());
        patient.addIdentifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)
                .setValue(householdMemberDTO.getSubVillageId() != null ? String.valueOf(householdMemberDTO.getSubVillageId()) : null);
        patient.addIdentifier().setSystem(FhirIdentifierConstants.UNION_SYSTEM_URL)
                .setValue(householdMemberDTO.getVillageId() != null ? String.valueOf(householdMemberDTO.getVillageId()) : null);
        if (StringUtils.isNotBlank(householdMemberDTO.getQrCode())) {
            patient.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_QR_CODE_SYSTEM_URL)
                    .setValue(householdMemberDTO.getQrCode());
        }
        if (StringUtils.isNotBlank(householdMemberDTO.getIdType())) {
            patient.addIdentifier().setSystem(FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL)
                    .setValue(householdMemberDTO.getIdType());
        }
        if (StringUtils.isNotBlank(householdMemberDTO.getNationalId())) {
            patient.addIdentifier().setSystem(FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID)
                    .setValue(householdMemberDTO.getNationalId());
        }
    }

    private void mergePatientIdentifierFromHouseholdMember(Identifier identifier, HouseholdMemberDTO householdMemberDTO) {
        if (FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL.equals(identifier.getSystem())) {
            identifier.setValue(householdMemberDTO.getPatientId());
        } else if (FhirIdentifierConstants.VILLAGE_SYSTEM_URL.equals(identifier.getSystem())) {
            identifier.setValue(householdMemberDTO.getSubVillageId() != null ? String.valueOf(householdMemberDTO.getSubVillageId()) : null);
        } else if (FhirIdentifierConstants.UNION_SYSTEM_URL.equals(identifier.getSystem())) {
            identifier.setValue(householdMemberDTO.getVillageId() != null ? String.valueOf(householdMemberDTO.getVillageId()) : null);
        } else if (FhirIdentifierConstants.PATIENT_QR_CODE_SYSTEM_URL.equals(identifier.getSystem())) {
            identifier.setValue(householdMemberDTO.getQrCode());
        } else if (FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {
            identifier.setValue(householdMemberDTO.getIdType());
        } else if (FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID.equals(identifier.getSystem())) {
            identifier.setValue(householdMemberDTO.getNationalId());
        }
    }

    /**
     * Concat Both Iccmstatus and regular status
     *
     * @param iccmStatus IccmStatus
     * @param status     Regular status
     * @return status
     */
    public String setIccmStatus(String iccmStatus, String status) {
        return !Objects.isNull(iccmStatus) && !iccmStatus.isEmpty() ?
                StringUtil.concatString(status, Constants.COMMA, Constants.EMPTY_SPACE,
                        iccmStatus) : status;
    }

    /***
     * Covert patient status to display format
     *
     * @param status patient status
     * @return status value
     */
    public String changePatientStatusToDisplayFormat(String status) {
        String mappedStatus = null;
        if (!Objects.isNull(status)) {
            String iccmStatus = extractStatus(status, Constants.PREGNANCY_STATUS);
            String pregnantStatus = extractStatus(status, Constants.PATIENT_STATUS_LIST);
            if (StringUtils.isEmpty(iccmStatus) && !Objects.isNull(pregnantStatus)) {
                mappedStatus = Constants.PATIENT_STATUS_DISPLAY_NAMES.get(pregnantStatus.toLowerCase());
            } else if (StringUtils.isEmpty(pregnantStatus) && !Objects.isNull(iccmStatus)) {
                mappedStatus = Constants.PATIENT_STATUS_DISPLAY_NAMES.get(iccmStatus.toLowerCase());
            } else {
                mappedStatus = setIccmStatus(Constants.PATIENT_STATUS_DISPLAY_NAMES.get(iccmStatus.toLowerCase()),
                        Constants.PATIENT_STATUS_DISPLAY_NAMES.get(pregnantStatus.toLowerCase()));
            }
        }
        return mappedStatus;
    }


    /**
     * Get ICCM status from current status
     *
     * @param status status
     * @return currentIccm status
     */
    public String extractStatus(String status, List<String> skipStatus) {
        String[] currentStatus = status.split(Constants.COMMA);
        String extractedStatus = Constants.EMPTY_STRING;
        for (String statusValue : currentStatus) {
            if (!skipStatus.contains(statusValue)) {
                extractedStatus = statusValue;
                break;
            }
        }
        return extractedStatus.replace(Constants.EMPTY_SPACE, Constants.EMPTY_STRING);
    }

    /**
     * update Encounter status based
     *
     * @param id            EncounterId
     * @param provenanceDTO Providence Details
     * @param status        patient Status
     */
    public Encounter updateEncounterStatusDetails(String id, ProvenanceDTO provenanceDTO, String status,
                                                  Bundle updateBundle) {
        Encounter encounter = null;
        Bundle bundle = getEncounterDetails(id, Boolean.FALSE);
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (String.valueOf(ResourceType.Encounter).equals(entry.getResource().getResourceType().toString())) {
                encounter = (Encounter) entry.getResource();
                encounter.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL).setValue(status);
                String url = StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH,
                        id);
                String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, id);
                fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.PUT, encounter, updateBundle, provenanceDTO);
            }
        }
        return encounter;
    }

    /**
     * Get Encounter using EncounterId
     *
     * @param id id
     * @return Bundle Object
     */
    public Bundle getEncounterDetails(String id, boolean includeObservation) {
        String url = String.format(Constants.GET_ENCOUNTER_ID, id);
        if (includeObservation) {
            url = StringUtil.concatString(url, Constants.REV_INCLUDE_ENCOUNTER_OBSERVATION);
        }
        return restApiUtil.getAllPagesForCurrentUser(url);
    }

    /**
     * Set the pregnancy status of a Patient or a RelatedPerson resource.
     * It checks if the resource already has a pregnancy status extension. If it does, it updates the value.
     * If it doesn't, it creates a new extension and adds it to the resource.
     *
     * @param status   The pregnancy status to be set. It is a Boolean value.
     * @param resource The FHIR resource (Patient or RelatedPerson) to which the pregnancy status is to be set.
     * @return The FHIR resource with the pregnancy status set.
     */
    public DomainResource setPregnancyStatus(Boolean status, DomainResource resource) {
        if (resource instanceof Patient || resource instanceof RelatedPerson) {
            boolean hasPregnantExtension = false;
            List<Extension> extensions = resource.getExtension();
            for (Extension extension : extensions) {
                if (FhirIdentifierConstants.IS_PREGNANT_EXTENSION_URL.equals(extension.getUrl())) {
                    extension.setValue(new StringType(fhirUtils.convertPregnancyType(status)));
                    hasPregnantExtension = true;
                }
            }
            if (!hasPregnantExtension) {
                Extension extension = createIsPregnantExtension();
                extension.setValue(new StringType(fhirUtils.convertPregnancyType(status)));
                resource.addExtension(extension);
            }
        }
        return resource;
    }

    /**
     * Create a new FHIR extension for indicating pregnancy status.
     *
     * @return The newly created FHIR extension.
     */
    private Extension createIsPregnantExtension() {
        Extension extension = new Extension();
        extension.setUrl(FhirIdentifierConstants.IS_PREGNANT_EXTENSION_URL);
        return extension;
    }

    /**
     * Create FHIR Encounter for Assessment
     *
     * @param encounterDetailsDTO AssessmentDetails
     * @param bundle              Bundle Object
     */
    public String createEncounter(EncounterDetailsDTO encounterDetailsDTO, Bundle bundle, String encounterType,
                                  String partOfEncounter) {
        String uuid = fhirUtils.getUniqueId();
        String id = StringUtil.concatString(String.valueOf(ResourceType.Encounter),
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                uuid);
        Encounter encounter = setEncounter(new Encounter(), encounterDetailsDTO, encounterType, Boolean.TRUE);
        if (!Objects.isNull(partOfEncounter)) {
            encounter.setPartOf(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH, partOfEncounter)));
        }
        fhirUtils.setBundle(id,
                StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                Bundle.HTTPVerb.POST,
                encounter,
                bundle,
                encounterDetailsDTO.getProvenance());
        return id;
    }

    /**
     * Update FHIR Encounter for Assessment
     *
     * @param encounterDetailsDTO AssessmentDetails
     * @param bundle              Bundle Object
     */
    public void updateEncounter(EncounterDetailsDTO encounterDetailsDTO, Bundle bundle, String encounterType,
                                String partOfEncounter) {
        String url = String.format(Constants.GET_ENCOUNTER_ID, encounterDetailsDTO.getId());
        Bundle encounterBundle = restApiUtil.getBatchRequestForCurrentUser(url);
        encounterBundle.getEntry().forEach(resource -> {
            Encounter encounter = (Encounter) resource.getResource();
            encounter = setEncounter(encounter, encounterDetailsDTO, encounterType, Boolean.FALSE);
            if (!Objects.isNull(partOfEncounter)) {
                encounter.setPartOf(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH, partOfEncounter)));
            }
            fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER, Constants.FORWARD_SLASH, encounterDetailsDTO.getId()),
                    StringUtil.concatString(Constants.FHIR_BASE_URL, encounterDetailsDTO.getId()),
                    Bundle.HTTPVerb.PUT, encounter, bundle, encounterDetailsDTO.getProvenance());
        });


    }

    /**
     * Create Observation for yes or no questions
     *
     * @param encounterDetailsDTO Assessment Details
     * @param name                QuestionName
     * @param value               answer value
     * @param identifier          observation unique value
     * @param bundle              Bundle Object
     */
    public void createObservation(EncounterDetailsDTO encounterDetailsDTO,
                                  String name,
                                  Boolean value,
                                  String identifier,
                                  Bundle bundle) {
        if (!Objects.isNull(value)) {
            String uuid = fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            String url = StringUtil.concatString(String.valueOf(ResourceType.Observation),
                    Constants.FORWARD_SLASH,
                    Constants.FHIR_BASE_URL,
                    uuid);
            Observation observation = setObservation(encounterDetailsDTO,
                    name,
                    identifier);
            setValuesToObservation(observation, null, value, null);
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle, encounterDetailsDTO.getProvenance());
        }
    }

    /**
     * Create Observation for String answer questions
     *
     * @param encounterDetailsDTO Assessment Details
     * @param name                QuestionName
     * @param identifier          unique value
     * @param valueString         answer value
     * @param bundle              Bundle Object with observation
     */
    public String createObservation(EncounterDetailsDTO encounterDetailsDTO, String name, String identifier,
                                    String valueString, Bundle bundle) {
        String url = Constants.EMPTY_STRING;
        if (!Objects.isNull(valueString)) {
            String uuid = fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            url = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH,
                    Constants.FHIR_BASE_URL, uuid);
            Observation observation = setObservation(encounterDetailsDTO, name, identifier);
            setValuesToObservation(observation, valueString, null, null);
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle,
                    encounterDetailsDTO.getProvenance());
        }
        return url;
    }

    /**
     * Adds  observation to the bundle.
     *
     * @param observation   FHIR observation
     * @param bundle        Bundle Object
     * @param provenanceDTO provenance Details
     * @return String
     */
    public String addObservationToBundle(Observation observation, Bundle bundle, ProvenanceDTO provenanceDTO) {
        String uuid = fhirUtils.getUniqueId();
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        String url = StringUtil.concatString(String.valueOf(ResourceType.Observation),
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                uuid);
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle, provenanceDTO);
        return url;
    }

    /**
     * Adds an observation component with valueCodeableConcept: one Coding per list item (code and display set to item).
     */
    public void createObservationComponentWithValueCodeableConceptList(List<String> list, String componentCode,
                                                                        List<ObservationComponentComponent> components) {
        if (list == null || list.isEmpty()) {
            return;
        }
        ObservationComponentComponent comp = createObservationComponent(componentCode);
        comp.setValue(codeableConceptFromStringList(list));
        components.add(comp);
    }

    /**
     * Builds a CodeableConcept with one Coding per non-null string (code and display both set to the string).
     */
    private static CodeableConcept codeableConceptFromStringList(List<String> list) {
        CodeableConcept concept = new CodeableConcept();
        for (String item : list) {
            if (item != null) {
                concept.addCoding().setCode(item).setDisplay(item);
            }
        }
        return concept;
    }

    /**
     * Creates and adds to bundle an ANC vaccination and supplements Observation.
     */
    public void createAncVaccinationObservation(EncounterDetailsDTO encounter, VaccinationAndSupplementsDTO dto,
                                                Bundle bundle, ProvenanceDTO provenance) {
        if (dto == null) {
            return;
        }
        Observation obs = setObservation(encounter, Constants.ANC_VACCINATION_SUPPLEMENTS, Constants.ANC_VACCINATION_SUPPLEMENTS);
        List<ObservationComponentComponent> comps = new ArrayList<>();
        createObservationComponent(dto.getTtTdCompleted(), Constants.TT_TD_COMPLETED, comps);
        createObservationComponent(dto.getFolicAcidTotalConsumed(), Constants.FOLIC_ACID_TOTAL_CONSUMED, comps);
        createObservationComponent(dto.getFolicAcidProvided(), Constants.FOLIC_ACID_PROVIDED, comps);
        createObservationComponent(dto.getIfaTotalConsumed(), Constants.IFA_TOTAL_CONSUMED, comps);
        createObservationComponent(dto.getIfaProvided(), Constants.IFA_PROVIDED, comps);
        createObservationComponent(dto.getCalciumTotalConsumed(), Constants.CALCIUM_TOTAL_CONSUMED, comps);
        createObservationComponent(dto.getCalciumProvided(), Constants.CALCIUM_PROVIDED, comps);
        obs.setComponent(comps);
        addObservationToBundle(obs, bundle, provenance);
    }

    /**
     * Creates and adds to bundle an ANC danger signs Observation (three components with valueCodeableConcept each).
     */
    public void createAncDangerSignsObservation(EncounterDetailsDTO encounter, DangerSignsRiskIdentificationDTO dto,
                                                Bundle bundle, ProvenanceDTO provenance) {
        if (dto == null) {
            return;
        }
        Observation obs = setObservation(encounter, Constants.ANC_DANGER_SIGNS, Constants.ANC_DANGER_SIGNS);
        List<ObservationComponentComponent> comps = new ArrayList<>();
        createObservationComponentWithValueCodeableConceptList(dto.getDangerSignsExperienced13To27(),
                Constants.DANGER_SIGNS_13_27, comps);
        createObservationComponentWithValueCodeableConceptList(dto.getDangerSignsExperienced12(),
                Constants.DANGER_SIGNS_12, comps);
        createObservationComponentWithValueCodeableConceptList(dto.getDangerSignsExperienced28To40(),
                Constants.DANGER_SIGNS_28_40, comps);
        obs.setComponent(comps);
        addObservationToBundle(obs, bundle, provenance);
    }

    /**
     * Creates and adds to bundle an ANC medical history / physical examination Observation (vitals and edema; list fields are in pregnancyInfos).
     */
    public void createAncMedicalHistoryObservation(EncounterDetailsDTO encounter, MedicalHistoryPhysicalExaminationDTO dto,
                                                    Bundle bundle, ProvenanceDTO provenance) {
        if (dto == null) {
            return;
        }
        Observation obs = setObservation(encounter, Constants.ANC_MEDICAL_HISTORY_PHYSICAL_EXAM, Constants.ANC_MEDICAL_HISTORY_PHYSICAL_EXAM);
        List<ObservationComponentComponent> comps = new ArrayList<>();
        createObservationComponent(dto.getEdema(), Constants.EDEMA, comps);
        createObservationComponent(dto.getWeight(), Constants.WEIGHT, comps, dto.getWeightUnit() != null ? dto.getWeightUnit() : Constants.KG);
        createObservationComponent(dto.getHeight(), Constants.HEIGHT, comps, dto.getHeightUnit() != null ? dto.getHeightUnit() : Constants.CM);
        createObservationComponent(dto.getBmi(), Constants.BMI, comps, Constants.KGM2);
        createObservationComponent(dto.getSystolic(), Constants.SYSTOLIC, comps);
        createObservationComponent(dto.getDiastolic(), Constants.DIASTOLIC, comps);
        createObservationComponent(dto.getPulse(), Constants.PULSE, comps);
        createObservationComponent(dto.getTemperature(), Constants.TEMPERATURE, comps, dto.getTemperatureUnit() != null ? dto.getTemperatureUnit() : "");
        createObservationComponent(dto.getFundalHeight(), Constants.FUNDAL_HEIGHT, comps, dto.getFundalHeightUnit() != null ? dto.getFundalHeightUnit() : Constants.CM);
        obs.setComponent(comps);
        addObservationToBundle(obs, bundle, provenance);
    }

    /**
     * Creates and adds to bundle an ANC point of care investigations Observation.
     */
    public void createAncPointOfCareObservation(EncounterDetailsDTO encounter, PointOfCareInvestigationsDTO dto,
                                                Bundle bundle, ProvenanceDTO provenance) {
        if (dto == null) {
            return;
        }
        Observation obs = setObservation(encounter, Constants.ANC_POINT_OF_CARE_INVESTIGATIONS, Constants.ANC_POINT_OF_CARE_INVESTIGATIONS);
        List<ObservationComponentComponent> comps = new ArrayList<>();
        createObservationComponent(dto.getUrinaryAlbumin(), Constants.URINARY_ALBUMIN, comps);
        createObservationComponent(dto.getUrinaryBilirubin(), Constants.URINARY_BILIRUBIN, comps);
        createObservationComponent(dto.getUrinarySugar(), Constants.URINARY_SUGAR, comps);
        createObservationComponent(dto.getBloodSugar(), Constants.BLOOD_SUGAR, comps);
        createObservationComponent(dto.getBloodSugarFasting(), Constants.BLOOD_SUGAR_FASTING, comps, dto.getBloodSugarFastingUnit() != null ? dto.getBloodSugarFastingUnit() : "");
        createObservationComponent(dto.getBloodSugarRandom(), Constants.BLOOD_SUGAR_RANDOM, comps, dto.getBloodSugarRandomUnit() != null ? dto.getBloodSugarRandomUnit() : "");
        createObservationComponent(dto.getHemoglobin(), Constants.HEMOGLOBIN, comps, dto.getHemoglobinUnit() != null ? dto.getHemoglobinUnit() : "");
        obs.setComponent(comps);
        addObservationToBundle(obs, bundle, provenance);
    }

    /**
     * Creates and adds to bundle an ANC services and birth preparedness Observation.
     */
    public void createAncBirthPreparednessObservation(EncounterDetailsDTO encounter, AncServicesBirthPreparednessDTO dto,
                                                       Bundle bundle, ProvenanceDTO provenance) {
        if (dto == null) {
            return;
        }
        Observation obs = setObservation(encounter, Constants.ANC_SERVICES_BIRTH_PREPAREDNESS, Constants.ANC_SERVICES_BIRTH_PREPAREDNESS);
        List<ObservationComponentComponent> comps = new ArrayList<>();
        createObservationComponent(dto.getFacilityIdentifiedForDelivery(), Constants.FACILITY_IDENTIFIED_FOR_DELIVERY, comps);
        createObservationComponent(dto.getAncVisitsOtherProviders(), Constants.ANC_VISITS_OTHER_PROVIDERS, comps);
        createObservationComponent(dto.getAncFromMedicalDoctor(), Constants.ANC_FROM_MEDICAL_DOCTOR, comps);
        createObservationComponent(dto.getUltrasound(), Constants.ULTRASOUND, comps);
        obs.setComponent(comps);
        addObservationToBundle(obs, bundle, provenance);
    }

    /**
     * Creates and adds to bundle an ANC BMI category Observation.
     */
    public void createAncBmiCategoryObservation(EncounterDetailsDTO encounter, String bmiCategory,
                                                 Bundle bundle, ProvenanceDTO provenance) {
        if (StringUtils.isBlank(bmiCategory)) {
            return;
        }
        Observation obs = setObservation(encounter, Constants.ANC_BMI_CATEGORY, Constants.ANC_BMI_CATEGORY);
        obs.setValue(new StringType(bmiCategory));
        addObservationToBundle(obs, bundle, provenance);
    }

    /**
     * Creates and adds to bundle a Pregnancy Outcome abortion Observation.
     */
    public void createPregnancyOutcomeAbortionObservation(EncounterDetailsDTO encounter, PregnancyOutcomeAbortionDTO dto,
                                                          Bundle bundle, ProvenanceDTO provenance) {
        if (dto == null) {
            return;
        }
        Observation obs = setObservation(encounter, Constants.PREGNANCY_OUTCOME_ABORTION, Constants.PREGNANCY_OUTCOME_ABORTION);
        List<ObservationComponentComponent> comps = new ArrayList<>();
        createObservationComponent(dto.getGestationMonthAtAbortion(), Constants.GESTATION_MONTH_AT_ABORTION, comps);
        createObservationComponent(dto.getTypeOfAbortion(), Constants.TYPE_OF_ABORTION, comps);
        obs.setComponent(comps);
        addObservationToBundle(obs, bundle, provenance);
    }

    /**
     * Creates and adds to bundle a Pregnancy Outcome delivery Observation.
     */
    public void createPregnancyOutcomeDeliveryObservation(EncounterDetailsDTO encounter, PregnancyOutcomeDeliveryDTO dto,
                                                          Bundle bundle, ProvenanceDTO provenance) {
        if (dto == null) {
            return;
        }
        Observation obs = setObservation(encounter, Constants.PREGNANCY_OUTCOME_DELIVERY, Constants.PREGNANCY_OUTCOME_DELIVERY);
        List<ObservationComponentComponent> comps = new ArrayList<>();
        createObservationComponent(dto.getPlaceOfDelivery(), Constants.PLACE_OF_DELIVERY, comps);
        createObservationComponent(dto.getModeOfDelivery(), Constants.MODE_OF_DELIVERY, comps);
        createObservationComponent(dto.getDateOfDelivery(), Constants.DATE_OF_DELIVERY, comps);
        createObservationComponent(dto.getBirthAttendant(), Constants.BIRTH_ATTENDANT, comps);
        createObservationComponent(dto.getAnyComplicationsDuringDelivery(), Constants.ANY_COMPLICATIONS_DURING_DELIVERY, comps);
        createObservationComponentWithValueCodeableConceptList(dto.getComplicationsDuringDelivery(),
                Constants.COMPLICATIONS_DURING_DELIVERY, comps);
        createObservationComponent(dto.getStillbirthNumbers(), Constants.STILL_BIRTH_NUMBERS, comps);
        createObservationComponent(dto.getLiveBirthNumbers(), Constants.LIVE_BIRTH_NUMBERS, comps);
        obs.setComponent(comps);
        addObservationToBundle(obs, bundle, provenance);
    }

    /**
     * Creates and adds to bundle a Pregnancy Outcome maternal death Observation.
     */
    public void createPregnancyOutcomeMaternalDeathObservation(EncounterDetailsDTO encounter,
                                                               PregnancyOutcomeMaternalDeathDTO dto,
                                                               Bundle bundle, ProvenanceDTO provenance) {
        if (dto == null) {
            return;
        }
        Observation obs = setObservation(encounter, Constants.PREGNANCY_OUTCOME_MATERNAL_DEATH, Constants.PREGNANCY_OUTCOME_MATERNAL_DEATH);
        List<ObservationComponentComponent> comps = new ArrayList<>();
        createObservationComponent(dto.getTimeOfDeath(), Constants.TIME_OF_DEATH, comps);
        createObservationComponent(dto.getGestationMonthAtDeath(), Constants.GESTATION_MONTH_AT_DEATH, comps);
        createObservationComponentWithValueCodeableConceptList(dto.getCauseOfDeath(), Constants.CAUSE_OF_DEATH, comps);
        obs.setComponent(comps);
        addObservationToBundle(obs, bundle, provenance);
    }

    /**
     * Creates and adds to bundle Pregnancy Outcome newborn Observations (one per newborn).
     */
    public void createPregnancyOutcomeNewbornObservations(EncounterDetailsDTO encounter,
                                                          List<PregnancyOutcomeNewbornDTO> newbornDetails,
                                                          Bundle bundle, ProvenanceDTO provenance) {
        if (newbornDetails == null || newbornDetails.isEmpty()) {
            return;
        }
        for (PregnancyOutcomeNewbornDTO dto : newbornDetails) {
            Observation obs = setObservation(encounter, Constants.PREGNANCY_OUTCOME_NEWBORN, Constants.PREGNANCY_OUTCOME_NEWBORN);
            List<ObservationComponentComponent> comps = new ArrayList<>();
            createObservationComponent(dto.getIsBabyAlive(), Constants.IS_BABY_ALIVE, comps);
            createObservationComponent(dto.getBirthWeight(), Constants.BIRTH_WEIGHT, comps, Constants.KG);
            createObservationComponent(dto.getSex(), Constants.SEX, comps);
            createObservationComponentWithValueCodeableConceptList(dto.getCauseOfNeonatalDeath(),
                    Constants.CAUSE_OF_NEONATAL_DEATH, comps);
            obs.setComponent(comps);
            addObservationToBundle(obs, bundle, provenance);
        }
    }

    /**
     * Create Birth History for child
     *
     * @param signs               List of signs
     * @param weight              Weight Value
     * @param gestationalAge      Age
     * @param encounterDetailsDTO EncounterDetails
     * @param bundle              Bundle Object
     */
    public void createBirthHistory(List<String> signs, Double weight, Integer gestationalAge,
                                   EncounterDetailsDTO encounterDetailsDTO, Bundle bundle) {
        Map<String, List<MetaDataDTO>> valuesMap = redisTemplate.opsForValue().get(Constants.META);
        BirthHistoryDTO birthHistoryDTO = new BirthHistoryDTO();
        if (valuesMap != null) {
            List<String> symptomsByCategory = valuesMap.get(Constants.SYMPTOM).stream()
                    .filter(metaData -> Constants.BREATHING.equalsIgnoreCase(metaData.getDiseaseType())).map(symptom -> String.valueOf(symptom.getValue()))
                    .toList();
            if (Objects.nonNull(signs)) {
                birthHistoryDTO.setHaveBreathingProblem(signs.stream().anyMatch(symptomsByCategory::contains));
            }
        }
        if (!Objects.isNull(weight)) {
            birthHistoryDTO.setBirthWeight(weight);
            birthHistoryDTO.setBirthWeightCategory(CommonUtils.birthWeight(weight));
        }

        if (!Objects.isNull(gestationalAge)) {
            birthHistoryDTO.setGestationalAge(gestationalAge);
            birthHistoryDTO.setGestationalAgeCategory(CommonUtils.gestationalAge(gestationalAge));
        }
        createVitalObservation(bundle, encounterDetailsDTO, Constants.BIRTH_HISTORY, birthHistoryDTO,
                encounterDetailsDTO.getPatientReference());
    }


    /**
     * Set patientBasic details using Observation
     *
     * @param values Observation map
     * @return PregnancyDetailsDTO patientDetails
     */
    public PregnancyDetailsDTO setPatientBasicDetails(Map<String, Observation> values) {
        PregnancyDetailsDTO pregnancyDetailsDTO = new PregnancyDetailsDTO();
        pregnancyDetailsDTO.setLastMenstrualPeriod(!Objects.isNull(values.get(Constants.LAST_MENSTRUAL_PERIOD)) ? values.get(Constants.LAST_MENSTRUAL_PERIOD)
                .getValueDateTimeType().getValue() : null);
        return pregnancyDetailsDTO;
    }

    /**
     * update Previous encounter details
     *
     * @param identifier Assessment Details
     * @param bundle     Bundle Object
     */
    public void updatePreviousEncounters(List<String> identifier, Bundle bundle, ProvenanceDTO provenanceDTO, String patientReference) {
        String requestUrl = String.format(Constants.UPDATE_ENCOUNTER_PARAMS, FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, identifier, StringUtil.concatString(String.valueOf(ResourceType.Patient),
                Constants.FORWARD_SLASH,
                patientReference));
        Bundle bundleEncounter = restApiUtil.getBatchRequestForCurrentUser(requestUrl);
        bundleEncounter.getEntry().forEach(entry -> {
            Encounter encounter = (Encounter) entry.getResource();
            encounter.setStatus(Encounter.EncounterStatus.FINISHED);
            String id = fhirUtils.getIdFromHistoryUrl(encounter.getId());
            String url = StringUtil.concatString(String.valueOf(ResourceType.Encounter),
                    Constants.FORWARD_SLASH, id);
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, id);
            fhirUtils.setBundle(url,
                    fullUrl,
                    Bundle.HTTPVerb.PUT,
                    encounter,
                    bundle,
                    provenanceDTO);
        });
    }

    /**
     * UHIS-3826 (WB1-B8, PRD use case 7): a record keeps the form versions it was captured on. Each form version the
     * phone sent becomes a meta tag on the Encounter: system {@link FhirIdentifierConstants#FORM_VERSION_SYSTEM_URL},
     * code = form type, version = version number, display = {@code definition <id>}. Nothing else in the Encounter
     * changes. A record without versions (saved before versioning, or from an older app) gets no tag; an incomplete
     * entry is skipped. A form the Encounter is already tagged with keeps its tag, so a later update or a late sync
     * never replaces the version the record was first captured on.
     */
    public static void addFormVersionTags(Encounter encounter, EncounterDetailsDTO encounterDetails) {
        if (Objects.nonNull(encounterDetails)) {
            tagFormVersions(encounter, encounterDetails.getFormVersions());
        }
    }

    /**
     * As {@link #addFormVersionTags(Encounter, EncounterDetailsDTO)}, on any resource: household registrations tag the
     * household Group, member registrations the member's RelatedPerson (PRD UC-07: every record keeps its version).
     */
    public static void tagFormVersions(Resource resource, List<FormVersionRefDTO> formVersions) {
        if (Objects.isNull(resource) || Objects.isNull(formVersions)) {
            return;
        }
        for (FormVersionRefDTO ref : formVersions) {
            if (Objects.isNull(ref) || Objects.isNull(ref.getFormType()) || ref.getFormType().isBlank()
                    || Objects.isNull(ref.getVersion()) || ref.getVersion() < 1) {
                continue;
            }
            String formType = ref.getFormType().trim();
            boolean tagged = resource.getMeta().getTag().stream().anyMatch(tag ->
                    FhirIdentifierConstants.FORM_VERSION_SYSTEM_URL.equals(tag.getSystem()) && formType.equals(tag.getCode()));
            if (!tagged) {
                resource.getMeta().addTag()
                        .setSystem(FhirIdentifierConstants.FORM_VERSION_SYSTEM_URL)
                        .setCode(formType)
                        .setVersion(String.valueOf(ref.getVersion()))
                        .setDisplay(Objects.isNull(ref.getDefinitionId()) ? null : "definition " + ref.getDefinitionId());
            }
        }
    }

    /**
     * Set Encounter using AssessmentDTO
     *
     * @param encounter        FHIR Encounter object
     * @param encounterDetails encounterDetails
     * @param encounterType    encounter Type
     * @return Encounter Object
     */
    public Encounter setEncounter(Encounter encounter, EncounterDetailsDTO encounterDetails, String encounterType, boolean isEncounterCreate) {
        if (isEncounterCreate) {
            Period period = new Period();
            period.setStart(encounterDetails.getStartTime());
            period.setEnd(encounterDetails.getEndTime());
            encounter.setPeriod(period);
        } else {
            Period period = encounter.getPeriod();
            period.setEnd(encounterDetails.getEndTime());
        }
        if (Objects.nonNull(encounterType)) {
            if (!encounter.getIdentifier().stream().anyMatch(identifier -> identifier.getSystem().equals(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL))) {
                encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(encounterType);
            }
        }
        addFormVersionTags(encounter, encounterDetails);
        if (encounterDetails.isPrescribed() && !encounterDetails.isDispensed()) {
            if (!encounter.getIdentifier().stream().anyMatch(identifier -> identifier.getSystem().equals(FhirIdentifierConstants.PRESCRIPTION_STATUS_SYSTEM_URL))) {
                encounter.addIdentifier().setSystem(FhirIdentifierConstants.PRESCRIPTION_STATUS_SYSTEM_URL).setValue(Constants.PRESCRIBED);
            }
        }
        if (encounterDetails.isDispensed()) {
            if (!encounter.getIdentifier().stream().anyMatch(identifier -> identifier.getSystem().equals(FhirIdentifierConstants.PRESCRIPTION_STATUS_SYSTEM_URL))) {
                encounter.addIdentifier().setSystem(FhirIdentifierConstants.PRESCRIPTION_STATUS_SYSTEM_URL).setValue(Constants.PRESCRIPTION_DISPENSED);
            }
        }

        if (encounterDetails.isLabTest()) {
            if (!encounter.getIdentifier().stream().anyMatch(identifier -> identifier.getSystem().equals(FhirIdentifierConstants.INVESTIGATION_STATUS_SYSTEM_URL))) {
                encounter.addIdentifier().setSystem(FhirIdentifierConstants.INVESTIGATION_STATUS_SYSTEM_URL).setValue(Constants.INVESTIGATED);
            }
        }

        if (!Objects.isNull(encounterDetails.getType())) {
            if (!encounter.getIdentifier().stream().anyMatch(identifier -> identifier.getSystem().equals(FhirIdentifierConstants.TYPE_SYSTEM_URL))) {
                encounter.addIdentifier().setSystem(FhirIdentifierConstants.TYPE_SYSTEM_URL).setValue(encounterDetails.getType());
            }
        }

        if (Objects.nonNull(encounterDetails.getFollowUpId())) {
            if (!encounter.getIdentifier().stream().anyMatch(identifier -> identifier.getSystem().equals(FhirIdentifierConstants.FOLLOW_UP_ID_SYSTEM_URL))) {
                encounter.addIdentifier().setSystem(FhirIdentifierConstants.FOLLOW_UP_ID_SYSTEM_URL).setValue(String.valueOf(encounterDetails.getFollowUpId()));
            }
        }
        if (encounterDetails.getVisitNumber() != Constants.ZERO) {
            encounter.addIdentifier().setSystem(FhirIdentifierConstants.VISIT_NUMBER_SYSTEM_URL).setValue(
                    String.valueOf(encounterDetails.getVisitNumber()));
        }

        if (Objects.nonNull(encounterDetails.getVillageId())) {
            if (!encounter.getIdentifier().stream().anyMatch(
                    identifier -> identifier.getSystem().equals(FhirIdentifierConstants.VILLAGE_SYSTEM_URL))) {
                encounter.addIdentifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)
                        .setValue(encounterDetails.getVillageId());
            }
        }

        // Immutable transaction data: the SS tagged at creation is never overwritten on a later update.
        if (Objects.nonNull(encounterDetails.getShasthyaShebikaId()) && encounter.getIdentifier().stream().noneMatch(
                identifier -> identifier.getSystem().equals(FhirIdentifierConstants.ASSESSMENT_SHASTHYA_SHEBIKA_ID_SYSTEM_URL))) {
            encounter.addIdentifier().setSystem(FhirIdentifierConstants.ASSESSMENT_SHASTHYA_SHEBIKA_ID_SYSTEM_URL)
                    .setValue(encounterDetails.getShasthyaShebikaId());
        }

        if (StringUtils.isNotBlank(encounterDetails.getPregnancyEpisodeId())
                && encounter.getIdentifier().stream().noneMatch(
                        identifier -> identifier.getSystem().equals(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL))) {
            encounter.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL)
                    .setValue(encounterDetails.getPregnancyEpisodeId());
        }

        encounter.setServiceProvider(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Organization),
                Constants.FORWARD_SLASH, encounterDetails.getProvenance().getOrganizationId())));
        encounter.setStatus(Encounter.EncounterStatus.INPROGRESS);
        if (StringUtils.isNotBlank(encounterDetails.getPatientReference())) {
            encounter.setSubject(new Reference(StringUtil.concatString(encounterDetails.getPatientReference())));
        } else if (StringUtils.isNotBlank(encounterDetails.getHouseholdId())) {
            encounter.setSubject(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Group),
                    Constants.FORWARD_SLASH,
                    encounterDetails.getHouseholdId())));
        }

        //Add assessment Location
        if (!Objects.isNull(encounterDetails.getLatitude()) && !Objects.isNull(encounterDetails.getLongitude())) {
            Encounter.EncounterLocationComponent component = new Encounter.EncounterLocationComponent();
            Location location = new Location();
            location.getPosition().setLatitude(encounterDetails.getLatitude());
            location.getPosition().setLongitude(encounterDetails.getLongitude());
            component.setLocation(new Reference(location));
            encounter.addLocation(component);
        }

        if (!encounter.getParticipant().stream().anyMatch(participant -> participant.getIndividual().getReference().contains(String.valueOf(ResourceType.RelatedPerson)))) {
            Encounter.EncounterParticipantComponent encounterParticipantPerson = new Encounter.EncounterParticipantComponent();
            encounterParticipantPerson.setIndividual(new Reference(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                    Constants.FORWARD_SLASH, encounterDetails.getMemberId())));
            encounter.addParticipant(encounterParticipantPerson);
        }

        if (!encounter.getParticipant().stream().anyMatch(participant -> participant.getIndividual().getReference().contains(String.valueOf(ResourceType.Practitioner)))) {
            Encounter.EncounterParticipantComponent encounterParticipantComponent = new Encounter.EncounterParticipantComponent();
            encounterParticipantComponent.setIndividual(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Practitioner),
                    Constants.FORWARD_SLASH, encounterDetails.getProvenance().getUserId())));
            encounter.addParticipant(encounterParticipantComponent);
        }

        //Set Diagnosis
        if (!Objects.isNull(encounterDetails.getDiagnosisType())) {
            setDiagnosis(encounter, encounterDetails.getPatientReference(), encounterDetails.getDiagnosisType());
        }
        applyAssessmentCustomStatusExtensions(encounter, encounterDetails.getCustomStatus());
        return encounter;
    }

    /**
     * Stores mobile clinical labels on Encounter as repeated extensions (same URL, valueString each).
     * When {@code customStatus} is non-null, existing extensions with this URL are removed first.
     * Empty list clears; null leaves existing extensions unchanged (backward compatible).
     */
    private void applyAssessmentCustomStatusExtensions(Encounter encounter, List<String> customStatus) {
        if (customStatus == null) {
            return;
        }
        encounter.getExtension().removeIf(
                ext -> FhirIdentifierConstants.ASSESSMENT_CUSTOM_STATUS_EXTENSION_URL.equals(ext.getUrl()));
        for (String label : customStatus) {
            if (isNotBlank(label)) {
                Extension ext = new Extension();
                ext.setUrl(FhirIdentifierConstants.ASSESSMENT_CUSTOM_STATUS_EXTENSION_URL);
                ext.setValue(new StringType(label.trim()));
                encounter.addExtension(ext);
            }
        }
    }

    /**
     * Stores camp details on Encounter extension for CATARACT, NCD, EYE_CARE assessments.
     * Supports either camp_type or camp_date from generalInformation.
     *
     * @param bundle             the FHIR bundle containing the encounter
     * @param encounterId        the encounter resource ID (e.g., "Encounter/urn:uuid:...")
     * @param generalInformation the general information map
     */
    public void applyGeneralInformationExtension(Bundle bundle, String encounterId, Map<String, Object> generalInformation) {
        if (Objects.isNull(generalInformation) || generalInformation.isEmpty()) {
            return;
        }
        Object campType = generalInformation.get("camp_type");
        Object campDate = generalInformation.get("camp_date");
        String extensionUrl = null;
        String extensionValue = null;
        if (Objects.nonNull(campType) && isNotBlank(String.valueOf(campType))) {
            extensionUrl = FhirIdentifierConstants.GENERAL_INFORMATION_CAMP_TYPE_EXTENSION_URL;
            extensionValue = String.valueOf(campType).trim();
        } else if (Objects.nonNull(campDate) && isNotBlank(String.valueOf(campDate))) {
            extensionUrl = FhirIdentifierConstants.GENERAL_INFORMATION_CAMP_DATE_EXTENSION_URL;
            extensionValue = String.valueOf(campDate).trim();
        }
        if (extensionUrl == null) {
            return;
        }
        String encounterIdPart = encounterId.contains(Constants.FORWARD_SLASH)
                ? encounterId.substring(encounterId.lastIndexOf(Constants.FORWARD_SLASH) + 1)
                : encounterId;
        addExtension(bundle, encounterIdPart, extensionUrl, extensionValue);
    }

    private static void addExtension(Bundle bundle, String encounterIdPart, String extensionUrl, String extensionValue) {
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            Resource resource = entry.getResource();
            if (resource instanceof Encounter encounter) {
                String resourceId = entry.getFullUrl();
                if (resourceId != null && resourceId.contains(encounterIdPart)) {
                    encounter.getExtension().removeIf(
                            ext -> FhirIdentifierConstants.GENERAL_INFORMATION_CAMP_TYPE_EXTENSION_URL.equals(ext.getUrl())
                                    || FhirIdentifierConstants.GENERAL_INFORMATION_CAMP_DATE_EXTENSION_URL.equals(ext.getUrl()));
                    Extension ext = new Extension();
                    ext.setUrl(extensionUrl);
                    ext.setValue(new StringType(extensionValue));
                    encounter.addExtension(ext);
                    break;
                }
            }
        }
    }

    /**
     * Extracts general information camp type from Encounter extensions.
     *
     * @param encounter the FHIR Encounter resource
     * @return the general information camp type, or null if not present
     */
    public String extractGeneralInformationFromEncounter(Encounter encounter) {
        if (encounter == null) {
            return null;
        }
        return encounter.getExtension().stream()
                .filter(ext -> FhirIdentifierConstants.GENERAL_INFORMATION_CAMP_TYPE_EXTENSION_URL.equals(ext.getUrl()))
                .filter(ext -> ext.getValue() instanceof StringType)
                .map(ext -> ((StringType) ext.getValue()).getValue())
                .findFirst()
                .orElse(null);
    }

    /**
     * Set Diagnosis values to the encounter
     *
     * @param encounter        encounter object
     * @param patientReference patient Reference
     * @param type             encounterType
     */
    public void setDiagnosis(Encounter encounter, String patientReference, String type) {
        if (!Objects.isNull(patientReference) && !patientReference.contains(Constants.FHIR_BASE_URL)) {
            Bundle bundle;
            if (type.equals(Constants.TB)) {
                bundle = restApiUtil.getAllPagesForCurrentUser(
                        String.format(Constants.CONDITION_QUERY_FOR_TB, fhirUtils.getIdFromResourceUrl(patientReference), Constants.DIAGNOSIS, Constants.SITE_OF_DISEASE, Constants.ORGAN_AFFECTED, type));
            } else {
                bundle = restApiUtil.getAllPagesForCurrentUser(
                        String.format(Constants.CONDITION_QUERY, fhirUtils.getIdFromResourceUrl(patientReference), type));
            }
            List<Encounter.DiagnosisComponent> diagnosisList = new ArrayList<>();
            bundle.getEntry().forEach(condition -> {
                Encounter.DiagnosisComponent component = new Encounter.DiagnosisComponent();
                component.setCondition(new Reference(
                        StringUtil.concatString(String.valueOf(ResourceType.Condition), Constants.FORWARD_SLASH,
                                condition.getResource().getIdPart())));
                diagnosisList.add(component);
            });
            if (!diagnosisList.isEmpty()) {
                encounter.setDiagnosis(diagnosisList);
            }
        }
    }

    /**
     * Map Condition o diagnosis
     *
     * @param condition              Condition object
     * @param isMedicalReviewSummary util conversion
     * @param type                   type of the review
     * @return DiseaseDTO object
     */
    public DiagnosisDTO.DiseaseDTO mapToDiagnosis(Condition condition, boolean isMedicalReviewSummary, String type) {
        DiagnosisDTO.DiseaseDTO disease = new DiagnosisDTO.DiseaseDTO();
        disease.setDiseaseCategory(isMedicalReviewSummary ? (Objects.isNull(fhirUtils.getText(condition.getCategory().getFirst().getText())) ?
                condition.getCategory().getFirst().getText() : fhirUtils.getText(condition.getCategory().getFirst().getText())) : condition.getCategory().getFirst().getText());
        disease.setDiseaseCondition(isMedicalReviewSummary ? (Objects.isNull(fhirUtils.getText(condition.getCode().getText())) ?
                condition.getCode().getText() : fhirUtils.getText(condition.getCode().getText())) : condition.getCode().getText());
        if (!Objects.isNull(type) && type.equals(Constants.TB)) {
            condition.getIdentifier().forEach(condtionIdentifier -> {
                if (condtionIdentifier.getSystem().equals(FhirIdentifierConstants.CONDITION_SYSTEM_URL)) {
                    disease.setType(condtionIdentifier.getValue().equals(Constants.SITE_OF_DISEASE)
                            ? Constants.SITE_OF_DISEASE : (condtionIdentifier.getValue().equals(Constants.ORGAN_AFFECTED)
                            ? Constants.ORGAN_AFFECTED : type)
                    );
                }
            });
        } else {
            disease.setType(type);
        }
        return disease;
    }

    /**
     * <p>
     * This method extracts the provisional diagnosis details from a given Bundle.
     * </p>
     *
     * @param bundle the FHIR Bundle containing Condition resources
     * @return a List of Strings containing the text of each provisional diagnosis
     */
    public List<String> getProvisionalDiagnosisDetails(Bundle bundle) {
        List<String> provisionalDiagnosis = new ArrayList<>();
        for (Bundle.BundleEntryComponent resource : bundle.getEntry()) {
            Condition condition = (Condition) resource.getResource();
            List<CodeableConcept> categories = condition.getCategory();
            categories.forEach(category -> {
                provisionalDiagnosis.add(category.getText());
            });
        }
        return provisionalDiagnosis;
    }

    /**
     * Map diagnosis details for a patient.
     * <p>
     * This method accepts a {@link Bundle} identifying the patient and returns detailed information
     * about the patient's diagnosis.
     * </p>
     *
     * @param bundle The {@link Bundle} identifying the patient.
     * @return A {@link ConfirmDiagnosisDTO} containing detailed diagnosis information.
     */
    public ConfirmDiagnosisDTO mapToDiagnosis(Bundle bundle) {
        ConfirmDiagnosisDTO confirmDiagnosisDTO = new ConfirmDiagnosisDTO();
        List<Map<String, String>> diagnosis = new ArrayList<>();
        AtomicReference<String> notes = new AtomicReference<>();
        List<String> mentalHealthLevels = new ArrayList<>();
        for (Bundle.BundleEntryComponent resource : bundle.getEntry()) {
            Condition condition = (Condition) resource.getResource();
            List<CodeableConcept> categories = condition.getCategory();
            condition.getIdentifier().forEach(identifier -> {
                if (identifier.getSystem().equals(FhirIdentifierConstants.PATIENT_DIAGNOSIS_OTHER_IDENTIFIER_URL)) {
                    notes.set((Objects.nonNull(condition.getNote()) &&
                            !condition.getNote().isEmpty())
                            ? condition.getNote().getFirst().getText() : null);
                }
            });
            categories.forEach(category -> {
                Map<String, String> categoryMap = new HashMap<>();
                String value = category.getText();
                if (Objects.nonNull(fhirUtils.getCodeDetails().get(value))) {
                    categoryMap.put(Constants.NAME, fhirUtils.getCodeDetails().get(value).getText());
                    categoryMap.put(Constants.DISPLAY_VALUE, fhirUtils.getText(value));
                } else {
                    String name = value.replaceAll(Constants.WORD_SPACE_REGEX, "$1 $2").toLowerCase();
                    name = name.substring(Constants.ZERO, Constants.ONE).toUpperCase() + name.substring(Constants.ONE);
                    categoryMap.put(Constants.NAME, name);
                }
                categoryMap.put(Constants.VALUE, value);
                if (FhirConstants.ANXIETY.equals(category.getText())) {
                    mentalHealthLevels.add(Constants.GAD7);
                }
                if (FhirConstants.DEPRESSION.equals(category.getText())) {
                    mentalHealthLevels.add(Constants.PHQ9);
                }
                diagnosis.add(categoryMap);
            });
        }
        confirmDiagnosisDTO.setDiagnosis(diagnosis);
        confirmDiagnosisDTO.setIsConfirmDiagnosis(Boolean.TRUE);
        confirmDiagnosisDTO.setDiagnosisNotes(notes.get());
        confirmDiagnosisDTO.setMentalHealthLevels(mentalHealthLevels);
        return confirmDiagnosisDTO;
    }

    /**
     * Set Observation Resource using Reference values
     *
     * @param encounterDetailsDTO encounterDetails
     * @param name                Question Name
     * @param identifier          unique value
     * @return Observation Object
     */
    public Observation setObservation(EncounterDetailsDTO encounterDetailsDTO, String name,
                                      String identifier) {
        Observation observation = new Observation();
        if (!Objects.isNull(identifier)) {
            observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(identifier);
        }

        observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
        if (!Objects.isNull(encounterDetailsDTO.getId())) {
            observation.setEncounter(new Reference(encounterDetailsDTO.getId().contains(Constants.FORWARD_SLASH)?
                    encounterDetailsDTO.getId(): String.format(FhirConstants.ENCOUNTER_ID, encounterDetailsDTO.getId())));
        }
        observation.getEffectiveDateTimeType().setValue(encounterDetailsDTO.getProvenance().getModifiedDate());
        if (!Objects.isNull(encounterDetailsDTO.getPatientReference())) {
            observation.setSubject(new Reference(encounterDetailsDTO.getPatientReference().contains(Constants.FORWARD_SLASH)?
                    encounterDetailsDTO.getPatientReference():
                    String.format(FhirConstants.PATIENT_ID, encounterDetailsDTO.getPatientReference())));
        }
        observation.addPerformer(new Reference(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                Constants.FORWARD_SLASH, encounterDetailsDTO.getMemberId())));
        observation.setCode(fhirUtils.setCodes(name));
        return observation;
    }

    /**
     * Set Answer To Observation
     *
     * @param observation Observation
     * @param valueString String value
     * @param answer      boolean value
     * @param date        date value
     */
    public void setValuesToObservation(Observation observation, String valueString, Boolean answer, Date date) {
        if (!Objects.isNull(answer)) {
            observation.getValueCodeableConcept().addCoding()
                    .setSystem(FhirIdentifierConstants.FHIR_YES_NO_CODE)
                    .setCode((answer ? Constants.YES_CODE : Constants.NO_CODE))
                    .setDisplay(answer ? Constants.YES : Constants.NO);
            observation.getValueCodeableConcept().setText(answer ? Constants.YES : Constants.NO);
        } else if (!Objects.isNull(valueString)) {
            observation.getValueStringType().setValue(valueString);
        } else if (!Objects.isNull(date)) {
            observation.getValueDateTimeType().setValue(date);
        }
    }

    /**
     * Creates notes mapping.
     *
     * @param title Notes Title
     * @param notes Notes Value
     * @return Observation
     */
    public Observation createNotes(String title, String notes, EncounterDetailsDTO encounterDetailsDTO) {
        Observation observation = setObservation(encounterDetailsDTO, title, title);
        CodeableConcept codeableConcept = new CodeableConcept();
        codeableConcept.setText(notes);
        observation.setValue(codeableConcept);
        return observation;
    }

    /**
     * Set Quantity to the observation
     *
     * @param observation FHIR Observation object
     * @param quantity    Quantity Object
     * @param question    single quantity value
     */
    public void setQuantityToObservation(Observation observation, Quantity quantity,
                                         String question) {
        Observation.ObservationComponentComponent assessmentComponent = new Observation.ObservationComponentComponent();
        if (!Objects.isNull(quantity)) {
            assessmentComponent.setValue(quantity);
        }
        assessmentComponent.getCode().setText(question);
        assessmentComponent.setCode(fhirUtils.setCodes(question));
        observation.addComponent(assessmentComponent);
    }

    /**
     * Set Quantity to the observation
     *
     * @param observation FHIR Observation object
     * @param quantity    Quantity Object
     * @param question    single quantity value
     */
    public void setQuantityToObservation(Observation observation, double quantity,
                                         String question) {
        if (!Objects.isNull(quantity)) {
            ObservationComponentComponent observationComponent = createObservationComponent(question);
            observationComponent.setValue(new Quantity().setValue(quantity));
            observation.addComponent(observationComponent);
        }
    }

    /**
     * Assessment to setMedicationDispense
     *
     * @param encounterDetailsDTO  Assessment Details
     * @param medicationName Medication Name
     * @param status         Coding name
     * @return FHIR MedicationRequest Object
     */
    public MedicationDispense setMedicationDispense(EncounterDetailsDTO encounterDetailsDTO, String medicationName, String status, String encounterId) {
        MedicationDispense medicationDispense = new MedicationDispense();
        medicationDispense.getMedicationCodeableConcept().setText(medicationName);
        medicationDispense.getMedicationCodeableConcept().setCoding(fhirUtils.setCodes(medicationName).getCoding());
        medicationDispense.setStatus(MedicationDispense.MedicationDispenseStatus.valueOf(status));
        if (!Objects.isNull(encounterDetailsDTO.getPatientReference())) {
            medicationDispense.setSubject(new Reference(encounterDetailsDTO.getPatientReference()));
        }
        medicationDispense.setPerformer(List.of(new MedicationDispense.MedicationDispensePerformerComponent(new Reference(
                StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                        Constants.FORWARD_SLASH, encounterDetailsDTO.getMemberId())))));
        medicationDispense.setContext(new Reference(encounterId));
        return medicationDispense;
    }

    /**
     * Assessment to setMedicationRequest
     *
     * @param assessmentDTO  Assessment Details
     * @param medicationName Medication Name
     * @param coding         Coding name
     * @return FHIR MedicationRequest Object
     */
    public MedicationRequest setMedicationRequest(AssessmentDTO assessmentDTO, String medicationName,
                                                  List<Coding> coding, String status) {
        MedicationRequest medicationRequest = new MedicationRequest();
        medicationRequest.getMedicationCodeableConcept().setText(medicationName);
        medicationRequest.getMedicationCodeableConcept().setCoding(coding);
        medicationRequest.setStatus(MedicationRequest.MedicationRequestStatus.valueOf(status));
        if (assessmentDTO.getEncounter().isReferred()) {
            medicationRequest.setSubject(new Reference(assessmentDTO.getEncounter().getPatientReference()));
        }
        medicationRequest.setPerformer(new Reference(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                Constants.FORWARD_SLASH, assessmentDTO.getEncounter().getMemberId())));
        medicationRequest.setEncounter(new Reference(assessmentDTO.getId()));
        return medicationRequest;
    }

    /**
     * Create Observation Component BOOLEAN and add.
     *
     * @param value      Boolean value
     * @param question   Quest value
     * @param components Observation Component
     */
    public void createObservationComponent(Boolean value,
                                           String question,
                                           List<ObservationComponentComponent> components) {
        if (!Objects.isNull(value)) {
            ObservationComponentComponent observationComponent = createObservationComponent(question);
            observationComponent.getValueCodeableConcept().addCoding()
                    .setSystem(FhirIdentifierConstants.FHIR_YES_NO_CODE)
                    .setCode((value ? Constants.YES_CODE : Constants.NO_CODE))
                    .setDisplay(value ? Constants.YES : Constants.NO);
            observationComponent.getValueCodeableConcept().setText(value ? Constants.YES : Constants.NO);
            components.add(observationComponent);
        }
    }

    /**
     * Create Observation Component BOOLEAN and add.
     *
     * @param value      Boolean value
     * @param question   Quest value
     * @return observation component
     */
    public ObservationComponentComponent createObservationComponent(Boolean value, String question) {
        ObservationComponentComponent component = null;
        if (Objects.nonNull(value)) {
            component = createObservationComponent(question);
            component.getValueCodeableConcept().addCoding().setSystem(FhirIdentifierConstants.FHIR_YES_NO_CODE)
                    .setCode((value ? Constants.YES_CODE : Constants.NO_CODE))
                    .setDisplay(value ? Constants.YES : Constants.NO);
            component.getValueCodeableConcept().setText(value ? Constants.YES : Constants.NO);
        }
        return component;
    }

    /**
     * Create Observation Component Date and add.
     *
     * @param value      Date value
     * @param question   Question Value
     * @param components Observation Component
     */
    public void createObservationComponent(Date value, String question, List<ObservationComponentComponent> components) {
        if (!Objects.isNull(value)) {
            ObservationComponentComponent observationComponent = createObservationComponent(question);
            observationComponent.setValue(new DateTimeType(value));
            components.add(observationComponent);
        }
    }

    /**
     * Create Observation Component String and add.
     *
     * @param value      String value
     * @param question   Question value
     * @param components Observation Component
     */
    public void createObservationComponent(String value,
                                           String question,
                                           List<ObservationComponentComponent> components) {
        if (!Objects.isNull(value)) {
            ObservationComponentComponent observationComponent = createObservationComponent(question);
            observationComponent.setValue(fhirUtils.createCodeableConcept(value));
            components.add(observationComponent);
        }
    }

    /**
     * Creates one observation component with code.text = question (param name) and valueCodeableConcept
     * containing multiple codings (one per value in the list). Used for array responses like postpartumDangerSigns.
     *
     * @param codeValues List of code values (e.g. ["heavyBleeding", "breastPainSwellingFever"])
     * @param question  Param name for code.text
     * @param components List to add the component to
     */
    public void createObservationComponentWithCodeList(List<String> codeValues, String question,
                                                       List<ObservationComponentComponent> components) {
        if (Objects.isNull(codeValues) || codeValues.isEmpty()) {
            return;
        }
        ObservationComponentComponent component = createObservationComponent(question);
        CodeableConcept valueConcept = new CodeableConcept();
        for (String code : codeValues) {
            if (code != null && !code.trim().isEmpty()) {
                valueConcept.addCoding(new Coding().setCode(code));
            }
        }
        if (!valueConcept.getCoding().isEmpty()) {
            component.setValue(valueConcept);
            components.add(component);
        }
    }

    /**
     * Adds a component whose value is a JSON string (e.g. map or list), stored as {@link StringType} for correct round-trip.
     *
     * @param json         JSON payload; null/blank is skipped
     * @param componentKey code.text for the component (must match parse logic on read)
     * @param components   list to append to
     */
    public void createObservationComponentJsonValue(String json, String componentKey,
            List<ObservationComponentComponent> components) {
        if (json == null || json.isBlank()) {
            return;
        }
        ObservationComponentComponent observationComponent = createObservationComponent(componentKey);
        observationComponent.setValue(new StringType(json));
        components.add(observationComponent);
    }

    /**
     * Create Observation Component String and add.
     *
     * @param value      String value
     * @param question   Question value
     * @param components Observation Component
     */
    public void createObservationComponent(Double value,
                                           String question,
                                           List<ObservationComponentComponent> components, String unit) {
        if (!Objects.isNull(value)) {
            ObservationComponentComponent observationComponent = createObservationComponent(question);
            observationComponent.setValue(new Quantity(value).setUnit(unit));
            components.add(observationComponent);
        }
    }

    /**
     * Creates an observation component and adds it to the provided list if the value is not null.
     *
     * @param value      The integer value for the observation component.
     * @param question   The question associated with the observation component.
     * @param components The list of observation components to which the new component will be added.
     */
    public void createObservationComponent(Integer value,
                                           String question,
                                           List<ObservationComponentComponent> components) {
        if (!Objects.isNull(value)) {
            ObservationComponentComponent observationComponent = createObservationComponent(question);
            observationComponent.setValue(new Quantity().setValue(value));
            observationComponent.setCode(fhirUtils.setCodes(question));
            components.add(observationComponent);
        }
    }

    /**
     * Create Observation Component
     *
     * @param question Question value
     * @return FHIR ObservationComponentComponent
     */
    public ObservationComponentComponent createObservationComponent(String question) {
        ObservationComponentComponent observationComponent = new ObservationComponentComponent();
        observationComponent.setCode(fhirUtils.setCodes(question));
        return observationComponent;
    }

    /**
     * Adds one observation component with the same code and valueCodeableConcept.coding array for all values.
     * Use when multiple values share the same question/code (e.g. childFeedLast24Hrs: mothersBreastMilk, formulaMilk).
     *
     * @param values     List of values (each becomes a coding in valueCodeableConcept.coding)
     * @param question   Question/code for the component
     * @param components List to add the single component to
     */
    public void createObservationComponent(List<String> values, String question,
                                           List<ObservationComponentComponent> components) {
        if (Objects.nonNull(values) && !values.isEmpty()) {
            ObservationComponentComponent component = createObservationComponent(question);
            component.setValue(fhirUtils.createCodeableConceptWithMultipleCodings(values));
            components.add(component);
        }
    }

    /**
     * Map Assessment to DiagnosticReport
     *
     * @param name          Report Name
     * @param assessmentDTO Assessment Details
     * @param result        Result value
     * @param reference     Observation reference
     * @return FHIR DiagnosticReport Object
     */
    public DiagnosticReport mapDiagnosticReport(String name,
                                                AssessmentDTO assessmentDTO,
                                                String result,
                                                String reference) {
        DiagnosticReport diagnosticReport = new DiagnosticReport();
        diagnosticReport.setEncounter(new Reference(assessmentDTO.getId()));
        diagnosticReport.setCode(fhirUtils.setCodes(name));
        diagnosticReport.setConclusion(result);
        if (assessmentDTO.getEncounter().isReferred()) {
            diagnosticReport.setSubject(new Reference(assessmentDTO.getEncounter().getPatientReference()));
        }
        diagnosticReport.setStatus(Constants.NOT_APPLICABLE.equals(result) ? DiagnosticReport.DiagnosticReportStatus.REGISTERED
                : DiagnosticReport.DiagnosticReportStatus.FINAL);
        diagnosticReport.addResult(new Reference(reference));
        return diagnosticReport;
    }

    /**
     * Set Service request to ReferralTicketDTO
     *
     * @param serviceRequest    FHIR serviceRequest object
     * @param referralTicketDTO ticket dto
     * @param resourceMap       other supporting resources
     * @return ReferralTicketDTO Ticket Details
     */
    public ReferralTicketDTO setReferralTicket(ServiceRequest serviceRequest, ReferralTicketDTO referralTicketDTO,
                                               Map<String, Resource> resourceMap, Map<String, Provenance> provenanceMap) {
        String id = fhirUtils.getIdFromHistoryUrl(serviceRequest.getId());
        referralTicketDTO.setId(id);
        referralTicketDTO.setReferredReason(serviceRequest.getPatientInstruction());
        referralTicketDTO.setReferredDate(serviceRequest.getAuthoredOn());
        serviceRequest.getIdentifier().forEach(identifier -> {
            if (FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem())) {
                referralTicketDTO.setPatientStatus(changePatientStatusToDisplayFormat(identifier.getValue()));
            } else if (FhirIdentifierConstants.REFERRAL_FACILITY_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {
                referralTicketDTO.setReferralFacilityType(identifier.getValue());
            }
        });
        Practitioner practitioner = userService.getUserById(
                provenanceMap.get(serviceRequest.getIdPart()).getAgent().getFirst().getWho().getReference());
        referralTicketDTO.setReferredBy(practitioner.getName().getFirst().getText());
        practitioner.getTelecom().forEach(teleCom -> {
            if (Constants.PHONE_FHIR.equals(String.valueOf(teleCom.getSystem()))) {
                referralTicketDTO.setPhoneNumber(teleCom.getValue());
            }
        });
        serviceRequest.getPerformer().forEach(resource -> {
            if (ResourceType.Organization.equals(resourceMap.get(resource.getReference()).getResourceType())) {
                //set Referred Site Name
                Organization organization = (Organization) resourceMap.get(resource.getReference());
                referralTicketDTO.setReferredTo(organization.getName());
            }
        });
        return referralTicketDTO;
    }

    /**
     * Set Signs into observation
     *
     * @param signs               List of signs
     * @param encounterDetailsDTO Reference
     * @param identifier          unique value
     * @param note                sign note
     * @return Observation Object
     */
    public Observation createSignsObservation(List<String> signs, EncounterDetailsDTO encounterDetailsDTO,
                                              String identifier, String note) {
        if (Objects.isNull(signs) || signs.isEmpty()) {
            return null;
        }
        Observation observation = new Observation();
        populateObservationShellFromEncounter(observation, encounterDetailsDTO, identifier, note);
        signs.forEach(sign -> {
            createObservationComponent(Boolean.TRUE, sign, observation.getComponent());
        });
        return observation;
    }

    /**
     * Observation for mobile family-planning method checklist: one component per selected method; each uses
     * {@code component.code.text} = {@code familyPlanningMethods} ({@link Constants#FAMILY_PLANNING_METHODS}) and
     * {@code valueCodeableConcept.text} = the method code (e.g. {@code pills}), text-only value (no LOINC coding).
     */
    public Observation createFamilyPlanningMethodsObservation(List<String> methods, EncounterDetailsDTO encounterDetailsDTO,
                                                              String identifier, String note) {
        if (Objects.isNull(methods) || methods.isEmpty()) {
            return null;
        }
        Observation observation = new Observation();
        populateObservationShellFromEncounter(observation, encounterDetailsDTO, identifier, note);
        for (String method : methods) {
            if (StringUtils.isNotBlank(method)) {
                createObservationComponentTextOnly(method.trim(), Constants.FAMILY_PLANNING_METHODS,
                        observation.getComponent());
            }
        }
        return observation;
    }

    /**
     * Shared identifier, status, encounter, code, subject, and performer for sign-list and FP-methods observations.
     */
    private void populateObservationShellFromEncounter(Observation observation, EncounterDetailsDTO encounterDetailsDTO,
                                                       String identifier, String note) {
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(identifier);
        observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
        observation.setEncounter(new Reference(encounterDetailsDTO.getId()));
        if (!Objects.isNull(note)) {
            observation.addNote(new Annotation().setText(note));
        }
        observation.setCode(fhirUtils.setCodes(identifier));
        if (!Objects.isNull(encounterDetailsDTO.getPatientReference())) {
            observation.setSubject(new Reference(encounterDetailsDTO.getPatientReference()));
        }
        if (!Objects.isNull(encounterDetailsDTO.getMemberId())) {
            observation.addPerformer(new Reference(
                    StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH,
                            encounterDetailsDTO.getMemberId())));
        }
    }

    /**
     * One observation component: {@code code} from {@code componentCode}, value {@code valueCodeableConcept} with text only.
     */
    private void createObservationComponentTextOnly(String valueText, String componentCode,
                                                    List<ObservationComponentComponent> components) {
        if (StringUtils.isBlank(valueText)) {
            return;
        }
        ObservationComponentComponent observationComponent = createObservationComponent(componentCode);
        observationComponent.setValue(new CodeableConcept().setText(valueText));
        components.add(observationComponent);
    }

    /**
     * Creates an Observation for the APGAR score at one minute.
     *
     * @param apgarScoreDTO       List of APGARScoreDTO objects containing the APGAR score components.
     * @param encounterDetailsDTO Reference to the encounter.
     * @param identifier          Identifier for the observation.
     * @return An Observation object representing the APGAR score at one minute, or null if the apgarComponents list is empty.
     */
    public Observation createApgarObservationComponent(APGARScoreDTO apgarScoreDTO,
                                                       EncounterDetailsDTO encounterDetailsDTO,
                                                       String identifier) {
        Observation observation = setObservation(encounterDetailsDTO, identifier, identifier);
        observation.setValue(new Quantity(apgarScoreDTO.getOneMinuteTotalScore()));
        createObservationComponent(apgarScoreDTO.getActivity(), Constants.ACTIVITY,
                observation.getComponent());
        createObservationComponent(apgarScoreDTO.getPulse(), Constants.PULSE, observation.getComponent());
        createObservationComponent(apgarScoreDTO.getGrimace(), Constants.GRIMACE,
                observation.getComponent());
        createObservationComponent(apgarScoreDTO.getAppearance(), Constants.APPEARANCE,
                observation.getComponent());
        createObservationComponent(apgarScoreDTO.getRespiration(), Constants.RESPIRATION,
                observation.getComponent());
        return observation;
    }

    /**
     * create Referral Ticket for a patient
     *
     * @param referralDetailsDTO Ticket Details
     * @return ServiceRequest Object
     */
    public ServiceRequest createReferralTicket(ReferralDetailsDTO referralDetailsDTO) {
        boolean isRecoveredPatient =
                referralDetailsDTO.getPatientStatus().toLowerCase().contains(Constants.RECOVERED.toLowerCase());
        ServiceRequest serviceRequest = new ServiceRequest();
        serviceRequest.addIdentifier()
                .setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(isRecoveredPatient ? Constants.RECOVERED : referralDetailsDTO.getPatientStatus());
        serviceRequest.addIdentifier()
                .setSystem(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL)
                .setValue(Objects.isNull(referralDetailsDTO.getCurrentPatientStatus()) ?
                        referralDetailsDTO.getPatientStatus() : referralDetailsDTO.getCurrentPatientStatus());
        serviceRequest.addIdentifier().setSystem(FhirIdentifierConstants.TICKET_CATEGORY_SYSTEM_URL)
                .setValue(referralDetailsDTO.getCategory());
        serviceRequest.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(referralDetailsDTO.getEncounterType());
        serviceRequest.setAuthoredOn(Objects.nonNull(referralDetailsDTO.getDateOfOnset()) ? referralDetailsDTO.getDateOfOnset() : referralDetailsDTO.getProvenance().getModifiedDate());
        serviceRequest.setPatientInstruction(referralDetailsDTO.getReferredReason());
        if (!Objects.isNull(referralDetailsDTO.getEncounterId())) {
            serviceRequest.setEncounter(new Reference(referralDetailsDTO.getEncounterId()));
        }
        if (!Objects.isNull(referralDetailsDTO.getNextVisitDate())) {
            serviceRequest.setOccurrence(new DateTimeType(referralDetailsDTO.getNextVisitDate()));
        }

        //Add current organization
        serviceRequest.setRequester(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Organization),
                Constants.FORWARD_SLASH, referralDetailsDTO.getProvenance().getOrganizationId())));
        serviceRequest.addPerformer(new Reference(
                StringUtil.concatString(String.valueOf(ResourceType.Practitioner), Constants.FORWARD_SLASH,
                        !Objects.isNull(referralDetailsDTO.getReferredClinicianId()) ?
                                referralDetailsDTO.getReferredClinicianId() :
                                referralDetailsDTO.getProvenance().getUserId())));
        serviceRequest.addPerformer(new Reference(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson)
                , Constants.FORWARD_SLASH, referralDetailsDTO.getMemberId())));
        serviceRequest.setIntent(ServiceRequest.ServiceRequestIntent.ORDER);
        serviceRequest.setPriority(ServiceRequest.ServiceRequestPriority.URGENT);
        applyReferralStatusAndRequisition(serviceRequest, referralDetailsDTO, isRecoveredPatient);
        if (!Objects.isNull(referralDetailsDTO.getPatientReference())) {
            serviceRequest.setSubject(new Reference(referralDetailsDTO.getPatientReference()));
        }

        if (Boolean.TRUE.equals(referralDetailsDTO.isAutoReferral())) {
            serviceRequest.addNote(new Annotation().setText(Constants.AUTO_REFERRAL_TICKET)
                    .setTime(referralDetailsDTO.getProvenance().getModifiedDate()));
        }
        return serviceRequest;
    }

    private void applyReferralStatusAndRequisition(ServiceRequest serviceRequest,
                                                   ReferralDetailsDTO referralDetailsDTO,
                                                   boolean isRecoveredPatient) {
        if (referralDetailsDTO.isReferred()) {
            serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.ACTIVE);
            if (Objects.nonNull(referralDetailsDTO.getReferredSiteId())) {
                serviceRequest.addPerformer(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Organization),
                        Constants.FORWARD_SLASH, referralDetailsDTO.getReferredSiteId())));
            }
            serviceRequest.setRequisition(new Identifier().setSystem(FhirIdentifierConstants.TICKET_TYPE_SYSTEM_URL).setValue(Constants.MEDICAL_REVIEW));
            addReferralFacilityTypeIdentifierIfPresent(serviceRequest, referralDetailsDTO.getReferralFacilityType());
        } else if (isRecoveredPatient || referralDetailsDTO.getPatientStatus().toLowerCase().contains(Constants.ON_TREATMENT.toLowerCase())) {
            serviceRequest.setStatus(isRecoveredPatient ? ServiceRequest.ServiceRequestStatus.COMPLETED : ServiceRequest.ServiceRequestStatus.ONHOLD);
            serviceRequest.addPerformer(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Organization),
                    Constants.FORWARD_SLASH, referralDetailsDTO.getProvenance().getOrganizationId())));
            serviceRequest.setRequisition(new Identifier().setSystem(FhirIdentifierConstants.TICKET_TYPE_SYSTEM_URL).setValue(referralDetailsDTO.getType()));
        } else {
            serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.UNKNOWN);
            serviceRequest.addPerformer(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Organization),
                    Constants.FORWARD_SLASH, referralDetailsDTO.getProvenance().getOrganizationId())));
            serviceRequest.setRequisition(new Identifier().setSystem(FhirIdentifierConstants.TICKET_TYPE_SYSTEM_URL).setValue(referralDetailsDTO.getType()));
        }
    }

    private void addReferralFacilityTypeIdentifierIfPresent(ServiceRequest serviceRequest, String referralFacilityType) {
        if (Objects.nonNull(referralFacilityType) && !referralFacilityType.isBlank()) {
            serviceRequest.addIdentifier()
                    .setSystem(FhirIdentifierConstants.REFERRAL_FACILITY_TYPE_SYSTEM_URL)
                    .setValue(referralFacilityType);
        }
    }

    /**
     * Saves observations with a list of string values.
     * This method constructs observation resources for each string value in the list
     * and sets them as components of the main observation.
     *
     * @param values The list of string values to be saved as observations.
     */
    public void saveObservationWithList(List<String> values) {
        Observation observation = new Observation();
        observation.setStatus(Observation.ObservationStatus.FINAL);
        // Add components for each string value
        for (String value : values) {
            Observation.ObservationComponentComponent component = new Observation.ObservationComponentComponent();
            component.setCode(new CodeableConcept().setText("Value"));
            component.setValue(new StringType(value));
            observation.addComponent(component);
        }
    }

    /*
     * Create Observation Component String and add.
     *
     * @param value      String value
     * @param question   Question value
     * @param components Observation Component
     */
    public void createObservationComponent(Long value, String unit,
                                           String question,
                                           List<ObservationComponentComponent> components) {
        if (!Objects.isNull(value)) {
            ObservationComponentComponent observationComponent = createObservationComponent(question);
            Quantity quantity = new Quantity(null, value, "http://unitsofmeasure.org", null, unit);
            observationComponent.setValue(quantity);
            components.add(observationComponent);
        }
    }

    /*
     * Create Observation Component String and add.
     *
     * @param value      String value
     * @param question   Question value
     * @param components Observation Component
     */
    public void createObservationComponent(Double value, String unit,
                                           String question,
                                           List<ObservationComponentComponent> components) {
        if (!Objects.isNull(value)) {
            ObservationComponentComponent observationComponent = createObservationComponent(question);
            Quantity quantity = new Quantity(null, value, "http://unitsofmeasure.org", null, unit);
            observationComponent.setValue(quantity);
            components.add(observationComponent);
        }
    }

    /**
     * Assessment to set medication request
     *
     * @param prescriptionRequest Assessment Details
     * @return FHIR MedicationRequest Object
     */
    public MedicationRequest mapMedicationRequest(PrescriptionDTO prescriptionRequest, MedicationRequest medicationRequest) {
        if (!medicationRequest.getIdentifier().stream().anyMatch(identifier -> identifier.getSystem().equals(FhirIdentifierConstants.MEDICATION_ID_SYSTEM_URL))) {
            medicationRequest.addIdentifier().setSystem(FhirIdentifierConstants.MEDICATION_ID_SYSTEM_URL)
                    .setValue(prescriptionRequest.getMedicationId());
            medicationRequest.getMedicationReference().setDisplay(prescriptionRequest.getMedicationName());
        }
        updateIdentifier(medicationRequest, Constants.PRESCRIBED,prescriptionRequest);
        medicationRequest.setStatus(MedicationRequest.MedicationRequestStatus.ACTIVE);
        medicationRequest.setAuthoredOn(prescriptionRequest.getPrescribedSince());
        Dosage dosage = new Dosage();
        Timing timing = new Timing();
        timing.getRepeat().setFrequency(prescriptionRequest.getFrequency());
        timing.getRepeat().setPeriod(prescriptionRequest.getPrescribedDays());
        dosage.setTiming(timing);
        dosage.setText(prescriptionRequest.getFrequencyName());
        setDosageDetails(dosage, prescriptionRequest);
        medicationRequest.addDosageInstruction(dosage);
        List<Dosage> dosages = new ArrayList<>();
        dosages.add(dosage);
        medicationRequest.setDosageInstruction(dosages);
        medicationRequest.getDispenseRequest().getValidityPeriod().setStart(prescriptionRequest.getPrescribedSince());
        medicationRequest.getDispenseRequest().getValidityPeriod().setEnd(DateUtil.addDate(
                prescriptionRequest.getPrescribedSince(),
                Math.toIntExact(prescriptionRequest.getPrescribedDays())));
        medicationRequest.setIntent(MedicationRequest.MedicationRequestIntent.PROPOSAL);
        CodeableConcept medicationCodeableConcept = new CodeableConcept();
        medicationCodeableConcept.setText(prescriptionRequest.getMedicationName());
        if (Objects.nonNull(prescriptionRequest.getCodeDetails())) {
            medicationCodeableConcept.addCoding()
                    .setSystem(prescriptionRequest.getCodeDetails().getUrl())
                    .setCode(prescriptionRequest.getCodeDetails().getCode())
                    .setDisplay(prescriptionRequest.getMedicationName());
        }
        medicationRequest.setMedication(medicationCodeableConcept);
        return medicationRequest;
    }

    /**
     * <p>Sets the medication dispense details using given details</p>
     *
     * @param prescriptionRequest  prescription details
     * @param medicationRequest    FHIR medication request entity
     * @param encounterDetails     The prescription encounter details
     *
     * @return FHIR MedicationDispense entity contains dispensed details
     */
    public MedicationDispense mapMedicationDispense(PrescriptionDTO prescriptionRequest,
                                                    MedicationRequest medicationRequest,
                                                    EncounterDetailsDTO encounterDetails) {
        MedicationDispense medicationDispense = new MedicationDispense();
        Optional<Identifier> identifierOpt = medicationRequest.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.MEDICATION_ID_SYSTEM_URL
                        .equals(identifier.getSystem()))
                .findFirst();
        if (identifierOpt.isPresent()) {
            medicationDispense.addIdentifier(identifierOpt.get());
        }
        medicationDispense.setWhenHandedOver(new Date());
        MedicationDispense.MedicationDispensePerformerComponent
                organizationComponent = new MedicationDispense.MedicationDispensePerformerComponent();
        organizationComponent.setActor(new Reference(String.format(FhirConstants.ORGANIZATION_ID,
                encounterDetails.getProvenance().getOrganizationId())));
        medicationDispense.setPerformer(List.of(organizationComponent));
        MedicationDispense.MedicationDispenseSubstitutionComponent
                performerComponent = new MedicationDispense.MedicationDispenseSubstitutionComponent();
        performerComponent.setResponsibleParty(
                List.of(new Reference(String.format(FhirConstants.PRACTITIONER_ID,
                encounterDetails.getProvenance().getUserId()))));
        medicationDispense.setSubstitution(performerComponent);
        setMedicationDispenseIdentitifer(medicationDispense, medicationRequest, prescriptionRequest);
        medicationDispense.setStatus(MedicationDispense.MedicationDispenseStatus.COMPLETED);
        medicationDispense.setDosageInstruction(medicationRequest.getDosageInstruction());
        medicationDispense.setMedication(medicationRequest.getMedication());
        medicationDispense.setAuthorizingPrescription(List.of(new Reference(
                String.format(FhirConstants.MEDICATION_REQUEST_ID, medicationRequest.getIdPart()))));
        medicationDispense.setSubject(medicationRequest.getSubject());
        medicationDispense.setContext(new Reference(String.format(FhirConstants.ENCOUNTER_ID,
                encounterDetails.getPatientVisitId())));
        medicationDispense.setNote(List.of(new Annotation().setText(prescriptionRequest.getReason())));
        return medicationDispense;
    }

    /**
     * Assessment to set medication request
     *
     * @param prescriptionRequest Assessment Details
     * @return FHIR MedicationRequest Object
     */
    public MedicationRequest UpdateDispenseRequest(PrescriptionDTO prescriptionRequest,
                                                   MedicationRequest medicationRequest) {
        int prescripedDays =
                medicationRequest.getDosageInstructionFirstRep().getTiming().getRepeat().getPeriod().intValue();
        int filledDays = Constants.ZERO;
        Duration filledDuration = null;

        if (Objects.nonNull(medicationRequest.getDispenseRequest().getInitialFill())) {
            filledDuration = medicationRequest.getDispenseRequest().getInitialFill().getDuration();
        } else {
            MedicationRequest.MedicationRequestDispenseRequestInitialFillComponent
                    filledComponent = new MedicationRequest.MedicationRequestDispenseRequestInitialFillComponent();
            filledComponent.setDuration(new Duration());
            medicationRequest.getDispenseRequest().setInitialFill(filledComponent);
        }
        if (Objects.nonNull(filledDuration) && Objects.nonNull(filledDuration.getValue())) {
            filledDays = filledDuration.getValue().intValue();
        }
        filledDays = filledDays + prescriptionRequest.getPrescriptionFilledDays();
        if (Objects.nonNull(medicationRequest.getDispenseRequest()) &&
                prescripedDays >= filledDays) {
            Duration duration = new Duration();
            duration.setValue(prescriptionRequest.getPrescriptionFilledDays());
            medicationRequest.getDispenseRequest().setExpectedSupplyDuration(duration);
            medicationRequest.getDispenseRequest().getInitialFill().getDuration().
                    setValue(filledDays);
        } else {
            throw new DataNotAcceptableException(5001);
        }
        if (filledDays == prescripedDays) {
            medicationRequest.setStatus(MedicationRequest.MedicationRequestStatus.COMPLETED);
        }
        updateIdentifier(medicationRequest, Constants.PRESCRIPTION_DISPENSED,prescriptionRequest);
        return medicationRequest;
    }

    /**
     * Update Identifier in Medication Request
     *
     * @param medicationRequest - Medication Details
     * @param status - identifier value
     * @param prescriptionRequest - Prescription details
     */
    private void updateIdentifier(MedicationRequest medicationRequest, String status,PrescriptionDTO prescriptionRequest) {
        updateMedicationIdentifier(medicationRequest,FhirIdentifierConstants.PRESCRIPTION_STATUS_SYSTEM_URL,status);
        if (StringUtil.isNotBlank(prescriptionRequest.getGroupName())) {
            updateMedicationIdentifier(medicationRequest, FhirIdentifierConstants.MEDICATION_GROUP_NAME_URL, prescriptionRequest.getGroupName());
        }
        if (StringUtil.isNotBlank(prescriptionRequest.getGroupUniqueId())) {
            updateMedicationIdentifier(medicationRequest, FhirIdentifierConstants.MEDICATION_GROUP_UNIQUE_ID_URL, prescriptionRequest.getGroupUniqueId());
        }
        if (StringUtil.isNotBlank(prescriptionRequest.getCategoryName())) {
            updateMedicationIdentifier(medicationRequest, FhirIdentifierConstants.PRESCRIBED_CATEGORY_URL, prescriptionRequest.getCategoryName());
        }
        if (StringUtil.isNotBlank(prescriptionRequest.getInstruction())) {
            updateMedicationIdentifier(medicationRequest, FhirIdentifierConstants.PRESCRIBED_INSTRUCTION, prescriptionRequest.getInstruction());
        }
        if (StringUtil.isNotBlank(prescriptionRequest.getReasonsForChange())) {
            updateMedicationIdentifier(medicationRequest, FhirIdentifierConstants.MEDICATION_REASON_FOR_CHANGE,
                    prescriptionRequest.getReasonsForChange());
        }
        if (Objects.nonNull(prescriptionRequest.getRegimenLine())) {
            updateMedicationIdentifier(medicationRequest, FhirIdentifierConstants.MEDICATION_REGIMEN_LINE,
                    String.valueOf(prescriptionRequest.getRegimenLine()));
        }
        if (StringUtil.isNotBlank(prescriptionRequest.getSpicePrescriptionId())) {
            updateMedicationIdentifier(medicationRequest, FhirIdentifierConstants.SPICE_PRESCRIPTION_ID_SYSTEM_URL,
                    prescriptionRequest.getSpicePrescriptionId());
        }
    }

    /**
     * Generic Method which update Medication Details in Identifier Field
     *
     * @param medicationRequest - Medication Details
     * @param fhirIdentifer - Unique Id for Identifier
     * @param value - identifier value
     */
    public void updateMedicationIdentifier(MedicationRequest medicationRequest,String fhirIdentifer,String value){
        Optional<Identifier> identifierOpt = medicationRequest.getIdentifier().stream().
                 filter(identifier -> fhirIdentifer.equals(identifier.getSystem()))
                .findFirst();
        identifierOpt.ifPresentOrElse(
                identifier -> {
                    identifier.setValue(value);
                },
                () -> {
                    Identifier newIdentifier = new Identifier();
                    newIdentifier.setSystem(fhirIdentifer);
                    newIdentifier.setValue(value);
                    medicationRequest.addIdentifier(newIdentifier);
                }
        );
    }


    /**
     * <p>
     * Sets FHIR dosage details based on given prescription details
     * </p>
     *
     * @param dosage               The Fhir Dosage entity.
     * @param prescriptionRequest  The PrescriptionDTO entity.
     *
     */
    private void setDosageDetails(Dosage dosage, PrescriptionDTO prescriptionRequest) {
        if (Objects.nonNull(prescriptionRequest.getInstructionNote())) {
            dosage.setPatientInstruction(prescriptionRequest.getInstructionNote());
        }
        if (Objects.nonNull(prescriptionRequest.getDosageFrequencyName())) {
            dosage.setAdditionalInstruction(List.of(new CodeableConcept()
                    .setText(prescriptionRequest.getDosageFrequencyName())));
        }
        Dosage.DosageDoseAndRateComponent dosageDoseAndRateComponent
                = new Dosage.DosageDoseAndRateComponent();
        if (Objects.nonNull(prescriptionRequest.getDosageUnitName()) &&
                Objects.nonNull(prescriptionRequest.getDosageUnitValue())) {
            Quantity quantity = new Quantity();
            quantity.setValue(Double.valueOf(prescriptionRequest.getDosageUnitValue()));
            quantity.setUnit(prescriptionRequest.getDosageUnitName());
            dosageDoseAndRateComponent.setDose(quantity);
        }
        if (Objects.nonNull(prescriptionRequest.getDosageFormName())) {
            dosageDoseAndRateComponent.setType(new CodeableConcept()
                    .setText(prescriptionRequest.getDosageFormName()));
        }
        if (!dosageDoseAndRateComponent.isEmpty()) {
            dosage.setDoseAndRate(List.of(dosageDoseAndRateComponent));
        }
    }

    /**
     * Create VITAL Observation for patient
     *
     * @param observationDto Observation Details
     * @param bundle         Bundle Value
     */
    public Boolean createValueObservation(ObservationDTO observationDto, Bundle bundle) {
        String id = fhirUtils.getUniqueId();
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, id);
        List<String> types = List.of(observationDto.getType());
        String pregnancyEpisodeId = observationDto.getEncounter().getPregnancyEpisodeId();
        boolean alwaysCreateNew = Constants.ALWAYS_CREATE_NEW_OBSERVATION_TYPES.contains(observationDto.getType());
        Bundle basicDetails = alwaysCreateNew ? null
                : getPatientBasicDetails(observationDto.getEncounter().getMemberId(), types, pregnancyEpisodeId);

        Bundle.HTTPVerb verb;
        Observation observation;
        String url;
        if (basicDetails != null && basicDetails.getTotal() > Constants.ZERO) {
            observation = (Observation) basicDetails.getEntry().getFirst().getResource();
            id = fhirUtils.getIdFromHistoryUrl(observation.getId());
            url = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH, id);
            verb = Bundle.HTTPVerb.PUT;
            if (shouldSkipBirthHistoryObservation(observation, observationDto)) {
                return Boolean.FALSE;
            }
            updateExistingValueObservation(observation, observationDto, pregnancyEpisodeId);
            FhirAttributes.migrate(observation, FhirAttribute.OBSERVATION_ENCOUNTER_TYPE);
        } else {
            verb = Bundle.HTTPVerb.POST;
            url = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH,
                    Constants.FHIR_BASE_URL, id);
            observation = buildNewValueObservation(observationDto);
        }
        setValuesToObservation(observationDto, observation);
        fhirUtils.setBundle(url, fullUrl, verb, observation, bundle, observationDto.getEncounter().getProvenance());
        return Boolean.TRUE;
    }

    private boolean shouldSkipBirthHistoryObservation(Observation observation, ObservationDTO observationDto) {
        if (!Constants.BIRTH_HISTORY.equalsIgnoreCase(observationDto.getType())) {
            return false;
        }
        String encounterType = FhirAttributes.getString(observation, FhirAttribute.OBSERVATION_ENCOUNTER_TYPE);
        if (Constants.MEDICAL_REVIEW.equals(encounterType)) {
            return true;
        }
        if (observationDto.getEncounter().getType().equalsIgnoreCase(Constants.MEDICAL_REVIEW)
                && Constants.ASSESSMENT.equals(encounterType)) {
            FhirAttributes.setOrAddKeepOnNull(observation, FhirAttribute.OBSERVATION_ENCOUNTER_TYPE,
                    Constants.MEDICAL_REVIEW);
        }
        return false;
    }

    private void updateExistingValueObservation(Observation observation, ObservationDTO observationDto,
            String pregnancyEpisodeId) {
        linkObservationToEncounter(observation, observationDto.getEncounter().getId());
        syncPregnancyEpisodeIdentifier(observation, pregnancyEpisodeId);
        syncObservationEffectiveDate(observation, observationDto);
    }

    private void linkObservationToEncounter(Observation observation, String encounterId) {
        if (StringUtils.isNotBlank(encounterId)) {
            String reference = encounterId.contains(Constants.FORWARD_SLASH)
                    ? encounterId
                    : String.format(FhirConstants.ENCOUNTER_ID, encounterId);
            observation.setEncounter(new Reference(reference));
        }
    }

    private void syncPregnancyEpisodeIdentifier(Observation observation, String pregnancyEpisodeId) {
        if (StringUtils.isBlank(pregnancyEpisodeId)) {
            return;
        }
        for (Identifier identifier : observation.getIdentifier()) {
            if (FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL.equals(identifier.getSystem())) {
                identifier.setValue(pregnancyEpisodeId);
                return;
            }
        }
        observation.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL)
                .setValue(pregnancyEpisodeId);
    }

    private void syncObservationEffectiveDate(Observation observation, ObservationDTO observationDto) {
        ProvenanceDTO provenance = observationDto.getEncounter().getProvenance();
        Date assessmentDate = (provenance != null && provenance.getModifiedDate() != null)
                ? provenance.getModifiedDate()
                : observationDto.getEncounter().getStartTime();
        if (assessmentDate != null) {
            observation.getEffectiveDateTimeType().setValue(assessmentDate);
        }
    }

    private Observation buildNewValueObservation(ObservationDTO observationDto) {
        Observation observation = setObservation(observationDto.getEncounter(), observationDto.getType(),
                Constants.PATIENT_VITAL_INFORMATION);
        observation.addIdentifier().setSystem(FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL)
                .setValue(observationDto.getType());
        FhirAttributes.add(observation, FhirAttribute.OBSERVATION_ENCOUNTER_TYPE, observationDto.getEncounter().getType());
        if (StringUtils.isNotBlank(observationDto.getEncounter().getPregnancyEpisodeId())) {
            observation.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL)
                    .setValue(observationDto.getEncounter().getPregnancyEpisodeId());
        }
        return observation;
    }

    /**
     * Update Vital Observation status to finished
     *
     * @param types         type of the assessment
     * @param bundle        Bundle object
     * @param memberId      Member value
     * @param provenanceDTO Object
     */
    public void updateVitalObservationsStatus(List<String> types, Bundle bundle, String memberId,
                                              ProvenanceDTO provenanceDTO) {
        Bundle observationValues = getPatientBasicDetails(memberId, types);
        observationValues.getEntry().forEach(entry -> {
            Observation observation = (Observation) entry.getResource();
            observation.setStatus(Observation.ObservationStatus.FINAL);
            String id = observation.getIdPart();
            String url = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH, id);
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, id);
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.PUT, observation, bundle, provenanceDTO);
        });
    }

    /**
     * Set Values to the observation
     *
     * @param observationDto Observation Details
     * @param observation    observation
     */
    private void setValuesToObservation(ObservationDTO observationDto, Observation observation) {
        String observationType = observationDto.getType();

        if (Constants.OBSERVATION_DATE_FIELDS.contains(observationType)) {
            observation.getValueDateTimeType().setValue(observationDto.getDateValue());
            return;
        }
        if (Constants.OBSERVATION_INTEGER_FIELDS.contains(observationType)) {
            observation.getValueIntegerType().setValue(observationDto.getNumberValue());
            return;
        }
        // Before: skipped when stringListValue was empty, leaving the old observation value intact
        // and falling through to OBSERVATION_STRING_FIELDS for the String-overload callers.
        // Now: when stringListValue is non-null (caller used the List overload), always write —
        // even an empty list — so that stale data from prior ANC visits is cleared.
        // When stringListValue is null (caller used the String overload), fall through to
        // OBSERVATION_STRING_FIELDS as before.
        if (Constants.PREGNANCY_INFO_LIST_VITAL_TYPES.contains(observationType)
                && observationDto.getStringListValue() != null) {
            setValueCodeableConceptFromStringList(observation, observationDto.getStringListValue());
            return;
        }
        if (Constants.OBSERVATION_STRING_FIELDS.contains(observationType)) {
            observation.getValueStringType().setValue(observationDto.getStringValue());
            return;
        }
        if (Constants.OBSERVATION_BOOLEAN_FIELDS.contains(observationType)) {
            observation.getValueBooleanType().setValue(observationDto.getBooleanValue());
            return;
        }
        if (Constants.OPPORTUNISTIC_INFECTION_LIST.contains(observationType)) {
            setOpportunisticInfectionValues(observationDto, observation);
            return;
        }
        if (Constants.ENTRY_POINT_LIST.contains(observationType)) {
            setEntryPointValues(observationDto, observation);
            return;
        }
        if (Constants.EYE_CARE_VITALS.contains(observationType)) {
            setEyeCareValues(observationDto, observation);
            return;
        }
        if (Constants.CATARACT_VITALS.contains(observationDto.getType())){
            setCataractValues(observationDto, observation);
            return;
        }

        switch (observationType) {
            case Constants.WEIGHT, Constants.BIRTHWEIGHT -> observation.setValue(new Quantity(observationDto.getWeight()));
            case Constants.BP -> setBpValues(observationDto, observation);
            case Constants.BG -> setBgValues(observationDto, observation);
            case Constants.HEIGHT -> observation.setValue(new Quantity(observationDto.getHeight()));
            case Constants.BIRTH_HISTORY -> setBirthHistory(observationDto, observation);
            case Constants.BMI -> observation.setValue(new Quantity(observationDto.getBmi()));
            default -> {
                // No value mapping for the given observation type.
            }
        }
    }

    /**
     * Sets observation value to a CodeableConcept with one Coding per string (code and display both set to the string).
     */
    private void setValueCodeableConceptFromStringList(Observation observation, List<String> list) {
        observation.setValue(codeableConceptFromStringList(list));
    }

    /**
     * Set Blood Glucose values to the observation
     *
     * @param observationDTO Observation Details
     * @param observation    observation
     */
    private void setBgValues(ObservationDTO observationDTO, Observation observation) {
        GlucoseLogDTO glucoseLogDTO = observationDTO.getGlucoseLog();
        observation.setStatus(Observation.ObservationStatus.FINAL);
        DateTimeType effectiveDateTime;
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(
                Constants.OBSERVATION_BLOOD_GLUCOSE);
                observation.setCode(fhirUtils.setCodes(MetaCodeConstants.BLOOD_GLUCOSE_KEY));
        Quantity glucoseQuantity = new Quantity();
        if (Objects.nonNull(glucoseLogDTO.getGlucose())) {
            glucoseQuantity.setValue(glucoseLogDTO.getGlucose());
            glucoseQuantity.setUnit(glucoseLogDTO.getGlucoseUnit());
        }
        observation.setValue(glucoseQuantity);
        setHba1cComponent(glucoseLogDTO, observation);
        setHba1cDateTimeComponent(glucoseLogDTO, observation);
        setGlucoseTypeObservation(glucoseLogDTO, observation);
        if (Objects.nonNull(glucoseLogDTO.getGlucoseDateTime())) {
            effectiveDateTime = new DateTimeType(glucoseLogDTO.getGlucoseDateTime());
        } else {
            effectiveDateTime = new DateTimeType(new Date());
        }
        observation.setEffective(effectiveDateTime);

        if (Objects.nonNull(glucoseLogDTO.getLastMealTime())) {
            Observation.ObservationComponentComponent lastMealTimeObservation =
                    new Observation.ObservationComponentComponent();
            DateTimeType lastMealTime = new DateTimeType(glucoseLogDTO.getLastMealTime());

            lastMealTimeObservation.setCode(fhirUtils.setCodes(MetaCodeConstants.LAST_MEAL_TIME_KEY));
            lastMealTimeObservation.setValue(lastMealTime);
            observation.addComponent(lastMealTimeObservation);
        }
        if (Objects.nonNull(glucoseLogDTO.getIsBeforeDiabetesDiagnosis())) {
            createObservationComponent(
                glucoseLogDTO.getIsBeforeDiabetesDiagnosis(),
                Constants.IS_BEFORE_DIABETES_DIAGNOSIS,   
                observation.getComponent());
        }

    }

     /**
     * <p>
     *     Used to set the glucose type component to glucose observation
     * <p/>
     *
     * @param glucoseLogDTO - Patient glucose log details
     * @param observation - Patient glucose log observation
     */
     private void setGlucoseTypeObservation(GlucoseLogDTO glucoseLogDTO, Observation observation) {
        if (Objects.nonNull(glucoseLogDTO.getGlucoseType())) {
            Observation.ObservationComponentComponent glucoseTypeComponent
                    = new Observation.ObservationComponentComponent();
            glucoseTypeComponent.setCode(fhirUtils.setCodes(glucoseLogDTO.getGlucoseType()));
            glucoseTypeComponent.getCode().setText(glucoseLogDTO.getGlucoseType());
            observation.addComponent(glucoseTypeComponent);
        }
    }

    /**
     * <p>
     *     Used to set the hba1c component to glucose observation
     * <p/>
     *
     * @param glucoseLogDTO - Patient glucose log details
     * @param observation - Patient glucose log observation
     */
    private void setHba1cComponent(GlucoseLogDTO glucoseLogDTO, Observation observation) {
        if (Objects.nonNull(glucoseLogDTO.getHba1c())) {
            Observation.ObservationComponentComponent hba1cObservation
                    = new Observation.ObservationComponentComponent();
            hba1cObservation.setCode(fhirUtils.setCodes(MetaCodeConstants.HBA1c));
            Quantity hba1cValue = new Quantity();
            hba1cValue.setValue(glucoseLogDTO.getHba1c());
            hba1cValue.setUnit(glucoseLogDTO.getHba1cUnit());
            hba1cObservation.setValue(hba1cValue);
            observation.addComponent(hba1cObservation);
        }
    }

    /**
     * Adds HbA1c test date/time as an observation component when sent on {@link GlucoseLogDTO#getHba1cDateTime()}.
     */
    private void setHba1cDateTimeComponent(GlucoseLogDTO glucoseLogDTO, Observation observation) {
        if (Objects.nonNull(glucoseLogDTO.getHba1cDateTime())) {
            Observation.ObservationComponentComponent hba1cDateTimeComponent =
                    new Observation.ObservationComponentComponent();
            hba1cDateTimeComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.HBA1C_DATE_TIME_KEY));
            hba1cDateTimeComponent.setValue(new DateTimeType(glucoseLogDTO.getHba1cDateTime()));
            observation.addComponent(hba1cDateTimeComponent);
        }
    }

    /**
     * Set Entry Point values in Observation
     *
     * @param observationDTO ObservationDetails DTO
     * @param observation    observation
     */
    private void setEntryPointValues(ObservationDTO observationDTO, Observation observation) {
        List<ObservationComponentComponent> components = new ArrayList<>();
        if (StringUtil.isNotBlank(observationDTO.getEntryPoint())) {
            createObservationComponent(observationDTO.getEntryPoint(), Constants.ENTRY_POINT, components);
        }
        if (StringUtil.isNotBlank(observationDTO.getOtherEntryPoint())) {
            createObservationComponent(observationDTO.getOtherEntryPoint(), Constants.OTHER_ENTRY_POINT, components);
        }
        observation.setComponent(components);
    }

    /**
     * Set Opportunistic Infection values in Observation
     *
     * @param observationDTO ObservationDetails DTO
     * @param observation    observation
     */
    private void setOpportunisticInfectionValues(ObservationDTO observationDTO, Observation observation) {
        List<ObservationComponentComponent> components = new ArrayList<>();
        if(Objects.nonNull(observationDTO.getStartDate())) {
            createObservationComponent(observationDTO.getStartDate(), Constants.START_DATE, components);
        }
        if(Objects.nonNull(observationDTO.getEndDate())) {
            createObservationComponent(observationDTO.getEndDate(), Constants.END_DATE, components);
        }
        observation.setComponent(components);
    }

    /**
     * Get Patient Basic Details
     *
     * @param memberId memberId
     * @param types    category
     * @return Observation
     */
    public Bundle getPatientBasicDetails(String memberId, List<String> types) {
        return getPatientBasicDetails(memberId, types, null);
    }

    /**
     * Get Patient Basic Details, optionally filtered by pregnancy episode.
     * When pregnancyEpisodeId is provided, only observations for that episode are returned.
     *
     * @param memberId           member ID
     * @param types              observation types (e.g. lastMenstrualPeriod, gravida)
     * @param pregnancyEpisodeId optional; when set, filters by this episode (for multi-pregnancy support)
     * @return Bundle of matching Observations
     */
    public Bundle getPatientBasicDetails(String memberId, List<String> types, String pregnancyEpisodeId) {
        String url = String.format(Constants.PATIENT_BASIC_DETAILS_PARAMS,
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL, Constants.PATIENT_VITAL_INFORMATION, String.join(Constants.COMMA, types),
                StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, memberId));
        if (StringUtils.isNotBlank(pregnancyEpisodeId)) {
            url = url + String.format(Constants.PATIENT_BASIC_DETAILS_EPISODE_PARAM,
                    FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL, pregnancyEpisodeId);
        }
        return restApiUtil.getBatchRequestForCurrentUser(url);
    }

    /**
     * Get Patient Basic Details
     *
     * @param patientReference patientReference
     * @param types            category
     * @return Observation
     */
    public Bundle getPatientBasicDetails(List<String> types, String patientReference) {
        String url = String.format(Constants.PATIENT_BASIC_DETAILS_PARAMS_USE_PATIENT,
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL, Constants.PATIENT_VITAL_INFORMATION, String.join(Constants.COMMA, types),
                StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, patientReference));
        return restApiUtil.getBatchRequestForCurrentUser(url);
    }

    /**
     * Set Bp values in Observation
     *
     * @param observationDTO ObservationDetails DTO
     * @param observation    observation
     */
    private void setBpValues(ObservationDTO observationDTO, Observation observation) {
        BpLogDTO bpLogDTO = observationDTO.getBpLog();
        observation.setStatus(Observation.ObservationStatus.FINAL);
        observation.setCode(fhirUtils.setCodes(MetaCodeConstants.BLOOD_PRESSURE_KEY));
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.OBSERVATION_BLOOD_PRESSURE);
        
        if (bpLogDTO.getAvgSystolic() != 0.0d) {
            Observation.ObservationComponentComponent systolicComponent = new Observation.ObservationComponentComponent();
            systolicComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.SYSTOLIC_BLOOD_PRESSURE_KEY));
            systolicComponent.getCode().setText(MetaCodeConstants.AVERAGE_SYSTOLIC_BLOOD_PRESSURE);
            systolicComponent.setValue(new Quantity().setValue(BigDecimal.valueOf(bpLogDTO.getAvgSystolic())).setUnit(FhirConstants.BLOOD_PRESSURE_UNIT).setSystem(FhirConstants.UNIT_SOFT_MEASURE_ORG_URL)
                    .setCode(FhirConstants.BLOOD_PRESSURE_UNIT_CODE));
            observation.addComponent(systolicComponent);
        }
        if (bpLogDTO.getAvgDiastolic() != 0.0d) {
            Observation.ObservationComponentComponent diastolicComponent = new Observation.ObservationComponentComponent();
            diastolicComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.DIASTOLIC_BLOOD_PRESSURE_KEY));
            diastolicComponent.getCode().setText(MetaCodeConstants.AVERAGE_DIASTOLIC_BLOOD_PRESSURE);
            diastolicComponent.setValue(new Quantity().setValue(BigDecimal.valueOf(bpLogDTO.getAvgDiastolic())).setUnit(FhirConstants.BLOOD_PRESSURE_UNIT).setSystem(FhirConstants.UNIT_SOFT_MEASURE_ORG_URL)
                    .setCode(FhirConstants.BLOOD_PRESSURE_UNIT_CODE));
            observation.addComponent(diastolicComponent);
        }
        if (Objects.nonNull(bpLogDTO.getIsBeforeHtnDiagnosis())) {
            createObservationComponent(
                bpLogDTO.getIsBeforeHtnDiagnosis(),
                Constants.IS_BEFORE_HTN_DIAGNOSIS,
                observation.getComponent());
        }
        if (Objects.nonNull(bpLogDTO.getBpLogDetails())
                && !bpLogDTO.getBpLogDetails().isEmpty()) {
            setBpLogDetails(observation, bpLogDTO.getBpLogDetails());
        }
    }

    /**
     * Set blood pressure details to FHIR observation entity using bp log details.
     *
     * @param observation   The FHIR Observation entity.
     * @param bpLogDTO      The blood pressure log details.
     *
     */
    private void setBpLogDetails(Observation observation, List<BpLogDetailsDTO> bpLogDetails) {
        int index = 1;

        for (BpLogDetailsDTO bpLogDetailsDTO: bpLogDetails) {
            Observation.ObservationComponentComponent systolicComponent = new Observation.ObservationComponentComponent();
            systolicComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.SYSTOLIC_BLOOD_PRESSURE_KEY));
            systolicComponent.getCode().setText(MetaCodeConstants.SYSTOLIC_BLOOD_PRESSURE + " " + index);
            if (Objects.nonNull(bpLogDetailsDTO.getSystolic())) {
                systolicComponent.setValue(new Quantity().setValue(BigDecimal.valueOf(bpLogDetailsDTO.getSystolic())).setUnit(FhirConstants.BLOOD_PRESSURE_UNIT).setSystem(FhirConstants.UNIT_SOFT_MEASURE_ORG_URL)
                        .setCode(FhirConstants.BLOOD_PRESSURE_UNIT_CODE));
                observation.addComponent(systolicComponent);
            }

            Observation.ObservationComponentComponent diastolicComponent = new Observation.ObservationComponentComponent();
            diastolicComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.DIASTOLIC_BLOOD_PRESSURE_KEY));
            diastolicComponent.getCode().setText(MetaCodeConstants.DIASTOLIC_BLOOD_PRESSURE + " " + index);
            if (Objects.nonNull(bpLogDetailsDTO.getDiastolic())) {
                diastolicComponent.setValue(new Quantity().setValue(BigDecimal.valueOf(bpLogDetailsDTO.getDiastolic())).setUnit(FhirConstants.BLOOD_PRESSURE_UNIT).setSystem(FhirConstants.UNIT_SOFT_MEASURE_ORG_URL)
                        .setCode(FhirConstants.BLOOD_PRESSURE_UNIT_CODE));
                observation.addComponent(diastolicComponent);
            }

            if (Objects.nonNull(bpLogDetailsDTO.getPulse())) {
                Observation.ObservationComponentComponent pulseComponent = new Observation.ObservationComponentComponent();
                pulseComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.PULSE_KEY));
                pulseComponent.getCode().setText(MetaCodeConstants.PULSE + " " + index);
                pulseComponent.setValue(new Quantity().setValue(BigDecimal.valueOf(bpLogDetailsDTO.getPulse())).setUnit(FhirConstants.PULSE_UNIT).setSystem(FhirConstants.UNIT_SOFT_MEASURE_ORG_URL)
                        .setCode(FhirConstants.PULSE_UNIT));
                observation.addComponent(pulseComponent);
            }
            index ++;
        }
    }

    /**
     * Set Bp values in Observation
     *
     * @param observationDTO ObservationDetails DTO
     * @param observation    observation
     */
    private void setBirthHistory(ObservationDTO observationDTO, Observation observation) {
        List<Observation.ObservationComponentComponent> components = new ArrayList<>();
        BirthHistoryDTO birthHistoryDTO = observationDTO.getBirthHistoryDTO();
        createObservationComponent(birthHistoryDTO.getBirthWeight(), Constants.BIRTHWEIGHT, components, Constants.KG);
        createObservationComponent(birthHistoryDTO.getBirthWeightCategory(), Constants.BIRTHWEIGHT_CATEGORY,
                components);
        createObservationComponent(birthHistoryDTO.getGestationalAge(), Constants.GESTATIONAL_AGE, components);
        createObservationComponent(birthHistoryDTO.getGestationalAgeCategory(), Constants.GESTATIONAL_AGE_CATEGORY,
                components);
        createObservationComponent(birthHistoryDTO.getHaveBreathingProblem(), Constants.HAVE_BREATHING_PROBLEMS,
                components);
        observation.setComponent(components);
    }

    /**
     * Create Vital Observation For patient
     *
     * @param bundle              Bundle
     * @param encounterDetailsDTO encounterDetails
     * @param type                vital type
     * @param value               vital value
     * @param patient             patientId
     */
    public void createVitalObservation(Bundle bundle, EncounterDetailsDTO encounterDetailsDTO, String type,
                                       int value, String patient) {
        if (Constants.ZERO < value) {
            ObservationDTO observationDTO = new ObservationDTO();
            observationDTO.setPatientReference(patient);
            observationDTO.setEncounter(encounterDetailsDTO);
            observationDTO.setType(type);
            observationDTO.setNumberValue(value);
            createValueObservation(observationDTO, bundle);
        }
    }

    /**
     * Create Vital Observation For patient
     *
     * @param bundle              Bundle
     * @param encounterDetailsDTO encounterDetails
     * @param type                vital type
     * @param value               vital value
     * @param patient             patientId
     */
    public void createVitalObservation(Bundle bundle, EncounterDetailsDTO encounterDetailsDTO, String type,
                                       Boolean value, String patient) {
        if (!Objects.isNull(value)) {
            ObservationDTO observationDTO = new ObservationDTO();
            observationDTO.setPatientReference(patient);
            observationDTO.setEncounter(encounterDetailsDTO);
            observationDTO.setType(type);
            observationDTO.setBooleanValue(value);
            createValueObservation(observationDTO, bundle);
        }
    }

    /**
     * Create Vital Observation For patient
     *
     * @param bundle              Bundle
     * @param encounterDetailsDTO encounterDetails
     * @param type                vital type
     * @param value               vital value
     * @param patient             patientId
     */
    public void createVitalObservation(Bundle bundle, EncounterDetailsDTO encounterDetailsDTO, String type,
                                       String value, String patient) {
        if (!Objects.isNull(value)) {
            ObservationDTO observationDTO = new ObservationDTO();
            observationDTO.setPatientReference(patient);
            observationDTO.setEncounter(encounterDetailsDTO);
            observationDTO.setType(type);
            observationDTO.setStringValue(value);
            createValueObservation(observationDTO, bundle);
        }
    }

    /**
     * Create Vital Observation for pregnancy info list fields (e.g. highRiskPregnantWoman, gapsInAnc).
     * Stores list as valueCodeableConcept with one Coding per item (code and display set to item for now).
     *
     * Before: skipped when listValues was null or empty, which left stale observations from prior
     * ANC visits for fields like pregnantWomanExistingIllness, pregnantWomanOnTreatment.
     * Now: allows empty lists through so that createValueObservation can upsert the existing
     * observation with an empty value, clearing stale data. Null is still skipped.
     *
     * @param bundle              Bundle
     * @param encounterDetailsDTO encounterDetails
     * @param type                vital type (one of PREGNANCY_INFO_LIST_VITAL_TYPES)
     * @param listValues           list of strings to store as codings
     * @param patient             patient reference
     */
    public void createVitalObservation(Bundle bundle, EncounterDetailsDTO encounterDetailsDTO, String type,
                                       List<String> listValues, String patient) {
        if (listValues != null) {
            ObservationDTO observationDTO = new ObservationDTO();
            observationDTO.setPatientReference(patient);
            observationDTO.setEncounter(encounterDetailsDTO);
            observationDTO.setType(type);
            observationDTO.setStringListValue(listValues);
            createValueObservation(observationDTO, bundle);
        }
    }

    /**
     * Create Vital Observation For patient
     *
     * @param bundle              Bundle
     * @param encounterDetailsDTO encounterDetails
     * @param type                vital type
     * @param value               vital value
     * @param patient             patientId
     */
    public void createVitalObservation(Bundle bundle, EncounterDetailsDTO encounterDetailsDTO, String type,
                                       BirthHistoryDTO value, String patient) {
        if (!Objects.isNull(value)) {
            ObservationDTO observationDTO = new ObservationDTO();
            observationDTO.setPatientReference(patient);
            observationDTO.setEncounter(encounterDetailsDTO);
            observationDTO.setType(type);
            observationDTO.setBirthHistoryDTO(value);
            createValueObservation(observationDTO, bundle);
        }
    }

    /**
     * Create Vital Observation For patient
     *
     * @param bundle              Bundle
     * @param encounterDetailsDTO encounterDetails
     * @param type                vital type
     * @param entryPoint               vital value
     * @param patient             patientId
     */
    public void createVitalObservation(Bundle bundle, EncounterDetailsDTO encounterDetailsDTO, String type,
                                       String entryPoint, String otherEntryPoint, String patient) {
        if (!Objects.isNull(entryPoint)) {
            ObservationDTO observationDTO = new ObservationDTO();
            observationDTO.setPatientReference(patient);
            observationDTO.setEncounter(encounterDetailsDTO);
            observationDTO.setType(type);
            observationDTO.setEntryPoint(entryPoint);
            observationDTO.setOtherEntryPoint(otherEntryPoint);
            createValueObservation(observationDTO, bundle);
        }
    }

    /**
     * Create Vital Observation For patient
     *
     * @param bundle              Bundle
     * @param encounterDetailsDTO encounterDetails
     * @param type                vital type
     * @param value               vital value
     * @param patient             patientId
     */
    public void createVitalObservation(Bundle bundle, EncounterDetailsDTO encounterDetailsDTO, String type,
                                       Double value, String patient) {
        if (!Objects.isNull(value)) {
            ObservationDTO observationDTO = new ObservationDTO();
            observationDTO.setPatientReference(patient);
            observationDTO.setEncounter(encounterDetailsDTO);
            observationDTO.setType(type);
            observationDTO.setWeight(value);
            observationDTO.setHeight(value);
            observationDTO.setBmi(value);
            createValueObservation(observationDTO, bundle);
        }
    }

    /**
     * Create Vital Observation For patient
     *
     * @param bundle              Bundle
     * @param encounterDetailsDTO encounterDetails
     * @param type                vital type
     * @param value               vital value
     * @param patient             patientId
     */
    public void createBPVitalObservation(Bundle bundle, EncounterDetailsDTO encounterDetailsDTO, String type,
                                       BpLogDTO value, String patient) {
        if (!Objects.isNull(value)) {   
            ObservationDTO observationDTO = new ObservationDTO();
            observationDTO.setPatientReference(patient);
            observationDTO.setEncounter(encounterDetailsDTO);
            observationDTO.setType(type);
            observationDTO.setBpLog(value);
            createValueObservation(observationDTO, bundle);
        }
    }

    /**
     * Create BG Vital Observation For patient
     * 
     * @param bundle
     * @param encounterDetailsDTO
     * @param type
     * @param value
     * @param patient
     */
    public void createBGVitalObservation(Bundle bundle, EncounterDetailsDTO encounterDetailsDTO, String type,
                                       GlucoseLogDTO value, String patient) {
        if (!Objects.isNull(value)) {   
            ObservationDTO observationDTO = new ObservationDTO();
            observationDTO.setPatientReference(patient);
            observationDTO.setEncounter(encounterDetailsDTO);
            observationDTO.setType(type);
            observationDTO.setGlucoseLog(value);
            createValueObservation(observationDTO, bundle);
        }
    }

    /**
     * Create Eye care Vital Observation For patient
     * @param bundle
     * @param encounterDetailsDTO
     * @param type
     * @param value
     * @param patient
     */
    public void createEyeCareObservation(Bundle bundle, EncounterDetailsDTO encounterDetailsDTO, String type,
                                       EyeCareDTO value, String patient) {
        if (!Objects.isNull(value)) {   
            ObservationDTO observationDTO = new ObservationDTO();
            observationDTO.setPatientReference(patient);
            observationDTO.setEncounter(encounterDetailsDTO);
            observationDTO.setType(type);
            observationDTO.setEyeCare(value);
            createValueObservation(observationDTO, bundle);
        }
    }

    /**
     * Create Catract Vital Observation For patient
     * 
     * @param bundle
     * @param encounterDetailsDTO
     * @param type
     * @param value
     * @param patient
     */
    public void createCatractObservation(Bundle bundle, EncounterDetailsDTO encounterDetailsDTO, String type,
                                       CataractDTO value, String patient) {
        if (!Objects.isNull(value)) {   
            ObservationDTO observationDTO = new ObservationDTO();
            observationDTO.setPatientReference(patient);
            observationDTO.setEncounter(encounterDetailsDTO);
            observationDTO.setType(type);
            observationDTO.setCataract(value);
            createValueObservation(observationDTO, bundle);
        }
    }

    /**
     * Create Vital Observation For patient
     *
     * @param bundle              Bundle
     * @param encounterDetailsDTO encounterDetails
     */
    public void createVitalObservation(Bundle bundle, EncounterDetailsDTO encounterDetailsDTO,
                                       Double sys, Double dis, Double pulse) {
        if (!Objects.isNull(sys) && !Objects.isNull(dis)) {
            ObservationDTO observationDTO = new ObservationDTO();
            observationDTO.setPatientReference(encounterDetailsDTO.getPatientReference());
            observationDTO.setEncounter(encounterDetailsDTO);
            observationDTO.setType(Constants.BP);
            observationDTO.setSystolic(sys);
            observationDTO.setDiastolic(dis);
            observationDTO.setPulse(pulse);
            createValueObservation(observationDTO, bundle);
        }
    }

    /**
     * Create Vital Observation For patient
     *
     * @param bundle              Bundle
     * @param encounterDetailsDTO encounterDetails
     * @param type                vital type
     * @param value               vital value
     * @param patient             patientId
     */
    public void createVitalObservation(Bundle bundle, EncounterDetailsDTO encounterDetailsDTO, String type,
                                       Date value, String patient) {
        if (!Objects.isNull(value)) {
            ObservationDTO observationDTO = new ObservationDTO();
            observationDTO.setPatientReference(patient);
            observationDTO.setEncounter(encounterDetailsDTO);
            observationDTO.setType(type);
            observationDTO.setDateValue(value);
            createValueObservation(observationDTO, bundle);
        }
    }

    /**
     * Create Vital Observation For patient
     *
     * @param bundle              Bundle
     * @param encounterDetailsDTO encounterDetails
     */
    public void createVitalObservation(Bundle bundle, EncounterDetailsDTO encounterDetailsDTO,String type,
                                       Date startDate, Date endDate,String patient) {
        if (!Objects.isNull(startDate) || !Objects.isNull(endDate)) {
            ObservationDTO observationDTO = new ObservationDTO();
            observationDTO.setPatientReference(patient);
            observationDTO.setEncounter(encounterDetailsDTO);
            observationDTO.setType(type);
            observationDTO.setStartDate(startDate);
            observationDTO.setEndDate(endDate);
            createValueObservation(observationDTO, bundle);
        }
    }

    /**
     * Create Observation Component String and add.
     *
     * @param question   Question value
     * @param components Observation Component
     */
    public void createObservationComponent(String question,
                                           List<ObservationComponentComponent> components) {
        if (!Objects.isNull(question)) {
            ObservationComponentComponent observationComponent = createObservationComponent(question);
            observationComponent.setCode(fhirUtils.createCodeableConcept(question));
            components.add(observationComponent);
        }
    }

    /**
     * Create Note Observation Component String and add.
     *
     * @param encounterDetailsDTO      details containing encounter
     * @param identifier   The identifier of the observation-type
     * @param code this code is to be added on observation
     * @param note the note to be added in the Observation Component
     * @param isCounselorAssessment this boolean is to differentiate between the clinical note type
     * @param noteObservationId this will be used if isCounselorAssessment is true
     *
     * @return {@link Observation} an observation entity has been constructed with the note added in it.
     */
    public Observation createNoteObservation(EncounterDetailsDTO encounterDetailsDTO, ProvenanceDTO provenanceDTO,
                                         String identifier, String code, String note, boolean isCounselorAssessment, Long noteObservationId) {
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(identifier);
        observation.setStatus(Observation.ObservationStatus.FINAL);
        observation.setIssued(new Date());
        observation.setEncounter(new Reference(encounterDetailsDTO.getId()));
        if (StringUtils.isNotBlank(note)) {
            observation.addNote(new Annotation().setText(note));
        }
        observation.setCode(fhirUtils.setCodes(code));
        if (isCounselorAssessment) {
            observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
            if (Objects.nonNull(noteObservationId)) {
                observation.setDerivedFrom(List.of(new Reference(ResourceType.Observation.name().concat(Constants.FORWARD_SLASH)
                        .concat(String.valueOf(noteObservationId)))));
            }
        }
        if (!Objects.isNull(encounterDetailsDTO.getPatientReference())) {
            observation.setSubject(new Reference(encounterDetailsDTO.getPatientReference()));
        }
        if (!Objects.isNull(encounterDetailsDTO.getMemberId())) {
            // adding related person in performer if any.
            observation.addPerformer(new Reference(encounterDetailsDTO.getMemberId()));
        }
        if (!Objects.isNull(provenanceDTO) && StringUtil.isNotBlank(provenanceDTO.getUserId())) {
            observation.addPerformer(new Reference(ResourceType.Practitioner.name().concat(Constants.FORWARD_SLASH).concat(provenanceDTO.getUserId())));
        }
        return observation;
    }

    /**
     * <p>
     * Set medication dispense identifier details using given medication request
     * and prescription request
     *</p>
     *
     * @param medicationDispense   FHIR medication dispense entity
     * @param medicationRequest    FHIR medication request entity
     * @param prescriptionDTO      PrescriptionDTO entity
     */
    public void setMedicationDispenseIdentitifer(MedicationDispense medicationDispense,
                                                 MedicationRequest medicationRequest,
                                                 PrescriptionDTO prescriptionDTO) {
        int prescripedDays = medicationRequest.getDosageInstructionFirstRep()
                .getTiming().getRepeat().getPeriod().intValue();
        int dispensedDays = Constants.ZERO;
        Duration dispensedDuration = null;
        if (Objects.nonNull(medicationRequest.getDispenseRequest().getInitialFill())) {
            dispensedDuration = medicationRequest.getDispenseRequest().getInitialFill()
                    .getDuration();
        }
        if (Objects.nonNull(dispensedDuration) && Objects.nonNull(dispensedDuration.getValue())) {
            dispensedDays = dispensedDuration.getValue().intValue();
        }
        medicationDispense.addIdentifier().setSystem(FhirIdentifierConstants.PRESCRIBED_ID_URL)
                .setValue(medicationRequest.getIdPart());
        medicationDispense.addIdentifier().setSystem(
                FhirIdentifierConstants.PRESCRIBED_DAYS_URL)
                .setValue(String.valueOf(prescripedDays));
        medicationDispense.addIdentifier().setSystem(
                FhirIdentifierConstants.PRESCRIPTION_FILLED_DAYS_URL)
                .setValue(String.valueOf(prescriptionDTO.getPrescriptionFilledDays()));
        medicationDispense.addIdentifier().setSystem(
                FhirIdentifierConstants.PRESCRIPTION_ALL_READY_FILLED_DAYS_URL)
                .setValue(String.valueOf(dispensedDays));
    }

    /**
     * <p>
     *     Creates one observation component with the same code and valueCodeableConcept.coding array for all values.
     *     Use when multiple values share the same question/code (e.g. vaccinatedDose, missedDose).
     * </p>
     *
     * @param observation - Observation to add the component to
     * @param values      - List of input values (each becomes a coding in valueCodeableConcept.coding)
     * @param question    - Question/code for the component
     */
    public void createObservationComponent(Observation observation, List<String> values, String question) {
        if (Objects.nonNull(values) && !values.isEmpty()) {
            Observation.ObservationComponentComponent component = new Observation.ObservationComponentComponent();
            component.setCode(fhirUtils.setCodes(question));
            component.setValue(fhirUtils.createCodeableConceptWithMultipleCodings(values));
            observation.addComponent(component);
        }
    }

    /**
     * <p>
     * Create Observation Component for the given input values.
     * </p>
     *
     * @param startDate - Start date of the observation
     * @param endDate   - End date of the observation
     * @param encounterDetailsDTO - Encounter details
     * @param identifier - Identifier for the observation
     * @return Observation - Created observation with components
     */
    public Observation createOpportunisticInfectionComponent(Date startDate,Date endDate, EncounterDetailsDTO encounterDetailsDTO,
                                                             String identifier) {
        Observation observation = setObservation(encounterDetailsDTO, identifier, identifier);
        if(Objects.nonNull(startDate)){
            createObservationComponent(startDate, Constants.START_DATE, observation.getComponent());
        }
        if(Objects.nonNull(endDate)) {
            createObservationComponent(endDate, Constants.END_DATE, observation.getComponent());
        }
        return observation;
    }


    /**
     * <p>
     * Merges two FHIR bundles into one.
     * </p>
     *
     * @param bundle1 The first bundle to merge.
     * @param bundle2 The second bundle to merge.
     * @return A new bundle containing entries from both input bundles.
     */
    public Bundle mergeBundles(Bundle bundle1, Bundle bundle2) {
        Bundle mergedBundle = new Bundle();
        if (Objects.nonNull(bundle1) && bundle1.hasEntry()) {
            mergedBundle.getEntry().addAll(bundle1.getEntry());
        }
        if (Objects.nonNull(bundle2) && bundle2.hasEntry()) {
            mergedBundle.getEntry().addAll(bundle2.getEntry());
        }
        return mergedBundle;
    }

    /**
     * <p>
     * Get CD4 Observation for the given patient reference and request types.
     * </p>
     *
     * @param patientReference The reference of the patient.
     * @param requestTypes     The list of request types to filter observations.
     * @return A bundle containing the CD4 observations for the specified patient.
     */
    public Bundle getCD4Observation(String patientReference,List<String> requestTypes){
        List<String> types = new ArrayList<>();
        if (Objects.nonNull(requestTypes)) {
            if (requestTypes.contains(Constants.CD4_VALUE)) {
                types.add(StringUtil.concatString(FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL, Constants.VERTICAL_BAR, Constants.CD4));
            }
            if (requestTypes.contains(Constants.CD4_PERCENTAGE_VALUE)) {
                types.add(StringUtil.concatString(FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL, Constants.VERTICAL_BAR, Constants.CD4_PERCENTAGE));
            }
            if (!types.isEmpty()) {
                String url = StringUtil.concatString(String.format(Constants.PATIENT_CD4_HISTORY,
                        String.join(Constants.COMMA, types), patientReference), Constants.AND, String.format(Constants.COUNT_PARAM, types.size()));
                return restApiUtil.getBatchRequestForCurrentUser(url);
            }
        }
        return null;
    }

    /**
     * Sets the fields of a Consent resource based on the provided HIV screening data.
     *
     * @param consent         The Consent object to be populated.
     * @param hivScreeningDTO The DTO containing data related to HIV screening and patient information.
     * @return The populated Consent object.
     */
    public Consent setConsent(Consent consent, HIVScreeningDTO hivScreeningDTO) {
        consent.setStatus(hivScreeningDTO.getIsConsentGiven() ? Consent.ConsentState.ACTIVE : Consent.ConsentState.REJECTED);
        consent.setPatient(new Reference(hivScreeningDTO.getEncounter().getPatientReference()));
        CodeableConcept category = new CodeableConcept();
        category.setText(Constants.SCREENING_CONSENT);
        consent.addCategory(category);
        CodeableConcept scope = new CodeableConcept();
        scope.setText(Constants.HIV_MEDICAL_SCREENING);
        consent.setScope(scope);
        consent.setDateTime(hivScreeningDTO.getEncounter().getProvenance().getModifiedDate());
        return consent;
    }

    /**
     * Creates a new Consent resource and adds it to the provided FHIR Bundle.
     * The resource is configured for a POST operation with a unique ID and full URL.
     *
     * @param hivScreeningDTO The DTO containing data related to HIV screening and patient information.
     * @param bundle          The FHIR Bundle to which the new Consent resource will be added.
     */
    public void createConsent(HIVScreeningDTO hivScreeningDTO, Bundle bundle) {
        String uuid = fhirUtils.getUniqueId();
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        String url = StringUtil.concatString(String.valueOf(ResourceType.Consent),
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                uuid);
        Consent consent = setConsent(new Consent(), hivScreeningDTO);
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, consent, bundle, hivScreeningDTO.getEncounter().getProvenance());
    }

    /**
     * Create Eye care vitals observation object.
     * 
     * @param observationDTO
     * @param observation
     */
    private void setEyeCareValues(ObservationDTO observationDTO, Observation observation) {
        List<ObservationComponentComponent> components = new ArrayList<>();
        EyeCareDTO eyeCareDTO = observationDTO.getEyeCare();
        observation.setStatus(Observation.ObservationStatus.FINAL);
        observation.setCode(fhirUtils.setCodes(MetaCodeConstants.EYE_TEST_OUTCOME));
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.OBSERVATION_EYE_CARE);
        appendEyeCareEyeTestOutcomeComponents(eyeCareDTO, components);
        appendEyeCareReferPlaceIfPresent(eyeCareDTO, components);
        appendEyeCareGlassPowerIfPresent(eyeCareDTO, components);
        appendEyeCareFirstTimeUserIfPresent(eyeCareDTO, components);
        appendEyeCareGlassesSoldIfPresent(eyeCareDTO, components);
        appendEyeCareTypeOfGlassIfPresent(eyeCareDTO, components);
        appendEyeCareTypeOfFrameIfPresent(eyeCareDTO, components);
        observation.setComponent(components);
    }

    private void appendEyeCareEyeTestOutcomeComponents(EyeCareDTO eyeCareDTO,
            List<ObservationComponentComponent> components) {
        if (Objects.nonNull(eyeCareDTO.getEyeTestOutcomes()) && !eyeCareDTO.getEyeTestOutcomes().isEmpty()) {
            for (String eyeTestOutcome : eyeCareDTO.getEyeTestOutcomes()) {
                createObservationComponent(eyeTestOutcome, Constants.EYE_TEST_OUTCOME, components);
            }
        }
    }

    private void appendEyeCareReferPlaceIfPresent(EyeCareDTO eyeCareDTO,
            List<ObservationComponentComponent> components) {
        if (Objects.nonNull(eyeCareDTO.getReferPlace()) && !eyeCareDTO.getReferPlace().isEmpty()) {
            createObservationComponent(eyeCareDTO.getReferPlace(), Constants.REFER_PLACE, components);
        }
    }

    private void appendEyeCareGlassPowerIfPresent(EyeCareDTO eyeCareDTO,
            List<ObservationComponentComponent> components) {
        if (Objects.nonNull(eyeCareDTO.getGlassPower()) && !eyeCareDTO.getGlassPower().isEmpty()) {
            Map<String, Object> glassPower = CommonUtils.glassPowerParser(eyeCareDTO.getGlassPower());
            createObservationComponent(Double.parseDouble(String.valueOf(glassPower.get(Constants.VALUE))),
                    Constants.GLASS_POWER, components, String.valueOf(glassPower.get(Constants.SIGN)));
        }
    }

    private void appendEyeCareFirstTimeUserIfPresent(EyeCareDTO eyeCareDTO,
            List<ObservationComponentComponent> components) {
        if (Objects.nonNull(eyeCareDTO.getFirstTimeUser()) && !eyeCareDTO.getFirstTimeUser().isEmpty()) {
            createObservationComponent(
                    eyeCareDTO.getFirstTimeUser().equalsIgnoreCase(Constants.YES),
                    Constants.FIRST_TIME_USER, components);
        }
    }

    private void appendEyeCareGlassesSoldIfPresent(EyeCareDTO eyeCareDTO,
            List<ObservationComponentComponent> components) {
        if (Objects.nonNull(eyeCareDTO.getHaveTheGlassesBeenSold())
                && !eyeCareDTO.getHaveTheGlassesBeenSold().isEmpty()) {
            createObservationComponent(
                    eyeCareDTO.getHaveTheGlassesBeenSold().equalsIgnoreCase(Constants.YES),
                    Constants.HAVE_THE_GLASSES_BEEN_SOLD, components);
        }
    }

    private void appendEyeCareTypeOfGlassIfPresent(EyeCareDTO eyeCareDTO,
            List<ObservationComponentComponent> components) {
        if (Objects.nonNull(eyeCareDTO.getTypeOfGlass()) && !eyeCareDTO.getTypeOfGlass().isEmpty()) {
            createObservationComponent(eyeCareDTO.getTypeOfGlass(), Constants.TYPE_OF_GLASS, components);
        }
    }

    private void appendEyeCareTypeOfFrameIfPresent(EyeCareDTO eyeCareDTO,
            List<ObservationComponentComponent> components) {
        if (Objects.nonNull(eyeCareDTO.getTypeOfFrame()) && !eyeCareDTO.getTypeOfFrame().isEmpty()) {
            createObservationComponent(eyeCareDTO.getTypeOfFrame(), Constants.TYPE_OF_FRAME, components);
        }
    }

    /**
     * Set Values to the observation
     *
     * @param observationDto Observation Details
     * @param observation    observation
     */
    private void setValuesToDeviceRequest(ObservationDTO observationDto, DeviceRequest deviceRequest) {
        if (Constants.EYE_CARE_VITALS.equals(observationDto.getType())) {
            createEyeCareDeviceRequestDetails(observationDto, deviceRequest);
        }
    }

    /**
     * Create Device Request for patient
     *
     * @param observationDto Observation Details (Same dto used for device request)
     * @param bundle         Bundle Value
     */
    public void createValueDeviceRequest(ObservationDTO observationDto, Bundle bundle) {
        Bundle.HTTPVerb verb = Bundle.HTTPVerb.POST;
        DeviceRequest deviceRequest;
        String id = fhirUtils.getUniqueId();
        String url = StringUtil.concatString(String.valueOf(ResourceType.DeviceRequest), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, id);

        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, id);
        
        deviceRequest = setDeviceRequest(observationDto.getEncounter(), observationDto.getType(),
                Constants.PATIENT_VITAL_INFORMATION);
        deviceRequest.addIdentifier().setSystem(FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL).setValue(observationDto.getType());
        deviceRequest.addIdentifier().setSystem(FhirIdentifierConstants.TYPE_SYSTEM_URL).setValue(observationDto.getEncounter().getType());
        
        setValuesToDeviceRequest(observationDto, deviceRequest);
        fhirUtils.setBundle(url, fullUrl, verb, deviceRequest, bundle, observationDto.getEncounter().getProvenance());
    }

    /**
     * Set Device Request Resource using Reference values
     *
     * @param encounterDetailsDTO encounterDetails
     * @param name                Question Name
     * @param identifier          unique value
     * @return Device Request Object
     */
    public DeviceRequest setDeviceRequest(EncounterDetailsDTO encounterDetailsDTO, String name,
                                      String identifier) {
        DeviceRequest deviceRequest = new DeviceRequest();
        if (!Objects.isNull(identifier)) {
            deviceRequest.addIdentifier().setSystem(FhirIdentifierConstants.DEVICE_REQUEST_TYPE_SYSTEM_URL).setValue(identifier);
        }

        deviceRequest.setStatus(DeviceRequest.DeviceRequestStatus.ACTIVE);
        if (!Objects.isNull(encounterDetailsDTO.getId())) {
            deviceRequest.setEncounter(new Reference(encounterDetailsDTO.getId().contains(Constants.FORWARD_SLASH)?
                    encounterDetailsDTO.getId(): String.format(FhirConstants.ENCOUNTER_ID, encounterDetailsDTO.getId())));
        }
        deviceRequest.setAuthoredOn(encounterDetailsDTO.getProvenance().getModifiedDate());
        if (!Objects.isNull(encounterDetailsDTO.getPatientReference())) {
            deviceRequest.setSubject(new Reference(encounterDetailsDTO.getPatientReference().contains(Constants.FORWARD_SLASH)?
                    encounterDetailsDTO.getPatientReference():
                    String.format(FhirConstants.PATIENT_ID, encounterDetailsDTO.getPatientReference())));
        }
        deviceRequest.setPerformer(new Reference(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                Constants.FORWARD_SLASH, encounterDetailsDTO.getMemberId())));
        deviceRequest.setCode(fhirUtils.setCodes(name));
        return deviceRequest;
    }

    /**
     * Patient Eye care device request details
     * 
     * @param ObservationDTO
     * @param deviceRequest
     */
    public void createEyeCareDeviceRequestDetails(ObservationDTO observationDto, DeviceRequest deviceRequest) {
        EyeCareDTO eyeCareDTO = observationDto.getEyeCare();
        if (Objects.nonNull(eyeCareDTO.getHaveTheGlassesBeenSold()) && !eyeCareDTO.getHaveTheGlassesBeenSold().isEmpty()) {
            deviceRequest.setStatus(eyeCareDTO.getHaveTheGlassesBeenSold().equalsIgnoreCase(Constants.YES) ?
                DeviceRequest.DeviceRequestStatus.COMPLETED : DeviceRequest.DeviceRequestStatus.ONHOLD);
        }
        if (Objects.nonNull(eyeCareDTO.getTypeOfGlass()) && !eyeCareDTO.getTypeOfGlass().isEmpty()) {
            deviceRequest.setCode(fhirUtils.setCodes(eyeCareDTO.getTypeOfGlass()));
        }
        if (Objects.nonNull(eyeCareDTO.getTypeOfFrame()) && !eyeCareDTO.getTypeOfFrame().isEmpty()) {
            DeviceRequest.DeviceRequestParameterComponent typeOfFrame = new DeviceRequest.DeviceRequestParameterComponent();
            typeOfFrame.setCode(fhirUtils.setCodes(eyeCareDTO.getTypeOfFrame()));
            typeOfFrame.getCode().setText(eyeCareDTO.getTypeOfFrame());
            deviceRequest.addParameter(typeOfFrame);
        }

    }

    /**
     * Create Eye care Vital Observation For patient
     * @param bundle
     * @param encounterDetailsDTO
     * @param type
     * @param value
     * @param patient
     */
    public void createEyeCareDeviceRequest(Bundle bundle, EncounterDetailsDTO encounterDetailsDTO, String type,
                                       EyeCareDTO value, String patient) {
        if (!Objects.isNull(value)) {   
            ObservationDTO observationDTO = new ObservationDTO();
            observationDTO.setPatientReference(patient);
            observationDTO.setEncounter(encounterDetailsDTO);
            observationDTO.setType(type);
            observationDTO.setEyeCare(value);
            createValueDeviceRequest(observationDTO, bundle);
        }
    }

    /**
     * Create Catract vitals observation object.
     * 
     * @param observationDTO
     * @param observation
     */
    private void setCataractValues(ObservationDTO observationDTO, Observation observation) {
        List<Observation.ObservationComponentComponent> components = new ArrayList<>();
        CataractDTO cataractDTO = observationDTO.getCataract();

        observation.setStatus(Observation.ObservationStatus.FINAL);
        observation.setCode(fhirUtils.setCodes(MetaCodeConstants.EYE_TEST_OUTCOME));
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.OBSERVATION_CATARACT);
        if (Objects.isNull(cataractDTO) || Objects.isNull(cataractDTO.getCataract())) {
            observation.setComponent(components);
            return;
        }
        addCataractListComponents(cataractDTO, components);
        addCataractBooleanComponents(cataractDTO, components);
        addReferralInformationComponent(cataractDTO, components);
        observation.setComponent(components);
    }

    /**
     * Add Cataract List Components
     * 
     * @param cataractDTO
     * @param components
     */
    private void addCataractListComponents(CataractDTO cataractDTO,
                                           List<Observation.ObservationComponentComponent> components) {
        addStringListComponents(cataractDTO.getCataract().getHistoryOfOtherDiseases(),
                Constants.EYE_TEST_OUTCOME, components);
        addStringListComponents(cataractDTO.getCataract().getOperationName(),
                Constants.OPERATION_NAME, components);
        addStringListComponents(cataractDTO.getCataract().getReason(),
                Constants.REASON, components);
    }

    /**
     * Add Cataract Boolean Components
     * 
     * @param cataractDTO
     * @param components
     */
    private void addCataractBooleanComponents(CataractDTO cataractDTO,
                                              List<Observation.ObservationComponentComponent> components) {
        addYesNoComponent(cataractDTO.getCataract().getPseudophakiaPostCataractSurgery(),
                Constants.PSEUDOPHAGIA_POST_CATARACT_SURGERY, components);
        addYesNoComponent(cataractDTO.getCataract().getNcdServiceProvided(),
                Constants.NCD_SERVICE_PROVIDED, components);
        addYesNoComponent(cataractDTO.getCataract().getPatientReferredForOperation(),
                Constants.PATIENT_REFERRED_FOR_OPERATION, components);
    }

    /**
     * Add Referral Information Component
     * 
     * @param cataractDTO
     * @param components
     */
    private void addReferralInformationComponent(CataractDTO cataractDTO,
                                                 List<Observation.ObservationComponentComponent> components) {
        if (Objects.nonNull(cataractDTO.getReferralInformation())) {
            createObservationComponent(cataractDTO.getReferralInformation().getWhoReferredThisPerson(),
                    Constants.WHO_REFFERED_THIS_PERSON, components);
        }
    }

    /**
     * Add String List Components
     * 
     * @param values
     * @param componentName
     * @param components
     */
    private void addStringListComponents(List<String> values, String componentName,
                                         List<Observation.ObservationComponentComponent> components) {
        if (Objects.nonNull(values) && !values.isEmpty()) {
            for (String value : values) {
                createObservationComponent(value, componentName, components);
            }
        }
    }

    /**
     * Add Yes No Component
     * 
     * @param value
     * @param componentName
     * @param components
     */
    private void addYesNoComponent(String value, String componentName,
                                   List<Observation.ObservationComponentComponent> components) {
        if (Objects.nonNull(value) && !value.isEmpty()) {
            createObservationComponent(value.equalsIgnoreCase(Constants.YES), componentName, components);
        }
    }

     /**
     * Create Procedure for patient
     *
     * @param observationDto Observation Details (Same dto used for procedure)
     * @param bundle         Bundle Value
     */
     public void createValueProcedure(ObservationDTO observationDto, Bundle bundle, String code, String identifier) {
        Bundle.HTTPVerb verb = Bundle.HTTPVerb.POST;
        Procedure procedure;
        String id = fhirUtils.getUniqueId();
        String url = StringUtil.concatString(String.valueOf(ResourceType.Procedure), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, id);

        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, id);
        
        procedure = setProcedure(observationDto.getEncounter(), 
        code != null ? code : observationDto.getType(), 
        identifier != null ? identifier : Constants.PATIENT_VITAL_INFORMATION);
        procedure.addIdentifier().setSystem(FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL).setValue(observationDto.getType());
        procedure.addIdentifier().setSystem(FhirIdentifierConstants.TYPE_SYSTEM_URL).setValue(observationDto.getEncounter().getType());
        
        fhirUtils.setBundle(url, fullUrl, verb, procedure, bundle, observationDto.getEncounter().getProvenance());
    }

    /**
     * Set Procedure Request Resource using Reference values
     *
     * @param encounterDetailsDTO encounterDetails
     * @param name                Question Name
     * @param identifier          unique value
     * @return Procedure Object
     */
    public Procedure setProcedure(EncounterDetailsDTO encounterDetailsDTO, String name,
                                      String identifier) {
        Procedure procedure = new Procedure();
        if (!Objects.isNull(identifier)) {
            procedure.addIdentifier().setSystem(FhirIdentifierConstants.PROCEDURE_TYPE_SYSTEM_URL).setValue(identifier);
        }

        procedure.setStatus(Procedure.ProcedureStatus.COMPLETED);
        if (!Objects.isNull(encounterDetailsDTO.getId())) {
            procedure.setEncounter(new Reference(encounterDetailsDTO.getId().contains(Constants.FORWARD_SLASH)?
                    encounterDetailsDTO.getId(): String.format(FhirConstants.ENCOUNTER_ID, encounterDetailsDTO.getId())));
        }
        if (!Objects.isNull(encounterDetailsDTO.getPatientReference())) {
            procedure.setSubject(new Reference(encounterDetailsDTO.getPatientReference().contains(Constants.FORWARD_SLASH)?
                    encounterDetailsDTO.getPatientReference():
                    String.format(FhirConstants.PATIENT_ID, encounterDetailsDTO.getPatientReference())));
        }
        procedure.setPerformer(List.of(new Procedure.ProcedurePerformerComponent(new Reference(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                Constants.FORWARD_SLASH, encounterDetailsDTO.getMemberId())))));
        procedure.setCode(fhirUtils.setCodes(name));
        return procedure;
    }

}

