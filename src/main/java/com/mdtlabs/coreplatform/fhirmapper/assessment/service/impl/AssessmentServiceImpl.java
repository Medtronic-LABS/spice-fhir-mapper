package com.mdtlabs.coreplatform.fhirmapper.assessment.service.impl;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CarePlan;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.MedicationDispense;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Observation.ObservationComponentComponent;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.QuestionnaireResponse;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.StringType;
import org.hl7.fhir.r4.model.codesystems.LocationPhysicalType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.ServicesException;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.CqlApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.SpiceServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AncDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AncSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalHistoryPhysicalExaminationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentTreatmentPlanDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BiometricDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.CBSDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FamilyPlanningDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FeverDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GlucoseLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ICCMDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MentalHealthDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MentalHealthObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NCDDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.OtherServicesDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.OtherSymptomsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncChildDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncMotherDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncNeonatalDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyOutcomeDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsAndHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PwProfileDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.TreatmentPlanDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.TreatmentPlanFrequencyDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.TreatmentPlanResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.VitalSignsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.converter.BloodGlucoseConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.BloodPressureConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.ComplianceConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.EncounterConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PregnancyConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.QuestionnaireResponseConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.SpiceConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.SymptomConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.VitalSignsConverter;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.household.service.HouseholdService;
import com.mdtlabs.coreplatform.fhirmapper.mentalhealth.service.MentalHealthService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import com.mdtlabs.coreplatform.fhirmapper.patienttreatmentplan.service.PatientTreatmentPlanService;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.CommonUtils;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.MedicalReviewPregnancyANCService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.TbMedicalReviewService;
import com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service.NcdMedicalReviewEncounterResolver;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SymptomsLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EyeCareDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EyeCareSectionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.CataractDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.CataractDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ChildImmunizationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ChildVaccinationDTO;
import com.mdtlabs.coreplatform.fhirmapper.immunisation.service.ImmunisationService;

/**
 * <p>
 * This class is a service class to perform operation on Assessment
 * operations.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Feb 05, 2024
 */
@Service
public class AssessmentServiceImpl implements AssessmentService {


    private final FhirAssessmentMapper fhirAssessmentMapper;

    private final FhirUtils fhirUtils;

    private final RestApiUtil restApiUtil;
    private final FhirBundlePoster fhirBundlePoster;

    private final MentalHealthService mentalHealthService;

    private final PatientService patientService;

    private final HouseholdService householdService;

    private final MedicalReviewPregnancyANCService medicalReviewANCService;


    @Value("${app.smart-anc}")
    private Boolean isSmartAnc;

    @Autowired
    private CqlApiInterface cqlApiInterface;

    private final QuestionnaireResponseConverter questionnaireResponseConverter;
    private final BloodPressureConverter bloodPressureConverter;
    private final BloodGlucoseConverter bloodGlucoseConverter;
    private final EncounterConverter encounterConverter;
    private final CommonConverter commonConverter;
    private final PatientConverter patientConverter;
    private final PregnancyConverter pregnancyConverter;
    private final SymptomConverter symptomConverter;
    private final SpiceConverter spiceConverter;
    private final ComplianceConverter complianceConverter;
    private final VitalSignsConverter vitalSignsConverter;
    private final PatientTreatmentPlanService patientTreatmentPlanService;
    private final SpiceServiceApiInterface spiceServiceApiInterface;
    private final TbMedicalReviewService tbMedicalReviewService;
    private final NcdMedicalReviewEncounterResolver ncdMedicalReviewEncounterResolver;
    private final ImmunisationService immunisationService;

    public AssessmentServiceImpl(FhirAssessmentMapper fhirAssessmentMapper, FhirUtils fhirUtils, RestApiUtil restApiUtil, MentalHealthService mentalHealthService, PatientService patientService, HouseholdService householdService, BloodPressureConverter bloodPressureConverter, BloodGlucoseConverter bloodGlucoseConverter,
                                 EncounterConverter encounterConverter,
                                 CommonConverter commonConverter, VitalSignsConverter vitalSignsConverter,
                                 QuestionnaireResponseConverter questionnaireResponseConverter,
                                 PatientConverter patientConverter, PregnancyConverter pregnancyConverter,
                                 SymptomConverter symptomConverter, ComplianceConverter complianceConverter,
                                 PatientTreatmentPlanService patientTreatmentPlanService,
                                 SpiceServiceApiInterface spiceServiceApiInterface, SpiceConverter spiceConverter,
                                 MedicalReviewPregnancyANCService medicalReviewANCService, TbMedicalReviewService tbMedicalReviewService,
                                 NcdMedicalReviewEncounterResolver ncdMedicalReviewEncounterResolver,
                                 ImmunisationService immunisationService, FhirBundlePoster fhirBundlePoster) {
        this.fhirBundlePoster = fhirBundlePoster;
        this.fhirAssessmentMapper = fhirAssessmentMapper;
        this.fhirUtils = fhirUtils;
        this.restApiUtil = restApiUtil;
        this.mentalHealthService = mentalHealthService;
        this.patientService = patientService;
        this.householdService = householdService;
        this.questionnaireResponseConverter = questionnaireResponseConverter;
        this.vitalSignsConverter = vitalSignsConverter;
        this.bloodPressureConverter = bloodPressureConverter;
        this.bloodGlucoseConverter = bloodGlucoseConverter;
        this.encounterConverter = encounterConverter;
        this.commonConverter = commonConverter;
        this.patientConverter = patientConverter;
        this.pregnancyConverter = pregnancyConverter;
        this.symptomConverter = symptomConverter;
        this.complianceConverter = complianceConverter;
        this.patientTreatmentPlanService = patientTreatmentPlanService;
        this.spiceServiceApiInterface = spiceServiceApiInterface;
        this.spiceConverter = spiceConverter;
        this.medicalReviewANCService = medicalReviewANCService;
        this.tbMedicalReviewService = tbMedicalReviewService;
        this.ncdMedicalReviewEncounterResolver = ncdMedicalReviewEncounterResolver;
        this.immunisationService = immunisationService;
    }


    @Override
    public AssessmentDTO createAssessment(AssessmentDTO assessmentDTO) {
        if (Constants.NON_COMMUNITY.equals(assessmentDTO.getAssessmentType())) {
            createNcdAssessment(assessmentDTO);
        } else {
            Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
            fhirUtils.initiateCodesMap();
            normalizeEyeCareAssessmentDetails(assessmentDTO);
            
            if (Boolean.TRUE.equals(assessmentDTO.getEncounter().isReferred())) {
                patientService.setPatientReferenceInEncounterDetails(assessmentDTO.getEncounter(), bundle);
            } else if (Objects.isNull(assessmentDTO.getEncounter().getHouseholdId())) {
                resolvePatientReferenceForExternalMember(assessmentDTO.getEncounter(), bundle);
            }
            assessmentDTO.getEncounter().setType(Constants.ASSESSMENT);
            assessmentDTO.getEncounter().setFollowUpId(
                    Objects.nonNull(assessmentDTO.getFollowUp()) ? assessmentDTO.getFollowUp().getId() : null);
            assessmentDTO.getEncounter().setVillageId(assessmentDTO.getVillageId());
            assessmentDTO.getEncounter().setShasthyaShebikaId(assessmentDTO.getShasthyaShebikaId());
            String encounterId = fhirAssessmentMapper.createEncounter(assessmentDTO.getEncounter(), bundle,
                    assessmentDTO.getAssessmentType(), null);
            assessmentDTO.setId(encounterId);
            assessmentDTO.getEncounter().setId(encounterId);
            createAssessment(assessmentDTO, bundle);
            applyGeneralInformationIfApplicable(assessmentDTO, bundle, encounterId);
            ResponseEntity<FhirResponseDTO> responseEntity = fhirBundlePoster.post(bundle);
            if (Objects.isNull(responseEntity.getBody())) {
                throw new Validation(1006);
            }
            Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
            assessmentDTO.setId(response.get(String.valueOf(ResourceType.Encounter)).get(Constants.ZERO));
            List<String> observationIds = response.get(String.valueOf(ResourceType.Observation));
            if (Objects.nonNull(observationIds) && !observationIds.isEmpty()) {
                Logger.logInfo(String.format("Assessment create: type=%s, encounterId=%s, observation FHIR IDs=%s",
                        assessmentDTO.getAssessmentType(), assessmentDTO.getId(), observationIds));
            }
            applySmartAncContactDetailsIfNeeded(assessmentDTO, bundle);
        }
        return assessmentDTO;
    }

    private void applySmartAncContactDetailsIfNeeded(AssessmentDTO assessmentDTO, Bundle bundle) {
        if (!Boolean.TRUE.equals(isSmartAnc) || !Constants.ANC.equals(assessmentDTO.getAssessmentType())) {
            return;
        }
        AncDTO anc = assessmentDTO.getAssessmentDetails() != null ? assessmentDTO.getAssessmentDetails().getAnc() : null;
        if (anc == null || anc.getVisitNo() == null || anc.getVisitNo() != Constants.ONE) {
            return;
        }
        try {
            assessmentDTO.setAncContactDetails(new ObjectMapper().writeValueAsString(
                    cqlApiInterface.evaluateByEncounterId(assessmentDTO.getId(), CommonUtil.getAuthToken(),
                            CommonUtil.getClient(), fhirBundlePoster.resolveDistrictCode(bundle)).getBody()));
        } catch (JacksonException _) {
            throw new ServicesException(1005);
        }
    }

    /**
     * Applies general information extension to the encounter for CATARACT, NCD, and EYE_CARE assessment types.
     * The generalInformation field from assessmentDetails is stored as a FHIR extension on the Encounter.
     *
     * @param assessmentDTO the assessment data transfer object
     * @param bundle        the FHIR bundle containing the encounter
     * @param encounterId   the encounter resource ID
     */
    private void applyGeneralInformationIfApplicable(AssessmentDTO assessmentDTO, Bundle bundle, String encounterId) {
        if (Objects.isNull(assessmentDTO.getAssessmentDetails())) {
            return;
        }
        String assessmentType = assessmentDTO.getAssessmentType();
        if (!Constants.CATARACT.equals(assessmentType) && !Constants.NCD.equals(assessmentType) 
                && !Constants.EYE_CARE.equals(assessmentType)) {
            return;
        }
        Map<String, Object> generalInformation = assessmentDTO.getAssessmentDetails().getGeneralInformation();
        if (Constants.NCD.equals(assessmentType)
                && Objects.nonNull(assessmentDTO.getAssessmentDetails().getNcd())
                && Objects.nonNull(assessmentDTO.getAssessmentDetails().getNcd().getGeneralInformation())
                && !assessmentDTO.getAssessmentDetails().getNcd().getGeneralInformation().isEmpty()) {
            generalInformation = assessmentDTO.getAssessmentDetails().getNcd().getGeneralInformation();
        } else if (Constants.CATARACT.equals(assessmentType)
                && Objects.nonNull(assessmentDTO.getAssessmentDetails().getCataract())
                && Objects.nonNull(assessmentDTO.getAssessmentDetails().getCataract().getGeneralInformation())
                && !assessmentDTO.getAssessmentDetails().getCataract().getGeneralInformation().isEmpty()) {
            generalInformation = normalizeCataractGeneralInformation(
                    assessmentDTO.getAssessmentDetails().getCataract().getGeneralInformation());
        } else if (Constants.EYE_CARE.equals(assessmentType)
                && Objects.nonNull(assessmentDTO.getAssessmentDetails().getEyeCareSection())
                && Objects.nonNull(assessmentDTO.getAssessmentDetails().getEyeCareSection().getGeneralInformation())
                && !assessmentDTO.getAssessmentDetails().getEyeCareSection().getGeneralInformation().isEmpty()) {
            generalInformation = assessmentDTO.getAssessmentDetails().getEyeCareSection().getGeneralInformation();
        }
        if (Objects.nonNull(generalInformation) && !generalInformation.isEmpty()) {
            fhirAssessmentMapper.applyGeneralInformationExtension(bundle, encounterId, generalInformation);
        }
    }

    private Map<String, Object> normalizeCataractGeneralInformation(Map<String, Object> generalInformation) {
        return new HashMap<>(generalInformation);
    }

    /**
     * {@inheritDoc}
     */
    public AssessmentDTO createNcdAssessment(AssessmentDTO assessmentDTO) {
        if (Objects.isNull(assessmentDTO.getMemberReference())) {
            throw new SpiceValidation(2004);
        }
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String url = String.format(Constants.GET_MEMBER_ID, assessmentDTO.getMemberReference());
        ProvenanceDTO provenanceDTO = assessmentDTO.getEncounter().getProvenance();
        String districtCode = fhirBundlePoster.resolveDistrictCode(provenanceDTO.getOrganizationId());
        Bundle relatedPersonBundle = restApiUtil.getBatchRequest(url, districtCode);
        RelatedPerson relatedPerson = (RelatedPerson) relatedPersonBundle.getEntry().getFirst().getResource();
        provenanceDTO.setModifiedDate(assessmentDTO.getAssessmentTakenOn());
        fhirUtils.initiateCodesMap();
        Patient patient = null;
        if (Objects.isNull(assessmentDTO.getPatientReference()) || StringUtils.isEmpty(assessmentDTO.getPatientReference())) {
            patient = createPatient(assessmentDTO, patient, relatedPerson);
            relatedPerson.setPatient(new Reference(StringUtil.concatString(ResourceType.Patient.toString(),
                    Constants.FORWARD_SLASH, FhirConstants.PATIENT_IDENTIFIER_URL)));
        } else {
            patient = restApiUtil.getPatientById(
                    StringUtil.concatString(restApiUtil.getReadBaseUrl(districtCode), FhirConstants.PATIENT, Constants.FORWARD_SLASH,
                            assessmentDTO.getPatientReference()));
        }

        if (Objects.nonNull(patient.getIdentifier())) {
            patient.getIdentifier().forEach(identifier -> {
                if (identifier.getSystem().equals(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)) {
                    assessmentDTO.setVillageId(identifier.getValue());
                }
            });
        } else if (Objects.isNull(assessmentDTO.getVillageId()) && Objects.nonNull(relatedPerson.getIdentifier())) {
            relatedPerson.getIdentifier().forEach(identifier -> {
                if (identifier.getSystem().equals(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)) {
                    assessmentDTO.setVillageId(identifier.getValue());
                }
            });
        }
        updatePatientStatus(relatedPerson, patient);
        if (!assessmentDTO.isOldRecord()) {
            if (Objects.nonNull(assessmentDTO.getRiskLevel())) {
                commonConverter.updateRiskLevel(Constants.HIGH.equalsIgnoreCase(assessmentDTO.getRiskLevel()) ? Constants.HIGH : Constants.NA,
                        patient);
                commonConverter.updateRiskLevel(Constants.HIGH.equalsIgnoreCase(assessmentDTO.getRiskLevel()) ? Constants.HIGH : Constants.NA,
                        relatedPerson);
            }
            createProvsionalDiagnosisCondition(bundle, assessmentDTO,
                    (Objects.nonNull(assessmentDTO.getPatientReference()) ? assessmentDTO.getPatientReference() : FhirConstants.PATIENT_IDENTIFIER_URL),
                    relatedPerson, provenanceDTO);
        }
        fhirUtils.setBundle(StringUtil.concatString(ResourceType.RelatedPerson.toString(), Constants.FORWARD_SLASH, relatedPerson.getIdPart()),
                Constants.EMPTY_SPACE,
                Bundle.HTTPVerb.PUT, relatedPerson, bundle, provenanceDTO);

        Location location = createLocation(assessmentDTO);

        String ncdVisitId = Objects.nonNull(assessmentDTO.getEncounter())
                ? assessmentDTO.getEncounter().getVisitId() : null;
        Encounter encounter;
        boolean encounterNeedsPersisting;
        String ncdEncounterConditionalCreateMatchUrl = null;
        if (StringUtils.isNotBlank(ncdVisitId)) {
            NcdMedicalReviewEncounterResolver.ResolvedEncounter resolvedEncounter = ncdMedicalReviewEncounterResolver
                    .resolveOrBuild(ncdVisitId, assessmentDTO.getPatientReference(), assessmentDTO.getMemberReference(),
                            assessmentDTO.getVillageId(), assessmentDTO.getShasthyaShebikaId(), provenanceDTO);
            encounter = resolvedEncounter.encounter();
            encounterNeedsPersisting = resolvedEncounter.needsPersisting();
            if (resolvedEncounter.isNew()) {
                ncdEncounterConditionalCreateMatchUrl = ncdMedicalReviewEncounterResolver.getConditionalCreateMatchUrl(ncdVisitId);
            }
            if (resolvedEncounter.isNew() && Objects.isNull(encounter.getSubject())) {
                encounter.setSubject(Objects.nonNull(patient) && Objects.nonNull(patient.getIdPart())
                        ? new Reference(String.format(FhirConstants.PATIENT_ID, patient.getIdPart()))
                        : new Reference(FhirConstants.PATIENT_IDENTIFIER_URL));
            }
            if (resolvedEncounter.isNew()) {
                // UHIS-3826: a new NCD visit keeps the form versions it was captured on
                FhirAssessmentMapper.addFormVersionTags(encounter, assessmentDTO.getEncounter());
            }
            // Existing encounter with an advanced Last Visit Date must be PUT, not POSTed.
            if (resolvedEncounter.needsUpdate() && !resolvedEncounter.isNew()) {
                fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Encounter),
                                Constants.FORWARD_SLASH, encounter.getIdPart()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, encounter.getIdPart()),
                        Bundle.HTTPVerb.PUT, encounter, bundle, provenanceDTO);
                encounterNeedsPersisting = false;
            }
        } else {
            encounter = encounterConverter.createEncounter(patient, relatedPerson, location,
                    Objects.isNull(assessmentDTO.getAssessmentLocation())
                            ? null
                            : assessmentDTO.getAssessmentLocation().get(Constants.ASSESSMENT_CATEGORY),
                    assessmentDTO.getAssessmentTakenOn());
            if (Objects.nonNull(assessmentDTO.getAssessmentLocation())
                    && Objects.nonNull(assessmentDTO.getAssessmentLocation().get(Constants.ASSESSMENT_LOCATION_TYPE))) {
                encounterConverter.setEncounterClassHistory(encounter,
                        assessmentDTO.getAssessmentLocation().get(Constants.ASSESSMENT_LOCATION_TYPE));
            }
            encounter.setStatus(Encounter.EncounterStatus.INPROGRESS);
            encounter.setServiceProvider(new Reference(
                    StringUtil.concatString(String.valueOf(ResourceType.Organization), Constants.FORWARD_SLASH,
                            assessmentDTO.getAssessmentOrganizationId())));   //orgId
            if ((Objects.nonNull(assessmentDTO.getType()) && assessmentDTO.getType().equals(Constants.MEDICAL_REVIEW))) {
                encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(Constants.MEDICAL_REVIEW);
            } else {
                encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(Constants.ASSESSMENT);
                assessmentDTO.setType(Constants.ASSESSMENT);
            }
            // UHIS-3826: the NCD visit keeps the form versions it was captured on
            FhirAssessmentMapper.addFormVersionTags(encounter, assessmentDTO.getEncounter());
            encounterNeedsPersisting = true;
        }

        Observation bpLogObservation = createBpLogObservation(assessmentDTO, encounter);
        Observation glucoseLogObservation = createGlucoseLogObservation(assessmentDTO, encounter);
        Observation heightObservation = createHeightObservation(assessmentDTO, encounter);
        Observation weightObservation = createWeightObservation(assessmentDTO, encounter);
        Observation bmiObservation = createBmiObservation(assessmentDTO, encounter);
        Observation pregnancyObservation = createPregnancyObservation(assessmentDTO, encounter);
        Observation suicideScreener = createSuicideObservation(assessmentDTO, encounter);
        Observation substanceAbuse = createSubstanceAbuseObservation(assessmentDTO, encounter);
        Observation ncdSymptomObservation = createSymptomObservation(assessmentDTO, encounter, Constants.NCD_SYMPTOM);
        cancelExistingSymptomObservations(bundle, encounter, Constants.NCD_SYMPTOM, ncdSymptomObservation, provenanceDTO);
        Observation complianceObservation = createComplianceObservation(assessmentDTO, encounter);
        Observation temperatureObservation = createTemperatureObservation(assessmentDTO, encounter);
        Map<String, QuestionnaireResponse> questionnaireResponses = mentalHealthService.createQuestionnaireResponse(assessmentDTO,
                patient, relatedPerson, encounter, bundle, provenanceDTO);
        Observation mentalHealthObservation = createMentalHealthObservation(assessmentDTO, relatedPerson, questionnaireResponses, encounter);
        Observation redRiskObservation = createRedRiskObservation(assessmentDTO, relatedPerson);

        commonConverter.setPatientDetailsInBundle(bundle, patient,
                FhirConstants.PATIENT_IDENTIFIER_URL, provenanceDTO);
        if (encounterNeedsPersisting) {
            commonConverter.setEncounterDetailsInBundle(bundle, encounter,
                    FhirConstants.ENCOUNTER_IDENTIFIER_URL, provenanceDTO);
            if (Objects.nonNull(ncdEncounterConditionalCreateMatchUrl)) {
                bundle.getEntry().getLast().getRequest().setIfNoneExist(ncdEncounterConditionalCreateMatchUrl);
            }
        }
        setObservationDetails(bundle, bpLogObservation, FhirConstants.BLOOD_PRESSURE_IDENTIFIER_URL,
                assessmentDTO, patient, relatedPerson, provenanceDTO);
        setObservationDetails(bundle, glucoseLogObservation, FhirConstants.BLOOD_SUGAR_IDENTIFIER_URL,
                assessmentDTO, patient, relatedPerson, provenanceDTO);
        setObservationDetails(bundle, heightObservation, FhirConstants.HEIGHT_IDENTIFIER_URL,
                assessmentDTO, patient, relatedPerson, provenanceDTO);
        setObservationDetails(bundle, weightObservation, FhirConstants.WEIGHT_IDENTIFIER_URL,
                assessmentDTO, patient, relatedPerson, provenanceDTO);
        setObservationDetails(bundle, bmiObservation, FhirConstants.BMI_IDENTIFIER_URL,
                assessmentDTO, patient, relatedPerson, provenanceDTO);
        setObservationDetails(bundle, suicideScreener, FhirConstants.SUICIDE_SCREENER_IDENTIFIER_URL,
                assessmentDTO, patient, relatedPerson, provenanceDTO);
        setObservationDetails(bundle, substanceAbuse, FhirConstants.SUBSTANCE_ABUSE_IDENTIFIER_URL,
                assessmentDTO, patient, relatedPerson, provenanceDTO);
        setObservationDetails(bundle, pregnancyObservation, FhirConstants.PREGNANCY_IDENTIFIER_URL,
                assessmentDTO, patient, relatedPerson, provenanceDTO);
        setObservationDetails(bundle, ncdSymptomObservation,
                FhirConstants.SYMPTOM_IDENTIFIER_URL.concat(Constants.NCD_SYMPTOM),
                assessmentDTO, patient, relatedPerson, provenanceDTO);
        setObservationDetails(bundle, complianceObservation, FhirConstants.COMPLIANCE_IDENTIFIER_URL,
                assessmentDTO, patient, relatedPerson, provenanceDTO);
        setObservationDetails(bundle, temperatureObservation, FhirConstants.TEMPERATURE_IDENTIFIER_URL,
                assessmentDTO, patient, relatedPerson, provenanceDTO);
        setPatientRiskDetailsInBundle(redRiskObservation, mentalHealthObservation, patient,
                null, provenanceDTO, bundle);
        commonConverter.setLocationDetailsInBundle(bundle, location,
                FhirConstants.LOCATION_IDENTIFIER_URL, provenanceDTO);
        if (!assessmentDTO.isOldRecord()) {
            Observation vitalSignsObservation = createVitalSignsObservation(bundle, relatedPerson,
                    provenanceDTO, assessmentDTO);
            commonConverter.setObservationReference(vitalSignsObservation, patient, null);
            commonConverter.setObservationDetailsInBundle(bundle, vitalSignsObservation,
                    FhirConstants.VITAL_SIGNS_IDENTIFIER_URL, provenanceDTO);
        }
        ResponseEntity<FhirResponseDTO> responseEntity = fhirBundlePoster.post(bundle);
        setResourceIds(assessmentDTO, responseEntity, relatedPerson, patient);
        if (!assessmentDTO.isOldRecord()) {
            createProvisionalTreatmentPlan(assessmentDTO);
        }
        return assessmentDTO;
    }

    /**
     * <p>
     * Creates a FHIR Condition resource based on the provided assessment data, patient, and related person.
     * </p>
     *
     * @param bundle          The FHIR Bundle containing Condition resources
     * @param assessmentDTO   The data transfer object containing assessment details.
     * @param patientReference  The patient associated with the condition.
     * @param relatedPerson   The related person asserting the condition.
     */
    private void createProvsionalDiagnosisCondition(Bundle bundle, AssessmentDTO assessmentDTO, String patientReference,
                                                    RelatedPerson relatedPerson, ProvenanceDTO provenanceDTO) {
        Condition condition = new Condition();
        boolean isConditionExists = Boolean.FALSE;
        String url = String.format(Constants.PROVISIONAL_DIAGNOSIS_QUERY, relatedPerson.getIdPart());
        Bundle conditionBundle = restApiUtil.getAllPages(url,
                fhirBundlePoster.resolveDistrictCode(provenanceDTO.getOrganizationId()));
        if (!Objects.isNull(conditionBundle.getEntry()) && !conditionBundle.getEntry().isEmpty()) {
            isConditionExists = Boolean.TRUE;
            for (Bundle.BundleEntryComponent resource : conditionBundle.getEntry()) {
                condition = (Condition) resource.getResource();
            }
        } else {
            condition.setVerificationStatus(fhirUtils.setCodes(Constants.PROVISIONAL));
            condition.setClinicalStatus(fhirUtils.setCodes(FhirConstants.ACTIVE));
            condition.setRecordedDate(new Date());
            condition.setSubject(fhirUtils.getReferenceUrl(ResourceType.Patient, patientReference));
            condition.setAsserter(fhirUtils.getReferenceUrl(ResourceType.RelatedPerson, relatedPerson.getIdPart()));
        }
        List<CodeableConcept> codeableConcepts = new ArrayList<>();
        if (Objects.nonNull(assessmentDTO.getProvisionalDiagnosis()) && !assessmentDTO.getProvisionalDiagnosis().isEmpty()) {
            assessmentDTO.getProvisionalDiagnosis().forEach(diagnosis -> {
                codeableConcepts.add(fhirUtils.createCodeableConcept(diagnosis));
            });
        }
        condition.setCategory(codeableConcepts);
        commonConverter.setConditionInBundle(bundle, condition, FhirConstants.CONDITION_IDENTIFIER_URL, isConditionExists ? Boolean.TRUE : Boolean.FALSE,
                provenanceDTO);
    }

    /**
     * <p>
     * Updates the status of the patient.
     * </p>
     *
     * @param relatedPerson The RelatedPerson object whose status needs to be updated.
     * @param patient The Patient object whose status needs to be updated.
     */
    private void updatePatientStatus(RelatedPerson relatedPerson, Patient patient) {
        if (Objects.nonNull(relatedPerson)) {
            relatedPerson.getIdentifier().forEach(identifier -> {
                if (FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem()) && FhirConstants.SCREENED.equals(
                        identifier.getValue())) {
                    identifier.setValue(FhirConstants.ASSESSED);
                }
            });
        }
        if (Objects.nonNull(patient)) {
            patient.getIdentifier().forEach(identifier -> {
                if (FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem()) && FhirConstants.SCREENED.equals(
                        identifier.getValue())) {
                    identifier.setValue(FhirConstants.ASSESSED);
                }
            });
        }
    }

    /**
     * <p>
     * Sets patient mental health and red risk details in bundle
     * </p>
     *
     * @param redRiskObservation          The FHIR Observation entity
     * @param mentalHealthObservation     The FHIR Observation entity
     * @param patient                     The FHIR Patient entity.
     * @param relatedPerson               The FHIR RelatedPerson entity.
     * @param provenanceDTO               The ProvenanceDTO entity to store performers information
     * @param bundle                      The FHIR bundle entity it contains patient vital observations
     */
    private void setPatientRiskDetailsInBundle(Observation redRiskObservation,
                                               Observation mentalHealthObservation,
                                               Patient patient, RelatedPerson relatedPerson,
                                               ProvenanceDTO provenanceDTO, Bundle bundle) {
        if (Objects.nonNull(mentalHealthObservation)) {
            commonConverter.setObservationReference(mentalHealthObservation, patient, relatedPerson);
            commonConverter.setObservationDetailsInBundle(bundle, mentalHealthObservation,
                    FhirConstants.MENTAL_HEALTH_OBSERVATION_IDENTIFIER_URL, provenanceDTO);
        }
        if (Objects.nonNull(redRiskObservation)) {
            commonConverter.setObservationReference(redRiskObservation, patient, relatedPerson);
            commonConverter.setObservationDetailsInBundle(bundle, redRiskObservation,
                    FhirConstants.RED_RISK_OBSERVATION_IDENTIFIER_URL, provenanceDTO);
        }
    }

    /**
     * Process and create FHIR vital signs observation based on given
     * bundle details
     *
     * @param bundle                 The FHIR bundle entity it contains patient vital observations.
     * @param relatedPerson          The FHIR RelatedPerson entity.
     * @param provenanceDTO          The ProvenanceDTO entity to store performers information
     * @return Converted FHIR Observation entity.
     */
    private Observation createVitalSignsObservation(Bundle bundle, RelatedPerson relatedPerson,
                                                    ProvenanceDTO provenanceDTO, AssessmentDTO assessmentDTO) {
        VitalSignsDTO vitalSignsDTO = new VitalSignsDTO();
        vitalSignsDTO.setRelatedPersonId(relatedPerson.getIdPart());
        vitalSignsDTO.setProvenanceDTO(provenanceDTO);
        vitalSignsDTO.setBpObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.BLOOD_PRESSURE_IDENTIFIER_URL));
        if (Objects.nonNull(assessmentDTO.getGlucoseLog()) &&
                Objects.nonNull(assessmentDTO.getGlucoseLog().getGlucoseValue())) {
            vitalSignsDTO.setBgObservation(commonConverter
                    .getObservationFromBundleByIdentifier(bundle, FhirConstants.BLOOD_SUGAR_IDENTIFIER_URL));
        }
        vitalSignsDTO.setTemperatureObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.TEMPERATURE_IDENTIFIER_URL));
        vitalSignsDTO.setHeightObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.HEIGHT_IDENTIFIER_URL));
        vitalSignsDTO.setWeightObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.WEIGHT_IDENTIFIER_URL));
        vitalSignsDTO.setBmiObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.BMI_IDENTIFIER_URL));
        vitalSignsDTO.setSubstanceAbuseObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.SUBSTANCE_ABUSE_IDENTIFIER_URL));
        vitalSignsDTO.setSuicideObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.SUICIDE_SCREENER_IDENTIFIER_URL));
        vitalSignsDTO.setPregnancyObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.PREGNANCY_IDENTIFIER_URL));
        vitalSignsDTO.setMentalHealthObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.MENTAL_HEALTH_OBSERVATION_IDENTIFIER_URL));
        vitalSignsDTO.setRedRiskObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.RED_RISK_OBSERVATION_IDENTIFIER_URL));
        Observation observation = vitalSignsConverter
                .createOrUpdateVitalSigns(vitalSignsDTO, bundle);
        commonConverter.setObservationText(observation, FhirConstants.VITAL_SIGNS);
        return observation;
    }

    /**
     * Set the resource id of the patient, encounter and related person into the assessmentDto.
     *
     * @param assessmentDTO assessmentDTO resource for set the resource id of the patient, encounter and related person
     * @param responseEntity responseEntity for fetch the resource id of the patient, encounter
     * @param relatedPerson relatedPerson to fetch the id.
     * @param patient patient to fetch the id.
     */
    private void setResourceIds(AssessmentDTO assessmentDTO, ResponseEntity<FhirResponseDTO> responseEntity,
                                RelatedPerson relatedPerson, Patient patient) {
        if (Objects.nonNull(responseEntity) && Objects.nonNull(responseEntity.getBody())) {
            Map<String, List<String>> fhirIds = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
            List<String> patientIds = fhirIds.get(FhirConstants.PATIENT);
            if (Objects.nonNull(patientIds) && !patientIds.isEmpty()) {
                assessmentDTO.setPatientId(patientIds.getFirst());
                assessmentDTO.setPatientReference(patientIds.getFirst());
            }
            if (Objects.isNull(assessmentDTO.getPatientReference())) {
                assessmentDTO.setPatientId(patient.getIdPart());
                assessmentDTO.setPatientReference(patient.getIdPart());
            }
            List<String> encounterIds = fhirIds.get(FhirConstants.ENCOUNTER);
            if (Objects.nonNull(encounterIds) && !encounterIds.isEmpty()) {
                assessmentDTO.getEncounter().setId(encounterIds.getFirst());
            }
        }
        if (Objects.nonNull(relatedPerson)) {
            assessmentDTO.setMemberReference(relatedPerson.getIdPart());
        }
    }

    /**
     * <p>
     * Create patient red risk observation based on given
     * assessment details
     * </p>
     *
     * @param assessmentDTO            The patient assessment details
     * @param relatedPerson            The Fhir RelatedPerson entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createRedRiskObservation(AssessmentDTO assessmentDTO,
                                                 RelatedPerson relatedPerson) {
        Observation redRiskObservation = null;
        if (Objects.nonNull(assessmentDTO.getRiskLevel()) && !assessmentDTO.isOldRecord()) {
            redRiskObservation = commonConverter.createRiskLevelObservation(assessmentDTO.getRiskLevel(),
                    assessmentDTO.getRiskMessage(), relatedPerson.getIdPart());
        }
        return redRiskObservation;
    }

    /**
     * <p>
     * Create patient mental health observation based on given
     * assessment details
     * </p>
     *
     * @param assessmentDTO            The patient assessment details
     * @param relatedPerson            The Fhir RelatedPerson entity
     * @param questionnaireResponses   The Map of Fhir QuestionnaireResponse entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createMentalHealthObservation(AssessmentDTO assessmentDTO,
                                                      RelatedPerson relatedPerson,
                                                      Map<String, QuestionnaireResponse> questionnaireResponses, Encounter encounter) {
        MentalHealthObservationDTO mentalHealthObservationDTO = new MentalHealthObservationDTO();
        Map<String, String> mentalHealthRiskDetails = new HashMap<>();
        Observation observation = null;

        if (Objects.nonNull(assessmentDTO.getPhq4())) {
            mentalHealthRiskDetails
                    .put(FhirConstants.PHQ4_RISK_LEVEL, assessmentDTO.getPhq4().getRiskLevel());
            mentalHealthRiskDetails.put(FhirConstants.PHQ4_SCORE,
                    String.valueOf(assessmentDTO.getPhq4().getScore()));
            if (!Objects.isNull(assessmentDTO.getPhq4().getMentalHealthDetails())) {
                for (MentalHealthDetailsDTO mentalHealthDetails : assessmentDTO.getPhq4().getMentalHealthDetails()) {
                    if (Constants.ONE == mentalHealthDetails.getDisplayOrder()
                            || Constants.TWO == mentalHealthDetails.getDisplayOrder()) {
                        assessmentDTO.getPhq4().setFirstScore(assessmentDTO.getPhq4().getFirstScore() + mentalHealthDetails.getScore());
                    } else if (Constants.THREE == mentalHealthDetails.getDisplayOrder()
                            || Constants.FOUR == mentalHealthDetails.getDisplayOrder()) {
                        assessmentDTO.getPhq4().setSecondScore(assessmentDTO.getPhq4().getSecondScore() + mentalHealthDetails.getScore());
                    }
                }
                mentalHealthRiskDetails.put(FhirConstants.PHQ4_FIRST_SCORE,
                        String.valueOf(assessmentDTO.getPhq4().getFirstScore()));
                mentalHealthRiskDetails.put(FhirConstants.PHQ4_SECOND_SCORE,
                        String.valueOf(assessmentDTO.getPhq4().getSecondScore()));
            }
        }
        if (Objects.nonNull(assessmentDTO.getPhq9())) {
            mentalHealthRiskDetails
                    .put(FhirConstants.PHQ9_RISK_LEVEL, assessmentDTO.getPhq9().getRiskLevel());
            mentalHealthRiskDetails.put(FhirConstants.PHQ9_SCORE,
                    String.valueOf(assessmentDTO.getPhq9().getScore()));
        }
        if (Objects.nonNull(assessmentDTO.getGad7())) {
            mentalHealthRiskDetails
                    .put(FhirConstants.GAD7_RISK_LEVEL, assessmentDTO.getGad7().getRiskLevel());
            mentalHealthRiskDetails.put(FhirConstants.GAD7_SCORE,
                    String.valueOf(assessmentDTO.getGad7().getScore()));
        }
        if (!mentalHealthRiskDetails.isEmpty()) {
            mentalHealthObservationDTO.setMentalRiskDetails(mentalHealthRiskDetails);
            mentalHealthObservationDTO.setRelatedPersonId(relatedPerson.getIdPart());
            mentalHealthObservationDTO.setQuestionnaireResponses(questionnaireResponses);
            observation = questionnaireResponseConverter.processMentalHealthDetails(mentalHealthObservationDTO, encounter, null);
        }
        return  observation;
    }

    /**
     * Create a new symptom observation based on the assessment details
     *
     * @param assessmentDTO The assessment details for the given patient
     * @param encounter     The FHIR Encounter entity
     * @return {@link Observation} Converted FHIR Observation entity.
     */
    private Observation createSymptomObservation(AssessmentDTO assessmentDTO, Encounter encounter, String type) {
        Observation observation =  null;
        if (Objects.nonNull(assessmentDTO.getNcdSymptoms())
                && !assessmentDTO.getNcdSymptoms().isEmpty()
                && assessmentDTO.getNcdSymptoms().stream().anyMatch(symptomDTO -> type.equals(symptomDTO.getType()))) {
            observation = symptomConverter.createSymptomObservation(assessmentDTO.getNcdSymptoms(),
                    assessmentDTO.getAssessmentTakenOn(), type);
            commonConverter.setObservationEncounterAndOrganization(observation, null, encounter);
            commonConverter.setObservationText(observation, FhirConstants.SYMPTOM);
        }
        return  observation;
    }

    /**
     * Cancels any prior, still-active symptom Observation of the given type recorded against
     * this visit's Encounter, so that resubmitting symptoms for the same visit replaces the
     * previous set instead of accumulating alongside it. No-ops when this submission carries
     * no symptoms of this type (nothing new to replace the old set with).
     *
     * @param bundle         the transaction bundle being built for this assessment
     * @param encounter      the shared visit Encounter the symptom Observations are tied to
     * @param type           the symptom type (Hypertension/Diabetes/ncdSymptom)
     * @param newObservation the freshly-built replacement Observation, or null if none was built
     * @param provenanceDTO  provenance to stamp on the cancellation update
     */
    private void cancelExistingSymptomObservations(Bundle bundle, Encounter encounter, String type,
                                                    Observation newObservation, ProvenanceDTO provenanceDTO) {
        if (Objects.isNull(newObservation)) {
            return;
        }
        String url = StringUtil.concatString(Constants.OBSERVATION, Constants.QUESTION_MARK,
                String.format(Constants.IDENTIFIER_PARAM, StringUtil.concatString(
                        FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL, Constants.VERTICAL_BAR,
                        Constants.OBSERVATION_PATIENT_SYMPTOM, type)),
                Constants.AND, String.format(Constants.ENCOUNTER_PARAM,
                        StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH, encounter.getIdPart())));
        Bundle existingBundle = restApiUtil.getBatchRequest(url,
                fhirBundlePoster.resolveDistrictCode(provenanceDTO.getOrganizationId()));
        if (Objects.isNull(existingBundle) || existingBundle.getEntry().isEmpty()) {
            return;
        }
        for (Bundle.BundleEntryComponent entry : existingBundle.getEntry()) {
            Observation existing = (Observation) entry.getResource();
            if (!Observation.ObservationStatus.CANCELLED.equals(existing.getStatus())) {
                existing.setStatus(Observation.ObservationStatus.CANCELLED);
                commonConverter.setObservationDetailsInBundle(bundle, existing, null, provenanceDTO);
            }
        }
    }

    /**
     * Create a new compliance observation based on the assessment details
     *
     * @param assessmentDTO The assessment details for the given patient
     * @param encounter     The FHIR Encounter entity
     * @return {@link Observation} Converted FHIR Observation entity.
     */
    private Observation createComplianceObservation(AssessmentDTO assessmentDTO, Encounter encounter) {
        Observation observation =  null;
        if (Objects.nonNull(assessmentDTO.getCompliance())) {
            observation = complianceConverter
                    .createComplianceObservation(assessmentDTO.getCompliance(), assessmentDTO.getAssessmentTakenOn());
            commonConverter.setObservationEncounterAndOrganization(observation, null, encounter);
            commonConverter.setObservationText(observation, FhirConstants.COMPLIANCE);
        }
        return  observation;
    }

    /**
     * Create a new pregnancy observation based on the assessment details
     *
     * @param assessmentDTO The assessment details for the given patient
     * @param encounter     The FHIR Encounter entity
     * @return {@link Observation} Converted FHIR Observation entity.
     */
    private Observation createPregnancyObservation(AssessmentDTO assessmentDTO,
                                                   Encounter encounter) {
        Observation observation =  null;
        PregnancyDetailsDTO pregnancyDetailsDTO = assessmentDTO.getPregnancyAnc();
        if (Objects.nonNull(pregnancyDetailsDTO) && (Boolean.TRUE.equals(pregnancyDetailsDTO.getIsPregnant()))) {
            ProvenanceDTO provenanceDTO = assessmentDTO.getEncounter().getProvenance();
            assessmentDTO.getPregnancyAnc().setProvenance(provenanceDTO);
            String url = String.format(Constants.FETCH_LATEST_OBSERVATION_QUERY, FhirConstants.PREGNANCY.toLowerCase(),
                    Observation.ObservationStatus.PRELIMINARY.name().toLowerCase(), assessmentDTO.getMemberReference());
            Bundle pregnancyBundle = restApiUtil.getBatchRequest(url,
                    fhirBundlePoster.resolveDistrictCode(provenanceDTO.getOrganizationId()));
            if (pregnancyBundle.getEntry().isEmpty()) {
                observation = pregnancyConverter.createPregnancyObservation(pregnancyDetailsDTO);
            } else {
                Observation pregnancyObservation = (Observation) pregnancyBundle.getEntry().getFirst().getResource();
                observation = pregnancyConverter.updatePregnancyObservation(pregnancyObservation, pregnancyDetailsDTO);
            }
            commonConverter.setObservationEncounterAndOrganization(observation, null, encounter);
        }
        return  observation;
    }

    /**
     * Process and create FHIR Location entity based on given
     * screening log details
     *
     * @param assessmentDTO    The assessment details
     *
     * @return Converted FHIR Location entity.
     */
    private Location createLocation(AssessmentDTO assessmentDTO) {
        Location location = null;
        if (!Objects.isNull(assessmentDTO.getAssessmentLocation()) && !assessmentDTO.getAssessmentLocation().isEmpty()) {
            location = new Location();
            location.setStatus(Location.LocationStatus.ACTIVE);
            if (Constants.DOOR_TO_DOOR.equals(assessmentDTO.getAssessmentLocation().get(Constants.ASSESSMENT_LOCATION_TYPE))) {
                CodeableConcept codeableConcept = new CodeableConcept();
                Coding coding = new Coding(LocationPhysicalType.HO.getSystem(), LocationPhysicalType.HO.toCode(),
                        LocationPhysicalType.HO.getDefinition());
                codeableConcept.addCoding(coding);
                location.setPhysicalType(codeableConcept);
            } else if (Constants.CAMP.equals(assessmentDTO.getAssessmentLocation().get(Constants.ASSESSMENT_LOCATION_TYPE))) {
                CodeableConcept codeableConcept = new CodeableConcept();
                Coding coding = new Coding(LocationPhysicalType.WA.getSystem(), LocationPhysicalType.WA.toCode(),
                        LocationPhysicalType.WA.getDefinition());
                codeableConcept.addCoding(coding);
                location.setPhysicalType(codeableConcept);
            }
            location.setManagingOrganization(new
                    Reference(String.format(FhirConstants.ORGANIZATION_ID, assessmentDTO.getEncounter().getProvenance().getOrganizationId())));
        }
        return location;
    }

    /**
     * Process and create FHIR Patient entity based on given
     * screening log details
     *
     * @param assessmentDTO    The screening log details
     * @param patient          The FHIR Patient entity
     * @param relatedPerson    The FHIR Related Person entity
     *
     * @return {@link Observation} Converted FHIR Observation entity.
     */
    private Patient createPatient(AssessmentDTO assessmentDTO, Patient patient, RelatedPerson relatedPerson) {
        spiceConverter.setPatientBioDetails(relatedPerson, assessmentDTO);
        patient = patientConverter.createPatient(patient, assessmentDTO.getBioData(),
                assessmentDTO.getBioMetrics(), assessmentDTO.getBioMetrics().getDateOfBirth());
        patient.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(FhirConstants.ASSESSED);
        patient.setManagingOrganization(new
                Reference(String.format(FhirConstants.ORGANIZATION_ID,
                assessmentDTO.getEncounter().getProvenance().getOrganizationId())));
        patient.setLink(List.of(new Patient.PatientLinkComponent().setOther(
                new Reference(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                        Constants.FORWARD_SLASH, assessmentDTO.getMemberReference())))));
        return patient;
    }

    /**
     * {@inheritDoc}
     */
    public void setObservationDetails(Bundle bundle,
                                       Observation observation,
                                       String identifierUrl, AssessmentDTO assessmentDTO, Patient patient,
                                       RelatedPerson relatedPerson, ProvenanceDTO provenanceDTO) {
        if (Objects.nonNull(observation)) {
            commonConverter.setObservationReference(observation, patient, relatedPerson);
            commonConverter.setObservationDetailsInBundle(bundle, observation, identifierUrl, provenanceDTO);
            if (!observation.hasPerformer() || (observation.hasPerformer() && !observation.getPerformer().stream().map(Reference::getReference).toList().contains(StringUtil.concatString(FhirConstants.ORGANIZATION, Constants.FORWARD_SLASH, assessmentDTO.getEncounter().getProvenance().getOrganizationId())))) {
                observation.addPerformer(new
                        Reference(String.format(FhirConstants.ORGANIZATION_ID, assessmentDTO.getEncounter().getProvenance().getOrganizationId())));
            }
        }
    }

    /**
     * Process and create FHIR bp log observation based on given
     * assessment details
     *
     * @param assessmentDTO    The screening log details
     * @param encounter     The FHIR Encounter entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createBpLogObservation(AssessmentDTO assessmentDTO,
                                               Encounter encounter) {
        Map<String, String> cvdRiskDetails = new HashMap<>();
        Observation observation = null;

        if (Objects.nonNull(assessmentDTO.getBpLog())) {
            if (Objects.isNull(assessmentDTO.getBpLog().getType())) {
                assessmentDTO.getBpLog().setType(Constants.ASSESSMENT_TYPE_ASSESSMENT);
            }
            if (Objects.nonNull(assessmentDTO.getCvdRiskScore())) {
                cvdRiskDetails.put(FhirConstants.CVD_RISK_SCORE,
                        String.valueOf(assessmentDTO.getCvdRiskScore()));
            }
            if (Objects.nonNull(assessmentDTO.getCvdRiskLevel())) {
                cvdRiskDetails.put(FhirConstants.CVD_RISK_LEVEL,
                        assessmentDTO.getCvdRiskLevel());
            }
            if (Objects.nonNull(assessmentDTO.getCvdRiskScoreDisplay())) {
                cvdRiskDetails.put(FhirConstants.CVD_RISK_SCORE_DISPLAY,
                        assessmentDTO.getCvdRiskScoreDisplay());
            }

            observation = bloodPressureConverter.createBloodPressureObservation(assessmentDTO.getBpLog(),
                    assessmentDTO.getAssessmentTakenOn(), cvdRiskDetails);
            commonConverter.setObservationEncounterAndOrganization(observation, null, encounter);
            commonConverter.setObservationText(observation, FhirConstants.BLOOD_PRESSURE);
        }
        return observation;
    }

    /**
     * Process and create FHIR glucose log observation based on given
     * assessment details
     *
     * @param assessmentDTO    The screening log details
     * @param encounter     The FHIR Encounter entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createGlucoseLogObservation(AssessmentDTO assessmentDTO,
                                                    Encounter encounter) {
        Observation observation = null;
        if (Objects.nonNull(assessmentDTO.getGlucoseLog())) {
            observation = bloodGlucoseConverter
                    .createBloodGlucoseObservation(assessmentDTO.getGlucoseLog());
            commonConverter.setObservationEncounterAndOrganization(observation, null, encounter);
            commonConverter.setObservationText(observation, FhirConstants.BLOOD_GLUCOSE);
        }
        return  observation;
    }

    /**
     * Process and create FHIR height observation based on given
     * assessment details
     *
     * @param assessmentDTO    The screening log details
     * @param encounter     The FHIR Encounter entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createHeightObservation(AssessmentDTO assessmentDTO, Encounter encounter) {
        Observation observation = null;
        if (Objects.nonNull(assessmentDTO.getBioMetrics())
                && Objects.nonNull(assessmentDTO.getBioMetrics().getHeight())) {
            observation = commonConverter.createBasicObservation(assessmentDTO.getBioMetrics(),
                    assessmentDTO.getAssessmentTakenOn(), FhirConstants.HEIGHT);
            commonConverter.setObservationEncounterAndOrganization(observation, null, encounter);
            commonConverter.setObservationText(observation, FhirConstants.HEIGHT);
        }
        return  observation;
    }

    /**
     * Process and create FHIR weight observation based on given
     * assessment details
     *
     * @param assessmentDTO    The screening log details
     * @param encounter     The FHIR Encounter entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createWeightObservation(AssessmentDTO assessmentDTO, Encounter encounter) {
        Observation observation = null;
        if (Objects.nonNull(assessmentDTO.getBioMetrics())
                && Objects.nonNull(assessmentDTO.getBioMetrics().getWeight())) {
            observation = commonConverter.createBasicObservation(assessmentDTO.getBioMetrics(),
                    assessmentDTO.getAssessmentTakenOn(), FhirConstants.WEIGHT);
            commonConverter.setObservationEncounterAndOrganization(observation, null, encounter);
            commonConverter.setObservationText(observation, FhirConstants.WEIGHT);
        }
        return  observation;
    }

    /**
     * Process and create FHIR BMI observation based on given
     * assessment details
     *
     * @param assessmentDTO    The screening log details
     * @param encounter     The FHIR Encounter entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createBmiObservation(AssessmentDTO assessmentDTO, Encounter encounter) {
        Observation observation = null;
        if (Objects.nonNull(assessmentDTO.getBioMetrics()) && Objects.nonNull(assessmentDTO.getBioMetrics().getBmi())) {
            observation = commonConverter.createBasicObservation(assessmentDTO.getBioMetrics(),
                    assessmentDTO.getAssessmentTakenOn(), FhirConstants.BMI);
            commonConverter.setObservationEncounterAndOrganization(observation, null, encounter);
            commonConverter.setObservationText(observation, FhirConstants.BMI);
        }
        return  observation;
    }

    /**
     * Process and create FHIR Temperature observation based on given
     * assessment details
     *
     * @param assessmentDTO    The screening log details
     * @param encounter     The FHIR Encounter entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createTemperatureObservation(AssessmentDTO assessmentDTO, Encounter encounter) {
        Observation observation = null;
        if (Objects.nonNull(assessmentDTO.getTemperature())) {
            observation = commonConverter.createBasicObservation(assessmentDTO.getTemperature(),
                    assessmentDTO.getAssessmentTakenOn(), MetaCodeConstants.TEMPERATURE_KEY,
                    FhirConstants.CELSIUS_CODE, FhirConstants.TEMPERATURE, Constants.OBSERVATION_TEMPERATURE);
            commonConverter.setObservationEncounterAndOrganization(observation, null, encounter);
            commonConverter.setObservationText(observation, FhirConstants.TEMPERATURE);
        }
        return  observation;
    }

    /**
     * {@inheritDoc}
     */
    public Observation createSubstanceAbuseObservation(AssessmentDTO assessmentDTO,
                                                       Encounter encounter) {
        Observation observation = null;
        if (Objects.nonNull(assessmentDTO.getSubstanceAbuse()) && !assessmentDTO.getSubstanceAbuse().isEmpty()) {
            if (Objects.nonNull(assessmentDTO.getSubstanceAbuse().get(Constants.OBSERVATION_ID))) {
                Bundle observationBundle = restApiUtil.getBatchRequest(
                        String.format(Constants.OBSERVATION_QUERY_WITH_ID, assessmentDTO.getSubstanceAbuse().get(Constants.OBSERVATION_ID)),
                        fhirBundlePoster.resolveDistrictCode(assessmentDTO.getEncounter().getProvenance().getOrganizationId()));
                if (Objects.nonNull(observationBundle.getEntry()) && !observationBundle.getEntry().isEmpty()) {
                    for (Bundle.BundleEntryComponent entry : observationBundle.getEntry()) {
                        if (entry.getResource() instanceof Observation response) {
                            observation = response;
                            observation.setEffective(new DateTimeType(assessmentDTO.getAssessmentTakenOn()));
                            observation.setComponent(new ArrayList<>());
                            assessmentDTO.getSubstanceAbuse().remove(Constants.OBSERVATION_ID);
                            for (Map.Entry<String, String> data : assessmentDTO.getSubstanceAbuse().entrySet()) {
                                commonConverter.setSuicideOrSubstanceComponent(observation, data);
                                observation.setValue(new StringType(String.valueOf(assessmentDTO.getCageAid())));
                            }
                        }
                    }
                }
            } else {
                observation = commonConverter.createSubstanceAbuseObservation(assessmentDTO.getSubstanceAbuse(),
                        assessmentDTO.getCageAid(), assessmentDTO.getAssessmentTakenOn());
                commonConverter.setObservationEncounterAndOrganization(observation, null, encounter);
                commonConverter.setObservationText(observation, MetaCodeConstants.SUBSTANCE_ABUSE);
            }
        }
        return observation;
    }

    /**
     * {@inheritDoc}
     */
    public Observation createSuicideObservation(AssessmentDTO assessmentDTO,
                                                 Encounter encounter) {
        Observation observation = null;
        if (Objects.nonNull(assessmentDTO.getSuicideScreener()) && !assessmentDTO.getSuicideScreener().isEmpty()) {
            if (Objects.nonNull(assessmentDTO.getSuicideScreener().get(Constants.OBSERVATION_ID))) {
                Bundle observationBundle = restApiUtil.getBatchRequest(
                        String.format(Constants.OBSERVATION_QUERY_WITH_ID, assessmentDTO.getSuicideScreener().get(Constants.OBSERVATION_ID)),
                        fhirBundlePoster.resolveDistrictCode(assessmentDTO.getEncounter().getProvenance().getOrganizationId()));
                if (Objects.nonNull(observationBundle.getEntry()) && !observationBundle.getEntry().isEmpty()) {
                    for (Bundle.BundleEntryComponent entry : observationBundle.getEntry()) {
                        if (entry.getResource() instanceof Observation response) {
                            observation = response;
                            observation.setEffective(new DateTimeType(assessmentDTO.getAssessmentTakenOn()));
                            observation.setComponent(new ArrayList<>());
                            assessmentDTO.getSuicideScreener().remove(Constants.OBSERVATION_ID);
                            for (Map.Entry<String, String> data : assessmentDTO.getSuicideScreener().entrySet()) {
                                    commonConverter.setSuicideOrSubstanceComponent(observation, data);
                                }
                            }
                        }
                }
            } else {
                observation = commonConverter.createSuicideScreenerObservation(assessmentDTO.getSuicideScreener(),
                        assessmentDTO.getAssessmentTakenOn());
                commonConverter.setObservationEncounterAndOrganization(observation, null, encounter);
                commonConverter.setObservationText(observation, MetaCodeConstants.SUICIDAL_SCREENER);
            }
        }
        return  observation;
    }

    /**
     * Resolves the FHIR Patient reference for an external member (one with no householdId).
     *
     * <p>Three cases:
     * <ol>
     *   <li>patientReference is already supplied by the caller → normalise with "Patient/" prefix.</li>
     *   <li>memberId is set (existing member) → look up the RelatedPerson from FHIR and read back
     *       its stored patient link, leaving memberId untouched.</li>
     *   <li>No memberId (brand-new external member) → delegate to
     *       {@link PatientService#setPatientReferenceInEncounterDetails} which creates the Patient
     *       resource and sets both memberId and patientReference.</li>
     * </ol>
     *
     * @param encounter the encounter details to enrich
     * @param bundle    the FHIR transaction bundle for the current request
     */
    private void resolvePatientReferenceForExternalMember(EncounterDetailsDTO encounter, Bundle bundle) {
        if (StringUtils.isNotBlank(encounter.getPatientReference())) {
            if (!encounter.getPatientReference().startsWith(String.valueOf(ResourceType.Patient))) {
                encounter.setPatientReference(StringUtil.concatString(
                        String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH,
                        encounter.getPatientReference()));
            }
            return;
        }
        if (StringUtils.isNotBlank(encounter.getMemberId())) {
            HouseholdMemberDTO member = householdService.getHouseholdMemberById(encounter.getMemberId());
            if (Objects.nonNull(member) && StringUtils.isNotBlank(member.getPatientReference())) {
                encounter.setPatientReference(member.getPatientReference());
            }
        } else {
            patientService.setPatientReferenceInEncounterDetails(encounter, bundle);
        }
    }

    /**
     * Create Assessment in FHIR Encounter
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    private void createAssessment(AssessmentDTO assessmentDTO, Bundle bundle) {
        switch (assessmentDTO.getAssessmentType()) {
            case Constants.ICCM:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getIccm())) {
                    checkAndCloseRmnchDetails(assessmentDTO, bundle);
                    createIccmAssessment(assessmentDTO, bundle);
                    createSummary(assessmentDTO, bundle);
                    assessmentDTO.setReferralTicketType(Constants.ICCM);
                    createReferralTicketForICCM(assessmentDTO, bundle);
                }
                break;
            case Constants.TB:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getTb())) {
                    checkAndCloseRmnchDetails(assessmentDTO, bundle);
                    createTB(assessmentDTO, bundle);
                    if (!Objects.isNull(assessmentDTO.getAssessmentDetails().getTb().getContactTracing())) {
                        createContactTracing(assessmentDTO, bundle);
                    }
                    createSummary(assessmentDTO, bundle);
                    assessmentDTO.setReferralTicketType(Constants.TB);
                    createReferralTicketForTB(assessmentDTO, bundle);
                }
                break;
            case Constants.FAMILY_PLANNING:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getFamilyPlanning())) {
                    checkAndCloseRmnchDetails(assessmentDTO, bundle);
                    createFamilyPlanning(assessmentDTO, bundle);
                    createSummary(assessmentDTO, bundle);
                    assessmentDTO.setReferralTicketType(Constants.FAMILY_PLANNING);
                    createReferralTicket(assessmentDTO, bundle);
                }
                break;
            case Constants.NCD:
                if(Objects.nonNull(assessmentDTO.getAssessmentDetails().getNcd())) {
                    checkAndCloseRmnchDetails(assessmentDTO, bundle);
                    createCommunityNCDAssessment(assessmentDTO.getAssessmentDetails().getNcd(), assessmentDTO, bundle);
                    createSummary(assessmentDTO, bundle);
                    assessmentDTO.setReferralTicketType(Constants.NCD);
                    createReferralTicket(assessmentDTO, bundle);
                }
                break;
            case Constants.CBS:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getCbs())) {
                    assessmentDTO.setReferralTicketType(Constants.CBS);
                    createCBS(assessmentDTO.getAssessmentDetails().getCbs(), assessmentDTO, bundle);
                    boolean isMotherDead = Boolean.TRUE.equals(assessmentDTO.getAssessmentDetails().getCbs().getDeathOfMother());
                    String birthDetails = assessmentDTO.getAssessmentDetails().getCbs().getBirth();
                    boolean hasBirthDetails = Objects.nonNull(assessmentDTO.getAssessmentDetails().getCbs().getBirth());
                    if (isMotherDead) {
                        EncounterDetailsDTO encounterDetails = assessmentDTO.getEncounter();
                        patientService.handlePatientDeath(assessmentDTO.getAssessmentType(), bundle,
                                encounterDetails.getMemberId(), encounterDetails.getId(), encounterDetails.getProvenance());
                    } else if (hasBirthDetails) {
                        patientService.updatePatientStatus(bundle, Boolean.FALSE,
                                assessmentDTO.getEncounter().getProvenance(), assessmentDTO.getEncounter().getPatientId(), null, null);
                        closeAncDetails(assessmentDTO, bundle);
                    }
                    if (Objects.nonNull(birthDetails) && !Constants.STILL_BIRTH.equals(birthDetails) && !isMotherDead) {
                        createFamilyPlanningTicket(assessmentDTO, bundle, assessmentDTO.getAssessmentDetails().getCbs().getDateOfDelivery());
                    }
                }
                break;
            case Constants.OTHER_SYMPTOMS:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getOtherSymptoms())) {
                    checkAndCloseRmnchDetails(assessmentDTO, bundle);
                    createOtherSymptoms(assessmentDTO, bundle);
                    createSummary(assessmentDTO, bundle);
                    assessmentDTO.setReferralTicketType(Constants.ICCM);
                    createReferralTicketForICCM(assessmentDTO, bundle);
                }
                break;
            case Constants.ANC:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getAnc())) {
                    assessmentDTO.setReferralTicketType(Constants.RMNCH);
                    assessmentDTO.setReferralTicketVisitType(Constants.RMNCH_VISIT);
                    createAncVisitNumberVital(assessmentDTO, bundle);
                    createNewAncSectionObservations(assessmentDTO, bundle);
                    createPregnancyInfosVitalsFromAnc(assessmentDTO, bundle);
                    createSummary(assessmentDTO, bundle);
                    createReferralTicketForRMNCH(assessmentDTO, bundle, Boolean.TRUE);
                }
                break;
            case Constants.PNC_MOTHER:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getPncMother())) {
                    createPNCMotherObservation(assessmentDTO, bundle);
                    patientService.updatePatientStatus(bundle, Boolean.FALSE,
                            assessmentDTO.getEncounter().getProvenance(), assessmentDTO.getEncounter().getPatientId(), null, null);
                    fhirAssessmentMapper.createVitalObservation(bundle, assessmentDTO.getEncounter(),
                            Constants.PNC_VISIT_NUMBER, assessmentDTO.getEncounter().getVisitNumber(),
                            assessmentDTO.getEncounter().getPatientReference());
                    assessmentDTO.setReferralTicketType(Constants.RMNCH);
                    assessmentDTO.setReferralTicketVisitType(Constants.RMNCH_VISIT);
                    createSummary(assessmentDTO, bundle);
                    createReferralTicketForRMNCH(assessmentDTO, bundle, Boolean.FALSE);
                    if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getPncMother()) &&
                            Objects.nonNull(assessmentDTO.getAssessmentDetails().getPncMother().getDateOfDelivery())
                            && assessmentDTO.getEncounter().getVisitNumber() == Constants.ONE) {
                        createFamilyPlanningTicket(assessmentDTO, bundle, assessmentDTO.getAssessmentDetails().getPncMother().getDateOfDelivery());
                    }
                }
                break;
            case Constants.PNC_NEONATE:
                PncNeonatalDTO pncNeonatalDTO = assessmentDTO.getAssessmentDetails().getPncNeonatal();
                if (Objects.nonNull(pncNeonatalDTO)) {
                    createPNCNeonatalObservation(assessmentDTO, bundle);
                    if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getPncNeonatal().getCbs())) {
                        createCBS(assessmentDTO.getAssessmentDetails().getPncNeonatal().getCbs(), assessmentDTO, bundle);
                    }
                    assessmentDTO.setReferralTicketType(Constants.RMNCH);
                    assessmentDTO.setReferralTicketVisitType(Constants.RMNCH_VISIT);
                    if (assessmentDTO.getEncounter().getVisitNumber() == Constants.ONE) {
                        fhirAssessmentMapper.createBirthHistory(pncNeonatalDTO.getPncNeonatalSigns(), null,
                                pncNeonatalDTO.getGestationalAge(), assessmentDTO.getEncounter(), bundle);
                    }
                    if (Boolean.TRUE.equals(pncNeonatalDTO.getDeathOfNewborn())) {
                        patientService.updatePatientStatus(bundle, null,
                                assessmentDTO.getEncounter().getProvenance(), assessmentDTO.getEncounter().getPatientId(), Boolean.FALSE, null);
                    }
                    createSummary(assessmentDTO, bundle);
                    createReferralTicketForRMNCH(assessmentDTO, bundle, null);
                }
                break;
            case Constants.PWPROFILE:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getPwProfile())) {
                    createPWProfileAssessment(assessmentDTO, bundle);
                }
                break;
            case Constants.PREGNANCYOUTCOME:
                PregnancyOutcomeDTO po = assessmentDTO.getAssessmentDetails().getPregnancyOutcome();
                if (Objects.nonNull(po)) {
                    if (Objects.nonNull(po.getMaternalDeath())) {
                        patientService.handlePatientDeath(Constants.PREGNANCYOUTCOME, bundle,
                                assessmentDTO.getEncounter().getMemberId(), assessmentDTO.getEncounter().getId(),
                                assessmentDTO.getEncounter().getProvenance());
                    } else if (Objects.nonNull(po.getDeliveryOutcomes())) {
                        patientService.updatePatientStatus(bundle, Boolean.FALSE,
                                assessmentDTO.getEncounter().getProvenance(), assessmentDTO.getEncounter().getPatientId(), null, null);
                        closeAncDetails(assessmentDTO, bundle);
                        Integer liveBirths = po.getDeliveryOutcomes().getLiveBirthNumbers();
                        if (liveBirths != null && liveBirths > 0 && Objects.nonNull(po.getDeliveryOutcomes().getDateOfDelivery())) {
                            createFamilyPlanningTicket(assessmentDTO, bundle, po.getDeliveryOutcomes().getDateOfDelivery());
                        }
                    }
                    createPregnancyOutcomeObservations(assessmentDTO, bundle);
                    createPregnancyInfosVitalsFromPregnancyOutcome(assessmentDTO, bundle);
                    createSummary(assessmentDTO, bundle);
                    assessmentDTO.setReferralTicketType(Constants.RMNCH);
                    assessmentDTO.setReferralTicketVisitType(Constants.RMNCH_VISIT);
                    createReferralTicketForRMNCH(assessmentDTO, bundle, Boolean.FALSE);
                }
                break;
            case Constants.CHILDHOOD_VISIT:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getPncChild())
                        && Objects.nonNull(assessmentDTO.getEncounter())) {
                    PncChildDTO pncChild = assessmentDTO.getAssessmentDetails().getPncChild();
                    if (Objects.nonNull(pncChild.getVisitNo()) && assessmentDTO.getEncounter().getVisitNumber() == 0) {
                        assessmentDTO.getEncounter().setVisitNumber(pncChild.getVisitNo());
                    }
                    String memberId = assessmentDTO.getEncounter().getMemberId();
                    HouseholdMemberDTO householdMemberDTO = null;
                    if (StringUtils.isBlank(memberId)) {
                        Logger.logWarn(StringUtil.concatString(
                                "Household member ID is blank; skipping DOB-based PNC auto-close for encounterId=",
                                String.valueOf(assessmentDTO.getEncounter().getId()), Constants.LOG_ASSESSMENT_TYPE,
                                String.valueOf(assessmentDTO.getAssessmentType())));
                    } else {
                        householdMemberDTO = householdService.getHouseholdMemberById(memberId);
                    }
                    if (Objects.isNull(householdMemberDTO) && StringUtils.isNotBlank(memberId)) {
                        Logger.logWarn(StringUtil.concatString(
                                "Household member not found; skipping DOB-based PNC auto-close for encounterId=",
                                String.valueOf(assessmentDTO.getEncounter().getId()), Constants.LOG_ASSESSMENT_TYPE,
                                String.valueOf(assessmentDTO.getAssessmentType()), Constants.LOG_MEMBER_ID, memberId));
                    }
                    if (Objects.nonNull(householdMemberDTO) && Objects.nonNull(householdMemberDTO.getDateOfBirth()) &&
                            Constants.PNC_VISIT_CLOSE_DAYS <
                            DateUtil.daysSincePast(householdMemberDTO.getDateOfBirth())) {
                        RequestDTO requestDTO = new RequestDTO();
                        requestDTO.setMemberId(assessmentDTO.getEncounter().getMemberId());
                        requestDTO.setEncounterId(assessmentDTO.getEncounter().getId());
                        requestDTO.setProvenance(assessmentDTO.getEncounter().getProvenance());
                        requestDTO.setClosedEncounterType(assessmentDTO.getAssessmentType());
                        requestDTO.setClosedReason(Constants.AUTO_CLOSE_PNC_CHILD_REASON);
                        patientService.closePncNeonateDetails(bundle, requestDTO);
                    }
                    createPNCChildObservation(assessmentDTO, bundle);
                    createSummary(assessmentDTO, bundle);
                    fhirAssessmentMapper.createVitalObservation(bundle, assessmentDTO.getEncounter(),
                            Constants.CHILDHOOD_VISIT_NUMBER, assessmentDTO.getEncounter().getVisitNumber(),
                            assessmentDTO.getEncounter().getPatientReference());
                    assessmentDTO.setReferralTicketType(Constants.CHILDHOOD_VISIT);
                    assessmentDTO.setReferralTicketVisitType(Constants.CHILD_VISIT);
                    createReferralTicketForRMNCH(assessmentDTO, bundle, null);
                }
                break;
            case Constants.EYE_CARE:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails())
                        && hasEyeCarePayload(assessmentDTO.getAssessmentDetails().getEyeCare())) {
                    createEyeCareAssessment(assessmentDTO, bundle);
                    createSummary(assessmentDTO, bundle);
                    assessmentDTO.setReferralTicketType(Constants.EYE_CARE);
                    createReferralTicket(assessmentDTO, bundle);
                }
                break;
            case Constants.CATARACT:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getCataract())) {
                    createCataractAssessment(assessmentDTO, bundle);
                    createSummary(assessmentDTO, bundle);
                    assessmentDTO.setReferralTicketType(Constants.CATARACT);
                    createReferralTicket(assessmentDTO, bundle);
                }
                break;
            case Constants.CHILD_IMMUNIZATION:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getChildImmunization())) {
                    createChildImmunizationAssessment(assessmentDTO, bundle);
                    createSummary(assessmentDTO, bundle);
                    assessmentDTO.setReferralTicketType(Constants.CHILD_IMMUNIZATION);
                    createReferralTicket(assessmentDTO, bundle);
                }
                break;
            case Constants.OTHER_SERVICES:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getOtherServices())) {
                    createOtherServicesAssessment(assessmentDTO, bundle);
                    createSummary(assessmentDTO, bundle);
                    assessmentDTO.setReferralTicketType(Constants.OTHER_SERVICES);
                    createReferralTicket(assessmentDTO, bundle);
                }
                break;
        }
    }

    /**
     * Creates one Immunization resource per historical vaccination entry on the shared assessment
     * Encounter, plus a summary Observation with the vaccinated/missed vaccine name lists.
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    private void createChildImmunizationAssessment(AssessmentDTO assessmentDTO, Bundle bundle) {
        ChildImmunizationDTO childImmunization = assessmentDTO.getAssessmentDetails().getChildImmunization();
        if (Objects.isNull(childImmunization.getVaccinations()) || childImmunization.getVaccinations().isEmpty()) {
            return;
        }
        EncounterDetailsDTO encounter = assessmentDTO.getEncounter();
        List<String> vaccinatedDose = new ArrayList<>();
        List<String> missedDose = new ArrayList<>();
        for (ChildVaccinationDTO vaccination : childImmunization.getVaccinations()) {
            immunisationService.addImmunizationEntry(bundle, encounter.getProvenance(), encounter.getId(),
                    encounter.getPatientReference(), vaccination, vaccinatedDose, missedDose);
        }
        immunisationService.addImmunizationSummaryObservation(bundle, encounter.getId(),
                encounter.getPatientReference(), encounter, vaccinatedDose, missedDose);
    }

    /**
     * Stores other-services screening answers as one Observation with a component per question.
     * Component code.text is the mobile key (osQ1Fever, osQ2Diarrhea, ...) and value is yes/no.
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        FHIR Bundle
     */
    private void createOtherServicesAssessment(AssessmentDTO assessmentDTO, Bundle bundle) {
        OtherServicesDTO otherServices = assessmentDTO.getAssessmentDetails().getOtherServices();
        Map<String, String> screeningQuestions = otherServices.getScreeningQuestions();
        if (Objects.isNull(screeningQuestions) || screeningQuestions.isEmpty()) {
            return;
        }
        Observation observation = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.OTHER_SERVICES, Constants.OTHER_SERVICES);
        List<ObservationComponentComponent> components = new ArrayList<>();
        for (Map.Entry<String, String> answer : screeningQuestions.entrySet()) {
            if (StringUtils.isBlank(answer.getKey()) || StringUtils.isBlank(answer.getValue())) {
                continue;
            }
            fhirAssessmentMapper.createObservationComponent(answer.getValue(), answer.getKey(), components);
        }
        if (components.isEmpty()) {
            return;
        }
        observation.setComponent(components);
        fhirAssessmentMapper.addObservationToBundle(observation, bundle,
                assessmentDTO.getEncounter().getProvenance());
    }

    /**
     * Creates a family planning assessment observation and adds it to the provided FHIR bundle.
     *
     * @param assessmentDTO The AssessmentDTO object that contains the assessment details, including family planning information.
     * @param bundle The FHIR Bundle to which the created observation will be added.
     */
    private void createFamilyPlanning(AssessmentDTO assessmentDTO, Bundle bundle) {
        createFamilyPlanningAssessment(assessmentDTO, bundle);
        FamilyPlanningDTO familyPlanningDTO = assessmentDTO.getAssessmentDetails().getFamilyPlanning();
        if (!Objects.isNull(familyPlanningDTO.getFamilyPlanningMethods()) && !familyPlanningDTO.getFamilyPlanningMethods().isEmpty()) {
            Observation observation = fhirAssessmentMapper.createFamilyPlanningMethodsObservation(
                    familyPlanningDTO.getFamilyPlanningMethods(),
                    assessmentDTO.getEncounter(), Constants.FAMILY_PLANNING_METHODS,
                    null);
            if (!Objects.isNull(observation)) {
                fhirAssessmentMapper.addObservationToBundle(observation, bundle,
                        assessmentDTO.getEncounter().getProvenance());
            }
        }
    }

    /**
     * Create Observation For Family Planning.
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    private void createFamilyPlanningAssessment(AssessmentDTO assessmentDTO, Bundle bundle) {
        Observation familyPlanningObservation = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.FAMILY_PLANNING, Constants.FAMILY_PLANNING);
        FamilyPlanningDTO familyPlanning = assessmentDTO.getAssessmentDetails().getFamilyPlanning();
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();
        fhirAssessmentMapper.createObservationComponent(familyPlanning.getReferral(),
                Constants.REFERRAL, componentComponents);
        fhirAssessmentMapper.createObservationComponent(familyPlanning.getAgeOfLastChild(),
                Constants.AGE_OF_LAST_CHILD, componentComponents);
        fhirAssessmentMapper.createObservationComponent(familyPlanning.getNumberOfLivingChildren(),
                Constants.NUMBER_OF_LIVING_CHILDREN, componentComponents);
        fhirAssessmentMapper.createObservationComponent(familyPlanning.getDesireForChildrenInFuture(),
                Constants.DESIRE_FOR_CHILDREN_IN_FUTURE, componentComponents);
        familyPlanningObservation.setComponent(componentComponents);
        fhirAssessmentMapper.addObservationToBundle(familyPlanningObservation, bundle,
                assessmentDTO.getEncounter().getProvenance());
    }

    /**
     * Creates ANC visit number vital (current payload only; no LMP/EDD/miscarriage).
     */
    private void createAncVisitNumberVital(AssessmentDTO assessmentDTO, Bundle bundle) {
        AncDTO anc = assessmentDTO.getAssessmentDetails().getAnc();
        int visitNumber = (anc.getVisitNo() != null) ? anc.getVisitNo() : assessmentDTO.getEncounter().getVisitNumber();
        fhirAssessmentMapper.createVitalObservation(bundle, assessmentDTO.getEncounter(),
                Constants.ANC_VISIT_NUMBER, visitNumber,
                assessmentDTO.getEncounter().getPatientReference());
    }

    /**
     * Create FHIR Observations for PWPROFILE (pregnant women profiling) assessment.
     * Stores LMP, EDD (from LMP), gravida, parity, ageOfLastChild as patient vitals.
     *
     * @param assessmentDTO Assessment Details with pwProfile
     * @param bundle        FHIR Bundle
     */
    private void createPWProfileAssessment(AssessmentDTO assessmentDTO, Bundle bundle) {
        PwProfileDTO pwProfile = assessmentDTO.getAssessmentDetails().getPwProfile();
        PregnancyDetailsAndHistoryDTO details = pwProfile.getPregnancyDetailsAndHistory();
        if (details == null) {
            return;
        }
        EncounterDetailsDTO encounter = assessmentDTO.getEncounter();
        String patientReference = encounter.getPatientReference();
        if (Objects.nonNull(details.getLmp())) {
            fhirAssessmentMapper.createVitalObservation(bundle, encounter,
                    Constants.LAST_MENSTRUAL_PERIOD, details.getLmp(), patientReference);
            Calendar cal = Calendar.getInstance();
            cal.setTime(details.getLmp());
            cal.add(Calendar.DAY_OF_YEAR, 280);
            Date edd = cal.getTime();
            fhirAssessmentMapper.createVitalObservation(bundle, encounter,
                    Constants.ESTIMATED_DELIVERY_DATE, edd, patientReference);
        }
        if (Objects.nonNull(details.getGravida())) {
            fhirAssessmentMapper.createVitalObservation(bundle, encounter,
                    Constants.GRAVIDA, String.valueOf(details.getGravida().intValue()), patientReference);
        }
        if (Objects.nonNull(details.getParity())) {
            fhirAssessmentMapper.createVitalObservation(bundle, encounter,
                    Constants.PARITY, String.valueOf(details.getParity().intValue()), patientReference);
        }
        if (Objects.nonNull(details.getAgeOfLastChild())) {
            fhirAssessmentMapper.createVitalObservation(bundle, encounter,
                    Constants.AGE_OF_LAST_CHILD, details.getAgeOfLastChild(), patientReference);
        }

        if (Objects.nonNull(details.getPregnancyTest())) {
            fhirAssessmentMapper.createVitalObservation(bundle, encounter,
                    Constants.PREGNANCY_TEST, details.getPregnancyTest(), patientReference);
        }

        if (Objects.nonNull(details.getLivingChildren())) {
            fhirAssessmentMapper.createVitalObservation(bundle, encounter,
                    Constants.NUMBER_OF_LIVING_CHILDREN,
                    String.valueOf(details.getLivingChildren().intValue()), patientReference);
        }
    }

    /**
     * Create Observation For Other symptoms
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    private void createOtherSymptoms(AssessmentDTO assessmentDTO, Bundle bundle) {
        OtherSymptomsDTO otherSymptomsDTO = assessmentDTO.getAssessmentDetails().getOtherSymptoms();
        createFever(assessmentDTO, otherSymptomsDTO.getFever(), bundle);
        //createObservation for otherSymptoms
        if (!Objects.isNull(otherSymptomsDTO.getSignsAndSymptoms())) {
            Observation observation = fhirAssessmentMapper.createSignsObservation(
                    otherSymptomsDTO.getSignsAndSymptoms().getSymptoms(),
                    assessmentDTO.getEncounter(), Constants.SIGNS,
                    otherSymptomsDTO.getSignsAndSymptoms().getOtherConcerningSymptoms());
            if (!Objects.isNull(observation)) {
                fhirAssessmentMapper.addObservationToBundle(observation, bundle,
                        assessmentDTO.getEncounter().getProvenance());
            }
        }
    }


    /**
     * Create Service Request for the Referred Patient
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        FHIR bundle Object
     */
    private void createReferralTicketForICCM(AssessmentDTO assessmentDTO, Bundle bundle) {
        if (Constants.RECOVERED.equalsIgnoreCase(assessmentDTO.getPatientStatus())) {
            RequestDTO requestDTO = getRequestDto(assessmentDTO, Constants.MUAC_UPPER_CASE, Constants.MEDICAL_REVIEW,
                    List.of(Constants.ACTIVE), Constants.RECOVERED);
            requestDTO.setUpdatePriorityStatus(Boolean.TRUE);
            requestDTO.setClosedReason(Constants.RECOVERED);
            patientService.updateReferralTicketByMemberId(requestDTO, bundle);
            if (Objects.nonNull(assessmentDTO.getFollowUp()) &&
                    assessmentDTO.getFollowUp().getEncounterType().equals(assessmentDTO.getReferralTicketType())) {
                requestDTO = getRequestDto(assessmentDTO, assessmentDTO.getFollowUp().getReason(), Constants.ASSESSMENT,
                        null, Constants.RECOVERED);
                requestDTO.setClosedReason(Constants.RECOVERED);
                patientService.updateReferralTicketByMemberId(requestDTO, bundle);
                requestDTO = getRequestDto(assessmentDTO, assessmentDTO.getFollowUp().getReason(),
                        Constants.MEDICAL_REVIEW, List.of(Constants.ACTIVE), Constants.RECOVERED);
                requestDTO.setClosedReason(Constants.RECOVERED);
                requestDTO.setUpdatePriorityStatus(Boolean.TRUE);
                patientService.updateReferralTicketByMemberId(requestDTO, bundle);
            }
        } else if (Constants.ON_TREATMENT.equalsIgnoreCase(assessmentDTO.getPatientStatus())) {
            createReferralTicketForAssessment(assessmentDTO, bundle, null);
        } else if (Constants.REFERRED.equalsIgnoreCase(assessmentDTO.getPatientStatus())) {
            RequestDTO requestDTO = getRequestDto(assessmentDTO, assessmentDTO.getReferredReasons(),
                    Constants.ASSESSMENT, null, Constants.REFERRED);
            requestDTO.setCloseReferralTicket(Boolean.TRUE);
            requestDTO.setClosedReason(Constants.REFERRED);
            patientService.updateReferralTicketByMemberId(requestDTO, bundle);
            createReferralTicketForAssessment(assessmentDTO, bundle, null);
        }
    }

    /**
     * Close ANC tickets for the member
     *
     * @param assessment Assessment Details
     * @param bundle     FHIR bundle Object
     */
    private void closeAncDetails(AssessmentDTO assessment, Bundle bundle) {
        EncounterDetailsDTO encounterDetails = assessment.getEncounter();
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId(encounterDetails.getMemberId());
        requestDTO.setEncounterId(encounterDetails.getId());
        requestDTO.setProvenance(encounterDetails.getProvenance());
        requestDTO.setClosedEncounterType(assessment.getAssessmentType());
        requestDTO.setClosedReason(Constants.AUTO_CLOSE_ANC_REASON);
        patientService.closeAncDetails(bundle, requestDTO);
    }

    /**
     * Create Service Request for the Referred Patient
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        FHIR bundle Object
     */
    private void createReferralTicketForTB(AssessmentDTO assessmentDTO, Bundle bundle) {
        if (Constants.REFERRED.equalsIgnoreCase(assessmentDTO.getPatientStatus())) {
            createReferralTicketForAssessment(assessmentDTO, bundle, null);
        }
    }

    /**
     * Creates a referral ticket for the given assessment if the patient status is marked as "REFERRED".
     *
     * @param assessmentDTO The assessment data transfer object containing the patient's status.
     * @param bundle       The FHIR bundle to which the referral ticket will be added if applicable.
     */
    private void createReferralTicket(AssessmentDTO assessmentDTO, Bundle bundle) {
        if (Constants.REFERRED.equalsIgnoreCase(assessmentDTO.getPatientStatus())) {
            createReferralTicketForAssessment(assessmentDTO, bundle, null);
        }
    }

    /**
     * Create Service Request for the Referred Patient
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        FHIR bundle Object
     */
    private void createReferralTicketForRMNCH(AssessmentDTO assessmentDTO, Bundle bundle, Boolean isPregnant) {
        EncounterDetailsDTO encounter = assessmentDTO.getEncounter();
        String memberId = encounter.getMemberId();
        String encounterId = encounter.getId();
        ProvenanceDTO provenance = encounter.getProvenance();
        String assessmentType = assessmentDTO.getAssessmentType();
        int visitNumber = encounter.getVisitNumber();
        boolean isPncNeonateChildDead = (Constants.PNC_NEONATE.equals(assessmentType) &&
                assessmentDTO.getAssessmentDetails().getPncNeonatal().getDeathOfNewborn());
        if (isPncNeonateChildDead) {
            patientService.handlePatientDeath(assessmentDTO.getAssessmentType(), bundle, memberId, encounterId, provenance);
        } 

         else if (visitNumber == Constants.ONE) {
            handleFirstVisit(bundle, memberId, encounterId, isPregnant, assessmentDTO);
        } else {
            handleSubsequentVisit(assessmentDTO, bundle, isPregnant, visitNumber, assessmentType);
        }
        if (Constants.REFERRED.equalsIgnoreCase(assessmentDTO.getPatientStatus())) {
            createReferralTicketForAssessment(assessmentDTO, bundle, isPregnant);
        }
    }

    /**
     * Close Pnc visits in ANC first Visit and Close
     * Anc visits in PNC first visit
     *
     * @param bundle         Bundle Object
     * @param memberId       MemberId
     * @param encounterId    EncounterId
     * @param assessment     provenanceDetails
     */
    private void handleFirstVisit(Bundle bundle, String memberId, String encounterId, Boolean isPregnant,
                                  AssessmentDTO assessment) {
        PregnancyInfo pregnancyInfo = getPatientVitals(memberId);
        if (Objects.isNull(pregnancyInfo)) {
            Logger.logWarn(StringUtil.concatString(
                    "Pregnancy vitals not found; skipping ANC/PNC auto-close for encounterId=",
                    String.valueOf(encounterId), Constants.LOG_ASSESSMENT_TYPE, String.valueOf(assessment.getAssessmentType()),
                    Constants.LOG_MEMBER_ID, memberId));
        }
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId(memberId);
        requestDTO.setEncounterId(encounterId);
        requestDTO.setProvenance(assessment.getEncounter().getProvenance());
        requestDTO.setClosedEncounterType(assessment.getAssessmentType());
        if (Objects.nonNull(pregnancyInfo) && Constants.ANC.equals(assessment.getAssessmentType()) &&
                (Objects.nonNull(pregnancyInfo.getPncVisitNo()) ||
                Objects.nonNull(pregnancyInfo.getPncMotherMedicalReviewVisitNo()))) {
            requestDTO.setClosedReason(Constants.AUTO_CLOSE_PNC_REASON);
            requestDTO.setAncStarted(Boolean.TRUE);
            patientService.closePncDetails(bundle, requestDTO);
        }

        if (Objects.nonNull(pregnancyInfo) && Constants.PNC_MOTHER.equals(assessment.getAssessmentType()) &&
                (Objects.nonNull(pregnancyInfo.getAncVisitNo()) ||
                Objects.nonNull(pregnancyInfo.getAncMedicalReviewVisitNo()))) {
            requestDTO.setClosedReason(Constants.AUTO_CLOSE_ANC_REASON);
            patientService.closeAncDetails(bundle, requestDTO);
        }
        ReferralDetailsDTO referralDetailsDTO = createReferralDetailsDTOForVisit(assessment, assessment.getEncounter().getVisitNumber(),
                assessment.getAssessmentType());
        patientService.createReferralTicket(referralDetailsDTO, bundle, Boolean.FALSE, Boolean.TRUE, isPregnant);
    }

    /**
     * Close Anc previous visit details and create
     * Referral Ticket
     *
     * @param assessmentType Assessment Type
     * @param bundle         Bundle Object
     * @param isPregnant     Pregnant Details
     * @param visitNumber    Visit count
     */
    private void handleSubsequentVisit(AssessmentDTO assessmentDTO, Bundle bundle, Boolean isPregnant, int visitNumber,
                                       String assessmentType) {
        if (visitNumber > Constants.ZERO) {
            boolean isReferred = Constants.REFERRED.equalsIgnoreCase(assessmentDTO.getPatientStatus());
            boolean isRecovered = Constants.RECOVERED.equals(assessmentDTO.getPatientStatus());
            String ticketStatus = isReferred ? Constants.REFERRED : Constants.RECOVERED;
            RequestDTO requestDTO = getRequestDto(assessmentDTO, null, Constants.ASSESSMENT, null, ticketStatus);
            requestDTO.setClosedReason(isReferred ? Constants.REFERRED : Constants.RMNCH_VISIT_COMPLETED);
            patientService.updateReferralTicketByMemberId(requestDTO, bundle);
            if (isRecovered) {
                requestDTO = getRequestDto(assessmentDTO, null, Constants.MEDICAL_REVIEW, List.of(Constants.ACTIVE),
                        Constants.RECOVERED);
                requestDTO.setClosedReason(Constants.RECOVERED);
                requestDTO.setUpdatePriorityStatus(Boolean.TRUE);
                patientService.updateReferralTicketByMemberId(requestDTO, bundle);
            }
            ReferralDetailsDTO referralDetailsDTO = createReferralDetailsDTOForVisit(assessmentDTO, visitNumber,
                    assessmentType);
            patientService.createReferralTicket(referralDetailsDTO, bundle, Boolean.FALSE, Boolean.TRUE, isPregnant);
        }
    }

    /**
     * Create Family planing referral ticket
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    private void createFamilyPlanningTicket(AssessmentDTO assessmentDTO, Bundle bundle, Date dateOfdelivery) {
        ReferralDetailsDTO referralDetailsDTO = new ReferralDetailsDTO();
        referralDetailsDTO.setPatientStatus(Constants.REFERRED);
        referralDetailsDTO.setProvenance(assessmentDTO.getEncounter().getProvenance());
        referralDetailsDTO.setReferredReason(Constants.FAMILY_PLANNING_CONSULT);
        referralDetailsDTO.setPatientReference(assessmentDTO.getEncounter().getPatientReference());
        referralDetailsDTO.setReferred(Boolean.TRUE);
        referralDetailsDTO.setEncounterType(Constants.FAMILY_PLANNING);
        referralDetailsDTO.setReferredSiteId(assessmentDTO.getEncounter().getProvenance().getOrganizationId());
        referralDetailsDTO.setCurrentPatientStatus(Constants.REFERRED);
        referralDetailsDTO.setEncounterId(assessmentDTO.getId());
        referralDetailsDTO.setCategory(Constants.FAMILY_PLANNING);
        referralDetailsDTO.setMemberId(assessmentDTO.getEncounter().getMemberId());
        referralDetailsDTO.setType(Constants.MEDICAL_REVIEW);
        referralDetailsDTO.setDateOfDelivery(dateOfdelivery);
        patientService.createReferralTicket(referralDetailsDTO, bundle, Boolean.FALSE, Boolean.TRUE, Boolean.FALSE);
    }

    /**
     * Construct ReferralDetailsDTO for create new Ticket
     *
     * @param assessmentDTO  Assessment Details
     * @param visitNumber    VisitNumber
     * @param assessmentType AssessmentType
     * @return ReferralDetailsDTO
     */
    private ReferralDetailsDTO createReferralDetailsDTOForVisit(AssessmentDTO assessmentDTO, int visitNumber,
                                                                String assessmentType) {
        String visitReason = String.format(Constants.RMNCH_VISIT_REASON,
                Constants.RMNCH_VISIT_MAPPING.get(assessmentType), visitNumber);
        ReferralDetailsDTO referralDetailsDTO = getReferralDetailsDTO(assessmentDTO, visitReason, Constants.ASSESSMENT,
                assessmentDTO.getReferralTicketVisitType());
        referralDetailsDTO.setEncounterType(assessmentType);
        referralDetailsDTO.setReferred(Boolean.FALSE);
        referralDetailsDTO.setPatientStatus(Constants.ON_TREATMENT);
        referralDetailsDTO.setCurrentPatientStatus(Constants.ON_TREATMENT);
        return referralDetailsDTO;
    }

    /**
     * Update Previous EncounterDetails
     *
     * @param reason        Ticket reason
     * @param ticketType    Ticket Type
     */
    private RequestDTO getRequestDto(AssessmentDTO assessmentDTO, String reason, String ticketType,
                                     List<String> ticketStatuses, String patientStatus) {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setCategory(
                Objects.isNull(assessmentDTO.getReferralTicketVisitType()) ? assessmentDTO.getReferralTicketType() :
                        StringUtil.concatString(assessmentDTO.getReferralTicketType(), Constants.COMMA,
                                assessmentDTO.getReferralTicketVisitType()));
        requestDTO.setMemberId(assessmentDTO.getEncounter().getMemberId());
        requestDTO.setReason(reason);
        requestDTO.setPatientStatus(patientStatus);
        requestDTO.setClosedEncounterType(assessmentDTO.getAssessmentType());
        requestDTO.setTicketType(ticketType);
        requestDTO.setTicketStatuses(ticketStatuses);
        requestDTO.setProvenance(assessmentDTO.getEncounter().getProvenance());
        requestDTO.setEncounterId(assessmentDTO.getId());
        return requestDTO;
    }

    /**
     * Create referral Ticket for assessment
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle object
     */
    private void createReferralTicketForAssessment(AssessmentDTO assessmentDTO, Bundle bundle, Boolean pregnant) {
        ReferralDetailsDTO referralDetailsDTO = getReferralDetailsDTO(assessmentDTO, null,
                assessmentDTO.getEncounter().isReferred() ? Constants.MEDICAL_REVIEW : Constants.ASSESSMENT,
                assessmentDTO.getReferralTicketType());
        referralDetailsDTO.setEncounterType(assessmentDTO.getAssessmentType());
        patientService.createReferralTicket(referralDetailsDTO, bundle, Boolean.FALSE, Boolean.TRUE, pregnant);
    }

    /**
     * Set ReferralTicket Details Based on assessment Details
     *
     * @param assessmentDTO Assessment Details
     * @return ReferralDetailsDTO
     */
    private ReferralDetailsDTO getReferralDetailsDTO(AssessmentDTO assessmentDTO, String status, String referralType,
                                                     String category) {
        ReferralDetailsDTO referralDetailsDTO = new ReferralDetailsDTO();
        referralDetailsDTO.setPatientStatus(assessmentDTO.getPatientStatus());
        referralDetailsDTO.setProvenance(assessmentDTO.getEncounter().getProvenance());
        referralDetailsDTO.setReferredReason(Objects.isNull(status) ? assessmentDTO.getReferredReasons() : status);
        referralDetailsDTO.setPatientReference(assessmentDTO.getEncounter().getPatientReference());
        referralDetailsDTO.setReferred(assessmentDTO.getEncounter().isReferred());
        if (!Objects.isNull(assessmentDTO.getSummary())) {
            referralDetailsDTO.setReferredSiteId(assessmentDTO.getSummary().getReferredSiteId());
            referralDetailsDTO.setReferralFacilityType(assessmentDTO.getSummary().getReferralFacilityType());
            referralDetailsDTO.setNextVisitDate(assessmentDTO.getSummary().getNextVisitDate());
        }
        referralDetailsDTO.setCurrentPatientStatus(assessmentDTO.getPatientStatus());
        if (Constants.PNC_MOTHER.equals(assessmentDTO.getAssessmentType())) {
            referralDetailsDTO.setDateOfDelivery(
                    assessmentDTO.getAssessmentDetails().getPncMother().getDateOfDelivery());
        }
        if (Constants.TB.equals(assessmentDTO.getAssessmentType())) {
            referralDetailsDTO.setDateOfOnset(assessmentDTO.getAssessmentDetails()
                    .getTb().getTbScreening().getDateOfOnset());
        }
        referralDetailsDTO.setEncounterId(assessmentDTO.getId());
        referralDetailsDTO.setCategory(category);
        referralDetailsDTO.setMemberId(assessmentDTO.getEncounter().getMemberId());
        referralDetailsDTO.setType(referralType);
        return referralDetailsDTO;
    }

    /**
     * Create ICCM assessment for a patient
     *
     * @param assessmentDTO assessment Object
     * @param bundle        Bundle Object
     */
    public void createIccmAssessment(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmDto = assessmentDTO.getAssessmentDetails().getIccm();
        createGeneralSignAndNutritionalStatus(assessmentDTO, bundle);
        createDiarrhoea(assessmentDTO, bundle);
        createFever(assessmentDTO, iccmDto.getFever(), bundle);
        createCough(assessmentDTO, bundle);
    }

    /**
     * Create Summary with fields such as  Notes, isTakenToClinic etc., for Assessment
     *
     * @param assessmentDTO AssessmentDTO object
     * @param bundle        Bundle object
     */
    private void createSummary(AssessmentDTO assessmentDTO, Bundle bundle) {
        if (!Objects.isNull(assessmentDTO.getSummary())) {
            String uuid = fhirUtils.getUniqueId();
            Observation observationSummary = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                    Constants.SUMMARY, Constants.SUMMARY);
            fhirAssessmentMapper.createObservationComponent(assessmentDTO.getSummary().getNotes(), Constants.NOTES,
                    observationSummary.getComponent());
            //set Summary Details
            fhirAssessmentMapper.createObservationComponent(assessmentDTO.getSummary().getIsTakenToClinic(),
                    Constants.IS_TAKEN_TO_CLINIC, observationSummary.getComponent());
            fhirAssessmentMapper.createObservationComponent(assessmentDTO.getSummary().getReferredSite(),
                    Constants.NEAREST_PHU_REFERRED_TO, observationSummary.getComponent());
            fhirAssessmentMapper.createObservationComponent(assessmentDTO.getSummary().getReferralFacilityType(),
                    Constants.REFERRAL_FACILITY_TYPE, observationSummary.getComponent());
            fhirAssessmentMapper.createObservationComponent(assessmentDTO.getSummary().getNextVisitDate(),
                    Constants.NEXT_VISIT_DATE, observationSummary.getComponent());
            fhirAssessmentMapper.createObservationComponent(assessmentDTO.getSummary().getMalnutritionCondition(),
                    Constants.MUAC, observationSummary.getComponent());
            fhirAssessmentMapper.createObservationComponent(assessmentDTO.getSummary().getCoughCondition(),
                    Constants.COUGH, observationSummary.getComponent());
            fhirAssessmentMapper.createObservationComponent(assessmentDTO.getSummary().getFeverCondition(),
                    Constants.FEVER, observationSummary.getComponent());
            fhirAssessmentMapper.createObservationComponent(assessmentDTO.getSummary().getDiarrheaCondition(),
                    Constants.DIARRHOEA, observationSummary.getComponent());
            fhirAssessmentMapper.createObservationComponentWithCodeList(
                    assessmentDTO.getSummary().getMatchedLogicIds(), Constants.MATCHED_LOGIC_IDS,
                    observationSummary.getComponent());
            String summaryUrl = StringUtil.concatString(String.valueOf(ResourceType.Observation),
                    Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
            String fullSummaryUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            fhirUtils.setBundle(summaryUrl, fullSummaryUrl, Bundle.HTTPVerb.POST, observationSummary, bundle,
                    assessmentDTO.getEncounter().getProvenance());
        }
    }

    /**
     * create GeneralSigns and nutritional status for Patient
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        FHIR bundle object
     */
    private void createGeneralSignAndNutritionalStatus(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmDto = assessmentDTO.getAssessmentDetails().getIccm();

        //createObservation for generalDangerSigns
        fhirAssessmentMapper.createObservation(assessmentDTO.getEncounter(),
                Constants.VOMITING, iccmDto.getGeneralDangerSigns().getIsVomiting(),
                Constants.GENERAL_DANGER_SIGNS, bundle);
        fhirAssessmentMapper.createObservation(assessmentDTO.getEncounter(),
                Constants.BREASTFEED, iccmDto.getGeneralDangerSigns().getIsBreastfeed(),
                Constants.GENERAL_DANGER_SIGNS, bundle);
        fhirAssessmentMapper.createObservation(assessmentDTO.getEncounter(),
                Constants.UNUSUAL_SLEEPY, iccmDto.getGeneralDangerSigns().getIsUnusualSleepy(),
                Constants.GENERAL_DANGER_SIGNS, bundle);
        fhirAssessmentMapper.createObservation(assessmentDTO.getEncounter(),
                Constants.CONVULSION,
                iccmDto.getGeneralDangerSigns().getIsConvulsionPastFewDays(),
                Constants.GENERAL_DANGER_SIGNS,
                bundle);

        //createObservation for NutritionalStatus
        fhirAssessmentMapper.createObservation(assessmentDTO.getEncounter(),
                Constants.OEDEMA_OF_BOTH_FEET,
                iccmDto.getNutritionalStatusDetails().getHasOedemaOfBothFeet(),
                Constants.NUTRITIONAL_STATUS,
                bundle);
        fhirAssessmentMapper.createObservation(assessmentDTO.getEncounter(),
                Constants.MUAC_CODE, Constants.NUTRITIONAL_STATUS,
                iccmDto.getNutritionalStatusDetails().getMuacCode(),
                bundle);
    }

    /**
     * Create Observation For Diarrhoea
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    public void createDiarrhoea(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmDto = assessmentDTO.getAssessmentDetails().getIccm();
        String uuidDiarrhoea = fhirUtils.getUniqueId();
        String fullUrlDiarrhoea = StringUtil.concatString(Constants.FHIR_BASE_URL, uuidDiarrhoea);
        String urlDiarrhoea = StringUtil.concatString(String.valueOf(ResourceType.Observation),
                Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuidDiarrhoea);

        Observation observationDiarrhoea = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.DIARRHOEA, Constants.DIARRHOEA);
        if (Objects.nonNull(iccmDto.getDiarrhoea().getIsBloodyDiarrhoea())) {
            fhirAssessmentMapper.createObservationComponent(iccmDto.getDiarrhoea().getIsBloodyDiarrhoea(),
                    Constants.BLOODY_DIARRHOEA, observationDiarrhoea.getComponent());
        }
        if (Objects.nonNull(iccmDto.getDiarrhoea().getNumberOfDaysDiarrhoea())) {
            fhirAssessmentMapper.setQuantityToObservation(observationDiarrhoea,
                    new Quantity(iccmDto.getDiarrhoea().getNumberOfDaysDiarrhoea()),
                    Constants.NO_OF_DAYS_OF_DIARRHOEA
            );
        }
        if (Objects.nonNull(iccmDto.getDiarrhoea().getOrsDispensedStatus())) {
            String orsStatus = iccmDto.getDiarrhoea()
                    .getOrsDispensedStatus()
                    .equalsIgnoreCase(Constants.DISPENSED) ? Constants.COMPLETED : Constants.UNKNOWN;
            observationDiarrhoea.addPartOf(new Reference(createMedicationDispense(bundle, Constants.ORS, assessmentDTO,
                    orsStatus)));
        }
        if (Objects.nonNull(iccmDto.getDiarrhoea().getZincDispensedStatus())) {
            String zincStatus = iccmDto.getDiarrhoea()
                    .getZincDispensedStatus()
                    .equalsIgnoreCase(Constants.DISPENSED) ? Constants.COMPLETED : Constants.UNKNOWN;
            observationDiarrhoea.addPartOf(new Reference(createMedicationDispense(bundle, Constants.ZINC, assessmentDTO,
                    zincStatus)));
        }
        if (Objects.nonNull(iccmDto.getDiarrhoea().getJellyWaterDispensedStatus())) {
            String jellyWaterStatus = iccmDto.getDiarrhoea()
                    .getJellyWaterDispensedStatus()
                    .equalsIgnoreCase(Constants.DISPENSED) ? Constants.COMPLETED : Constants.UNKNOWN;
            observationDiarrhoea.addPartOf(new Reference(createMedicationDispense(bundle, Constants.JELLY_WATER, assessmentDTO,
                    jellyWaterStatus)));
        }
        if (Objects.nonNull(iccmDto.getDiarrhoea().getSssDispensedStatus())) {
            String sssStatus = iccmDto.getDiarrhoea()
                    .getSssDispensedStatus()
                    .equalsIgnoreCase(Constants.DISPENSED) ? Constants.COMPLETED : Constants.UNKNOWN;
            observationDiarrhoea.addPartOf(new Reference(createMedicationDispense(bundle, Constants.SSS, assessmentDTO,
                    sssStatus)));
        }
        if (!Objects.isNull(iccmDto.getDiarrhoea().getDiarrhoeaSigns())) {
            Observation observation = fhirAssessmentMapper.createSignsObservation(
                    iccmDto.getDiarrhoea().getDiarrhoeaSigns(),
                    assessmentDTO.getEncounter(), Constants.SIGNS,
                    iccmDto.getDiarrhoea().getOtherSigns());
            if (!Objects.isNull(observation)) {
                String signReference = fhirAssessmentMapper.addObservationToBundle(observation, bundle,
                        assessmentDTO.getEncounter().getProvenance());
                observationDiarrhoea.addHasMember(new Reference(signReference));
            }
        }
        if (!Objects.isNull(iccmDto.getDiarrhoea().getCbs()) && !Objects.isNull(iccmDto.getDiarrhoea().getCbs().getNotifiableConditions())) {
            Observation observation = fhirAssessmentMapper.createSignsObservation(
                    iccmDto.getDiarrhoea().getCbs().getNotifiableConditions(),
                    assessmentDTO.getEncounter(), Constants.CBS_SIGNS,
                    iccmDto.getDiarrhoea().getCbs().getOtherNotifiableConditions());
            if (!Objects.isNull(observation)) {
                String cbsSignReference = fhirAssessmentMapper.addObservationToBundle(observation, bundle,
                        assessmentDTO.getEncounter().getProvenance());
                observationDiarrhoea.addHasMember(new Reference(cbsSignReference));
            }
        }
        observationDiarrhoea.setValue(new CodeableConcept().setText(
                Boolean.TRUE.equals(iccmDto.getDiarrhoea().getHasDiarrhoea()) ? Constants.YES : Constants.NO));
        fhirUtils.setBundle(urlDiarrhoea, fullUrlDiarrhoea, Bundle.HTTPVerb.POST, observationDiarrhoea, bundle,
                assessmentDTO.getEncounter().getProvenance());
    }

    /**
     * Create Medication Dispense for the patient
     *
     * @param bundle        Bundle Object
     * @param name          Medication Name
     * @param assessmentDTO Assessment Details
     * @return String medicationDispense reference
     */
    private String createMedicationDispense(Bundle bundle, String name, AssessmentDTO assessmentDTO, String status) {
        String uuidMedication = fhirUtils.getUniqueId();
        MedicationDispense medicationDispense = fhirAssessmentMapper.setMedicationDispense(assessmentDTO.getEncounter(), name, status, assessmentDTO.getId());
        String medicationUrl = StringUtil.concatString(String.valueOf(ResourceType.MedicationDispense),
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, uuidMedication);
        String fullMedicationUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuidMedication);
        fhirUtils.setBundle(medicationUrl, fullMedicationUrl, Bundle.HTTPVerb.POST, medicationDispense, bundle,
                assessmentDTO.getEncounter().getProvenance());
        return medicationUrl;
    }

    /**
     * create DiagnosticReport for patient
     *
     * @param bundle        Bundle Object
     * @param name          Diagnosis Name
     * @param assessmentDTO AssessmentDetails
     * @param result        Diagnosis Result
     * @param reference     Observation Reference
     */
    private void createDiagnosticReport(Bundle bundle,
                                        String name,
                                        AssessmentDTO assessmentDTO,
                                        String result,
                                        String reference) {
        String uuid = fhirUtils.getUniqueId();
        DiagnosticReport diagnosticReport = fhirAssessmentMapper.mapDiagnosticReport(name,
                assessmentDTO,
                result,
                reference);
        String diagnosticReportUrl = StringUtil.concatString(String.valueOf(ResourceType.DiagnosticReport),
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                uuid);
        String fullDiagnosticReportUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        fhirUtils.setBundle(diagnosticReportUrl,
                fullDiagnosticReportUrl,
                Bundle.HTTPVerb.POST,
                diagnosticReport,
                bundle,
                assessmentDTO.getEncounter().getProvenance());
    }


    /**
     * Create Observation For Fever
     *
     * @param assessmentDTO Assessment Details
     * @param feverDTO      Fever Details
     * @param bundle        Bundle Object
     */
    public void createFever(AssessmentDTO assessmentDTO, FeverDTO feverDTO, Bundle bundle) {
        String uuid = fhirUtils.getUniqueId();
        Observation observationFever = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.HAS_FEVER,
                Constants.FEVER);
        if (Objects.nonNull(feverDTO.getRdtTest())) {
            createDiagnosticReport(bundle, Constants.RDT_TEST, assessmentDTO, feverDTO.getRdtTest(),
                    StringUtil.concatString(String.valueOf(ResourceType.Observation),
                            Constants.FORWARD_SLASH,
                            Constants.FHIR_BASE_URL,
                            uuid));
        }
        if (Objects.nonNull(feverDTO.getNoOfDaysOfFever())) {
            fhirAssessmentMapper.setQuantityToObservation(observationFever,
                    new Quantity(feverDTO.getNoOfDaysOfFever()),
                    Constants.NO_OF_DAYS_OF_FEVER
            );
        }
        if (Objects.nonNull(feverDTO.getAct())) {
            String actStatus = feverDTO.getAct().equalsIgnoreCase(Constants.DISPENSED) ?
                    Constants.COMPLETED : Constants.UNKNOWN;
            observationFever.addPartOf(new Reference(createMedicationDispense(bundle,
                    Constants.ACT,
                    assessmentDTO,
                    actStatus)));
        }
        if (Objects.nonNull(feverDTO.getTemperature())) {
            Quantity quantityMap = new Quantity();
            quantityMap.setValue(feverDTO.getTemperature());
            quantityMap.setSystem(Constants.TEMPERATURE_SYSTEM);
            quantityMap.setUnit(Constants.TEMPERATURE_UNIT);
            quantityMap.setCode(Constants.TEMPERATURE_CODE);
            fhirAssessmentMapper.setQuantityToObservation(observationFever,
                    quantityMap,
                    Constants.TEMPERATURE
            );
        }
        observationFever.setValue(new CodeableConcept().setText(
                Boolean.TRUE.equals(feverDTO.getHasFever()) ? Constants.YES : Constants.NO));
        if (!Objects.isNull(feverDTO.getCbs()) && !Objects.isNull(feverDTO.getCbs().getNotifiableConditions())) {
            Observation observation = fhirAssessmentMapper.createSignsObservation(
                    feverDTO.getCbs().getNotifiableConditions(),
                    assessmentDTO.getEncounter(), Constants.CBS_SIGNS,
                    feverDTO.getCbs().getOtherNotifiableConditions());
            if (!Objects.isNull(observation)) {
                String cbsSignReference = fhirAssessmentMapper.addObservationToBundle(observation, bundle,
                        assessmentDTO.getEncounter().getProvenance());
                observationFever.addHasMember(new Reference(cbsSignReference));
            }
        }
        String feverUrl = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, uuid);
        String fullFeverUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        fhirUtils.setBundle(feverUrl, fullFeverUrl, Bundle.HTTPVerb.POST, observationFever, bundle,
                assessmentDTO.getEncounter().getProvenance());
    }


    /**
     * Create Observation For Cough
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    public void createCough(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmDto = assessmentDTO.getAssessmentDetails().getIccm();
        String uuid = fhirUtils.getUniqueId();
        Observation observationCough = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.COUGH_OR_DIFFICULT_BREATHING,
                Constants.COUGH);
        if (Objects.nonNull(iccmDto.getCough().getNoOfDaysOfCough())) {
            fhirAssessmentMapper.setQuantityToObservation(observationCough,
                    new Quantity(iccmDto.getCough().getNoOfDaysOfCough()),
                    Constants.NO_OF_DAYS_OF_COUGH
            );
        }
        if (Objects.nonNull(iccmDto.getCough().getBreathPerMinute())) {
            fhirAssessmentMapper.setQuantityToObservation(observationCough,
                    new Quantity(iccmDto.getCough().getBreathPerMinute()),
                    Constants.BREATH_PER_MINUTE
            );
        }
        if (Objects.nonNull(iccmDto.getCough().getAmoxicillin())) {
            String amoxicillinStatus = iccmDto.getCough()
                    .getAmoxicillin()
                    .equalsIgnoreCase(Constants.DISPENSED) ? Constants.COMPLETED : Constants.UNKNOWN;
            observationCough.addPartOf(new Reference(createMedicationDispense(bundle, Constants.AMOXICILLIN,
                    assessmentDTO, amoxicillinStatus)));
        }
        if (Objects.nonNull(iccmDto.getCough().getChestInDrawing())) {
            fhirAssessmentMapper.createObservationComponent(iccmDto.getCough().getChestInDrawing(),
                    Constants.CHEST_DRAWING,
                    observationCough.getComponent());
        }
        observationCough.setValue(new CodeableConcept().setText(
                Boolean.TRUE.equals(iccmDto.getCough().getHasCough()) ? Constants.YES : Constants.NO));
        String coughUrl = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, uuid);
        String fullCoughUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);

        fhirUtils.setBundle(coughUrl,
                fullCoughUrl,
                Bundle.HTTPVerb.POST,
                observationCough,
                bundle,
                assessmentDTO.getEncounter().getProvenance());
    }

    /**
     * Create Observation For TB
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    private void createTB(AssessmentDTO assessmentDTO, Bundle bundle) {
        Observation tbObservation = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.TB, Constants.TB);
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();
        fhirAssessmentMapper.createObservationComponent(assessmentDTO.getAssessmentDetails().getTb().getTbScreening().getHasCough(),
                Constants.HAS_COUGH,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(assessmentDTO.getAssessmentDetails().getTb().getTbScreening().getHasCoughLastedLonger(),
                Constants.COUGH_LASTED_THAN_2_WEEKS,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(assessmentDTO.getAssessmentDetails().getTb().getTbScreening().getHasNightSweats(),
                Constants.HAS_NIGHT_SWEATS,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(assessmentDTO.getAssessmentDetails().getTb().getTbScreening().getHasFever(),
                Constants.HAS_FEVER,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(assessmentDTO.getAssessmentDetails().getTb().getTbScreening().getHasWeightLoss(),
                Constants.WEIGHT_LOSS,
                componentComponents);
        tbObservation.setComponent(componentComponents);
        fhirAssessmentMapper.addObservationToBundle(tbObservation, bundle,
                assessmentDTO.getEncounter().getProvenance());
    }

    /**
     * Creates FHIR Observation resources related to contact tracing based on the provided assessment details.
     * This method extracts relevant information from the given {@code assessmentDTO} and uses it to build one or more
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    private void createContactTracing(AssessmentDTO assessmentDTO, Bundle bundle) {
        Observation contactTracingObservation = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.CONTACT_TRACING, Constants.CONTACT_TRACING);
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();
        fhirAssessmentMapper.createObservationComponent(assessmentDTO.getAssessmentDetails().getTb().getContactTracing().getSleepLocation(),
                Constants.SLEEP_LOCATION,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(assessmentDTO.getAssessmentDetails().getTb().getContactTracing().getRelationshipToIC(),
                Constants.RELATION_TO_IC,
                componentComponents);
        if (!Objects.isNull(assessmentDTO.getAssessmentDetails().getTb().getContactTracing().getOtherRelationshipIC())) {
            fhirAssessmentMapper.createObservationComponent(assessmentDTO.getAssessmentDetails().getTb().getContactTracing().getOtherRelationshipIC(),
                    Constants.OTHER_RELATION_TO_IC,
                    componentComponents);
        }
        fhirAssessmentMapper.createObservationComponent(assessmentDTO.getAssessmentDetails().getTb().getContactTracing().getHasPreviouslyTreatedForTB(),
                Constants.HAS_PREVIOUSLY_TREATED_TB,
                componentComponents);
        contactTracingObservation.setComponent(componentComponents);
        fhirAssessmentMapper.addObservationToBundle(contactTracingObservation, bundle,
                assessmentDTO.getEncounter().getProvenance());
        patientService.updateTBContactTracingStatus(assessmentDTO.getEncounter().getMemberId(), assessmentDTO.getEncounter().getProvenance(), bundle, Constants.NO);
    }

    /**
     * Creates a community NCD (Non-Communicable Disease) assessment by processing
     * the signs and symptoms data from the provided assessment DTO and adding relevant
     * observations to the provided FHIR bundle.
     *
     * @param ncddto       The NCD data transfer object containing the community NCD details.
     * @param assessmentDTO The assessment data transfer object containing NCD-related signs and symptoms.
     * @param bundle       The FHIR bundle to which the observations will be added.
     */
    private void createCommunityNCDAssessment(NCDDTO ncddto, AssessmentDTO assessmentDTO, Bundle bundle) {
        normalizeNcdForCommunity(ncddto);
        createCommunityNCD(ncddto, assessmentDTO, bundle);
        SymptomsLogDTO symptomsLog = ncddto.getSymptomsLog();
        if (Objects.nonNull(symptomsLog) && Objects.nonNull(symptomsLog.getNcdSymptoms())
                && !symptomsLog.getNcdSymptoms().isEmpty()) {
            Observation observation = fhirAssessmentMapper.createSignsObservation(symptomsLog.getNcdSymptoms(),
                    assessmentDTO.getEncounter(), Constants.SIGNS,
                    symptomsLog.getNewWorseningSymptoms());
            if (!Objects.isNull(observation)) {
                fhirAssessmentMapper.addObservationToBundle(observation, bundle,
                        assessmentDTO.getEncounter().getProvenance());
            }
        }
        createNcdNestedEyeCareIfPresent(ncddto, assessmentDTO, bundle);
    }

    /**
     * Creates a community NCD (Non-Communicable Disease) assessment by generating various
     * observations based on the NCD details from the provided NCD DTO and assessment DTO,
     * and adds them to the provided FHIR bundle.
     *
     * @param ncddto       The NCD data transfer object containing detailed NCD-related information.
     * @param assessmentDTO The assessment data transfer object containing encounter details.
     * @param bundle       The FHIR bundle to which the observations will be added.
     */
    private void createCommunityNCD(NCDDTO ncddto, AssessmentDTO assessmentDTO, Bundle bundle) {
        Observation ncdObservation = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.NCD, Constants.NCD);
        List<ObservationComponentComponent> componentComponents = buildNcdSummaryObservationComponents(ncddto);
        addCommunityNcdVitalObservations(ncddto, assessmentDTO, bundle);
        createCommunityNcdBmiObservations(ncddto, assessmentDTO, bundle);
        fhirAssessmentMapper.createObservationComponent(ncddto.getBpLog().getIsRegularSmoker(),
                Constants.IS_SMOKER, componentComponents);
        ncdObservation.setComponent(componentComponents);
        fhirAssessmentMapper.addObservationToBundle(ncdObservation, bundle,
                assessmentDTO.getEncounter().getProvenance());
    }

    private List<ObservationComponentComponent> buildNcdSummaryObservationComponents(NCDDTO ncddto) {
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();
        BpLogDTO bpLog = ncddto.getBpLog();
        fhirAssessmentMapper.createObservationComponent(bpLog.getHeight(), Constants.HEIGHT, componentComponents,
                Constants.CM);
        fhirAssessmentMapper.createObservationComponent(bpLog.getWeight(), Constants.WEIGHT, componentComponents,
                Constants.KG);
        fhirAssessmentMapper.createObservationComponent(bpLog.getBmi(), Constants.BMI, componentComponents,
                Constants.KGM2);
        return componentComponents;
    }

    private void addCommunityNcdVitalObservations(NCDDTO ncddto, AssessmentDTO assessmentDTO, Bundle bundle) {
        EncounterDetailsDTO encounter = assessmentDTO.getEncounter();
        String patientReference = encounter.getPatientReference();
        BpLogDTO bpLog = ncddto.getBpLog();
        fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.HEIGHT, bpLog.getHeight(),
                patientReference);
        fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.WEIGHT, bpLog.getWeight(),
                patientReference);
        fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.BMI, bpLog.getBmi(), patientReference);
        fhirAssessmentMapper.createBPVitalObservation(bundle, encounter, Constants.BP, bpLog, patientReference);
        addCommunityNcdGlucoseVitals(ncddto, bundle, encounter, patientReference);
        addCommunityNcdSymptomsVitals(ncddto, bundle, encounter, patientReference);
        addCommunityNcdBpLogVitals(ncddto, bundle, encounter, patientReference);
        addCommunityNcdRiskAndReferralVitals(ncddto, bundle, encounter, patientReference);
    }

    private void addCommunityNcdGlucoseVitals(NCDDTO ncddto, Bundle bundle, EncounterDetailsDTO encounter,
                                              String patientReference) {
        GlucoseLogDTO glucoseLog = ncddto.getGlucoseLog();
        if (Objects.isNull(glucoseLog)) {
            return;
        }
        fhirAssessmentMapper.createBGVitalObservation(bundle, encounter, Constants.BG, glucoseLog, patientReference);
        fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.MEDICATION_FREQUENCY_BG,
                glucoseLog.getMedicationFrequencyBg(), patientReference);
        addCommunityNcdStringVitalIfPresent(bundle, encounter, patientReference, Constants.DIAGNOSED_GLUCOSE,
                glucoseLog.getDiagnosedGlucose());
        addCommunityNcdStringVitalIfPresent(bundle, encounter, patientReference,
                Constants.DIAGNOSED_GLUCOSE_MEDICATION, glucoseLog.getDiagnosedGlucoseMedication());
    }

    private void addCommunityNcdSymptomsVitals(NCDDTO ncddto, Bundle bundle, EncounterDetailsDTO encounter,
                                                String patientReference) {
        SymptomsLogDTO symptomsLog = ncddto.getSymptomsLog();
        if (Objects.isNull(symptomsLog)) {
            return;
        }
        fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.COMPLIANCE,
                symptomsLog.getCompliance(), patientReference);
        addCommunityNcdStringVitalIfPresent(bundle, encounter, patientReference, Constants.HAS_SYMPTOMS,
                symptomsLog.getHasSymptoms());
        addCommunityNcdStringVitalIfPresent(bundle, encounter, patientReference, Constants.NCD_SYMPTOMS_MEDICATION,
                symptomsLog.getNcdSymptomsMedication());
    }

    private void addCommunityNcdBpLogVitals(NCDDTO ncddto, Bundle bundle, EncounterDetailsDTO encounter,
                                              String patientReference) {
        BpLogDTO bpLog = ncddto.getBpLog();
        if (Objects.isNull(bpLog)) {
            return;
        }
        fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.MEDICATION_FREQUENCY_BP,
                bpLog.getMedicationFrequencyBp(), patientReference);
        addCommunityNcdStringVitalIfPresent(bundle, encounter, patientReference, Constants.DIAGNOSED_BP,
                bpLog.getDiagnosedBP());
        addCommunityNcdStringVitalIfPresent(bundle, encounter, patientReference, Constants.DIAGNOSED_BP_MEDICATION,
                bpLog.getDiagnosedBPMedication());
    }

    private void addCommunityNcdRiskAndReferralVitals(NCDDTO ncddto, Bundle bundle, EncounterDetailsDTO encounter,
                                                       String patientReference) {
        if (Objects.nonNull(ncddto.getCvdRiskLevel()) && !ncddto.getCvdRiskLevel().isEmpty()) {
            fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.CVD_RISK_LEVEL,
                    ncddto.getCvdRiskLevel(), patientReference);
        }
        if (Objects.nonNull(ncddto.getCvdRiskScore()) && ncddto.getCvdRiskScore() != 0) {
            fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.CVD_RISK_SCORE,
                    ncddto.getCvdRiskScore(), patientReference);
        }
        addCommunityNcdStringVitalIfPresent(bundle, encounter, patientReference, Constants.NCD_REFERRAL_FACILITY_TYPE,
                ncddto.getReferralFacilityType());
    }

    private void addCommunityNcdStringVitalIfPresent(Bundle bundle, EncounterDetailsDTO encounter,
                                                      String patientReference, String vitalType, String value) {
        if (StringUtils.isNotBlank(value)) {
            fhirAssessmentMapper.createVitalObservation(bundle, encounter, vitalType, value, patientReference);
        }
    }

    private void createCommunityNcdBmiObservations(NCDDTO ncddto, AssessmentDTO assessmentDTO, Bundle bundle) {
        BpLogDTO bpLog = ncddto.getBpLog();
        if (Objects.nonNull(bpLog.getBmi())) {
            persistCommunityNcdBmiObservation(bpLog.getHeight(), bpLog.getWeight(), bpLog.getBmi(), assessmentDTO, bundle);
            return;
        }
        if (Objects.nonNull(bpLog.getHeight())) {
            createCommunityNcdBmiFromHeightAndFetchedWeight(bpLog, assessmentDTO, bundle);
            return;
        }
        if (Objects.nonNull(bpLog.getWeight())) {
            createCommunityNcdBmiFromWeightAndFetchedHeight(bpLog, assessmentDTO, bundle);
        }
    }

    private void createCommunityNcdBmiFromHeightAndFetchedWeight(BpLogDTO bpLog, AssessmentDTO assessmentDTO,
                                                                Bundle bundle) {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId(assessmentDTO.getEncounter().getMemberId());
        requestDTO.setType(Constants.WEIGHT);
        Map<String, Double> weightResponse = medicalReviewANCService.getPatientWeight(requestDTO);
        if (weightResponse.isEmpty()) {
            return;
        }
        Double weight = weightResponse.get(Constants.WEIGHT);
        Double bmi = CommonUtils.calculateBMI(bpLog.getHeight(), weight);
        fhirAssessmentMapper.createVitalObservation(bundle, assessmentDTO.getEncounter(), Constants.BMI, bmi,
                assessmentDTO.getEncounter().getPatientReference());
        persistCommunityNcdBmiObservation(bpLog.getHeight(), weight, bmi, assessmentDTO, bundle);
    }

    private void createCommunityNcdBmiFromWeightAndFetchedHeight(BpLogDTO bpLog, AssessmentDTO assessmentDTO,
                                                                 Bundle bundle) {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId(assessmentDTO.getEncounter().getMemberId());
        requestDTO.setType(Constants.HEIGHT);
        Map<String, Double> heightResponse = tbMedicalReviewService.getPatientHeight(requestDTO);
        if (heightResponse.isEmpty()) {
            return;
        }
        Double height = heightResponse.get(Constants.HEIGHT);
        Double bmi = CommonUtils.calculateBMI(height, bpLog.getWeight());
        fhirAssessmentMapper.createVitalObservation(bundle, assessmentDTO.getEncounter(), Constants.BMI, bmi,
                assessmentDTO.getEncounter().getPatientReference());
        persistCommunityNcdBmiObservation(height, bpLog.getWeight(), bmi, assessmentDTO, bundle);
    }

    private void persistCommunityNcdBmiObservation(Double height, Double weight, Double bmi,
                                                     AssessmentDTO assessmentDTO, Bundle bundle) {
        ObservationDTO observationDTO = new ObservationDTO();
        observationDTO.setHeight(height);
        observationDTO.setWeight(weight);
        observationDTO.setBmi(bmi);
        observationDTO.setEncounter(assessmentDTO.getEncounter());
        patientService.createBMIObservation(observationDTO, bundle);
    }

    private void normalizeNcdForCommunity(NCDDTO ncd) {
        if (Objects.isNull(ncd)) {
            return;
        }
        if (Objects.isNull(ncd.getBpLog())) {
            ncd.setBpLog(new BpLogDTO());
        }
        BiometricDTO biometric = ncd.getBiometric();
        if (Objects.nonNull(biometric)) {
            if (Objects.nonNull(biometric.getHeight())) {
                ncd.getBpLog().setHeight(biometric.getHeight());
            }
            if (Objects.nonNull(biometric.getWeight())) {
                ncd.getBpLog().setWeight(biometric.getWeight());
            }
            if (Objects.nonNull(biometric.getBmi())) {
                ncd.getBpLog().setBmi(biometric.getBmi());
            }
        }
        if (Objects.isNull(ncd.getSymptomsLog())) {
            ncd.setSymptomsLog(new SymptomsLogDTO());
        }
    }

    private void createNcdNestedEyeCareIfPresent(NCDDTO ncddto, AssessmentDTO assessmentDTO, Bundle bundle) {
        if (Objects.isNull(ncddto) || Objects.isNull(ncddto.getEyeCare()) || !hasNcdNestedEyeCarePayload(ncddto.getEyeCare())) {
            return;
        }
        AssessmentDetailsDTO details = assessmentDTO.getAssessmentDetails();
        EyeCareDTO previous = details.getEyeCare();
        details.setEyeCare(ncddto.getEyeCare());
        try {
            createEyeCareAssessment(assessmentDTO, bundle);
        } finally {
            details.setEyeCare(previous);
        }
    }

    private void normalizeEyeCareAssessmentDetails(AssessmentDTO assessmentDTO) {
        if (Objects.isNull(assessmentDTO) || Objects.isNull(assessmentDTO.getAssessmentDetails())) {
            return;
        }
        AssessmentDetailsDTO details = assessmentDTO.getAssessmentDetails();
        EyeCareSectionDTO eyeCareSection = details.getEyeCareSection();
        if (Objects.isNull(eyeCareSection)) {
            return;
        }
        if (Objects.isNull(details.getEyeCare()) && Objects.nonNull(eyeCareSection.getEyeCare())) {
            details.setEyeCare(eyeCareSection.getEyeCare());
        }
        if ((Objects.isNull(details.getGeneralInformation()) || details.getGeneralInformation().isEmpty())
                && Objects.nonNull(eyeCareSection.getGeneralInformation())
                && !eyeCareSection.getGeneralInformation().isEmpty()) {
            details.setGeneralInformation(eyeCareSection.getGeneralInformation());
        }
    }

    private boolean hasEyeCarePayload(EyeCareDTO eyeCare) {
        if (Objects.isNull(eyeCare)) {
            return false;
        }
        if (StringUtils.isNotBlank(eyeCare.getReferPlace())) {
            return true;
        }
        if (Objects.nonNull(eyeCare.getEyeTestOutcomes()) && !eyeCare.getEyeTestOutcomes().isEmpty()) {
            return true;
        }
        return StringUtils.isNotBlank(eyeCare.getTypeOfFrame()) || StringUtils.isNotBlank(eyeCare.getTypeOfGlass())
                || StringUtils.isNotBlank(eyeCare.getHaveTheGlassesBeenSold())
                || StringUtils.isNotBlank(eyeCare.getFirstTimeUser()) || StringUtils.isNotBlank(eyeCare.getGlassPower());
    }

    private boolean hasNcdNestedEyeCarePayload(EyeCareDTO eyeCare) {
        return hasEyeCarePayload(eyeCare);
    }

    /**
     * Create Observation For CBS
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    private void createCBS(CBSDTO cbsdto, AssessmentDTO assessmentDTO, Bundle bundle) {
        String uuidCbs = fhirUtils.getUniqueId();
        String fullUrlCbs = StringUtil.concatString(Constants.FHIR_BASE_URL, uuidCbs);
        String urlCbs = StringUtil.concatString(String.valueOf(ResourceType.Observation),
                Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuidCbs);

        Observation observationCbs = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.CBS, Constants.CBS);
        if (Objects.nonNull(cbsdto.getBirth())) {
            fhirAssessmentMapper.createObservationComponent(cbsdto.getBirth(),
                    Constants.BIRTH, observationCbs.getComponent());
        }
        if (!Objects.isNull(cbsdto.getNotifiableConditions())) {
            Observation observation = fhirAssessmentMapper.createSignsObservation(
                    cbsdto.getNotifiableConditions(),
                    assessmentDTO.getEncounter(), Constants.CBS_SIGNS,
                    cbsdto.getOtherNotifiableConditions());
            if (!Objects.isNull(observation)) {
                String cbsSignReference = fhirAssessmentMapper.addObservationToBundle(observation, bundle,
                        assessmentDTO.getEncounter().getProvenance());
                observationCbs.addHasMember(new Reference(cbsSignReference));
            }
        }
        if (!Objects.isNull(cbsdto.getDateOfDelivery())) {
            fhirAssessmentMapper.createVitalObservation(bundle, assessmentDTO.getEncounter(),
                    Constants.DATE_OF_DELIVERY, cbsdto.getDateOfDelivery(),
                    assessmentDTO.getEncounter().getPatientReference());
        }
        fhirUtils.setBundle(urlCbs, fullUrlCbs, Bundle.HTTPVerb.POST, observationCbs, bundle,
                assessmentDTO.getEncounter().getProvenance());
    }

    /**
     * Creates patient-vitals Observations for the five pregnancyInfos fields (previousPregnancyComplications,
     * pregnantWomanExistingIllness, pregnantWomanOnTreatment, highRiskPregnantWoman, gapsInAnc) so they are
     * returned in fetch-synced-data pregnancyInfos. Each list is stored as valueCodeableConcept (one Coding per item).
     *
     * @param assessmentDTO Assessment Details with anc
     * @param bundle        FHIR Bundle
     */
    private void createPregnancyInfosVitalsFromAnc(AssessmentDTO assessmentDTO, Bundle bundle) {
        AncDTO anc = assessmentDTO.getAssessmentDetails().getAnc();
        if (anc == null) {
            return;
        }
        MedicalHistoryPhysicalExaminationDTO medical = anc.getMedicalHistoryPhysicalExamination();
        AncSummaryDTO summary = anc.getSummary();
        EncounterDetailsDTO encounter = assessmentDTO.getEncounter();
        String patientRef = encounter.getPatientReference();
        if (medical != null) {
            addPregnancyInfoVitalIfNonEmpty(bundle, encounter, patientRef,
                    medical.getPreviousPregnancyComplications(), Constants.PREVIOUS_PREGNANCY_COMPLICATIONS);
            // Before: empty/null lists were skipped, leaving stale observations from prior ANC visits.
            // Now: always upsert so that when a new ANC assessment clears these fields, the old
            // FHIR Observation is overwritten with an empty value instead of retaining stale data.
            upsertPregnancyInfoListVital(bundle, encounter, patientRef,
                    medical.getPregnantWomanExistingIllness(), Constants.PREGNANT_WOMAN_EXISTING_ILLNESS);
            upsertPregnancyInfoListVital(bundle, encounter, patientRef,
                    medical.getPregnantWomanOnTreatment(), Constants.PREGNANT_WOMAN_ON_TREATMENT);
        }
        if (summary != null && summary.getHighRiskPregnantWoman() != null) {
            String highRiskJson = toJsonString(summary.getHighRiskPregnantWoman());
            // Before: empty/null strings were skipped, leaving stale observations from prior ANC visits.
            // Now: always upsert so the old observation is cleared when the new value is empty.
            upsertPregnancyInfoStringVital(bundle, encounter, patientRef, highRiskJson, Constants.HIGH_RISK_PREGNANT_WOMAN);
        } else if (medical != null) {
            upsertPregnancyInfoStringVital(bundle, encounter, patientRef,
                    toJsonString(medical.getHighRiskPregnantWoman()), Constants.HIGH_RISK_PREGNANT_WOMAN);
        }
        if (summary != null && summary.getGapsInAnc() != null) {
            upsertPregnancyInfoStringVital(bundle, encounter, patientRef,
                    toJsonString(summary.getGapsInAnc()), Constants.GAPS_IN_ANC);
        } else if (medical != null) {
            upsertPregnancyInfoStringVital(bundle, encounter, patientRef,
                    toJsonString(medical.getGapsInAnc()), Constants.GAPS_IN_ANC);
        }
    }

    private void addPregnancyInfoVitalIfNonEmpty(Bundle bundle, EncounterDetailsDTO encounter, String patientRef,
                                                 List<String> list, String observationType) {
        if (list != null && !list.isEmpty()) {
            fhirAssessmentMapper.createVitalObservation(bundle, encounter, observationType, list, patientRef);
        }
    }

    /**
     * Always upserts a pregnancy-info list vital, even when the list is empty/null.
     * Before: addPregnancyInfoVitalIfNonEmpty skipped empty lists, so stale observations from
     * prior ANC visits persisted and were returned on fetch-synced-data.
     * Now: passes through to createVitalObservation which will find the existing preliminary
     * observation (if any) and overwrite it — clearing the value when the list is empty.
     */
    private void upsertPregnancyInfoListVital(Bundle bundle, EncounterDetailsDTO encounter, String patientRef,
                                              List<String> list, String observationType) {
        fhirAssessmentMapper.createVitalObservation(bundle, encounter, observationType,
                Objects.requireNonNullElse(list, Collections.emptyList()), patientRef);
    }

    /**
     * Always upserts a pregnancy-info string vital, even when the value is blank/null.
     * Before: addPregnancyInfoVitalIfNonEmpty skipped blank values, so stale observations from
     * prior ANC visits persisted and were returned on fetch-synced-data.
     * Now: passes through to createVitalObservation which will find the existing preliminary
     * observation (if any) and overwrite it — clearing the value when blank.
     */
    private void upsertPregnancyInfoStringVital(Bundle bundle, EncounterDetailsDTO encounter, String patientRef,
                                                String value, String observationType) {
        fhirAssessmentMapper.createVitalObservation(bundle, encounter, observationType,
                Objects.requireNonNullElse(value, ""), patientRef);
    }

    private String toJsonString(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return new ObjectMapper().writeValueAsString(value);
        } catch (JacksonException _) {
            return null;
        }
    }

    /**
     * Creates FHIR Observations for Pregnancy Outcome sections (abortion, delivery, maternal death, newborn details).
     */
    private void createPregnancyOutcomeObservations(AssessmentDTO assessmentDTO, Bundle bundle) {
        PregnancyOutcomeDTO po = assessmentDTO.getAssessmentDetails().getPregnancyOutcome();
        if (po == null) {
            return;
        }
        EncounterDetailsDTO encounter = assessmentDTO.getEncounter();
        ProvenanceDTO provenance = encounter.getProvenance();
        fhirAssessmentMapper.createPregnancyOutcomeAbortionObservation(encounter, po.getAbortion(), bundle, provenance);
        fhirAssessmentMapper.createPregnancyOutcomeDeliveryObservation(encounter, po.getDeliveryOutcomes(), bundle, provenance);
        fhirAssessmentMapper.createPregnancyOutcomeMaternalDeathObservation(encounter, po.getMaternalDeath(), bundle, provenance);
        fhirAssessmentMapper.createPregnancyOutcomeNewbornObservations(encounter, po.getNewbornDetails(), bundle, provenance);
        if (po.getAncServicesBirthPreparedness() != null) {
            fhirAssessmentMapper.createAncBirthPreparednessObservation(encounter, po.getAncServicesBirthPreparedness(), bundle, provenance);
        }
    }

    /**
     * Creates patient-vitals Observations for PregnancyInfo fields from Pregnancy Outcome so they are returned in fetch-synced-data.
     */
    private void createPregnancyInfosVitalsFromPregnancyOutcome(AssessmentDTO assessmentDTO, Bundle bundle) {
        PregnancyOutcomeDTO po = assessmentDTO.getAssessmentDetails().getPregnancyOutcome();
        if (po == null) {
            return;
        }
        EncounterDetailsDTO encounter = assessmentDTO.getEncounter();
        String patientRef = encounter.getPatientReference();
        if (po.getDeliveryOutcomes() != null) {
            var deliveryOutcomes = po.getDeliveryOutcomes();
            if (deliveryOutcomes.getDateOfDelivery() != null) {
                fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.DATE_OF_DELIVERY,
                        deliveryOutcomes.getDateOfDelivery(), patientRef);
            }
            Boolean isDeliveryAtHome = Constants.HOME.equalsIgnoreCase(deliveryOutcomes.getPlaceOfDelivery());
            fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.IS_DELIVERY_AT_HOME,
                    isDeliveryAtHome, patientRef);
            int stillbirths = Objects.requireNonNullElse(deliveryOutcomes.getStillbirthNumbers(), 0);
            int liveBirths = Objects.requireNonNullElse(deliveryOutcomes.getLiveBirthNumbers(), 0);
            fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.NO_OF_NEONATES,
                    stillbirths + liveBirths, patientRef);
            addPregnancyInfoVitalIfNonEmpty(bundle, encounter, patientRef,
                    deliveryOutcomes.getComplicationsDuringDelivery(), Constants.COMPLICATIONS_DURING_DELIVERY);
        }
        if (po.getAbortion() != null && po.getAbortion().getTypeOfAbortion() != null) {
            fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.TYPE_OF_ABORTION,
                    po.getAbortion().getTypeOfAbortion(), patientRef);
        }
    }

    /**
     * Creates FHIR Observations for all ANC sections (vaccination, danger signs, medical history, point of care, birth preparedness, bmiCategory).
     */
    private void createNewAncSectionObservations(AssessmentDTO assessmentDTO, Bundle bundle) {
        AncDTO anc = assessmentDTO.getAssessmentDetails().getAnc();
        EncounterDetailsDTO encounter = assessmentDTO.getEncounter();
        ProvenanceDTO provenance = encounter.getProvenance();
        fhirAssessmentMapper.createAncVaccinationObservation(encounter, anc.getVaccinationAndSupplements(), bundle, provenance);
        fhirAssessmentMapper.createAncDangerSignsObservation(encounter, anc.getDangerSignsRiskIdentification(), bundle, provenance);
        fhirAssessmentMapper.createAncMedicalHistoryObservation(encounter, anc.getMedicalHistoryPhysicalExamination(), bundle, provenance);
        fhirAssessmentMapper.createAncPointOfCareObservation(encounter, anc.getPointOfCareInvestigations(), bundle, provenance);
        fhirAssessmentMapper.createAncBirthPreparednessObservation(encounter, anc.getAncServicesBirthPreparedness(), bundle, provenance);
        fhirAssessmentMapper.createAncBmiCategoryObservation(encounter, anc.getBmiCategory(), bundle, provenance);
    }

    /**
     * Creates ANC observation.
     *
     * @param assessment Assessment Details
     * @param bundle     Bundle Object
     */
    private void createPNCMotherObservation(AssessmentDTO assessment, Bundle bundle) {
        PncMotherDTO pnc = assessment.getAssessmentDetails().getPncMother();
        if (pnc == null) {
            return;
        }
        addPregnancyHistoryVitals(assessment, bundle, pnc);
        addVisitOnePncVitals(assessment, bundle, pnc);
        Observation pncObservation = fhirAssessmentMapper.setObservation(assessment.getEncounter(),
                Constants.PNC, Constants.PNC);
        if (Boolean.TRUE.equals(pnc.getChlorhexidine())) {
            createMedicationDispense(bundle, Constants.CHLORHEXIDINE, assessment, Constants.COMPLETED);
        }
        pncObservation.setComponent(createComponentsForPncMother(pnc));
        fhirAssessmentMapper.addObservationToBundle(pncObservation, bundle,
                assessment.getEncounter().getProvenance());
        addMaternalHealthObservation(assessment, bundle, pnc, pncObservation);
        addPostpartumContraceptionObservation(assessment, bundle, pnc, pncObservation);
        addPncMotherSignsObservation(assessment, bundle, pnc, pncObservation);
    }

    private void addPregnancyHistoryVitals(AssessmentDTO assessment, Bundle bundle, PncMotherDTO pnc) {
        PncMotherDTO.PregnancyHistory history = pnc.getPregnancyHistory();
        if (history == null) {
            return;
        }
        String patientRef = assessment.getEncounter().getPatientReference();
        EncounterDetailsDTO encounter = assessment.getEncounter();
        if (history.getGravida() != null) {
            fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.GRAVIDA,
                    String.valueOf(history.getGravida()), patientRef);
        }
        if (history.getParity() != null) {
            fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.PARITY,
                    String.valueOf(history.getParity()), patientRef);
        }
        if (history.getLivingChildren() != null) {
            fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.NUMBER_OF_LIVING_CHILDREN,
                    String.valueOf(history.getLivingChildren()), patientRef);
        }
    }

    private void addVisitOnePncVitals(AssessmentDTO assessment, Bundle bundle, PncMotherDTO pnc) {
        if (assessment.getEncounter().getVisitNumber() != Constants.ONE) {
            return;
        }
        String patientRef = assessment.getEncounter().getPatientReference();
        EncounterDetailsDTO encounter = assessment.getEncounter();
        fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.NO_OF_NEONATES,
                Objects.isNull(pnc.getNoOfNeonates()) ? Constants.ZERO : pnc.getNoOfNeonates(), patientRef);
        fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.NEONATE_PATIENT_ID,
                pnc.getNeonatePatientId(), patientRef);
        fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.DATE_OF_DELIVERY,
                pnc.getDateOfDelivery(), patientRef);
        fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.PNC_CREATED_DATE,
                encounter.getProvenance().getModifiedDate(), patientRef);
        if (pnc.getNeonateOutcome() != null) {
            fhirAssessmentMapper.createVitalObservation(bundle, encounter, Constants.NEONATE_OUTCOME,
                    pnc.getNeonateOutcome(), patientRef);
        }
    }

    private void addMaternalHealthObservation(AssessmentDTO assessment, Bundle bundle, PncMotherDTO pnc,
                                               Observation pncObservation) {
        PncMotherDTO.MaternalHealthAssessment mh = pnc.getMaternalHealthAssessment();
        if (mh == null) {
            return;
        }
        Observation maternalObservation = fhirAssessmentMapper.setObservation(assessment.getEncounter(),
                Constants.MATERNAL_HEALTH_ASSESSMENT, Constants.MATERNAL_HEALTH_ASSESSMENT);
        List<ObservationComponentComponent> mhComponents = maternalObservation.getComponent();
        addMaternalHealthComponents(mh, mhComponents);
        if (mhComponents.isEmpty()) {
            return;
        }
        String maternalRef = fhirAssessmentMapper.addObservationToBundle(maternalObservation, bundle,
                assessment.getEncounter().getProvenance());
        pncObservation.addHasMember(new Reference(maternalRef));
    }

    private void addMaternalHealthComponents(PncMotherDTO.MaternalHealthAssessment mh,
                                             List<ObservationComponentComponent> mhComponents) {
        fhirAssessmentMapper.createObservationComponent(mh.getGdmPatient(), Constants.GDM_PATIENT, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getDmPatient(), Constants.DM_PATIENT, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getHtnPatient(), Constants.HTN_PATIENT, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getOnTreatmentHtnEclampsia(), Constants.ON_TREATMENT_HTN_ECLAMPSIA, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getOnTreatmentDmGdm(), Constants.ON_TREATMENT_DM_GDM, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getEclampsia(), Constants.ECLAMPSIA, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getBloodSugar(), Constants.BLOOD_SUGAR, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getRandomBloodSugarUnit(), Constants.RANDOM_BLOOD_SUGAR_UNIT, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getFastingBloodSugarUnit(), Constants.FASTING_BLOOD_SUGAR_UNIT, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getHemoglobinUnit(), Constants.HEMOGLOBIN_UNIT, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getWeightUnit(), Constants.WEIGHT_UNIT, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getSystolic(), Constants.SYSTOLIC, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getDiastolic(), Constants.DIASTOLIC, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getSystolicUnit(), Constants.SYSTOLIC_UNIT, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getDiastolicUnit(), Constants.DIASTOLIC_UNIT, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getPulse(), Constants.PULSE, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getPulseUnit(), Constants.PULSE_UNIT, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getTemperatureUnit(), Constants.TEMPERATURE_UNIT_KEY, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getEdema(), Constants.EDEMA, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getVitaminAConsumed(), Constants.VITAMIN_A_CONSUMED, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getUrinaryBilirubin(), Constants.URINARY_BILIRUBIN, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getUrinaryAlbumin(), Constants.URINARY_ALBUMIN, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getIfaTabletsProvided(), Constants.IFA_TABLETS_PROVIDED, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getIfaTabletsConsumed(), Constants.IFA_TABLETS_CONSUMED, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getCalciumTabletsProvided(), Constants.CALCIUM_TABLETS_PROVIDED, mhComponents);
        fhirAssessmentMapper.createObservationComponent(mh.getCalciumTabletsConsumed(), Constants.CALCIUM_TABLETS_CONSUMED, mhComponents);
        if (mh.getRandomBloodSugar() != null) {
            fhirAssessmentMapper.createObservationComponent(String.valueOf(mh.getRandomBloodSugar()), Constants.RANDOM_BLOOD_SUGAR, mhComponents);
        }
        if (mh.getHemoglobin() != null) {
            fhirAssessmentMapper.createObservationComponent(String.valueOf(mh.getHemoglobin()), Constants.HEMOGLOBIN, mhComponents);
        }
        if (mh.getWeight() != null) {
            fhirAssessmentMapper.createObservationComponent(String.valueOf(mh.getWeight()), Constants.WEIGHT, mhComponents);
        }
        if (mh.getTemperature() != null) {
            fhirAssessmentMapper.createObservationComponent(String.valueOf(mh.getTemperature()), Constants.TEMPERATURE, mhComponents);
        }
        if (mh.getDaysSinceDelivery() != null) {
            fhirAssessmentMapper.createObservationComponent(String.valueOf(mh.getDaysSinceDelivery()), Constants.DAYS_SINCE_DELIVERY, mhComponents);
        }
        fhirAssessmentMapper.createObservationComponentWithCodeList(mh.getPostpartumDangerSigns(), Constants.POSTPARTUM_DANGER_SIGNS, mhComponents);
    }

    private void addPostpartumContraceptionObservation(AssessmentDTO assessment, Bundle bundle, PncMotherDTO pnc,
                                                        Observation pncObservation) {
        PncMotherDTO.PostpartumContraception fp = pnc.getPostpartumContraception();
        if (fp == null || fp.getFamilyPlanningMethods() == null || fp.getFamilyPlanningMethods().isBlank()) {
            return;
        }
        Observation fpObservation = fhirAssessmentMapper.setObservation(assessment.getEncounter(),
                Constants.FAMILY_PLANNING_METHODS, Constants.FAMILY_PLANNING_METHODS);
        fhirAssessmentMapper.createObservationComponent(fp.getFamilyPlanningMethods(), Constants.FAMILY_PLANNING_METHODS,
                fpObservation.getComponent());
        String fpRef = fhirAssessmentMapper.addObservationToBundle(fpObservation, bundle,
                assessment.getEncounter().getProvenance());
        pncObservation.addHasMember(new Reference(fpRef));
    }

    private void addPncMotherSignsObservation(AssessmentDTO assessment, Bundle bundle, PncMotherDTO pnc,
                                              Observation pncObservation) {
        if (pnc.getPncMotherSigns() == null || pnc.getPncMotherSigns().isEmpty()) {
            return;
        }
        Observation observation = fhirAssessmentMapper.createSignsObservation(pnc.getPncMotherSigns(),
                assessment.getEncounter(), Constants.SIGNS, pnc.getOtherSigns());
        if (observation == null) {
            return;
        }
        String signReference = fhirAssessmentMapper.addObservationToBundle(observation, bundle,
                assessment.getEncounter().getProvenance());
        pncObservation.addHasMember(new Reference(signReference));
    }

    /**
     * Creates a ANC observation.
     *
     * @param assessment Assessment Details
     * @param bundle     Bundle Object
     */
    private void createPNCNeonatalObservation(AssessmentDTO assessment, Bundle bundle) {
        PncNeonatalDTO pnc = assessment.getAssessmentDetails().getPncNeonatal();
        Observation pncObservation = fhirAssessmentMapper.setObservation(assessment.getEncounter(),
                Constants.PNC_NEONATE, Constants.PNC_NEONATE);
        pncObservation.setComponent(createComponentsForPncNeonatal(pnc));
        String refUrl = fhirAssessmentMapper.addObservationToBundle(pncObservation, bundle,
                assessment.getEncounter().getProvenance());
        if (!Objects.isNull(pnc.getPncNeonatalSigns()) && !pnc.getPncNeonatalSigns().isEmpty()) {
            Observation observation =
                    fhirAssessmentMapper.createSignsObservation(pnc.getPncNeonatalSigns(),
                            assessment.getEncounter(), Constants.SIGNS,
                            pnc.getOtherSigns());
            if (!Objects.isNull(observation)) {
                String signReference = fhirAssessmentMapper.addObservationToBundle(observation, bundle,
                        assessment.getEncounter().getProvenance());
                pncObservation.addHasMember(new Reference(signReference));
            }
        }
    }

    /**
     * Creates a PNC child observation.
     *
     * @param assessment Assessment Details
     * @param bundle     Bundle Object
     */
    private void createPNCChildObservation(AssessmentDTO assessment, Bundle bundle) {
        PncChildDTO pnc = assessment.getAssessmentDetails().getPncChild();
        Observation pncObservation = fhirAssessmentMapper.setObservation(assessment.getEncounter(),
                Constants.CHILDHOOD, Constants.CHILDHOOD);
        pncObservation.setComponent(createComponentsForPncChild(pnc));
        fhirAssessmentMapper.addObservationToBundle(pncObservation, bundle,
                assessment.getEncounter().getProvenance());
    }

    /**
     * Creates a list of components to observation for PNC Mother.
     *
     * @param pnc Anc Details
     * @return List<ObservationComponentComponent>
     */
    private List<ObservationComponentComponent> createComponentsForPncMother(PncMotherDTO pnc) {
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(pnc.getDateOfDelivery(),
                Constants.DATE_OF_DELIVERY,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getNoOfNeonates(),
                Constants.NO_OF_NEONATES,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getChlorhexidine(),
                Constants.CHLORHEXIDINE,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getFatherPresent(),
                Constants.FATHER_PRESENT,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getExclusivelyBreastfeeding(),
                Constants.EXCLUSIVELY_BREASTFEEDING,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getSleepsUnderBedNet(),
                Constants.SLEEPS_UNDER_BED_NET,
                componentComponents);
        try {
            ObjectMapper mapper = new ObjectMapper();
            if (pnc.getPncIllness() != null && !pnc.getPncIllness().isEmpty()) {
                fhirAssessmentMapper.createObservationComponentJsonValue(
                        mapper.writeValueAsString(pnc.getPncIllness()),
                        Constants.PNC_COMPONENT_PNC_ILLNESS, componentComponents);
            }
            if (pnc.getMotherRisks() != null && !pnc.getMotherRisks().isEmpty()) {
                fhirAssessmentMapper.createObservationComponentJsonValue(
                        mapper.writeValueAsString(pnc.getMotherRisks()),
                        Constants.PNC_COMPONENT_MOTHER_RISKS, componentComponents);
            }
            if (pnc.getPncGaps() != null && !pnc.getPncGaps().isEmpty()) {
                fhirAssessmentMapper.createObservationComponentJsonValue(
                        mapper.writeValueAsString(pnc.getPncGaps()),
                        Constants.PNC_COMPONENT_PNC_GAPS, componentComponents);
            }
        } catch (JacksonException _) {
            throw new ServicesException(1005);
        }
        return componentComponents;
    }

    /**
     * Creates a list of components to observation for PNC Neonatal.
     *
     * @param pnc PNC Details
     * @return List<ObservationComponentComponent>
     */
    private List<ObservationComponentComponent> createComponentsForPncNeonatal(PncNeonatalDTO pnc) {
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(pnc.getDeathOfNewborn(),
                Constants.DEATH_OF_NEW_BORN,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getLowBirthWeight(),
                Constants.LOW_BIRTH_WEIGHT,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getNewbornReferredToSBCU(),
                Constants.NEWBORN_REFERRED_TO_SBCU,
                componentComponents);
        return componentComponents;
    }

    /**
     * Creates a list of components to observation for PNC Child.
     *
     * @param pnc PNC Details
     * @return List<ObservationComponentComponent>
     */
    private List<ObservationComponentComponent> createComponentsForPncChild(PncChildDTO pnc) {
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(pnc.getVisitNo(),
                Constants.VISIT_NO, componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getCongenitalDefect(),
                Constants.CONGENITAL_DEFECT, componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getWeight(),
                Constants.CHILDHOOD_WEIGHT, componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getChildReferral(),
                Constants.CHILD_REFERRAL, componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getChildReferralFacilityType(),
                Constants.CHILD_REFERRAL_FACILITY_TYPE, componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getChildFeedLast24Hrs(),
                Constants.CHILD_FEED_LAST_24_HRS, componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getOtherChildFeed(),
                Constants.OTHER_CHILD_FEED, componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getHrsBreastFed(),
                Constants.HRS_BREAST_FED, componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getAnyIllness(),
                Constants.ANY_ILLNESS, componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getChildIllnessType(),
                Constants.CHILD_ILLNESS_TYPE, componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getMonthAdditionalFeedGiven(),
                Constants.MONTH_ADDITIONAL_FEED_GIVEN, componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getChildBreastFeeding(),
                Constants.CHILD_BREAST_FEEDING, componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getAdditionalFood24Hrs(),
                Constants.ADDITIONAL_FOOD_24_HRS, componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getReceivedVaccine(),
                Constants.RECEIVED_VACCINE, componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getDewormingMedicine(),
                Constants.DERWORMING_MEDICINE, componentComponents);
        return componentComponents;
    }

    /**
     * Check and close RMNCH details
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle object
     */
    public void checkAndCloseRmnchDetails(AssessmentDTO assessmentDTO, Bundle bundle) {
        String memberId = assessmentDTO.getEncounter().getMemberId();
        String encounterId = assessmentDTO.getEncounter().getId();
        String assessmentType = assessmentDTO.getAssessmentType();
        if (StringUtils.isBlank(memberId)) {
            Logger.logWarn(StringUtil.concatString(
                    "Household member ID is blank; skipping RMNCH auto-close for encounterId=",
                    String.valueOf(encounterId), Constants.LOG_ASSESSMENT_TYPE, String.valueOf(assessmentType)));
            return;
        }
        HouseholdMemberDTO householdMemberDTO = householdService.getHouseholdMemberById(memberId);
        if (Objects.isNull(householdMemberDTO)) {
            Logger.logWarn(StringUtil.concatString(
                    "Household member not found; skipping DOB-based RMNCH auto-close for encounterId=",
                    String.valueOf(encounterId), Constants.LOG_ASSESSMENT_TYPE, String.valueOf(assessmentType),
                    Constants.LOG_MEMBER_ID, memberId));
        }
        Date dateOfBirth = Objects.nonNull(householdMemberDTO) ? householdMemberDTO.getDateOfBirth() : null;
        PregnancyInfo pregnancyInfo = getPatientVitals(memberId);
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setProvenance(assessmentDTO.getEncounter().getProvenance());
        requestDTO.setMemberId(memberId);
        requestDTO.setEncounterId(encounterId);
        requestDTO.setClosedEncounterType(assessmentType);
        if (Objects.nonNull(dateOfBirth) &&
                Constants.CHILD_VISIT_CLOSE_DAYS < DateUtil.daysSincePast(dateOfBirth)) {
            requestDTO.setClosedReason(Constants.AUTO_CLOSE_CHILHOOD_REASON);
            patientService.closeChildhoodDetails(bundle, requestDTO);
        }
        if (Objects.nonNull(dateOfBirth) &&
                Constants.PNC_VISIT_CLOSE_DAYS < DateUtil.daysSincePast(dateOfBirth)) {
            requestDTO.setClosedReason(Constants.AUTO_CLOSE_PNC_CHILD_REASON);
            patientService.closePncNeonateDetails(bundle, requestDTO);
        }
        if (Objects.isNull(pregnancyInfo)) {
            Logger.logWarn(StringUtil.concatString(
                "Pregnancy vitals not found; skipping PNC-mother auto-close for memberId=",
                String.valueOf(assessmentDTO.getEncounter().getMemberId())));
        }
        Date pncDeliveryDate = null;
        if (Objects.nonNull(pregnancyInfo)) {
            if (Objects.nonNull(pregnancyInfo.getDateOfDelivery())) {
                pncDeliveryDate = pregnancyInfo.getDateOfDelivery();
            } else {
                pncDeliveryDate = pregnancyInfo.getPncCreatedDate();
            }
        }
        if (Objects.nonNull(pncDeliveryDate) &&
                Constants.PNC_VISIT_CLOSE_DAYS < DateUtil.daysSincePast(pncDeliveryDate)) {
            requestDTO.setClosedReason(Constants.AUTO_CLOSE_PNC_MOTHER_REASON);
            patientService.closePncDetails(bundle, requestDTO);
        }
    }

    /**
     * Get patient vitals information from member
     *
     * @param memberId - member Id
     * @return Pregnancy Info map
     */
    private PregnancyInfo getPatientVitals(String memberId) {
        RequestDTO request = new RequestDTO();
        request.setMemberId(memberId);
        return patientService.getPatientVitals(request);
    }

    /**
     * Creates Provisional treatment plan for a patient.
     *
     * @param assessmentDto
     * @return TreatmentPlanResponseDTO
     */
    public TreatmentPlanResponseDTO createProvisionalTreatmentPlan(AssessmentDTO assessmentDto) {
        CarePlan patientTreatmentPlan = patientTreatmentPlanService.getCarePlanForPatient(assessmentDto.getMemberReference());
        TreatmentPlanDTO treatmentPlanDTO = new TreatmentPlanDTO();

        List<String> details = new ArrayList<>();
        if (!Objects.isNull(patientTreatmentPlan)) {
            patientTreatmentPlan.getActivity().forEach(
                   activityComponent ->  details.add(activityComponent.getDetail().getCode().getText())
            );
        }
        TreatmentPlanResponseDTO response = new TreatmentPlanResponseDTO();
        if (!Objects.isNull(patientTreatmentPlan) && (details.contains(Constants.FREQUENCY_BP_CHECK) || details.contains(Constants.FREQUENCY_BG_CHECK))) {
            if (!Objects.isNull(assessmentDto.getBpLog()) && details.contains(Constants.FREQUENCY_BP_CHECK)) {
                Date nextBpDate = patientTreatmentPlanService.updateNextVisitDateForPatient(assessmentDto.getMemberReference(),assessmentDto.getPatientId(), Constants.FREQUENCY_BP_CHECK, patientTreatmentPlan, assessmentDto.getEncounter().getProvenance(), assessmentDto.getAssessmentTakenOn());
                treatmentPlanDTO.setNextBpAssessmentDate(nextBpDate);
            }
            if (!Objects.isNull(assessmentDto.getGlucoseLog())
                    && (!Objects.isNull(assessmentDto.getGlucoseLog().getGlucoseValue())
                    || !Objects.isNull(assessmentDto.getGlucoseLog().getHba1c()))
                    && details.contains(Constants.FREQUENCY_BG_CHECK)) {
                Date nextBgDate = patientTreatmentPlanService.updateNextVisitDateForPatient(assessmentDto.getMemberReference(),assessmentDto.getPatientId(), Constants.FREQUENCY_BG_CHECK, patientTreatmentPlan, assessmentDto.getEncounter().getProvenance(), assessmentDto.getAssessmentTakenOn());
                treatmentPlanDTO.setNextBgAssessmentDate(nextBgDate);
            }
        }

        if (Constants.ASSESSMENT.equals(assessmentDto.getType())
                && (Objects.isNull(patientTreatmentPlan) || Objects.equals(CarePlan.CarePlanStatus.DRAFT, patientTreatmentPlan.getStatus()))
                && ((StringUtils.isNotBlank(assessmentDto.getCvdRiskLevel()) && !new HashSet<>(details).containsAll(List.of(Constants.FREQUENCY_BP_CHECK, Constants.FREQUENCY_BG_CHECK, Constants.FREQUENCY_HBA1C_CHECK, Constants.FREQUENCY_MEDICAL_REVIEW)))
                || (Objects.nonNull(assessmentDto.getPregnancyAnc()) && !new HashSet<>(details).containsAll(List.of(Constants.FREQUENCY_MEDICAL_REVIEW, Constants.FREQUENCY_CHO_CHECK))))) {
            boolean isPregnancyAnc = Objects.isNull(assessmentDto.getPregnancyAnc()) ? false : true;
            treatmentPlanDTO.setBGDefaultFrequency((!Objects.isNull(assessmentDto.getGlucoseLog()) &&
                    !Objects.isNull(assessmentDto.getGlucoseLog().getGlucoseValue())));
            treatmentPlanDTO.setHba1c(!Objects.isNull(assessmentDto.getGlucoseLog()) && (!Objects.isNull(assessmentDto.getGlucoseLog().getGlucoseValue())
                    || !Objects.isNull(assessmentDto.getGlucoseLog().getHba1c())) ? Boolean.TRUE : Boolean.FALSE);
            treatmentPlanDTO.setPregnancyAnc(isPregnancyAnc);
            treatmentPlanDTO.setCvdRiskLevel(assessmentDto.getCvdRiskLevel());
            treatmentPlanDTO.setProvenance(assessmentDto.getEncounter().getProvenance());
            treatmentPlanDTO.setMemberReference(assessmentDto.getMemberReference());
            treatmentPlanDTO.setPatientReference(Objects.isNull(assessmentDto.getPatientReference()) ?
                    assessmentDto.getPatientId() : assessmentDto.getPatientReference());
            treatmentPlanDTO.setFrequencies(spiceServiceApiInterface.getFrequencies(CommonUtil.getAuthToken(), CommonUtil.getClient()));
            response = patientTreatmentPlanService.createProvisionalPlan(treatmentPlanDTO, null, Objects.isNull(patientTreatmentPlan) ? null : patientTreatmentPlan, details);
        }
        assessmentDto.setNextBgAssessmentDate(treatmentPlanDTO.getNextBgAssessmentDate());
        assessmentDto.setNextBpAssessmentDate(treatmentPlanDTO.getNextBpAssessmentDate());
        assessmentDto.setNextMedicalReviewDate(treatmentPlanDTO.getNextMedicalReviewDate());
        if (Objects.nonNull(response)) {
            assessmentDto.setTreatmentPlanResponse(convertToAssessmentTreatmentPlan(response));
        }
        return response;
    }

    /**
     * <p>
     * Convert treatment plan response to assessment treatment plan response
     * </p>
     *
     * @param treatmentPlanResponseDTO  TreatmentPlanResponseDTO entity contains bp, bg and hba1c frequencies
     *
     * @return AssessmentTreatmentPlanDTO entity
     */
    private AssessmentTreatmentPlanDTO convertToAssessmentTreatmentPlan(TreatmentPlanResponseDTO treatmentPlanResponseDTO) {
        AssessmentTreatmentPlanDTO assessmentTreatmentPlan = new AssessmentTreatmentPlanDTO();

        if (Objects.nonNull(treatmentPlanResponseDTO.getBpCheckFrequency())) {
            TreatmentPlanFrequencyDTO treatmentPlanFrequencyDTO = new TreatmentPlanFrequencyDTO();
            treatmentPlanFrequencyDTO.setLabel(fhirUtils.getText(Constants.BP_CHECK_FREQUENCY));
            treatmentPlanFrequencyDTO.setValue(fhirUtils.getText(treatmentPlanResponseDTO.getBpCheckFrequency()));
            assessmentTreatmentPlan.getTreatmentPlan().add(treatmentPlanFrequencyDTO);
        }
        if (Objects.nonNull(treatmentPlanResponseDTO.getBgCheckFrequency())) {
            TreatmentPlanFrequencyDTO treatmentPlanFrequencyDTO = new TreatmentPlanFrequencyDTO();
            treatmentPlanFrequencyDTO.setLabel(fhirUtils.getText(Constants.BG_CHECK_FREQUENCY));
            treatmentPlanFrequencyDTO.setValue(fhirUtils.getText(treatmentPlanResponseDTO.getBgCheckFrequency()));
            assessmentTreatmentPlan.getTreatmentPlan().add(treatmentPlanFrequencyDTO);
        }
        if (Objects.nonNull(treatmentPlanResponseDTO.getMedicalReviewFrequency())) {
            TreatmentPlanFrequencyDTO treatmentPlanFrequencyDTO = new TreatmentPlanFrequencyDTO();
            treatmentPlanFrequencyDTO.setLabel(fhirUtils.getText(Constants.MEDICAL_REVIEW_FREQUENCY));
            treatmentPlanFrequencyDTO.setValue(fhirUtils.getText(treatmentPlanResponseDTO.getMedicalReviewFrequency()));
            assessmentTreatmentPlan.getTreatmentPlan().add(treatmentPlanFrequencyDTO);
        }
        if (Objects.nonNull(treatmentPlanResponseDTO.getHba1cCheckFrequency())) {
            TreatmentPlanFrequencyDTO treatmentPlanFrequencyDTO = new TreatmentPlanFrequencyDTO();
            treatmentPlanFrequencyDTO.setLabel(fhirUtils.getText(Constants.HBA1C_CHECK_FREQUENCY));
            treatmentPlanFrequencyDTO.setValue(fhirUtils.getText(treatmentPlanResponseDTO.getHba1cCheckFrequency()));
            assessmentTreatmentPlan.getTreatmentPlan().add(treatmentPlanFrequencyDTO);
        }
        if (Objects.nonNull(treatmentPlanResponseDTO.getChoCheckFrequency())) {
            TreatmentPlanFrequencyDTO treatmentPlanFrequencyDTO = new TreatmentPlanFrequencyDTO();
            treatmentPlanFrequencyDTO.setLabel(fhirUtils.getText(Constants.CHO_CHECK_FREQUENCY));
            treatmentPlanFrequencyDTO.setValue(fhirUtils.getText(treatmentPlanResponseDTO.getChoCheckFrequency()));
            assessmentTreatmentPlan.getTreatmentPlan().add(treatmentPlanFrequencyDTO);
        }
        if (Objects.nonNull(treatmentPlanResponseDTO.getCarePlanId())) {
            assessmentTreatmentPlan.setCarePlanId(treatmentPlanResponseDTO.getCarePlanId());
        }
        return assessmentTreatmentPlan;
    }

    /**
     * {@inheritDoc}
     */
    public BpLogDTO getLatestBpLog(AssessmentDTO assessmentDto) {
        String url = String.format(Constants.GET_LATEST_OBSERVATION, MetaCodeConstants.BLOOD_PRESSURE_KEY,
                StringUtil.concatString(ResourceType.RelatedPerson.toString(),
                        Constants.FORWARD_SLASH, assessmentDto.getMemberReference()));
        Bundle observationBundle = restApiUtil.getBatchRequestForCurrentUser(url);
        BpLogDTO bpLogDTO = new BpLogDTO();
        observationBundle.getEntry().forEach(entry -> {
            Observation observation = (Observation) entry.getResource();
            bpLogDTO.setBpTakenOn(observation.getEffectiveDateTimeType().getValue());
        });
        return bpLogDTO;
    }

    /**
     * {@inheritDoc}
     */
    public GlucoseLogDTO getLatestGlucoseLog(AssessmentDTO assessmentDto) {
        String url = String.format(Constants.GET_LATEST_OBSERVATION, MetaCodeConstants.BLOOD_GLUCOSE_KEY,
                StringUtil.concatString(ResourceType.RelatedPerson.toString(),
                        Constants.FORWARD_SLASH, assessmentDto.getMemberReference()));
        Bundle observationBundle = restApiUtil.getBatchRequestForCurrentUser(url);
        GlucoseLogDTO glucoseLogDTO = new GlucoseLogDTO();
        observationBundle.getEntry().forEach(entry -> {
            Observation observation = (Observation) entry.getResource();
            glucoseLogDTO.setBgTakenOn(observation.getEffectiveDateTimeType().getValue());
            if (observation.hasValueQuantity() && Objects.nonNull(observation.getValueQuantity().getValue())) {
                glucoseLogDTO.setGlucoseValue(observation.getValueQuantity().getValue().doubleValue());
            }
        });
        return glucoseLogDTO;
    }

    /**
     * Create Eye Care assessment observation with eye_test_outcome stored in Observation.
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        FHIR bundle Object
     */
    private void createEyeCareAssessment(AssessmentDTO assessmentDTO, Bundle bundle) {
        EyeCareDTO eyeCareDTO = assessmentDTO.getAssessmentDetails().getEyeCare();
        if (Objects.isNull(eyeCareDTO)) {
            return;
        }
        
        fhirAssessmentMapper.createEyeCareObservation(bundle, assessmentDTO.getEncounter(),
                Constants.EYE_CARE_VITALS, eyeCareDTO,
                assessmentDTO.getEncounter().getPatientReference());

        // Duplicate glasses fields on DeviceRequest for consumers that still read it; Observation
        // components are populated in FhirAssessmentMapper.setEyeCareValues for the lead's model.
        if ((Objects.nonNull(eyeCareDTO.getHaveTheGlassesBeenSold()) && !eyeCareDTO.getHaveTheGlassesBeenSold().isEmpty())
                || (Objects.nonNull(eyeCareDTO.getTypeOfGlass()) && !eyeCareDTO.getTypeOfGlass().isEmpty())
                || (Objects.nonNull(eyeCareDTO.getTypeOfFrame()) && !eyeCareDTO.getTypeOfFrame().isEmpty())) {
            fhirAssessmentMapper.createEyeCareDeviceRequest(bundle, assessmentDTO.getEncounter(),
                    Constants.EYE_CARE_VITALS, eyeCareDTO,
                    assessmentDTO.getEncounter().getPatientReference());
        }
    }

    /**
     * Maps CataractDetailsDTO into an EyeCareDTO so that existing Eye Care
     * assessment workflow can be reused for Cataract Assessment.
     *
     * @param cataractDetails Cataract clinical details
     * @return Constructed EyeCareDTO or null if input is null
     */
    private EyeCareDTO mapCataractToEyeCare(CataractDetailsDTO cataractDetails) {
        if (Objects.isNull(cataractDetails)) {
            return null;
        }

        EyeCareDTO eyeCareDTO = new EyeCareDTO();

        if (Objects.nonNull(cataractDetails.getEyeTestOutcomes()) && !cataractDetails.getEyeTestOutcomes().isEmpty()) {
            eyeCareDTO.setEyeTestOutcomes(cataractDetails.getEyeTestOutcomes());
        }

        if (Objects.nonNull(cataractDetails.getTypeOfFrame()) && !cataractDetails.getTypeOfFrame().isEmpty()) {
            eyeCareDTO.setTypeOfFrame(cataractDetails.getTypeOfFrame());
        }
        if (Objects.nonNull(cataractDetails.getHaveTheGlassesBeenSold())
                && !cataractDetails.getHaveTheGlassesBeenSold().isEmpty()) {
            eyeCareDTO.setHaveTheGlassesBeenSold(cataractDetails.getHaveTheGlassesBeenSold());
        }
        if (Objects.nonNull(cataractDetails.getFirstTimeUser())
                && !cataractDetails.getFirstTimeUser().isEmpty()) {
            eyeCareDTO.setFirstTimeUser(cataractDetails.getFirstTimeUser());
        }
        if (Objects.nonNull(cataractDetails.getGlassPower())
                && !cataractDetails.getGlassPower().isEmpty()) {
            eyeCareDTO.setGlassPower(cataractDetails.getGlassPower());
        }
        if (Objects.nonNull(cataractDetails.getTypeOfGlass())
                && !cataractDetails.getTypeOfGlass().isEmpty()) {
            eyeCareDTO.setTypeOfGlass(cataractDetails.getTypeOfGlass());
        }
        if (Objects.nonNull(cataractDetails.getReferPlace())
                && !cataractDetails.getReferPlace().isEmpty()) {
            eyeCareDTO.setReferPlace(cataractDetails.getReferPlace());
        }

        return eyeCareDTO;
    }

    /**
     * Create Cataract assessment observation(s).
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        FHIR bundle Object
     */
    private void createCataractAssessment(AssessmentDTO assessmentDTO, Bundle bundle) {
        CataractDTO cataractDTO = assessmentDTO.getAssessmentDetails().getCataract();
        if (Objects.isNull(cataractDTO) || Objects.isNull(cataractDTO.getCataract())) {
            return;
        }
        EyeCareDTO eyeCareFromCataract = mapCataractToEyeCare(assessmentDTO.getAssessmentDetails().getCataract().getCataract());
        if (Objects.nonNull(eyeCareFromCataract)) {
            assessmentDTO.getAssessmentDetails().setEyeCare(eyeCareFromCataract);
            createEyeCareAssessment(assessmentDTO, bundle);
        }
        if (Objects.nonNull(cataractDTO.getNcd())) {
            createCommunityNCD(cataractDTO.getNcd(), assessmentDTO, bundle);
        }

        fhirAssessmentMapper.createCatractObservation(bundle, assessmentDTO.getEncounter(),
                Constants.CATARACT_VITALS, cataractDTO,
                assessmentDTO.getEncounter().getPatientReference());
        if (Objects.nonNull(cataractDTO.getCataract().getOperationName()) && 
            !cataractDTO.getCataract().getOperationName().isEmpty()) {
            ObservationDTO observationDTO = new ObservationDTO();
            observationDTO.setPatientReference(assessmentDTO.getEncounter().getPatientReference());
            observationDTO.setEncounter(assessmentDTO.getEncounter());
            observationDTO.setType(Constants.CATARACT_VITALS);
            observationDTO.setCataract(cataractDTO);
             for (String operationName : cataractDTO.getCataract().getOperationName()) {
                    fhirAssessmentMapper.createValueProcedure(observationDTO, bundle, operationName, Constants.OBSERVATION_CATARACT);
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> getReferralFacilityTypesByEncounterIds(List<String> encounterIds) {
        Map<String, String> result = new HashMap<>();
        if (encounterIds == null || encounterIds.isEmpty()) {
            return result;
        }
        List<String> distinctIds = encounterIds.stream()
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();
        for (int i = 0; i < distinctIds.size(); i += Constants.REFERRAL_FACILITY_ENCOUNTER_BATCH_SIZE) {
            int end = Math.min(i + Constants.REFERRAL_FACILITY_ENCOUNTER_BATCH_SIZE, distinctIds.size());
            mergeReferralFacilityTypesFromChunk(distinctIds.subList(i, end), result);
        }
        return result;
    }

    private void mergeReferralFacilityTypesFromChunk(List<String> chunk, Map<String, String> result) {
        String encounterRefs = chunk.stream()
                .map(id -> StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH, id))
                .collect(Collectors.joining(Constants.COMMA));
        String url = String.format(Constants.GET_REFERRAL_FACILITY_OBSERVATIONS_BY_ENCOUNTER_REFS,
                buildReferralFacilityObservationIdentifierTokens(), encounterRefs);
        Bundle obsBundle = restApiUtil.getAllPagesForCurrentUser(url);
        if (obsBundle == null || obsBundle.getEntry() == null) {
            return;
        }
        for (Bundle.BundleEntryComponent entry : obsBundle.getEntry()) {
            if (!(entry.getResource() instanceof Observation observation)) {
                continue;
            }
            applyReferralFacilityTypeFromObservation(observation, result);
        }
    }

    private String buildReferralFacilityObservationIdentifierTokens() {
        String ncdReferralType = StringUtil.concatString(
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                Constants.VERTICAL_BAR,
                Constants.NCD_REFERRAL_FACILITY_TYPE);
        String summaryType = StringUtil.concatString(
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                Constants.VERTICAL_BAR,
                Constants.SUMMARY);
        return String.join(Constants.COMMA, ncdReferralType, summaryType);
    }

    private void applyReferralFacilityTypeFromObservation(Observation observation, Map<String, String> result) {
        if (!observation.hasEncounter() || !observation.getEncounter().hasReference()) {
            return;
        }
        String encounterId = observation.getEncounter().getReferenceElement().getIdPart();
        if (StringUtils.isBlank(encounterId)) {
            return;
        }
        String ncdReferralType = extractNcdReferralFacilityType(observation);
        if (StringUtils.isNotBlank(ncdReferralType)) {
            putReferralFacilityType(result, encounterId, ncdReferralType, true);
            return;
        }
        if (isSummaryObservation(observation)) {
            String summaryReferralType = extractReferralFacilityTypeFromSummary(observation);
            putReferralFacilityType(result, encounterId, summaryReferralType, false);
        }
    }

    private void putReferralFacilityType(Map<String, String> result, String encounterId, String value, boolean fromNcdVital) {
        if (StringUtils.isBlank(value) || String.valueOf(Constants.MINUS_ONE).equals(value)) {
            return;
        }
        if (fromNcdVital) {
            result.put(encounterId, value);
            return;
        }
        result.putIfAbsent(encounterId, value);
    }

    private String extractNcdReferralFacilityType(Observation observation) {
        if (!Constants.NCD_REFERRAL_FACILITY_TYPE.equals(getObservationTypeIdentifier(observation).orElse(null))) {
            return null;
        }
        if (observation.hasValueStringType()) {
            String value = observation.getValueStringType().getValue();
            return StringUtils.isNotBlank(value) ? value : null;
        }
        if (observation.hasValueCodeableConcept()) {
            return extractCodeableConceptDisplay(observation.getValueCodeableConcept());
        }
        return null;
    }

    private String extractReferralFacilityTypeFromSummary(Observation observation) {
        if (!observation.hasComponent()) {
            return null;
        }
        for (ObservationComponentComponent component : observation.getComponent()) {
            if (component == null || !component.hasCode()) {
                continue;
            }
            String componentCode = component.getCode().getText();
            if (Constants.REFERRAL_FACILITY_TYPE.equals(componentCode)
                    || Constants.CHILD_REFERRAL_FACILITY_TYPE.equals(componentCode)) {
                String value = getObservationComponentRawValue(component);
                if (StringUtils.isNotBlank(value)) {
                    return value;
                }
            }
        }
        return null;
    }

    private String getObservationComponentRawValue(ObservationComponentComponent component) {
        if (!component.hasValue()) {
            return null;
        }
        if (component.hasValueStringType()) {
            return component.getValueStringType().getValue();
        }
        if (component.hasValueCodeableConcept()) {
            return extractCodeableConceptDisplay(component.getValueCodeableConcept());
        }
        return null;
    }

    private String extractCodeableConceptDisplay(CodeableConcept codeableConcept) {
        if (codeableConcept == null) {
            return null;
        }
        if (codeableConcept.hasText() && StringUtils.isNotBlank(codeableConcept.getText())) {
            return codeableConcept.getText();
        }
        if (codeableConcept.hasCoding()) {
            for (Coding coding : codeableConcept.getCoding()) {
                if (coding.hasDisplay() && StringUtils.isNotBlank(coding.getDisplay())) {
                    return coding.getDisplay();
                }
                if (coding.hasCode() && StringUtils.isNotBlank(coding.getCode())) {
                    return coding.getCode();
                }
            }
        }
        return null;
    }

    private boolean isSummaryObservation(Observation observation) {
        if (Constants.SUMMARY.equals(getObservationTypeIdentifier(observation).orElse(null))) {
            return true;
        }
        return observation.hasCode() && Constants.SUMMARY.equals(observation.getCode().getText());
    }

    private Optional<String> getObservationTypeIdentifier(Observation observation) {
        return observation.getIdentifier().stream()
                .filter(id -> FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(id.getSystem()))
                .map(Identifier::getValue)
                .filter(StringUtils::isNotBlank)
                .findFirst();
    }
}
