package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.HealthcareService;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Provenance;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.SearchParameter;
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
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.ServicesException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FhirBundlePosterTest {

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
    }

    private static final String BASE_URL = "http://fhir-server:8080/fhir";
    private static final String ORGANIZATION_ID = "org-1";
    private static final String DISTRICT_CODE = "52";
    private static final String AMBIENT_DISTRICT_CODE = "27";

    @AfterEach
    void clearUserContext() {
        UserContextHolder.clear();
    }

    private void setAmbientDistrictCode(String districtCode) {
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setDistrictCode(districtCode);
        UserContextHolder.setUserDto(userContextDTO);
    }

    private void setJobUserDistrictCode(String districtCode) {
        // Mirrors JOB_USER's real shape: a single organization can give it a real, non-blank
        // ambient district (e.g. whatever facility JOB_USER's own login record happens to be
        // assigned to) that must still be ignored - it does not represent the target user/record
        // an async write is actually acting on behalf of.
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setDistrictCode(districtCode);
        userContextDTO.setIsJobUser(true);
        UserContextHolder.setUserDto(userContextDTO);
    }

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private DistrictPartitionResolver districtPartitionResolver;

    @InjectMocks
    private FhirBundlePoster fhirBundlePoster;

    private Bundle bundleWith(Class<? extends org.hl7.fhir.r4.model.Resource>... types) throws Exception {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        for (Class<? extends org.hl7.fhir.r4.model.Resource> type : types) {
            bundle.addEntry().setResource(type.getDeclaredConstructor().newInstance());
        }
        return bundle;
    }

    private void addProvenance(Bundle bundle, String organizationId) {
        Provenance provenance = new Provenance();
        provenance.addAgent().setOnBehalfOf(new Reference("Organization/" + organizationId));
        bundle.addEntry().setResource(provenance);
    }

    private ResponseEntity<FhirResponseDTO> stubPost() {
        ResponseEntity<FhirResponseDTO> response = new ResponseEntity<>(new FhirResponseDTO(), org.springframework.http.HttpStatus.OK);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(""));
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(response);
        return response;
    }

    @Test
    void partitionModeDisabled_postsToUnscopedBaseUrl() throws Exception {
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", false);
        when(fhirUtils.getFhirBaseUrl()).thenReturn(BASE_URL);
        stubPost();
        Bundle bundle = bundleWith(Patient.class);
        addProvenance(bundle, ORGANIZATION_ID);

        fhirBundlePoster.post(bundle);

        verify(restApiUtil).postBatchRequest(eq(BASE_URL), any());
        verify(districtPartitionResolver, org.mockito.Mockito.never()).resolveDistrictCode(any());
    }

    @Test
    void allMasterData_postsToDefaultPartition() throws Exception {
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        when(fhirUtils.getFhirBaseUrl()).thenReturn(BASE_URL);
        stubPost();
        Bundle bundle = bundleWith(Organization.class, HealthcareService.class, SearchParameter.class);

        fhirBundlePoster.post(bundle);

        verify(restApiUtil).postBatchRequest(eq(BASE_URL + "/DEFAULT"), any());
        verify(districtPartitionResolver, org.mockito.Mockito.never()).resolveDistrictCode(any());
    }

    @Test
    void locationBundle_isClinical_resolvesDistrictFromProvenance() throws Exception {
        // Location is district-scoped clinical data (household address, assessment/encounter
        // GPS) - it must NOT be classified as master-data / routed to DEFAULT.
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        when(fhirUtils.getFhirBaseUrl()).thenReturn(BASE_URL);
        when(fhirUtils.getIdFromReference("Organization/" + ORGANIZATION_ID)).thenReturn(ORGANIZATION_ID);
        when(districtPartitionResolver.resolveDistrictCode(ORGANIZATION_ID)).thenReturn(DISTRICT_CODE);
        stubPost();
        Bundle bundle = bundleWith(Location.class);
        addProvenance(bundle, ORGANIZATION_ID);

        fhirBundlePoster.post(bundle);

        verify(districtPartitionResolver).resolveDistrictCode(ORGANIZATION_ID);
        verify(restApiUtil).postBatchRequest(eq(BASE_URL + "/" + DISTRICT_CODE), any());
    }

    @Test
    void baseUrlWithTrailingSlash_getsExactlyOneSeparator() throws Exception {
        // app.fhir-server-url conventionally ends with "/" (e.g. http://fhirserver:8091/fhir/) -
        // must not produce a double slash before the tenant segment.
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        when(fhirUtils.getFhirBaseUrl()).thenReturn(BASE_URL + "/");
        stubPost();
        Bundle bundle = bundleWith(Organization.class);

        fhirBundlePoster.post(bundle);

        verify(restApiUtil).postBatchRequest(eq(BASE_URL + "/DEFAULT"), any());
    }

    @Test
    void allClinical_resolvesDistrictFromProvenanceAndPostsToDistrictPartition() throws Exception {
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        when(fhirUtils.getFhirBaseUrl()).thenReturn(BASE_URL);
        when(fhirUtils.getIdFromReference("Organization/" + ORGANIZATION_ID)).thenReturn(ORGANIZATION_ID);
        when(districtPartitionResolver.resolveDistrictCode(ORGANIZATION_ID)).thenReturn(DISTRICT_CODE);
        stubPost();
        Bundle bundle = bundleWith(Patient.class);
        addProvenance(bundle, ORGANIZATION_ID);

        fhirBundlePoster.post(bundle);

        verify(districtPartitionResolver).resolveDistrictCode(ORGANIZATION_ID);
        verify(restApiUtil).postBatchRequest(eq(BASE_URL + "/" + DISTRICT_CODE), any());
    }

    @Test
    void mixedMasterDataAndClinical_throwsRatherThanMisroute() throws Exception {
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        when(fhirUtils.getFhirBaseUrl()).thenReturn(BASE_URL);
        Bundle bundle = bundleWith(Organization.class, Patient.class);
        addProvenance(bundle, ORGANIZATION_ID);

        Assertions.assertThrows(ServicesException.class, () -> fhirBundlePoster.post(bundle));
    }

    @Test
    void clinicalBundleWithNoProvenance_throwsRatherThanSkippingPartitionResolution() throws Exception {
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        when(fhirUtils.getFhirBaseUrl()).thenReturn(BASE_URL);
        Bundle bundle = bundleWith(Patient.class);

        Assertions.assertThrows(ServicesException.class, () -> fhirBundlePoster.post(bundle));
    }

    @Test
    void resolveDistrictCode_partitionModeDisabled_returnsNull() throws Exception {
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", false);
        Bundle bundle = bundleWith(Patient.class);
        addProvenance(bundle, ORGANIZATION_ID);

        Assertions.assertNull(fhirBundlePoster.resolveDistrictCode(bundle));
        verify(districtPartitionResolver, org.mockito.Mockito.never()).resolveDistrictCode(any());
    }

    @Test
    void resolveDistrictCode_partitionModeEnabled_resolvesFromProvenance() throws Exception {
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        when(fhirUtils.getIdFromReference("Organization/" + ORGANIZATION_ID)).thenReturn(ORGANIZATION_ID);
        when(districtPartitionResolver.resolveDistrictCode(ORGANIZATION_ID)).thenReturn(DISTRICT_CODE);
        Bundle bundle = bundleWith(Patient.class);
        addProvenance(bundle, ORGANIZATION_ID);

        Assertions.assertEquals(DISTRICT_CODE, fhirBundlePoster.resolveDistrictCode(bundle));
    }

    @Test
    void resolveDistrictCodeByOrganizationId_partitionModeDisabled_returnsNull() {
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", false);

        Assertions.assertNull(fhirBundlePoster.resolveDistrictCode(ORGANIZATION_ID));
        verify(districtPartitionResolver, org.mockito.Mockito.never()).resolveDistrictCode(any());
    }

    @Test
    void resolveDistrictCodeByOrganizationId_nullOrganizationId_returnsNull() {
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);

        Assertions.assertNull(fhirBundlePoster.resolveDistrictCode((String) null));
        verify(districtPartitionResolver, org.mockito.Mockito.never()).resolveDistrictCode(any());
    }

    @Test
    void resolveDistrictCodeByOrganizationId_partitionModeEnabled_delegatesToResolver() {
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        when(districtPartitionResolver.resolveDistrictCode(ORGANIZATION_ID)).thenReturn(DISTRICT_CODE);

        Assertions.assertEquals(DISTRICT_CODE, fhirBundlePoster.resolveDistrictCode(ORGANIZATION_ID));
    }

    @Test
    void masterDataBundleNeedsNoOrganizationId() throws Exception {
        // SearchParamBootstrap creates SearchParameter resources at startup, before any
        // request/organization context exists.
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        when(fhirUtils.getFhirBaseUrl()).thenReturn(BASE_URL);
        stubPost();
        Bundle bundle = bundleWith(SearchParameter.class);

        fhirBundlePoster.post(bundle);

        verify(restApiUtil).postBatchRequest(eq(BASE_URL + "/DEFAULT"), any());
    }

    @Test
    void post_withAmbientDistrict_usesAmbientDistrictAndSkipsOrganizationLookup() throws Exception {
        // Every role works within exactly one district, so the acting user's own ambient district
        // is preferred over whatever organizationId the client happened to send in Provenance.
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        when(fhirUtils.getFhirBaseUrl()).thenReturn(BASE_URL);
        stubPost();
        setAmbientDistrictCode(AMBIENT_DISTRICT_CODE);
        Bundle bundle = bundleWith(Patient.class);
        addProvenance(bundle, ORGANIZATION_ID);

        fhirBundlePoster.post(bundle);

        verify(restApiUtil).postBatchRequest(eq(BASE_URL + "/" + AMBIENT_DISTRICT_CODE), any());
        verify(districtPartitionResolver, org.mockito.Mockito.never()).resolveDistrictCode(any());
    }

    @Test
    void post_noAmbientDistrict_fallsBackToOrganizationBasedResolution() throws Exception {
        // No ambient district (e.g. the JOB_USER account behind the async offline-sync consumer,
        // which spans many districts) - falls back to today's organization-based resolution.
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        when(fhirUtils.getFhirBaseUrl()).thenReturn(BASE_URL);
        when(fhirUtils.getIdFromReference("Organization/" + ORGANIZATION_ID)).thenReturn(ORGANIZATION_ID);
        when(districtPartitionResolver.resolveDistrictCode(ORGANIZATION_ID)).thenReturn(DISTRICT_CODE);
        stubPost();
        setAmbientDistrictCode(null);
        Bundle bundle = bundleWith(Patient.class);
        addProvenance(bundle, ORGANIZATION_ID);

        fhirBundlePoster.post(bundle);

        verify(districtPartitionResolver).resolveDistrictCode(ORGANIZATION_ID);
        verify(restApiUtil).postBatchRequest(eq(BASE_URL + "/" + DISTRICT_CODE), any());
    }

    @Test
    void resolveDistrictCodeByBundle_withAmbientDistrict_usesAmbientDistrict() throws Exception {
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        setAmbientDistrictCode(AMBIENT_DISTRICT_CODE);
        Bundle bundle = bundleWith(Patient.class);
        addProvenance(bundle, ORGANIZATION_ID);

        Assertions.assertEquals(AMBIENT_DISTRICT_CODE, fhirBundlePoster.resolveDistrictCode(bundle));
        verify(districtPartitionResolver, org.mockito.Mockito.never()).resolveDistrictCode(any());
    }

    @Test
    void resolveDistrictCodeByOrganizationId_withAmbientDistrict_ignoresOrganizationId() {
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        setAmbientDistrictCode(AMBIENT_DISTRICT_CODE);

        Assertions.assertEquals(AMBIENT_DISTRICT_CODE, fhirBundlePoster.resolveDistrictCode(ORGANIZATION_ID));
        verify(districtPartitionResolver, org.mockito.Mockito.never()).resolveDistrictCode(any());
    }

    @Test
    void resolveDistrictCodeByOrganizationId_ambientUserWithBlankDistrict_fallsBackToOrganizationId() {
        // Mirrors a JOB_USER shape with no resolvable district at all: a real ambient user
        // exists, but it has no single district.
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        setAmbientDistrictCode(null);
        when(districtPartitionResolver.resolveDistrictCode(ORGANIZATION_ID)).thenReturn(DISTRICT_CODE);

        Assertions.assertEquals(DISTRICT_CODE, fhirBundlePoster.resolveDistrictCode(ORGANIZATION_ID));
    }

    @Test
    void post_jobUserWithDistrictCodeAlreadySet_trustsItLikeAnyOtherUser() throws Exception {
        // This class is agnostic of JOB_USER - JobUserDistrictOverrideFilter is the one place
        // responsible for deciding whether JOB_USER's districtCode is trustworthy (the real target
        // user's own district, or explicitly cleared) *before* post() ever runs. By the time it's
        // here, a non-blank value must be trusted the same as any real user's, and the
        // organization-based fallback must NOT be consulted.
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        when(fhirUtils.getFhirBaseUrl()).thenReturn(BASE_URL);
        stubPost();
        setJobUserDistrictCode(AMBIENT_DISTRICT_CODE);
        Bundle bundle = bundleWith(Patient.class);
        addProvenance(bundle, ORGANIZATION_ID);

        fhirBundlePoster.post(bundle);

        verify(restApiUtil).postBatchRequest(eq(BASE_URL + "/" + AMBIENT_DISTRICT_CODE), any());
        verify(districtPartitionResolver, org.mockito.Mockito.never()).resolveDistrictCode(any());
    }

    @Test
    void resolveDistrictCodeByOrganizationId_jobUserWithDistrictCodeAlreadySet_trustsItLikeAnyOtherUser() {
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        setJobUserDistrictCode(AMBIENT_DISTRICT_CODE);

        Assertions.assertEquals(AMBIENT_DISTRICT_CODE, fhirBundlePoster.resolveDistrictCode(ORGANIZATION_ID));
        verify(districtPartitionResolver, org.mockito.Mockito.never()).resolveDistrictCode(any());
    }

    @Test
    void resolveDistrictCodeByOrganizationId_jobUserWithNoDistrictCode_fallsBackToOrganizationId() {
        // JobUserDistrictOverrideFilter clears districtCode to null for JOB_USER when there's no
        // valid override - this class's existing organization-based fallback must still engage.
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        setJobUserDistrictCode(null);
        when(districtPartitionResolver.resolveDistrictCode(ORGANIZATION_ID)).thenReturn(DISTRICT_CODE);

        Assertions.assertEquals(DISTRICT_CODE, fhirBundlePoster.resolveDistrictCode(ORGANIZATION_ID));
    }
}
