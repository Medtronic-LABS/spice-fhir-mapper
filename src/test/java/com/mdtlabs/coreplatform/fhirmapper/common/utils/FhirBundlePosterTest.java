package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.HealthcareService;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Provenance;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.SearchParameter;
import org.junit.jupiter.api.Assertions;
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

import com.mdtlabs.coreplatform.commonservice.common.exception.ServicesException;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FhirBundlePosterTest {

    private static final String BASE_URL = "http://fhir-server:8080/fhir";
    private static final String ORGANIZATION_ID = "org-1";
    private static final String DISTRICT_CODE = "52";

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
    void districtCodeOverride_takesPriorityOverFacilityResolution() throws Exception {
        // FO whose health facility is in one district registering into a village in another -
        // the override must win and the facility/organizationId path must not even be consulted.
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        when(fhirUtils.getFhirBaseUrl()).thenReturn(BASE_URL);
        stubPost();
        Bundle bundle = bundleWith(Patient.class);
        addProvenance(bundle, ORGANIZATION_ID);

        fhirBundlePoster.post(bundle, DISTRICT_CODE);

        verify(restApiUtil).postBatchRequest(eq(BASE_URL + "/" + DISTRICT_CODE), any());
        verify(districtPartitionResolver, org.mockito.Mockito.never()).resolveDistrictCode(any());
    }

    @Test
    void blankDistrictCodeOverride_fallsBackToFacilityResolution() throws Exception {
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        when(fhirUtils.getFhirBaseUrl()).thenReturn(BASE_URL);
        when(fhirUtils.getIdFromReference("Organization/" + ORGANIZATION_ID)).thenReturn(ORGANIZATION_ID);
        when(districtPartitionResolver.resolveDistrictCode(ORGANIZATION_ID)).thenReturn(DISTRICT_CODE);
        stubPost();
        Bundle bundle = bundleWith(Patient.class);
        addProvenance(bundle, ORGANIZATION_ID);

        fhirBundlePoster.post(bundle, "  ");

        verify(districtPartitionResolver).resolveDistrictCode(ORGANIZATION_ID);
        verify(restApiUtil).postBatchRequest(eq(BASE_URL + "/" + DISTRICT_CODE), any());
    }

    @Test
    void resolveDistrictCodeByProvenance_partitionModeDisabled_returnsNull() {
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", false);
        ProvenanceDTO provenance = new ProvenanceDTO();
        provenance.setDistrictCode(DISTRICT_CODE);

        Assertions.assertNull(fhirBundlePoster.resolveDistrictCode(provenance));
        verify(districtPartitionResolver, org.mockito.Mockito.never()).resolveDistrictCode(any());
    }

    @Test
    void resolveDistrictCodeByProvenance_districtCodePresent_usesItDirectly() {
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        ProvenanceDTO provenance = new ProvenanceDTO();
        provenance.setDistrictCode(DISTRICT_CODE);
        provenance.setOrganizationId(ORGANIZATION_ID);

        Assertions.assertEquals(DISTRICT_CODE, fhirBundlePoster.resolveDistrictCode(provenance));
        verify(districtPartitionResolver, org.mockito.Mockito.never()).resolveDistrictCode(any());
    }

    @Test
    void resolveDistrictCodeByProvenance_districtCodeBlank_fallsBackToOrganizationId() {
        ReflectionTestUtils.setField(fhirBundlePoster, "partitionModeEnabled", true);
        when(districtPartitionResolver.resolveDistrictCode(ORGANIZATION_ID)).thenReturn(DISTRICT_CODE);
        ProvenanceDTO provenance = new ProvenanceDTO();
        provenance.setOrganizationId(ORGANIZATION_ID);

        Assertions.assertEquals(DISTRICT_CODE, fhirBundlePoster.resolveDistrictCode(provenance));
        verify(districtPartitionResolver).resolveDistrictCode(ORGANIZATION_ID);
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
}
