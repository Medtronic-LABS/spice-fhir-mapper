package com.mdtlabs.coreplatform.fhirmapper.fhirMapper;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import com.mdtlabs.coreplatform.fhirmapper.common.CodeDetailsConstants;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.APGARScoreDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import org.hl7.fhir.r4.model.Address;
import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.BooleanType;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.DomainResource;
import org.hl7.fhir.r4.model.Dosage;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.MedicationDispense;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.Practitioner;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.hl7.fhir.r4.model.StringType;
import org.hl7.fhir.r4.model.Observation.ObservationComponentComponent;
import org.hl7.fhir.r4.model.Timing;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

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
        Address address = new Address();
        address.setCity(householdMemberDTO.getVillage());
        patient.setActive(true);
        patient.setBirthDate(householdMemberDTO.getDateOfBirth());
        patient.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL).setValue(householdMemberDTO.getPatientId());
        patient.addIdentifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)
                .setValue(householdMemberDTO.getVillageId());
        ContactPoint contactPoint = new ContactPoint();
        contactPoint.setSystem(ContactPoint.ContactPointSystem.PHONE);
        contactPoint.setValue(householdMemberDTO.getPhoneNumber());
        patient.addTelecom(contactPoint);
        patient.addAddress(address);
        patient.addGeneralPractitioner(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Practitioner),
                Constants.FORWARD_SLASH, userId)));
        Patient.PatientLinkComponent patientLink = new Patient.PatientLinkComponent();
        patientLink.setOther(new Reference(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                Constants.FORWARD_SLASH, householdMemberDTO.getId())));
        patientLink.setType(Patient.LinkType.SEEALSO);
        patient.addLink(patientLink);
        patient.setGender(Enumerations.AdministrativeGender.fromCode(householdMemberDTO.getGender()));
        HumanName name = new HumanName();
        name.setText(householdMemberDTO.getName());
        patient.addName(name);
        if (Objects.nonNull(householdMemberDTO.getIsPregnant())) {
            setPregnancyStatus(householdMemberDTO.getIsPregnant(), patient);
        }
        return patient;
    }

    /**
     * Set the pregnancy status of a Patient or a RelatedPerson resource.
     * It checks if the resource already has a pregnancy status extension. If it does, it updates the value.
     * If it doesn't, it creates a new extension and adds it to the resource.
     *
     * @param status The pregnancy status to be set. It is a Boolean value.
     * @param resource The FHIR resource (Patient or RelatedPerson) to which the pregnancy status is to be set.
     * @return The FHIR resource with the pregnancy status set.
     */
    public DomainResource setPregnancyStatus(Boolean status, DomainResource resource) {
        if (resource instanceof Patient || resource instanceof RelatedPerson) {
            boolean hasPregnantExtension = false;
            List<Extension> extensions = resource.getExtension();
            for (Extension extension : extensions) {
                if (FhirIdentifierConstants.IS_PREGNANT_EXTENSION_URL.equals(extension.getUrl())) {
                    extension.setValue(new BooleanType(status));
                    hasPregnantExtension = true;
                }
            }
            if (!hasPregnantExtension) {
                Extension extension = createIsPregnantExtension();
                extension.setValue(new BooleanType(status));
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
    public String createEncounter(EncounterDetailsDTO encounterDetailsDTO, Bundle bundle, String identifier,
                                  String partOfEncounter) {
        String uuid = fhirUtils.getUniqueId();
        String id = StringUtil.concatString(String.valueOf(ResourceType.Encounter),
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                uuid);
        Encounter encounter = setEncounter(new Encounter(),
                encounterDetailsDTO,
                identifier);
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
    public void createObservation(EncounterDetailsDTO encounterDetailsDTO,
                                  String name,
                                  String identifier,
                                  String valueString,
                                  Bundle bundle) {
        if (!Objects.isNull(valueString)) {
            String uuid = fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            String url = StringUtil.concatString(String.valueOf(ResourceType.Observation),
                    Constants.FORWARD_SLASH,
                    Constants.FHIR_BASE_URL,
                    uuid);
            Observation observation = setObservation(encounterDetailsDTO,
                    name,
                    identifier);
            setValuesToObservation(observation, valueString, null, null);
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle, encounterDetailsDTO.getProvenance());
        }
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
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        Bundle bundleEncounter = client.search().forResource(Encounter.class)
                .where(Encounter.IDENTIFIER.exactly().systemAndValues(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, identifier))
                .where(Encounter.STATUS.exactly().identifier(Constants.IN_PROGRESS))
                .where(Encounter.SUBJECT.hasId(StringUtil.concatString(String.valueOf(ResourceType.Patient),
                        Constants.FORWARD_SLASH,
                        patientReference)))
                .returnBundle(Bundle.class).execute();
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
     * Set Encounter using AssessmentDTO
     *
     * @param encounter        FHIR Encounter object
     * @param encounterDetails encounterDetails
     * @param type             type of the encounter
     * @return Encounter Object
     */
    public Encounter setEncounter(Encounter encounter, EncounterDetailsDTO encounterDetails, String type) {
        Period period = new Period();
        period.setStart(encounterDetails.getStartTime());
        period.setEnd(encounterDetails.getEndTime());
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(type);
        if (encounterDetails.getVisitNumber() != Constants.ZERO) {
            encounter.addIdentifier().setSystem(FhirIdentifierConstants.VISIT_NUMBER_SYSTEM_URL).setValue(
                    String.valueOf(encounterDetails.getVisitNumber()));
        }
        encounter.setPeriod(period);
        encounter.setServiceProvider(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Organization),
                Constants.FORWARD_SLASH, encounterDetails.getProvenance().getOrganizationId())));
        encounter.setStatus(Encounter.EncounterStatus.INPROGRESS);
        if (!Objects.isNull(encounterDetails.getPatientReference())) {
            encounter.setSubject(new Reference(StringUtil.concatString(encounterDetails.getPatientReference())));
        } else {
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

        Encounter.EncounterParticipantComponent encounterParticipantPerson = new Encounter.EncounterParticipantComponent();
        encounterParticipantPerson.setIndividual(new Reference(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                Constants.FORWARD_SLASH, encounterDetails.getMemberId())));
        encounter.addParticipant(encounterParticipantPerson);
        Encounter.EncounterParticipantComponent encounterParticipantComponent = new Encounter.EncounterParticipantComponent();
        encounterParticipantComponent.setIndividual(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Practitioner),
                Constants.FORWARD_SLASH, encounterDetails.getProvenance().getUserId())));
        encounter.addParticipant(encounterParticipantComponent);
        return encounter;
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
            observation.setEncounter(new Reference(encounterDetailsDTO.getId()));
        }
        observation.getEffectiveDateTimeType().setValue(encounterDetailsDTO.getProvenance().getCreatedAt());
        if (!Objects.isNull(encounterDetailsDTO.getPatientReference())) {
            observation.setSubject(new Reference(encounterDetailsDTO.getPatientReference()));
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
        } else if (!Objects.isNull(valueString)) {
            observation.getValueStringType().setValue(valueString);
        } else if (!Objects.isNull(date)) {
            observation.getValueDateTimeType().setValue(date);
        }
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
            observationComponent.setValue(new Quantity().setValue(quantity).setUnit(CodeDetailsConstants.UNIT));
            observation.addComponent(observationComponent);
        }
    }

    /**
     * Assessment to setMedicationDispense
     *
     * @param assessmentDTO  Assessment Details
     * @param medicationName Medication Name
     * @param status         Coding name
     * @return FHIR MedicationRequest Object
     */
    public MedicationDispense setMedicationDispense(AssessmentDTO assessmentDTO, String medicationName, String status) {
        MedicationDispense medicationDispense = new MedicationDispense();
        medicationDispense.getMedicationCodeableConcept().setText(medicationName);
        medicationDispense.getMedicationCodeableConcept().setCoding(fhirUtils.setCodes(medicationName).getCoding());
        medicationDispense.setStatus(MedicationDispense.MedicationDispenseStatus.valueOf(status));
        if (assessmentDTO.getEncounter().isReferred()) {
            medicationDispense.setSubject(new Reference(assessmentDTO.getPatientReference()));
        }
        medicationDispense.setPerformer(List.of(new MedicationDispense.MedicationDispensePerformerComponent(new Reference(
                StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                        Constants.FORWARD_SLASH, assessmentDTO.getEncounter().getMemberId())))));
        medicationDispense.setContext(new Reference(assessmentDTO.getId()));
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
            medicationRequest.setSubject(new Reference(assessmentDTO.getPatientReference()));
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
            observationComponent.getValueCodeableConcept().setText(value ? "Yes" : "No");
            components.add(observationComponent);
        }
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
     * Creates a FHIR Observation for pregnancy history.
     *
     * @param signs              A list of strings representing the pregnancy history.
     * @param patient            The reference to the patient associated with the observation.
     * @param encounterReference The reference to the encounter associated with the observation.
     * @param identifier         The identifier for the observation.
     * @return The created Observation object.
     */
    public Observation createSignObservation(List<String> signs, String patient, String encounterReference,
                                                         String identifier) {
        if (!Objects.isNull(signs) && signs.isEmpty()) {
            return null;
        }
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(identifier);
        observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
        observation.setEncounter(new Reference(encounterReference));
        observation.getCode().setText(identifier);
        observation.setSubject(new Reference(patient));
        signs.forEach(sign -> {
            createObservationComponent(Boolean.TRUE, sign, observation.getComponent());
        });
        return observation;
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
                                           List<ObservationComponentComponent> components) {
        if (!Objects.isNull(value)) {
            ObservationComponentComponent observationComponent = createObservationComponent(question);
            observationComponent.setValue(new Quantity(value));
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
            observationComponent.setValue(new Quantity().setValue(value).setUnit(CodeDetailsConstants.UNIT));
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
            diagnosticReport.setSubject(new Reference(assessmentDTO.getPatientReference()));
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
                                               Map<String, Resource> resourceMap) {
        String id = fhirUtils.getIdFromHistoryUrl(serviceRequest.getId());
        referralTicketDTO.setId(id);
        referralTicketDTO.setReferredReason(serviceRequest.getPatientInstruction());
        referralTicketDTO.setReferredDate(serviceRequest.getAuthoredOn());
        referralTicketDTO.setPatientStatus(!serviceRequest.getIdentifier().isEmpty()
                ? serviceRequest.getIdentifier().getFirst().getValue() : null);
        serviceRequest.getIdentifier().forEach(identifier -> {
            if (identifier.getSystem().equals(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)) {
                referralTicketDTO.setPatientStatus(identifier.getValue());
            }
        });
        //set Referred Site Name
        Organization organization = (Organization) resourceMap.get(serviceRequest.getRequester().getReference());
        referralTicketDTO.setReferredTo(organization.getName());
        serviceRequest.getPerformer().forEach(resource -> {
            if (String.valueOf(ResourceType.Practitioner).equals(
                    String.valueOf(resourceMap.get(resource.getReference()).getResourceType()))) {
                Practitioner practitioner = (Practitioner) resourceMap.get(resource.getReference());
                referralTicketDTO.setReferredBy(practitioner.getName().getFirst().getFamily());
                practitioner.getTelecom().forEach(teleCom -> {
                    if (Constants.PHONE_FHIR.equals(String.valueOf(teleCom.getSystem()))) {
                        referralTicketDTO.setPhoneNumber(teleCom.getValue());
                    }
                });
            }
        });
        return referralTicketDTO;
    }

    /**
     * Set Signs into observation
     *
     * @param signs              List of signs
     * @param patient            Reference
     * @param encounterReference encounterId
     * @param identifier         unique value
     * @param note               sign note
     * @return Observation Object
     */
    public Observation createSignsObservation(List<String> signs, String patient, String encounterReference,
                                              String identifier, String note) {
        if (!Objects.isNull(signs) && signs.isEmpty()) {
            return null;
        }

        Observation observation = new Observation();
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(identifier);
        observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
        observation.setEncounter(new Reference(encounterReference));
        if (!Objects.isNull(note)) {
            observation.addNote(new Annotation().setText(note));
        }
        observation.setCode(fhirUtils.setCodes(identifier));
        observation.setSubject(new Reference(patient));
        signs.forEach(sign -> {
            createObservationComponent(Boolean.TRUE, sign, observation.getComponent());
        });
        return observation;
    }

    /**
     * Creates an Observation for the APGAR score at one minute.
     *
     * @param apgarComponents    List of APGARScoreDTO objects containing the APGAR score components.
     * @param patientReference   Reference to the patient.
     * @param encounterReference Reference to the encounter.
     * @param identifier         Identifier for the observation.
     * @return An Observation object representing the APGAR score at one minute, or null if the apgarComponents list is empty.
     */
    public Observation createApgarOneMinuteObservationComponent(List<APGARScoreDTO> apgarComponents, String patientReference, String encounterReference, String identifier) {
        if (!Objects.isNull(apgarComponents) && apgarComponents.isEmpty()) {
            return null;
        }
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(identifier);
        observation.setStatus(Observation.ObservationStatus.FINAL);
        observation.setEncounter(new Reference(encounterReference));
        observation.getCode().setText(identifier);
        observation.setSubject(new Reference(patientReference));
        apgarComponents.forEach(apgarScoreDTO -> {
            createObservationComponent(apgarScoreDTO.getActivity(),
                    CodeDetailsConstants.ACTIVITY,
                    observation.getComponent());
            createObservationComponent(apgarScoreDTO.getActivity(),
                    CodeDetailsConstants.PULSE,
                    observation.getComponent());
            createObservationComponent(apgarScoreDTO.getGrimace(),
                    CodeDetailsConstants.GRIMACE,
                    observation.getComponent());
            createObservationComponent(apgarScoreDTO.getAppearance(),
                    CodeDetailsConstants.APPEARANCE,
                    observation.getComponent());
            createObservationComponent(apgarScoreDTO.getRespiration(),
                    CodeDetailsConstants.RESPIRATION,
                    observation.getComponent());
            createObservationComponent(apgarScoreDTO.getOneMinuteTotalScore(),
                    CodeDetailsConstants.TOTAL,
                    observation.getComponent());
        });
        return observation;
    }

    /**
     * Creates an Observation for the APGAR score at five minute.
     *
     * @param apgarComponents    List of APGARScoreDTO objects containing the APGAR score components.
     * @param patientReference   Reference to the patient.
     * @param encounterReference Reference to the encounter.
     * @param identifier         Identifier for the observation.
     * @return An Observation object representing the APGAR score at five minute, or null if the apgarComponents list is empty.
     */
    public Observation createApgarFiveMinuteObservationComponent(List<APGARScoreDTO> apgarComponents, String patientReference, String encounterReference, String identifier) {
        if (!Objects.isNull(apgarComponents) && apgarComponents.isEmpty()) {
            return null;
        }
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(identifier);
        observation.setStatus(Observation.ObservationStatus.FINAL);
        observation.setEncounter(new Reference(encounterReference));
        observation.getCode().setText(identifier);
        observation.setSubject(new Reference(patientReference));
        apgarComponents.forEach(apgarScoreDTO -> {
            createObservationComponent(apgarScoreDTO.getActivity(),
                    CodeDetailsConstants.ACTIVITY,
                    observation.getComponent());
            createObservationComponent(apgarScoreDTO.getActivity(),
                    CodeDetailsConstants.PULSE,
                    observation.getComponent());
            createObservationComponent(apgarScoreDTO.getGrimace(),
                    CodeDetailsConstants.GRIMACE,
                    observation.getComponent());
            createObservationComponent(apgarScoreDTO.getAppearance(),
                    CodeDetailsConstants.APPEARANCE,
                    observation.getComponent());
            createObservationComponent(apgarScoreDTO.getRespiration(),
                    CodeDetailsConstants.RESPIRATION,
                    observation.getComponent());
            createObservationComponent(apgarScoreDTO.getFiveMinuteTotalScore(),
                    CodeDetailsConstants.TOTAL,
                    observation.getComponent());

        });
        return observation;
    }

    /**
     * Creates an Observation for the APGAR score at ten minute.
     *
     * @param apgarComponents    List of APGARScoreDTO objects containing the APGAR score components.
     * @param patientReference   Reference to the patient.
     * @param encounterReference Reference to the encounter.
     * @param identifier         Identifier for the observation.
     * @return An Observation object representing the APGAR score at ten minute, or null if the apgarComponents list is empty.
     */
    public Observation createApgarTenMinuteObservationComponent(List<APGARScoreDTO> apgarComponents, String patientReference, String encounterReference, String identifier) {
        if (!Objects.isNull(apgarComponents) && apgarComponents.isEmpty()) {
            return null;
        }
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(identifier);
        observation.setStatus(Observation.ObservationStatus.FINAL);
        observation.setEncounter(new Reference(encounterReference));
        observation.getCode().setText(identifier);
        observation.setSubject(new Reference(patientReference));
        apgarComponents.forEach(apgarScoreDTO -> {
            createObservationComponent(apgarScoreDTO.getActivity(),
                    CodeDetailsConstants.ACTIVITY,
                    observation.getComponent());
            createObservationComponent(apgarScoreDTO.getActivity(),
                    CodeDetailsConstants.PULSE,
                    observation.getComponent());
            createObservationComponent(apgarScoreDTO.getGrimace(),
                    CodeDetailsConstants.GRIMACE,
                    observation.getComponent());
            createObservationComponent(apgarScoreDTO.getAppearance(),
                    CodeDetailsConstants.APPEARANCE,
                    observation.getComponent());
            createObservationComponent(apgarScoreDTO.getRespiration(),
                    CodeDetailsConstants.RESPIRATION,
                    observation.getComponent());
            createObservationComponent(apgarScoreDTO.getTenMinuteTotalScore(),
                    CodeDetailsConstants.TOTAL,
                    observation.getComponent());
        });
        return observation;
    }


    /**
     * create Referral Ticket for a patient
     *
     * @param referralDetailsDTO Ticket Details
     * @param serviceType        ServiceType
     * @return ServiceRequest Object
     */
    public ServiceRequest createReferralTicket(ReferralDetailsDTO referralDetailsDTO,
                                               String serviceType, String category) {
        ServiceRequest serviceRequest = new ServiceRequest();
        serviceRequest.addIdentifier()
                .setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(referralDetailsDTO.getPatientStatus());
        serviceRequest.addIdentifier()
                .setSystem(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL)
                .setValue(Objects.isNull(referralDetailsDTO.getCurrentPatientStatus()) ?
                        referralDetailsDTO.getPatientStatus() : referralDetailsDTO.getCurrentPatientStatus());
        serviceRequest.addIdentifier()
                .setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(category);
        serviceRequest.setAuthoredOn(referralDetailsDTO.getProvenance().getCreatedAt());
        serviceRequest.setPatientInstruction(referralDetailsDTO.getReferredReason());
        serviceRequest.setEncounter(new Reference(referralDetailsDTO.getEncounterId()));
        serviceRequest.setOccurrence(new DateTimeType(referralDetailsDTO.getNextVisitDate()));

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
        if (referralDetailsDTO.isReferred()) {
            serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.ACTIVE);
            // Add referred organization
            serviceRequest.addPerformer(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Organization),
                    Constants.FORWARD_SLASH, referralDetailsDTO.getReferredSiteId())));
            serviceRequest.setRequisition(new Identifier().setSystem(FhirIdentifierConstants.TICKET_TYPE_SYSTEM_URL).setValue(Constants.MEDICAL_REVIEW));
        } else {
            serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.ONHOLD);
            serviceRequest.addPerformer(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Organization),
                    Constants.FORWARD_SLASH, referralDetailsDTO.getProvenance().getOrganizationId())));
            serviceRequest.setRequisition(new Identifier().setSystem(FhirIdentifierConstants.TICKET_TYPE_SYSTEM_URL).setValue(serviceType));
        }
        if (!Objects.isNull(referralDetailsDTO.getPatientReference())) {
            serviceRequest.setSubject(new Reference(referralDetailsDTO.getPatientReference()));
        }
        return serviceRequest;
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
     * Assessment to setMedicationRequest
     *
     * @param prescriptionRequest Assessment Details
     * @return FHIR MedicationRequest Object
     */
    public MedicationRequest mapMedicationRequest(PrescriptionDTO prescriptionRequest, MedicationRequest medicationRequest) {
        List<Identifier> theIdentifier = new ArrayList<>();
        Identifier identifier = new Identifier();
        identifier.setSystem(Constants.EXAMPLE_SYSTEM_URL);
        identifier.setValue(prescriptionRequest.getType());
        medicationRequest.setIdentifier(theIdentifier);
        medicationRequest.setStatus(MedicationRequest.MedicationRequestStatus.ACTIVE);
        medicationRequest.setAuthoredOn(prescriptionRequest.getPrescribedSince());
        medicationRequest.getMedicationReference().setDisplay(prescriptionRequest.getMedicationName());
        Dosage dosage = new Dosage();
        List<Dosage.DosageDoseAndRateComponent> dosageDoseAndRateComponents = new ArrayList<>();
        Dosage.DosageDoseAndRateComponent doseAndRateComponent = new Dosage.DosageDoseAndRateComponent();
        doseAndRateComponent.getDoseQuantity().setValue(prescriptionRequest.getDosage());
        doseAndRateComponent.getDoseQuantity().setUnit(prescriptionRequest.getUnit());
        doseAndRateComponent.getDoseQuantity().setCode(prescriptionRequest.getForm());
        dosageDoseAndRateComponents.add(doseAndRateComponent);
        dosage.setDoseAndRate(dosageDoseAndRateComponents);
        Timing timing = new Timing();
        timing.getRepeat().setFrequency(prescriptionRequest.getFrequency());
        timing.getRepeat().setPeriod(prescriptionRequest.getPrescribedDays());
        dosage.setTiming(timing);
        dosage.setText(prescriptionRequest.getInstructionToTake());
        medicationRequest.addDosageInstruction(dosage);
        List<Dosage> dosages = new ArrayList<>();
        dosages.add(dosage);
        medicationRequest.setDosageInstruction(dosages);
        medicationRequest.getDispenseRequest().getValidityPeriod().setStart(prescriptionRequest.getPrescribedSince());
        medicationRequest.setIntent(MedicationRequest.MedicationRequestIntent.PROPOSAL);
        return medicationRequest;
    }

    /**
     * Create VITAL Observation for patient
     *
     * @param observationDto Observation Details
     * @param bundle         Bundle Value
     */
    public void createValueObservation(ObservationDTO observationDto, Bundle bundle) {
        // Create a new bundle for transaction
        Bundle.HTTPVerb verb = Bundle.HTTPVerb.PUT;
        Observation observation;
        // Generate a unique identifier for the observation
        String id = fhirUtils.getUniqueId();
        String url = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, id);
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, url);
        List<String> types = new ArrayList<>();
        types.add(observationDto.getType());
        Bundle basicDetails = getPatientBasicDetails(observationDto.getEncounter().getMemberId(),
                types);
        if (basicDetails.getTotal() > Constants.ZERO) {
            observation = (Observation) basicDetails.getEntry().getFirst().getResource();
            id = fhirUtils.getIdFromHistoryUrl(observation.getId());
            url = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH, id);
        } else {
            verb = Bundle.HTTPVerb.POST;
            observation = setObservation(observationDto.getEncounter(), observationDto.getType(),
                    Constants.PATIENT_VITAL_INFORMATION);
        }
        setValuesToObservation(observationDto, observation);
        fhirUtils.setBundle(url, fullUrl, verb, observation, bundle);
    }

    /**
     * Update Vital Observation status to finished
     * @param types type of the assessment
     * @param bundle Bundle object
     * @param memberId Member value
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
        if (Constants.WEIGHT.equals(observationDto.getType())) {
            observation.setValue(new Quantity(observationDto.getWeight()));
        } else if (Constants.BP.equals(observationDto.getType())) {
            setBpValues(observationDto, observation);
        } else if (Constants.OBSERVATION_DATE_FIELDS.contains(observationDto.getType())) {
            observation.getValueDateTimeType().setValue(observationDto.getDateValue());
        } else if (Constants.OBSERVATION_INTEGER_FIELDS.contains(observationDto.getType())) {
            observation.getValueIntegerType().setValue(observationDto.getNumberValue());
        }
    }

    /**
     * Get Patient Basic Details
     *
     * @param memberId memberId
     * @param types category
     * @return Observation
     */
    public Bundle getPatientBasicDetails(String memberId, List<String> types) {
        String url = String.format(Constants.PATIENT_BASIC_DETAILS_PARAMS,
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL, Constants.PATIENT_VITAL_INFORMATION, String.join(Constants.COMMA, types),
                StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, memberId));
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search().byUrl(url)
                .returnBundle(Bundle.class).execute();
    }

    /**
     * Set Bp values in Observation
     *
     * @param observationDTO ObservationDetails DTO
     * @param observation    observation
     */
    private void setBpValues(ObservationDTO observationDTO, Observation observation) {
        List<Observation.ObservationComponentComponent> components = new ArrayList<>();
        createObservationComponent(observationDTO.getSystolic(), Constants.SYSTOLIC, components);
        createObservationComponent(observationDTO.getDiastolic(), Constants.DIASTOLIC, components);
        createObservationComponent(observationDTO.getPulse(), Constants.PULSE, components);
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
        ObservationDTO observationDTO = new ObservationDTO();
        observationDTO.setPatientReference(patient);
        observationDTO.setEncounter(encounterDetailsDTO);
        observationDTO.setType(type);
        observationDTO.setNumberValue(value);
        createValueObservation(observationDTO, bundle);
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
        ObservationDTO observationDTO = new ObservationDTO();
        observationDTO.setPatientReference(patient);
        observationDTO.setEncounter(encounterDetailsDTO);
        observationDTO.setType(type);
        observationDTO.setDateValue(value);
        createValueObservation(observationDTO, bundle);
    }
}

