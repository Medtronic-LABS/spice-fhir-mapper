package com.mdtlabs.coreplatform.fhirmapper.household.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hl7.fhir.instance.model.api.IBaseBundle;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.internal.stubbing.defaultanswers.ReturnsDeepStubs;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.household.service.impl.HouseholdServiceImpl;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.ICriterion;
import ca.uhn.fhir.rest.gclient.IQuery;
import ca.uhn.fhir.rest.gclient.IUntypedQuery;

/**
 * <p>
 * HouseholdServiceImplTest class used to test all possible positive and
 * negative cases for all methods and conditions used in HouseholdServiceImpl
 * class.
 * </p>
 *
 * @author Nandhakumar
 * @since Feb 29, 2024
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class HouseholdServiceImplTest {

    @Mock
    FhirUtils fhirUtils;

    @Mock
    FhirMapper fhirMapper;

    @Mock
    RestApiUtil restApiUtil;

    @InjectMocks
    HouseholdServiceImpl householdService;

    /**
     * Creates new household Unit Test case
     */
    @Test
    void createHousehold() {
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        householdDTO.setId(Constants.MEMBER_ID);
        Group g = new Group();
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(householdService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        // Mock the behavior of the client search
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = new Bundle();
        bundle.setEntry(new ArrayList<>());
        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson),
                TestDataProvider.getHouseholdData());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        IUntypedQuery<IBaseBundle> mockClient = client.search();

        IQuery<RelatedPerson> resource = mockClient.forResource(any(Class.class));
        when(client.search()).thenReturn((mockClient));
        when(mockClient.forResource(any(Class.class))).thenReturn(resource);
        when(resource.where(any(ICriterion.class))).thenReturn(resource);
        when(resource.count(1)).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(fhirMapper.setGroup(any(), any())).thenReturn(g);
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);
        Map<String, List<String>> mapValue = new HashMap<>();
        mapValue.put(String.valueOf(ResourceType.Group), List.of(TestConstants.TWO_STR));

        when(fhirUtils.getFhirIdsFromResponse(fhirResponse)).thenReturn(mapValue);
        HouseholdDTO response = householdService.createHousehold(householdDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void getHouseholdById() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(householdService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        HouseholdDTO householdDto = TestDataProvider.getHouseholdData();
        Bundle bundle = new Bundle();
        bundle.setEntry(new ArrayList<>());
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<RelatedPerson> resource = mockClient.forResource(any(Class.class));
        when(client.search()).thenReturn((mockClient));
        when(mockClient.forResource(any(Class.class))).thenReturn(resource);
        when(resource.where(any(ICriterion.class))).thenReturn(resource);
        when(resource.count(1)).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);
        when(fhirMapper.toHousehold(new Group(), new HouseholdDTO())).thenReturn(householdDto);
        HouseholdDTO response = householdService.getHousehold(TestConstants.ONE_STR);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void createHouseholdMember() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(householdService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        bundle.setEntry(new ArrayList<>());
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<RelatedPerson> resource = mockClient.forResource(any(Class.class));
        when(client.search()).thenReturn((mockClient));
        when(mockClient.forResource(any(Class.class))).thenReturn(resource);
        when(resource.where(any(ICriterion.class))).thenReturn(resource);
        when(resource.count(1)).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);
        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson),
                householdMemberDTO);
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);
        Map<String, List<String>> responseMap = new HashMap<>();
        responseMap.put(String.valueOf(ResourceType.RelatedPerson), List.of(TestConstants.TWO_STR));
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(responseMap);
        HouseholdMemberDTO response = householdService.createHouseholdMember(householdMemberDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void updateHousehold() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(householdService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        householdDTO.setId(TestConstants.UNIQUE_ID);
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Bundle groupValue = new Bundle();
        groupValue.setEntry(new ArrayList<>());
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<RelatedPerson> resource = mockClient.forResource(any(Class.class));
        when(client.search()).thenReturn((mockClient));
        when(mockClient.forResource(any(Class.class))).thenReturn(resource);
        when(resource.count(1)).thenReturn(resource);
        when(resource.where(any(ICriterion.class))).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);
        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson),
                householdDTO);
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);
        Map<String, List<String>> responseMap = new HashMap<>();
        responseMap.put(String.valueOf(ResourceType.Group), List.of(TestConstants.TWO_STR));
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(responseMap);
        HouseholdDTO response = householdService.updateHousehold(householdDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void updateHouseholdMember() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(householdService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId(TestConstants.UNIQUE_ID);
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Bundle bundleResponse = new Bundle();
        bundleResponse.setEntry(new ArrayList<>());
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<RelatedPerson> resource = mockClient.forResource(any(Class.class));
        when(client.search()).thenReturn((mockClient));
        when(mockClient.forResource(any(Class.class))).thenReturn(resource);
        when(resource.count(1)).thenReturn(resource);
        when(resource.where(any(ICriterion.class))).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);
        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson),
                householdMemberDTO);
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(responseEntity);
        Map<String, List<String>> responseMap = new HashMap<>();
        responseMap.put(String.valueOf(ResourceType.RelatedPerson), List.of(TestConstants.TWO_STR));
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(responseMap);
        HouseholdMemberDTO response = householdService.updateHouseholdMember(householdMemberDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void getHouseholdByMemberPatientId() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(householdService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        // Mock the behavior of the client search
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = new Bundle();
        Group group = new Group();
        bundle.setEntry(List.of(new Bundle.BundleEntryComponent().setResource(group),
                new Bundle.BundleEntryComponent().setResource(new RelatedPerson())));
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<IBaseBundle> resource = mockClient.byUrl(TestConstants.FHIR_SERVER_URL);
        when(client.search()).thenReturn((mockClient));
        when(mockClient.byUrl(any())).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);

        Bundle bundlePerson = new Bundle();
        bundlePerson.setEntry(List.of(new Bundle.BundleEntryComponent().setResource(new RelatedPerson())));
        IUntypedQuery<IBaseBundle> mockClientPerson = client.search();
        IQuery<IBaseBundle> resourcePerson = mockClient.byUrl(TestConstants.FHIR_SERVER_URL);
        when(client.search()).thenReturn((mockClientPerson));
        when(mockClientPerson.forResource(any(Class.class))).thenReturn(resourcePerson);
        when(resourcePerson.count(0)).thenReturn(resourcePerson);
        when(resourcePerson.where(any(ICriterion.class))).thenReturn(resourcePerson);
        when(resourcePerson.returnBundle(any(Class.class)).execute()).thenReturn(bundle);
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        HouseholdDTO response = householdService.getHouseholdByMemberPatientId(TestConstants.UNIQUE_ID, List.of());
        TestDataProvider.cleanUp();

    }

}