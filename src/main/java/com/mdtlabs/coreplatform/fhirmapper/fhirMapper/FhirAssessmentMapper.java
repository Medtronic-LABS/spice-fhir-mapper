package com.mdtlabs.coreplatform.fhirmapper.fhirMapper;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.hl7.fhir.r4.model.Address;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.MedicationDispense;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Observation.ObservationComponentComponent;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.Practitioner;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.hl7.fhir.r4.model.StringType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.MetaCodeDetails;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralTicketDTO;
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
        patient.addIdentifier().setSystem(Constants.FHIR_PATIENT_ID_CODE).setValue(householdMemberDTO.getPatientId());
        patient.addIdentifier().setSystem(Constants.EXAMPLE_VILLAGE_SYSTEM_URL)
                .setValue(householdMemberDTO.getVillageId());
        ContactPoint contactPoint = new ContactPoint();
        contactPoint.setSystem(ContactPoint.ContactPointSystem.PHONE);
        contactPoint.setValue(householdMemberDTO.getPhoneNumber());
        patient.addTelecom(contactPoint);
        patient.addAddress(address);
        patient.addGeneralPractitioner(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_PRACTITIONER,
                Constants.FORWARD_SLASH, userId)));
        Patient.PatientLinkComponent patientLink = new Patient.PatientLinkComponent();
        patientLink.setOther(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_RELATED_PERSON,
                Constants.FORWARD_SLASH, householdMemberDTO.getId())));
        patientLink.setType(Patient.LinkType.SEEALSO);
        patient.addLink(patientLink);
        patient.setGender(Enumerations.AdministrativeGender.fromCode(householdMemberDTO.getGender()));
        HumanName name = new HumanName();
        name.setText(householdMemberDTO.getName());
        patient.addName(name);
        return patient;
    }

    /**
     * Set Encounter using AssessmentDTO
     *
     * @param encounter      FHIR Encounter object
     * @param encounterDetails  encounterDetails
     * @param type type of the encounter
     * @return Encounter Object
     */
    public Encounter setEncounter(Encounter encounter, EncounterDetailsDTO encounterDetails, String type) {
        Period period = new Period();
        period.setStart(encounterDetails.getStartTime());
        period.setEnd(encounterDetails.getEndTime());
        encounter.addIdentifier().setSystem(Constants.FHIR_ENCOUNTER_TYPE).setValue(type);

        if (!Objects.isNull(encounterDetails.getVisitCount())) {
            encounter.addIdentifier().setSystem(Constants.FHIR_VISIT_NUMBER).setValue(encounterDetails.getVisitCount());
        }
        //set status History
        Encounter.StatusHistoryComponent statusHistoryComponent = new Encounter.StatusHistoryComponent();
        statusHistoryComponent.setStatus(Encounter.EncounterStatus.INPROGRESS);
        encounter.addStatusHistory(statusHistoryComponent);
        encounter.setPeriod(period);
        encounter.setServiceProvider(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_ORGANIZATION,
                Constants.FORWARD_SLASH, encounterDetails.getProvenance().getOrganizationId())));
        if (encounterDetails.isReferred()) {
            encounter.setStatus(Encounter.EncounterStatus.INPROGRESS);
            encounter.setSubject(new Reference(encounterDetails.getPatientReference()));
        } else {
            encounter.setStatus(Encounter.EncounterStatus.FINISHED);
            Encounter.EncounterParticipantComponent encounterParticipantPerson = new Encounter.EncounterParticipantComponent();
            encounterParticipantPerson.setIndividual(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_RELATED_PERSON,
                    Constants.FORWARD_SLASH, encounterDetails.getMemberId())));
            encounter.addParticipant(encounterParticipantPerson);
            encounter.setSubject(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_GROUP,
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

        Encounter.EncounterParticipantComponent encounterParticipantComponent = new Encounter.EncounterParticipantComponent();
        encounterParticipantComponent.setIndividual(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_PRACTITIONER,
                Constants.FORWARD_SLASH, encounterDetails.getProvenance().getUserId())));
        encounter.addParticipant(encounterParticipantComponent);
        return encounter;
    }

    /**
     * Set Observation Resource using Reference values
     *
     * @param encounterDetailsDTO encounterDetails
     * @param name          Question Name
     * @param identifier    unique value
     * @param codes         Map value
     * @return Observation Object
     */
    public Observation setObservation(EncounterDetailsDTO encounterDetailsDTO, String name,
                                      String identifier, Map<String, List<MetaCodeDetails>> codes) {
        Observation observation = new Observation();
        if (!Objects.isNull(identifier)) {
            observation.addIdentifier().setSystem(Constants.FHIR_OBSERVATION_ID_CODE).setValue(identifier);
        }

        observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
        observation.setEncounter(new Reference(encounterDetailsDTO.getId()));
        observation.getEffectiveDateTimeType().setValue(encounterDetailsDTO.getProvenance().getCreatedDataTime());
        if (encounterDetailsDTO.isReferred()) {
            observation.setSubject(new Reference(encounterDetailsDTO.getPatientReference()));
        }
        observation.addPerformer(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_RELATED_PERSON,
                Constants.FORWARD_SLASH, encounterDetailsDTO.getMemberId())));
        observation.getCode().setText(name);
        List<MetaCodeDetails> codeDTO = codes.get(name);
        if (codeDTO != null) {
            observation.setCode(setCodes(codeDTO));
        }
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
                    .setSystem(Constants.FHIR_YES_NO_CODE)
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
                                         String question, Map<String, List<MetaCodeDetails>> codes) {
        Observation.ObservationComponentComponent assessmentComponent = new Observation.ObservationComponentComponent();
        if (!Objects.isNull(quantity)) {
            assessmentComponent.setValue(quantity);
        }
        assessmentComponent.getCode().setText(question);
        List<MetaCodeDetails> codeDTO = codes.get(question);
        if (!Objects.isNull(codeDTO)) {
            observation.setCode(setCodes(codeDTO));
        }
        observation.addComponent(assessmentComponent);
    }

    /**
     * Set codes to the Observation
     *
     * @param codes FhirCodeDTO
     * @return CodeableConcept Object
     */
    public CodeableConcept setCodes(List<MetaCodeDetails> codes) {
        CodeableConcept codeableConcept = new CodeableConcept();
        if (!Objects.isNull(codes)) {
            codes.forEach(code -> {
                Coding coding = new Coding();
                coding.setSystem(code.getSystem());
                coding.setCode(code.getCode());
                coding.setDisplay(code.getDisplay());
                codeableConcept.addCoding(coding);
            });
        }
        return codeableConcept;
    }

    /**
     * Assessment to setMedicationDispense
     *
     * @param assessmentDTO  Assessment Details
     * @param medicationName Medication Name
     * @param coding         Coding name
     * @return FHIR MedicationRequest Object
     */
    public MedicationDispense setMedicationDispense(AssessmentDTO assessmentDTO, String medicationName,
                                                    List<Coding> coding, String status) {
        MedicationDispense medicationDispense = new MedicationDispense();
        medicationDispense.getMedicationCodeableConcept().setText(medicationName);
        medicationDispense.getMedicationCodeableConcept().setCoding(coding);
        medicationDispense.setStatus(MedicationDispense.MedicationDispenseStatus.valueOf(status));
        if (assessmentDTO.isReferred()) {
            medicationDispense.setSubject(new Reference(assessmentDTO.getPatientReference()));
        }
        medicationDispense.setPerformer(List.of(new MedicationDispense.MedicationDispensePerformerComponent(new Reference(
                StringUtil.concatString(Constants.FHIR_RESOURCE_RELATED_PERSON,
                        Constants.FORWARD_SLASH, assessmentDTO.getMemberId())))));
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
        if (assessmentDTO.isReferred()) {
            medicationRequest.setSubject(new Reference(assessmentDTO.getPatientReference()));
        }
        medicationRequest.setPerformer(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_RELATED_PERSON,
                Constants.FORWARD_SLASH, assessmentDTO.getMemberId())));
        medicationRequest.setEncounter(new Reference(assessmentDTO.getId()));
        return medicationRequest;
    }

    /**
     * Create Observation Component BOOLEAN and add.
     *
     * @param value      Boolean value
     * @param question   Quest value
     * @param components Observation Component
     * @param codes      Question Code
     */
    public void createObservationComponent(Boolean value,
                                           String question,
                                           List<ObservationComponentComponent> components,
                                           Map<String, List<MetaCodeDetails>> codes) {
        if (!Objects.isNull(value)) {
            ObservationComponentComponent observationComponent = createObservationComponent(question, codes);
            observationComponent.getValueCodeableConcept().addCoding()
                    .setSystem(Constants.FHIR_YES_NO_CODE)
                    .setCode((value ? Constants.YES_CODE : Constants.NO_CODE))
                    .setDisplay(value ? Constants.YES : Constants.NO);
            components.add(observationComponent);
        }
    }

    /**
     * Create Observation Component Date and add.
     *
     * @param value      Date value
     * @param question   Question Value
     * @param components Observation Component
     * @param codes      Code values
     */
    public void createObservationComponent(Date value, String question, List<ObservationComponentComponent> components,
                                           Map<String, List<MetaCodeDetails>> codes) {
        if (!Objects.isNull(value)) {
            ObservationComponentComponent observationComponent = createObservationComponent(question, codes);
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
     * @param codes      Question codes
     */
    public void createObservationComponent(String value,
                                           String question,
                                           List<ObservationComponentComponent> components,
                                           Map<String, List<MetaCodeDetails>> codes) {
        if (!Objects.isNull(value)) {
            ObservationComponentComponent observationComponent = createObservationComponent(question, codes);
            observationComponent.setValue(new StringType(value));
            components.add(observationComponent);
        }
    }

    /**
     * Create Observation Component
     *
     * @param question Question value
     * @param codes    Question Code
     * @return FHIR ObservationComponentComponent
     */
    public ObservationComponentComponent createObservationComponent(String question,
                                                                    Map<String, List<MetaCodeDetails>> codes) {
        ObservationComponentComponent observationComponent = new ObservationComponentComponent();
        observationComponent.getCode().setText(question);
        List<MetaCodeDetails> codeDTO = codes.get(question);
        if (!Objects.isNull(codeDTO)) {
            observationComponent.setCode(setCodes(codeDTO));
        }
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
        diagnosticReport.setCode(setCodes(assessmentDTO.getCodes().get(name)));
        diagnosticReport.getCode().setText(name);
        diagnosticReport.setConclusion(result);
        if (assessmentDTO.isReferred()) {
            diagnosticReport.setSubject(new Reference(assessmentDTO.getPatientReference()));
        }
        diagnosticReport.setStatus(Constants.NOT_APPLICABLE.equals(name) ? DiagnosticReport.DiagnosticReportStatus.REGISTERED
                : DiagnosticReport.DiagnosticReportStatus.FINAL);
        diagnosticReport.addResult(new Reference(reference));
        return diagnosticReport;
    }

    /**
     * Set Service request to ReferralTicketDTO
     *
     * @param serviceRequest FHIR serviceRequest object
     * @param referralTicketDTO ticket dto
     * @param resourceMap other supporting resources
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
        //set Referred Site Name
        Organization organization = (Organization) resourceMap.get(serviceRequest.getRequester().getReference());
        referralTicketDTO.setReferredTo(organization.getName());
        serviceRequest.getPerformer().forEach(resource -> {
            if (Constants.FHIR_RESOURCE_PRACTITIONER.equals(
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

}
