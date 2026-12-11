package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.LinkedHashSet;
import java.util.List;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Reference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PatientPartitionResolverTest {

    private static final String PATIENT_ID = "p-1";
    private static final String MEMBER_ID = "m-1";
    // Verification goes through the RelatedPerson (a real FHIR id); the patient id is only a business identifier.
    private static final String PATIENT_URL = "RelatedPerson?_id=m-1";
    private static final String MEMBER_LINK_URL = "Patient?link=RelatedPerson/m-1";
    private static final String PATIENT_BY_IDENTIFIER_URL = "Patient?identifier="
            + FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL + "|p-1";

    @Mock
    private DistrictPartitionResolver districtPartitionResolver;

    @Mock
    private RestApiUtil restApiUtil;

    @InjectMocks
    private PatientPartitionResolver resolver;

    private UserContextDTO user;

    @BeforeEach
    void setUp() {
        user = new UserContextDTO();
        user.setId(1L);
        Role role = new Role();
        role.setName("TELECOUNSELOR");
        user.setRoles(new java.util.ArrayList<>(List.of(role)));
        UserContextHolder.setUserDto(user);
        when(districtPartitionResolver.isTelecounselor()).thenReturn(true);
        when(districtPartitionResolver.findAssignedDistrictCodes())
                .thenReturn(new LinkedHashSet<>(List.of("52", "73", "27")));
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    private static Bundle found(Patient patient) {
        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(patient);
        return bundle;
    }

    private static Bundle found() {
        return found(new Patient());
    }

    private void patientIn(String... districts) {
        for (String district : districts) {
            when(restApiUtil.getBatchRequest(PATIENT_URL, district)).thenReturn(found());
        }
    }

    private static Patient patientWith(String system, String value) {
        Patient patient = new Patient();
        patient.addIdentifier().setSystem(system).setValue(value);
        return patient;
    }

    @Test
    void village_resolvesPartitionWithoutProbing() {
        when(restApiUtil.getBatchRequest(MEMBER_LINK_URL))
                .thenReturn(found(patientWith(FhirIdentifierConstants.VILLAGE_SYSTEM_URL, "7")));
        when(districtPartitionResolver.resolveDistrictCodeByVillageId(7L)).thenReturn("73");
        patientIn("73");

        resolver.scopeTelecounselorToPatientPartition(MEMBER_ID, PATIENT_ID);

        Assertions.assertEquals("73", user.getDistrictCode());
        verify(restApiUtil, never()).getBatchRequest(PATIENT_URL, "52");
        verify(restApiUtil, never()).getBatchRequest(PATIENT_URL, "27");
        verify(districtPartitionResolver).cachePatientPartition(MEMBER_ID, "73");
    }

    @Test
    void unionIdentifier_isUsedWhenThereIsNoVillageIdentifier() {
        when(restApiUtil.getBatchRequest(MEMBER_LINK_URL))
                .thenReturn(found(patientWith(FhirIdentifierConstants.UNION_SYSTEM_URL, "9")));
        when(districtPartitionResolver.resolveDistrictCodeByVillageId(9L)).thenReturn("27");
        patientIn("27");

        resolver.scopeTelecounselorToPatientPartition(MEMBER_ID, PATIENT_ID);

        Assertions.assertEquals("27", user.getDistrictCode());
    }

    @Test
    void managingOrganization_resolvesPartitionWhenVillageIsUnknown() {
        Patient patient = new Patient();
        patient.setManagingOrganization(new Reference("Organization/org-5"));
        when(restApiUtil.getBatchRequest(MEMBER_LINK_URL)).thenReturn(found(patient));
        when(districtPartitionResolver.resolveDistrictCode("org-5")).thenReturn("73");
        patientIn("73");

        resolver.scopeTelecounselorToPatientPartition(MEMBER_ID, PATIENT_ID);

        Assertions.assertEquals("73", user.getDistrictCode());
        verify(restApiUtil, never()).getBatchRequest(PATIENT_URL, "52");
    }

    @Test
    void probe_findsPartitionWhenNoCandidateResolves() {
        when(restApiUtil.getBatchRequest(MEMBER_LINK_URL)).thenReturn(found());
        patientIn("27");

        resolver.scopeTelecounselorToPatientPartition(MEMBER_ID, PATIENT_ID);

        Assertions.assertEquals("27", user.getDistrictCode());
    }

    @Test
    void candidateOutsideAssignedDistricts_isRejectedAndNeverRead() {
        when(restApiUtil.getBatchRequest(MEMBER_LINK_URL))
                .thenReturn(found(patientWith(FhirIdentifierConstants.VILLAGE_SYSTEM_URL, "7")));
        when(districtPartitionResolver.resolveDistrictCodeByVillageId(7L)).thenReturn("99");
        patientIn("99", "73");

        resolver.scopeTelecounselorToPatientPartition(MEMBER_ID, PATIENT_ID);

        Assertions.assertEquals("73", user.getDistrictCode());
        verify(restApiUtil, never()).getBatchRequest(anyString(), eq("99"));
    }

    @Test
    void cacheHit_isVerifiedAndSkipsDiscoveryReads() {
        when(districtPartitionResolver.getCachedPatientPartition(MEMBER_ID)).thenReturn("73");
        patientIn("73");

        resolver.scopeTelecounselorToPatientPartition(MEMBER_ID, PATIENT_ID);

        Assertions.assertEquals("73", user.getDistrictCode());
        verify(restApiUtil, never()).getBatchRequest(MEMBER_LINK_URL);
    }

    @Test
    void cachedPartitionNoLongerHoldingPatient_isEvictedAndResolvedAgain() {
        when(districtPartitionResolver.getCachedPatientPartition(MEMBER_ID)).thenReturn("52");
        when(restApiUtil.getBatchRequest(PATIENT_URL, "52")).thenReturn(new Bundle());
        when(restApiUtil.getBatchRequest(MEMBER_LINK_URL)).thenReturn(found());
        patientIn("73");

        resolver.scopeTelecounselorToPatientPartition(MEMBER_ID, PATIENT_ID);

        verify(districtPartitionResolver).evictPatientPartition(MEMBER_ID);
        Assertions.assertEquals("73", user.getDistrictCode());
    }

    @Test
    void cachedPartitionNoLongerAssigned_isEvictedWithoutReadingIt() {
        when(districtPartitionResolver.getCachedPatientPartition(MEMBER_ID)).thenReturn("88");
        when(restApiUtil.getBatchRequest(MEMBER_LINK_URL)).thenReturn(found());
        patientIn("73");

        resolver.scopeTelecounselorToPatientPartition(MEMBER_ID, PATIENT_ID);

        verify(districtPartitionResolver).evictPatientPartition(MEMBER_ID);
        verify(restApiUtil, never()).getBatchRequest(anyString(), eq("88"));
        Assertions.assertEquals("73", user.getDistrictCode());
    }

    @Test
    void patientPartitionDiffersFromTcDefaultDistrict_headerHintIsVerifiedAndDropped() {
        user.setDistrictCode("52");
        when(restApiUtil.getBatchRequest(PATIENT_URL, "52")).thenReturn(new Bundle());
        when(restApiUtil.getBatchRequest(MEMBER_LINK_URL)).thenReturn(found());
        patientIn("73");

        resolver.scopeTelecounselorToPatientPartition(MEMBER_ID, PATIENT_ID);

        Assertions.assertEquals("73", user.getDistrictCode());
    }

    @Test
    void verifiedHeaderHint_isUsedWithoutAnyDiscoveryRead() {
        user.setDistrictCode("73");
        patientIn("73");

        resolver.scopeTelecounselorToPatientPartition(MEMBER_ID, PATIENT_ID);

        Assertions.assertEquals("73", user.getDistrictCode());
        verify(restApiUtil, never()).getBatchRequest(MEMBER_LINK_URL);
    }

    @Test
    void patientInSeveralAssignedPartitions_isRejectedExplicitly() {
        when(restApiUtil.getBatchRequest(MEMBER_LINK_URL)).thenReturn(found());
        patientIn("52", "73");

        BadRequestException exception = Assertions.assertThrows(BadRequestException.class,
                () -> resolver.scopeTelecounselorToPatientPartition(MEMBER_ID, PATIENT_ID));

        Assertions.assertEquals(Integer.valueOf(PatientPartitionResolver.PATIENT_PARTITION_AMBIGUOUS_CODE), exception.getCode());
        Assertions.assertNull(user.getDistrictCode());
        verify(districtPartitionResolver, never()).cachePatientPartition(anyString(), anyString());
    }

    @Test
    void patientInNoAssignedPartition_failsClearlyAndNeverPinsADistrict() {
        when(restApiUtil.getBatchRequest(MEMBER_LINK_URL)).thenReturn(found());

        BadRequestException exception = Assertions.assertThrows(BadRequestException.class,
                () -> resolver.scopeTelecounselorToPatientPartition(MEMBER_ID, PATIENT_ID));

        Assertions.assertEquals(Integer.valueOf(PatientPartitionResolver.PATIENT_PARTITION_NOT_FOUND_CODE), exception.getCode());
        Assertions.assertNull(user.getDistrictCode());
        verify(districtPartitionResolver, never()).cachePatientPartition(anyString(), anyString());
    }

    @Test
    void fhirServerFailure_propagatesAndIsNotTreatedAsNotFound() {
        when(restApiUtil.getBatchRequest(MEMBER_LINK_URL)).thenReturn(found());
        when(restApiUtil.getBatchRequest(PATIENT_URL, "52")).thenThrow(new IllegalStateException("fhir 500"));
        patientIn("73");

        Assertions.assertThrows(IllegalStateException.class,
                () -> resolver.scopeTelecounselorToPatientPartition(MEMBER_ID, PATIENT_ID));

        Assertions.assertNull(user.getDistrictCode());
        verify(restApiUtil, never()).getBatchRequest(PATIENT_URL, "73");
    }

    @Test
    void memberWithoutPatient_isVerifiedThroughTheRelatedPerson() {
        when(restApiUtil.getBatchRequest(MEMBER_LINK_URL)).thenReturn(new Bundle());
        when(restApiUtil.getBatchRequest(PATIENT_URL)).thenReturn(found());
        when(restApiUtil.getBatchRequest(PATIENT_URL, "27")).thenReturn(found());

        resolver.scopeTelecounselorToPatientPartition(MEMBER_ID, null);

        Assertions.assertEquals("27", user.getDistrictCode());
    }

    @Test
    void businessPatientId_isNeverUsedAsAFhirResourceId() {
        patientIn("73");
        when(restApiUtil.getBatchRequest(MEMBER_LINK_URL)).thenReturn(found());

        resolver.scopeTelecounselorToPatientPartition(MEMBER_ID, PATIENT_ID);

        Assertions.assertEquals("73", user.getDistrictCode());
        verify(restApiUtil, never()).getBatchRequest(eq("Patient?_id=p-1"), anyString());
        verify(restApiUtil, never()).getBatchRequest("Patient?_id=p-1");
    }

    @Test
    void patientIdOnly_isVerifiedByBusinessIdentifier() {
        when(restApiUtil.getBatchRequest(PATIENT_BY_IDENTIFIER_URL)).thenReturn(found());
        when(restApiUtil.getBatchRequest(PATIENT_BY_IDENTIFIER_URL, "27")).thenReturn(found());

        resolver.scopeTelecounselorToPatientPartition(null, PATIENT_ID);

        Assertions.assertEquals("27", user.getDistrictCode());
    }

    @Test
    void nonTelecounselor_isLeftUntouched() {
        when(districtPartitionResolver.isTelecounselor()).thenReturn(false);
        user.setDistrictCode("52");

        resolver.scopeTelecounselorToPatientPartition(MEMBER_ID, PATIENT_ID);

        Assertions.assertEquals("52", user.getDistrictCode());
        verify(restApiUtil, never()).getBatchRequest(any());
        verify(restApiUtil, never()).getBatchRequest(any(), any());
    }
}
