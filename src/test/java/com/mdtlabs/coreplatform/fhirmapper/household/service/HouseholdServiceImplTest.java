package com.mdtlabs.coreplatform.fhirmapper.household.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.hl7.fhir.r4.model.Address;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Device;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.StringType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.common.CodeDetailsConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MemberFhirLookupDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.household.service.impl.HouseholdServiceImpl;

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

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private FhirMapper fhirMapper;

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private FhirBundlePoster fhirBundlePoster;

    @InjectMocks
    private HouseholdServiceImpl householdService;

    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;

    @Mock
    private FhirAssessmentMapper fhirAssessmentMapper;

    private static final String HOUSEHOLD_ID_TEST = "1036645";
    private static final String LOCATION_ID_TEST = "1036642";
    private static final String MEMBER_ID_TEST = "1036643";
    private static final String STALE_MEMBER_ID_TEST = "999";
    private static final String PATIENT_ID_TEST = "039014237358523";

    @BeforeEach
    @SuppressWarnings("unchecked")
    void clearMemberDiscoveryCache() {
        Object cache = ReflectionTestUtils.getField(householdService, "memberDiscoveryCache");
        if (cache instanceof Map<?, ?> map) {
            ((Map<Object, Object>) map).clear();
        }
    }

    /**
     * UHIS-3362: a household number sent by the caller is saved as is; only a request without one
     * is numbered from the village household sequence.
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"HH47", "H0123"})
    void createHousehold(String sentHouseholdNo) {
        //given
        TestDataProvider.init();
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        HouseholdDTO householdDTO = new HouseholdDTO();
//        householdDTO.setId(TestConstants.STRING_THREE);
        householdDTO.setName(TestConstants.NAME);
        householdDTO.setNoOfPeople(TestConstants.INT_THREE);
        householdDTO.setHouseholdNo(sentHouseholdNo);
        householdDTO.setVillage(TestConstants.NAME);
        householdDTO.setLatitude(TestConstants.ONE_DOUBLE);
        householdDTO.setLongitude(TestConstants.ONE_DOUBLE);
        householdDTO.setVillageId(TestConstants.STRING_THREE);
        householdDTO.setProvenance(TestDataProvider.getProvenance());
        HouseholdMemberDTO householdMember = new HouseholdMemberDTO();
        householdMember.setId(TestConstants.STRING_THREE);
        householdMember.setProvenance(TestDataProvider.getProvenance());
        householdMember.setVillageId(TestConstants.TWO);
        householdMember.setId(TestConstants.TWO_STR);

        HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
        householdMemberDTO.setName(TestConstants.NAME);
        householdMemberDTO.setRelationship(TestConstants.NAME);
        householdMemberDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        householdMemberDTO.setGender(TestConstants.MALE);
        householdMemberDTO.setDateOfBirth(new Date());
        householdMemberDTO.setPhoneNumber(TestConstants.PHONE_NUMBER);
        householdMemberDTO.setPatientId(TestConstants.STRING_THREE);
        householdMemberDTO.setVillageId(TestConstants.LONG_THREE);
        householdMemberDTO.setHouseholdId(TestConstants.STRING_THREE);
        householdMemberDTO.setId(TestConstants.STRING_THREE);
        householdMemberDTO.setProvenance(TestDataProvider.getProvenance());
        householdMemberDTO.setId(TestConstants.STRING_THREE);

        householdDTO.setHouseholdMembers(List.of(householdMemberDTO, householdMember));

        Coding coding = new Coding();
        coding.setCode("isHandWashingFacility");
        coding.setSystem("http://mdtlabs.com/fhir/");
        coding.setDisplay("Owns hand washing facility with soap?");

        CodeableConcept codeableConcept = new CodeableConcept();
        codeableConcept.addCoding(coding);
        codeableConcept.setText(CodeDetailsConstants.OWNED_HAND_WASHING_FACILITY_WITH_SOAP);

        Group.GroupCharacteristicComponent characteristicComponent = new Group.GroupCharacteristicComponent();
        characteristicComponent.setCode(codeableConcept);
        characteristicComponent.getValueCodeableConcept().addCoding(new Coding(FhirIdentifierConstants.FHIR_YES_NO_CODE,Constants.YES_CODE,Constants.YES));
        characteristicComponent.getValueCodeableConcept().setText(Constants.YES);

        Group group = new Group();
        group.setActive(Boolean.TRUE);
        group.setName(householdDTO.getName());
        group.setType(Group.GroupType.PERSON);
        group.setActual(Boolean.TRUE);
        group.setQuantity(householdDTO.getNoOfPeople());
        group.addIdentifier().setSystem(FhirIdentifierConstants.HOUSEHOLD_NO_SYSTEM_URL)
                .setValue(householdDTO.getHouseholdNo());
        group.addIdentifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)
                .setValue(householdDTO.getVillageId());
        group.getCharacteristic().add(characteristicComponent);
        Bundle groupBundle = new Bundle();
        groupBundle.addEntry()
                .setResource(group)
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, TestConstants.TWO_STR))
                .setMethod(Bundle.HTTPVerb.PUT);

        Address address = new Address();
        address.setCity(householdDTO.getVillage());
        address.setText(TestConstants.NAME);

        Location location = new Location();
        location.setName(householdDTO.getName());
        location.getPosition().setLatitude(householdDTO.getLatitude());
        location.getPosition().setLongitude(householdDTO.getLongitude());
        location.setAddress(address);

        Device device = new Device();
        device.addIdentifier().setSystem(FhirIdentifierConstants.PHONE_TYPE_SYSTEM_URL)
                .setValue(TestConstants.PHONE_NUMBER);

        HumanName name = new HumanName();
        name.setText(householdMemberDTO.getName());

        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setName(List.of(name));
        relatedPerson.setPatient(new Reference(householdMemberDTO.getPatientReference()));
        relatedPerson.setGender(Enumerations.AdministrativeGender.fromCode(TestConstants.MALE));
        relatedPerson.setActive(true);
        relatedPerson.setBirthDate(new Date());
        Bundle relaterPersonBundle = new Bundle();
        relaterPersonBundle.addEntry()
                .setResource(relatedPerson)
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, TestConstants.TWO_STR))
                .setMethod(Bundle.HTTPVerb.PUT);
        Map<String, List<String>> response = new HashMap<>();
        response.put("Group", List.of(TestConstants.ONE_STR, TestConstants.TWO_STR));
        response.put(String.valueOf(ResourceType.Location), List.of(TestConstants.TWO_STR));

        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson),
                householdMemberDTO);
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        responseEntity.getBody().setId(TestConstants.STRING_THREE);

        List<String> ids = new ArrayList<>();
        ids.add(householdDTO.getId());

        List<String> memberIds = new ArrayList<>();
        memberIds.add(householdMemberDTO.getId());

        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();

        HealthFacilityRequestDTO healthFacilityRequestDTO = new HealthFacilityRequestDTO();
        Chiefdom chiefdom = new Chiefdom();
        chiefdom.setCode(TestConstants.TWO_STR);
        healthFacilityRequestDTO.setChiefdom(chiefdom);

        //when
        TestDataProvider.getStaticMock();
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.UNIQUE_ID);
        when(fhirMapper.setGroup(any(), any())).thenReturn(group);
        when(adminServiceApiInterface.getHouseholdSequenceByVillageId(eq(TestConstants.BEARER_TEST), eq(TestConstants.ADMIN), any(SearchRequestDTO.class))).thenReturn(1l);
        when(fhirMapper.setLocation(new Location(), householdDTO)).thenReturn(location);
        doNothing().when(fhirUtils).setBundle("",
                "", Bundle.HTTPVerb.POST, location, bundle,
                householdDTO.getProvenance());
        when(fhirMapper.setDeviceEntity(householdDTO, new Device())).thenReturn(device);
        doNothing().when(fhirUtils).setBundle("", "", Bundle.HTTPVerb.POST, device, bundle, householdDTO.getProvenance());
        when(fhirMapper.setRelatedPerson(any(), any(), any())).thenReturn(relatedPerson);
        doNothing().when(fhirMapper).setGroupCharacteristicComponent(any(), any(), any());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest("fhirServerUrl", new HttpEntity<>(bundleDto, headers))).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(fhirResponse)).thenReturn(new HashMap<>());
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_HOUSEHOLD_PARAMS, String.join(Constants.COMMA, ids), ids.size()))).thenReturn(bundle);
        when(restApiUtil.getBatchRequest(eq(String.format(Constants.GET_HOUSEHOLD_PARAMS, String.join(Constants.COMMA, ids), ids.size())), any())).thenReturn(bundle);
        when(adminServiceApiInterface.getHealthFacilityByFhirId(any(), any(), any())).thenReturn(healthFacilityRequestDTO);
        when(adminServiceApiInterface.getVillageDetailsByVillageId(any(), any(), any())).thenReturn(TestDataProvider.getVillageDTO());
        when(restApiUtil.getBatchRequestForCurrentUser("RelatedPerson?_id=2&_count=1")).thenReturn(relaterPersonBundle);
        when(restApiUtil.getBatchRequestForCurrentUser("RelatedPerson?_id=3&_count=1")).thenReturn(relaterPersonBundle);
        when(restApiUtil.getBatchRequestForCurrentUser("RelatedPerson?_id=3,2&_count=2")).thenReturn(relaterPersonBundle);
        when(restApiUtil.getBatchRequestForCurrentUser("RelatedPerson?_id=null,null&_count=2")).thenReturn(relaterPersonBundle);
        when(restApiUtil.getBatchRequestForCurrentUser("Group?_id=1&_count=1")).thenReturn(groupBundle);
        when(restApiUtil.getBatchRequestForCurrentUser("RelatedPerson?_id=null,urn:uuid:Locationabcd-efgh-ijkl-mnop&_count=2")).thenReturn(relaterPersonBundle);
        when(restApiUtil.getBatchRequest(eq("RelatedPerson?_id=2&_count=1"), any())).thenReturn(relaterPersonBundle);
        when(restApiUtil.getBatchRequest(eq("RelatedPerson?_id=3&_count=1"), any())).thenReturn(relaterPersonBundle);
        when(restApiUtil.getBatchRequest(eq("RelatedPerson?_id=3,2&_count=2"), any())).thenReturn(relaterPersonBundle);
        when(restApiUtil.getBatchRequest(eq("RelatedPerson?_id=null,null&_count=2"), any())).thenReturn(relaterPersonBundle);
        when(restApiUtil.getBatchRequest(eq("Group?_id=1&_count=1"), any())).thenReturn(groupBundle);
        when(restApiUtil.getBatchRequest(eq("RelatedPerson?_id=null,urn:uuid:Locationabcd-efgh-ijkl-mnop&_count=2"), any())).thenReturn(relaterPersonBundle);

        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(response);

        //then
        HouseholdDTO created = householdService.createHousehold(householdDTO);
        TestDataProvider.cleanUp();
        boolean sentNumber = sentHouseholdNo != null && !sentHouseholdNo.isBlank();
        Assertions.assertEquals(sentNumber ? sentHouseholdNo : TestConstants.ONE_STR, created.getHouseholdNo());
        verify(adminServiceApiInterface, times(sentNumber ? 0 : 1))
                .getHouseholdSequenceByVillageId(eq(TestConstants.BEARER_TEST), eq(TestConstants.ADMIN), any(SearchRequestDTO.class));
    }

    @Test
    void getHousehold() {
        //given
        List<String> groupIds = new ArrayList<>();
        groupIds.add(TestConstants.STRING_THREE);

        Bundle bundle = new Bundle();

        Coding coding = new Coding();
        coding.setCode("isHandWashingFacility");
        coding.setSystem("http://mdtlabs.com/fhir/");
        coding.setDisplay("Owns hand washing facility with soap?");

        CodeableConcept codeableConcept = new CodeableConcept();
        codeableConcept.addCoding(coding);
        codeableConcept.setText(CodeDetailsConstants.OWNED_HAND_WASHING_FACILITY_WITH_SOAP);

        Group.GroupCharacteristicComponent characteristicComponent = new Group.GroupCharacteristicComponent();
        characteristicComponent.setCode(codeableConcept);
        characteristicComponent.getValueCodeableConcept().addCoding(new Coding(FhirIdentifierConstants.FHIR_YES_NO_CODE,Constants.YES_CODE,Constants.YES));
        characteristicComponent.getValueCodeableConcept().setText(Constants.YES);

        Group group = new Group();
        group.setActive(Boolean.TRUE);
        group.setName(TestConstants.NAME);
        group.setType(Group.GroupType.PERSON);
        group.setActual(Boolean.TRUE);
        group.setQuantity(TestConstants.INT_THREE);
        group.addIdentifier().setSystem(FhirIdentifierConstants.HOUSEHOLD_NO_SYSTEM_URL)
                .setValue(TestConstants.TWO_STR);
        group.addIdentifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)
                .setValue(TestConstants.TWO_STR);
        group.getCharacteristic().add(characteristicComponent);

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(group);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_HOUSEHOLD_PARAMS, String.join(Constants.COMMA, groupIds), groupIds.size()))).thenReturn(bundle);
        when(fhirMapper.toHousehold(group, new HouseholdDTO())).thenReturn(any());

        //then
        HouseholdDTO response = householdService.getHousehold(TestConstants.STRING_THREE);
        Assertions.assertNotNull(response);
    }

    @Test
    void createHouseholdMember() {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        TestDataProvider.init();
        HouseholdDTO householdDTO = new HouseholdDTO();
        householdDTO.setId(TestConstants.STRING_THREE);
        householdDTO.setName(TestConstants.NAME);
        householdDTO.setNoOfPeople(TestConstants.INT_THREE);
        householdDTO.setHouseholdNo(TestConstants.STRING_THREE);
        householdDTO.setVillage(TestConstants.NAME);
        householdDTO.setLatitude(TestConstants.ONE_DOUBLE);
        householdDTO.setLongitude(TestConstants.ONE_DOUBLE);
        householdDTO.setVillageId(TestConstants.STRING_THREE);
        householdDTO.setProvenance(TestDataProvider.getProvenance());

        HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
        householdMemberDTO.setName(TestConstants.NAME);
        householdMemberDTO.setRelationship(TestConstants.NAME);
        householdMemberDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        householdMemberDTO.setGender(TestConstants.MALE);
        householdMemberDTO.setDateOfBirth(new Date());
        householdMemberDTO.setPhoneNumber(TestConstants.PHONE_NUMBER);
        householdMemberDTO.setPatientId(TestConstants.STRING_THREE);
        householdMemberDTO.setVillageId(TestConstants.LONG_THREE);
        householdMemberDTO.setHouseholdId(TestConstants.STRING_THREE);
        householdMemberDTO.setId(TestConstants.STRING_THREE);
        householdMemberDTO.setProvenance(TestDataProvider.getProvenance());

        householdDTO.setHouseholdMembers(List.of(householdMemberDTO));

        Coding coding = new Coding();
        coding.setCode("isHandWashingFacility");
        coding.setSystem("http://mdtlabs.com/fhir/");
        coding.setDisplay("Owns hand washing facility with soap?");

        CodeableConcept codeableConcept = new CodeableConcept();
        codeableConcept.addCoding(coding);
        codeableConcept.setText(CodeDetailsConstants.OWNED_HAND_WASHING_FACILITY_WITH_SOAP);

        Group.GroupCharacteristicComponent characteristicComponent = new Group.GroupCharacteristicComponent();
        characteristicComponent.setCode(codeableConcept);
        characteristicComponent.getValueCodeableConcept().addCoding(new Coding(FhirIdentifierConstants.FHIR_YES_NO_CODE,Constants.YES_CODE,Constants.YES));
        characteristicComponent.getValueCodeableConcept().setText(Constants.YES);

        Group group = new Group();
        group.setActive(Boolean.TRUE);
        group.setName(householdDTO.getName());
        group.setType(Group.GroupType.PERSON);
        group.setActual(Boolean.TRUE);
        group.setQuantity(householdDTO.getNoOfPeople());
        group.addIdentifier().setSystem(FhirIdentifierConstants.HOUSEHOLD_NO_SYSTEM_URL)
                .setValue(householdDTO.getHouseholdNo());
        group.addIdentifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)
                .setValue(householdDTO.getVillageId());
        group.getCharacteristic().add(characteristicComponent);
        Bundle groupBundle = new Bundle();
        groupBundle.addEntry()
                .setResource(group)
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, TestConstants.TWO_STR))
                .setMethod(Bundle.HTTPVerb.PUT);
        HealthFacilityRequestDTO healthFacilityRequestDTO = new HealthFacilityRequestDTO();
        Chiefdom chiefdom = new Chiefdom();
        chiefdom.setCode(TestConstants.TWO_STR);
        healthFacilityRequestDTO.setChiefdom(chiefdom);

        List<String> ids = new ArrayList<>();
        ids.add(householdMemberDTO.getHouseholdId());

        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson),
                householdMemberDTO);

        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);

        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setId(householdMemberDTO.getId());
        relatedPerson.setName(List.of(new HumanName().setText(householdMemberDTO.getName())));
        Bundle memberBundle = new Bundle();
        memberBundle.addEntry().setResource(relatedPerson);

        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest("fhirServerUrl", new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(
                responseEntity);
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_HOUSEHOLD_PARAMS, String.join(Constants.COMMA, ids), ids.size()))).thenReturn(groupBundle);
        when(restApiUtil.getBatchRequest(eq(String.format(Constants.GET_HOUSEHOLD_PARAMS, String.join(Constants.COMMA, ids), ids.size())), any())).thenReturn(groupBundle);
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.HOUSEHOLD_MEMBER_LIST, householdMemberDTO.getId(), 1))).thenReturn(memberBundle);
        when(restApiUtil.getBatchRequest(eq(String.format(Constants.HOUSEHOLD_MEMBER_LIST, householdMemberDTO.getId(), 1)), any())).thenReturn(memberBundle);
        when(fhirUtils.getFhirIdsFromResponse(fhirResponse)).thenReturn(new HashMap<>());
        when(restApiUtil.getBatchRequestForCurrentUser("Group?_id=3&_count=1")).thenReturn(groupBundle);
        when(restApiUtil.getBatchRequest(eq("Group?_id=3&_count=1"), any())).thenReturn(groupBundle);
        when(fhirMapper.setRelatedPerson(any(), any(), any())).thenReturn(relatedPerson);
        when(adminServiceApiInterface.getHealthFacilityByFhirId(any(), any(), any())).thenReturn(healthFacilityRequestDTO);
        when(adminServiceApiInterface.getHouseholdSequenceByVillageId(eq(TestConstants.BEARER_TEST), eq(TestConstants.ADMIN), any(SearchRequestDTO.class))).thenReturn(1l);
        when(adminServiceApiInterface.getHealthFacilityByFhirId(any(), any(), any())).thenReturn(healthFacilityRequestDTO);
        when(adminServiceApiInterface.getVillageDetailsByVillageId(any(), any(), any())).thenReturn(TestDataProvider.getVillageDTO());

        HouseholdMemberDTO response = householdService.createHouseholdMember(householdMemberDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    /** A brand-new member (no id/householdId, so no existing record to preserve from) must carry a DOB. */
    @Test
    void createHouseholdMemberRejectsNullDateOfBirth() {
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setDateOfBirth(null);
        householdMemberDTO.setId(null);
        householdMemberDTO.setHouseholdId(null);
        householdMemberDTO.setProvenance(TestDataProvider.getProvenance());

        BadRequestException exception = Assertions.assertThrows(BadRequestException.class,
                () -> householdService.createHouseholdMember(householdMemberDTO));
        Assertions.assertEquals(1020, exception.getCode());
    }

    /**
     * An update to an existing member whose stored record also has no birthDate must still be
     * rejected - there's nothing to preserve, so this isn't a legitimate partial update.
     */
    @Test
    void updateHouseholdMemberRejectsNullDateOfBirthWhenExistingRecordHasNoneEither() {
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId(TestConstants.STRING_THREE);
        householdMemberDTO.setHouseholdId(null);
        householdMemberDTO.setDateOfBirth(null);
        householdMemberDTO.setProvenance(TestDataProvider.getProvenance());

        RelatedPerson existing = new RelatedPerson();
        existing.setId(householdMemberDTO.getId());
        Bundle memberBundle = new Bundle();
        memberBundle.addEntry().setResource(existing);
        List<String> ids = List.of(householdMemberDTO.getId());
        when(restApiUtil.getBatchRequest(eq(String.format(Constants.HOUSEHOLD_MEMBER_LIST,
                String.join(Constants.COMMA, ids), ids.size())), any())).thenReturn(memberBundle);

        BadRequestException exception = Assertions.assertThrows(BadRequestException.class,
                () -> householdService.updateHouseholdMember(householdMemberDTO));
        Assertions.assertEquals(1020, exception.getCode());
        verify(fhirMapper, never()).setRelatedPerson(any(), any(), any());
    }

    /**
     * UHIS-2102 follow-up: an update that omits dateOfBirth to preserve an already-stored value
     * must go through, not be rejected. FhirMapper#setRelatedPerson was built with preserve-on-null
     * semantics for exactly this case (e.g. a phone-number-only edit); the DOB check must honor it
     * instead of blocking every update that doesn't resend the member's DOB.
     */
    @Test
    void updateHouseholdMemberAllowsNullDateOfBirthWhenExistingRecordHasOne() {
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId(TestConstants.STRING_THREE);
        householdMemberDTO.setHouseholdId(null);
        householdMemberDTO.setDateOfBirth(null);
        householdMemberDTO.setProvenance(TestDataProvider.getProvenance());

        RelatedPerson existing = new RelatedPerson();
        existing.setId(householdMemberDTO.getId());
        existing.setBirthDate(new Date());
        Bundle memberBundle = new Bundle();
        memberBundle.addEntry().setResource(existing);
        List<String> ids = List.of(householdMemberDTO.getId());
        when(restApiUtil.getBatchRequest(eq(String.format(Constants.HOUSEHOLD_MEMBER_LIST,
                String.join(Constants.COMMA, ids), ids.size())), any())).thenReturn(memberBundle);
        when(fhirMapper.setRelatedPerson(any(), any(), any())).thenReturn(existing);
        Bundle patientBundle = new Bundle();
        patientBundle.setTotal(0);
        when(restApiUtil.getBatchRequest(eq(String.format(Constants.GET_PATIENT_BY_ID,
                FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, householdMemberDTO.getPatientId())), any()))
                .thenReturn(patientBundle);

        Assertions.assertDoesNotThrow(() -> householdService.updateHouseholdMember(householdMemberDTO));
        verify(fhirMapper).setRelatedPerson(eq(householdMemberDTO), eq(existing), any());
    }

    @Test
    void updateHousehold() {
        //given
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        HouseholdDTO householdDTO = new HouseholdDTO();
        householdDTO.setId(TestConstants.STRING_THREE);
        householdDTO.setName(TestConstants.NAME);
        householdDTO.setNoOfPeople(TestConstants.INT_THREE);
        householdDTO.setHouseholdNo(TestConstants.STRING_THREE);
        householdDTO.setVillage(TestConstants.NAME);
        householdDTO.setLatitude(TestConstants.ONE_DOUBLE);
        householdDTO.setLongitude(TestConstants.ONE_DOUBLE);
        householdDTO.setVillageId(TestConstants.STRING_THREE);
        householdDTO.setProvenance(TestDataProvider.getProvenance());

        HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
        householdMemberDTO.setName(TestConstants.NAME);
        householdMemberDTO.setRelationship(TestConstants.NAME);
        householdMemberDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        householdMemberDTO.setGender(TestConstants.MALE);
        householdMemberDTO.setDateOfBirth(new Date());
        householdMemberDTO.setPhoneNumber(TestConstants.PHONE_NUMBER);
        householdMemberDTO.setPatientId(TestConstants.STRING_THREE);
        householdMemberDTO.setVillageId(TestConstants.LONG_THREE);
        householdMemberDTO.setHouseholdId(TestConstants.STRING_THREE);
        householdMemberDTO.setId(TestConstants.STRING_THREE);
        householdMemberDTO.setProvenance(TestDataProvider.getProvenance());
        householdMemberDTO.setChildren(List.of());

        householdDTO.setHouseholdMembers(List.of(householdMemberDTO));

        Coding coding = new Coding();
        coding.setCode("isHandWashingFacility");
        coding.setSystem("http://mdtlabs.com/fhir/");
        coding.setDisplay("Owns hand washing facility with soap?");

        CodeableConcept codeableConcept = new CodeableConcept();
        codeableConcept.addCoding(coding);
        codeableConcept.setText(CodeDetailsConstants.OWNED_HAND_WASHING_FACILITY_WITH_SOAP);

        Group.GroupCharacteristicComponent characteristicComponent = new Group.GroupCharacteristicComponent();
        characteristicComponent.setCode(codeableConcept);
        characteristicComponent.getValueCodeableConcept().addCoding(new Coding(FhirIdentifierConstants.FHIR_YES_NO_CODE,Constants.YES_CODE,Constants.YES));
        characteristicComponent.getValueCodeableConcept().setText(Constants.YES);

        Group group = new Group();
        group.setActive(Boolean.TRUE);
        group.setName(householdDTO.getName());
        group.setType(Group.GroupType.PERSON);
        group.setActual(Boolean.TRUE);
        group.setQuantity(householdDTO.getNoOfPeople());
        group.addIdentifier().setSystem(FhirIdentifierConstants.HOUSEHOLD_NO_SYSTEM_URL)
                .setValue(householdDTO.getHouseholdNo());
        group.addIdentifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)
                .setValue(householdDTO.getVillageId());
        group.getCharacteristic().add(characteristicComponent);

        householdDTO.setId(TestConstants.STRING_THREE);
        List<String> ids = new ArrayList<>();
        ids.add(householdDTO.getId());

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(group);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson),
                householdMemberDTO);

        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        responseEntity.getBody().setId(TestConstants.STRING_THREE);
        TestDataProvider.init();

        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setFhirId("1234");

        HealthFacilityRequestDTO healthFacilityRequestDTO = new HealthFacilityRequestDTO();
        Chiefdom chiefdom = new Chiefdom("Chiefdom", "1234", 1l, 1l, 1l);
        healthFacilityRequestDTO.setChiefdom(chiefdom);
        //when
        TestDataProvider.getStaticMock();
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_HOUSEHOLD_PARAMS, String.join(Constants.COMMA, ids), ids.size()))).thenReturn(bundle);
        when(restApiUtil.getBatchRequest(eq(String.format(Constants.GET_HOUSEHOLD_PARAMS, String.join(Constants.COMMA, ids), ids.size())), any())).thenReturn(bundle);
        when(fhirMapper.setGroup(any(), any())).thenReturn(group);
        when(adminServiceApiInterface.getHealthFacilityByFhirId(eq(TestConstants.BEARER_TEST), eq(TestConstants.ADMIN), any(RequestDTO.class))).thenReturn(healthFacilityRequestDTO);
        when(adminServiceApiInterface.getMemberSequenceByVillageId(eq(TestConstants.BEARER_TEST), eq(TestConstants.ADMIN), any(SearchRequestDTO.class))).thenReturn(1l);
        when(adminServiceApiInterface.getVillageDetailsByVillageId(eq(TestConstants.BEARER_TEST), eq(TestConstants.ADMIN), any(SearchRequestDTO.class))).thenReturn(TestDataProvider.getVillageDTO());
        doNothing().when(fhirUtils).setBundle(StringUtil.concatString(String.valueOf(ResourceType.Group), Constants.FORWARD_SLASH,
                        householdDTO.getId()),
                Constants.EMPTY_SPACE,
                Bundle.HTTPVerb.PUT,
                group,
                bundle,
                householdDTO.getProvenance());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest("fhirServerUrl", new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(
                responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(fhirResponse)).thenReturn(new HashMap<>());

        Bundle memberBundleForUpdate = new Bundle();
        RelatedPerson rp = new RelatedPerson();
        rp.setId(householdMemberDTO.getId());
        rp.setName(List.of(new HumanName().setText(householdMemberDTO.getName())));
        memberBundleForUpdate.addEntry().setResource(rp);

        when(restApiUtil.getBatchRequestForCurrentUser(argThat(s -> s != null && s.contains("Group?_id")))).thenReturn(bundle);
        when(restApiUtil.getBatchRequestForCurrentUser(argThat(s -> s != null && s.contains("RelatedPerson?_id")))).thenReturn(memberBundleForUpdate);
        when(restApiUtil.getBatchRequest(argThat(s -> s != null && s.contains("Group?_id")), any())).thenReturn(bundle);
        when(restApiUtil.getBatchRequest(argThat(s -> s != null && s.contains("RelatedPerson?_id")), any())).thenReturn(memberBundleForUpdate);

        //then
        HouseholdDTO response = householdService.updateHousehold(householdDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(response);
        Assertions.assertEquals(response, householdDTO);
    }

    @Test
    void updateHouseholdKeepsSentMemberIdWhenPatientIdIsMissing() {
        HouseholdMemberDTO member = getExistingMemberForUpdate(null);
        HouseholdDTO householdDTO = getHouseholdForMemberIdTest(member);
        stubHouseholdUpdateWithLocationAndMember();

        HouseholdDTO response = householdService.updateHousehold(householdDTO);

        Assertions.assertEquals(MEMBER_ID_TEST, response.getHouseholdMembers().getFirst().getId());
        Assertions.assertEquals(HOUSEHOLD_ID_TEST, response.getHouseholdMembers().getFirst().getHouseholdId());
    }

    @Test
    void updateHouseholdStillResolvesMemberIdByPatientId() {
        HouseholdMemberDTO member = getExistingMemberForUpdate(PATIENT_ID_TEST);
        member.setId(STALE_MEMBER_ID_TEST);
        HouseholdDTO householdDTO = getHouseholdForMemberIdTest(member);
        stubHouseholdUpdateWithLocationAndMember();

        HouseholdDTO response = householdService.updateHousehold(householdDTO);

        Assertions.assertEquals(MEMBER_ID_TEST, response.getHouseholdMembers().getFirst().getId());
    }

    private HouseholdMemberDTO getExistingMemberForUpdate(String patientId) {
        HouseholdMemberDTO member = new HouseholdMemberDTO();
        member.setId(MEMBER_ID_TEST);
        member.setPatientId(patientId);
        member.setName(TestConstants.NAME);
        member.setDateOfBirth(new Date());
        member.setProvenance(TestDataProvider.getProvenance());
        return member;
    }

    private HouseholdDTO getHouseholdForMemberIdTest(HouseholdMemberDTO member) {
        HouseholdDTO householdDTO = new HouseholdDTO();
        householdDTO.setId(HOUSEHOLD_ID_TEST);
        householdDTO.setName(TestConstants.NAME);
        householdDTO.setProvenance(TestDataProvider.getProvenance());
        householdDTO.setHouseholdMembers(List.of(member));
        return householdDTO;
    }

    /**
     * Stored household Group as fhir-mapper creates it: a Location characteristic without a code and a
     * member characteristic whose code text is the member's patientId.
     */
    private void stubHouseholdUpdateWithLocationAndMember() {
        Group group = new Group();
        group.addCharacteristic().setValue(new Reference(StringUtil.concatString(
                String.valueOf(ResourceType.Location), Constants.FORWARD_SLASH, LOCATION_ID_TEST)));
        group.addCharacteristic().setCode(new CodeableConcept().setText(PATIENT_ID_TEST))
                .setValue(new Reference(StringUtil.concatString(
                        String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, MEMBER_ID_TEST)));
        Bundle groupBundle = new Bundle();
        groupBundle.addEntry().setResource(group);

        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setId(MEMBER_ID_TEST);
        Bundle memberBundle = new Bundle();
        memberBundle.addEntry().setResource(relatedPerson);

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Group?_id")), any()))
                .thenReturn(groupBundle);
        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("RelatedPerson?_id")), any()))
                .thenReturn(memberBundle);
        when(fhirMapper.setGroup(any(), any())).thenReturn(group);
        when(fhirBundlePoster.post(any(Bundle.class)))
                .thenReturn(new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK));
    }

    @Test
    void  updateHouseholdMember() {
        //given
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
        householdMemberDTO.setName(TestConstants.NAME);
        householdMemberDTO.setRelationship(TestConstants.NAME);
        householdMemberDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        householdMemberDTO.setGender(TestConstants.MALE);
        householdMemberDTO.setDateOfBirth(new Date());
        householdMemberDTO.setPhoneNumber(TestConstants.PHONE_NUMBER);
        householdMemberDTO.setPatientId(TestConstants.STRING_THREE);
        householdMemberDTO.setVillageId(TestConstants.LONG_THREE);
        householdMemberDTO.setHouseholdId(TestConstants.STRING_THREE);
        householdMemberDTO.setId(TestConstants.STRING_THREE);
        householdMemberDTO.setProvenance(TestDataProvider.getProvenance());

        HumanName name = new HumanName();
        name.setText(householdMemberDTO.getName());

        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setName(List.of(name));
        relatedPerson.setPatient(new Reference(householdMemberDTO.getPatientReference()));
        relatedPerson.setGender(Enumerations.AdministrativeGender.fromCode(TestConstants.MALE));
        relatedPerson.setActive(true);
        relatedPerson.setBirthDate(new Date());

        List<String> ids = new ArrayList<>();
        ids.add(householdMemberDTO.getId());

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(relatedPerson);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        Bundle groupBundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Group group = new Group();
        group.setId(householdMemberDTO.getHouseholdId());
        group.setCharacteristic(new ArrayList<>());
        groupBundle.addEntry().setResource(group);

        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson),
                householdMemberDTO);

        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        responseEntity.getBody().setId(TestConstants.STRING_THREE);


        //when
        List<String> householdIds = List.of(householdMemberDTO.getHouseholdId());
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_HOUSEHOLD_PARAMS, String.join(Constants.COMMA, householdIds), householdIds.size()))).thenReturn(groupBundle);
        when(restApiUtil.getBatchRequest(eq(String.format(Constants.GET_HOUSEHOLD_PARAMS, String.join(Constants.COMMA, householdIds), householdIds.size())), any())).thenReturn(groupBundle);
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.HOUSEHOLD_MEMBER_LIST, String.join(Constants.COMMA, ids), ids.size()))).thenReturn(bundle);
        when(restApiUtil.getBatchRequest(eq(String.format(Constants.HOUSEHOLD_MEMBER_LIST, String.join(Constants.COMMA, ids), ids.size())), any())).thenReturn(bundle);
        when(fhirMapper.setRelatedPerson(any(), any(), any())).thenReturn(relatedPerson);

        bundle.setTotal(0);
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_PATIENT_BY_ID, FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, householdMemberDTO.getPatientId()))).thenReturn(bundle);
        when(restApiUtil.getBatchRequest(eq(String.format(Constants.GET_PATIENT_BY_ID, FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, householdMemberDTO.getPatientId())), any())).thenReturn(bundle);
        doNothing().when(fhirUtils).setBundle("",
                "",
                Bundle.HTTPVerb.PUT,
                relatedPerson,
                bundle,
                householdMemberDTO.getProvenance());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest("fhirServerUrl", new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(
                responseEntity);

        //then
        HouseholdMemberDTO response = householdService.updateHouseholdMember(householdMemberDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void updateHouseholdMemberPassesPractitionerIdToPatientUpdate() {
        //given - patient lookup returns an existing patient (total > 0), so the updatePatient branch runs.
        //Regression for UHIS-1862: the practitioner id must come from provenance, never a hardcoded null.
        HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
        householdMemberDTO.setName(TestConstants.NAME);
        householdMemberDTO.setGender(TestConstants.MALE);
        householdMemberDTO.setDateOfBirth(new Date());
        householdMemberDTO.setPatientId(TestConstants.STRING_THREE);
        householdMemberDTO.setId(TestConstants.STRING_THREE);
        householdMemberDTO.setProvenance(TestDataProvider.getProvenance());

        HumanName name = new HumanName();
        name.setText(householdMemberDTO.getName());
        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setName(List.of(name));

        List<String> ids = List.of(householdMemberDTO.getId());
        Bundle memberBundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Bundle.BundleEntryComponent memberEntry = new Bundle.BundleEntryComponent();
        memberEntry.setResource(relatedPerson);
        memberBundle.addEntry(memberEntry);

        Patient patient = new Patient();
        patient.setId(TestConstants.STRING_THREE);
        Bundle patientBundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        patientBundle.addEntry().setResource(patient);
        patientBundle.setTotal(1);

        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.HOUSEHOLD_MEMBER_LIST,
                String.join(Constants.COMMA, ids), ids.size()))).thenReturn(memberBundle);
        when(restApiUtil.getBatchRequest(eq(String.format(Constants.HOUSEHOLD_MEMBER_LIST,
                String.join(Constants.COMMA, ids), ids.size())), any())).thenReturn(memberBundle);
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_PATIENT_BY_ID,
                FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, householdMemberDTO.getPatientId())))
                .thenReturn(patientBundle);
        when(restApiUtil.getBatchRequest(eq(String.format(Constants.GET_PATIENT_BY_ID,
                FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, householdMemberDTO.getPatientId())), any()))
                .thenReturn(patientBundle);
        when(fhirMapper.setRelatedPerson(any(), any(), any())).thenReturn(relatedPerson);
        when(restApiUtil.constructRequestEntity(any(Bundle.class)))
                .thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest("fhirServerUrl", new HttpEntity<>(bundleDto, headers)))
                .thenReturn(new ResponseEntity<>(TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                        String.valueOf(ResourceType.RelatedPerson), householdMemberDTO), HttpStatus.OK));
        when(fhirBundlePoster.post(any(Bundle.class)))
                .thenReturn(new ResponseEntity<>(TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                        String.valueOf(ResourceType.RelatedPerson), householdMemberDTO), HttpStatus.OK));

        //then
        householdService.updateHouseholdMember(householdMemberDTO);
        verify(fhirAssessmentMapper).setPatient(patient, householdMemberDTO,
                householdMemberDTO.getProvenance().getUserId());
    }

    @Test
    void getHouseholdByMemberPatientId() {
        //given
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        HouseholdDTO householdDTO = new HouseholdDTO();
        householdDTO.setId(TestConstants.STRING_THREE);
        householdDTO.setName(TestConstants.NAME);
        householdDTO.setNoOfPeople(TestConstants.INT_THREE);
        householdDTO.setHouseholdNo(TestConstants.STRING_THREE);
        householdDTO.setVillage(TestConstants.NAME);
        householdDTO.setLatitude(TestConstants.ONE_DOUBLE);
        householdDTO.setLongitude(TestConstants.ONE_DOUBLE);
        householdDTO.setVillageId(TestConstants.STRING_THREE);
        householdDTO.setProvenance(TestDataProvider.getProvenance());

        HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
        householdMemberDTO.setName(TestConstants.NAME);
        householdMemberDTO.setRelationship(TestConstants.NAME);
        householdMemberDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        householdMemberDTO.setGender(TestConstants.MALE);
        householdMemberDTO.setDateOfBirth(new Date());
        householdMemberDTO.setPhoneNumber(TestConstants.PHONE_NUMBER);
        householdMemberDTO.setPatientId(TestConstants.STRING_THREE);
        householdMemberDTO.setVillageId(TestConstants.LONG_THREE);
        householdMemberDTO.setHouseholdId(TestConstants.STRING_THREE);
        householdMemberDTO.setId(TestConstants.STRING_THREE);

        Coding coding = new Coding();
        coding.setCode("isHandWashingFacility");
        coding.setSystem("http://mdtlabs.com/fhir/");
        coding.setDisplay("Owns hand washing facility with soap?");

        CodeableConcept codeableConcept = new CodeableConcept();
        codeableConcept.addCoding(coding);
        codeableConcept.setText(CodeDetailsConstants.OWNED_HAND_WASHING_FACILITY_WITH_SOAP);

        Group.GroupCharacteristicComponent characteristicComponent = new Group.GroupCharacteristicComponent();
        characteristicComponent.setCode(codeableConcept);
        characteristicComponent.getValueCodeableConcept().addCoding(new Coding(FhirIdentifierConstants.FHIR_YES_NO_CODE,Constants.YES_CODE,Constants.YES));
        characteristicComponent.getValueCodeableConcept().setText(Constants.YES);

        householdDTO.setHouseholdMembers(List.of(householdMemberDTO));
        Group group = new Group();
        group.setActive(Boolean.TRUE);
        group.setName(householdDTO.getName());
        group.setType(Group.GroupType.PERSON);
        group.setActual(Boolean.TRUE);
        group.setQuantity(householdDTO.getNoOfPeople());
        group.addIdentifier().setSystem(FhirIdentifierConstants.HOUSEHOLD_NO_SYSTEM_URL)
                .setValue(householdDTO.getHouseholdNo());
        group.addIdentifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)
                .setValue(householdDTO.getVillageId());
        group.getCharacteristic().add(characteristicComponent);

        List<String> ids = new ArrayList<>();
        ids.add(householdMemberDTO.getId());

        List<String> householdMemberIds = new ArrayList<>();
        householdMemberIds.add(householdMemberDTO.getId());

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(group);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_GROUP_BY_MEMBER_ID_PARAM, householdMemberDTO.getId()))).thenReturn(bundle);
        when(fhirMapper.toHousehold(group, new HouseholdDTO())).thenReturn(any());
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.HOUSEHOLD_MEMBER_LIST, String.join(Constants.COMMA,
                householdMemberIds), householdMemberIds.size()))).thenReturn(bundle);

        //then
        HouseholdDTO response = householdService.getHouseholdByMemberPatientId(householdMemberDTO.getId(), List.of());
        Assertions.assertNotNull(response);
    }

    @Test
    void getHouseholdById() {
        //given
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        Group group = new Group();
        group.setActive(Boolean.TRUE);
        group.setType(Group.GroupType.PERSON);
        group.setActual(Boolean.TRUE);

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(group);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);
        List<String> groupIds = List.of(TestConstants.STRING_THREE);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(
                String.format(Constants.GET_HOUSEHOLD_PARAMS, String.join(Constants.COMMA, groupIds), groupIds.size()))).thenReturn(bundle);
        doNothing().when(fhirMapper).mapHousehold(new HouseholdDTO(), group);

        //then
        HouseholdDTO response = householdService.getHouseholdById(TestConstants.STRING_THREE);
        Assertions.assertNotNull(response);
    }

    @Test
    void getRelatedPersonByPatientId() {
        //given
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        HumanName name = new HumanName();
        name.setText(TestConstants.NAME);
        name.setPrefix(List.of(new StringType(TestConstants.FIRST_NAME)));

        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setName(List.of(name));
        relatedPerson.setPatient(new Reference(TestConstants.PATIENT_REFERENCE));
        relatedPerson.setGender(Enumerations.AdministrativeGender.fromCode(TestConstants.MALE));
        relatedPerson.setActive(true);
        relatedPerson.setBirthDate(new Date());

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(relatedPerson);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_HOUSEHOLD_MEMBER_PARAMS, FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, TestConstants.STRING_THREE))).thenReturn(bundle);

        //then
        RelatedPerson response = householdService.getRelatedPersonByPatientId(TestConstants.STRING_THREE);
        Assertions.assertNotNull(response);
    }

    @Test
    void getRelatedPersonCountByHouseholdId() {
        //given
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        bundle.setTotal(TestConstants.INT_ONE);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(StringUtil.concatString(StringUtil.concatString(String.format(Constants.GET_HOUSEHOLD_MEMBER_PARAMS,
                FhirIdentifierConstants.HOUSEHOLD_ID_SYSTEM_URL, TestConstants.STRING_THREE))))).thenReturn(bundle);

        //then
        int response = householdService.getRelatedPersonCountByHouseholdId(TestConstants.STRING_THREE);
        Assertions.assertEquals(TestConstants.INT_ONE, response);
    }

    @Test
    void getHouseholdMemberByPatientId() {
        //given
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        HumanName name = new HumanName();
        name.setText(TestConstants.NAME);
        name.setPrefix(List.of(new StringType(TestConstants.FIRST_NAME)));

        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setName(List.of(name));
        relatedPerson.setPatient(new Reference(TestConstants.PATIENT_REFERENCE));
        relatedPerson.setGender(Enumerations.AdministrativeGender.fromCode(TestConstants.MALE));
        relatedPerson.setActive(true);
        relatedPerson.setBirthDate(new Date());

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(relatedPerson);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_HOUSEHOLD_MEMBER_PARAMS,
                FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, TestConstants.STRING_THREE))).thenReturn(bundle);
        when(fhirMapper.toHouseholdMembers(bundle)).thenReturn(List.of(householdMemberDTO));

        //then
        HouseholdMemberDTO response = householdService.getHouseholdMemberByPatientId(TestConstants.STRING_THREE);
        Assertions.assertNotNull(response);
    }

    @Test
    void getHouseholdMemberById() {
        //given
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        //when
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_MEMBER_ID, TestConstants.STRING_THREE))).thenReturn(bundle);
        //then
        HouseholdMemberDTO response = householdService.getHouseholdMemberById(TestConstants.STRING_THREE);
        Assertions.assertNull(response);

        //given
        HumanName name = new HumanName();
        name.setText(TestConstants.NAME);
        name.setPrefix(List.of(new StringType(TestConstants.FIRST_NAME)));

        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setName(List.of(name));
        relatedPerson.setPatient(new Reference(TestConstants.PATIENT_REFERENCE));
        relatedPerson.setGender(Enumerations.AdministrativeGender.fromCode(TestConstants.MALE));
        relatedPerson.setActive(true);
        relatedPerson.setBirthDate(new Date());

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(relatedPerson);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_MEMBER_ID, TestConstants.STRING_THREE))).thenReturn(bundle);
        when(fhirMapper.toHouseholdMember(relatedPerson)).thenReturn(householdMemberDTO);

        //then
        response = householdService.getHouseholdMemberById(TestConstants.STRING_THREE);
        Assertions.assertNotNull(response);
    }

    @Test
    void updateSignature() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setMemberId(TestConstants.STRING_THREE);
        requestDTO.setSignature("http://signature.url");
        requestDTO.setProvenance(TestDataProvider.getProvenance());
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        relatedPerson.setId(TestConstants.STRING_THREE);
        Bundle bundle = new Bundle();
        bundle.addEntry()
                .setFullUrl(relatedPerson.getId())
                .setResource(relatedPerson)
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setHouseholdId(TestConstants.BLANK_STRING);
        householdMemberDTO.setId(TestConstants.STRING_THREE);
        Bundle groupBundle = new Bundle();
        groupBundle.addEntry()
                .setResource(TestDataProvider.getGroup())
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);
        Bundle patientBundle = new Bundle();
        patientBundle.setTotal(TestConstants.TEN);
        patientBundle.addEntry()
                .setResource(TestDataProvider.getPatient())
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_MEMBER_ID, TestConstants.STRING_THREE))).thenReturn(bundle);
        when(restApiUtil.getBatchRequest(eq(String.format(Constants.GET_MEMBER_ID, TestConstants.STRING_THREE)), any())).thenReturn(bundle);
        when(fhirMapper.toHouseholdMember(any())).thenReturn(householdMemberDTO);
        when(restApiUtil.getBatchRequest("Group?_id=&_count=1")).thenReturn(groupBundle);
        when(restApiUtil.getBatchRequest("Patient?identifier=nullpatient-id|patientId")).thenReturn(patientBundle);

        //then
        HouseholdMemberDTO result = householdService.updateSignature(requestDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void getHouseholdMemberList() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setVillageIds(List.of(TestConstants.ONE_STR, TestConstants.TWO_STR, TestConstants.STRING_THREE));
        requestDTO.setLastSyncTime(new Date());
        requestDTO.setCurrentSyncTime(new Date());
        requestDTO.setSkip(TestConstants.INT_ONE);
        requestDTO.setLimit(TestConstants.INT_ONE);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(any()))
                .thenReturn(TestDataProvider.getRelatedPersonBundle())
                .thenReturn(new Bundle());

        //then
        List<HouseholdMemberDTO> result = householdService.getHouseholdMemberList(requestDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void getHouseholdList() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setId(TestConstants.STRING_THREE);
        Bundle groupBundle = new Bundle();
        groupBundle.addEntry()
                .setResource(TestDataProvider.getGroup())
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, TestConstants.TWO_STR))
                .setMethod(Bundle.HTTPVerb.PUT);
        Bundle locationBundle = new Bundle();
        locationBundle.addEntry()
                .setResource(TestDataProvider.getLocation())
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, TestConstants.TWO_STR))
                .setMethod(Bundle.HTTPVerb.PUT);
        Bundle deviceBundle = new Bundle();
        deviceBundle.addEntry()
                .setResource(TestDataProvider.getDevice())
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, TestConstants.TWO_STR))
                .setMethod(Bundle.HTTPVerb.PUT);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser("Group?_id=3&_count=1")).thenReturn(groupBundle);
        when(restApiUtil.getBatchRequestForCurrentUser("Location?_id=null&_count=1")).thenReturn(locationBundle);
        when(restApiUtil.getBatchRequestForCurrentUser("Device?_id=null&_count=1")).thenReturn(deviceBundle);

        //then
        List<HouseholdDTO> result = householdService.getHouseholdList(requestDTO);
        Assertions.assertNotNull(result);
    }

    /**
     * Regression: a household Group with no linked Device must not contribute a "NA"
     * placeholder id to the Device batch lookup. Previously every device-less household
     * inflated the {@code Device?_id=...} batch request with a literal "NA" token.
     */
    @Test
    void getHouseholdList_householdWithoutDevice_skipsDeviceBatchLookup() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setId(TestConstants.STRING_THREE);
        Group group = TestDataProvider.getGroup();
        group.setMember(List.of());
        Bundle groupBundle = new Bundle();
        groupBundle.addEntry().setResource(group);
        Bundle locationBundle = new Bundle();
        locationBundle.addEntry().setResource(TestDataProvider.getLocation());

        //when
        when(restApiUtil.getBatchRequestForCurrentUser("Group?_id=3&_count=1")).thenReturn(groupBundle);
        when(restApiUtil.getBatchRequestForCurrentUser("Location?_id=null&_count=1")).thenReturn(locationBundle);

        //then
        List<HouseholdDTO> result = householdService.getHouseholdList(requestDTO);
        Assertions.assertNotNull(result);
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(startsWith("Device?_id="));
    }

    /**
     * Regression: offline sync passes sub-village ids in {@code villageIds}. Searching Group by union-id too
     * returned households under the same parent village but a different sub-village.
     */
    @Test
    void getHouseholdList_byVillageIds_doesNotIncludeUnionIdentifierInGroupSearchUrl() {
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setId(null);
        requestDTO.setVillageIds(List.of("61"));
        requestDTO.setLastSyncTime(new Date());
        requestDTO.setCurrentSyncTime(new Date());
        requestDTO.setSkip(TestConstants.INT_ONE);
        requestDTO.setLimit(TestConstants.INT_ONE);

        Bundle groupBundle = new Bundle();
        groupBundle.addEntry().setResource(TestDataProvider.getGroup());
        Bundle locationBundle = new Bundle();
        locationBundle.addEntry().setResource(TestDataProvider.getLocation());
        Bundle deviceBundle = new Bundle();
        deviceBundle.addEntry().setResource(TestDataProvider.getDevice());

        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        when(restApiUtil.getBatchRequestForCurrentUser(anyString()))
                .thenReturn(groupBundle)
                .thenReturn(locationBundle)
                .thenReturn(deviceBundle);

        List<HouseholdDTO> result = householdService.getHouseholdList(requestDTO);

        Assertions.assertFalse(result.isEmpty());
        verify(restApiUtil, times(3)).getBatchRequestForCurrentUser(urlCaptor.capture());

        String subVillageToken61 =
                StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL, Constants.VERTICAL_BAR, "61");
        String unionToken61 =
                StringUtil.concatString(FhirIdentifierConstants.UNION_SYSTEM_URL, Constants.VERTICAL_BAR, "61");

        String groupSearchUrl = urlCaptor.getAllValues().stream()
                .filter(url -> url != null && url.startsWith("Group?identifier="))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Expected a Group?identifier batch request"));

        Assertions.assertTrue(groupSearchUrl.contains(subVillageToken61),
                () -> "Group search should contain sub-village identifier token: " + groupSearchUrl);
        Assertions.assertFalse(groupSearchUrl.contains(unionToken61),
                () -> "Group search must not match union-id with request ids (prevents wrong sub-village results): "
                        + groupSearchUrl);
    }

    @Test
    void getHouseholdListV2() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setId(TestConstants.STRING_THREE);
        Bundle groupBundle = new Bundle();
        groupBundle.addEntry().setResource(TestDataProvider.getGroup());
        Bundle locationBundle = new Bundle();
        locationBundle.addEntry().setResource(TestDataProvider.getLocation());

        //when
        when(restApiUtil.getBatchRequestForCurrentUser("Group?_id=3&_count=1")).thenReturn(groupBundle);
        when(restApiUtil.getBatchRequestForCurrentUser("Location?_id=null&_count=1")).thenReturn(locationBundle);

        //then
        List<HouseholdDTO> result = householdService.getHouseholdListV2(requestDTO);
        Assertions.assertNotNull(result);
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(startsWith("Device?"));
    }

    /**
     * V2 walks pages via getAllPagesForCurrentUser (delegated to getBatchRequestForCurrentUser by
     * stubPagedFhirFetch), so the by-villages Group search must not pin its own
     * _getpagesoffset, and must carry the _id tiebreaker sort - see
     * Constants.HOUSEHOLD_LIST_V2_PARAMS. No Device lookup should happen either.
     */
    @Test
    void getHouseholdListV2_byVillageIds_usesV2ParamsAndOmitsDevice() {
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setId(null);
        requestDTO.setVillageIds(List.of("61"));
        requestDTO.setLastSyncTime(new Date());
        requestDTO.setCurrentSyncTime(new Date());
        requestDTO.setLimit(TestConstants.INT_ONE);

        Bundle groupBundle = new Bundle();
        groupBundle.addEntry().setResource(TestDataProvider.getGroup());
        Bundle locationBundle = new Bundle();
        locationBundle.addEntry().setResource(TestDataProvider.getLocation());

        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        when(restApiUtil.getBatchRequestForCurrentUser(anyString()))
                .thenReturn(groupBundle)
                .thenReturn(locationBundle);

        List<HouseholdDTO> result = householdService.getHouseholdListV2(requestDTO);

        Assertions.assertFalse(result.isEmpty());
        verify(restApiUtil, times(2)).getBatchRequestForCurrentUser(urlCaptor.capture());

        String groupSearchUrl = urlCaptor.getAllValues().stream()
                .filter(url -> url != null && url.startsWith("Group?identifier="))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Expected a Group?identifier batch request"));
        Assertions.assertFalse(groupSearchUrl.contains("_getpagesoffset"),
                () -> "V2 Group search must not pin its own offset: " + groupSearchUrl);
        Assertions.assertTrue(groupSearchUrl.contains("_sort=-_lastUpdated,_id"),
                () -> "V2 Group search must carry the _id tiebreaker: " + groupSearchUrl);
    }

    @Test
    void getHouseholdMemberListV2() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setVillageIds(List.of(TestConstants.ONE_STR, TestConstants.TWO_STR, TestConstants.STRING_THREE));
        requestDTO.setLastSyncTime(new Date());
        requestDTO.setCurrentSyncTime(new Date());
        requestDTO.setLimit(TestConstants.INT_ONE);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(TestDataProvider.getRelatedPersonBundle());

        //then
        List<HouseholdMemberDTO> result = householdService.getHouseholdMemberListV2(requestDTO);
        Assertions.assertNotNull(result);
    }

    /**
     * V2 walks pages via getAllPagesForCurrentUser, so the RelatedPerson search must not pin its
     * own _getpagesoffset and must carry the _id tiebreaker - see
     * Constants.HOUSEHOLD_MEMBER_LIST_V2_PARAMS.
     */
    @Test
    void getHouseholdMemberListV2_usesV2Params() {
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setVillageIds(List.of("61"));
        requestDTO.setLastSyncTime(new Date());
        requestDTO.setCurrentSyncTime(new Date());
        requestDTO.setLimit(TestConstants.INT_ONE);

        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        when(restApiUtil.getBatchRequestForCurrentUser(urlCaptor.capture())).thenReturn(TestDataProvider.getRelatedPersonBundle());

        List<HouseholdMemberDTO> result = householdService.getHouseholdMemberListV2(requestDTO);

        Assertions.assertNotNull(result);
        String memberSearchUrl = urlCaptor.getValue();
        Assertions.assertFalse(memberSearchUrl.contains("_getpagesoffset"),
                () -> "V2 RelatedPerson search must not pin its own offset: " + memberSearchUrl);
        Assertions.assertTrue(memberSearchUrl.contains("_sort=-_lastUpdated,_id"),
                () -> "V2 RelatedPerson search must carry the _id tiebreaker: " + memberSearchUrl);
    }

    @Test
    void getHouseholdMemberByVillagesWithPatientVitals() {
        //given
        List<String> villages = List.of(TestConstants.ONE_STR, TestConstants.TWO_STR);
        Date lastSyncTime = new Date();
        Date currentSyncTime = new Date();
        List<String> projections = List.of(TestConstants.ONE_STR, TestConstants.TWO_STR);
        int skip = TestConstants.INT_ONE;
        int limit = TestConstants.INT_ONE;

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(TestDataProvider.getObservationBundle());

        //then
        List<String> result = householdService.getHouseholdMemberByVillagesWithPatientVitals(villages, lastSyncTime, currentSyncTime, projections, skip, limit);
        Assertions.assertNotNull(result);
    }

    /**
     * Regression for fetch-synced-data timeout: chained {@code performer.identifier} searches
     * with 15 village tokens OR'd together stall HAPI. Village identifiers must be chunked
     * (5 per request) and unique members paginated in memory.
     */
    @Test
    void getHouseholdMemberByVillagesWithPatientVitals_chunksVillageIdentifiers() {
        List<String> villages = List.of("10", "11", "12", "13", "14", "15");
        Date lastSyncTime = new Date();
        Date currentSyncTime = new Date();

        Observation obsChunk1 = new Observation();
        obsChunk1.addPerformer().setReference("RelatedPerson/mem-10");
        Bundle bundle1 = new Bundle();
        bundle1.addEntry().setResource(obsChunk1);

        Observation obsChunk2 = new Observation();
        obsChunk2.addPerformer().setReference("RelatedPerson/mem-15");
        Bundle bundle2 = new Bundle();
        bundle2.addEntry().setResource(obsChunk2);

        when(fhirUtils.getIdFromReference("RelatedPerson/mem-10")).thenReturn("mem-10");
        when(fhirUtils.getIdFromReference("RelatedPerson/mem-15")).thenReturn("mem-15");
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.contains(FhirIdentifierConstants.VILLAGE_SYSTEM_URL + "|10")
                    && !url.contains(FhirIdentifierConstants.VILLAGE_SYSTEM_URL + "|15")) {
                return bundle1;
            }
            if (url.contains(FhirIdentifierConstants.VILLAGE_SYSTEM_URL + "|15")) {
                return bundle2;
            }
            return new Bundle();
        });
        when(restApiUtil.getNextPage(any())).thenReturn(null);

        List<String> result = householdService.getHouseholdMemberByVillagesWithPatientVitals(
                villages, lastSyncTime, currentSyncTime, List.of(Constants.ID), 0, 1000);

        Assertions.assertEquals(List.of("mem-10", "mem-15"), result);
        verify(restApiUtil, times(2)).getBatchRequestForCurrentUser(anyString());
        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url != null
                && url.contains(FhirIdentifierConstants.VILLAGE_SYSTEM_URL + "|10")
                && url.contains(FhirIdentifierConstants.VILLAGE_SYSTEM_URL + "|14")
                && !url.contains(FhirIdentifierConstants.VILLAGE_SYSTEM_URL + "|15")
                && !url.contains("_sort=")));
        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url != null
                && url.contains(FhirIdentifierConstants.VILLAGE_SYSTEM_URL + "|15")
                && !url.contains(FhirIdentifierConstants.VILLAGE_SYSTEM_URL + "|10")));
    }

    /**
     * UHIS-2736 regression: first sync must stay unfiltered (no {@code _lastUpdated}) with the
     * small page size - re-adding the filter here reproduces the UHIS-2361 Postgres multi-minute
     * plan risk this test guards against.
     */
    @Test
    void getHouseholdMemberByVillagesWithPatientVitals_firstSync_omitsLastUpdatedAndUsesSmallPage() {
        List<String> villages = List.of(TestConstants.ONE_STR);
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(new Bundle());

        householdService.getHouseholdMemberByVillagesWithPatientVitals(
                villages, null, null, List.of(Constants.ID), 0, 10);

        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url != null
                && !url.contains("_lastUpdated")
                && url.contains("_count=100")));
    }

    /**
     * UHIS-2736 regression: incremental sync must add a single {@code _lastUpdated=ge} lower
     * bound and use the larger page size - this is the fix for the prod 65x slowdown (every
     * incremental sync re-scanning the full pregnancy-vital history with 10x more round trips).
     */
    @Test
    void getHouseholdMemberByVillagesWithPatientVitals_incrementalSync_addsLastUpdatedAndUsesLargePage() {
        List<String> villages = List.of(TestConstants.ONE_STR);
        Date lastSyncTime = new Date();
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(new Bundle());

        householdService.getHouseholdMemberByVillagesWithPatientVitals(
                villages, lastSyncTime, new Date(), List.of(Constants.ID), 0, 10);

        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url != null
                && url.contains("_lastUpdated=ge" + lastSyncTime.toInstant())
                && url.contains("_count=1000")
                && !url.contains("_lastUpdated=le")));
    }

    @Test
    void getHouseholdMemberByVillagesWithPatientVitals_appliesSkipLimitOnUniqueMembers() {
        Observation obs1 = new Observation();
        obs1.addPerformer().setReference("RelatedPerson/mem-a");
        Observation obs2 = new Observation();
        obs2.addPerformer().setReference("RelatedPerson/mem-b");
        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(obs1);
        bundle.addEntry().setResource(obs2);

        when(fhirUtils.getIdFromReference("RelatedPerson/mem-a")).thenReturn("mem-a");
        when(fhirUtils.getIdFromReference("RelatedPerson/mem-b")).thenReturn("mem-b");
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(bundle);
        when(restApiUtil.getNextPage(any())).thenReturn(null);

        List<String> page0 = householdService.getHouseholdMemberByVillagesWithPatientVitals(
                List.of("10"), null, null, List.of(Constants.ID), 0, 1);
        List<String> page1 = householdService.getHouseholdMemberByVillagesWithPatientVitals(
                List.of("10"), null, null, List.of(Constants.ID), 1, 1);
        List<String> page2 = householdService.getHouseholdMemberByVillagesWithPatientVitals(
                List.of("10"), null, null, List.of(Constants.ID), 2, 1);

        Assertions.assertEquals(List.of("mem-a"), page0);
        Assertions.assertEquals(List.of("mem-b"), page1);
        Assertions.assertTrue(page2.isEmpty());
        verify(restApiUtil, times(1)).getBatchRequestForCurrentUser(anyString());
        verify(restApiUtil, times(1)).getNextPage(any());
    }

    /**
     * Smoke: skip/limit pages partition the unique member set. Discovery order is village-chunk
     * then Observation {@code _id} (mem-c, mem-a from chunk 1, then mem-b from chunk 2) — not
     * {@code _sort=-performer} (which would be mem-c, mem-b, mem-a). Offline spice sync
     * aggregates pages in a Set, so page-boundary drift is acceptable as long as the union
     * matches the full unpaged member set with no duplicates.
     */
    @Test
    void getHouseholdMemberByVillagesWithPatientVitals_multiPageUnionMatchesFullMemberSet() {
        List<String> villages = List.of("10", "11", "12", "13", "14", "15");

        Observation obsC = observationWithPerformer("obs-1", "RelatedPerson/mem-c");
        Observation obsA = observationWithPerformer("obs-2", "RelatedPerson/mem-a");
        Bundle chunk1 = new Bundle();
        chunk1.addEntry().setResource(obsC);
        chunk1.addEntry().setResource(obsA);

        Observation obsB = observationWithPerformer("obs-3", "RelatedPerson/mem-b");
        Bundle chunk2 = new Bundle();
        chunk2.addEntry().setResource(obsB);

        when(fhirUtils.getIdFromReference("RelatedPerson/mem-c")).thenReturn("mem-c");
        when(fhirUtils.getIdFromReference("RelatedPerson/mem-a")).thenReturn("mem-a");
        when(fhirUtils.getIdFromReference("RelatedPerson/mem-b")).thenReturn("mem-b");
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.contains(FhirIdentifierConstants.VILLAGE_SYSTEM_URL + "|10")
                    && !url.contains(FhirIdentifierConstants.VILLAGE_SYSTEM_URL + "|15")) {
                return chunk1;
            }
            if (url.contains(FhirIdentifierConstants.VILLAGE_SYSTEM_URL + "|15")) {
                return chunk2;
            }
            return new Bundle();
        });
        when(restApiUtil.getNextPage(any())).thenReturn(null);

        List<String> expectedMembers = householdService.getHouseholdMemberByVillagesWithPatientVitals(
                villages, null, null, List.of(Constants.ID), 0, 0);
        Assertions.assertEquals(List.of("mem-c", "mem-a", "mem-b"), expectedMembers,
                "Order is village-chunk + _id, not -performer (mem-c, mem-b, mem-a)");

        List<String> pagedUnion = new ArrayList<>();
        int skip = 0;
        int limit = 1;
        while (true) {
            List<String> page = householdService.getHouseholdMemberByVillagesWithPatientVitals(
                    villages, null, null, List.of(Constants.ID), skip, limit);
            if (page.isEmpty()) {
                break;
            }
            pagedUnion.addAll(page);
            skip += limit;
        }

        Assertions.assertEquals(expectedMembers, pagedUnion);
        Assertions.assertEquals(Set.copyOf(expectedMembers), new HashSet<>(pagedUnion));
        Assertions.assertEquals(expectedMembers.size(), new HashSet<>(pagedUnion).size(),
                "Paged members must not duplicate across skip/limit pages");
        verify(restApiUtil, times(2)).getBatchRequestForCurrentUser(anyString());
    }

    private static Observation observationWithPerformer(String observationId, String performerRef) {
        Observation observation = new Observation();
        observation.setId(observationId);
        observation.addPerformer().setReference(performerRef);
        return observation;
    }

    @Test
    void getHouseholdMemberByVillagesWithPatientVitals_emptyVillagesReturnsEmpty() {
        List<String> result = householdService.getHouseholdMemberByVillagesWithPatientVitals(
                List.of(), null, null, List.of(Constants.ID), 0, 10);
        Assertions.assertTrue(result.isEmpty());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(anyString());
    }

    @Test
    void getHouseholdMemberByVillagesWithPatientVitals_nullVillagesReturnsEmpty() {
        List<String> result = householdService.getHouseholdMemberByVillagesWithPatientVitals(
                null, null, null, null, 0, 10);
        Assertions.assertTrue(result.isEmpty());
    }

    @Test
    void getHouseholdMemberByVillagesWithPatientVitals_nonPositiveLimitReturnsAllMembers() {
        Observation obs1 = new Observation();
        obs1.addPerformer().setReference("RelatedPerson/mem-a");
        Observation obs2 = new Observation();
        obs2.addPerformer().setReference("RelatedPerson/mem-b");
        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(obs1);
        bundle.addEntry().setResource(obs2);

        when(fhirUtils.getIdFromReference("RelatedPerson/mem-a")).thenReturn("mem-a");
        when(fhirUtils.getIdFromReference("RelatedPerson/mem-b")).thenReturn("mem-b");
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(bundle);
        when(restApiUtil.getNextPage(any())).thenReturn(null);

        List<String> result = householdService.getHouseholdMemberByVillagesWithPatientVitals(
                List.of("10"), null, null, List.of(Constants.ID), 0, 0);

        Assertions.assertEquals(List.of("mem-a", "mem-b"), result);
    }

    @Test
    void getHouseholdMemberByVillagesWithPatientVitals_followsNextPageAndSkipsNonRelatedPerson() {
        Observation firstPageObs = new Observation();
        firstPageObs.addPerformer().setReference("RelatedPerson/mem-page1");
        Observation skipped = new Observation();
        skipped.addPerformer().setReference("Practitioner/not-a-member");
        Bundle page1 = new Bundle();
        page1.addEntry().setResource(firstPageObs);
        page1.addEntry().setResource(skipped);
        page1.addEntry().setResource(new org.hl7.fhir.r4.model.Patient());

        Observation secondPageObs = new Observation();
        secondPageObs.addPerformer().setReference("RelatedPerson/mem-page2");
        Bundle page2 = new Bundle();
        page2.addEntry().setResource(secondPageObs);

        when(fhirUtils.getIdFromReference("RelatedPerson/mem-page1")).thenReturn("mem-page1");
        when(fhirUtils.getIdFromReference("RelatedPerson/mem-page2")).thenReturn("mem-page2");
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(page1);
        when(restApiUtil.getNextPage(page1)).thenReturn(page2);
        when(restApiUtil.getNextPage(page2)).thenReturn(null);

        List<String> result = householdService.getHouseholdMemberByVillagesWithPatientVitals(
                List.of("10"), null, null, List.of(Constants.ID), 0, 10);

        Assertions.assertEquals(List.of("mem-page1", "mem-page2"), result);
        verify(restApiUtil).getNextPage(page1);
        verify(restApiUtil).getNextPage(page2);
    }

    /**
     * Regression test for UHIS-1011: when a member's guardianId does not resolve in
     * guardianRefMap, the resolver must NOT fall back to the member's own URL. The
     * previous buggy fallback produced a self-referencing RelatedPerson and caused
     * HAPI FHIR's validateChildReferenceTargetTypes to recurse infinitely
     * (StackOverflowError -> OutOfMemoryError cascade in fhir-server).
     */
    @Test
    void resolveGuardianFhirId_unresolvableGuardianId_leavesGuardianFhirIdNull() {
        HouseholdMemberDTO member = new HouseholdMemberDTO();
        member.setReferenceId("uuid-member-A");
        member.setGuardianId(99999L); // no key in guardianRefMap matches this

        // guardianRefMap is keyed by each member's own referenceId -> that member's own fullUrl
        // (mirrors what buildFullUrlsAndGuardianRefMap produces).
        Map<String, String> guardianRefMap = new HashMap<>();
        guardianRefMap.put("uuid-member-A", "urn:uuid:relatedperson-A");

        ReflectionTestUtils.invokeMethod(householdService, "resolveGuardianFhirId", member, guardianRefMap, "urn:uuid:relatedperson-A");

        Assertions.assertNull(member.getGuardianFhirId(),
                "Unresolvable guardianId must not fall back to the member's own URL");
    }

    /**
     * Positive-case companion to {@link #resolveGuardianFhirId_unresolvableGuardianId_leavesGuardianFhirIdNull()}:
     * when guardianId matches another member's key in guardianRefMap, guardianFhirId is set to that
     * other member's fullUrl (not the current member's).
     */
    @Test
    void resolveGuardianFhirId_resolvableGuardianId_setsGuardianFhirIdToOtherMember() {
        HouseholdMemberDTO child = new HouseholdMemberDTO();
        child.setReferenceId("uuid-child");
        child.setGuardianId(42L); // matches map key "42" (mother's id)

        // The map keys are String.valueOf(member.getId()) when an id is present, or the
        // member's referenceId. Either form is a valid lookup key for guardianId.
        Map<String, String> guardianRefMap = new HashMap<>();
        guardianRefMap.put("uuid-child", "urn:uuid:relatedperson-child");
        guardianRefMap.put("42", "urn:uuid:relatedperson-mother");

        ReflectionTestUtils.invokeMethod(householdService, "resolveGuardianFhirId", child, guardianRefMap, "urn:uuid:relatedperson-child");

        Assertions.assertEquals("urn:uuid:relatedperson-mother", child.getGuardianFhirId(),
                "Resolvable guardianId must set guardianFhirId to the resolved member's URL");
    }

    /**
     * Data-migration path: members keep referenceId == baseEntityId (UUID) and the mother-child
     * link is carried as guardianReferenceId (the mother's UUID). The resolver must match it
     * against guardianRefMap (keyed by each member's referenceId) when the numeric guardianId
     * is absent.
     */
    @Test
    void resolveGuardianFhirId_migrationGuardianReferenceId_resolvesToMother() {
        HouseholdMemberDTO child = new HouseholdMemberDTO();
        child.setReferenceId("uuid-child-01313053880");
        child.setGuardianReferenceId("uuid-mother-01313053880"); // mother's referenceId (UUID)

        Map<String, String> guardianRefMap = new HashMap<>();
        guardianRefMap.put("uuid-child-01313053880", "urn:uuid:relatedperson-child");
        guardianRefMap.put("uuid-mother-01313053880", "urn:uuid:relatedperson-mother");

        ReflectionTestUtils.invokeMethod(householdService, "resolveGuardianFhirId", child, guardianRefMap, "urn:uuid:relatedperson-child");

        Assertions.assertEquals("urn:uuid:relatedperson-mother", child.getGuardianFhirId(),
                "guardianReferenceId (UUID) must resolve to the mother's URL");
    }

    /**
     * Self-reference guard for the migration path (UHIS-1011 invariant): a guardianReferenceId
     * equal to the member's own referenceId must NOT resolve to the member's own URL.
     */
    @Test
    void resolveGuardianFhirId_guardianReferenceIdEqualsOwnReferenceId_leavesNull() {
        HouseholdMemberDTO member = new HouseholdMemberDTO();
        member.setReferenceId("uuid-member-self");
        member.setGuardianReferenceId("uuid-member-self"); // points at itself

        Map<String, String> guardianRefMap = new HashMap<>();
        guardianRefMap.put("uuid-member-self", "urn:uuid:relatedperson-self");

        ReflectionTestUtils.invokeMethod(householdService, "resolveGuardianFhirId", member, guardianRefMap, "urn:uuid:relatedperson-self");

        Assertions.assertNull(member.getGuardianFhirId(),
                "guardianReferenceId equal to own referenceId must not self-reference");
    }

    /**
     * Migration path with an unresolvable guardianReferenceId (mother not in the same bundle):
     * guardianFhirId is left unset (graceful degradation, no self-reference).
     */
    @Test
    void resolveGuardianFhirId_unresolvableGuardianReferenceId_leavesNull() {
        HouseholdMemberDTO child = new HouseholdMemberDTO();
        child.setReferenceId("uuid-child");
        child.setGuardianReferenceId("uuid-mother-not-in-bundle");

        Map<String, String> guardianRefMap = new HashMap<>();
        guardianRefMap.put("uuid-child", "urn:uuid:relatedperson-child");

        ReflectionTestUtils.invokeMethod(householdService, "resolveGuardianFhirId", child, guardianRefMap, "urn:uuid:relatedperson-child");

        Assertions.assertNull(child.getGuardianFhirId(),
                "Unresolvable guardianReferenceId must leave guardianFhirId unset");
    }

    @Test
    void getMemberFhirIdsByNationalIds_emptyOrNullNationalIds_returnsEmptyMapAndSkipsFhir() {
        RequestDTO request = new RequestDTO();
        request.setNationalIds(null);
        request.setBaseEntityIds(null);

        Map<String, MemberFhirLookupDTO> result = householdService.getMemberFhirIdsByNationalIds(request);

        Assertions.assertTrue(result.isEmpty());
        verify(restApiUtil, never()).getAllPagesForCurrentUser(anyString());
    }

    @Test
    void getMemberFhirIdsByNationalIds_enrolledMember_returnsMemberAndPatientFhirIds() {
        String nationalId = "1234567890";
        String memberFhirId = "505314";
        String patientFhirId = "126288";

        RelatedPerson relatedPerson = buildRelatedPersonWithNationalId(memberFhirId, nationalId);
        relatedPerson.setPatient(new Reference("Patient/" + patientFhirId));

        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(relatedPerson);

        doReturn(bundle).when(restApiUtil).getAllPagesForCurrentUser(anyString());
        when(fhirUtils.getIdFromHistoryUrl(relatedPerson.getId())).thenReturn(memberFhirId);
        when(fhirUtils.getIdFromReference("Patient/" + patientFhirId)).thenReturn(patientFhirId);

        RequestDTO request = new RequestDTO();
        request.setNationalIds(List.of(nationalId));

        Map<String, MemberFhirLookupDTO> result = householdService.getMemberFhirIdsByNationalIds(request);

        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals(memberFhirId, result.get(nationalId).getMemberId());
        Assertions.assertEquals(patientFhirId, result.get(nationalId).getPatientId());
    }

    @Test
    void getMemberFhirIdsByNationalIds_notEnrolledMember_returnsNullPatientId() {
        String nationalId = "9876543210";
        String memberFhirId = "505315";

        RelatedPerson relatedPerson = buildRelatedPersonWithNationalId(memberFhirId, nationalId);

        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(relatedPerson);

        doReturn(
                bundle).when(restApiUtil).getAllPagesForCurrentUser(anyString());
        when(fhirUtils.getIdFromHistoryUrl(relatedPerson.getId())).thenReturn(memberFhirId);

        RequestDTO request = new RequestDTO();
        request.setNationalIds(List.of(nationalId));

        Map<String, MemberFhirLookupDTO> result = householdService.getMemberFhirIdsByNationalIds(request);

        Assertions.assertEquals(memberFhirId, result.get(nationalId).getMemberId());
        Assertions.assertNull(result.get(nationalId).getPatientId());
    }

    @Test
    void getMemberFhirIdsByNationalIds_unmatchedNationalId_omittedFromResult() {
        doReturn(
                new Bundle()).when(restApiUtil).getAllPagesForCurrentUser(anyString());

        RequestDTO request = new RequestDTO();
        request.setNationalIds(List.of("0000000000"));

        Map<String, MemberFhirLookupDTO> result = householdService.getMemberFhirIdsByNationalIds(request);

        Assertions.assertTrue(result.isEmpty());
    }

    @Test
    void getMemberFhirIdsByNationalIds_patientResolvedViaPatientLinkRevinclude() {
        String nationalId = "1111111111";
        String memberFhirId = "505316";
        String patientFhirId = "126289";

        RelatedPerson relatedPerson = buildRelatedPersonWithNationalId(memberFhirId, nationalId);

        Patient patient = new Patient();
        patient.setId("Patient/" + patientFhirId);
        patient.addLink().setOther(new Reference("RelatedPerson/" + memberFhirId));

        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(relatedPerson);
        bundle.addEntry().setResource(patient);

        doReturn(
                bundle).when(restApiUtil).getAllPagesForCurrentUser(anyString());
        when(fhirUtils.getIdFromHistoryUrl(relatedPerson.getId())).thenReturn(memberFhirId);

        RequestDTO request = new RequestDTO();
        request.setNationalIds(List.of(nationalId));

        Map<String, MemberFhirLookupDTO> result = householdService.getMemberFhirIdsByNationalIds(request);

        Assertions.assertEquals(memberFhirId, result.get(nationalId).getMemberId());
        Assertions.assertEquals(patientFhirId, result.get(nationalId).getPatientId());
    }

    @Test
    void getMemberFhirIdsByNationalIds_baseEntityId_returnsMemberAndPatientFhirIds() {
        String baseEntityId = "ee4f78f8-f7e3-441e-bb35-b8e8dfa3ad92-01313053888";
        String memberFhirId = "505320";
        String patientFhirId = "126290";

        RelatedPerson relatedPerson = buildRelatedPersonWithBaseEntityId(memberFhirId, baseEntityId);
        relatedPerson.setPatient(new Reference("Patient/" + patientFhirId));

        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(relatedPerson);

        doReturn(
                bundle).when(restApiUtil).getAllPagesForCurrentUser(anyString());
        when(fhirUtils.getIdFromHistoryUrl(relatedPerson.getId())).thenReturn(memberFhirId);
        when(fhirUtils.getIdFromReference("Patient/" + patientFhirId)).thenReturn(patientFhirId);

        RequestDTO request = new RequestDTO();
        request.setBaseEntityIds(List.of(baseEntityId));

        Map<String, MemberFhirLookupDTO> result = householdService.getMemberFhirIdsByNationalIds(request);

        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals(memberFhirId, result.get(baseEntityId).getMemberId());
        Assertions.assertEquals(patientFhirId, result.get(baseEntityId).getPatientId());
    }

    @Test
    void getMemberFhirIdsByNationalIds_mixedNationalIdAndBaseEntityId_returnsBothKeys() {
        String nationalId = "2222222222";
        String baseEntityId = "uuid-member-002";
        String nationalMemberId = "505321";
        String baseEntityMemberId = "505322";

        RelatedPerson byNationalId = buildRelatedPersonWithNationalId(nationalMemberId, nationalId);
        RelatedPerson byBaseEntityId = buildRelatedPersonWithBaseEntityId(baseEntityMemberId, baseEntityId);

        doReturn(
                bundleWithRelatedPerson(byNationalId),
                bundleWithRelatedPerson(byBaseEntityId)).when(restApiUtil).getAllPagesForCurrentUser(anyString());
        when(fhirUtils.getIdFromHistoryUrl(byNationalId.getId())).thenReturn(nationalMemberId);
        when(fhirUtils.getIdFromHistoryUrl(byBaseEntityId.getId())).thenReturn(baseEntityMemberId);

        RequestDTO request = new RequestDTO();
        request.setNationalIds(List.of(nationalId));
        request.setBaseEntityIds(List.of(baseEntityId));

        Map<String, MemberFhirLookupDTO> result = householdService.getMemberFhirIdsByNationalIds(request);

        Assertions.assertEquals(2, result.size());
        Assertions.assertEquals(nationalMemberId, result.get(nationalId).getMemberId());
        Assertions.assertEquals(baseEntityMemberId, result.get(baseEntityId).getMemberId());
    }

    @Test
    void getMemberFhirIdsByNationalIds_exactlyAtMaxRequestSize_isAccepted() {
        List<String> nationalIds = buildSyntheticIds(Constants.NATIONAL_ID_LOOKUP_MAX_REQUEST_SIZE);
        doReturn(new Bundle()).when(restApiUtil).getAllPagesForCurrentUser(anyString());

        RequestDTO request = new RequestDTO();
        request.setNationalIds(nationalIds);

        Map<String, MemberFhirLookupDTO> result = householdService.getMemberFhirIdsByNationalIds(request);

        Assertions.assertTrue(result.isEmpty(), "None of the synthetic ids match, but the request itself "
                + "must not be rejected at exactly the max size");
        verify(restApiUtil, atLeastOnce()).getAllPagesForCurrentUser(anyString());
    }

    @Test
    void getMemberFhirIdsByNationalIds_overMaxRequestSize_throwsBadRequestExceptionBeforeAnyFhirCall() {
        List<String> nationalIds = buildSyntheticIds(Constants.NATIONAL_ID_LOOKUP_MAX_REQUEST_SIZE + 1);

        RequestDTO request = new RequestDTO();
        request.setNationalIds(nationalIds);

        BadRequestException exception = Assertions.assertThrows(BadRequestException.class,
                () -> householdService.getMemberFhirIdsByNationalIds(request));

        Assertions.assertEquals(1038, exception.getCode());
        verify(restApiUtil, never()).getAllPagesForCurrentUser(anyString());
    }

    @Test
    void getMemberFhirIdsByNationalIds_overMaxRequestSize_baseEntityIdsCheckedIndependently() {
        RequestDTO request = new RequestDTO();
        request.setNationalIds(List.of("single-national-id"));
        request.setBaseEntityIds(buildSyntheticIds(Constants.NATIONAL_ID_LOOKUP_MAX_REQUEST_SIZE + 1));

        Assertions.assertThrows(BadRequestException.class,
                () -> householdService.getMemberFhirIdsByNationalIds(request));
        verify(restApiUtil, never()).getAllPagesForCurrentUser(anyString());
    }

    @Test
    void getMemberFhirIdsByNationalIds_multipleChunks_mergesResultsFromEveryChunk() {
        // NATIONAL_ID_LOOKUP_BATCH_SIZE is 50, so 60 ids split into two chunks (50 + 10) that the
        // service resolves in parallel - stubbing must be keyed off which chunk's identifier list a
        // given url actually carries, since concurrent chunks make call order non-deterministic.
        List<String> nationalIds = buildSyntheticIds(60);
        String idInFirstChunk = nationalIds.get(5);
        String idInSecondChunk = nationalIds.get(55);
        String memberIdFirstChunk = "700001";
        String memberIdSecondChunk = "700002";

        RelatedPerson firstChunkMatch = buildRelatedPersonWithNationalId(memberIdFirstChunk, idInFirstChunk);
        RelatedPerson secondChunkMatch = buildRelatedPersonWithNationalId(memberIdSecondChunk, idInSecondChunk);

        doReturn(bundleWithRelatedPerson(firstChunkMatch)).when(restApiUtil)
                .getAllPagesForCurrentUser(argThat(url -> url != null && url.contains(idInFirstChunk)));
        doReturn(bundleWithRelatedPerson(secondChunkMatch)).when(restApiUtil)
                .getAllPagesForCurrentUser(argThat(url -> url != null && url.contains(idInSecondChunk)));
        when(fhirUtils.getIdFromHistoryUrl(firstChunkMatch.getId())).thenReturn(memberIdFirstChunk);
        when(fhirUtils.getIdFromHistoryUrl(secondChunkMatch.getId())).thenReturn(memberIdSecondChunk);

        RequestDTO request = new RequestDTO();
        request.setNationalIds(nationalIds);

        Map<String, MemberFhirLookupDTO> result = householdService.getMemberFhirIdsByNationalIds(request);

        Assertions.assertEquals(memberIdFirstChunk, result.get(idInFirstChunk).getMemberId(),
                "Result from the first (50-id) chunk must be present in the merged map");
        Assertions.assertEquals(memberIdSecondChunk, result.get(idInSecondChunk).getMemberId(),
                "Result from the second (10-id) chunk must be present in the merged map, "
                        + "not lost or overwritten by the concurrently-running first chunk");
        verify(restApiUtil, times(2)).getAllPagesForCurrentUser(anyString());
    }

    @Test
    void getMemberFhirIdsByNationalIds_chunkThrowsException_propagatesOriginalExceptionType() {
        IllegalStateException simulatedFailure = new IllegalStateException("simulated FHIR search failure");
        doThrow(simulatedFailure).when(restApiUtil).getAllPagesForCurrentUser(anyString());

        RequestDTO request = new RequestDTO();
        request.setNationalIds(List.of("9999999999"));

        IllegalStateException thrown = Assertions.assertThrows(IllegalStateException.class,
                () -> householdService.getMemberFhirIdsByNationalIds(request),
                "A failure inside a parallel chunk must surface as its original exception type, "
                        + "not wrapped in a CompletionException");
        Assertions.assertEquals("simulated FHIR search failure", thrown.getMessage());
    }

    private List<String> buildSyntheticIds(int count) {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ids.add(String.format("SYN-ID-%04d", i));
        }
        return ids;
    }

    private Bundle bundleWithRelatedPerson(RelatedPerson relatedPerson) {
        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(relatedPerson);
        return bundle;
    }

    private RelatedPerson buildRelatedPersonWithBaseEntityId(String memberFhirId, String baseEntityId) {
        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setId("RelatedPerson/" + memberFhirId);
        relatedPerson.setActive(true);
        relatedPerson.addIdentifier()
                .setSystem(FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL)
                .setValue(baseEntityId);
        return relatedPerson;
    }

    private RelatedPerson buildRelatedPersonWithNationalId(String memberFhirId, String nationalId) {
        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setId("RelatedPerson/" + memberFhirId);
        relatedPerson.setActive(true);
        relatedPerson.addIdentifier()
                .setSystem(FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID)
                .setValue(nationalId);
        return relatedPerson;
    }

    private HouseholdMemberDTO memberWithRef(String referenceId, Long guardianId) {
        HouseholdMemberDTO m = new HouseholdMemberDTO();
        m.setReferenceId(referenceId);
        m.setGuardianId(guardianId);
        return m;
    }

    private List<String> resolveAll(List<HouseholdMemberDTO> members) {
        org.mockito.Mockito.when(fhirUtils.getUniqueId()).thenReturn("u1", "u2", "u3");
        List<String> fullUrls = new ArrayList<>();
        Map<String, String> map = new HashMap<>();
        ReflectionTestUtils.invokeMethod(householdService, "buildFullUrlsAndGuardianRefMap", members, fullUrls, map);
        for (int i = 0; i < members.size(); i++) {
            ReflectionTestUtils.invokeMethod(householdService, "resolveGuardianFhirId",
                    members.get(i), map, fullUrls.get(i));
        }
        return fullUrls;
    }

    /** UHIS-2725: referenceIds 3,4,5 with child guardianId=3 must resolve to the head, not the child. */
    @Test
    void resolveGuardian_positionKeyDoesNotOverwriteReferenceId_childGuardianIsHead() {
        HouseholdMemberDTO head = memberWithRef("3", null);
        HouseholdMemberDTO wife = memberWithRef("4", null);
        HouseholdMemberDTO child = memberWithRef("5", 3L);
        List<String> urls = resolveAll(List.of(head, wife, child));

        Assertions.assertEquals(urls.get(0), child.getGuardianFhirId(), "guardian must be head (first member)");
        Assertions.assertNotEquals(urls.get(2), child.getGuardianFhirId());
    }

    /** UHIS-2725: collision hitting a different member must not silently pick the wrong guardian. */
    @Test
    void resolveGuardian_positionCollisionWithOtherMember_resolvesByReferenceId() {
        HouseholdMemberDTO head = memberWithRef("2", null);
        HouseholdMemberDTO wife = memberWithRef("7", null);
        HouseholdMemberDTO child = memberWithRef("8", 2L);
        List<String> urls = resolveAll(List.of(head, wife, child));

        Assertions.assertEquals(urls.get(0), child.getGuardianFhirId(), "referenceId 2 is the head, not position 2 (wife)");
        Assertions.assertNotEquals(urls.get(1), child.getGuardianFhirId());
    }

    /** Self-reference guard also covers guardianId. */
    @Test
    void resolveGuardian_guardianIdPointsToSelf_leavesNull() {
        HouseholdMemberDTO only = memberWithRef("5", 5L);
        resolveAll(List.of(only));

        Assertions.assertNull(only.getGuardianFhirId());
    }

    /** guardianId that matches no id or referenceId must stay unset, not pick a list position. */
    @Test
    void resolveGuardian_noIdMatch_leavesGuardianUnset() {
        HouseholdMemberDTO a = memberWithRef("10", null);
        HouseholdMemberDTO b = memberWithRef("11", null);
        HouseholdMemberDTO child = memberWithRef("12", 1L);
        resolveAll(List.of(a, b, child));

        Assertions.assertNull(child.getGuardianFhirId());
    }

    /** guardianId matches the member's referenceId, not that member's place in the list. */
    @Test
    void resolveGuardian_referenceIdBeatsPosition() {
        HouseholdMemberDTO a = memberWithRef("2", null);
        HouseholdMemberDTO b = memberWithRef("3", null);
        HouseholdMemberDTO child = memberWithRef("4", 2L);
        List<String> urls = resolveAll(List.of(a, b, child));

        Assertions.assertEquals(urls.get(0), child.getGuardianFhirId());
    }

    /** A self-hit on guardianId must fall through to a valid guardianReferenceId. */
    @Test
    void resolveGuardian_guardianIdSelf_fallsThroughToGuardianReferenceId() {
        HouseholdMemberDTO mother = memberWithRef("uuid-mother", null);
        HouseholdMemberDTO child = memberWithRef("5", 5L);
        child.setGuardianReferenceId("uuid-mother");
        List<String> urls = resolveAll(List.of(mother, child));

        Assertions.assertEquals(urls.get(0), child.getGuardianFhirId());
        Assertions.assertNotEquals(urls.get(1), child.getGuardianFhirId());
    }

    /**
     * UHIS-2725: referenceIds 3, 4, 5 and child guardianId 3 must put the head's fullUrl
     * on the child's guardian extension, and no member may point at itself.
     */
    @Test
    void createHouseholdMembers_uhis2725_childGuardianExtensionPointsAtHead() {
        when(fhirUtils.getUniqueId()).thenReturn("head", "wife", "child");
        HouseholdMemberDTO head = bundleMember("head", "3", null);
        HouseholdMemberDTO wife = bundleMember("wife", "4", null);
        HouseholdMemberDTO child = bundleMember("child", "5", 3L);

        Bundle bundle = mapMembersThroughRealMapper(List.of(head, wife, child));

        String headFullUrl = fullUrlOf(bundle, "head");
        RelatedPerson childPerson = relatedPersonNamed(bundle, "child");
        Assertions.assertEquals(headFullUrl, guardianReferenceOf(childPerson));
        assertNoSelfGuardian(bundle);
    }

    /** A device-supplied guardianFhirId that is the member's own fullUrl must not be written. */
    @Test
    void createHouseholdMembers_deviceSuppliedSelfGuardian_isNotWritten() {
        when(fhirUtils.getUniqueId()).thenReturn("only");
        HouseholdMemberDTO member = bundleMember("only", "9", null);
        member.setGuardianFhirId(Constants.FHIR_BASE_URL + "member" + "only");

        Bundle bundle = mapMembersThroughRealMapper(List.of(member));

        Assertions.assertNull(guardianReferenceOf(relatedPersonNamed(bundle, "only")));
    }

    /** UHIS-2711: chiefdom and village codes are fetched once; only the member sequence stays a live call. */
    @Test
    void createHouseholdMembers_uhis2711_cachesChiefdomAndVillageCodes() {
        when(fhirUtils.getUniqueId()).thenReturn("head", "wife", "child");
        HouseholdMemberDTO head = bundleMember("head", "3", null);
        HouseholdMemberDTO wife = bundleMember("wife", "4", null);
        HouseholdMemberDTO child = bundleMember("child", "5", null);

        mapMembersThroughRealMapper(List.of(head, wife, child));

        verify(adminServiceApiInterface, times(1)).getHealthFacilityByFhirId(any(), any(), any());
        verify(adminServiceApiInterface, times(1)).getVillageDetailsByVillageId(any(), any(), any());
        verify(adminServiceApiInterface, times(3)).getMemberSequenceByVillageId(any(), any(), any());
        Assertions.assertNotNull(head.getPatientId());
        Assertions.assertNotNull(child.getPatientId());
    }

    /** UHIS-2711: the village code cache is keyed by village, so a second village is still looked up. */
    @Test
    void createHouseholdMembers_uhis2711_looksUpEachVillageCodeOnce() {
        when(fhirUtils.getUniqueId()).thenReturn("first", "second", "third");
        HouseholdMemberDTO first = bundleMember("first", "3", null);
        HouseholdMemberDTO second = bundleMember("second", "4", null);
        second.setVillageId(2L);
        HouseholdMemberDTO third = bundleMember("third", "5", null);
        third.setVillageId(2L);

        mapMembersThroughRealMapper(List.of(first, second, third));

        verify(adminServiceApiInterface, times(1)).getHealthFacilityByFhirId(any(), any(), any());
        verify(adminServiceApiInterface, times(1)).getVillageDetailsByVillageId(any(), any(),
                argThat(request -> request != null && Long.valueOf(1L).equals(request.getId())));
        verify(adminServiceApiInterface, times(1)).getVillageDetailsByVillageId(any(), any(),
                argThat(request -> request != null && Long.valueOf(2L).equals(request.getId())));
        verify(adminServiceApiInterface, times(3)).getMemberSequenceByVillageId(any(), any(), any());
    }

    private Bundle mapMembersThroughRealMapper(List<HouseholdMemberDTO> members) {
        return mapMembersThroughRealMapper(members, null);
    }

    /**
     * Runs members through processHouseholdMembersWithGuardianResolution with the real FhirMapper.
     * householdIdForMembers is null for the create flow and the household's Group id for the update flow.
     */
    private Bundle mapMembersThroughRealMapper(List<HouseholdMemberDTO> members, String householdIdForMembers) {
        installRealMapper();
        try {
            HouseholdDTO household = new HouseholdDTO();
            household.setHouseholdMembers(members);
            Bundle bundle = new Bundle();
            ReflectionTestUtils.invokeMethod(householdService, "processHouseholdMembersWithGuardianResolution",
                    household, bundle, new ArrayList<Group.GroupCharacteristicComponent>(), householdIdForMembers);
            return bundle;
        } finally {
            restoreMockMapper();
        }
    }

    /** Swaps in the real FhirMapper, records setBundle calls into the target bundle and stubs patientId lookups. */
    private void installRealMapper() {
        FhirMapper realMapper = new FhirMapper();
        ReflectionTestUtils.setField(realMapper, "fhirUtils", fhirUtils);
        ReflectionTestUtils.setField(householdService, "fhirMapper", realMapper);
        doAnswer(invocation -> {
            Bundle target = invocation.getArgument(4);
            target.addEntry()
                    .setFullUrl(invocation.getArgument(1))
                    .setResource(invocation.getArgument(3))
                    .getRequest()
                    .setMethod(invocation.getArgument(2))
                    .setUrl(invocation.getArgument(0));
            return null;
        }).when(fhirUtils).setBundle(anyString(), anyString(), any(), any(), any(Bundle.class), any());

        HealthFacilityRequestDTO facility = new HealthFacilityRequestDTO();
        Chiefdom chiefdom = new Chiefdom();
        chiefdom.setCode("1");
        facility.setChiefdom(chiefdom);
        when(adminServiceApiInterface.getHealthFacilityByFhirId(any(), any(), any())).thenReturn(facility);
        when(adminServiceApiInterface.getMemberSequenceByVillageId(any(), any(), any())).thenReturn(1L);
        when(adminServiceApiInterface.getVillageDetailsByVillageId(any(), any(), any()))
                .thenReturn(TestDataProvider.getVillageDTO());

        TestDataProvider.init();
        TestDataProvider.getStaticMock();
    }

    private void restoreMockMapper() {
        ReflectionTestUtils.setField(householdService, "fhirMapper", fhirMapper);
        TestDataProvider.cleanUp();
    }

    private static List<String> householdIdsOf(RelatedPerson person) {
        return person.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.HOUSEHOLD_ID_SYSTEM_URL.equals(identifier.getSystem()))
                .map(org.hl7.fhir.r4.model.Identifier::getValue)
                .toList();
    }

    private static Bundle.BundleEntryComponent relatedPersonEntryNamed(Bundle bundle, String name) {
        return bundle.getEntry().stream()
                .filter(entry -> entry.getResource() instanceof RelatedPerson person
                        && name.equals(person.getNameFirstRep().getText()))
                .findFirst()
                .orElseThrow();
    }

    /**
     * Household update with a new member (no FHIR id), as data migration sends it: the household id must be
     * on the member before mapping, so the new RelatedPerson is POSTed with the household-id identifier.
     */
    @Test
    void updateHousehold_newMemberWithoutId_getsHouseholdIdIdentifier() {
        when(fhirUtils.getUniqueId()).thenReturn("newMember");
        stubHouseholdUpdateWithLocationAndMember();
        HouseholdMemberDTO newMember = bundleMember("newMember", "ref-new", null);
        Assertions.assertNull(newMember.getId());
        Assertions.assertNull(newMember.getHouseholdId());
        HouseholdDTO householdDTO = getHouseholdForMemberIdTest(newMember);
        householdDTO.setHouseholdMembers(new ArrayList<>(List.of(newMember)));
        ArgumentCaptor<Bundle> posted = ArgumentCaptor.forClass(Bundle.class);

        installRealMapper();
        try {
            householdService.updateHousehold(householdDTO);
        } finally {
            restoreMockMapper();
        }

        verify(fhirBundlePoster).post(posted.capture());
        Bundle.BundleEntryComponent entry = relatedPersonEntryNamed(posted.getValue(), "newMember");
        Assertions.assertEquals(Bundle.HTTPVerb.POST, entry.getRequest().getMethod());
        Assertions.assertEquals(List.of(HOUSEHOLD_ID_TEST), householdIdsOf((RelatedPerson) entry.getResource()));
        Assertions.assertEquals(HOUSEHOLD_ID_TEST, newMember.getHouseholdId());
    }

    /** New member in the update flow, mapped directly: household id set before mapping, identifier written once. */
    @Test
    void processHouseholdMembers_updateFlow_newMemberGetsHouseholdIdBeforeMapping() {
        when(fhirUtils.getUniqueId()).thenReturn("newMember");
        HouseholdMemberDTO newMember = bundleMember("newMember", "ref-new", null);

        Bundle bundle = mapMembersThroughRealMapper(List.of(newMember), HOUSEHOLD_ID_TEST);

        Assertions.assertEquals(HOUSEHOLD_ID_TEST, newMember.getHouseholdId());
        Assertions.assertEquals(List.of(HOUSEHOLD_ID_TEST), householdIdsOf(relatedPersonNamed(bundle, "newMember")));
    }

    /** Existing member (has a FHIR id) in the update flow: still PUT, still gets the household-id identifier. */
    @Test
    void processHouseholdMembers_updateFlow_existingMemberKeepsBehaviour() {
        stubHouseholdUpdateWithLocationAndMember();
        HouseholdMemberDTO existing = getExistingMemberForUpdate(PATIENT_ID_TEST);
        existing.setGender("female");
        existing.setLatitude(1.0);
        existing.setLongitude(1.0);

        Bundle bundle = mapMembersThroughRealMapper(List.of(existing), HOUSEHOLD_ID_TEST);

        Assertions.assertEquals(HOUSEHOLD_ID_TEST, existing.getHouseholdId());
        Bundle.BundleEntryComponent entry = relatedPersonEntryNamed(bundle, TestConstants.NAME);
        Assertions.assertEquals(Bundle.HTTPVerb.PUT, entry.getRequest().getMethod());
        Assertions.assertEquals(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                Constants.FORWARD_SLASH, MEMBER_ID_TEST), entry.getRequest().getUrl());
        Assertions.assertEquals(List.of(HOUSEHOLD_ID_TEST), householdIdsOf((RelatedPerson) entry.getResource()));
    }

    /** A null householdIdForMembers (create flow) leaves the member's own householdId untouched: null stays null. */
    @Test
    void processHouseholdMembers_nullHouseholdId_newMemberHouseholdIdStaysNull() {
        when(fhirUtils.getUniqueId()).thenReturn("newMember");
        HouseholdMemberDTO newMember = bundleMember("newMember", "ref-new", null);

        Bundle bundle = mapMembersThroughRealMapper(List.of(newMember), null);

        Assertions.assertNull(newMember.getHouseholdId());
        Assertions.assertTrue(householdIdsOf(relatedPersonNamed(bundle, "newMember")).isEmpty());
    }

    /** A null householdIdForMembers never clears a householdId the caller already put on the member. */
    @Test
    void processHouseholdMembers_nullHouseholdId_keepsCallerHouseholdId() {
        when(fhirUtils.getUniqueId()).thenReturn("newMember");
        HouseholdMemberDTO newMember = bundleMember("newMember", "ref-new", null);
        newMember.setHouseholdId("callerHousehold");

        Bundle bundle = mapMembersThroughRealMapper(List.of(newMember), null);

        Assertions.assertEquals("callerHousehold", newMember.getHouseholdId());
        Assertions.assertEquals(List.of("callerHousehold"), householdIdsOf(relatedPersonNamed(bundle, "newMember")));
    }

    /**
     * Create flow is unchanged: members are POSTed without household-id (the Group id is not known yet), and
     * updateHouseholdIdInMemberResource stamps it after the Group is created.
     */
    @Test
    void createHousehold_membersGetHouseholdIdOnlyFromPostCreateStamp() {
        when(fhirUtils.getUniqueId()).thenReturn("location", "head");
        HouseholdMemberDTO head = bundleMember("head", "ref-head", null);
        HouseholdDTO householdDTO = new HouseholdDTO();
        householdDTO.setName(TestConstants.NAME);
        householdDTO.setHouseholdNo("H0090");
        householdDTO.setVillageId("1");
        householdDTO.setLatitude(1.0);
        householdDTO.setLongitude(1.0);
        householdDTO.setProvenance(TestDataProvider.getProvenance());
        householdDTO.setHouseholdMembers(new ArrayList<>(List.of(head)));

        // Stored Group as FHIR returns it after the create: the member characteristic is keyed by the
        // patientId generated during the create, so build it when the Group is read back.
        RelatedPerson stored = new RelatedPerson();
        stored.setId(MEMBER_ID_TEST);
        Bundle memberBundle = new Bundle();
        memberBundle.addEntry().setResource(stored);
        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Group?_id")), any()))
                .thenAnswer(invocation -> {
                    Group storedGroup = new Group();
                    storedGroup.setId(HOUSEHOLD_ID_TEST);
                    storedGroup.addCharacteristic().setCode(new CodeableConcept().setText(head.getPatientId()))
                            .setValue(new Reference(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                                    Constants.FORWARD_SLASH, MEMBER_ID_TEST)));
                    Bundle groupBundle = new Bundle();
                    groupBundle.addEntry().setResource(storedGroup);
                    return groupBundle;
                });
        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("RelatedPerson?_id")), any()))
                .thenReturn(memberBundle);
        when(fhirUtils.getIdFromHistoryUrl(any())).thenReturn(MEMBER_ID_TEST);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(Map.of(String.valueOf(ResourceType.Group),
                List.of(HOUSEHOLD_ID_TEST)));
        when(fhirBundlePoster.post(any(Bundle.class)))
                .thenReturn(new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK));
        ArgumentCaptor<Bundle> posted = ArgumentCaptor.forClass(Bundle.class);

        installRealMapper();
        try {
            householdService.createHousehold(householdDTO);
        } finally {
            restoreMockMapper();
        }

        verify(fhirBundlePoster, times(2)).post(posted.capture());
        RelatedPerson created = (RelatedPerson) relatedPersonEntryNamed(posted.getAllValues().get(0), "head").getResource();
        Assertions.assertTrue(householdIdsOf(created).isEmpty());
        RelatedPerson stamped = posted.getAllValues().get(1).getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(RelatedPerson.class::isInstance)
                .map(RelatedPerson.class::cast)
                .findFirst().orElseThrow();
        Assertions.assertEquals(List.of(HOUSEHOLD_ID_TEST), householdIdsOf(stamped));
        Assertions.assertEquals(HOUSEHOLD_ID_TEST, head.getHouseholdId());
    }

    private HouseholdMemberDTO bundleMember(String name, String referenceId, Long guardianId) {
        HouseholdMemberDTO member = new HouseholdMemberDTO();
        member.setName(name);
        member.setGender("male");
        member.setPhoneNumber("000");
        member.setReferenceId(referenceId);
        member.setGuardianId(guardianId);
        member.setVillageId(1L);
        member.setLatitude(1.0);
        member.setLongitude(1.0);
        member.setDateOfBirth(new Date());
        ProvenanceDTO provenance = TestDataProvider.getProvenance();
        provenance.setSpiceUserId(1L);
        member.setProvenance(provenance);
        return member;
    }

    private RelatedPerson relatedPersonNamed(Bundle bundle, String name) {
        return bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(RelatedPerson.class::isInstance)
                .map(RelatedPerson.class::cast)
                .filter(person -> name.equals(person.getNameFirstRep().getText()))
                .findFirst()
                .orElseThrow();
    }

    private String fullUrlOf(Bundle bundle, String name) {
        return bundle.getEntry().stream()
                .filter(entry -> entry.getResource() instanceof RelatedPerson person
                        && name.equals(person.getNameFirstRep().getText()))
                .map(Bundle.BundleEntryComponent::getFullUrl)
                .findFirst()
                .orElseThrow();
    }

    private String guardianReferenceOf(RelatedPerson person) {
        return person.getExtension().stream()
                .filter(ext -> FhirIdentifierConstants.GUARDIAN_EXTENSION_URL.equals(ext.getUrl()))
                .map(ext -> ((Reference) ext.getValue()).getReference())
                .findFirst()
                .orElse(null);
    }

    private void assertNoSelfGuardian(Bundle bundle) {
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (!(entry.getResource() instanceof RelatedPerson person)) {
                continue;
            }
            String guardian = guardianReferenceOf(person);
            if (guardian == null) {
                continue;
            }
            Assertions.assertNotEquals(entry.getFullUrl(), guardian);
            if (person.hasId()) {
                Assertions.assertNotEquals(person.getIdPart(), guardian);
                Assertions.assertNotEquals(Constants.FHIR_BASE_URL + person.getIdPart(), guardian);
            }
        }
    }

    /**
     * UHIS-3051: an empty id list must not reach FHIR, where {@code RelatedPerson?_id=&_count=0}
     * becomes a COUNT over every RelatedPerson in the district partition.
     */
    @Test
    void getHouseHoldByMemberIds_emptyOrNullIds_skipsFhirCall() {
        List<HouseholdMemberDTO> fromEmpty = householdService.getHouseHoldByMemberIds(List.of());
        List<HouseholdMemberDTO> fromNull = householdService.getHouseHoldByMemberIds(null);

        Assertions.assertTrue(fromEmpty.isEmpty());
        Assertions.assertTrue(fromNull.isEmpty());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(anyString());
        verify(restApiUtil, never()).getBatchRequest(anyString(), any());
        verify(fhirMapper, times(2)).toHouseholdMembers(argThat(bundle -> bundle.getEntry().isEmpty()));
    }

    @Test
    void updateHouseholdIdInMemberResource_noMembers_skipsLookupAndEmptyTransaction() {
        HouseholdDTO householdDTO = new HouseholdDTO();
        householdDTO.setId(TestConstants.STRING_THREE);
        householdDTO.setProvenance(TestDataProvider.getProvenance());
        householdDTO.setHouseholdMembers(new ArrayList<>());

        ReflectionTestUtils.invokeMethod(householdService, "updateHouseholdIdInMemberResource", householdDTO);

        verify(restApiUtil, never()).getBatchRequest(anyString(), any());
        verify(fhirBundlePoster, never()).post(any(Bundle.class));
    }

    @Test
    void updateHouseholdIdInMemberResource_withMembers_linksMembersToHousehold() {
        HouseholdMemberDTO first = new HouseholdMemberDTO();
        first.setId(TestConstants.STRING_THREE);
        HouseholdMemberDTO second = new HouseholdMemberDTO();
        second.setId(TestConstants.TWO_STR);
        HouseholdDTO householdDTO = new HouseholdDTO();
        householdDTO.setId(TestConstants.ONE_STR);
        householdDTO.setProvenance(TestDataProvider.getProvenance());
        householdDTO.setHouseholdMembers(List.of(first, second));

        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setId(TestConstants.STRING_THREE);
        Bundle memberBundle = new Bundle();
        memberBundle.addEntry().setResource(relatedPerson);
        String memberUrl = String.format(Constants.HOUSEHOLD_MEMBER_LIST,
                String.join(Constants.COMMA, TestConstants.STRING_THREE, TestConstants.TWO_STR), 2);
        when(fhirBundlePoster.resolveDistrictCode(TestConstants.TWO_STR)).thenReturn(TestConstants.TWO_STR);
        when(restApiUtil.getBatchRequest(memberUrl, TestConstants.TWO_STR)).thenReturn(memberBundle);
        when(fhirUtils.getIdFromHistoryUrl(any())).thenReturn(TestConstants.STRING_THREE);

        ReflectionTestUtils.invokeMethod(householdService, "updateHouseholdIdInMemberResource", householdDTO);

        verify(restApiUtil, times(1)).getBatchRequest(memberUrl, TestConstants.TWO_STR);
        verify(fhirBundlePoster, times(1)).post(any(Bundle.class));
        Assertions.assertEquals(TestConstants.ONE_STR, relatedPerson.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.HOUSEHOLD_ID_SYSTEM_URL.equals(identifier.getSystem()))
                .findFirst().orElseThrow().getValue());
    }
}
