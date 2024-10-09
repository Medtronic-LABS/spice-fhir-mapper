package com.mdtlabs.coreplatform.fhirmapper.patientnutritionlifestyle.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.StringType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientNutritionLifestyle;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.patientnutritionlifestyle.service.PatientNutritionLifestyleService;
import com.mdtlabs.coreplatform.fhirmapper.user.service.UserService;

/**
 * <p>
 *     This is a service class for PatientNutritionLifestyle entity.
 * </p>
 *
 * @author Ragul Venkatesan
 * @since Oct 07, 2024
 */
@Service
public class PatientNutritionLifestyleServiceImpl implements PatientNutritionLifestyleService {

    private final FhirUtils fhirUtils;
    private final RestApiUtil restApiUtil;
    private final UserService userService;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    @Autowired
    public PatientNutritionLifestyleServiceImpl(FhirUtils fhirUtils,
                                                RestApiUtil restApiUtil, UserService userService) {
        this.fhirUtils = fhirUtils;
        this.restApiUtil = restApiUtil;
        this.userService = userService;
    }

    /**
     * {@inheritDoc}
     */
    public PatientNutritionLifestyle addPatientNutritionLifestyle(PatientNutritionLifestyle patientNutritionLifestyle) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String uuid = fhirUtils.getUniqueId();

        Observation observation = convertToObservation(patientNutritionLifestyle, new Observation());

        String fullUrl = Constants.FHIR_BASE_URL.concat(uuid);
        String url =
                String.valueOf(ResourceType.Observation).concat(Constants.FORWARD_SLASH)
                        .concat(Constants.FHIR_BASE_URL)
                        .concat(uuid);
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle);
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));

        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        patientNutritionLifestyle.setId(response.get(String.valueOf(ResourceType.Observation)).get(Constants.ZERO));

        return patientNutritionLifestyle;
    }

    /**
     * Sets the lifestyle assessment for the given observation.
     *
     * @param observation the Observation object
     * @param patientNutritionLifestyle the PatientNutritionLifestyle object containing the assessment details
     */
    private void setLifestyleAssessment(Observation observation,
                                        PatientNutritionLifestyle patientNutritionLifestyle) {
        if (Objects.nonNull(patientNutritionLifestyle.getLifestyleAssessment())) {
            observation.setCode(fhirUtils.setCodes(MetaCodeConstants.LIFESTYLE_ASSESSMENT));
            observation.setValue(new StringType(patientNutritionLifestyle.getLifestyleAssessment()));
        }
    }

    /**
     * Adds notes to the given observation based on the PatientNutritionLifestyle details.
     *
     * @param observation the Observation object
     * @param patientNutritionLifestyle the PatientNutritionLifestyle object containing the note details
     */
    private void addNotes(Observation observation, PatientNutritionLifestyle patientNutritionLifestyle) {
        Annotation note = new Annotation();
        if (Constants.ROLE_NUTRITIONIST.equals(patientNutritionLifestyle.getRoleName())) {
            observation.setStatus(Observation.ObservationStatus.AMENDED);
            note.setAuthor(new StringType(StringUtil.concatString(ResourceType.Practitioner.toString(),
                    Constants.VERTICAL_BAR, Constants.ROLE_NUTRITIONIST,
                    Constants.FORWARD_SLASH,
                    patientNutritionLifestyle.getAssessedBy())));
            note.setText(patientNutritionLifestyle.getOtherNote());
            note.setTime(patientNutritionLifestyle.getAssessedDate());
        } else {
            if (Objects.nonNull(patientNutritionLifestyle.getClinicianNote())) {
                observation.setStatus(Observation.ObservationStatus.REGISTERED);
                note.setAuthor(new StringType(StringUtil.concatString(ResourceType.Practitioner.toString(),
                        Constants.FORWARD_SLASH,
                        patientNutritionLifestyle.getReferredBy())));
                note.setText(patientNutritionLifestyle.getClinicianNote());
                note.setTime(patientNutritionLifestyle.getReferredDate());
            }
        }
        observation.getNote().add(note);
    }

    /**
     * Converts a PatientNutritionLifestyle object to an Observation object.
     *
     * @param patientNutritionLifestyle the PatientNutritionLifestyle object to be converted
     * @param observation the Observation object to be populated
     * @return the populated Observation object
     */
    private Observation convertToObservation(PatientNutritionLifestyle patientNutritionLifestyle,
                                             Observation observation) {
        if (Objects.isNull(observation.getId())) {
            Identifier identifier = new Identifier();
            identifier.setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL);
            identifier.setValue(Constants.NUTRITION_LIFESTYLE);
            observation.getIdentifier().add(identifier);
        }

        observation.setSubject(new Reference(StringUtil.concatString(ResourceType.Patient.toString(),
                Constants.FORWARD_SLASH,
                patientNutritionLifestyle.getPatientReference())));
        observation.setEncounter(new Reference(StringUtil.concatString(ResourceType.Encounter.toString(),
                Constants.FORWARD_SLASH,
                patientNutritionLifestyle.getVisitId())));

        if (Objects.isNull(observation.getId())) {
            for (String lifestyle : patientNutritionLifestyle.getLifestyles()) {
                Observation.ObservationComponentComponent observationComponent =
                        new Observation.ObservationComponentComponent();
                observationComponent.setCode(fhirUtils.setCodes(lifestyle));
                observationComponent.setValue(new StringType(lifestyle));
                observation.getComponent().add(observationComponent);
            }
        }

        observation.setIssued(patientNutritionLifestyle.getAssessedDate());
        observation.setEffective(new DateTimeType(patientNutritionLifestyle.getReferredDate()));

        List<Reference> performer = new ArrayList<>();
        performer.add(new Reference(StringUtil.concatString(ResourceType.Practitioner.toString(),
                Constants.FORWARD_SLASH,
                patientNutritionLifestyle.getAssessedBy())));
        performer.add(new Reference(StringUtil.concatString(ResourceType.RelatedPerson.toString(),
                Constants.FORWARD_SLASH,
                patientNutritionLifestyle.getMemberReference())));
        performer.add(new Reference(StringUtil.concatString(ResourceType.Organization.toString(),
                Constants.FORWARD_SLASH,
                patientNutritionLifestyle.getProvenance().getOrganizationId())));
        observation.setPerformer(performer);

        setLifestyleAssessment(observation, patientNutritionLifestyle);
        addNotes(observation, patientNutritionLifestyle);
        if (patientNutritionLifestyle.isViewed()) {
            observation.setStatus(Observation.ObservationStatus.FINAL);
        }
        return observation;
    }

}
