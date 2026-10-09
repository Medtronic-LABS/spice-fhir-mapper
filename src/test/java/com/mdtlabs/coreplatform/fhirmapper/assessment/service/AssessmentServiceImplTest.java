package com.mdtlabs.coreplatform.fhirmapper.assessment.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.CqlApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AncServicesBirthPreparednessDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyOutcomeDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyOutcomeAbortionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyOutcomeDeliveryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyOutcomeMaternalDeathDTO;
import com.mdtlabs.coreplatform.fhirmapper.assessment.service.impl.AssessmentServiceImpl;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AncDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BiometricDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.CoughDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiarrhoeaDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FamilyPlanningDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FeverDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralDangerSignsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GlucoseLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ICCMDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NCDDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NCDDetails;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NutritionalStatusDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.OtherServicesDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.OtherSymptomsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncChildDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncMotherDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncNeonatalDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.CataractDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.CataractDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ChildImmunizationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ChildVaccinationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EyeCareDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EyeCareSectionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SymptomsLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.EncounterConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.SpiceConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.VitalSignsConverter;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.household.service.HouseholdService;
import com.mdtlabs.coreplatform.fhirmapper.immunisation.service.ImmunisationService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.MedicalReviewPregnancyANCService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.TbMedicalReviewService;
import com.mdtlabs.coreplatform.fhirmapper.mentalhealth.service.MentalHealthService;
import com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service.NcdMedicalReviewEncounterResolver;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.impl.PatientServiceImpl;
import com.mdtlabs.coreplatform.fhirmapper.patienttreatmentplan.service.PatientTreatmentPlanService;

/**
 * <p>
 * AssessmentServiceImplTest class used to test all possible positive
 * and negative cases for all methods and conditions used in AssessmentServiceImpl class.
 * </p>
 *
 * @author Nandhakumar
 * @since Feb 8, 2023
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class AssessmentServiceImplTest {

    /**
     * Production code that needs a complete result set calls a {@code getAllPages*} variant, which
     * pages the same FHIR search rather than issuing a different one. Delegating each variant to its
     * unpaged counterpart keeps every URL stub in this class meaningful without having to write it
     * twice, and preserves the district scoping the unpaged call had. Paging itself is covered by
     * {@code RestApiUtilTest}.
     */
    @BeforeEach
    void stubPagedFhirFetch() {
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequest(invocation.getArgument(0)))
                .when(restApiUtil).getAllPagesForCurrentUser(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequestForCurrentUser(invocation.getArgument(0)))
                .when(restApiUtil).getAllPagesForCurrentUser(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequest(invocation.getArgument(0),
                        invocation.getArgument(1)))
                .when(restApiUtil).getAllPages(anyString(), any());
    }

    @InjectMocks
    AssessmentServiceImpl assessmentService;

    @Mock
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Mock
    private PatientServiceImpl patientService;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private FhirBundlePoster fhirBundlePoster;

    @Mock
    private HouseholdService householdService;

    @Mock
    private SpiceConverter spiceConverter;

    @Mock
    private PatientConverter patientConverter;

    @Mock
    private CommonConverter commonConverter;

    @Mock
    private EncounterConverter encounterConverter;

    @Mock
    private MentalHealthService mentalHealthService;

    @Mock
    private VitalSignsConverter vitalSignsConverter;

    @Mock
    private PatientTreatmentPlanService patientTreatmentPlanService;

    @Mock
    private CqlApiInterface cqlApiInterface;

    @Mock
    private MedicalReviewPregnancyANCService medicalReviewANCService;

    @Mock
    private TbMedicalReviewService tbMedicalReviewService;

    @Mock
    private Bundle mockBundle;

    @Mock
    private NcdMedicalReviewEncounterResolver ncdMedicalReviewEncounterResolver;

    @Mock
    private ImmunisationService immunisationService;

    @Test
    void createNcdAssessmentException() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();

        //then
        Assertions.assertThrows(SpiceValidation.class, ()->assessmentService.createNcdAssessment(assessmentDTO));
    }

    @Test
    void checkAndCloseRmnchDetailsWhenPregnancyVitalsMissingDoesNotThrow() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.getEncounter().setMemberId("member-123");
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setDateOfBirth(null);
        Bundle bundle = new Bundle();

        when(householdService.getHouseholdMemberById(any())).thenReturn(householdMemberDTO);
        when(patientService.getPatientVitals(any())).thenReturn(null);

        Assertions.assertDoesNotThrow(() -> assessmentService.checkAndCloseRmnchDetails(assessmentDTO, bundle));

        verify(patientService).getPatientVitals(any());
        verify(patientService, never()).closeChildhoodDetails(any(), any());
        verify(patientService, never()).closePncNeonateDetails(any(), any());
        verify(patientService, never()).closePncDetails(any(), any());
    }

    @Test
    void checkAndCloseRmnchDetailsWhenHouseholdMemberMissingStillClosesPncMotherFromVitals() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.getEncounter().setMemberId("member-123");
        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();
        Date dateBefore500Days = Date.from(LocalDate.now().minusDays(500)
                .atStartOfDay(ZoneId.systemDefault()).toInstant());
        pregnancyInfo.setDateOfDelivery(dateBefore500Days);
        pregnancyInfo.setPncCreatedDate(null);
        Bundle bundle = new Bundle();

        when(householdService.getHouseholdMemberById(any())).thenReturn(null);
        when(patientService.getPatientVitals(any())).thenReturn(pregnancyInfo);

        Assertions.assertDoesNotThrow(() -> assessmentService.checkAndCloseRmnchDetails(assessmentDTO, bundle));

        verify(patientService).getPatientVitals(any());
        verify(patientService, never()).closeChildhoodDetails(any(), any());
        verify(patientService, never()).closePncNeonateDetails(any(), any());
        verify(patientService).closePncDetails(any(), any());
    }

    @Test
    void checkAndCloseRmnchDetailsWhenMemberIdBlankSkipsHouseholdAndVitalsLookups() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.getEncounter().setMemberId(" ");

        Assertions.assertDoesNotThrow(() -> assessmentService.checkAndCloseRmnchDetails(assessmentDTO, new Bundle()));

        verify(householdService, never()).getHouseholdMemberById(any());
        verify(patientService, never()).getPatientVitals(any());
    }

    @Test
    void createNcdAssessment() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentTakenOn(new Date());
        assessmentDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        assessmentDTO.setBioMetrics(TestDataProvider.getBioMetricsDTO());
        assessmentDTO.setMemberReference(TestConstants.PATIENT_REFERENCE);
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle bundle = new Bundle();
        bundle.addEntry()
                .setFullUrl(relatedPerson.getId())
                .setResource(relatedPerson)
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);
        Bundle conditionBundle = new Bundle();
        conditionBundle.addEntry()
                .setFullUrl(relatedPerson.getId())
                .setResource(TestDataProvider.getCondition())
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);
        Patient patient = TestDataProvider.getPatient();

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(bundle);
        when(restApiUtil.getBatchRequest(anyString(), any())).thenReturn(bundle);
        when(restApiUtil.getPatientById(any())).thenReturn(patient);
        when(patientConverter.createPatient(any(), any(), any(), any())).thenReturn(TestDataProvider.getPatient());
        when(restApiUtil.getBatchRequestForCurrentUser("Condition?asserter=RelatedPerson/abcd-efgh-ijkl-mnop&verification-status:text=provisional&_count=500")).thenReturn(conditionBundle);
        when(restApiUtil.getBatchRequest(eq("Condition?asserter=RelatedPerson/abcd-efgh-ijkl-mnop&verification-status:text=provisional&_count=500"), any())).thenReturn(conditionBundle);
        when(encounterConverter.createEncounter(patient, (RelatedPerson) bundle.getEntry().getFirst().getResource(), null, null, assessmentDTO.getAssessmentTakenOn())).thenReturn(TestDataProvider.getEncounter());
        when(mentalHealthService.createQuestionnaireResponse(any(), any(), any(), any(), any(), any())).thenReturn(new HashMap<>());

        //then
        AssessmentDTO response = assessmentService.createNcdAssessment(assessmentDTO);
        Assertions.assertNotNull(response);
    }

    /**
     * UHIS-1986 regression: the member lookup at the top of createNcdAssessment must resolve its
     * FHIR partition from the write's own provenance (via resolveDistrictCode), not from the
     * caller's ambient user context - the offline-sync JOB_USER account has no district of its
     * own and would otherwise silently fall back to an unscoped _ALL read.
     */
    @Test
    void createNcdAssessmentScopesMemberLookupToProvenanceDistrictNotAmbientUser() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentTakenOn(new Date());
        assessmentDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        assessmentDTO.setBioMetrics(TestDataProvider.getBioMetricsDTO());
        assessmentDTO.setMemberReference(TestConstants.PATIENT_REFERENCE);
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle bundle = new Bundle();
        bundle.addEntry()
                .setFullUrl(relatedPerson.getId())
                .setResource(relatedPerson)
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);
        Bundle conditionBundle = new Bundle();
        conditionBundle.addEntry()
                .setFullUrl(relatedPerson.getId())
                .setResource(TestDataProvider.getCondition())
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);
        Patient patient = TestDataProvider.getPatient();
        String resolvedDistrictCode = "52";

        //when
        when(fhirBundlePoster.resolveDistrictCode(TestConstants.TWO_STR)).thenReturn(resolvedDistrictCode);
        when(restApiUtil.getBatchRequest(anyString(), eq(resolvedDistrictCode))).thenReturn(bundle);
        when(restApiUtil.getPatientById(any())).thenReturn(patient);
        when(patientConverter.createPatient(any(), any(), any(), any())).thenReturn(TestDataProvider.getPatient());
        when(restApiUtil.getBatchRequest("Condition?asserter=RelatedPerson/abcd-efgh-ijkl-mnop&verification-status:text=provisional&_count=500", resolvedDistrictCode)).thenReturn(conditionBundle);
        when(encounterConverter.createEncounter(patient, (RelatedPerson) bundle.getEntry().getFirst().getResource(), null, null, assessmentDTO.getAssessmentTakenOn())).thenReturn(TestDataProvider.getEncounter());
        when(mentalHealthService.createQuestionnaireResponse(any(), any(), any(), any(), any(), any())).thenReturn(new HashMap<>());

        //then
        AssessmentDTO response = assessmentService.createNcdAssessment(assessmentDTO);
        Assertions.assertNotNull(response);
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(anyString());
        verify(restApiUtil, atLeastOnce()).getBatchRequest(anyString(), eq(resolvedDistrictCode));
    }

    @Test
    void createNcdAssessmentSetsIfNoneExistForNewSharedNcdEncounter() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentTakenOn(new Date());
        assessmentDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        assessmentDTO.setBioMetrics(TestDataProvider.getBioMetricsDTO());
        assessmentDTO.setMemberReference(TestConstants.PATIENT_REFERENCE);
        assessmentDTO.getEncounter().setVisitId(TestConstants.STRING_THREE);
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle bundle = new Bundle();
        bundle.addEntry()
                .setFullUrl(relatedPerson.getId())
                .setResource(relatedPerson)
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);
        Bundle conditionBundle = new Bundle();
        conditionBundle.addEntry()
                .setFullUrl(relatedPerson.getId())
                .setResource(TestDataProvider.getCondition())
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);
        Patient patient = TestDataProvider.getPatient();
        String matchUrl = "part-of=3&identifier=system|ncdmedicalreview&status:not=cancelled";
        AtomicReference<Bundle> capturedBundle = new AtomicReference<>();

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(bundle);
        when(restApiUtil.getBatchRequest(anyString(), any())).thenReturn(bundle);
        when(restApiUtil.getPatientById(any())).thenReturn(patient);
        when(patientConverter.createPatient(any(), any(), any(), any())).thenReturn(TestDataProvider.getPatient());
        when(restApiUtil.getBatchRequestForCurrentUser("Condition?asserter=RelatedPerson/abcd-efgh-ijkl-mnop&verification-status:text=provisional&_count=500")).thenReturn(conditionBundle);
        when(restApiUtil.getBatchRequest(eq("Condition?asserter=RelatedPerson/abcd-efgh-ijkl-mnop&verification-status:text=provisional&_count=500"), any())).thenReturn(conditionBundle);
        when(mentalHealthService.createQuestionnaireResponse(any(), any(), any(), any(), any(), any())).thenReturn(new HashMap<>());
        when(ncdMedicalReviewEncounterResolver.resolveOrBuild(any(), any(), any(), any(), any(), any()))
                .thenReturn(new NcdMedicalReviewEncounterResolver.ResolvedEncounter(new Encounter(), true));
        when(ncdMedicalReviewEncounterResolver.getConditionalCreateMatchUrl(TestConstants.STRING_THREE)).thenReturn(matchUrl);
        doAnswer(invocation -> {
            Bundle target = invocation.getArgument(0);
            Encounter enc = invocation.getArgument(1);
            target.addEntry().setResource(enc).getRequest().setMethod(Bundle.HTTPVerb.POST);
            capturedBundle.set(target);
            return null;
        }).when(commonConverter).setEncounterDetailsInBundle(any(), any(), any(), any());

        //then
        AssessmentDTO response = assessmentService.createNcdAssessment(assessmentDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(matchUrl, capturedBundle.get().getEntry().getLast().getRequest().getIfNoneExist());
    }

    @Test
    void setObservationDetails() {
        //given
        Bundle bundle = new Bundle();
        Observation observation = TestDataProvider.getBloodGlucoseObservation();
        observation.setId(TestConstants.TWO_STR);
        String identifierUrl = TestConstants.URL;
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        Patient patient = TestDataProvider.getPatient();
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        ProvenanceDTO provenanceDTO = TestDataProvider.getProvenance();

        //then
        assessmentService.setObservationDetails(bundle, observation, identifierUrl, assessmentDTO, patient, relatedPerson, provenanceDTO);
    }

    @Test
    void createSubstanceAbuseObservationWithId() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        Map<String, String> substanceAbuse = new HashMap<>();
        substanceAbuse.put("ObId", TestConstants.TWO_STR);
        substanceAbuse.put("Observation", TestConstants.TWO_STR);
        assessmentDTO.setSubstanceAbuse(substanceAbuse);
        Encounter encounter = TestDataProvider.getEncounter();

        //when
        when(commonConverter.createSubstanceAbuseObservation(any(), any(), any())).thenReturn(TestDataProvider.getSubstanceAbuseObservation());

        //then
        Observation result = assessmentService.createSubstanceAbuseObservation(assessmentDTO, encounter);
        Assertions.assertNotNull(result);
    }

    @Test
    void createSubstanceAbuseObservation() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        Map<String, String> substanceAbuse = new HashMap<>();
        substanceAbuse.put("ObservationId", TestConstants.TWO_STR);
        substanceAbuse.put("Observation", TestConstants.TWO_STR);
        assessmentDTO.setSubstanceAbuse(substanceAbuse);
        Encounter encounter = TestDataProvider.getEncounter();

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(TestDataProvider.getObservationBundle());
        when(restApiUtil.getBatchRequest(any(), any())).thenReturn(TestDataProvider.getObservationBundle());

        //then
        Observation result = assessmentService.createSubstanceAbuseObservation(assessmentDTO, encounter);
        Assertions.assertNotNull(result);
    }

    @Test
    void createSuicideObservationWithId() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        Map<String, String> suicideScreener = new HashMap<>();
        suicideScreener.put("ObservationId", TestConstants.TWO_STR);
        suicideScreener.put("Observation", TestConstants.TWO_STR);
        assessmentDTO.setSuicideScreener(suicideScreener);
        Encounter encounter = TestDataProvider.getEncounter();

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(TestDataProvider.getObservationBundle());
        when(restApiUtil.getBatchRequest(any(), any())).thenReturn(TestDataProvider.getObservationBundle());

        //then
        Observation result = assessmentService.createSuicideObservation(assessmentDTO, encounter);
        Assertions.assertNotNull(result);
    }

    @Test
    void createSuicideObservation() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        Map<String, String> suicideScreener = new HashMap<>();
        suicideScreener.put("Ob", TestConstants.TWO_STR);
        suicideScreener.put("Obi", TestConstants.TWO_STR);
        assessmentDTO.setSuicideScreener(suicideScreener);
        Encounter encounter = TestDataProvider.getEncounter();

        //when
        when(commonConverter.createSuicideScreenerObservation(any(), any())).thenReturn(TestDataProvider.getSubstanceAbuseObservation());

        //then
        Observation result = assessmentService.createSuicideObservation(assessmentDTO, encounter);
        Assertions.assertNotNull(result);
    }

    @Test
    void getLatestBpLog() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(TestDataProvider.getObservationBundle());
        when(restApiUtil.getBatchRequest(any(), any())).thenReturn(TestDataProvider.getObservationBundle());

        //then
        BpLogDTO response = assessmentService.getLatestBpLog(assessmentDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getLatestGlucoseLog() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(TestDataProvider.getObservationBundle());
        when(restApiUtil.getBatchRequest(any(), any())).thenReturn(TestDataProvider.getObservationBundle());

        //then
        GlucoseLogDTO response = assessmentService.getLatestGlucoseLog(assessmentDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void createAssessmentTypeNonCommunity() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType("NON_COMMUNITY");
        assessmentDTO.setAssessmentTakenOn(new Date());
        assessmentDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        assessmentDTO.setBioMetrics(TestDataProvider.getBioMetricsDTO());
        assessmentDTO.setMemberReference(TestConstants.PATIENT_REFERENCE);
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle bundle = new Bundle();
        bundle.addEntry()
                .setFullUrl(relatedPerson.getId())
                .setResource(relatedPerson)
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);
        Bundle conditionBundle = new Bundle();
        conditionBundle.addEntry()
                .setFullUrl(relatedPerson.getId())
                .setResource(TestDataProvider.getCondition())
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);
        Patient patient = TestDataProvider.getPatient();

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(bundle);
        when(restApiUtil.getBatchRequest(anyString(), any())).thenReturn(bundle);
        when(restApiUtil.getPatientById(any())).thenReturn(patient);
        when(patientConverter.createPatient(any(), any(), any(), any())).thenReturn(TestDataProvider.getPatient());
        when(restApiUtil.getBatchRequestForCurrentUser("Condition?asserter=RelatedPerson/abcd-efgh-ijkl-mnop&verification-status:text=provisional&_count=500")).thenReturn(conditionBundle);
        when(restApiUtil.getBatchRequest(eq("Condition?asserter=RelatedPerson/abcd-efgh-ijkl-mnop&verification-status:text=provisional&_count=500"), any())).thenReturn(conditionBundle);
        when(encounterConverter.createEncounter(patient, (RelatedPerson) bundle.getEntry().getFirst().getResource(), null, null, assessmentDTO.getAssessmentTakenOn())).thenReturn(TestDataProvider.getEncounter());
        when(mentalHealthService.createQuestionnaireResponse(any(), any(), any(), any(), any(), any())).thenReturn(new HashMap<>());

        //then
        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void createAssessmentException() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType("ANC");
        FhirResponseDTO fhirResponseDTO = null;
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);

        //when
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);

        //then
        Assertions.assertThrows(Validation.class, ()-> assessmentService.createAssessment(assessmentDTO));
    }

    @Test
    void createAssessmentWithANC() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType("ANC");
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        AncDTO ancDTO = new AncDTO();
        ancDTO.setVisitNo(1);
        ancDTO.setBmiCategory("Normal");
        assessmentDetailsDTO.setAnc(ancDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter" ,List.of(TestConstants.BLANK_STRING));

        //when
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(TestDataProvider.getSubstanceAbuseObservation());
        when(fhirAssessmentMapper.createSignsObservation(any(), any(), any(), any())).thenReturn(TestDataProvider.getHeightObservation());

        //then
        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void createAssessmentWithICCM() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType("ICCM");
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        ICCMDTO iccmdto = new ICCMDTO();
        iccmdto.setGeneralDangerSigns(new GeneralDangerSignsDTO());
        iccmdto.setNutritionalStatusDetails(new NutritionalStatusDTO());
        iccmdto.setDiarrhoea(new DiarrhoeaDTO());
        iccmdto.setFever(new FeverDTO());
        CoughDTO coughDTO = new CoughDTO();
        coughDTO.setNoOfDaysOfCough(TestConstants.ONE);
        coughDTO.setBreathPerMinute(TestConstants.ONE);
        coughDTO.setAmoxicillin(TestConstants.BLANK_STRING);
        coughDTO.setChestInDrawing(Boolean.TRUE);
        iccmdto.setCough(coughDTO);
        assessmentDetailsDTO.setIccm(iccmdto);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter" ,List.of(TestConstants.BLANK_STRING));
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        LocalDate currentDate = LocalDate.now();
        LocalDate dateBefore500Days = currentDate.minusDays(500);
        Date dateOfBirth = Date.from(dateBefore500Days.atStartOfDay(ZoneId.systemDefault()).toInstant());
        householdMemberDTO.setDateOfBirth(dateOfBirth);

        //when
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(TestDataProvider.getSubstanceAbuseObservation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(householdMemberDTO);
        when(patientService.getPatientVitals(any())).thenReturn(TestDataProvider.getPregnancyInfo());

        //then
        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void createAssessmentWithOtherSymptom() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType("OTHER_SYMPTOMS");
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        OtherSymptomsDTO otherSymptomsDTO = new OtherSymptomsDTO();
        FeverDTO feverDTO = new FeverDTO();
        feverDTO.setRdtTest(TestConstants.BLANK_STRING);
        feverDTO.setNoOfDaysOfFever(TestConstants.ONE);
        feverDTO.setAct(TestConstants.BLANK_STRING);
        feverDTO.setTemperature(TestConstants.ONE_DOUBLE);
        otherSymptomsDTO.setFever(feverDTO);
        assessmentDetailsDTO.setOtherSymptoms(otherSymptomsDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter" ,List.of(TestConstants.BLANK_STRING));
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        LocalDate currentDate = LocalDate.now();
        LocalDate dateBefore500Days = currentDate.minusDays(500);
        Date dateOfBirth = Date.from(dateBefore500Days.atStartOfDay(ZoneId.systemDefault()).toInstant());
        householdMemberDTO.setDateOfBirth(dateOfBirth);
        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();
        pregnancyInfo.setDateOfDelivery(new Date());
        pregnancyInfo.setPncCreatedDate(new Date());

        //when
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(TestDataProvider.getSubstanceAbuseObservation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(householdMemberDTO);
        when(patientService.getPatientVitals(any())).thenReturn(pregnancyInfo);

        //then
        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void createAssessmentWithPNCMother() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType("PNC_MOTHER");
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        PncMotherDTO pncMotherDTO = new PncMotherDTO();
        pncMotherDTO.setPncMotherSigns(List.of(TestConstants.BLANK_STRING, TestConstants.BLANK_STRING));
        pncMotherDTO.setChlorhexidine(Boolean.TRUE);
        assessmentDetailsDTO.setPncMother(pncMotherDTO);
        EncounterDetailsDTO encounter = TestDataProvider.getEncounterDTO();
        encounter.setVisitNumber(TestConstants.INT_ONE);
        encounter.setProvenance(TestDataProvider.getProvenance());
        assessmentDTO.setEncounter(encounter);
        assessmentDetailsDTO.setPncMother(pncMotherDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter" ,List.of(TestConstants.BLANK_STRING));
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        LocalDate currentDate = LocalDate.now();
        LocalDate dateBefore500Days = currentDate.minusDays(500);
        Date dateOfBirth = Date.from(dateBefore500Days.atStartOfDay(ZoneId.systemDefault()).toInstant());
        householdMemberDTO.setDateOfBirth(dateOfBirth);
        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();
        pregnancyInfo.setDateOfDelivery(new Date());
        pregnancyInfo.setPncCreatedDate(new Date());

        //when
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(TestDataProvider.getSubstanceAbuseObservation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(householdMemberDTO);
        when(patientService.getPatientVitals(any())).thenReturn(pregnancyInfo);
        when(fhirAssessmentMapper.createSignsObservation(any(), any(), any(), any())).thenReturn(TestDataProvider.getHeightObservation());

        //then
        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void createAssessmentWithPNCMother_PregnancyHistoryAndNestedBlocks() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.PNC_MOTHER);

        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        PncMotherDTO pncMotherDTO = new PncMotherDTO();

        // pregnancy history
        PncMotherDTO.PregnancyHistory history = new PncMotherDTO.PregnancyHistory();
        history.setGravida(4);
        history.setParity(2);
        history.setLivingChildren(2);
        pncMotherDTO.setPregnancyHistory(history);

        // nested maternal health + postpartum contraception
        PncMotherDTO.MaternalHealthAssessment mh = new PncMotherDTO.MaternalHealthAssessment();
        mh.setGdmPatient("no");
        mh.setBloodSugar("random");
        mh.setPostpartumDangerSigns(List.of("heavyBleeding"));
        pncMotherDTO.setMaternalHealthAssessment(mh);

        PncMotherDTO.PostpartumContraception contraception = new PncMotherDTO.PostpartumContraception();
        contraception.setFamilyPlanningMethods("pills");
        pncMotherDTO.setPostpartumContraception(contraception);

        assessmentDetailsDTO.setPncMother(pncMotherDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        EncounterDetailsDTO encounter = TestDataProvider.getEncounterDTO();
        encounter.setVisitNumber(TestConstants.INT_ONE);
        encounter.setProvenance(TestDataProvider.getProvenance());
        assessmentDTO.setEncounter(encounter);

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put(String.valueOf(org.hl7.fhir.r4.model.ResourceType.Encounter), List.of(TestConstants.BLANK_STRING));

        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        LocalDate currentDate = LocalDate.now();
        LocalDate dateBefore500Days = currentDate.minusDays(500);
        Date dateOfBirth = Date.from(dateBefore500Days.atStartOfDay(ZoneId.systemDefault()).toInstant());
        householdMemberDTO.setDateOfBirth(dateOfBirth);
        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();
        pregnancyInfo.setDateOfDelivery(new Date());
        pregnancyInfo.setPncCreatedDate(new Date());

        //when
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(TestDataProvider.getSubstanceAbuseObservation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(householdMemberDTO);
        when(patientService.getPatientVitals(any())).thenReturn(pregnancyInfo);

        //then
        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(result);

        // pregnancy history vitals created
        org.mockito.Mockito.verify(fhirAssessmentMapper).createVitalObservation(any(Bundle.class), any(EncounterDetailsDTO.class),
                org.mockito.Mockito.eq(com.mdtlabs.coreplatform.fhirmapper.common.Constants.GRAVIDA),
                org.mockito.Mockito.eq(String.valueOf(history.getGravida())),
                anyString());
        org.mockito.Mockito.verify(fhirAssessmentMapper).createVitalObservation(any(Bundle.class), any(EncounterDetailsDTO.class),
                org.mockito.Mockito.eq(com.mdtlabs.coreplatform.fhirmapper.common.Constants.PARITY),
                org.mockito.Mockito.eq(String.valueOf(history.getParity())),
                anyString());
        org.mockito.Mockito.verify(fhirAssessmentMapper).createVitalObservation(any(Bundle.class), any(EncounterDetailsDTO.class),
                org.mockito.Mockito.eq(com.mdtlabs.coreplatform.fhirmapper.common.Constants.NUMBER_OF_LIVING_CHILDREN),
                org.mockito.Mockito.eq(String.valueOf(history.getLivingChildren())),
                anyString());
    }

    @Test
    void createAssessmentWithPNCNeonate() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType("PNC_NEONATE");
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        PncNeonatalDTO pncNeonatalDTO = new PncNeonatalDTO();
        pncNeonatalDTO.setDeathOfNewborn(Boolean.TRUE);
        pncNeonatalDTO.setPncNeonatalSigns(List.of(TestConstants.BLANK_STRING));
        EncounterDetailsDTO encounter = TestDataProvider.getEncounterDTO();
        encounter.setVisitNumber(TestConstants.INT_ONE);
        encounter.setProvenance(TestDataProvider.getProvenance());
        assessmentDTO.setEncounter(encounter);
        assessmentDetailsDTO.setPncNeonatal(pncNeonatalDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter" ,List.of(TestConstants.BLANK_STRING));
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        LocalDate currentDate = LocalDate.now();
        LocalDate dateBefore500Days = currentDate.minusDays(500);
        Date dateOfBirth = Date.from(dateBefore500Days.atStartOfDay(ZoneId.systemDefault()).toInstant());
        householdMemberDTO.setDateOfBirth(dateOfBirth);
        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();
        pregnancyInfo.setDateOfDelivery(new Date());
        pregnancyInfo.setPncCreatedDate(new Date());

        //when
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(TestDataProvider.getSubstanceAbuseObservation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(householdMemberDTO);
        when(patientService.getPatientVitals(any())).thenReturn(pregnancyInfo);
        when(fhirAssessmentMapper.createSignsObservation(any(), any(), any(), any())).thenReturn(TestDataProvider.getHeightObservation());

        //then
        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void createAssessmentWithChildHoodVisitWhenHouseholdMemberMissing() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType("CHILDHOOD_VISIT");
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();

        PncChildDTO pncChildDTO = new PncChildDTO();
        EncounterDetailsDTO encounter = TestDataProvider.getEncounterDTO();
        pncChildDTO.setVisitNo(TestConstants.INT_ONE);
        encounter.setVisitNumber(TestConstants.INT_ONE);
        encounter.setProvenance(TestDataProvider.getProvenance());
        assessmentDTO.setEncounter(encounter);

        assessmentDetailsDTO.setPncChild(pncChildDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter" ,List.of(TestConstants.BLANK_STRING));
        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();
        pregnancyInfo.setDateOfDelivery(new Date());
        pregnancyInfo.setPncCreatedDate(new Date());

        //when
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(TestDataProvider.getSubstanceAbuseObservation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(null);
        when(patientService.getPatientVitals(any())).thenReturn(pregnancyInfo);
        when(fhirAssessmentMapper.createSignsObservation(any(), any(), any(), any())).thenReturn(TestDataProvider.getHeightObservation());

        //then
        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(result);
        verify(patientService, never()).closePncNeonateDetails(any(), any());
    }

    @Test
    void createAssessmentWithChildHoodVisitFallbackVisitNumberFromPncChild() {
        //given: encounter.visitNumber is 0 but pncChild.visitNo is set – service should backfill encounter.visitNumber
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType("CHILDHOOD_VISIT");
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();

        PncChildDTO pncChildDTO = new PncChildDTO();
        pncChildDTO.setVisitNo(2);
        EncounterDetailsDTO encounter = TestDataProvider.getEncounterDTO();
        encounter.setVisitNumber(0);
        encounter.setProvenance(TestDataProvider.getProvenance());
        assessmentDTO.setEncounter(encounter);

        assessmentDetailsDTO.setPncChild(pncChildDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        LocalDate currentDate = LocalDate.now();
        LocalDate dateBefore500Days = currentDate.minusDays(500);
        Date dateOfBirth = Date.from(dateBefore500Days.atStartOfDay(ZoneId.systemDefault()).toInstant());
        householdMemberDTO.setDateOfBirth(dateOfBirth);
        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();
        pregnancyInfo.setDateOfDelivery(new Date());
        pregnancyInfo.setPncCreatedDate(new Date());

        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(TestDataProvider.getSubstanceAbuseObservation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(householdMemberDTO);
        when(patientService.getPatientVitals(any())).thenReturn(pregnancyInfo);
        when(fhirAssessmentMapper.createSignsObservation(any(), any(), any(), any())).thenReturn(TestDataProvider.getHeightObservation());

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        Assertions.assertNotNull(result.getEncounter());
        Assertions.assertEquals(2, result.getEncounter().getVisitNumber(),
                "Encounter visit number should be backfilled from pncChild.visitNo when initially 0");
    }

    @Test
    void createAssessmentWithNCD() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType("NCD");
        assessmentDTO.getEncounter().setPatientReference("Patient/1");
        assessmentDTO.getEncounter().setReferred(Boolean.FALSE);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        NCDDTO ncdDto = new NCDDTO();
        com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDTO bpLogDTO = new com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDTO();
        bpLogDTO.setHeight(TestConstants.ONE_DOUBLE);
        bpLogDTO.setWeight(TestConstants.ONE_DOUBLE);
        bpLogDTO.setBmi(TestConstants.ONE_DOUBLE);
        ncdDto.setBpLog(bpLogDTO);
        assessmentDetailsDTO.setNcd(ncdDto);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);
        NCDDTO ncddto =  assessmentDTO.getAssessmentDetails().getNcd();
        NCDDetails ncdDetails = new NCDDetails();
        ncddto.setNcdDetails(ncdDetails);
        ncddto.getNcdDetails().setHeight(TestConstants.ONE_DOUBLE);
        // community symptoms log for new logic
        SymptomsLogDTO symptomsLogDTO = new SymptomsLogDTO();
        symptomsLogDTO.setNcdSymptoms(List.of(TestConstants.STRING_VALUE));
        symptomsLogDTO.setNewWorseningSymptoms(TestConstants.STRING_VALUE);
        symptomsLogDTO.setCompliance(TestConstants.STRING_VALUE);
        ncddto.setSymptomsLog(symptomsLogDTO);
        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();
        pregnancyInfo.setDateOfDelivery(new Date());
        pregnancyInfo.setPncCreatedDate(new Date());

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter" ,List.of(TestConstants.BLANK_STRING));
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();

        Observation observation = new Observation();
        Map<String, Double> weightResponse = Map.of(Constants.WEIGHT, TestConstants.ONE_DOUBLE);

        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(TestDataProvider.getSubstanceAbuseObservation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(householdMemberDTO);
        when(fhirAssessmentMapper.createSignsObservation(any(), any(), any(), any())).thenReturn(observation);
        doNothing().when(fhirAssessmentMapper).createObservationComponent(anyDouble(), anyString(), any(List.class), anyString());
        when(patientService.getPatientVitals(any())).thenReturn(pregnancyInfo);
        when(fhirAssessmentMapper.createSignsObservation(any(), any(), any(), any())).thenReturn(observation);
        when(medicalReviewANCService.getPatientWeight(TestDataProvider.getRequestDTO())).thenReturn(weightResponse);
        //then
        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void createAssessmentWithNCD_EmptySymptomsLog() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType("NCD");
        assessmentDTO.getEncounter().setPatientReference("Patient/1");
        assessmentDTO.getEncounter().setReferred(Boolean.FALSE);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        NCDDTO ncdDto = new NCDDTO();
        com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDTO bpLogDTO = new com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDTO();
        bpLogDTO.setHeight(TestConstants.ONE_DOUBLE);
        bpLogDTO.setWeight(TestConstants.ONE_DOUBLE);
        bpLogDTO.setBmi(TestConstants.ONE_DOUBLE);
        ncdDto.setBpLog(bpLogDTO);
        assessmentDetailsDTO.setNcd(ncdDto);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);
        // empty symptoms list to hit negative branch
        SymptomsLogDTO emptySymptomsLogDTO = new SymptomsLogDTO();
        emptySymptomsLogDTO.setNcdSymptoms(new ArrayList<>());
        emptySymptomsLogDTO.setCompliance(TestConstants.STRING_VALUE);
        ncdDto.setSymptomsLog(emptySymptomsLogDTO);

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter" ,List.of(TestConstants.BLANK_STRING));
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();

        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(TestDataProvider.getSubstanceAbuseObservation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(householdMemberDTO);
        when(patientService.getPatientVitals(any())).thenReturn(pregnancyInfo);

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void createAssessmentWithNcdReferred_memberOnly_shouldNotCreatePatientOrPatientLinkedResources() {
        // given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.NCD);

        EncounterDetailsDTO encounter = assessmentDTO.getEncounter();
        encounter.setReferred(Boolean.TRUE);
        encounter.setPatientReference(null);
        encounter.setPatientId("patientId");
        encounter.setPatientStatus(Constants.REFERRED);
        assessmentDTO.setEncounter(encounter);

        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        NCDDTO ncdDTO = new NCDDTO();
        com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDTO bpLogDTO = new com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDTO();
        bpLogDTO.setHeight(TestConstants.ONE_DOUBLE);
        bpLogDTO.setWeight(TestConstants.ONE_DOUBLE);
        bpLogDTO.setBmi(TestConstants.ONE_DOUBLE);
        ncdDTO.setBpLog(bpLogDTO);
        SymptomsLogDTO symptomsLogDTO = new SymptomsLogDTO();
        symptomsLogDTO.setCompliance(TestConstants.STRING_VALUE);
        ncdDTO.setSymptomsLog(symptomsLogDTO);
        assessmentDetailsDTO.setNcd(ncdDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(new Observation());
        doNothing().when(fhirAssessmentMapper).createObservationComponent(anyDouble(), anyString(), any(List.class), anyString());
        when(patientService.getPatientDetailsByPatientId(anyString())).thenReturn(new Bundle());
        when(householdService.getHouseholdMemberById(any())).thenReturn(TestDataProvider.getHouseHoldMember());
        when(patientService.getPatientVitals(any())).thenReturn(TestDataProvider.getPregnancyInfo());

        when(fhirAssessmentMapper.createEncounter(any(), any(), any(), any())).thenReturn(TestConstants.BLANK_STRING);
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);

        // when
        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        // then
        Assertions.assertNotNull(result);
        Assertions.assertEquals(Constants.REFERRED, assessmentDTO.getEncounter().getPatientStatus());
    }

    @Test
    void createAssessmentWithNcdReferred_existingPatient_shouldReusePatientReference() {
        // given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.NCD);

        EncounterDetailsDTO encounter = assessmentDTO.getEncounter();
        encounter.setReferred(Boolean.TRUE);
        encounter.setPatientReference(null);
        encounter.setPatientId("patientId");
        encounter.setPatientStatus(Constants.REFERRED);
        assessmentDTO.setEncounter(encounter);

        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        NCDDTO ncdDTO = new NCDDTO();
        com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDTO bpLogDTO = new com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDTO();
        bpLogDTO.setHeight(TestConstants.ONE_DOUBLE);
        bpLogDTO.setWeight(TestConstants.ONE_DOUBLE);
        bpLogDTO.setBmi(TestConstants.ONE_DOUBLE);
        ncdDTO.setBpLog(bpLogDTO);
        SymptomsLogDTO symptomsLogDTO = new SymptomsLogDTO();
        symptomsLogDTO.setCompliance(TestConstants.STRING_VALUE);
        ncdDTO.setSymptomsLog(symptomsLogDTO);
        assessmentDetailsDTO.setNcd(ncdDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(new Observation());
        doNothing().when(fhirAssessmentMapper).createObservationComponent(anyDouble(), anyString(), any(List.class), anyString());
        Patient existingPatient = new Patient();
        existingPatient.setId("123");
        Bundle patientBundle = new Bundle();
        patientBundle.addEntry().setResource(existingPatient);
        when(patientService.getPatientDetailsByPatientId(anyString())).thenReturn(patientBundle);
        doNothing().when(patientService).setPatientReferenceInEncounterDetails(any(), any());
        when(householdService.getHouseholdMemberById(any())).thenReturn(TestDataProvider.getHouseHoldMember());
        when(patientService.getPatientVitals(any())).thenReturn(TestDataProvider.getPregnancyInfo());

        when(fhirAssessmentMapper.createEncounter(any(), any(), any(), any())).thenReturn(TestConstants.BLANK_STRING);
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);

        // when
        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        // then
        Assertions.assertNotNull(result);
        verify(patientService, times(1)).setPatientReferenceInEncounterDetails(any(), any());
    }

    @Test
    void createAssessmentWithEyeCare_NormalOutcome_NoReferral() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.EYE_CARE);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        EyeCareDTO eyeCareDTO = new EyeCareDTO();
        eyeCareDTO.setEyeTestOutcomes(List.of("normal"));
        assessmentDetailsDTO.setEyeCare(eyeCareDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));

        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();

        Observation observation = new Observation();

        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(observation);
        doNothing().when(fhirAssessmentMapper).createObservationComponent(anyString(), anyString(), any(List.class));
        when(householdService.getHouseholdMemberById(any())).thenReturn(householdMemberDTO);
        when(patientService.getPatientVitals(any())).thenReturn(pregnancyInfo);

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void createAssessmentWithEyeCare_AbnormalOutcome_ReferralCreated() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.EYE_CARE);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        EyeCareDTO eyeCareDTO = new EyeCareDTO();
        eyeCareDTO.setEyeTestOutcomes(List.of("vision_issue"));
        assessmentDetailsDTO.setEyeCare(eyeCareDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));

        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();

        Observation observation = new Observation();

        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(observation);
        doNothing().when(fhirAssessmentMapper).createObservationComponent(anyString(), anyString(), any(List.class));
        when(householdService.getHouseholdMemberById(any())).thenReturn(householdMemberDTO);
        when(patientService.getPatientVitals(any())).thenReturn(pregnancyInfo);
        when(patientService.createReferralTicket(any(), any(), anyBoolean(), anyBoolean(), any()))
                .thenReturn(new com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralDetailsDTO());

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void createAssessmentWithEyeCare_NullOutcome_NoReferral() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.EYE_CARE);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        EyeCareDTO eyeCareDTO = new EyeCareDTO();
        eyeCareDTO.setEyeTestOutcomes(null);
        assessmentDetailsDTO.setEyeCare(eyeCareDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));

        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();

        Observation observation = new Observation();

        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(observation);
        doNothing().when(fhirAssessmentMapper).createObservationComponent(anyString(), anyString(), any(List.class));
        when(householdService.getHouseholdMemberById(any())).thenReturn(householdMemberDTO);
        when(patientService.getPatientVitals(any())).thenReturn(pregnancyInfo);

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(result);
        // no change in patient status or referral when outcome is null
        Assertions.assertNull(result.getPatientStatus());
        Assertions.assertNull(result.getReferredReasons());
    }

    @Test
    void createAssessmentWithEyeCare_ShouldCreateDeviceRequest_WhenGlassDetailsPresent() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.EYE_CARE);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        EyeCareDTO eyeCareDTO = new EyeCareDTO();
        eyeCareDTO.setEyeTestOutcomes(List.of("normal"));
        eyeCareDTO.setHaveTheGlassesBeenSold(Constants.YES);
        assessmentDetailsDTO.setEyeCare(eyeCareDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));

        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(new Observation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(TestDataProvider.getHouseHoldMember());
        when(patientService.getPatientVitals(any())).thenReturn(TestDataProvider.getPregnancyInfo());

        //when
        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        //then
        Assertions.assertNotNull(result);
        verify(fhirAssessmentMapper, times(1)).createEyeCareObservation(any(), any(), any(), any(), any());
        verify(fhirAssessmentMapper, times(1)).createEyeCareDeviceRequest(any(), any(), any(), any(), any());
    }

    @Test
    void createAssessmentWithEyeCare_ShouldNotCreateDeviceRequest_WhenGlassDetailsAbsent() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.EYE_CARE);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        EyeCareDTO eyeCareDTO = new EyeCareDTO();
        eyeCareDTO.setEyeTestOutcomes(List.of("normal"));
        assessmentDetailsDTO.setEyeCare(eyeCareDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));

        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(new Observation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(TestDataProvider.getHouseHoldMember());
        when(patientService.getPatientVitals(any())).thenReturn(TestDataProvider.getPregnancyInfo());

        //when
        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        //then
        Assertions.assertNotNull(result);
        verify(fhirAssessmentMapper, times(1)).createEyeCareObservation(any(), any(), any(), any(), any());
        verify(fhirAssessmentMapper, never()).createEyeCareDeviceRequest(any(), any(), any(), any(), any());
    }

    @Test
    void createAssessmentWithEyeCare_shouldMapMobileEyeCareSectionPayload() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.EYE_CARE);
        EyeCareDTO eyeCareDTO = new EyeCareDTO();
        eyeCareDTO.setEyeTestOutcomes(List.of("presbyopia"));
        eyeCareDTO.setTypeOfFrame("Metal");
        eyeCareDTO.setHaveTheGlassesBeenSold(Constants.YES);
        eyeCareDTO.setFirstTimeUser(Constants.YES);
        eyeCareDTO.setGlassPower("+1.50");
        eyeCareDTO.setTypeOfGlass("biFocal");
        EyeCareSectionDTO eyeCareSection = new EyeCareSectionDTO();
        eyeCareSection.setEyeCare(eyeCareDTO);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setEyeCareSection(eyeCareSection);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        stubCommonCommunityAssessmentMocks();

        ArgumentCaptor<EyeCareDTO> eyeCareCaptor = ArgumentCaptor.forClass(EyeCareDTO.class);
        assessmentService.createAssessment(assessmentDTO);

        verify(fhirAssessmentMapper).createEyeCareObservation(any(), any(),
                eq(Constants.EYE_CARE_VITALS), eyeCareCaptor.capture(), nullable(String.class));
        EyeCareDTO mapped = eyeCareCaptor.getValue();
        Assertions.assertEquals(List.of("presbyopia"), mapped.getEyeTestOutcomes());
        Assertions.assertEquals("Metal", mapped.getTypeOfFrame());
        Assertions.assertEquals(Constants.YES, mapped.getHaveTheGlassesBeenSold());
        Assertions.assertEquals(Constants.YES, mapped.getFirstTimeUser());
        Assertions.assertEquals("+1.50", mapped.getGlassPower());
        Assertions.assertEquals("biFocal", mapped.getTypeOfGlass());
        verify(fhirAssessmentMapper, times(1)).createEyeCareDeviceRequest(any(), any(), any(), any(), any());
    }

    @Test
    void createAssessmentWithEyeCare_shouldStoreReferPlaceFromMobileEyeCareSection() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.EYE_CARE);
        EyeCareDTO eyeCareDTO = new EyeCareDTO();
        eyeCareDTO.setReferPlace("PSP Camp");
        EyeCareSectionDTO eyeCareSection = new EyeCareSectionDTO();
        eyeCareSection.setEyeCare(eyeCareDTO);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setEyeCareSection(eyeCareSection);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        stubCommonCommunityAssessmentMocks();

        ArgumentCaptor<EyeCareDTO> eyeCareCaptor = ArgumentCaptor.forClass(EyeCareDTO.class);
        assessmentService.createAssessment(assessmentDTO);

        verify(fhirAssessmentMapper).createEyeCareObservation(any(), any(),
                eq(Constants.EYE_CARE_VITALS), eyeCareCaptor.capture(), nullable(String.class));
        Assertions.assertEquals("PSP Camp", eyeCareCaptor.getValue().getReferPlace());
    }

    @Test
    void assessmentDetails_shouldDeserializeMobileEyeCareSectionJson() throws Exception {
        String json = """
                {
                  "eye_care": {
                    "generalInformation": {"camp": "village"},
                    "eyeCare": {
                      "typeOfFrame": "Metal",
                      "haveTheGlassesBeenSold": "Yes",
                      "firstTimeUser": "Yes",
                      "glassPower": "+1.00",
                      "typeOfGlass": "biFocal",
                      "eyeTestOutcomes": ["presbyopia"],
                      "referPlace": "PSP Camp"
                    }
                  }
                }
                """;
        AssessmentDetailsDTO details = new ObjectMapper().readValue(json, AssessmentDetailsDTO.class);
        Assertions.assertNotNull(details.getEyeCareSection());
        Assertions.assertNotNull(details.getEyeCareSection().getEyeCare());
        Assertions.assertEquals("Metal", details.getEyeCareSection().getEyeCare().getTypeOfFrame());
        Assertions.assertEquals("PSP Camp", details.getEyeCareSection().getEyeCare().getReferPlace());
    }

    private void stubCommonCommunityAssessmentMocks() {
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.createEncounter(any(), any(), any(), any())).thenReturn(TestConstants.BLANK_STRING);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(new Observation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(TestDataProvider.getHouseHoldMember());
        when(patientService.getPatientVitals(any())).thenReturn(TestDataProvider.getPregnancyInfo());
    }

    @Test
    void createAssessmentWithCataract_shouldInvokeEyeCareObservationAndCataractObservation() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.CATARACT);
        CataractDetailsDTO details = new CataractDetailsDTO();
        details.setEyeTestOutcomes(List.of("normal"));
        CataractDTO cataractDTO = new CataractDTO();
        cataractDTO.setCataract(details);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setCataract(cataractDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        stubCommonCommunityAssessmentMocks();

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        Assertions.assertEquals(Constants.CATARACT, result.getReferralTicketType());
        verify(fhirAssessmentMapper, times(1)).createEyeCareObservation(any(), any(),
                eq(Constants.EYE_CARE_VITALS), any(EyeCareDTO.class), nullable(String.class));
        verify(fhirAssessmentMapper, times(1)).createCatractObservation(any(), any(),
                eq(Constants.CATARACT_VITALS), any(CataractDTO.class), nullable(String.class));
        verify(fhirAssessmentMapper, never()).createValueProcedure(any(), any(), anyString(), anyString());
    }

    @Test
    void createAssessmentWithCataract_shouldMapCataractDetailsToEyeCareDto() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.CATARACT);
        CataractDetailsDTO details = new CataractDetailsDTO();
        details.setEyeTestOutcomes(List.of("outcomeA", "outcomeB"));
        details.setTypeOfFrame("metal");
        details.setHaveTheGlassesBeenSold(Constants.YES);
        details.setFirstTimeUser(Constants.NO);
        details.setGlassPower("+1.5");
        details.setTypeOfGlass("bifocal");
        details.setReferPlace("medicalCollegeHospital");
        CataractDTO cataractDTO = new CataractDTO();
        cataractDTO.setCataract(details);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setCataract(cataractDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        stubCommonCommunityAssessmentMocks();

        ArgumentCaptor<EyeCareDTO> eyeCareCaptor = ArgumentCaptor.forClass(EyeCareDTO.class);
        assessmentService.createAssessment(assessmentDTO);

        verify(fhirAssessmentMapper).createEyeCareObservation(any(), any(),
                eq(Constants.EYE_CARE_VITALS), eyeCareCaptor.capture(), nullable(String.class));
        EyeCareDTO mapped = eyeCareCaptor.getValue();
        Assertions.assertEquals(List.of("outcomeA", "outcomeB"), mapped.getEyeTestOutcomes());
        Assertions.assertEquals("metal", mapped.getTypeOfFrame());
        Assertions.assertEquals(Constants.YES, mapped.getHaveTheGlassesBeenSold());
        Assertions.assertEquals(Constants.NO, mapped.getFirstTimeUser());
        Assertions.assertEquals("+1.5", mapped.getGlassPower());
        Assertions.assertEquals("bifocal", mapped.getTypeOfGlass());
        Assertions.assertEquals("medicalCollegeHospital", mapped.getReferPlace());
    }

    @Test
    void createAssessmentWithCataract_shouldCreateEyeCareDeviceRequest_whenGlassDetailsPresentInCataractDetails() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.CATARACT);
        CataractDetailsDTO details = new CataractDetailsDTO();
        details.setEyeTestOutcomes(List.of("normal"));
        details.setHaveTheGlassesBeenSold(Constants.YES);
        CataractDTO cataractDTO = new CataractDTO();
        cataractDTO.setCataract(details);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setCataract(cataractDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        stubCommonCommunityAssessmentMocks();

        assessmentService.createAssessment(assessmentDTO);

        verify(fhirAssessmentMapper, times(1)).createEyeCareDeviceRequest(any(), any(),
                eq(Constants.EYE_CARE_VITALS), any(EyeCareDTO.class), nullable(String.class));
    }

    @Test
    void createAssessmentWithCataract_shouldInvokeCreateValueProcedureForEachOperationName() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.CATARACT);
        CataractDetailsDTO details = new CataractDetailsDTO();
        details.setEyeTestOutcomes(List.of("normal"));
        details.setOperationName(List.of("Cataracts", "DCT"));
        CataractDTO cataractDTO = new CataractDTO();
        cataractDTO.setCataract(details);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setCataract(cataractDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        stubCommonCommunityAssessmentMocks();

        assessmentService.createAssessment(assessmentDTO);

        verify(fhirAssessmentMapper, times(1)).createValueProcedure(any(), any(), eq("Cataracts"),
                eq(Constants.OBSERVATION_CATARACT));
        verify(fhirAssessmentMapper, times(1)).createValueProcedure(any(), any(), eq("DCT"),
                eq(Constants.OBSERVATION_CATARACT));
    }

    @Test
    void createAssessmentWithCataract_shouldNotInvokeProcedure_whenOperationNameNullOrEmpty() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.CATARACT);
        CataractDetailsDTO details = new CataractDetailsDTO();
        details.setEyeTestOutcomes(List.of("normal"));
        details.setOperationName(null);
        CataractDTO cataractDTO = new CataractDTO();
        cataractDTO.setCataract(details);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setCataract(cataractDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        stubCommonCommunityAssessmentMocks();

        assessmentService.createAssessment(assessmentDTO);

        verify(fhirAssessmentMapper, never()).createValueProcedure(any(), any(), any(), any());
    }

    @Test
    void createAssessmentWithCataract_shouldSkipCataractFlow_whenAssessmentDetailsCataractNull() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.CATARACT);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setCataract(null);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        stubCommonCommunityAssessmentMocks();

        assessmentService.createAssessment(assessmentDTO);

        verify(fhirAssessmentMapper, never()).createCatractObservation(any(), any(), any(), any(), any());
        verify(fhirAssessmentMapper, never()).createEyeCareObservation(any(), any(), any(), any(), any());
    }

    @Test
    void createAssessmentWithCataract_shouldSkipEyeCareAndCataractObservations_whenInnerCataractDetailsNull() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.CATARACT);
        CataractDTO cataractDTO = new CataractDTO();
        cataractDTO.setCataract(null);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setCataract(cataractDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        stubCommonCommunityAssessmentMocks();

        assessmentService.createAssessment(assessmentDTO);

        verify(fhirAssessmentMapper, never()).createEyeCareObservation(any(), any(), any(), any(), any());
        verify(fhirAssessmentMapper, never()).createCatractObservation(any(), any(), any(), any(), any());
    }

    @Test
    void createAssessmentWithCataract_shouldInvokeNcdVitals_whenNcdPresent() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.CATARACT);
        CataractDetailsDTO details = new CataractDetailsDTO();
        details.setEyeTestOutcomes(List.of("normal"));
        CataractDTO cataractDTO = new CataractDTO();
        cataractDTO.setCataract(details);
        NCDDTO ncdDTO = new NCDDTO();
        BpLogDTO bpLog = new BpLogDTO();
        bpLog.setHeight(150.0);
        bpLog.setWeight(45.0);
        bpLog.setBmi(20.0);
        bpLog.setIsRegularSmoker(Boolean.FALSE);
        ncdDTO.setBpLog(bpLog);
        GlucoseLogDTO glucoseLog = new GlucoseLogDTO();
        ncdDTO.setGlucoseLog(glucoseLog);
        cataractDTO.setNcd(ncdDTO);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setCataract(cataractDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        stubCommonCommunityAssessmentMocks();
        doNothing().when(fhirAssessmentMapper).createObservationComponent(
                any(Double.class), anyString(), any(List.class), anyString());
        doNothing().when(fhirAssessmentMapper).createObservationComponent(
                any(Boolean.class), anyString(), any(List.class));
        doNothing().when(fhirAssessmentMapper).createVitalObservation(
                any(Bundle.class), any(EncounterDetailsDTO.class), anyString(), any(Double.class), anyString());
        doNothing().when(fhirAssessmentMapper).createVitalObservation(
                any(Bundle.class), any(EncounterDetailsDTO.class), anyString(), any(String.class), anyString());
        doNothing().when(fhirAssessmentMapper).createBPVitalObservation(
                any(Bundle.class), any(EncounterDetailsDTO.class), anyString(), any(BpLogDTO.class), anyString());
        doNothing().when(fhirAssessmentMapper).createBGVitalObservation(
                any(Bundle.class), any(EncounterDetailsDTO.class), anyString(), any(GlucoseLogDTO.class), anyString());
        when(fhirAssessmentMapper.addObservationToBundle(any(Observation.class), any(Bundle.class), any()))
                .thenReturn(TestConstants.BLANK_STRING);
        doNothing().when(patientService).createBMIObservation(any(), any());

        assessmentService.createAssessment(assessmentDTO);

        verify(fhirAssessmentMapper, atLeastOnce()).createBPVitalObservation(any(), any(), anyString(), any(),
                nullable(String.class));
        verify(fhirAssessmentMapper, atLeastOnce()).createBGVitalObservation(any(), any(), anyString(), any(),
                nullable(String.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void createAssessmentWithCataract_shouldKeepCampDateWithoutDerivingCampType() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.CATARACT);

        CataractDetailsDTO details = new CataractDetailsDTO();
        details.setEyeTestOutcomes(List.of("normal"));
        CataractDTO cataractDTO = new CataractDTO();
        cataractDTO.setCataract(details);
        Map<String, Object> generalInformation = new HashMap<>();
        generalInformation.put("camp_date", "2026-05-03T00:00:00+00:00");
        cataractDTO.setGeneralInformation(generalInformation);

        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setCataract(cataractDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        stubCommonCommunityAssessmentMocks();

        assessmentService.createAssessment(assessmentDTO);

        ArgumentCaptor<Map<String, Object>> generalInfoCaptor = ArgumentCaptor.forClass(Map.class);
        verify(fhirAssessmentMapper, atLeastOnce()).applyGeneralInformationExtension(any(), anyString(),
                generalInfoCaptor.capture());
        Map<String, Object> appliedGeneralInfo = generalInfoCaptor.getValue();
        Assertions.assertEquals("2026-05-03T00:00:00+00:00", appliedGeneralInfo.get("camp_date"));
        Assertions.assertNull(appliedGeneralInfo.get("camp_type"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void createAssessmentWithCataract_shouldPreserveExistingCampTypeInGeneralInformation() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.CATARACT);

        CataractDetailsDTO details = new CataractDetailsDTO();
        details.setEyeTestOutcomes(List.of("normal"));
        CataractDTO cataractDTO = new CataractDTO();
        cataractDTO.setCataract(details);
        Map<String, Object> generalInformation = new HashMap<>();
        generalInformation.put("camp_date", "2026-05-03T00:00:00+00:00");
        generalInformation.put("camp_type", "Standalone");
        cataractDTO.setGeneralInformation(generalInformation);

        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setCataract(cataractDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        stubCommonCommunityAssessmentMocks();

        assessmentService.createAssessment(assessmentDTO);

        ArgumentCaptor<Map<String, Object>> generalInfoCaptor = ArgumentCaptor.forClass(Map.class);
        verify(fhirAssessmentMapper, atLeastOnce()).applyGeneralInformationExtension(any(), anyString(),
                generalInfoCaptor.capture());
        Map<String, Object> appliedGeneralInfo = generalInfoCaptor.getValue();
        Assertions.assertEquals("2026-05-03T00:00:00+00:00", appliedGeneralInfo.get("camp_date"));
        Assertions.assertEquals("Standalone", appliedGeneralInfo.get("camp_type"));
    }

    @Test
    void createAssessmentWithChildImmunization_MixedVaccinations_ReferralCreated() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.CHILD_IMMUNIZATION);
        assessmentDTO.setPatientStatus(Constants.REFERRED);

        ChildVaccinationDTO vaccinated = new ChildVaccinationDTO();
        vaccinated.setVaccineName("BCG");
        vaccinated.setStatus(Constants.VACCINATED);
        vaccinated.setVaccinatedDate(new Date());

        ChildVaccinationDTO missed = new ChildVaccinationDTO();
        missed.setVaccineName("OPV-1");
        missed.setStatus(Constants.MISSED);
        missed.setReason("Child was sick on scheduled date");

        ChildImmunizationDTO childImmunizationDTO = new ChildImmunizationDTO();
        childImmunizationDTO.setVaccinations(List.of(vaccinated, missed));
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setChildImmunization(childImmunizationDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        stubCommonCommunityAssessmentMocks();
        when(patientService.createReferralTicket(any(), any(), anyBoolean(), anyBoolean(), any()))
                .thenReturn(new com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralDetailsDTO());

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        ArgumentCaptor<ChildVaccinationDTO> vaccinationCaptor = ArgumentCaptor.forClass(ChildVaccinationDTO.class);
        verify(immunisationService, times(2)).addImmunizationEntry(any(), any(), any(), any(),
                vaccinationCaptor.capture(), any(List.class), any(List.class));
        List<String> capturedNames = vaccinationCaptor.getAllValues().stream()
                .map(ChildVaccinationDTO::getVaccineName).toList();
        Assertions.assertTrue(capturedNames.containsAll(List.of("BCG", "OPV-1")));
        verify(immunisationService, times(1)).addImmunizationSummaryObservation(any(), any(), any(), any(),
                any(List.class), any(List.class));
        verify(patientService, times(1)).createReferralTicket(any(), any(), anyBoolean(), anyBoolean(), any());
    }

    @Test
    void createAssessmentWithChildImmunization_EmptyVaccinationList_NoImmunizationResourcesCreated() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.CHILD_IMMUNIZATION);

        ChildImmunizationDTO childImmunizationDTO = new ChildImmunizationDTO();
        childImmunizationDTO.setVaccinations(Collections.emptyList());
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setChildImmunization(childImmunizationDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        stubCommonCommunityAssessmentMocks();

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        verify(immunisationService, never()).addImmunizationEntry(any(), any(), any(), any(), any(), any(List.class), any(List.class));
        verify(immunisationService, never()).addImmunizationSummaryObservation(any(), any(), any(), any(), any(List.class), any(List.class));
    }

    @Test
    void createAssessmentWithChildImmunization_NotReferred_NoReferralTicketCreated() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.CHILD_IMMUNIZATION);
        assessmentDTO.setPatientStatus(Constants.RECOVERED);

        ChildVaccinationDTO vaccinated = new ChildVaccinationDTO();
        vaccinated.setVaccineName("BCG");
        vaccinated.setStatus(Constants.VACCINATED);
        vaccinated.setVaccinatedDate(new Date());

        ChildImmunizationDTO childImmunizationDTO = new ChildImmunizationDTO();
        childImmunizationDTO.setVaccinations(List.of(vaccinated));
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setChildImmunization(childImmunizationDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        stubCommonCommunityAssessmentMocks();

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        verify(immunisationService, times(1)).addImmunizationEntry(any(), any(), any(), any(), any(), any(List.class), any(List.class));
        verify(immunisationService, times(1)).addImmunizationSummaryObservation(any(), any(), any(), any(), any(List.class), any(List.class));
        verify(patientService, never()).createReferralTicket(any(), any(), anyBoolean(), anyBoolean(), any());
    }

    @Test
    void createAssessmentWithOtherServices_storesScreeningQuestionAnswers() throws Exception {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.OTHER_SERVICES);
        assessmentDTO.setPatientStatus(Constants.RECOVERED);

        String payload = """
                {
                  "other_services": {
                    "screeningQuestions": {
                      "osQ1Fever": "no",
                      "osQ2Diarrhea": "no",
                      "osQ3HeadacheFever": "no",
                      "osQ4BlistersRashes": "no",
                      "osQ5Cough": "no",
                      "osQ6ChestWall": "no",
                      "osQ7RapidBreathing": "no",
                      "osQ8Convulsions": "no",
                      "osQ9Itching": "no",
                      "osQ10CoughTwoWeeks": "no",
                      "osQ11WeightLoss": "no",
                      "osQ12AfternoonFever": "no",
                      "osQ13EyeProblem": "no",
                      "osQ14Others": "no"
                    }
                  }
                }
                """;
        AssessmentDetailsDTO assessmentDetailsDTO = new ObjectMapper().readValue(payload, AssessmentDetailsDTO.class);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        stubCommonCommunityAssessmentMocks();
        doAnswer(invocation -> {
            List<Observation.ObservationComponentComponent> components = invocation.getArgument(2);
            components.add(new Observation.ObservationComponentComponent());
            return null;
        }).when(fhirAssessmentMapper).createObservationComponent(anyString(), anyString(), any(List.class));

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        Assertions.assertEquals(Constants.OTHER_SERVICES, result.getReferralTicketType());
        Assertions.assertEquals(14, assessmentDetailsDTO.getOtherServices().getScreeningQuestions().size());
        verify(fhirAssessmentMapper).setObservation(any(), eq(Constants.OTHER_SERVICES), eq(Constants.OTHER_SERVICES));
        verify(fhirAssessmentMapper, times(14)).createObservationComponent(eq("no"), anyString(), any(List.class));
        verify(fhirAssessmentMapper).createObservationComponent(eq("no"), eq("osQ1Fever"), any(List.class));
        verify(fhirAssessmentMapper).createObservationComponent(eq("no"), eq("osQ14Others"), any(List.class));
        verify(fhirAssessmentMapper).addObservationToBundle(any(Observation.class), any(Bundle.class), any());
        verify(patientService, never()).createReferralTicket(any(), any(), anyBoolean(), anyBoolean(), any());
    }

    @Test
    void createAssessmentWithOtherServices_emptyScreeningQuestions_skipsObservation() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.OTHER_SERVICES);
        OtherServicesDTO otherServicesDTO = new OtherServicesDTO();
        otherServicesDTO.setScreeningQuestions(Collections.emptyMap());
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setOtherServices(otherServicesDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        stubCommonCommunityAssessmentMocks();

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        verify(fhirAssessmentMapper, never()).addObservationToBundle(any(), any(), any());
    }

    @Test
    void createAssessmentWithOtherServices_storesMatchedLogicIdsOnSummary() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.OTHER_SERVICES);
        assessmentDTO.setPatientStatus(Constants.RECOVERED);
        OtherServicesDTO otherServicesDTO = new OtherServicesDTO();
        otherServicesDTO.setScreeningQuestions(Map.of("osQ1Fever", "yes"));
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setOtherServices(otherServicesDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);
        SummaryDTO summary = new SummaryDTO();
        summary.setMatchedLogicIds(List.of("L1", "L2", "L3", "L4", "L5", "L6", "L7", "L8"));
        summary.setReferralFacilityType("TB Diagnostic Center");
        assessmentDTO.setSummary(summary);

        stubCommonCommunityAssessmentMocks();
        doAnswer(invocation -> {
            List<Observation.ObservationComponentComponent> components = invocation.getArgument(2);
            components.add(new Observation.ObservationComponentComponent());
            return null;
        }).when(fhirAssessmentMapper).createObservationComponent(anyString(), anyString(), any(List.class));

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        verify(fhirAssessmentMapper).setObservation(any(), eq(Constants.SUMMARY), eq(Constants.SUMMARY));
        verify(fhirAssessmentMapper).createObservationComponentWithCodeList(
                eq(List.of("L1", "L2", "L3", "L4", "L5", "L6", "L7", "L8")),
                eq(Constants.MATCHED_LOGIC_IDS), any(List.class));
        verify(fhirAssessmentMapper).createObservationComponent(eq("TB Diagnostic Center"),
                eq(Constants.REFERRAL_FACILITY_TYPE), any(List.class));
    }

    @Test
    void createAssessmentWithPregnancyOutcome_DeliveryWithLiveBirths() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.PREGNANCYOUTCOME);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        PregnancyOutcomeDTO po = new PregnancyOutcomeDTO();
        PregnancyOutcomeDeliveryDTO delivery = new PregnancyOutcomeDeliveryDTO();
        delivery.setLiveBirthNumbers(1);
        delivery.setStillbirthNumbers(0);
        delivery.setDateOfDelivery(new Date());
        delivery.setPlaceOfDelivery("Hospital");
        po.setDeliveryOutcomes(delivery);
        assessmentDetailsDTO.setPregnancyOutcome(po);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));

        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(new Observation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(TestDataProvider.getHouseHoldMember());
        when(patientService.getPatientVitals(any())).thenReturn(TestDataProvider.getPregnancyInfo());
        doNothing().when(patientService).updatePatientStatus(any(), any(), any(), any(), any(), any());

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        verify(patientService, times(1)).updatePatientStatus(any(), any(), any(), any(), any(), any());
        verify(fhirAssessmentMapper, times(1)).createPregnancyOutcomeDeliveryObservation(any(), any(), any(), any());
    }

    @Test
    void createAssessmentWithPregnancyOutcome_MaternalDeath() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.PREGNANCYOUTCOME);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        PregnancyOutcomeDTO po = new PregnancyOutcomeDTO();
        PregnancyOutcomeMaternalDeathDTO maternalDeath = new PregnancyOutcomeMaternalDeathDTO();
        maternalDeath.setTimeOfDeath("during_labour");
        po.setMaternalDeath(maternalDeath);
        assessmentDetailsDTO.setPregnancyOutcome(po);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));

        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(new Observation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(TestDataProvider.getHouseHoldMember());
        when(patientService.getPatientVitals(any())).thenReturn(TestDataProvider.getPregnancyInfo());
        doNothing().when(patientService).handlePatientDeath(any(), any(), any(), any(), any());

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        verify(patientService, times(1)).handlePatientDeath(
                eq(Constants.PREGNANCYOUTCOME), any(Bundle.class), any(), any(), any());
        verify(fhirAssessmentMapper, times(1)).createPregnancyOutcomeMaternalDeathObservation(any(), any(), any(), any());
    }

    @Test
    void createAssessmentWithPregnancyOutcome_Abortion() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.PREGNANCYOUTCOME);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        PregnancyOutcomeDTO po = new PregnancyOutcomeDTO();
        PregnancyOutcomeAbortionDTO abortion = new PregnancyOutcomeAbortionDTO();
        abortion.setTypeOfAbortion("spontaneous");
        abortion.setGestationMonthAtAbortion(3);
        po.setAbortion(abortion);
        assessmentDetailsDTO.setPregnancyOutcome(po);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));

        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(new Observation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(TestDataProvider.getHouseHoldMember());
        when(patientService.getPatientVitals(any())).thenReturn(TestDataProvider.getPregnancyInfo());

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        verify(fhirAssessmentMapper, times(1)).createPregnancyOutcomeAbortionObservation(any(), any(), any(), any());
    }

    @Test
    void createAssessmentWithPregnancyOutcome_NullPregnancyOutcome_NoObservations() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.PREGNANCYOUTCOME);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setPregnancyOutcome(null);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));

        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(householdService.getHouseholdMemberById(any())).thenReturn(TestDataProvider.getHouseHoldMember());
        when(patientService.getPatientVitals(any())).thenReturn(TestDataProvider.getPregnancyInfo());

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        verify(fhirAssessmentMapper, never()).createPregnancyOutcomeAbortionObservation(any(), any(), any(), any());
        verify(fhirAssessmentMapper, never()).createPregnancyOutcomeDeliveryObservation(any(), any(), any(), any());
        verify(fhirAssessmentMapper, never()).createPregnancyOutcomeMaternalDeathObservation(any(), any(), any(), any());
    }

    @Test
    void createAssessmentWithPregnancyOutcome_DeliveryNoLiveBirths_NoFamilyPlanningTicket() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.PREGNANCYOUTCOME);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        PregnancyOutcomeDTO po = new PregnancyOutcomeDTO();
        PregnancyOutcomeDeliveryDTO delivery = new PregnancyOutcomeDeliveryDTO();
        delivery.setLiveBirthNumbers(0);
        delivery.setStillbirthNumbers(1);
        delivery.setDateOfDelivery(new Date());
        po.setDeliveryOutcomes(delivery);
        assessmentDetailsDTO.setPregnancyOutcome(po);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));

        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(new Observation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(TestDataProvider.getHouseHoldMember());
        when(patientService.getPatientVitals(any())).thenReturn(TestDataProvider.getPregnancyInfo());
        doNothing().when(patientService).updatePatientStatus(any(), any(), any(), any(), any(), any());

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        verify(patientService, never()).createReferralTicket(any(), any(), anyBoolean(), anyBoolean(), any());
    }

    @Test
    void createAssessmentWithPregnancyOutcome_WithAncServicesBirthPreparedness() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.PREGNANCYOUTCOME);
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        PregnancyOutcomeDTO po = new PregnancyOutcomeDTO();
        AncServicesBirthPreparednessDTO ancServices = new AncServicesBirthPreparednessDTO();
        ancServices.setAncVisitsOtherProviders("1");
        po.setAncServicesBirthPreparedness(ancServices);
        assessmentDetailsDTO.setPregnancyOutcome(po);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));

        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(new Observation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(TestDataProvider.getHouseHoldMember());
        when(patientService.getPatientVitals(any())).thenReturn(TestDataProvider.getPregnancyInfo());

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        verify(fhirAssessmentMapper, times(1)).createAncBirthPreparednessObservation(any(), any(), any(), any());
    }

    @Test
    void createAssessment_ExternalMember_PatientReferenceAlreadySet_WithPrefix() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.NCD);
        EncounterDetailsDTO encounter = assessmentDTO.getEncounter();
        encounter.setReferred(Boolean.FALSE);
        encounter.setHouseholdId(null);
        encounter.setPatientReference("Patient/existing-patient-id");
        encounter.setMemberId(null);
        assessmentDTO.setEncounter(encounter);

        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        NCDDTO ncdDTO = new NCDDTO();
        BpLogDTO bpLogDTO = new BpLogDTO();
        bpLogDTO.setHeight(TestConstants.ONE_DOUBLE);
        bpLogDTO.setWeight(TestConstants.ONE_DOUBLE);
        bpLogDTO.setBmi(TestConstants.ONE_DOUBLE);
        ncdDTO.setBpLog(bpLogDTO);
        SymptomsLogDTO symptomsLogDTO = new SymptomsLogDTO();
        symptomsLogDTO.setCompliance(TestConstants.STRING_VALUE);
        ncdDTO.setSymptomsLog(symptomsLogDTO);
        assessmentDetailsDTO.setNcd(ncdDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));

        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(new Observation());
        doNothing().when(fhirAssessmentMapper).createObservationComponent(anyDouble(), anyString(), any(List.class), anyString());
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(householdService.getHouseholdMemberById(any())).thenReturn(TestDataProvider.getHouseHoldMember());
        when(patientService.getPatientVitals(any())).thenReturn(TestDataProvider.getPregnancyInfo());

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        Assertions.assertEquals("Patient/existing-patient-id", assessmentDTO.getEncounter().getPatientReference());
        verify(patientService, never()).setPatientReferenceInEncounterDetails(any(), any());
    }

    @Test
    void createAssessment_ExternalMember_PatientReferenceWithoutPrefix_PrefixAdded() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.NCD);
        EncounterDetailsDTO encounter = assessmentDTO.getEncounter();
        encounter.setReferred(Boolean.FALSE);
        encounter.setHouseholdId(null);
        encounter.setPatientReference("existing-patient-id");
        encounter.setMemberId(null);
        assessmentDTO.setEncounter(encounter);

        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        NCDDTO ncdDTO = new NCDDTO();
        BpLogDTO bpLogDTO = new BpLogDTO();
        bpLogDTO.setHeight(TestConstants.ONE_DOUBLE);
        bpLogDTO.setWeight(TestConstants.ONE_DOUBLE);
        bpLogDTO.setBmi(TestConstants.ONE_DOUBLE);
        ncdDTO.setBpLog(bpLogDTO);
        SymptomsLogDTO symptomsLogDTO = new SymptomsLogDTO();
        symptomsLogDTO.setCompliance(TestConstants.STRING_VALUE);
        ncdDTO.setSymptomsLog(symptomsLogDTO);
        assessmentDetailsDTO.setNcd(ncdDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));

        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(new Observation());
        doNothing().when(fhirAssessmentMapper).createObservationComponent(anyDouble(), anyString(), any(List.class), anyString());
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(householdService.getHouseholdMemberById(any())).thenReturn(TestDataProvider.getHouseHoldMember());
        when(patientService.getPatientVitals(any())).thenReturn(TestDataProvider.getPregnancyInfo());

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        Assertions.assertTrue(assessmentDTO.getEncounter().getPatientReference().startsWith("Patient/"));
        verify(patientService, never()).setPatientReferenceInEncounterDetails(any(), any());
    }

    @Test
    void createAssessment_ExternalMember_MemberIdSet_LooksUpPatientReference() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.NCD);
        EncounterDetailsDTO encounter = assessmentDTO.getEncounter();
        encounter.setReferred(Boolean.FALSE);
        encounter.setHouseholdId(null);
        encounter.setPatientReference(null);
        encounter.setMemberId("member-id-123");
        assessmentDTO.setEncounter(encounter);

        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        NCDDTO ncdDTO = new NCDDTO();
        BpLogDTO bpLogDTO = new BpLogDTO();
        bpLogDTO.setHeight(TestConstants.ONE_DOUBLE);
        bpLogDTO.setWeight(TestConstants.ONE_DOUBLE);
        bpLogDTO.setBmi(TestConstants.ONE_DOUBLE);
        ncdDTO.setBpLog(bpLogDTO);
        SymptomsLogDTO symptomsLogDTO = new SymptomsLogDTO();
        symptomsLogDTO.setCompliance(TestConstants.STRING_VALUE);
        ncdDTO.setSymptomsLog(symptomsLogDTO);
        assessmentDetailsDTO.setNcd(ncdDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        HouseholdMemberDTO memberWithRef = TestDataProvider.getHouseHoldMember();
        memberWithRef.setPatientReference("Patient/member-patient-ref");

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));

        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(new Observation());
        doNothing().when(fhirAssessmentMapper).createObservationComponent(anyDouble(), anyString(), any(List.class), anyString());
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(householdService.getHouseholdMemberById("member-id-123")).thenReturn(memberWithRef);
        when(patientService.getPatientVitals(any())).thenReturn(TestDataProvider.getPregnancyInfo());

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        Assertions.assertEquals("Patient/member-patient-ref", assessmentDTO.getEncounter().getPatientReference());
        verify(patientService, never()).setPatientReferenceInEncounterDetails(any(), any());
    }

    @Test
    void createAssessment_ExternalMember_NoMemberIdNoPatientRef_DelegatesToPatientService() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.NCD);
        EncounterDetailsDTO encounter = assessmentDTO.getEncounter();
        encounter.setReferred(Boolean.FALSE);
        encounter.setHouseholdId(null);
        encounter.setPatientReference(null);
        encounter.setMemberId(null);
        assessmentDTO.setEncounter(encounter);

        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        NCDDTO ncdDTO = new NCDDTO();
        BpLogDTO bpLogDTO = new BpLogDTO();
        bpLogDTO.setHeight(TestConstants.ONE_DOUBLE);
        bpLogDTO.setWeight(TestConstants.ONE_DOUBLE);
        bpLogDTO.setBmi(TestConstants.ONE_DOUBLE);
        ncdDTO.setBpLog(bpLogDTO);
        SymptomsLogDTO symptomsLogDTO = new SymptomsLogDTO();
        symptomsLogDTO.setCompliance(TestConstants.STRING_VALUE);
        ncdDTO.setSymptomsLog(symptomsLogDTO);
        assessmentDetailsDTO.setNcd(ncdDTO);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));

        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(new Observation());
        doNothing().when(fhirAssessmentMapper).createObservationComponent(anyDouble(), anyString(), any(List.class), anyString());
        doNothing().when(patientService).setPatientReferenceInEncounterDetails(any(), any());
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(householdService.getHouseholdMemberById(any())).thenReturn(TestDataProvider.getHouseHoldMember());
        when(patientService.getPatientVitals(any())).thenReturn(TestDataProvider.getPregnancyInfo());

        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(result);
        verify(patientService, times(1)).setPatientReferenceInEncounterDetails(any(), any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void createAssessmentWithFamilyPlanning() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType("FAMILY_PLANNING");
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDetailsDTO.setFamilyPlanning(new FamilyPlanningDTO());
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);
        FamilyPlanningDTO familyPlanningDTO = assessmentDTO.getAssessmentDetails().getFamilyPlanning();
        familyPlanningDTO.setReferral("referred");
        familyPlanningDTO.setFamilyPlanningMethods(List.of(TestConstants.STRING_VALUE));
        familyPlanningDTO.setAgeOfLastChild("2024-02-19T00:00:00+00:00");
        familyPlanningDTO.setNumberOfLivingChildren("2");
        familyPlanningDTO.setDesireForChildrenInFuture("yesWithin2Yrs");
        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();
        pregnancyInfo.setDateOfDelivery(new Date());
        pregnancyInfo.setPncCreatedDate(new Date());

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Encounter", List.of(TestConstants.BLANK_STRING));
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();

        Observation observation = new Observation();

        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(TestDataProvider.getSubstanceAbuseObservation());
        when(householdService.getHouseholdMemberById(any())).thenReturn(householdMemberDTO);
        when(fhirAssessmentMapper.createFamilyPlanningMethodsObservation(familyPlanningDTO.getFamilyPlanningMethods(),
                assessmentDTO.getEncounter(), Constants.FAMILY_PLANNING_METHODS,
                null)).thenReturn(observation);
        doNothing().when(fhirAssessmentMapper).createObservationComponent(anyString(), anyString(), any(List.class));
        when(patientService.getPatientVitals(any())).thenReturn(pregnancyInfo);

        //then
        AssessmentDTO result = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void createComponentsForPncMotherSerializesJsonComponents() {
        PncMotherDTO pncMotherDTO = new PncMotherDTO();
        Map<String, Object> illness = new HashMap<>();
        illness.put("fever", Boolean.TRUE);
        Map<String, Object> risks = new HashMap<>();
        risks.put("hypertension", Boolean.TRUE);
        pncMotherDTO.setPncIllness(illness);
        pncMotherDTO.setMotherRisks(risks);
        pncMotherDTO.setPncGaps(List.of("visit_gap"));

        List<Observation.ObservationComponentComponent> components =
                ReflectionTestUtils.invokeMethod(assessmentService, "createComponentsForPncMother", pncMotherDTO);

        Assertions.assertNotNull(components);
        verify(fhirAssessmentMapper, times(1)).createObservationComponentJsonValue(anyString(),
                eq(Constants.PNC_COMPONENT_PNC_ILLNESS), any(List.class));
        verify(fhirAssessmentMapper, times(1)).createObservationComponentJsonValue(anyString(),
                eq(Constants.PNC_COMPONENT_MOTHER_RISKS), any(List.class));
        verify(fhirAssessmentMapper, times(1)).createObservationComponentJsonValue(anyString(),
                eq(Constants.PNC_COMPONENT_PNC_GAPS), any(List.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void createCommunityNCD_withFullOptionalVitals() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        Bundle bundle = new Bundle();
        NCDDTO ncdDTO = buildCommunityNcdWithOptionalVitals();
        stubCommunityNcdVitalMocks();

        ReflectionTestUtils.invokeMethod(assessmentService, "createCommunityNCD", ncdDTO, assessmentDTO, bundle);

        verify(fhirAssessmentMapper).createBGVitalObservation(any(), any(), eq(Constants.BG), any(GlucoseLogDTO.class),
                nullable(String.class));
        verify(fhirAssessmentMapper).createVitalObservation(any(), any(), eq(Constants.DIAGNOSED_GLUCOSE),
                eq("yes"), nullable(String.class));
        verify(fhirAssessmentMapper).createVitalObservation(any(), any(), eq(Constants.HAS_SYMPTOMS),
                eq("true"), nullable(String.class));
        verify(fhirAssessmentMapper).createVitalObservation(any(), any(), eq(Constants.CVD_RISK_LEVEL),
                eq("high"), nullable(String.class));
        verify(fhirAssessmentMapper).createVitalObservation(any(), any(), eq(Constants.CVD_RISK_SCORE),
                eq(12), nullable(String.class));
        verify(fhirAssessmentMapper).createVitalObservation(any(), any(), eq(Constants.NCD_REFERRAL_FACILITY_TYPE),
                eq("phc"), nullable(String.class));
        verify(patientService, times(1)).createBMIObservation(any(ObservationDTO.class), eq(bundle));
        verify(fhirAssessmentMapper).addObservationToBundle(any(Observation.class), eq(bundle), any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void createCommunityNCD_bmiFromFetchedWeight_whenHeightOnly() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.getEncounter().setMemberId("member-1");
        Bundle bundle = new Bundle();
        BpLogDTO bpLog = new BpLogDTO();
        bpLog.setHeight(170.0);
        bpLog.setIsRegularSmoker(Boolean.TRUE);
        NCDDTO ncdDTO = new NCDDTO();
        ncdDTO.setBpLog(bpLog);
        ncdDTO.setSymptomsLog(new SymptomsLogDTO());
        Map<String, Double> weightResponse = new HashMap<>();
        weightResponse.put(Constants.WEIGHT, 70.0);
        when(medicalReviewANCService.getPatientWeight(any(RequestDTO.class))).thenReturn(weightResponse);
        stubCommunityNcdVitalMocks();

        ReflectionTestUtils.invokeMethod(assessmentService, "createCommunityNCD", ncdDTO, assessmentDTO, bundle);

        ArgumentCaptor<Double> bmiCaptor = ArgumentCaptor.forClass(Double.class);
        verify(fhirAssessmentMapper, times(2)).createVitalObservation(any(), any(), eq(Constants.BMI),
                bmiCaptor.capture(), nullable(String.class));
        Assertions.assertEquals(24.22, bmiCaptor.getAllValues().get(1), 0.01);
        verify(patientService, times(1)).createBMIObservation(any(ObservationDTO.class), eq(bundle));
        verify(tbMedicalReviewService, never()).getPatientHeight(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void createCommunityNCD_bmiFromFetchedHeight_whenWeightOnly() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.getEncounter().setMemberId("member-1");
        Bundle bundle = new Bundle();
        BpLogDTO bpLog = new BpLogDTO();
        bpLog.setWeight(70.0);
        bpLog.setIsRegularSmoker(Boolean.FALSE);
        NCDDTO ncdDTO = new NCDDTO();
        ncdDTO.setBpLog(bpLog);
        ncdDTO.setSymptomsLog(new SymptomsLogDTO());
        Map<String, Double> heightResponse = new HashMap<>();
        heightResponse.put(Constants.HEIGHT, 170.0);
        when(tbMedicalReviewService.getPatientHeight(any(RequestDTO.class))).thenReturn(heightResponse);
        stubCommunityNcdVitalMocks();

        ReflectionTestUtils.invokeMethod(assessmentService, "createCommunityNCD", ncdDTO, assessmentDTO, bundle);

        verify(tbMedicalReviewService).getPatientHeight(any(RequestDTO.class));
        ArgumentCaptor<Double> bmiCaptor = ArgumentCaptor.forClass(Double.class);
        verify(fhirAssessmentMapper, times(2)).createVitalObservation(any(), any(), eq(Constants.BMI),
                bmiCaptor.capture(), nullable(String.class));
        Assertions.assertEquals(24.22, bmiCaptor.getAllValues().get(1), 0.01);
        verify(patientService, times(1)).createBMIObservation(any(ObservationDTO.class), eq(bundle));
        verify(medicalReviewANCService, never()).getPatientWeight(any());
    }

    @Test
    void normalizeNcdForCommunity_copiesBiometricToBpLog() {
        NCDDTO ncd = new NCDDTO();
        BiometricDTO biometric = new BiometricDTO();
        biometric.setHeight(165.0);
        biometric.setWeight(60.0);
        biometric.setBmi(22.0);
        ncd.setBiometric(biometric);

        ReflectionTestUtils.invokeMethod(assessmentService, "normalizeNcdForCommunity", ncd);

        Assertions.assertNotNull(ncd.getBpLog());
        Assertions.assertEquals(165.0, ncd.getBpLog().getHeight());
        Assertions.assertEquals(60.0, ncd.getBpLog().getWeight());
        Assertions.assertEquals(22.0, ncd.getBpLog().getBmi());
        Assertions.assertNotNull(ncd.getSymptomsLog());
    }

    @Test
    void normalizeNcdForCommunity_nullNcd_doesNothing() {
        Assertions.assertDoesNotThrow(() ->
                ReflectionTestUtils.invokeMethod(assessmentService, "normalizeNcdForCommunity", new Object[]{null}));
    }

    @Test
    void hasNcdNestedEyeCarePayload_detectsReferPlaceAndGlassFields() {
        EyeCareDTO withRefer = new EyeCareDTO();
        withRefer.setReferPlace("clinic");
        Boolean hasRefer = ReflectionTestUtils.invokeMethod(assessmentService, "hasNcdNestedEyeCarePayload",
                withRefer);
        Assertions.assertTrue(hasRefer);

        EyeCareDTO withFrame = new EyeCareDTO();
        withFrame.setTypeOfFrame("metal");
        Boolean hasFrame = ReflectionTestUtils.invokeMethod(assessmentService, "hasNcdNestedEyeCarePayload",
                withFrame);
        Assertions.assertTrue(hasFrame);

        EyeCareDTO empty = new EyeCareDTO();
        Boolean hasEmpty = ReflectionTestUtils.invokeMethod(assessmentService, "hasNcdNestedEyeCarePayload", empty);
        Assertions.assertFalse(hasEmpty);
    }

    @Test
    void createAssessmentWithNcd_communityPath_createsSignsWhenNcdSymptomsPresent() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setAssessmentType(Constants.NCD);
        AssessmentDetailsDTO details = new AssessmentDetailsDTO();
        NCDDTO ncdDTO = buildCommunityNcdWithOptionalVitals();
        ncdDTO.getSymptomsLog().setNcdSymptoms(List.of("blurryVision"));
        details.setNcd(ncdDTO);
        assessmentDTO.setAssessmentDetails(details);

        stubCommonCommunityAssessmentMocks();
        stubCommunityNcdVitalMocks();
        Observation signsObservation = new Observation();
        when(fhirAssessmentMapper.createSignsObservation(any(), any(), eq(Constants.SIGNS), any()))
                .thenReturn(signsObservation);
        when(fhirAssessmentMapper.addObservationToBundle(eq(signsObservation), any(Bundle.class), any()))
                .thenReturn(TestConstants.BLANK_STRING);

        assessmentService.createAssessment(assessmentDTO);

        verify(fhirAssessmentMapper).createSignsObservation(eq(List.of("blurryVision")), any(),
                eq(Constants.SIGNS), any());
    }

    private NCDDTO buildCommunityNcdWithOptionalVitals() {
        BpLogDTO bpLog = new BpLogDTO();
        bpLog.setHeight(170.0);
        bpLog.setWeight(70.0);
        bpLog.setBmi(24.2);
        bpLog.setIsRegularSmoker(Boolean.TRUE);
        bpLog.setMedicationFrequencyBp("daily");
        bpLog.setDiagnosedBP("yes");
        bpLog.setDiagnosedBPMedication("metformin");

        GlucoseLogDTO glucoseLog = new GlucoseLogDTO();
        glucoseLog.setMedicationFrequencyBg("weekly");
        glucoseLog.setDiagnosedGlucose("yes");
        glucoseLog.setDiagnosedGlucoseMedication("insulin");

        SymptomsLogDTO symptomsLog = new SymptomsLogDTO();
        symptomsLog.setCompliance("good");
        symptomsLog.setHasSymptoms("true");
        symptomsLog.setNcdSymptomsMedication("aspirin");

        NCDDTO ncdDTO = new NCDDTO();
        ncdDTO.setBpLog(bpLog);
        ncdDTO.setGlucoseLog(glucoseLog);
        ncdDTO.setSymptomsLog(symptomsLog);
        ncdDTO.setCvdRiskLevel("high");
        ncdDTO.setCvdRiskScore(12);
        ncdDTO.setReferralFacilityType("phc");
        return ncdDTO;
    }

    @SuppressWarnings("unchecked")
    private void stubCommunityNcdVitalMocks() {
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(new Observation());
        doNothing().when(fhirAssessmentMapper).createObservationComponent(anyDouble(), anyString(), any(List.class),
                anyString());
        doNothing().when(fhirAssessmentMapper).createObservationComponent(any(Boolean.class), anyString(),
                any(List.class));
        doNothing().when(fhirAssessmentMapper).createVitalObservation(any(Bundle.class), any(EncounterDetailsDTO.class),
                anyString(), any(Double.class), anyString());
        doNothing().when(fhirAssessmentMapper).createVitalObservation(any(Bundle.class), any(EncounterDetailsDTO.class),
                anyString(), any(String.class), anyString());
        doNothing().when(fhirAssessmentMapper).createVitalObservation(any(Bundle.class), any(EncounterDetailsDTO.class),
                anyString(), any(Integer.class), anyString());
        doNothing().when(fhirAssessmentMapper).createBPVitalObservation(any(Bundle.class), any(EncounterDetailsDTO.class),
                anyString(), any(BpLogDTO.class), anyString());
        doNothing().when(fhirAssessmentMapper).createBGVitalObservation(any(Bundle.class), any(EncounterDetailsDTO.class),
                anyString(), any(GlucoseLogDTO.class), anyString());
        when(fhirAssessmentMapper.addObservationToBundle(any(Observation.class), any(Bundle.class), any()))
                .thenReturn(TestConstants.BLANK_STRING);
        doNothing().when(patientService).createBMIObservation(any(), any());
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_returnsEmptyMap_whenNull() {
        Map<String, String> result = assessmentService.getReferralFacilityTypesByEncounterIds(null);

        Assertions.assertTrue(result.isEmpty());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(anyString());
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_returnsEmptyMap_whenEmpty() {
        Map<String, String> result = assessmentService.getReferralFacilityTypesByEncounterIds(Collections.emptyList());

        Assertions.assertTrue(result.isEmpty());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(anyString());
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_returnsNcdVitalFromValueString() {
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(
                observationBundle(ncdReferralFacilityObservation("499013", "Upazila Health Complex")));

        Map<String, String> result = assessmentService.getReferralFacilityTypesByEncounterIds(List.of("499013"));

        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals("Upazila Health Complex", result.get("499013"));
        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url ->
                url.startsWith("Observation?identifier=")
                        && url.contains(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL
                        + Constants.VERTICAL_BAR + Constants.NCD_REFERRAL_FACILITY_TYPE)
                        && url.contains(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL
                        + Constants.VERTICAL_BAR + Constants.SUMMARY)
                        && url.contains("Encounter/499013")));
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_returnsSummaryReferralFacilityType() {
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(
                observationBundle(summaryReferralFacilityObservation("499014", Constants.REFERRAL_FACILITY_TYPE,
                        "District Hospital")));

        Map<String, String> result = assessmentService.getReferralFacilityTypesByEncounterIds(List.of("499014"));

        Assertions.assertEquals("District Hospital", result.get("499014"));
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_ncdVitalTakesPrecedenceOverSummary() {
        Bundle bundle = observationBundle(
                summaryReferralFacilityObservation("499015", Constants.REFERRAL_FACILITY_TYPE, "Summary Facility"),
                ncdReferralFacilityObservation("499015", "NCD Facility"));
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(bundle);

        Map<String, String> result = assessmentService.getReferralFacilityTypesByEncounterIds(List.of("499015"));

        Assertions.assertEquals("NCD Facility", result.get("499015"));
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_summaryDoesNotOverrideExistingNcdValue() {
        Bundle bundle = observationBundle(
                ncdReferralFacilityObservation("499016", "NCD Facility"),
                summaryReferralFacilityObservation("499016", Constants.REFERRAL_FACILITY_TYPE, "Summary Facility"));
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(bundle);

        Map<String, String> result = assessmentService.getReferralFacilityTypesByEncounterIds(List.of("499016"));

        Assertions.assertEquals("NCD Facility", result.get("499016"));
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_ignoresMinusOneAndBlankValues() {
        Bundle bundle = observationBundle(
                ncdReferralFacilityObservation("499017", String.valueOf(Constants.MINUS_ONE)),
                ncdReferralFacilityObservation("499018", "  "));
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(bundle);

        Map<String, String> result = assessmentService.getReferralFacilityTypesByEncounterIds(List.of("499017", "499018"));

        Assertions.assertTrue(result.isEmpty());
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_skipsBlankEncounterIdsAndDeduplicates() {
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(
                observationBundle(ncdReferralFacilityObservation("499019", "PHC")));

        Map<String, String> result = assessmentService.getReferralFacilityTypesByEncounterIds(
                List.of("499019", "", "499019", "   "));

        Assertions.assertEquals("PHC", result.get("499019"));
        verify(restApiUtil, times(1)).getBatchRequestForCurrentUser(anyString());
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_returnsChildReferralFacilityTypeFromSummary() {
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(
                observationBundle(summaryReferralFacilityObservation("499020", Constants.CHILD_REFERRAL_FACILITY_TYPE,
                        "Child Welfare Centre")));

        Map<String, String> result = assessmentService.getReferralFacilityTypesByEncounterIds(List.of("499020"));

        Assertions.assertEquals("Child Welfare Centre", result.get("499020"));
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_extractsNcdVitalFromCodeableConceptText() {
        Observation observation = baseObservationWithEncounter("499021");
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.NCD_REFERRAL_FACILITY_TYPE);
        CodeableConcept value = new CodeableConcept();
        value.setText("Upazila Health Complex");
        observation.setValue(value);
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(observationBundle(observation));

        Map<String, String> result = assessmentService.getReferralFacilityTypesByEncounterIds(List.of("499021"));

        Assertions.assertEquals("Upazila Health Complex", result.get("499021"));
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_extractsSummaryComponentFromCodeableConceptCoding() {
        Observation observation = summaryReferralFacilityObservation("499022", Constants.REFERRAL_FACILITY_TYPE, null);
        observation.getComponent().clear();
        Observation.ObservationComponentComponent component = new Observation.ObservationComponentComponent();
        component.getCode().setText(Constants.REFERRAL_FACILITY_TYPE);
        CodeableConcept value = new CodeableConcept();
        value.addCoding().setCode("uhc").setDisplay("Upazila Health Complex");
        component.setValue(value);
        observation.addComponent(component);
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(observationBundle(observation));

        Map<String, String> result = assessmentService.getReferralFacilityTypesByEncounterIds(List.of("499022"));

        Assertions.assertEquals("Upazila Health Complex", result.get("499022"));
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_queriesOnlyReferralFacilityObservationTypes() {
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(new Bundle());

        assessmentService.getReferralFacilityTypesByEncounterIds(List.of("499027"));

        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url ->
                url.startsWith("Observation?identifier=")
                        && url.contains(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL
                        + Constants.VERTICAL_BAR + Constants.NCD_REFERRAL_FACILITY_TYPE)
                        && url.contains(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL
                        + Constants.VERTICAL_BAR + Constants.SUMMARY)
                        && url.contains("encounter=Encounter/499027")
                        && !url.startsWith("Observation?encounter=")));
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_handlesNullBundleEntries() {
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(new Bundle());

        Map<String, String> result = assessmentService.getReferralFacilityTypesByEncounterIds(List.of("499023"));

        Assertions.assertTrue(result.isEmpty());
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_skipsObservationsWithoutEncounter() {
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.NCD_REFERRAL_FACILITY_TYPE);
        observation.getValueStringType().setValue("Should Not Map");
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(observationBundle(observation));

        Map<String, String> result = assessmentService.getReferralFacilityTypesByEncounterIds(List.of("499024"));

        Assertions.assertTrue(result.isEmpty());
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_mapsMultipleEncountersInOneBatch() {
        Bundle bundle = observationBundle(
                ncdReferralFacilityObservation("499025", "Facility A"),
                summaryReferralFacilityObservation("499026", Constants.REFERRAL_FACILITY_TYPE, "Facility B"));
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(bundle);

        Map<String, String> result = assessmentService.getReferralFacilityTypesByEncounterIds(List.of("499025", "499026"));

        Assertions.assertEquals(2, result.size());
        Assertions.assertEquals("Facility A", result.get("499025"));
        Assertions.assertEquals("Facility B", result.get("499026"));
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_batchesWhenExceedingBatchSize() {
        List<String> encounterIds = IntStream.range(0, Constants.REFERRAL_FACILITY_ENCOUNTER_BATCH_SIZE + 1)
                .mapToObj(i -> "enc-" + i)
                .toList();
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(new Bundle());

        assessmentService.getReferralFacilityTypesByEncounterIds(encounterIds);

        verify(restApiUtil, times(2)).getBatchRequestForCurrentUser(anyString());
    }

    private static Bundle observationBundle(Observation... observations) {
        Bundle bundle = new Bundle();
        for (Observation observation : observations) {
            bundle.addEntry().setResource(observation);
        }
        return bundle;
    }

    private static Observation baseObservationWithEncounter(String encounterId) {
        Observation observation = new Observation();
        observation.setEncounter(new Reference(String.valueOf(ResourceType.Encounter) + Constants.FORWARD_SLASH + encounterId));
        return observation;
    }

    private static Observation ncdReferralFacilityObservation(String encounterId, String facilityType) {
        Observation observation = baseObservationWithEncounter(encounterId);
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.NCD_REFERRAL_FACILITY_TYPE);
        observation.getValueStringType().setValue(facilityType);
        return observation;
    }

    private static Observation summaryReferralFacilityObservation(String encounterId, String componentCode,
                                                                  String facilityType) {
        Observation observation = baseObservationWithEncounter(encounterId);
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.SUMMARY);
        Observation.ObservationComponentComponent component = new Observation.ObservationComponentComponent();
        component.getCode().setText(componentCode);
        component.getValueStringType().setValue(facilityType);
        observation.addComponent(component);
        return observation;
    }


}
