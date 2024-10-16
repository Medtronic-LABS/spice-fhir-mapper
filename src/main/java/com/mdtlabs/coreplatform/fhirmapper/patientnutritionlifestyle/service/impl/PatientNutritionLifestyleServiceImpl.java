package com.mdtlabs.coreplatform.fhirmapper.patientnutritionlifestyle.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Practitioner;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.StringType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientNutritionLifestyle;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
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

    private final String LIFESTYLE_LIST =
            ResourceType.Observation + Constants.QUESTION_MARK + Observation.SP_IDENTIFIER + Constants.EQUAL_SYMBOL
                    + FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL + Constants.VERTICAL_BAR + Constants.NUTRITION_LIFESTYLE
                    + Constants.AND + Observation.SP_SUBJECT + Constants.EQUAL_SYMBOL + Constants.STRING_FORMAT_SPECIFIER
                    + Constants.AND + Constants.PARAM_SORT_DESC + Constants.EQUAL_SYMBOL + Constants.PARAM_LASTUPDATED;

    private final String LIFESTYLE_LIST_ASSESSED = LIFESTYLE_LIST
            + Constants.AND + Observation.SP_STATUS + Constants.EQUAL_SYMBOL + Observation.ObservationStatus.FINAL.toCode()
            + Constants.COMMA + Observation.ObservationStatus.AMENDED.toCode();

    private final String LIFESTYLE_LIST_NOT_VIEWED = LIFESTYLE_LIST
            + Constants.AND + Observation.SP_STATUS + Constants.EQUAL_SYMBOL + Observation.ObservationStatus.AMENDED.toCode();

    private final String LIFESTYLE_LIST_HISTORY = LIFESTYLE_LIST
            + Constants.AND + Observation.SP_STATUS + Constants.COLON + Constants.NOT
            + Constants.EQUAL_SYMBOL + Observation.ObservationStatus.CANCELLED.toCode();

    private final String LIFESTYLE_LIST_NOT_ASSESSED = LIFESTYLE_LIST
            + Constants.AND + Observation.SP_STATUS + Constants.EQUAL_SYMBOL + Observation.ObservationStatus.REGISTERED.toCode();

    private final String LIFESTYLE_BY_ID =
            ResourceType.Observation + Constants.QUESTION_MARK + Observation.SP_RES_ID + Constants.EQUAL_SYMBOL + Constants.STRING_FORMAT_SPECIFIER;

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
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle, patientNutritionLifestyle.getProvenance());
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));

        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        patientNutritionLifestyle.setId(response.get(String.valueOf(ResourceType.Observation)).get(Constants.ZERO));

        return patientNutritionLifestyle;
    }

    /**
     * {@inheritDoc}
     */
    public List<PatientNutritionLifestyle> getPatientNutritionLifeStyleList(RequestDTO requestDTO) {
        if (Objects.isNull(requestDTO.getPatientReference())) {
            throw new DataNotFoundException(2003);
        }
        List<PatientNutritionLifestyle> patientNutritionLifestyles = new ArrayList<>();

        String url;
        if (requestDTO.isNutritionist()) {
            url = LIFESTYLE_LIST_NOT_ASSESSED;
        } else if (requestDTO.isNutritionHistoryRequired()) {
            url = LIFESTYLE_LIST_ASSESSED;
        } else {
            url = LIFESTYLE_LIST_HISTORY;
        }
        Bundle bundle = restApiUtil.getBatchRequest(String.format(url, requestDTO.getPatientReference()));
        if (Objects.nonNull(bundle) && !bundle.getEntry().isEmpty()) {
            for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
                if (entry.getResource() instanceof Observation observation) {
                    patientNutritionLifestyles.add(convertToPatientNutritionLifestyle(observation));
                }
            }
        }
        return patientNutritionLifestyles;
    }

    /**
     * <p>
     * Retrieves the count of not viewed lifestyle entries for a given patient.
     * </p>
     *
     * @param patientId the ID of the patient
     * @return the count of not viewed lifestyle entries
     */
    public int getNotViewedLifestyleCount(Long patientId) {
        if (Objects.isNull(patientId)) {
            throw new DataNotFoundException(2003);
        }
        Bundle bundle = restApiUtil.getBatchRequest(String.format(LIFESTYLE_LIST_NOT_VIEWED, patientId));
        return Objects.nonNull(bundle) ? bundle.getEntry().size() : Constants.ZERO;
    }

    /**
     * {@inheritDoc}
     */
    public PatientNutritionLifestyle updatePatientNutritionLifestyle(PatientNutritionLifestyle patientNutritionLifestyle) {
        if (Objects.isNull(patientNutritionLifestyle.getId())) {
            throw new DataNotFoundException(1009);
        }
        Bundle bundle = restApiUtil.getBatchRequest(String.format(LIFESTYLE_BY_ID, patientNutritionLifestyle.getId()));
        Bundle postBundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        if (Objects.nonNull(bundle) && !bundle.getEntry().isEmpty()) {
            for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
                if (entry.getResource() instanceof Observation observation) {
                    convertToObservation(patientNutritionLifestyle, observation);
                    fhirUtils.setBundle(String.valueOf(ResourceType.Observation).concat(Constants.FORWARD_SLASH)
                                    .concat(observation.getIdPart()), Constants.EMPTY_SPACE, Bundle.HTTPVerb.PUT, observation,
                            postBundle, patientNutritionLifestyle.getProvenance());
                }
            }
            ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                    restApiUtil.constructRequestEntity(postBundle));
        }

        return patientNutritionLifestyle;
    }

    /**
     * {@inheritDoc}
     */
    public void removePatientNutritionLifestyle(PatientNutritionLifestyle patientNutritionLifestyle) {
        if (Objects.isNull(patientNutritionLifestyle.getId())) {
            throw new DataNotFoundException(1009);
        }
        Bundle bundle = restApiUtil.getBatchRequest(String.format(LIFESTYLE_BY_ID, patientNutritionLifestyle.getId()));
        Bundle postBundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (entry.getResource() instanceof Observation observation) {
                observation.setStatus(Observation.ObservationStatus.CANCELLED);
                fhirUtils.setBundle(String.valueOf(ResourceType.Observation).concat(Constants.FORWARD_SLASH)
                                .concat(observation.getIdPart()), Constants.EMPTY_SPACE, Bundle.HTTPVerb.PUT, observation,
                        postBundle, patientNutritionLifestyle.getProvenance());

            }
        }
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(postBundle));
    }

    /**
     * <p>
     * Sets the lifestyle assessment for the given observation.
     * </p>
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
     * <p>
     * Adds notes to the given observation based on the PatientNutritionLifestyle details.
     * </p>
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
     * <p>
     * Converts a PatientNutritionLifestyle object to an Observation object.
     * </p>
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

    /**
     * <p>
     * Converts an Observation object to a PatientNutritionLifestyle object.
     * </p>
     *
     * @param observation the Observation object to be converted
     * @return the populated PatientNutritionLifestyle object
     */
    private PatientNutritionLifestyle convertToPatientNutritionLifestyle(Observation observation) {
        PatientNutritionLifestyle patientNutritionLifestyle = new PatientNutritionLifestyle();
        patientNutritionLifestyle.setId(observation.getIdPart());
        patientNutritionLifestyle.setPatientReference(fhirUtils.getIdFromReference(observation.getSubject()
                .getReference()));
        patientNutritionLifestyle.setVisitId(fhirUtils.getIdFromReference(observation.getEncounter()
                .getReference()));
        patientNutritionLifestyle.setAssessedDate(observation.getIssued());
        patientNutritionLifestyle.setReferredDate(observation.getEffectiveDateTimeType().getValue());
        patientNutritionLifestyle.setLifestyleAssessment(observation.getValueStringType().getValue());
        patientNutritionLifestyle.setLifestyles(observation.getComponent().stream()
                .map(component -> component.getValueStringType().getValue()).collect(Collectors.toSet()));
        for (Reference reference : observation.getPerformer()) {
            if (reference.getReference().contains(ResourceType.Practitioner.toString())) {
                patientNutritionLifestyle.setAssessedBy(reference.getReferenceElement().getIdPart());
                patientNutritionLifestyle.setAssessedByDisplay(getUserFullNameById(patientNutritionLifestyle.getAssessedBy()));
            }
            if (reference.getReference().contains(ResourceType.RelatedPerson.toString())) {
                patientNutritionLifestyle.setMemberReference(reference.getReferenceElement().getIdPart());
            }
        }

        if (Objects.nonNull(observation.getNote()) && !observation.getNote().isEmpty()) {
            if (Objects.nonNull(observation.getNote().getLast())) {
                if (Observation.ObservationStatus.AMENDED.equals(observation.getStatus())
                        || Observation.ObservationStatus.FINAL.equals(observation.getStatus())) {
                    patientNutritionLifestyle.setAssessedBy(fhirUtils.getIdFromReference(observation.getNote()
                            .getLast()
                            .getAuthor()
                            .toString()));
                    patientNutritionLifestyle.setOtherNote(observation.getNote().getLast().getText());
                    if (Objects.nonNull(observation.getNote().getFirst()) && observation.getNote()
                            .size() > Constants.ONE) {
                        patientNutritionLifestyle.setReferredBy(fhirUtils.getIdFromReference(observation.getNote()
                                .getFirst()
                                .getAuthor()
                                .toString()));
                        patientNutritionLifestyle.setReferredByDisplay(getUserFullNameById(patientNutritionLifestyle.getReferredBy()));
                        patientNutritionLifestyle.setClinicianNote(observation.getNote().getFirst().getText());
                    }
                } else if (Observation.ObservationStatus.REGISTERED.equals(observation.getStatus())) {
                    patientNutritionLifestyle.setReferredBy(fhirUtils.getIdFromReference(observation.getNote()
                            .getLast()
                            .getAuthor()
                            .toString()));
                    patientNutritionLifestyle.setReferredByDisplay(getUserFullNameById(patientNutritionLifestyle.getReferredBy()));
                    patientNutritionLifestyle.setClinicianNote(observation.getNote().getLast().getText());
                }
            }
        }
        if (Observation.ObservationStatus.FINAL.equals(observation.getStatus())) {
            patientNutritionLifestyle.setViewed(true);
        }
        return patientNutritionLifestyle;
    }

    /**
     * <p>
     * Retrieves the full name of a user by their ID.
     * </p>
     *
     * @param userId the ID of the user
     * @return the full name of the user
     */
    private String getUserFullNameById(String userId) {
        Practitioner practitioner = userService.getUserById(userId);
        String userName = null;
        if (Objects.nonNull(practitioner)
                && Objects.nonNull(practitioner.getName())
                && Objects.nonNull(practitioner.getName().getFirst())) {
            userName = practitioner.getName().getFirst().getText();
        }
        return userName;
    }
}
