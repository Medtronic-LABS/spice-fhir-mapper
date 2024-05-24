package com.mdtlabs.coreplatform.fhirmapper.user.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.ICriterion;
import ca.uhn.fhir.rest.gclient.IQuery;
import ca.uhn.fhir.rest.gclient.IUntypedQuery;
import org.hl7.fhir.instance.model.api.IBaseBundle;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Practitioner;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;

/**
 * <p>
 * UserServiceImplTest class used to test all possible positive
 * and negative cases for all methods and conditions used in UserServiceImpl class.
 * </p>
 *
 * @author Ragul Venkatesan
 * @since Mar 11, 2024
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceImplTest {

    @Mock
    FhirUtils fhirUtils;

    @Mock
    RestApiUtil restApiUtil;

    @InjectMocks
    UserServiceImpl userService;

    @Test
    void createUser() {
        UserRequestDTO userDTO = TestDataProvider.getUserRequestDTO();
        ReflectionTestUtils.setField(userService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);

        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.UNIQUE_ID);
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);

        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.Practitioner),
                TestDataProvider.getUserRequestDTO());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(Map.of(String.valueOf(ResourceType.Practitioner),
                List.of(TestConstants.ONE_TWO_THREE, TestConstants.TWO_THREE_FOUR)));
        UserRequestDTO response = userService.createUser(userDTO);
        Assertions.assertNotNull(response);
        userDTO.setGender(null);
        UserRequestDTO responseForGender = userService.createUser(userDTO);
        Assertions.assertNotNull(responseForGender);
        Assertions.assertEquals(TestConstants.ONE_TWO_THREE, response.getFhirId());
        TestDataProvider.cleanUp();
    }

    @Test
    void createOrganization() {
        HealthFacilityRequestDTO healthFacilityRequestDTO = TestDataProvider.getHealthFacilityRequestDTO();
        healthFacilityRequestDTO.setUsers(List.of(TestDataProvider.getUserRequestDTO()));
        Map<String, List<String>> fhirIdResponse = new HashMap<>();
        fhirIdResponse.put(String.valueOf(ResourceType.Organization),
                List.of(TestConstants.ONE_TWO_THREE, TestConstants.TWO_THREE_FOUR));
        fhirIdResponse.put(String.valueOf(ResourceType.Practitioner), List.of(TestConstants.ONE_TWO_THREE_FOUR,
                TestConstants.TWO_THREE_FOUR_FIVE));
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(userService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.Organization),
                TestDataProvider.getHealthFacilityRequestDTO());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.UNIQUE_ID);
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(fhirIdResponse);
        HealthFacilityRequestDTO response = userService.createOrganization(healthFacilityRequestDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(TestConstants.ONE_TWO_THREE, response.getFhirId());
        TestDataProvider.cleanUp();
    }

    @Test
    void updateUser() {
        UserRequestDTO userDTO = TestDataProvider.getUserRequestDTO();
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(userService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = mock(Bundle.class);

        List<Bundle.BundleEntryComponent> theEntry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = mock(Bundle.BundleEntryComponent.class);
        bundleEntryComponent.setResource(new Practitioner());
        theEntry.add(bundleEntryComponent);
        bundle.setEntry(theEntry);
        when(bundle.getEntry()).thenReturn(theEntry);
        when(bundle.getEntryFirstRep()).thenReturn(bundleEntryComponent);
        when(bundleEntryComponent.getResource()).thenReturn(new Practitioner());
        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.Practitioner),
                TestDataProvider.getUserRequestDTO());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        IUntypedQuery<IBaseBundle> mockClient = mock(IUntypedQuery.class);
//        IQuery<Bundle> resource = mockClient.forResource(any(Class.class));
        IQuery<Bundle> resource = mock(IQuery.class);
        when(client.search()).thenReturn((mockClient));
        when(mockClient.forResource(any(Class.class))).thenReturn(resource);
        when(resource.where(any(ICriterion.class))).thenReturn(resource);
        when(resource.returnBundle(any(Class.class))).thenReturn(resource);
        when(resource.execute()).thenReturn(bundle);
//        when(client.search()).thenReturn((mockClient));
//        when(mockClient.forResource(any(Class.class))).thenReturn(resource);
//        when(resource.where(any(ICriterion.class)).and(any(ICriterion.class))).thenReturn(resource);
//        when(resource.returnBundle(any(Class.class))).thenReturn(resource);
//        when(resource.execute()).thenReturn(bundle);
        Bundle.BundleEntryComponent bundleEntry = mock(Bundle.BundleEntryComponent.class);
        when(bundle.getEntryFirstRep()).thenReturn(bundleEntry);
        when(bundleEntry.getResource()).thenReturn(new Practitioner());


        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(fhirUtils.getIdFromHistoryUrl(any())).thenReturn(TestConstants.UNIQUE_ID);
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(Map.of(String.valueOf(ResourceType.Practitioner),
                List.of(TestConstants.ONE_TWO_THREE, TestConstants.TWO_THREE_FOUR)));
        UserRequestDTO response = userService.updateUser(userDTO);
        Assertions.assertNotNull(response);
        userDTO.setGender(null);
        UserRequestDTO responseForGender = userService.updateUser(userDTO);
        Assertions.assertNotNull(responseForGender);
        TestDataProvider.cleanUp();
    }

    @Test
    void updateOrganization() {
        HealthFacilityRequestDTO healthFacilityRequestDTO = TestDataProvider.getHealthFacilityRequestDTO();
        Map<String, List<String>> fhirIdResponse = new HashMap<>();
        fhirIdResponse.put(String.valueOf(ResourceType.Organization),
                List.of(TestConstants.ONE_TWO_THREE, TestConstants.TWO_THREE_FOUR));
        fhirIdResponse.put(String.valueOf(ResourceType.Organization), List.of(TestConstants.ONE_TWO_THREE_FOUR,
                TestConstants.TWO_THREE_FOUR_FIVE));
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(userService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = mock(Bundle.class);
        List<Bundle.BundleEntryComponent> theEntry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = mock(Bundle.BundleEntryComponent.class);
        bundleEntryComponent.setResource(new Organization());
        theEntry.add(bundleEntryComponent);
        bundle.setEntry(theEntry);
//        when(bundle.getEntry()).thenReturn(theEntry);
//        when(bundle.getEntryFirstRep()).thenReturn(bundleEntryComponent);
//        when(bundleEntryComponent.getResource()).thenReturn(new Organization());
        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.Organization),
                TestDataProvider.getHealthFacilityRequestDTO());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        IUntypedQuery<IBaseBundle> mockClient = mock(IUntypedQuery.class);
        IQuery<Bundle> resource = mock(IQuery.class);
        when(client.search()).thenReturn((mockClient));
        when(mockClient.forResource(any(Class.class))).thenReturn(resource);
        when(resource.where(any(ICriterion.class))).thenReturn(resource);
        when(resource.returnBundle(any(Class.class))).thenReturn(resource);
        when(resource.execute()).thenReturn(bundle);
//        Bundle.BundleEntryComponent bundleEntry = mock(Bundle.BundleEntryComponent.class);
        when(bundle.getEntryFirstRep()).thenReturn(bundleEntryComponent);
        when(bundleEntryComponent.getResource()).thenReturn(new Organization());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(fhirUtils.getIdFromHistoryUrl(any())).thenReturn(TestConstants.UNIQUE_ID);
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(fhirIdResponse);
        HealthFacilityRequestDTO response = userService.updateOrganization(healthFacilityRequestDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(TestConstants.ONE_TWO_THREE, response.getFhirId());
        TestDataProvider.cleanUp();
    }
}