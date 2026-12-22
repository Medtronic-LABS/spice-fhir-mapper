package com.mdtlabs.coreplatform.fhirmapper.registration.service;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.TimeZone;

import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import com.mdtlabs.coreplatform.fhirmapper.patienttreatmentplan.service.PatientTreatmentPlanService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.Reference;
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
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.repository.OrganizationRepository;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientValidationResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PregnancyConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.VitalSignsConverter;
import com.mdtlabs.coreplatform.fhirmapper.registration.service.impl.RegistrationServiceImpl;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class RegistrationServiceTest {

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
                .when(restApiUtil).getAllPages(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequestForCurrentUser(invocation.getArgument(0)))
                .when(restApiUtil).getAllPagesForCurrentUser(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequest(invocation.getArgument(0),
                        invocation.getArgument(1)))
                .when(restApiUtil).getAllPages(anyString(), any());
        lenient().when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String reference = invocation.getArgument(0);
            return reference == null ? null : reference.substring(reference.lastIndexOf('/') + 1);
        });
    }

    @InjectMocks
    private RegistrationServiceImpl registrationService;

    @Mock
    private PatientConverter patientConverter;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private VitalSignsConverter vitalSignsConverter;

    @Mock
    private PregnancyConverter converter;

    @Mock
    private CommonConverter commonConverter;

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private FhirBundlePoster fhirBundlePoster;

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Mock
    private PatientTreatmentPlanService patientTreatmentPlanService;

    @Mock
    private PatientService patientService;

    @Mock
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Test
    void testRegisterPatientAndMember() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            EnrollmentRequestDTO request = buildEnrollmentRequest();
            stubRegistrationDependencies(request);
            doNothing().when(patientService).createBMIObservation(any(ObservationDTO.class), any(Bundle.class));
            doNothing().when(fhirAssessmentMapper).createVitalObservation(any(Bundle.class), any(EncounterDetailsDTO.class), anyString(), anyString(), anyString());
            when(commonConverter.createRegularSmokerObservation(request.getBioMetrics().getIsRegularSmoker(), request.getDateOfEnrollment())).thenReturn(new Observation());

            EnrollmentResponseDTO response = registrationService.registerPatientAndMember(request);
            assertNotNull(response);

            request.getBioData().setMiddleName("V");
            request.getBioData().setInsuranceStatus(Boolean.FALSE);
            response = registrationService.registerPatientAndMember(request);
            assertNotNull(response);

            request.getBioData().setInsuranceId(null);
            response = registrationService.registerPatientAndMember(request);
            assertNotNull(response);

            RelatedPerson existingMember = new RelatedPerson();
            existingMember.setId("existing-member");
            Bundle memberBundleWithResource = new Bundle();
            memberBundleWithResource.addEntry(new Bundle.BundleEntryComponent().setResource(existingMember));
            when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(memberBundleWithResource, new Bundle());

            response = registrationService.registerPatientAndMember(request);
            assertNotNull(response);
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void registerPatientAndMember_shortCircuitsOnVerifiedReplayWithoutAnyFhirWrite() {
        //given: the member and Patient this same request would resolve to are already enrolled,
        //the Patient's own link points back at this exact member, and an ENROLLMENT Encounter
        //already exists for that member - a verified replay of an already-succeeded registration.
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.setId("member-1");
        request.setPatientId(null);
        // Simulate an online second submission carrying genuinely new clinical data for an
        // already-enrolled member (not just a plain offline retry) - this data must never be
        // echoed back as if it had been saved, since the short-circuit writes nothing.
        request.setDateOfEnrollment(new Date());
        request.setPatientDiagnosisStatus(new com.mdtlabs.coreplatform.fhirmapper.common.dto.NcdPatientStatus());
        request.setPatientHealthHistory(new com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientHealthHistoryDTO());

        RelatedPerson existingMember = TestDataProvider.getRelatedPerson();
        existingMember.setId("member-1");

        Patient existingPatient = new Patient();
        existingPatient.setId("patient-1");
        existingPatient.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(Constants.ENROLLED);
        existingPatient.setLink(List.of(new Patient.PatientLinkComponent()
                .setOther(new Reference(String.format(FhirConstants.RELATED_PERSON_ID, "member-1")))));

        Bundle memberBundle = new Bundle();
        memberBundle.addEntry().setResource(existingMember);
        Bundle patientBundle = new Bundle();
        patientBundle.addEntry().setResource(existingPatient);
        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(new org.hl7.fhir.r4.model.Encounter());

        when(restApiUtil.getBatchRequestForCurrentUser(anyString()))
                .thenReturn(memberBundle, patientBundle, encounterBundle);
        doNothing().when(patientConverter).convertToEnrollmentResponseDTO(any(Patient.class),
                any(EnrollmentResponseDTO.class));

        //when
        EnrollmentResponseDTO response = registrationService.registerPatientAndMember(request);

        //then: response built straight from the existing records, nothing written to FHIR
        assertNotNull(response);
        Assertions.assertEquals("patient-1", response.getPatientId());
        Assertions.assertEquals("member-1", response.getMemberId());
        verify(fhirBundlePoster, never()).post(any(Bundle.class));
        verify(patientConverter, never()).mapPatient(any(), any(), any(), any());
        verify(patientConverter, never()).mapRelatedPerson(any(), any(), any());
        verify(fhirUtils, never()).setBundle(any(), any(), any(), any(), any(), any());
        // The request's own dateOfEnrollment/patientDiagnosisStatus/patientHealthHistory/bmi must
        // never be echoed back on this path - nothing from this request was actually persisted.
        Assertions.assertNull(response.getDateOfEnrollment());
        Assertions.assertNull(response.getPatientDiagnosisStatus());
        Assertions.assertNull(response.getPatientHealthHistory());
        Assertions.assertNull(response.getBmi());
    }

    @Test
    void registerPatientAndMember_duplicateNudgeStillWritesForVerifiedEnrolledMember() {
        //given: the exact same verified-replay setup as
        //registerPatientAndMember_shortCircuitsOnVerifiedReplayWithoutAnyFhirWrite (an already
        //enrolled member/Patient, linked, with a prior ENROLLMENT encounter), but this call is a
        //duplicate-nudge "proceed enrollment" - the short-circuit must not fire for it, so the
        //request's edits (conditions, biometrics, patient remap) are still written rather than
        //silently dropped. Mirrors createPatient's own alreadyEnrolled && !isDuplicateNudge bypass.
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            EnrollmentRequestDTO request = buildEnrollmentRequest();
            request.setId("member-1");
            request.setPatientId(null);
            request.setIsDuplicateNudge(Boolean.TRUE);
            stubRegistrationDependencies(request);
            doNothing().when(patientService).createBMIObservation(any(ObservationDTO.class), any(Bundle.class));
            doNothing().when(fhirAssessmentMapper).createVitalObservation(any(Bundle.class),
                    any(EncounterDetailsDTO.class), anyString(), anyString(), anyString());
            when(commonConverter.createRegularSmokerObservation(request.getBioMetrics().getIsRegularSmoker(),
                    request.getDateOfEnrollment())).thenReturn(new Observation());

            RelatedPerson existingMember = TestDataProvider.getRelatedPerson();
            existingMember.setId("member-1");

            Patient existingPatient = new Patient();
            existingPatient.setId("patient-1");
            existingPatient.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                    .setValue(Constants.ENROLLED);
            existingPatient.setLink(List.of(new Patient.PatientLinkComponent()
                    .setOther(new Reference(String.format(FhirConstants.RELATED_PERSON_ID, "member-1")))));

            Bundle memberBundle = new Bundle();
            memberBundle.addEntry().setResource(existingMember);
            Bundle patientBundle = new Bundle();
            patientBundle.addEntry().setResource(existingPatient);
            Bundle emptyBundle = new Bundle();

            // findExistingMember, then findExistingPatient - isVerifiedEnrollmentReplay's own
            // encounter lookup must never run: the isDuplicateNudge guard short-circuits it away
            // before isVerifiedEnrollmentReplay is even invoked. Every call after that (e.g.
            // getConditionsForPatient) gets the last stubbed value.
            when(restApiUtil.getBatchRequestForCurrentUser(anyString()))
                    .thenReturn(memberBundle, patientBundle, emptyBundle);

            //when
            EnrollmentResponseDTO response = registrationService.registerPatientAndMember(request);

            //then: not short-circuited - the write path ran exactly once.
            assertNotNull(response);
            verify(fhirBundlePoster, times(1)).post(any(Bundle.class));
            verify(patientConverter, times(1)).mapPatient(any(Patient.class), any(RelatedPerson.class),
                    any(EnrollmentRequestDTO.class), anyString());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void registerPatientAndMember_newEnrollmentWithIdentityOfNotEnrolledPatientCreatesNewRecords() {
        //given: a new enrollment (no id) whose national ID / BRN matches another person who is
        //referred but not enrolled. Their Member and Patient must not be reused or overwritten.
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            EnrollmentRequestDTO request = buildEnrollmentRequest();
            request.setId(null);
            request.setPatientId(null);
            RelatedPerson existingMember = TestDataProvider.getRelatedPerson();
            existingMember.setId("member-1");
            Patient existingPatient = notEnrolledPatientLinkedTo("member-1");
            stubIdentityMatchRegistration(request, bundleOf(existingMember), bundleOf(existingPatient));

            //when
            EnrollmentResponseDTO response = registrationService.registerPatientAndMember(request);

            //then: a new Member and a new Patient are written; the matched ones are never mapped.
            assertNotNull(response);
            verify(fhirBundlePoster, times(1)).post(any(Bundle.class));
            verify(patientConverter, times(1)).mapRelatedPerson(any(RelatedPerson.class),
                    any(EnrollmentRequestDTO.class), eq("FROM_CREATE_PATIENT"));
            verify(patientConverter, never()).mapRelatedPerson(org.mockito.ArgumentMatchers.same(existingMember),
                    any(EnrollmentRequestDTO.class), anyString());
            verify(patientConverter, never()).mapPatient(org.mockito.ArgumentMatchers.same(existingPatient),
                    any(RelatedPerson.class), any(EnrollmentRequestDTO.class), anyString());
            verify(patientConverter, times(1)).mapPatient(any(Patient.class), any(RelatedPerson.class),
                    any(EnrollmentRequestDTO.class), anyString());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void registerPatientAndMember_enrollmentEncounterAndPatientKeepTheEnrollmentFormVersion() {
        // UHIS-3826 (PRD UC-07): the version spice-service checked is tagged on the enrollment Encounter and Patient
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            EnrollmentRequestDTO request = buildEnrollmentRequest();
            request.setId(null);
            request.setPatientId(null);
            com.mdtlabs.coreplatform.fhirmapper.common.dto.FormVersionRefDTO ref =
                    new com.mdtlabs.coreplatform.fhirmapper.common.dto.FormVersionRefDTO();
            ref.setFormType("enrollment");
            ref.setDefinitionId(90L);
            ref.setVersion(2);
            request.setFormVersions(List.of(ref));
            RelatedPerson existingMember = TestDataProvider.getRelatedPerson();
            existingMember.setId("member-1");
            stubIdentityMatchRegistration(request, bundleOf(existingMember), new Bundle());
            when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(ResponseEntity.ok(new FhirResponseDTO()));
            ArgumentCaptor<Encounter> encounter = ArgumentCaptor.forClass(Encounter.class);
            ArgumentCaptor<Patient> patient = ArgumentCaptor.forClass(Patient.class);

            registrationService.registerPatientAndMember(request);

            verify(commonConverter).setEncounterDetailsInBundle(any(Bundle.class), encounter.capture(), anyString(), any());
            verify(patientConverter).mapPatient(patient.capture(), any(RelatedPerson.class), any(EnrollmentRequestDTO.class),
                    anyString());
            for (org.hl7.fhir.r4.model.Resource resource : List.of(encounter.getValue(), patient.getValue())) {
                List<org.hl7.fhir.r4.model.Coding> tags = resource.getMeta().getTag();
                org.junit.Assert.assertEquals(1, tags.size());
                org.junit.Assert.assertEquals(com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants.FORM_VERSION_SYSTEM_URL, tags.get(0).getSystem());
                org.junit.Assert.assertEquals("enrollment", tags.get(0).getCode());
                org.junit.Assert.assertEquals("2", tags.get(0).getVersion());
            }
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void registerPatientAndMember_enrollmentWithoutFormVersionIsSavedWithoutATag() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            EnrollmentRequestDTO request = buildEnrollmentRequest();
            request.setId(null);
            request.setPatientId(null);
            RelatedPerson existingMember = TestDataProvider.getRelatedPerson();
            existingMember.setId("member-1");
            stubIdentityMatchRegistration(request, bundleOf(existingMember), new Bundle());
            when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(ResponseEntity.ok(new FhirResponseDTO()));
            ArgumentCaptor<Encounter> encounter = ArgumentCaptor.forClass(Encounter.class);

            registrationService.registerPatientAndMember(request);

            verify(commonConverter).setEncounterDetailsInBundle(any(Bundle.class), encounter.capture(), anyString(), any());
            org.junit.Assert.assertTrue(encounter.getValue().getMeta().getTag().isEmpty());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void registerPatientAndMember_responseCarriesServerAssignedIdsNotBundlePlaceholders() {
        //given: HAPI 9 leaves the bundle fullUrl (urn:uuid) as the new Patient's id, so the converter
        //copies that placeholder into response.id; the ids resolved from the POST response must win.
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            EnrollmentRequestDTO request = buildEnrollmentRequest();
            request.setId(null);
            request.setPatientId(null);
            RelatedPerson existingMember = TestDataProvider.getRelatedPerson();
            existingMember.setId("member-1");
            stubIdentityMatchRegistration(request, bundleOf(existingMember), new Bundle());
            doAnswer(invocation -> {
                EnrollmentResponseDTO dto = invocation.getArgument(1);
                dto.setId("urn:uuid:placeholder");
                dto.setMemberReference("urn:uuid:member-placeholder");
                return null;
            }).when(patientConverter).convertToEnrollmentResponseDTO(any(Patient.class), any(EnrollmentResponseDTO.class));
            when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(ResponseEntity.ok(new FhirResponseDTO()));
            HashMap<String, List<String>> created = new HashMap<>();
            created.put("Patient", List.of("558745"));
            created.put("RelatedPerson", List.of("559341"));
            when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(created);

            //when
            EnrollmentResponseDTO response = registrationService.registerPatientAndMember(request);

            //then
            org.junit.Assert.assertEquals("558745", response.getId());
            org.junit.Assert.assertEquals("558745", response.getPatientId());
            org.junit.Assert.assertEquals("559341", response.getMemberReference());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void registerPatientAndMember_responseKeepsBusinessPatientIdFromConverter() {
        //given: HAPI 9 leaves the bundle fullUrl (urn:uuid) as the new Patient's id, so the converter
        //copies that placeholder into response.id; the ids resolved from the POST response must win.
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            EnrollmentRequestDTO request = buildEnrollmentRequest();
            request.setId(null);
            request.setPatientId(null);
            RelatedPerson existingMember = TestDataProvider.getRelatedPerson();
            existingMember.setId("member-1");
            stubIdentityMatchRegistration(request, bundleOf(existingMember), new Bundle());
            doAnswer(invocation -> {
                EnrollmentResponseDTO dto = invocation.getArgument(1);
                dto.setPatientId("070000180005");
                dto.setId("urn:uuid:placeholder");
                dto.setMemberReference("urn:uuid:member-placeholder");
                return null;
            }).when(patientConverter).convertToEnrollmentResponseDTO(any(Patient.class), any(EnrollmentResponseDTO.class));
            when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(ResponseEntity.ok(new FhirResponseDTO()));
            HashMap<String, List<String>> created = new HashMap<>();
            created.put("Patient", List.of("558745"));
            created.put("RelatedPerson", List.of("559341"));
            when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(created);

            //when
            EnrollmentResponseDTO response = registrationService.registerPatientAndMember(request);

            //then
            org.junit.Assert.assertEquals("558745", response.getId());
            org.junit.Assert.assertEquals("070000180005", response.getPatientId());
            org.junit.Assert.assertEquals("559341", response.getMemberReference());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void registerPatientAndMember_enrollingNamedMemberStillReusesNotEnrolledPatient() {
        //given: the caller names the referred member explicitly (id), so it is the same person and
        //their existing Member and Patient are enrolled in place, as before.
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            EnrollmentRequestDTO request = buildEnrollmentRequest();
            request.setId("member-1");
            request.setPatientId(null);
            RelatedPerson existingMember = TestDataProvider.getRelatedPerson();
            existingMember.setId("member-1");
            Patient existingPatient = notEnrolledPatientLinkedTo("member-1");
            stubIdentityMatchRegistration(request, bundleOf(existingMember), bundleOf(existingPatient));

            //when
            registrationService.registerPatientAndMember(request);

            //then
            verify(patientConverter, times(1)).mapRelatedPerson(org.mockito.ArgumentMatchers.same(existingMember),
                    any(EnrollmentRequestDTO.class), eq(Constants.PATIENT_CREATION_TYPE));
            verify(patientConverter, times(1)).mapPatient(org.mockito.ArgumentMatchers.same(existingPatient),
                    any(RelatedPerson.class), any(EnrollmentRequestDTO.class), anyString());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void registerPatientAndMember_duplicateNudgeProceedCreatesNewRecordsForReferredMatch() {
        //given: UHIS-3696 AC2 - the Nurse saw referred patient A as a duplicate and tapped Proceed
        //(isDuplicateNudge, no id). Patient B is registered as new; A is not updated.
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            EnrollmentRequestDTO request = buildEnrollmentRequest();
            request.setId(null);
            request.setPatientId(null);
            request.setIsDuplicateNudge(Boolean.TRUE);
            RelatedPerson existingMember = TestDataProvider.getRelatedPerson();
            existingMember.setId("member-1");
            Patient existingPatient = notEnrolledPatientLinkedTo("member-1");
            // repeated-Proceed lookup (A's Patient is not enrolled, so no replay), member by
            // identity, patient by the member's link
            stubIdentityMatchRegistration(request, bundleOf(existingPatient), bundleOf(existingMember),
                    bundleOf(existingPatient));

            //when
            registrationService.registerPatientAndMember(request);

            //then
            verify(fhirBundlePoster, times(1)).post(any(Bundle.class));
            verify(patientConverter, times(1)).mapRelatedPerson(any(RelatedPerson.class),
                    any(EnrollmentRequestDTO.class), eq("FROM_CREATE_PATIENT"));
            verify(patientConverter, never()).mapRelatedPerson(org.mockito.ArgumentMatchers.same(existingMember),
                    any(EnrollmentRequestDTO.class), anyString());
            verify(patientConverter, never()).mapPatient(org.mockito.ArgumentMatchers.same(existingPatient),
                    any(RelatedPerson.class), any(EnrollmentRequestDTO.class), anyString());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void registerPatientAndMember_newEnrollmentWithIdentityOfMemberWithoutPatientCreatesNewMember() {
        //given: the national ID matches a household member who has no Patient yet.
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            EnrollmentRequestDTO request = buildEnrollmentRequest();
            request.setId(null);
            request.setPatientId(null);
            RelatedPerson existingMember = TestDataProvider.getRelatedPerson();
            existingMember.setId("member-1");
            // member lookup by identity, then patient-by-link and patient-by-identity both empty
            stubIdentityMatchRegistration(request, bundleOf(existingMember), new Bundle());

            //when
            registrationService.registerPatientAndMember(request);

            //then
            verify(fhirBundlePoster, times(1)).post(any(Bundle.class));
            verify(patientConverter, times(1)).mapRelatedPerson(any(RelatedPerson.class),
                    any(EnrollmentRequestDTO.class), eq("FROM_CREATE_PATIENT"));
            verify(patientConverter, never()).mapRelatedPerson(org.mockito.ArgumentMatchers.same(existingMember),
                    any(EnrollmentRequestDTO.class), anyString());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void registerPatientAndMember_referredMemberDoesNotTakeOverAnotherPersonsPatientByIdentity() {
        //given: the Nurse registers referred patient B (id = member-B, no Patient yet) with the same
        //national ID as referred patient A, who already has a not-enrolled Patient. B keeps their own
        //member and gets a new Patient; A's Patient is not touched.
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            EnrollmentRequestDTO request = buildEnrollmentRequest();
            request.setId("member-B");
            request.setPatientId(null);
            RelatedPerson memberB = TestDataProvider.getRelatedPerson();
            memberB.setId("member-B");
            Patient patientOfA = notEnrolledPatientLinkedTo("member-A");
            // member by id, patient by B's link (none), patient by identity (A's), then empty
            stubIdentityMatchRegistration(request, bundleOf(memberB), new Bundle(), bundleOf(patientOfA));

            //when
            registrationService.registerPatientAndMember(request);

            //then
            verify(patientConverter, times(1)).mapRelatedPerson(org.mockito.ArgumentMatchers.same(memberB),
                    any(EnrollmentRequestDTO.class), eq(Constants.PATIENT_CREATION_TYPE));
            verify(patientConverter, never()).mapPatient(org.mockito.ArgumentMatchers.same(patientOfA),
                    any(RelatedPerson.class), any(EnrollmentRequestDTO.class), anyString());
            verify(patientConverter, times(1)).mapPatient(any(Patient.class), any(RelatedPerson.class),
                    any(EnrollmentRequestDTO.class), anyString());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void registerPatientAndMember_duplicateNudgeAgainstRegisteredPatientIsRejected() {
        //given: UHIS-3696 AC4 - the national ID belongs to registered patient A, a different
        //registration (different base-entity-id). Even a duplicate-nudge call must not re-write A
        //and is not a repeated Proceed: registration is blocked with 4000.
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            EnrollmentRequestDTO request = buildEnrollmentRequest();
            request.setId(null);
            request.setPatientId(null);
            request.setIsDuplicateNudge(Boolean.TRUE);
            request.setBaseEntityId("base-entity-B");
            RelatedPerson memberOfA = memberWithBaseEntityId("member-A", "base-entity-A");
            Patient patientOfA = enrolledPatientLinkedTo("patient-A", "member-A");
            // repeated-Proceed lookup and A's linked member (base-entity-id differs, so no replay),
            // then member by identity and patient by the member's link
            stubIdentityMatchRegistration(request, bundleOf(patientOfA), bundleOf(memberOfA), bundleOf(memberOfA),
                    bundleOf(patientOfA));

            //when/then
            assertThrows(Validation.class, () -> registrationService.registerPatientAndMember(request));
            verify(fhirBundlePoster, never()).post(any(Bundle.class));
            verify(patientConverter, never()).mapPatient(any(), any(), any(), any());
            verify(patientConverter, never()).mapRelatedPerson(org.mockito.ArgumentMatchers.same(memberOfA),
                    any(EnrollmentRequestDTO.class), anyString());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void registerPatientAndMember_repeatedDuplicateNudgeProceedReturnsEnrollmentAlreadyCreated() {
        //given: UHIS-3696 review - the Nurse taps Proceed for patient B (same national ID as referred
        //patient A) and the request is sent twice, e.g. an offline retry after a lost response.
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            EnrollmentRequestDTO request = buildEnrollmentRequest();
            request.setId(null);
            request.setPatientId(null);
            request.setIsDuplicateNudge(Boolean.TRUE);
            request.setBaseEntityId("base-entity-B");
            RelatedPerson memberOfA = TestDataProvider.getRelatedPerson();
            memberOfA.setId("member-A");
            Patient patientOfA = notEnrolledPatientLinkedTo("member-A");

            // first Proceed: only A has the national ID, so B is registered as new.
            // FHIR reads are answered by URL, so the result does not depend on the order of lookups.
            stubIdentityMatchRegistration(request, new Bundle());
            when(restApiUtil.getBatchRequestForCurrentUser(org.mockito.ArgumentMatchers.startsWith("Patient?identifier=")))
                    .thenReturn(bundleOf(patientOfA));
            when(restApiUtil.getBatchRequestForCurrentUser(org.mockito.ArgumentMatchers.startsWith("RelatedPerson?identifier=")))
                    .thenReturn(bundleOf(memberOfA));
            when(restApiUtil.getBatchRequestForCurrentUser(org.mockito.ArgumentMatchers.startsWith("Patient?link=RelatedPerson/member-A")))
                    .thenReturn(bundleOf(patientOfA));
            registrationService.registerPatientAndMember(request);
            verify(fhirBundlePoster, times(1)).post(any(Bundle.class));

            // second Proceed: B's enrollment from the first call now exists alongside A. The identity
            // lookup lists both Patients; A's is skipped (not enrolled), B's is replayed.
            RelatedPerson memberOfB = memberWithBaseEntityId("member-B", "base-entity-B");
            Patient patientOfB = enrolledPatientLinkedTo("patient-B", "member-B");
            Bundle patientsWithIdentity = bundleOf(patientOfA);
            patientsWithIdentity.addEntry().setResource(patientOfB);
            Bundle membersWithIdentity = bundleOf(memberOfA);
            membersWithIdentity.addEntry().setResource(memberOfB);
            when(restApiUtil.getBatchRequestForCurrentUser(org.mockito.ArgumentMatchers.startsWith("Patient?identifier=")))
                    .thenReturn(patientsWithIdentity);
            when(restApiUtil.getBatchRequestForCurrentUser(org.mockito.ArgumentMatchers.startsWith("RelatedPerson?identifier=")))
                    .thenReturn(membersWithIdentity);
            when(restApiUtil.getBatchRequestForCurrentUser(org.mockito.ArgumentMatchers.startsWith("RelatedPerson?_id=member-B")))
                    .thenReturn(bundleOf(memberOfB));
            when(restApiUtil.getBatchRequestForCurrentUser(org.mockito.ArgumentMatchers.startsWith("Patient?link=RelatedPerson/member-A")))
                    .thenReturn(bundleOf(patientOfA));
            when(restApiUtil.getBatchRequestForCurrentUser(org.mockito.ArgumentMatchers.startsWith("Encounter?")))
                    .thenReturn(bundleOf(new org.hl7.fhir.r4.model.Encounter()));

            //when
            EnrollmentResponseDTO second = registrationService.registerPatientAndMember(request);

            //then: B's enrollment is returned, and nothing more is written - still one post in total
            Assertions.assertEquals("patient-B", second.getPatientId());
            Assertions.assertEquals("member-B", second.getMemberId());
            verify(fhirBundlePoster, times(1)).post(any(Bundle.class));
            verify(patientConverter, never()).mapRelatedPerson(org.mockito.ArgumentMatchers.same(memberOfA),
                    any(EnrollmentRequestDTO.class), anyString());
            verify(patientConverter, never()).mapPatient(org.mockito.ArgumentMatchers.same(patientOfA),
                    any(RelatedPerson.class), any(EnrollmentRequestDTO.class), anyString());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void isSameRegistration_falseOnlyWhenBothBaseEntityIdsPresentAndDiffer() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        RelatedPerson withId = memberWithBaseEntityId("member-B", "base-entity-B");
        RelatedPerson withoutId = TestDataProvider.getRelatedPerson();

        request.setBaseEntityId("base-entity-B");
        Assertions.assertTrue(isSameRegistration(request, withId));
        Assertions.assertTrue(isSameRegistration(request, withoutId));
        request.setBaseEntityId("base-entity-C");
        Assertions.assertFalse(isSameRegistration(request, withId));
        request.setBaseEntityId(null);
        Assertions.assertTrue(isSameRegistration(request, withId));
    }

    @Test
    void findRepeatedProceedReplay_skippedUnlessDuplicateNudgeWithoutId() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.setId(null);
        request.setIsDuplicateNudge(null);
        Assertions.assertNull(ReflectionTestUtils.invokeMethod(registrationService, "findRepeatedProceedReplay", request));
        request.setIsDuplicateNudge(Boolean.TRUE);
        request.setId("member-1");
        Assertions.assertNull(ReflectionTestUtils.invokeMethod(registrationService, "findRepeatedProceedReplay", request));
        request.setId(null);
        request.getBioData().setIdentityValue("");
        Assertions.assertNull(ReflectionTestUtils.invokeMethod(registrationService, "findRepeatedProceedReplay", request));
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(anyString());
    }

    private boolean isSameRegistration(EnrollmentRequestDTO request, RelatedPerson member) {
        return Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(registrationService,
                "isSameRegistration", request, member));
    }

    private RelatedPerson memberWithBaseEntityId(String memberId, String baseEntityId) {
        RelatedPerson member = TestDataProvider.getRelatedPerson();
        member.setId(memberId);
        member.addIdentifier().setSystem(FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL).setValue(baseEntityId);
        return member;
    }

    private Patient enrolledPatientLinkedTo(String patientId, String memberId) {
        Patient patient = notEnrolledPatientLinkedTo(memberId);
        patient.setId(patientId);
        patient.getIdentifierFirstRep().setValue(Constants.ENROLLED);
        return patient;
    }

    @Test
    void isMemberOfAnotherPerson_onlyForUnnamedIdentityMatches() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.setId(null);
        request.setPatientId(null);
        RelatedPerson member = TestDataProvider.getRelatedPerson();
        member.setId("member-1");
        Patient notEnrolled = notEnrolledPatientLinkedTo("member-1");
        Patient enrolled = notEnrolledPatientLinkedTo("member-1");
        enrolled.getIdentifierFirstRep().setValue(Constants.ENROLLED);

        Assertions.assertTrue(isMemberOfAnotherPerson(request, member, null));
        Assertions.assertTrue(isMemberOfAnotherPerson(request, member, notEnrolled));
        Assertions.assertFalse(isMemberOfAnotherPerson(request, null, null));
        // enrolled: left to the replay check / 4000 so offline retries stay idempotent ...
        Assertions.assertFalse(isMemberOfAnotherPerson(request, member, enrolled));
        // ... unless the Nurse chose Proceed on the duplicate pop-up
        request.setIsDuplicateNudge(Boolean.TRUE);
        Assertions.assertTrue(isMemberOfAnotherPerson(request, member, enrolled));
        request.setIsDuplicateNudge(null);

        // patient named explicitly
        request.setPatientId("Patient/patient-1");
        Assertions.assertFalse(isMemberOfAnotherPerson(request, member, notEnrolled));
        request.setPatientId(null);

        // member named explicitly
        request.setId("member-1");
        Assertions.assertFalse(isMemberOfAnotherPerson(request, member, null));
        request.setId(null);

        // no identity value: the member was not found by identity
        request.getBioData().setIdentityValue("");
        Assertions.assertFalse(isMemberOfAnotherPerson(request, member, null));
    }

    @Test
    void isUnenrolledPatientOfAnotherPerson_onlyWhenNotLinkedOrNamed() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.setPatientId(null);
        RelatedPerson memberA = TestDataProvider.getRelatedPerson();
        memberA.setId("member-A");
        RelatedPerson memberB = TestDataProvider.getRelatedPerson();
        memberB.setId("member-B");
        Patient patientOfA = notEnrolledPatientLinkedTo("member-A");
        Patient enrolledOfA = notEnrolledPatientLinkedTo("member-A");
        enrolledOfA.getIdentifierFirstRep().setValue(Constants.ENROLLED);

        Assertions.assertFalse(isUnenrolledPatientOfAnotherPerson(request, memberA, patientOfA));
        Assertions.assertTrue(isUnenrolledPatientOfAnotherPerson(request, memberB, patientOfA));
        Assertions.assertTrue(isUnenrolledPatientOfAnotherPerson(request, null, patientOfA));
        Assertions.assertFalse(isUnenrolledPatientOfAnotherPerson(request, memberB, null));
        // enrolled: rejected by createPatient with 4000 instead
        Assertions.assertFalse(isUnenrolledPatientOfAnotherPerson(request, memberB, enrolledOfA));

        request.setPatientId("patient-1");
        Assertions.assertFalse(isUnenrolledPatientOfAnotherPerson(request, memberB, patientOfA));
        request.setPatientId("Patient/other");
        Assertions.assertTrue(isUnenrolledPatientOfAnotherPerson(request, memberB, patientOfA));

        request.setPatientId(null);
        request.getBioData().setIdentityValue("");
        Assertions.assertFalse(isUnenrolledPatientOfAnotherPerson(request, memberB, patientOfA));
    }

    @Test
    void createPatient_duplicateNudgeDoesNotRewriteAnotherPersonsEnrolledPatient() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.setPatientId(null);
        request.setIsDuplicateNudge(Boolean.TRUE);
        RelatedPerson newMember = new RelatedPerson();
        Patient enrolledOfA = notEnrolledPatientLinkedTo("member-A");
        enrolledOfA.getIdentifierFirstRep().setValue(Constants.ENROLLED);

        Bundle transactionBundle = new Bundle();

        assertThrows(Validation.class, () -> ReflectionTestUtils.invokeMethod(registrationService, "createPatient",
                request, newMember, transactionBundle, enrolledOfA));
        verify(patientConverter, never()).mapPatient(any(), any(), any(), any());
    }

    private boolean isMemberOfAnotherPerson(EnrollmentRequestDTO request, RelatedPerson member, Patient patient) {
        return Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(registrationService,
                "isMemberOfAnotherPerson", request, member, patient));
    }

    private boolean isUnenrolledPatientOfAnotherPerson(EnrollmentRequestDTO request, RelatedPerson member,
                                                       Patient patient) {
        return Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(registrationService,
                "isUnenrolledPatientOfAnotherPerson", request, member, patient));
    }

    private Patient notEnrolledPatientLinkedTo(String memberId) {
        Patient patient = new Patient();
        patient.setId("patient-1");
        patient.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(Constants.REFERRED);
        patient.setLink(List.of(new Patient.PatientLinkComponent()
                .setOther(new Reference(String.format(FhirConstants.RELATED_PERSON_ID, memberId)))));
        return patient;
    }

    private Bundle bundleOf(org.hl7.fhir.r4.model.Resource resource) {
        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(resource);
        return bundle;
    }

    /**
     * Stubs a full registration whose FHIR reads return {@code reads} in order (member lookup, then
     * the patient lookups); every later read is empty.
     */
    private void stubIdentityMatchRegistration(EnrollmentRequestDTO request, Bundle... reads) {
        stubRegistrationDependencies(request);
        doNothing().when(patientService).createBMIObservation(any(ObservationDTO.class), any(Bundle.class));
        doNothing().when(fhirAssessmentMapper).createVitalObservation(any(Bundle.class),
                any(EncounterDetailsDTO.class), anyString(), anyString(), anyString());
        when(commonConverter.createRegularSmokerObservation(request.getBioMetrics().getIsRegularSmoker(),
                request.getDateOfEnrollment())).thenReturn(new Observation());
        Bundle[] rest = new Bundle[reads.length];
        System.arraycopy(reads, 1, rest, 0, reads.length - 1);
        rest[reads.length - 1] = new Bundle();
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(reads[0], rest);
    }

    @Test
    void isVerifiedEnrollmentReplay_falseWhenPatientLinkDoesNotMatchMember() {
        //given: an already-enrolled Patient resolved via a weaker signal (e.g. a national-ID
        //collision) whose own link points at a different member entirely.
        RelatedPerson member = TestDataProvider.getRelatedPerson();
        member.setId("member-1");

        Patient patient = new Patient();
        patient.setId("patient-1");
        patient.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(Constants.ENROLLED);
        patient.setLink(List.of(new Patient.PatientLinkComponent()
                .setOther(new Reference(String.format(FhirConstants.RELATED_PERSON_ID, "some-other-member")))));

        boolean isReplay = ReflectionTestUtils.invokeMethod(registrationService,
                "isVerifiedEnrollmentReplay", patient, member);

        Assertions.assertFalse(isReplay);
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(anyString());
    }

    @Test
    void isVerifiedEnrollmentReplay_falseWhenNoEnrollmentEncounterExistsForMember() {
        //given: the Patient's link matches this member, but there is no proof (an ENROLLMENT
        //Encounter) that this member was ever actually enrolled before.
        RelatedPerson member = TestDataProvider.getRelatedPerson();
        member.setId("member-1");

        Patient patient = new Patient();
        patient.setId("patient-1");
        patient.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(Constants.ENROLLED);
        patient.setLink(List.of(new Patient.PatientLinkComponent()
                .setOther(new Reference(String.format(FhirConstants.RELATED_PERSON_ID, "member-1")))));

        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(new Bundle());

        boolean isReplay = ReflectionTestUtils.invokeMethod(registrationService,
                "isVerifiedEnrollmentReplay", patient, member);

        Assertions.assertFalse(isReplay);
    }

    @Test
    void isVerifiedEnrollmentReplay_trueWhenLinkedAndEnrollmentEncounterExists() {
        RelatedPerson member = TestDataProvider.getRelatedPerson();
        member.setId("member-1");

        Patient patient = new Patient();
        patient.setId("patient-1");
        patient.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(Constants.ENROLLED);
        patient.setLink(List.of(new Patient.PatientLinkComponent()
                .setOther(new Reference(String.format(FhirConstants.RELATED_PERSON_ID, "member-1")))));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(new org.hl7.fhir.r4.model.Encounter());
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(encounterBundle);

        boolean isReplay = ReflectionTestUtils.invokeMethod(registrationService,
                "isVerifiedEnrollmentReplay", patient, member);

        Assertions.assertTrue(isReplay);
    }

    private EnrollmentRequestDTO buildEnrollmentRequest() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.getBioData().setNationalId(request.getBioData().getIdentityValue());
        request.getProvenance().setSpiceUserId(TestConstants.ONE);

        // Pin both dates to the same instant: the service overwrites dateOfEnrollment with
        // provenance.modifiedDate, and stubs matching on request.getDateOfEnrollment() only line
        // up when the two live new Date() values from TestDataProvider land in the same
        // millisecond - a timing flake under CI load.
        Date enrollmentDate = fixedEnrollmentDate();
        request.setDateOfEnrollment(enrollmentDate);
        request.getProvenance().setModifiedDate(enrollmentDate);

        Chiefdom chiefdom = new Chiefdom();
        chiefdom.setCode("12");
        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setChiefdom(chiefdom);
        request.setHealthFacility(healthFacility);
        return request;
    }

    private void stubRegistrationDependencies(EnrollmentRequestDTO request) {
        Bundle emptyBundle = new Bundle();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK);
        Organization organization = TestDataProvider.getOrganization();

        when(fhirUtils.initiateCodesMap()).thenReturn(new HashMap<>());
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(emptyBundle);
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.UNIQUE_ID);
        when(fhirUtils.getFhirBaseUrl()).thenReturn(Constants.LINK_FHIR_BASE);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(new Bundle()));
        when(restApiUtil.postBatchRequest(anyString(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(new HashMap<>());
        when(fhirUtils.createCodeableConcept(anyString())).thenReturn(new CodeableConcept());

        when(adminServiceApiInterface.getMemberSequenceByVillageId(
                eq(TestConstants.BEARER_TEST), eq(TestConstants.ADMIN), any(SearchRequestDTO.class)))
                .thenReturn(1L);
        when(adminServiceApiInterface.getVillageDetailsByVillageId(
                eq(TestConstants.BEARER_TEST), eq(TestConstants.ADMIN), any(SearchRequestDTO.class)))
                .thenReturn(TestDataProvider.getVillageDTO());

        when(organizationRepository.findByFormDataIdAndFormName(any(), any())).thenReturn(organization);
        when(jdbcTemplate.queryForObject(Constants.UPDATE_VIRTUAL_ID_SQL, Long.class, organization.getId()))
                .thenReturn(TestConstants.ONE);

        when(commonConverter.createHumanName(
                request.getBioData().getFirstName(),
                request.getBioData().getMiddleName(),
                request.getBioData().getLastName(),
                null)).thenReturn(new HumanName());
        doNothing().when(commonConverter).setEncounterDetailsInBundle(any(), any(), any(), any());
        doNothing().when(fhirUtils).setBundle(anyString(), anyString(), any(), any(), any());
        doNothing().when(fhirUtils).setBundle(anyString(), anyString(), any(), any(), any(), any());

        doAnswer(invocation -> {
            Patient patient = invocation.getArgument(0);
            patient.setName(List.of(new HumanName().setText("hey")));
            patient.setGender(Enumerations.AdministrativeGender.MALE);
            patient.setId("patient-id");
            return null;
        }).when(patientConverter).mapPatient(any(Patient.class), any(RelatedPerson.class),
                any(EnrollmentRequestDTO.class), anyString());

        doAnswer(invocation -> {
            RelatedPerson member = invocation.getArgument(0);
            if (member.getId() == null) {
                member.setId("member-id");
            }
            return null;
        }).when(patientConverter).mapRelatedPerson(any(RelatedPerson.class),
                any(EnrollmentRequestDTO.class), anyString());

        doNothing().when(patientConverter).convertToEnrollmentResponseDTO(any(Patient.class),
                any(EnrollmentResponseDTO.class));
    }

    @Test
    void findExistingMember_skipsDuplicateLookupWhenIdentityValueBlank() {
        // Regression test for UHIS-2316: ID Type = "Not Available" leaves bioData.identityValue
        // blank. Building "RelatedPerson?identifier=<system>|" with the value missing is FHIR
        // wildcard token-search syntax ("any value under this system"), which previously matched
        // an arbitrary already-enrolled member and falsely triggered "Patient already enrolled".
        // The lookup must be skipped entirely, not just given a blank code.
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.setId(null);
        request.getBioData().setIdentityValue("");

        RelatedPerson member = ReflectionTestUtils.invokeMethod(
                registrationService, "findExistingMember", request);

        verify(restApiUtil, never()).getBatchRequestForCurrentUser(anyString());
        Assertions.assertNull(member);
    }

    @Test
    void findExistingMember_looksUpByIdentityValueWhenPresent() {
        // BRN/National ID path: a real identity value must still be used to scope the duplicate
        // lookup exactly as before this fix.
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.setId(null);
        request.getBioData().setIdentityValue("101201301");
        Bundle emptyBundle = new Bundle();

        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(emptyBundle);

        RelatedPerson member = ReflectionTestUtils.invokeMethod(
                registrationService, "findExistingMember", request);

        verify(restApiUtil, times(1)).getBatchRequestForCurrentUser(
                String.format("RelatedPerson?identifier=%s|%s", FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID,
                        "101201301").concat(Constants.PATIENT_ACTIVE_STATUS));
        Assertions.assertNull(member);
    }

    @Test
    void findExistingMember_returnsMemberFoundById() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.setId("member-42");
        RelatedPerson existingMember = TestDataProvider.getRelatedPerson();
        Bundle memberBundle = new Bundle();
        memberBundle.addEntry().setResource(existingMember);

        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(memberBundle);

        RelatedPerson member = ReflectionTestUtils.invokeMethod(
                registrationService, "findExistingMember", request);

        Assertions.assertSame(existingMember, member);
    }

    @Test
    void createMember_reusesAndPutsExistingMemberWhenProvided() {
        // A member already resolved up front (by findExistingMember) must be PUT in place, not
        // looked up again and not recreated.
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        RelatedPerson existingMember = TestDataProvider.getRelatedPerson();
        Bundle transactionBundle = new Bundle();

        doNothing().when(patientConverter).mapRelatedPerson(any(RelatedPerson.class),
                any(EnrollmentRequestDTO.class), anyString());
        doNothing().when(fhirUtils).setBundle(anyString(), anyString(), any(), any(), any(), any());

        RelatedPerson member = ReflectionTestUtils.invokeMethod(
                registrationService, "createMember", request, transactionBundle, existingMember);

        Assertions.assertSame(existingMember, member);
        Assertions.assertEquals(existingMember.getIdPart(), request.getMemberId());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(anyString());
        verify(fhirUtils).setBundle(anyString(), anyString(), eq(Bundle.HTTPVerb.PUT),
                eq(existingMember), eq(transactionBundle), any());
    }

    @Test
    void createMember_doesNotThrowForAlreadyRegisteredMember() {
        // The member-level "already enrolled" guard (DataConflictException 20101, keyed off
        // PATIENT_REGISTERED_SYSTEM_URL) was removed as part of unifying replay/conflict policy
        // onto createPatient's single Validation(4000) check (see isVerifiedEnrollmentReplay /
        // createPatient) - createMember must now always PUT a resolved existing member, regardless
        // of this flag, and never throw on its own.
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.setIsDuplicateNudge(Boolean.FALSE);
        RelatedPerson existingMember = TestDataProvider.getRelatedPerson();
        existingMember.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_REGISTERED_SYSTEM_URL)
                .setValue(Constants.STRING_TRUE);
        Bundle transactionBundle = new Bundle();

        doNothing().when(patientConverter).mapRelatedPerson(any(RelatedPerson.class),
                any(EnrollmentRequestDTO.class), anyString());
        doNothing().when(fhirUtils).setBundle(anyString(), anyString(), any(), any(), any(), any());

        RelatedPerson member = ReflectionTestUtils.invokeMethod(
                registrationService, "createMember", request, transactionBundle, existingMember);

        Assertions.assertSame(existingMember, member);
        verify(restApiUtil, never()).getSiteDetails(anyString());
    }

    @Test
    void resolveEnrollmentDate_returnsProvenanceModifiedDateWhenPresent() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        Date provenanceDate = fixedEnrollmentDate();
        request.getProvenance().setModifiedDate(provenanceDate);
        request.setDateOfEnrollment(new Date());

        Date resolvedDate = ReflectionTestUtils.invokeMethod(
                registrationService, "resolveEnrollmentDate", request);

        Assertions.assertEquals(provenanceDate, resolvedDate);
    }

    @Test
    void resolveEnrollmentDate_returnsRequestDateOfEnrollmentWhenProvenanceModifiedDateIsNull() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        Date requestEnrollmentDate = fixedEnrollmentDate();
        request.getProvenance().setModifiedDate(null);
        request.setDateOfEnrollment(requestEnrollmentDate);

        Date resolvedDate = ReflectionTestUtils.invokeMethod(
                registrationService, "resolveEnrollmentDate", request);

        Assertions.assertEquals(requestEnrollmentDate, resolvedDate);
    }

    @Test
    void resolveEnrollmentDate_returnsRequestDateOfEnrollmentWhenProvenanceIsNull() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        Date requestEnrollmentDate = fixedEnrollmentDate();
        request.setProvenance(null);
        request.setDateOfEnrollment(requestEnrollmentDate);

        Date resolvedDate = ReflectionTestUtils.invokeMethod(
                registrationService, "resolveEnrollmentDate", request);

        Assertions.assertEquals(requestEnrollmentDate, resolvedDate);
    }

    @Test
    void registerPatientAndMember_setsDateOfEnrollmentFromProvenanceModifiedDate() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            EnrollmentRequestDTO request = buildEnrollmentRequest();
            Date provenanceDate = fixedEnrollmentDate();
            request.getProvenance().setModifiedDate(provenanceDate);
            request.setDateOfEnrollment(new Date());
            stubRegistrationDependencies(request);
            doNothing().when(patientService).createBMIObservation(any(ObservationDTO.class), any(Bundle.class));
            doNothing().when(fhirAssessmentMapper).createVitalObservation(
                    any(Bundle.class), any(EncounterDetailsDTO.class), anyString(), anyString(), anyString());
            when(commonConverter.createRegularSmokerObservation(
                    request.getBioMetrics().getIsRegularSmoker(), provenanceDate))
                    .thenReturn(new Observation());

            EnrollmentResponseDTO response = registrationService.registerPatientAndMember(request);

            Assertions.assertEquals(provenanceDate, response.getDateOfEnrollment());
            Assertions.assertEquals(provenanceDate, request.getDateOfEnrollment());
            verify(commonConverter).createRegularSmokerObservation(
                    request.getBioMetrics().getIsRegularSmoker(), provenanceDate);
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    private static Date fixedEnrollmentDate() {
        Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        calendar.set(2025, Calendar.JUNE, 29, 4, 23, 54);
        calendar.set(Calendar.MILLISECOND, 190);
        return calendar.getTime();
    }

    @Test
    public void testIsPatientRegisteredInRelatedPerson() {
        // Setup
        BioDataDTO request = new BioDataDTO();
        BioDataDTO.DataDTO dataDTO = new BioDataDTO.DataDTO();
        dataDTO.setId(TestConstants.ONE);
        request.setCountry(dataDTO);
        PatientValidationResponseDTO responseDTO = new PatientValidationResponseDTO();

        // Call the method
        assertThrows(DataNotAcceptableException.class, () -> registrationService.validatePatient(request));

        request.setIdentityValue(TestConstants.NATIONAL_ID);
        request.setMemberReference(TestConstants.ONE_STR);

        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(new Bundle());

        PatientValidationResponseDTO response = registrationService.validatePatient(request);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(responseDTO, response);
    }

    @Test
    void updateMemberSignature() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setMemberId(TestConstants.ONE_STR);
        Bundle responseBundle = mock(Bundle.class);
        RelatedPerson relatedPerson = new RelatedPerson();
        Bundle.BundleEntryComponent person = mock(Bundle.BundleEntryComponent.class);
        relatedPerson.addPhoto();
        HttpEntity<Bundle> http = new HttpEntity<>(responseBundle);
        //when
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.RELATED_PERSON_QUERY_ID, requestDTO.getMemberId()))).thenReturn(responseBundle);
        when(person.getResource()).thenReturn(relatedPerson);
        when(responseBundle.getEntry()).thenReturn(List.of(person));
        doNothing().when(commonConverter).setRelatedPersonDetailsInBundle(any(), any(), any(), any());
        when(fhirUtils.getFhirBaseUrl()).thenReturn(Constants.LINK_FHIR_BASE);
        when(restApiUtil.constructRequestEntity(any())).thenReturn(http);
        when(restApiUtil.postBatchRequest(Constants.LINK_FHIR_BASE, http)).thenReturn(new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK));
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK));
        //then
        boolean response = registrationService.updateMemberSignature(requestDTO);
        Assertions.assertTrue(response);
        //given
        requestDTO.setMemberId(null);
        //then
        boolean errorResponse = registrationService.updateMemberSignature(requestDTO);
        Assertions.assertFalse(errorResponse);
    }

    @Test
    void isPatientPresentInRelatedPerson() {
        //given
        BioDataDTO request = TestDataProvider.BioDataDTO();
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.addEntry()
                .setFullUrl(relatedPerson.getId())
                .setResource(relatedPerson)
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(relatedPersonBundle);

        //then
        PatientValidationResponseDTO response = registrationService.isPatientPresentInRelatedPerson(request);
        Assertions.assertNull(response);
    }

    @Test
    void isPatientPresentInRelatedPersonThrowValidationException() {
        //given
        BioDataDTO request = TestDataProvider.BioDataDTO();
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        relatedPerson.addIdentifier().setSystem(Constants.PATIENT_STATUS_IDENTIFIER)
                .setValue(TestConstants.ENROLLED);
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.addEntry()
                .setFullUrl(relatedPerson.getId())
                .setResource(relatedPerson)
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(relatedPersonBundle);
        assertThrows(Validation.class, () -> registrationService.isPatientPresentInRelatedPerson(request));
    }

    @Test
    void createPatient_alreadyEnrolledPatientNotVerifiedAsReplayThrowsConflict() {
        //given: the verified-replay short-circuit in registerPatientAndMember (isVerifiedEnrollmentReplay)
        //only treats a Patient as this same member's own prior enrollment when its own Patient.link
        //points back at this member AND an ENROLLMENT Encounter already exists for that member.
        //createPatient is only reached when that check did NOT match, so an already-enrolled Patient
        //resolved here (e.g. via a stale patientId, or a national-ID collision with a different
        //registration) must now surface as a genuine conflict rather than a silent no-op.
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.setPatientId("123");
        RelatedPerson member = TestDataProvider.getRelatedPerson();
        Bundle transactionBundle = new Bundle();

        Patient existingEnrolledPatient = new Patient();
        existingEnrolledPatient.setId("123");
        existingEnrolledPatient.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(Constants.ENROLLED);

        //when/then
        assertThrows(Validation.class, () -> ReflectionTestUtils.invokeMethod(registrationService, "createPatient",
                request, member, transactionBundle, existingEnrolledPatient));
        verify(patientConverter, never()).mapPatient(any(), any(), any(), any());
        verify(fhirUtils, never()).setBundle(any(), any(), any(), any(), any(), any());
        // The conflict is thrown before updateVirtualId runs, so a rejected request must not
        // consume a virtual-id sequence value it will never use.
        verify(jdbcTemplate, never()).queryForObject(anyString(), eq(Long.class), any());
    }

    @Test
    void createPatient_duplicateNudgeStillRewritesAlreadyEnrolledPatient() {
        //given: the pre-existing explicit "duplicate nudge" bypass must still let a caller
        //deliberately re-map/re-write an already-enrolled patient when it opts in.
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.setPatientId("123");
        request.setIsDuplicateNudge(Boolean.TRUE);
        RelatedPerson member = TestDataProvider.getRelatedPerson();
        Bundle transactionBundle = new Bundle();

        Patient existingEnrolledPatient = new Patient();
        existingEnrolledPatient.setId("123");
        existingEnrolledPatient.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(Constants.ENROLLED);

        //when
        ReflectionTestUtils.invokeMethod(registrationService, "createPatient",
                request, member, transactionBundle, existingEnrolledPatient);

        //then
        verify(patientConverter, times(1)).mapPatient(any(), any(), any(), any());
        // createPatient's own PUT, plus one from createCoverage adding the Coverage resource.
        verify(fhirUtils, times(2)).setBundle(any(), any(), any(), any(), any(), any());
    }

    @Test
    void updateVirtualId_setsVirtualIdWhenOrganizationExistsAndFunctionSucceeds() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        Organization organization = TestDataProvider.getOrganization();
        Long expectedVirtualId = 42L;

        when(organizationRepository.findByFormDataIdAndFormName(
                request.getBioData().getCountry().getId(), Constants.FORM_NAME_COUNTRY))
                .thenReturn(organization);
        when(jdbcTemplate.queryForObject(Constants.UPDATE_VIRTUAL_ID_SQL, Long.class, organization.getId()))
                .thenReturn(expectedVirtualId);

        ReflectionTestUtils.invokeMethod(registrationService, "updateVirtualId", request);

        Assertions.assertEquals(expectedVirtualId.toString(), request.getVirtualId());
        verify(jdbcTemplate).queryForObject(Constants.UPDATE_VIRTUAL_ID_SQL, Long.class, organization.getId());
    }

    @Test
    void updateVirtualId_throwsDataNotFoundExceptionWhenCountryOrganizationMissing() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();

        when(organizationRepository.findByFormDataIdAndFormName(any(), any())).thenReturn(null);

        Assertions.assertThrows(DataNotFoundException.class,
                () -> ReflectionTestUtils.invokeMethod(registrationService, "updateVirtualId", request));
    }

    @Test
    void updateVirtualId_throwsValidationWhenFunctionReturnsMinusOne() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        Organization organization = TestDataProvider.getOrganization();

        when(organizationRepository.findByFormDataIdAndFormName(any(), any())).thenReturn(organization);
        when(jdbcTemplate.queryForObject(Constants.UPDATE_VIRTUAL_ID_SQL, Long.class, organization.getId()))
                .thenReturn((long) Constants.MINUS_ONE);

        Assertions.assertThrows(Validation.class,
                () -> ReflectionTestUtils.invokeMethod(registrationService, "updateVirtualId", request));
    }

    @Test
    void updateVirtualId_throwsValidationWhenFunctionReturnsNull() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        Organization organization = TestDataProvider.getOrganization();

        when(organizationRepository.findByFormDataIdAndFormName(any(), any())).thenReturn(organization);
        when(jdbcTemplate.queryForObject(Constants.UPDATE_VIRTUAL_ID_SQL, Long.class, organization.getId()))
                .thenReturn(null);

        Assertions.assertThrows(Validation.class,
                () -> ReflectionTestUtils.invokeMethod(registrationService, "updateVirtualId", request));
    }

    @Test
    void updateVirtualId_throwsValidationWhenDatabaseAccessFails() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        Organization organization = TestDataProvider.getOrganization();

        when(organizationRepository.findByFormDataIdAndFormName(any(), any())).thenReturn(organization);
        when(jdbcTemplate.queryForObject(Constants.UPDATE_VIRTUAL_ID_SQL, Long.class, organization.getId()))
                .thenThrow(new DataAccessResourceFailureException("db unavailable"));

        Assertions.assertThrows(Validation.class,
                () -> ReflectionTestUtils.invokeMethod(registrationService, "updateVirtualId", request));
    }

    @Test
    void generatePatientId_returnsFormattedPatientId() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            when(adminServiceApiInterface.getMemberSequenceByVillageId(
                    eq(TestConstants.BEARER_TEST), eq(TestConstants.ADMIN), any(SearchRequestDTO.class)))
                    .thenReturn(42L);
            when(adminServiceApiInterface.getVillageDetailsByVillageId(
                    eq(TestConstants.BEARER_TEST), eq(TestConstants.ADMIN), any(SearchRequestDTO.class)))
                    .thenReturn(TestDataProvider.getVillageDTO());

            String patientId = ReflectionTestUtils.invokeMethod(
                    registrationService, "generatePatientId", 12, 100, 5678L);

            Assertions.assertEquals("012123456780042", patientId);
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void generatePatientId_passesVillageIdToAdminServiceAndPadsValues() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            VillageDTO villageDTO = new VillageDTO();
            villageDTO.setCode("7");

            ArgumentCaptor<SearchRequestDTO> searchRequestCaptor = ArgumentCaptor.forClass(SearchRequestDTO.class);
            when(adminServiceApiInterface.getMemberSequenceByVillageId(
                    eq(TestConstants.BEARER_TEST), eq(TestConstants.ADMIN), searchRequestCaptor.capture()))
                    .thenReturn(3L);
            when(adminServiceApiInterface.getVillageDetailsByVillageId(
                    eq(TestConstants.BEARER_TEST), eq(TestConstants.ADMIN), any(SearchRequestDTO.class)))
                    .thenReturn(villageDTO);

            String patientId = ReflectionTestUtils.invokeMethod(
                    registrationService, "generatePatientId", 1, 50, 2L);

            Assertions.assertEquals("001000720003", patientId);
            Assertions.assertEquals(50L, searchRequestCaptor.getValue().getId());
            verify(adminServiceApiInterface).getVillageDetailsByVillageId(
                    eq(TestConstants.BEARER_TEST), eq(TestConstants.ADMIN), any(SearchRequestDTO.class));
        } finally {
            TestDataProvider.cleanUp();
        }
    }

//    @Test
    void registerPatientAndMember() {
        //given
        EnrollmentRequestDTO enrollmentRequestDTO = TestDataProvider.getEnrollmentRequestDTO();
        Bundle bundle = new Bundle();
        Organization organization = new Organization();
        organization.setId(TestConstants.ONE);
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        bundle.addEntry()
                .setFullUrl(relatedPerson.getId())
                .setResource(relatedPerson)
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);
        //when
        when(restApiUtil.getBatchRequest(any())).thenReturn(bundle);
        when(organizationRepository.findByFormDataIdAndFormName(any(), any())).thenReturn(organization);
        when(jdbcTemplate.queryForObject(Constants.UPDATE_VIRTUAL_ID_SQL, Long.class, organization.getId()))
                .thenReturn(TestConstants.ONE);

        //then
        registrationService.registerPatientAndMember(enrollmentRequestDTO);
    }

//    @Test
    void testRegisterPatientAndMemberHasRelatedPersonResource() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.setPatientId(String.valueOf(123));
        request.getBioMetrics().setIsPregnant(true);
        List<Bundle.BundleEntryComponent> memberResourceEntry = new ArrayList<>();
        Bundle.BundleEntryComponent memberComponent = new Bundle.BundleEntryComponent();
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(TestConstants.ENROLLED);
        memberComponent.setResource(relatedPerson);
        memberResourceEntry.add(memberComponent);
        Bundle memberbundle = new Bundle().setEntry(memberResourceEntry);
        
        Bundle patientbundle = new Bundle().setEntry(new ArrayList<>());

        List<Bundle.BundleEntryComponent> pregnancyEntry= new ArrayList<>();
        Bundle.BundleEntryComponent pregnancyComponent = new Bundle.BundleEntryComponent();
        pregnancyComponent.setResource(relatedPerson);
        pregnancyEntry.add(pregnancyComponent);

        Bundle patientPregnancybundle = new Bundle();
        patientPregnancybundle.setEntry(pregnancyEntry);

        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK);
        when(restApiUtil.getBatchRequest(String.format("RelatedPerson?identifier=%s|%s&identifier=%s|%s", FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID, request.getBioData().getIdentityValue(),
                FhirIdentifierConstants.COUNTRY_ID_SYSTEM_URL, request.getBioData().getCountry().getId()).concat(Constants.PATIENT_ACTIVE_STATUS))).thenReturn(memberbundle);
        String uniqueId = fhirUtils.getUniqueId();
        when(restApiUtil.getBatchRequest(String.format("RelatedPerson?_id=%s", request.getId()).concat(Constants.PATIENT_ACTIVE_STATUS))).thenReturn(patientbundle);
        when(restApiUtil.getBatchRequest(String.format(Constants.FETCH_LATEST_OBSERVATION_QUERY, FhirConstants.PREGNANCY.toLowerCase(),
                Observation.ObservationStatus.PRELIMINARY.name().toLowerCase(), request.getMemberId()))).thenReturn(patientPregnancybundle);

        when(fhirUtils.getUniqueId()).thenReturn(uniqueId);


        Observation observation = new Observation();
        when(vitalSignsConverter.createOrUpdateVitalSigns(any(),any())).thenReturn(observation);
        when(restApiUtil.postBatchRequest(null, null)).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(commonConverter.createHumanName(request.getBioData().getFirstName(), request.getBioData().getMiddleName(),
                request.getBioData().getLastName(), null)).thenReturn(new HumanName());
        when(converter.createPregnancyObservation(any(PregnancyDetailsDTO.class))).thenReturn(new Observation());
        Organization organization = TestDataProvider.getOrganization();
        when(organizationRepository.findByFormDataIdAndFormName(any(), any())).thenReturn(organization);
        doAnswer(invocation -> {
            Patient patient = invocation.getArgument(0);
            patient.setName(List.of(new HumanName().setText("hey")));
            patient.setGender(Enumerations.AdministrativeGender.MALE);

            return null;
        }).when(patientConverter).mapPatient(any(Patient.class), any(RelatedPerson.class), any(EnrollmentRequestDTO.class), anyString());

        EnrollmentResponseDTO response = registrationService.registerPatientAndMember(request);
        assertNotNull(response);
    }
}
