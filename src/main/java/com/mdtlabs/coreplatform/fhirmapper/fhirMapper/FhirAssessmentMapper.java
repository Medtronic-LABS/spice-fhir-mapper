package com.mdtlabs.coreplatform.fhirmapper.fhirMapper;

import java.util.List;
import java.util.Objects;

import org.hl7.fhir.r4.model.Address;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirCodeDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;

/**
 * <p>
 * mapper file is utilized to convert requests into FHIR resources.
 * </p>
 *
 * @author Nandhakumar created on Jun 30, 2022
 */
@Component
public class FhirAssessmentMapper {

    /**
     * Map FHIR Patient from SPICE PatientDTO
     *
     * @param patient FHIR patient object
     * @param patientDTO SPICE patientDTO
     * @return FHIR Patient Object
     */
    public Patient setPatient(Patient patient, PatientDTO patientDTO) {
        Address address = new Address();
        address.setCity(patientDTO.getVillage());
        patient.setActive(true);
        patient.setBirthDate(patientDTO.getBirthDate());
        patient.addIdentifier().setSystem(Constants.FHIR_PATIENT_ID_CODE).setValue(patientDTO.getPatientId());
        ContactPoint contactPoint = new ContactPoint();
        contactPoint.setSystem(ContactPoint.ContactPointSystem.PHONE);
        contactPoint.setValue(patientDTO.getMobileNumber());
        patient.addTelecom(contactPoint);
        patient.addAddress(address);
        patient.addGeneralPractitioner(new Reference(Constants.FHIR_RESOURCE_PRACTITIONER
                + Constants.BACK_SLASH + patientDTO.getPerformer()));
        Patient.PatientLinkComponent patientLink = new Patient.PatientLinkComponent();
        patientLink.setOther(new Reference(Constants.FHIR_RESOURCE_RELEATEDPERSON
                + Constants.BACK_SLASH + patientDTO.getMemberId()));
        patientLink.setType(Patient.LinkType.SEEALSO);
        patient.addLink(patientLink);
        patient.setGender(Enumerations.AdministrativeGender.fromCode(patientDTO.getGender()));
        HumanName name = new HumanName();
        name.setText(patientDTO.getName());
        patient.addName(name);
        return patient;
    }

    /**
     * Set Encounter using AssessmentDTO
     *
     * @param encounter FHIR Encounter object
     * @param assessmentDTO AssessmentDetails
     * @param assessmentType Assessment Type
     * @return Encounter Object
     */
    public Encounter setEncounter(Encounter encounter, AssessmentDTO assessmentDTO, String assessmentType) {
        Period period = new Period();
        period.setStart(assessmentDTO.getStartTime());
        period.setEnd(assessmentDTO.getEndTime());
        encounter.addIdentifier().setSystem(Constants.FHIR_ENCOUNTER_TYPE_DIARRHOEA).setValue(assessmentType);
        encounter.setPeriod(period);
        encounter.setStatus(Encounter.EncounterStatus.INPROGRESS);
        encounter.setServiceProvider(new Reference(Constants.FHIR_RESOURCE_ORGANIZATION + Constants.BACK_SLASH
                + assessmentDTO.getTenantId()));

        if (assessmentDTO.isReferred()) {
            encounter.setSubject(new Reference(assessmentDTO.getPatient().getFhirUrl()));
        } else {
            Encounter.EncounterParticipantComponent encounterParticipantPerson = new Encounter.EncounterParticipantComponent();
            encounterParticipantPerson.setIndividual(new Reference(Constants.FHIR_RESOURCE_RELEATEDPERSON
                    + Constants.BACK_SLASH + assessmentDTO.getPatient().getMemberId()));
            encounter.addParticipant(encounterParticipantPerson);
            encounter.setSubject(new Reference(Constants.FHIR_RESOURCE_GROUP + Constants.BACK_SLASH
                    + assessmentDTO.getHouseholdId()));
        }

        Encounter.EncounterParticipantComponent encounterParticipantComponent = new Encounter.EncounterParticipantComponent();
        encounterParticipantComponent.setIndividual(new Reference(Constants.FHIR_RESOURCE_PRACTITIONER
                + Constants.BACK_SLASH + assessmentDTO.getPatient().getPerformer()));
        encounter.addParticipant(encounterParticipantComponent);
        return encounter;
    }

    /**
     * Set Observation Resource using Reference values
     *
     * @param referenceEncounter reference For encounter
     * @param displayNames Question Name
     * @param answer answer values
     * @param identifier unique value
     * @param valueString String value
     * @return Observation Object
     */
    public Observation setObservation(String referenceEncounter, String referencePatient, List<String> displayNames, boolean answer,
                                      String identifier, String valueString) {
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(Constants.FHIR_OBSERVATION_ID_CODE).setValue(identifier);
        observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
        observation.setEncounter(new Reference(referenceEncounter));
        if (Objects.nonNull(referencePatient)) {
			observation.setSubject(new Reference(referencePatient));
		}
        Observation.ObservationComponentComponent assessmentComponent = new Observation.ObservationComponentComponent();
        displayNames.forEach(name -> {
            assessmentComponent.getCode().addCoding()
                    .setSystem(Constants.FHIR_YES_NO_CODE)
                    .setCode((answer ? Constants.YES_CODE : Constants.NO_CODE))
                    .setDisplay(name);
        });

        if (!Objects.isNull(valueString)) {
            assessmentComponent.getValueStringType().setValue(valueString);
        }
        observation.addComponent(assessmentComponent);
        //Need to send List of Snomed or icd codes in list
        //observation.setCode(setCodes(List.of(new FhirCodeDTO("system", "code", "display"))));
        return observation;
    }

    /**
     * Set Quantity to the observation
     *
     * @param observation FHIR Observation object
     * @param quantity Quantity Object
     * @param singleQuantity single quantity value
     */
    public void setQuantityToObservation(Observation observation, Quantity quantity, Long singleQuantity) {
        Observation.ObservationComponentComponent assessmentComponent = new Observation.ObservationComponentComponent();
        if (Objects.isNull(quantity)) {
            quantity = new Quantity(singleQuantity);
        }
        assessmentComponent.setValue(quantity);
        observation.addComponent(assessmentComponent);
    }

    /**
     * Set codes to the Observation
     *
     * @param codes FhirCodeDTO
     * @return CodeableConcept Object
     */
    public CodeableConcept setCodes(List<FhirCodeDTO> codes) {
        CodeableConcept codeableConcept = new CodeableConcept();
        codes.forEach(code -> {
            Coding coding = new Coding();
            coding.setSystem(code.getSystem());
            coding.setCode(code.getCode());
            coding.setDisplay(code.getDisplay());
            codeableConcept.addCoding(coding);
        });
        return codeableConcept;
    }

}
