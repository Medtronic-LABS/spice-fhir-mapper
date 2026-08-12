package com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.prescription.service.PrescriptionRequestService;
import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Bundle.BundleEntryComponent;
import org.hl7.fhir.r4.model.Bundle.BundleType;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.MedicationStatement;

import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.StringType;
import org.hl7.fhir.r4.model.MedicationStatement.MedicationStatementStatus;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Observation.ObservationComponentComponent;
import org.hl7.fhir.r4.model.Patient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.RedRiskService;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ContinuousMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.CurrentMedicationDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.InitialMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LifestyleResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewMetaDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NCDMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NcdMedicalReviewResponse;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientObservationDetails;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientStatusDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.VitalSignsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientStatusConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.VitalSignsConverter;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service.NcdMedicalReviewEncounterResolver;
import com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service.NcdMedicalReviewService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import com.mdtlabs.coreplatform.fhirmapper.patienttreatmentplan.service.PatientTreatmentPlanService;
import com.mdtlabs.coreplatform.fhirmapper.patientvisit.service.PatientVisitService;

/**
 * <p>
 * This class is a service class to perform operation on iccm medical review
 * operations.
 * </p>
 *
 * @author Karthick M created on Sep 01, 2024
 */
@Service
public class NcdMedicalReviewServiceImpl implements NcdMedicalReviewService {

    private final FhirUtils fhirUtils;

    private final RestApiUtil restApiUtil;

    private final FhirAssessmentMapper fhirAssessmentMapper;

    private final RedRiskService redRiskService;

    private final PatientConverter patientConverter;

    private final CommonConverter commonConverter;

    private final PatientStatusConverter patientStatusConverter;

    private final PatientVisitService patientVisitService;

    private final VitalSignsConverter vitalSignsConverter;

    private final PatientTreatmentPlanService patientTreatmentPlanService;

    private final PatientService patientService;

    private final PrescriptionRequestService prescriptionRequestService;

    private final FhirMapper fhirMapper;

    private final NcdMedicalReviewEncounterResolver ncdMedicalReviewEncounterResolver;

    @Autowired
    public NcdMedicalReviewServiceImpl(FhirUtils fhirUtils, RestApiUtil restApiUtil, FhirAssessmentMapper fhirAssessmentMapper, RedRiskService redRiskService,
                                       PatientConverter patientConverter, CommonConverter commonConverter, PatientStatusConverter patientStatusConverter,
                                       PatientVisitService patientVisitService, VitalSignsConverter vitalSignsConverter,
                                       PatientTreatmentPlanService patientTreatmentPlanService, PatientService patientService,
                                       PrescriptionRequestService prescriptionRequestService, FhirMapper fhirMapper,
                                       NcdMedicalReviewEncounterResolver ncdMedicalReviewEncounterResolver) {
        this.fhirUtils = fhirUtils;
        this.restApiUtil = restApiUtil;
        this.fhirAssessmentMapper = fhirAssessmentMapper;
        this.redRiskService = redRiskService;
        this.patientConverter = patientConverter;
        this.commonConverter = commonConverter;
        this.patientStatusConverter = patientStatusConverter;
        this.patientVisitService = patientVisitService;
        this.vitalSignsConverter = vitalSignsConverter;
        this.patientTreatmentPlanService = patientTreatmentPlanService;
        this.patientService = patientService;
        this.prescriptionRequestService = prescriptionRequestService;
        this.fhirMapper = fhirMapper;
        this.ncdMedicalReviewEncounterResolver = ncdMedicalReviewEncounterResolver;
    }

    private static final String GET_PATIENT_BY_ID = "Patient?_id=%s";
    private static final String GET_PATIENT_BY_ID_WITH_RELATED_PERSON = "Patient?_id=%s&_include=Patient:link";
    private static final String GET_RELATED_PERSON_BY_ID_WITH_PATIENT = "RelatedPerson?_id=%s&_include=RelatedPerson:patient";
    private static final String GET_PATIENT_DIAGNOSIS = "Condition?identifier=%s|&subject=Patient/%s";
    public static final String PATIENT_STATUS_CONDITION_QUERY = "Condition?subject=Patient/%s&identifier=%s|%s";
    private static final String GET_PATIENT_ASSESSMENT = "Observation?identifier=%s|%s&performer=RelatedPerson/%s&_include=Observation:derived-from";
    private static final String GET_ENCOUNTER_DETAILS = "Encounter/%s/$everything?_count=9999999";
    private static final String GET_RELATED_PERSON = "RelatedPerson?_id=%s";
    private static final String GET_LIFESTYLE_DETAILS = "Observation?identifier=%s|%s&subject=Patient/%s";

    /**
     * {@inheritDoc}
     */
    public Map<String, String> createNcdMedicalReview(NCDMedicalReviewDTO request) {
        fhirUtils.initiateCodesMap();
        Bundle transactionBundle = new Bundle().setType(BundleType.TRANSACTION);
        Patient patient = null;
        RelatedPerson relatedPerson = null;
        Bundle bundle = restApiUtil.getBatchRequest(String.format(GET_RELATED_PERSON_BY_ID_WITH_PATIENT,
                request.getMemberReference()));
        if (!bundle.isEmpty()) {
            for (BundleEntryComponent entry : bundle.getEntry()) {
                if (entry.getResource() instanceof Patient) {
                    patient = (Patient) entry.getResource();
                }
                if (entry.getResource() instanceof RelatedPerson) {
                    relatedPerson = (RelatedPerson) entry.getResource();
                }
            }
        } else {
            throw new SpiceValidation(1000);
        }
        String visitId = request.getEncounterReference();
        populateVillageId(request, relatedPerson);
        if (Objects.isNull(request.getPatientReference()) && Objects.isNull(patient)) {
            patient = createPatient(request, patient, relatedPerson, transactionBundle);
        }
        addNcdEncounterToBundle(request, transactionBundle);
        addCvdRiskVitals(request, transactionBundle);
        if (!Objects.isNull(request.getInitialMedicalReview())) {
            createInitialEncounter(request, transactionBundle, patient, relatedPerson);
        } 
        if (!Objects.isNull(request.getContinuousMedicalReview())) {
            createContinuousMedicalReview(request, transactionBundle);
        }
        Encounter encounter = patientVisitService.updatePatientVisitStatus(visitId, false, true, false, request.getPatientReference());
        fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH, visitId),
                    StringUtil.concatString(Constants.FHIR_BASE_URL, visitId),
                    Bundle.HTTPVerb.PUT, encounter, transactionBundle, request.getProvenance());
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirUtils.getFhirBaseUrl(), restApiUtil.constructRequestEntity(transactionBundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, String> response = new HashMap<>();
        Map<String, List<String>> fhirResponse = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        response.put(Constants.KEY_ENCOUNTER_REFERENCE, !Objects.isNull(fhirResponse.get(String.valueOf(ResourceType.Encounter)))
        && !fhirResponse.get(String.valueOf(ResourceType.Encounter)).isEmpty()
        ? fhirResponse.get(String.valueOf(ResourceType.Encounter)).getFirst()
        : fhirUtils.getIdFromReference(request.getEncounterReference()));

        response.put(Constants.KEY_PATIENT_REFERENCE, !Objects.isNull(fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT)) &&
        !fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT).isEmpty() ?
        fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT).getFirst() :
        fhirUtils.getIdFromReference(request.getPatientReference()));
        return response;

    }

    private void populateVillageId(NCDMedicalReviewDTO request, RelatedPerson relatedPerson) {
        if (Objects.nonNull(relatedPerson) && Objects.nonNull(relatedPerson.getIdentifier())) {
            relatedPerson.getIdentifier().stream()
                .filter(id -> FhirIdentifierConstants.VILLAGE_SYSTEM_URL.equals(id.getSystem()))
                .findFirst()
                .ifPresent(id -> request.setVillageId(id.getValue()));
        }
    }

    /**
     * Persists optional CVD risk fields as standalone vital Observations on the
     * ncdmedicalreview Encounter (same shape as community NCD assessment vitals),
     * keeping them out of the BP Observation.
     *
     * @param request           NCD medical review request
     * @param transactionBundle FHIR transaction bundle
     */
    private void addCvdRiskVitals(NCDMedicalReviewDTO request, Bundle transactionBundle) {
        boolean hasLevel = StringUtils.isNotBlank(request.getCvdRiskLevel());
        boolean hasScore = Objects.nonNull(request.getCvdRiskScore()) && request.getCvdRiskScore() != 0;
        boolean hasDisplay = StringUtils.isNotBlank(request.getCvdRiskScoreDisplay());
        if (!hasLevel && !hasScore && !hasDisplay) {
            return;
        }
        EncounterDetailsDTO encounter = buildEncounterDetailsForVitals(request);
        String patientReference = request.getPatientReference();
        if (hasLevel) {
            fhirAssessmentMapper.createVitalObservation(transactionBundle, encounter, Constants.CVD_RISK_LEVEL,
                    request.getCvdRiskLevel(), patientReference);
        }
        if (hasScore) {
            fhirAssessmentMapper.createVitalObservation(transactionBundle, encounter, Constants.CVD_RISK_SCORE,
                    request.getCvdRiskScore(), patientReference);
        }
        if (hasDisplay) {
            fhirAssessmentMapper.createVitalObservation(transactionBundle, encounter,
                    FhirConstants.CVD_RISK_SCORE_DISPLAY, request.getCvdRiskScoreDisplay(), patientReference);
        }
    }

    /**
     * Builds the encounter context required by {@link FhirAssessmentMapper#createVitalObservation}.
     * Uses the ncdmedicalreview Encounter id resolved by {@link #addNcdEncounterToBundle}.
     *
     * @param request NCD medical review request
     * @return encounter details for vital Observation creation
     */
    private EncounterDetailsDTO buildEncounterDetailsForVitals(NCDMedicalReviewDTO request) {
        EncounterDetailsDTO encounter = new EncounterDetailsDTO();
        encounter.setId(fhirUtils.getIdFromReference(request.getEncounterReference()));
        encounter.setPatientReference(request.getPatientReference());
        encounter.setMemberId(request.getMemberReference());
        encounter.setProvenance(request.getProvenance());
        encounter.setType(Constants.MEDICAL_REVIEW);
        return encounter;
    }

    /**
     * Resolves the single shared {@code ncdmedicalreview} Encounter for this visit, reusing one already
     * created (by this or an earlier BP/glucose/lab-test/prescription call for the same visit) when
     * present, or creating it exactly as before otherwise.
     *
     * @param request
     * @param transactionBundle
     */
    private void addNcdEncounterToBundle(NCDMedicalReviewDTO request, Bundle transactionBundle) {
        String visitId = request.getEncounterReference();
        NcdMedicalReviewEncounterResolver.ResolvedEncounter resolvedEncounter = ncdMedicalReviewEncounterResolver.resolveOrBuild(
                visitId, request.getPatientReference(), request.getMemberReference(),
                request.getVillageId(), request.getProvenance());
        Encounter ncdEncounter = resolvedEncounter.encounter();
        boolean patientStatusApplied = applyStringExtension(ncdEncounter,
                FhirIdentifierConstants.NCD_PATIENT_STATUS_EXTENSION_URL, request.getPatientStatus());
        boolean complianceApplied = applyStringExtension(ncdEncounter,
                FhirIdentifierConstants.NCD_COMPLIANCE_EXTENSION_URL, request.getCompliance());
        boolean hasSymptomsApplied = applyStringExtension(ncdEncounter,
                FhirIdentifierConstants.NCD_HAS_SYMPTOMS_EXTENSION_URL,
                Objects.nonNull(request.getHasSymptoms()) ? String.valueOf(request.getHasSymptoms()) : null);
        if (!resolvedEncounter.isNew()) {
            request.setEncounterReference(ncdEncounter.getIdPart());
            // labTest/prescription sub-calls for this same visit can create this shared Encounter
            // before this finalize step ever runs, so it's frequently "existing" rather than "new"
            // here — PUT whenever one of these values was provided, so the latest call always wins.
            // Also PUT when period.start was advanced to a newer Last Visit Date (Tele Support).
            if (patientStatusApplied || complianceApplied || hasSymptomsApplied
                    || resolvedEncounter.needsUpdate()) {
                fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH, ncdEncounter.getIdPart()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, ncdEncounter.getIdPart()),
                        Bundle.HTTPVerb.PUT, ncdEncounter, transactionBundle, request.getProvenance());
            }
            return;
        }
        String ncdEncounterUuid = fhirUtils.getUniqueId();
        String ncdEncounterId = StringUtil.concatString(String.valueOf(ResourceType.Encounter),
                Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, ncdEncounterUuid);
        request.setEncounterReference(StringUtil.concatString(Constants.FHIR_BASE_URL, ncdEncounterUuid));
        fhirUtils.setBundle(ncdEncounterId, StringUtil.concatString(Constants.FHIR_BASE_URL, ncdEncounterUuid),
                Bundle.HTTPVerb.POST, ncdEncounter, transactionBundle, request.getProvenance());
        transactionBundle.getEntry().getLast().getRequest().setIfNoneExist(
                ncdMedicalReviewEncounterResolver.getConditionalCreateMatchUrl(visitId));
    }

    /**
     * Stamps/refreshes a single-value string extension (e.g. patientStatus, compliance, hasSymptoms)
     * on the ncdmedicalreview Encounter, so the latest value from any /medical-review/create call for
     * this visit always wins.
     *
     * @return true if value was present and the extension was applied, false otherwise
     */
    private boolean applyStringExtension(Encounter encounter, String extensionUrl, String value) {
        if (Objects.isNull(value) || value.isBlank()) {
            return false;
        }
        encounter.getExtension().removeIf(ext -> extensionUrl.equals(ext.getUrl()));
        Extension extension = new Extension();
        extension.setUrl(extensionUrl);
        extension.setValue(new StringType(value));
        encounter.addExtension(extension);
        return true;
    }

    /**
     * <p>
     * Updates the status of the patient and related person to "MEDICAL_REVIEWED" if their current status is "SCREENED" or "ASSESSED".
     * </p>
     *
     * @param patient The Patient object whose status needs to be updated.
     * @param relatedPerson The RelatedPerson object whose status needs to be updated.
     * @param transactionBundle The Bundle object to which the updated resources will be added.
     * @param provenance The ProvenanceDTO object containing provenance information for the transaction.
     */
    private void updatePatientStatus(Patient patient, RelatedPerson relatedPerson, Bundle transactionBundle, ProvenanceDTO provenance) {
        if (Objects.nonNull(patient)) {
            patient.getIdentifier().forEach(identifier -> {
                if (FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem()) && (FhirConstants.SCREENED.equals(
                        identifier.getValue())) || FhirConstants.ASSESSED.equals(identifier.getValue())) {
                    identifier.setValue(FhirConstants.MEDICAL_REVIEWED);
                }
            });
        }
        if (Objects.nonNull(relatedPerson)) {
            relatedPerson.getIdentifier().forEach(identifier -> {
                if (FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem()) && (FhirConstants.SCREENED.equals(
                        identifier.getValue())) || FhirConstants.ASSESSED.equals(identifier.getValue())) {
                    identifier.setValue(FhirConstants.MEDICAL_REVIEWED);
                }
            });
        }
        if (Objects.nonNull(patient) && Objects.nonNull(patient.getId())) {
            String id = fhirUtils.getIdFromHistoryUrl(patient.getId());
            fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, id),
            StringUtil.concatString(Constants.FHIR_BASE_URL, id),
            Bundle.HTTPVerb.PUT, patient, transactionBundle, provenance);
        }
        fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, relatedPerson.getIdPart()),
                            Constants.EMPTY_SPACE,
                            Bundle.HTTPVerb.PUT, relatedPerson, transactionBundle, provenance);

    }

    /**
     * Creates initial encounter.
     * 
     * @param request
     * @param transactionBundle
     * @param patient
     */
    public void createInitialEncounter(NCDMedicalReviewDTO request, Bundle transactionBundle, Patient patient, RelatedPerson relatedPerson) {
        List<Condition> exisitingPatientDiagnosis = getPatientDiagnosis(request.getPatientReference());
        if (!Objects.isNull(request.getInitialMedicalReview().getDiagnosis())){
            request.getInitialMedicalReview().getDiagnosis().setProvenance(request.getProvenance());
            request.getInitialMedicalReview().getDiagnosis().setPatientReference(request.getPatientReference());
            request.getInitialMedicalReview().getDiagnosis().setEncounterReference(request.getEncounterReference());
            createPatientDiagnosis(exisitingPatientDiagnosis, request.getInitialMedicalReview().getDiagnosis() , transactionBundle);
        }
        createInitialMedicalReview(request, transactionBundle, patient, relatedPerson);
    }

    /**
     * Creates initial medical review.
     * 
     * @param request
     * @param bundle
     */
    private void createInitialMedicalReview(NCDMedicalReviewDTO request, Bundle bundle, Patient patient, RelatedPerson relatedPerson) {
        InitialMedicalReviewDTO initialMedicalReview = request.getInitialMedicalReview();
        createCurrentMedication(initialMedicalReview.getCurrentMedications(), request, bundle);
        createComorbidity(initialMedicalReview.getComorbidities(), request, bundle);
        createComplications(initialMedicalReview.getComplications(), request, bundle);
        createLifestyle(initialMedicalReview.getLifestyle(), request, bundle);
        updatePatientStatus(patient, relatedPerson, bundle, request.getProvenance());
    }

    /**
     * Creates continuous medical review.
     * 
     * @param request medical review request.
     * @param bundle transcation bundle.
     */
    private void createContinuousMedicalReview(NCDMedicalReviewDTO request, Bundle bundle) {
        ContinuousMedicalReviewDTO continuousMedicalReview = request.getContinuousMedicalReview();
        createComorbidity(continuousMedicalReview.getComorbidities(), request, bundle);
        createComplications(continuousMedicalReview.getComplications(), request, bundle);
        createPhysicalExaminations(continuousMedicalReview.getPhysicalExams(), continuousMedicalReview.getPhysicalExamComments(), request, bundle);
        createComplaints(continuousMedicalReview.getComplaints(), continuousMedicalReview.getComplaintComments(), request, bundle);
        createClinicalNotes(continuousMedicalReview.getClinicalNote(), request, bundle);

    }

    /**
     * Creates condition.
     * @param conditionName
     * @param identifierValue
     * @param request
     * @param bundle
     */
    private Condition createCondition(String conditionName, String identifierValue, NCDMedicalReviewDTO request,
                Bundle bundle) {
        Condition condition = new Condition();
        condition.addIdentifier().setSystem(FhirIdentifierConstants.CONDITION_TYPE_SYSTEM_URL).setValue(identifierValue);
        condition.setCode(fhirUtils.createCodeableConcept(conditionName));
        CodeableConcept codeableConcept = new CodeableConcept();
        Coding coding = new Coding(Constants.CONDITION_CLINCAL_STATUS_SYSTEM, Constants.CLINCAL_STATUS_CODE_ACTIVE, Constants.CLINCAL_STATUS_DISPLAY_ACTIVE);
        codeableConcept.setCoding(List.of(coding));
        condition.setClinicalStatus(codeableConcept);
        condition.setRecordedDate(new Date());
        condition.setSubject(fhirUtils.getReferenceUrl(ResourceType.Patient, request.getPatientReference()));
        condition.setEncounter(fhirUtils.getReferenceUrl(ResourceType.Encounter, request.getEncounterReference()));
        condition.setAsserter(fhirUtils.getReferenceUrl(ResourceType.RelatedPerson, request.getMemberReference()));
        String uuid = fhirUtils.getUniqueId();
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        String url = StringUtil.concatString(String.valueOf(ResourceType.Condition), Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, condition, bundle, request.getProvenance());
        return condition;   
    }

    /**
     * Creates medication statement.
     * 
     * @param medicationName
     * @param identifierValue
     * @param request
     * @param bundle
     * @return MedicationStatement
     */
    private MedicationStatement createMedicationStatement(String medicationName, String identifierValue, NCDMedicalReviewDTO request, Bundle bundle) {
        MedicationStatement medicationStatement = new MedicationStatement();
        medicationStatement.addIdentifier().setSystem(FhirIdentifierConstants.MEDICATION_STATEMENT_TYPE_SYSTEM_URL).setValue(identifierValue);
        medicationStatement.setMedication(fhirUtils.createCodeableConcept(medicationName));
        medicationStatement.setSubject(fhirUtils.getReferenceUrl(ResourceType.Patient, request.getPatientReference()));
        medicationStatement.setInformationSource(fhirUtils.getReferenceUrl(ResourceType.RelatedPerson, request.getMemberReference()));
        medicationStatement.setStatus(MedicationStatementStatus.ACTIVE);
        medicationStatement.setContext(fhirUtils.getReferenceUrl(ResourceType.Encounter, request.getEncounterReference()));
        String uuid = fhirUtils.getUniqueId();
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        String url = StringUtil.concatString(String.valueOf(ResourceType.MedicationStatement), Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, medicationStatement, bundle, request.getProvenance());

        return medicationStatement;  
    }

    /**
     * Creates observation for medical reviews.
     * 
     * @param observationName
     * @param request
     * @return Observation
     */
    private Observation createObservation(String observationName, NCDMedicalReviewDTO request) {
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(observationName);
        observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
        observation.setEncounter(fhirUtils.getReferenceUrl(ResourceType.Encounter, request.getEncounterReference()));
        observation.getEffectiveDateTimeType().setValue(new Date());
        observation.setSubject(fhirUtils.getReferenceUrl(ResourceType.Patient, request.getPatientReference()));
        observation.addPerformer(fhirUtils.getReferenceUrl(ResourceType.RelatedPerson, request.getMemberReference()));
        observation.setCode(fhirUtils.setCodes(observationName));
        return observation;
    }

    /**
     * Adds observation to bundle.
     * 
     * @param observation
     * @param bundle
     * @param provenance
     * @return String 
     */
    private String addObservationToBundle(Observation observation, Bundle bundle, ProvenanceDTO provenance) {
        String uuid = fhirUtils.getUniqueId();
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        String url = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle, provenance);
        return fullUrl;
    }

    /**
     * Creates currend medication.
     * 
     * @param currentMedication
     * @param request
     * @param bundle
     */
    private void createCurrentMedication(CurrentMedicationDetailsDTO currentMedication, NCDMedicalReviewDTO request, Bundle bundle)  {
        if (!Objects.isNull(currentMedication)
                && (!Objects.isNull(currentMedication.getMedications()))
                && !currentMedication.getMedications().isEmpty()) {

            Observation observation = createObservation(Constants.OBSERVATION_CURRENT_MEDICATION, request);

            CurrentMedicationDetailsDTO currentMedicationDetails = request.getInitialMedicalReview().getCurrentMedications();
            List<ObservationComponentComponent> componentComponents = new ArrayList<>();
            fhirAssessmentMapper.createObservationComponent(currentMedicationDetails.isAdheringCurrentMed(),
                    MetaCodeConstants.IS_ADHERING_CURRENT_MEDICATION, componentComponents);
            fhirAssessmentMapper.createObservationComponent(currentMedicationDetails.isDrugAllergies(),
                    MetaCodeConstants.IS_DRUG_ALLERGIES, componentComponents);
            fhirAssessmentMapper.createObservationComponent(currentMedicationDetails.getAdheringMedComment(),
                    MetaCodeConstants.ADHERING_MEDICATION_COMMENT, componentComponents);
            fhirAssessmentMapper.createObservationComponent(currentMedicationDetails.getAllergiesComment(), MetaCodeConstants.ALLERGIES_COMMENT,
                    componentComponents);
            observation.setComponent(componentComponents);
            String observationUrl =  addObservationToBundle(observation, bundle, request.getProvenance());
            currentMedicationDetails.getMedications().stream().forEach(medication -> {
                MedicationStatement medicationStatement = createMedicationStatement(medication.getValue(), MetaCodeConstants.CURRUNT_MEDICATION, request, bundle);
                medicationStatement.addIdentifier().setSystem(FhirIdentifierConstants.META_CURRENT_MEDICATION_ID).setValue(medication.getId().toString());
                medicationStatement.addReasonReference(fhirUtils.getReferenceUrl(ResourceType.Observation, observationUrl));
            });
        }
    
    }

    /**
     * Creates patient lifestyle.
     * 
     * @param lifestyles
     * @param request
     * @param bundle
     */
    private void createLifestyle(Set<MedicalReviewMetaDTO> lifestyles, NCDMedicalReviewDTO request, Bundle bundle) {
        if (!Objects.isNull(lifestyles) && !lifestyles.isEmpty()) {
            Observation observation = createObservation(Constants.OBSERVATION_LIFESTYLE, request);
            List<ObservationComponentComponent> componentComponents = new ArrayList<>();
            for (MedicalReviewMetaDTO lifestyle : lifestyles) {
                fhirAssessmentMapper.createObservationComponent(lifestyle.getAnswer().getName(), 
                    lifestyle.getValue(),  componentComponents);
                if (!StringUtils.isEmpty(lifestyle.getComments())) {
                    observation.addNote(new Annotation().setText(lifestyle.getComments()).setAuthor(new StringType(lifestyle.getValue())));
                }
            }
            observation.setComponent(componentComponents);
            String uuid = fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            String url = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle, request.getProvenance());
        }
    }

    /**
     * Creates patient comorbidity.
     * 
     * @param comorbidities
     * @param request
     * @param bundle
     */
    private void createComorbidity(Set<MedicalReviewMetaDTO> comorbidities, NCDMedicalReviewDTO request, Bundle bundle) {
        if (!Objects.isNull(comorbidities)
                && !comorbidities.isEmpty()) {
                comorbidities.stream().forEach(comobidity -> {
                    Condition condition = createCondition(comobidity.getValue(), MetaCodeConstants.COMORBIDITIES, request, bundle);
                    condition.addIdentifier().setSystem(FhirIdentifierConstants.META_COMORBIDITY_ID).setValue(comobidity.getId().toString());
            }); 
        }
    }

    /**
     * Creates patient complications.
     * 
     * @param complications
     * @param request
     * @param bundle
     */
    private void createComplications(Set<MedicalReviewMetaDTO> complications, NCDMedicalReviewDTO request, Bundle bundle) {
        if (!Objects.isNull(complications)
                && !complications.isEmpty()) {
            complications.stream().forEach(complication -> {
                Condition condition = createCondition(complication.getValue(), MetaCodeConstants.COMPLICATIONS, request, bundle);
                condition.addIdentifier().setSystem(FhirIdentifierConstants.META_COMPLICATION_ID).setValue(complication.getId().toString());

            });
        }
    }

    /**
     * Creats patient complaints.
     * 
     * @param complaints
     * @param notes
     * @param request
     * @param bundle
     */
    private void createComplaints(Set<MedicalReviewMetaDTO> complaints, String notes, NCDMedicalReviewDTO request, Bundle bundle) {
        if ((!Objects.isNull(complaints) && !complaints.isEmpty()) || !StringUtil.isBlank(notes)) {
            Observation observation = createObservation(Constants.OBSERVATION_COMPLAINTS, request);

            if (!Objects.isNull(complaints) && !complaints.isEmpty()) {
                List<ObservationComponentComponent> componentComponents = new ArrayList<>();
                for (MedicalReviewMetaDTO complaint : complaints) {
                    fhirAssessmentMapper.createObservationComponent(complaint.getValue(),
                            componentComponents);
                    observation.setComponent(componentComponents);
                }
            }
            observation.setNote(List.of(new Annotation().setText(notes)));
            addObservationToBundle(observation, bundle, request.getProvenance());
        }
    }

    /**
     * Creates patient physical examinations.
     * 
     * @param physicalExaminations
     * @param notes
     * @param request
     * @param bundle
     */
    private void createPhysicalExaminations(Set<MedicalReviewMetaDTO> physicalExaminations, String notes, NCDMedicalReviewDTO request, Bundle bundle) {
        if ((!Objects.isNull(physicalExaminations)
                && !physicalExaminations.isEmpty()) || !StringUtil.isBlank(notes)) {
            Observation observation = createObservation(Constants.OBSERVATION_PHYSICAL_EXAMINATION, request);

            if (!Objects.isNull(physicalExaminations) && !physicalExaminations.isEmpty()) {
                List<ObservationComponentComponent> componentComponents = new ArrayList<>();
                for (MedicalReviewMetaDTO physicalExamination : physicalExaminations) {
                    fhirAssessmentMapper.createObservationComponent(physicalExamination.getValue(),
                            componentComponents);
                }
                observation.setComponent(componentComponents);
            }
            observation.setNote(List.of(new Annotation().setText(notes)));
            addObservationToBundle(observation, bundle, request.getProvenance());
        }
    }

     /**
     * Creates notes mapping.
     *
     * @param title Notes Title
     * @param notes Notes Value
     * @return Observation
     */
    public void createClinicalNotes(String clinicalNotes, NCDMedicalReviewDTO request, Bundle bundle) {
        Observation observation = createObservation(Constants.OBSERVATION_CLINICAL_NOTES, request);
        CodeableConcept codeableConcept = new CodeableConcept();
        codeableConcept.setText(clinicalNotes);
        observation.setValue(codeableConcept);
        addObservationToBundle(observation, bundle, request.getProvenance());
    }


    /**
     * Gets patient assessment details.
     * 
     * @param memberReference
     * @return PatientObservationDetails
     */
    private PatientObservationDetails getPatientAssessmentDetails(String memberReference, Patient patient) {
        Bundle patientObservationBundle = restApiUtil.getBatchRequest(String.format(GET_PATIENT_ASSESSMENT,
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL, Constants.OBSERVATION_VITAL_SIGNS, memberReference));
        PatientObservationDetails patientObservationDetails = new PatientObservationDetails();
        if (!patientObservationBundle.getEntry().isEmpty()) {
            for (BundleEntryComponent entryComponent : patientObservationBundle.getEntry()) {
                if (entryComponent.getResource() instanceof Observation) {
                    Observation observation = (Observation) entryComponent.getResource();
                    if (MetaCodeConstants.OBSERVATION_BP_LOG.equals(observation.getCode().getText())) {
                        observation.getComponent().stream().forEach(component -> {
                            if (MetaCodeConstants.AVERAGE_DIASTOLIC_BLOOD_PRESSURE.equals(component.getCode().getText())) {
                                patientObservationDetails.setAvgDiastolic(component.getValueQuantity().getValue().doubleValue());
                            } else if (MetaCodeConstants.AVERAGE_SYSTOLIC_BLOOD_PRESSURE.equals(component.getCode().getText())) {
                                patientObservationDetails.setAvgSystolic(component.getValueQuantity().getValue().doubleValue());
                            }
                        });
                    } else if (MetaCodeConstants.HEIGHT_KEY.equals(observation.getCode().getText())) {
                        patientObservationDetails.setHeight(observation.getValueQuantity().getValue().doubleValue());
                    } else if (MetaCodeConstants.WEIGHT_KEY.equals(observation.getCode().getText())) {
                        patientObservationDetails.setWeight(observation.getValueQuantity().getValue().doubleValue());
                    } else if (MetaCodeConstants.BMI_KEY.equals(observation.getCode().getText())) {
                        patientObservationDetails.setBmi(observation.getValueQuantity().getValue().doubleValue());
                    } else if (MetaCodeConstants.BLOOD_GLUCOSE_KEY.equals(observation.getCode().getText())) {
                        if (Objects.nonNull(observation.getValueQuantity())
                                && Objects.nonNull(observation.getValueQuantity().getValue())) {
                            patientObservationDetails.setGlucoseValue(observation.getValueQuantity().getValue().doubleValue());
                            patientObservationDetails.setGlucoseType(observation.getCode().getCodingFirstRep().getDisplay());
                        }
                    } 
                }

            }
        }
        patientObservationDetails.setGender(patient.getGenderElement().toString());
        return patientObservationDetails;
    }

    /**
     * Gets NCD medical review summary.
     * 
     * @param request
     * @return NcdMedicalReviewResponse
     */
    public NcdMedicalReviewResponse ncdMedicalReviewSummary(MedicalReviewRequestDTO request) {
        fhirUtils.initiateCodesMap();
        Bundle bundle = restApiUtil.getBatchRequest(String.format(GET_ENCOUNTER_DETAILS, request.getEncounterReference()));

        NcdMedicalReviewResponse response = new NcdMedicalReviewResponse();
        if (!bundle.getEntry().isEmpty()) {
            bundle.getEntry().forEach(resource -> {
                if (resource.getResource() instanceof Observation) {
                    Observation observation = (Observation) resource.getResource();

                    if (Constants.OBSERVATION_PHYSICAL_EXAMINATION.equals(observation.getCode().getText())) {
                        response.getPhysicalExams().addAll(getComponentValuesFromObservation(observation));
                        response.setPhysicalExamComments(observation.getNote().isEmpty() ? null : observation.getNote().getFirst().getText());
                    } else if (Constants.OBSERVATION_COMPLAINTS.equals(observation.getCode().getText())) {
                        response.getComplaints().addAll(getComponentValuesFromObservation(observation));
                        response.setCompliantComments(observation.getNote().isEmpty() ? null : observation.getNote().getFirst().getText());
                    } else if (Constants.OBSERVATION_CLINICAL_NOTES.equals(observation.getCode().getText())) {
                        response.setClinicalNote(observation.getValueCodeableConcept().getText());
                    }
                }
                if (resource.getResource() instanceof Condition) {
                    Condition condition = (Condition) resource.getResource();
                    if (condition.getIdentifier().stream().anyMatch(id -> MetaCodeConstants.COMORBIDITIES.equals(id.getValue()))) {
                        response.getComorbities().add(fhirUtils.getText(condition.getCode().getText()));
                    } else if (condition.getIdentifier().stream().anyMatch(id -> MetaCodeConstants.COMPLICATIONS.equals(id.getValue()))) {
                        response.getComplications().add(fhirUtils.getText(condition.getCode().getText()));
                    }
                }
                if (resource.getResource() instanceof Patient) {
                    Patient patient = (Patient) resource.getResource();
                    if (Objects.nonNull(patient.getIdentifier())) {
                        patient.getIdentifier().forEach(identifier -> {
                            if (identifier.getSystem().equals(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)) {
                                request.setVillageId(identifier.getValue());
                            }
                        });
                    }
                    if (resource.getResource() instanceof RelatedPerson) {
                        RelatedPerson relatedPerson = (RelatedPerson) resource.getResource();
                        if (Objects.isNull(request.getVillageId()) && Objects.nonNull(relatedPerson.getIdentifier())) {
                            relatedPerson.getIdentifier().forEach(identifier -> {
                                if (identifier.getSystem().equals(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)) {
                                    request.setVillageId(identifier.getValue());
                                }
                            });
                        }
                    }
                }

            });
        }
        getMedicalReviewDetailsByVisit(response, request.getPatientVisitId());
        response.setConfirmDiagnosis(patientService.getPatientDiagnosisDetails(new RequestDTO(request.getPatientReference(), request.getDiagnosisType()), Boolean.FALSE));
        return response;
    }

    /**
     * Get Signs from Observation
     *
     * @param observation Observation Object
     * @return List of signs
     */
    private List<String> getComponentValuesFromObservation(Observation observation) {
        return observation.getComponent()
                .stream()
                .map(component -> Objects.isNull(fhirUtils.getText(component.getCode().getText())) ?  component.getCode().getText() : fhirUtils.getText(component.getCode().getText()))
                .collect(Collectors.toList());
    }

    /**
     * <p>
     * Creates a new Patient resource from a RelatedPerson resource and updates the patient status.
     * </p>
     *
     * @param request The NCDMedicalReviewDTO object containing the request details.
     * @param patient The Patient object to be created or updated.
     * @param relatedPerson The RelatedPerson object from which the Patient is created.
     * @param transactionBundle The Bundle object to which the created Patient resource will be added.
     * @return The created Patient object.
     */
    private Patient createPatient(NCDMedicalReviewDTO request, Patient patient,
                                  RelatedPerson relatedPerson, Bundle transactionBundle) {
        patient = patientConverter.createPatientFromRelatedPerson(relatedPerson);
        String uuid = fhirUtils.getUniqueId();
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        String url = StringUtil.concatString(String.valueOf(ResourceType.Patient),
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                uuid);
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, patient, transactionBundle, request.getProvenance());
        request.setPatientReference(fullUrl);
        return patient;
    }

    /**
     * <p>
     * Creates patient red risk observation based on given risk level
     * </p>
     * 
     * @param riskLevel   The patient red risk level
     * @param request     The NCDMedicalReviewDTO entity
     * @param bundle      Fhir bundle entity
     */
    private void createRedRiskObservation(String riskLevel, NCDMedicalReviewDTO request, Bundle bundle) {
        Observation riskObservation = commonConverter.createRiskLevelObservation(riskLevel,
                null, request.getMemberReference());

        if (Objects.nonNull(request.getPatientReference())) {
            riskObservation.setSubject(fhirUtils.getReferenceUrl(ResourceType.Patient,
                    request.getPatientReference()));
        }
        if (Objects.nonNull(request.getEncounterReference())) {
            riskObservation.setEncounter(fhirUtils.getReferenceUrl(ResourceType.Encounter,
                    request.getEncounterReference()));
        }
        commonConverter.setObservationDetailsInBundle(bundle, riskObservation,
                FhirConstants.RED_RISK_OBSERVATION_IDENTIFIER_URL, request.getProvenance());
        Observation vitalSignsObservation =
                createVitalSignsObservation(bundle, request.getMemberReference(), riskObservation);
        if (Objects.nonNull(vitalSignsObservation)
                && Objects.nonNull(request.getPatientReference())) {
            vitalSignsObservation.setSubject(fhirUtils.getReferenceUrl(ResourceType.Patient,
                    request.getPatientReference()));
        }
        commonConverter.setObservationDetailsInBundle(bundle, vitalSignsObservation,
                FhirConstants.VITAL_SIGNS_IDENTIFIER_URL, request.getProvenance());
    }

    /**
     * <p>
     * Create patient vital signs observation based on given red risk details
     * </p>
     *
     * @param bundle                      The FHIR bundle entity
     * @param memberReference             The FHIR RelatedPerson reference
     * @param redRiskObservation          The Observation entity
     * @return Converted FHIR Observation entity.
     */
    private Observation createVitalSignsObservation(Bundle bundle, String memberReference,
                                                    Observation redRiskObservation) {
        VitalSignsDTO vitalSignsDTO = new VitalSignsDTO();
        vitalSignsDTO.setRelatedPersonId(memberReference);
        vitalSignsDTO.setRedRiskObservation(redRiskObservation);
        Observation observation = vitalSignsConverter
                .createOrUpdateVitalSigns(vitalSignsDTO, bundle);
        commonConverter.setObservationText(observation, FhirConstants.VITAL_SIGNS);
        return observation;
    }

    /**
     * 
     * @param patientReference
     * @return
     */
    private List<Condition> getPatientDiagnosis(String patientReference) {
        List<Condition> conditions = new ArrayList<>();
        String url = String.format(GET_PATIENT_DIAGNOSIS, FhirIdentifierConstants.PATIENT_STATUS_DIAGNOSIS_SYSTEM_URL, patientReference);
        Bundle resultBundle  = restApiUtil.getBatchRequest(url);
        if (!resultBundle.isEmpty()) {
            conditions = resultBundle.getEntry().stream().map(entry -> (Condition) entry.getResource()).toList();
        }
        return conditions;
    }

    private void createPatientDiagnosis(List<Condition> conditions, PatientStatusDTO patientStatusDTO, Bundle bundle) {
        List<Condition> transcationCondition = new ArrayList<>();
        if (!Objects.isNull(conditions) && !conditions.isEmpty()) {
            conditions.stream().forEach(condition -> {
                if (condition.getIdentifier().stream().anyMatch(identifer -> Constants.HYPERTENSION.equals(identifer.getValue()))) {
                    Condition hypertensionCondition = patientStatusConverter.createHypertensionStatus(patientStatusDTO, condition);
                    transcationCondition.add(hypertensionCondition);
                } else if (condition.getIdentifier().stream().anyMatch(identifer -> Constants.DIABETES.equals(identifer.getValue()))) {

                    Condition diabetesCondition = patientStatusConverter.createDiabetesStatus(patientStatusDTO, condition);
                    transcationCondition.add(diabetesCondition);
                }
            });         
        } else {
            Condition condition =  patientStatusConverter.createHypertensionStatus(patientStatusDTO, null);
            condition.setSubject(fhirUtils.getReferenceUrl(ResourceType.Patient, patientStatusDTO.getPatientReference()));
            condition.setEncounter(fhirUtils.getReferenceUrl(ResourceType.Encounter, patientStatusDTO.getEncounterReference()));
            transcationCondition.add(condition);
            condition = patientStatusConverter.createDiabetesStatus(patientStatusDTO, null);
            condition.setSubject(fhirUtils.getReferenceUrl(ResourceType.Patient, patientStatusDTO.getPatientReference()));
            condition.setEncounter(fhirUtils.getReferenceUrl(ResourceType.Encounter, patientStatusDTO.getEncounterReference()));
            transcationCondition.add(condition);
        }
        if (!transcationCondition.isEmpty()) {
            transcationCondition.stream().forEach(condition -> {
                if (Objects.nonNull(condition.getId())) {
                    String id = fhirUtils.getIdFromHistoryUrl(condition.getId());
                    fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Condition), Constants.FORWARD_SLASH, id),
                    StringUtil.concatString(Constants.FHIR_BASE_URL, id),
                    Bundle.HTTPVerb.PUT, condition, bundle, patientStatusDTO.getProvenance());
                } else {
                    String uuid = fhirUtils.getUniqueId();
                    String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
                    String url = StringUtil.concatString(String.valueOf(ResourceType.Condition), Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
                    fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, condition, bundle, patientStatusDTO.getProvenance());      
                }
            });
        }
    }

    /**
     * {@inheritDoc}
     */
    public void addOrUpdateNextVisitDate(NCDMedicalReviewDTO ncdMedicalReviewDTO) {
        if (Objects.isNull(ncdMedicalReviewDTO.getNextMedicalReviewDate())) {
            throw new DataNotFoundException(2005);
        } else if (Objects.isNull(ncdMedicalReviewDTO.getMemberReference())) {
            throw new DataNotFoundException(2004);
        }
        patientTreatmentPlanService.createOrUpdateAppointment(
                Constants.FREQUENCY_MEDICAL_REVIEW,
                ncdMedicalReviewDTO.getNextMedicalReviewDate(),
                ncdMedicalReviewDTO.getMemberReference(),
                ncdMedicalReviewDTO.getPatientReference(),
                null,
                ncdMedicalReviewDTO.getProvenance(), Boolean.FALSE);

    }

    /**
     * {@inheritDoc}
     */
    public List<String> getEncounterIdsByVisit(String encounterId) {
        List<String> encounterIds = new ArrayList<>();
        Bundle bundleEncounters = restApiUtil.getBatchRequest(String.format(Constants.GET_ENCOUNTER_BY_PART_OF, encounterId));
        if (!bundleEncounters.getEntry().isEmpty()) {
            bundleEncounters.getEntry().forEach(resource -> {
                if (resource.getResource() instanceof Encounter) {
                    Encounter partOfEncounter = (Encounter) resource.getResource();
                    encounterIds.add(partOfEncounter.getIdPart());
                }
            });
        }
        return encounterIds;
    }

    /**
     * This function processes a batch request for medical review
     * history data, extracting observations, prescriptions, and investigations from the resources
     * obtained.
     *
     * @param response     It is used to store the medical review history
     *                     response data, including prescriptions and investigations related to the provided encounter IDs.
     * @param encounterId The encounterId are used to retrieve medical review history information
     *                     related to those specific encounters.
     */
    private void getMedicalReviewDetailsByVisit(NcdMedicalReviewResponse response, String encounterId) {
        if (!encounterId.isEmpty()) {
            Bundle batchRequest = restApiUtil.getBatchRequest(String.format(Constants.REV_INCLUDE_ENCOUNTER_IDS, encounterId,
                    Constants.OBSERVATION, Constants.FHIR_RESOURCE_MEDICATION_REQUEST, Constants.FHIR_RESOURCE_DIAGNOSTIC_REPORT));

            if (!batchRequest.getEntry().isEmpty()) {
                batchRequest.getEntry().forEach(resource -> {

                    if (resource.getResource() instanceof MedicationRequest) {
                        MedicationRequest medicationRequest = (MedicationRequest) resource.getResource();
                        if (!medicationRequest.getStatus().getDisplay().
                                equals(MedicationRequest.MedicationRequestStatus.CANCELLED.getDisplay())
                            && medicationRequest.hasMedicationCodeableConcept()) {
                            PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(medicationRequest);
                            prescriptionDTO.setPrescriptionId(medicationRequest.getIdPart());
                            response.getPrescriptions().add(prescriptionDTO);
                        }
                    }
                    if (!response.getPrescriptions().isEmpty()) {
                        prescriptionRequestService.setMedicationDetails(response.getPrescriptions());
                    }

                    if (resource.getResource() instanceof DiagnosticReport) {
                        DiagnosticReport diagnosticReport = (DiagnosticReport) resource.getResource();
                        if (diagnosticReport.hasStatus() && !Objects.equals(DiagnosticReport.DiagnosticReportStatus.CANCELLED, diagnosticReport.getStatus())) {
                            response.getInvestigations().add(diagnosticReport.getCode().getText());
                        }
                    }
                });
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    public List<LifestyleResponseDTO> getPatientLifestyle(RequestDTO requestDTO) {
        if (Objects.isNull(requestDTO.getPatientReference())) {
            throw new SpiceValidation();
        }
        Bundle resultBundle = restApiUtil.getBatchRequest(String.format(GET_LIFESTYLE_DETAILS,
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL, Constants.OBSERVATION_LIFESTYLE, requestDTO.getPatientReference()));
        List<LifestyleResponseDTO> lifestyleResponses = new ArrayList<>();
        Map<String, String> valueComments = new HashMap<>();

        if (!resultBundle.getEntry().isEmpty()) {
            Observation observation = (Observation) resultBundle.getEntry().getFirst().getResource();
            observation.getComponent().forEach(component -> {
                
                LifestyleResponseDTO lifestyleResponse = new LifestyleResponseDTO();
                lifestyleResponse.setValue(component.getCode().getText());
                lifestyleResponse.setLifestyle(fhirUtils.getText(component.getCode().getText()));
                lifestyleResponse.setLifestyleAnswer(component.getValueCodeableConcept().getText());
                lifestyleResponses.add(lifestyleResponse);
                
            });

            if (!observation.getNote().isEmpty()) {
                observation.getNote().stream().forEach(note -> valueComments.put(note.getAuthorStringType().getValue(), note.getText()));
            }
            
            lifestyleResponses.forEach(lifestyleResponse -> lifestyleResponse.setComments(valueComments.get(lifestyleResponse.getValue())));

        }
        return lifestyleResponses;
    }
}

