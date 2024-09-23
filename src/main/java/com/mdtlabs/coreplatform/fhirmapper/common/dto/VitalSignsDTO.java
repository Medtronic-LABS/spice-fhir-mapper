package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.QuestionnaireResponse;

@Data
public class VitalSignsDTO {
    private String relatedPersonId;
    private ProvenanceDTO provenanceDTO;
    private Observation bpObservation;
    private Observation bgObservation;
    private Observation temperatureObservation;
    private Observation heightObservation;
    private Observation weightObservation;
    private Observation bmiObservation;
    private Observation riskDetailsObservation;
    private Observation regularSmokerObservation;
    private Observation suicideObservation;
    private Observation substanceAbuseObservation;
    private Observation pregnancyObservation;
    private QuestionnaireResponse phq4;
    private QuestionnaireResponse phq9;
    private QuestionnaireResponse gad7;
    private String screenedLandmark;
}
