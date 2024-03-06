package com.mdtlabs.coreplatform.fhirmapper.household.service.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;
import ca.uhn.fhir.rest.client.api.IGenericClient;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Device;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.household.service.HouseholdService;

/**
 * <p>
 * This class is a service class to perform operation on Household
 * operations.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Feb 05, 2024
 */
@Service
public class HouseholdServiceImpl implements HouseholdService {

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    @Autowired
    private FhirMapper fhirMapper;

    @Autowired
    private FhirUtils fhirUtils;

    @Autowired
    private RestApiUtil restApiUtil;

    @Override
    public HouseholdDTO createHousehold(HouseholdDTO householdDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String uuid = fhirUtils.getUniqueId();
        Group group = fhirMapper.setGroup(householdDTO, new Group());
        String locationUrl = postBundleLocation(uuid, householdDTO, bundle);
        group.getCharacteristic().add(new Group.GroupCharacteristicComponent().setValue(new Reference(locationUrl)));
        String deviceUrl = postBundleDevice(uuid, householdDTO, bundle);
        group.addMember(new Group.GroupMemberComponent().setEntity(new Reference(deviceUrl)));

        for (HouseholdMemberDTO member : householdDTO.getHouseholdMembers()) {
            String url = validateMember(member);
            if (Objects.isNull(url)) {
                url = postBundleHouseholdMember(member, bundle);
            }
            fhirMapper.setGroupCharacteristicComponent(group.getCharacteristic(), url, member);
        }
        fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_GROUP, Constants.BACK_SLASH,
                Constants.FHIR_BASE_URL, Constants.FHIR_RESOURCE_GROUP, uuid), StringUtil.concatString(Constants.FHIR_BASE_URL,
                Constants.FHIR_RESOURCE_GROUP, uuid), Bundle.HTTPVerb.POST, group, bundle, householdDTO.getProvenance());
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        return constructHouseholdResponse(householdDTO, responseEntity.getBody());
    }

    /**
     * Validate Household members
     * @param householdMemberDTO Member details
     * @return Member url
     */
    private String validateMember(HouseholdMemberDTO householdMemberDTO) {
        Bundle bundle = getRelatedPersonByPatientId(householdMemberDTO.getPatientId());
        String url = null;
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            RelatedPerson relatedPerson  = (RelatedPerson) entry.getResource();
            url = StringUtil.concatString(Constants.FHIR_RESOURCE_RELATED_PERSON, Constants.BACK_SLASH,
                    fhirUtils.getIdFromReference(StringUtil.concatString(Constants.BACK_SLASH,
                            Constants.FHIR_RESOURCE_RELATED_PERSON,
                            Constants.FHIR_PATIENT_ID_REGEX), relatedPerson.getId()));
        }
        return url;
    }

    /**
     * Construct Response for household create, sets a Fhir id to household and member
     *
     * @param householdDTO    HouseHold and member Details
     * @param fhirResponseDTO Fhir household create Response
     * @return householdDTO - with FHIR id
     */
    private HouseholdDTO constructHouseholdResponse(HouseholdDTO householdDTO, FhirResponseDTO fhirResponseDTO) {
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(fhirResponseDTO);
        householdDTO.setId(!Objects.isNull(response.get(Constants.FHIR_RESOURCE_GROUP))
                ? response.get(Constants.FHIR_RESOURCE_GROUP).get(Constants.ZERO) : null);
        Bundle memberBundle = getHouseholdById(householdDTO.getId());
        Map<String, String> memberIds = new HashMap<>();
        memberBundle.getEntry().forEach(entry -> {
            Group groupRes = (Group) entry.getResource();
            groupRes.getCharacteristic().forEach(charV -> {
                String[] parts = charV.getValueReference().getReference().split(Constants.BACK_SLASH);
                memberIds.put(charV.getCode().getText(), parts[1]);
            });
        });
        householdDTO.getHouseholdMembers().forEach(member -> {
            member.setId(memberIds.get(member.getPatientId()));
        });
        return householdDTO;
    }

    @Override
    public HouseholdMemberDTO createHouseholdMember(HouseholdMemberDTO householdMemberDTO) {
        String id = validateMember(householdMemberDTO);
        if (Objects.isNull(id)) {
            Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
            Bundle groupValue = getHouseholdById(householdMemberDTO.getHouseholdId());
            groupValue.getEntry().forEach(entry -> {
                Group group = (Group) entry.getResource();
                String memberUrl = postBundleHouseholdMember(householdMemberDTO, bundle);
                fhirMapper.setGroupCharacteristicComponent(group.getCharacteristic(), memberUrl, householdMemberDTO);
                fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_GROUP, Constants.BACK_SLASH,
                                householdMemberDTO.getHouseholdId()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, householdMemberDTO.getHouseholdId()),
                        Bundle.HTTPVerb.PUT, group, bundle, householdMemberDTO.getProvenance());
            });
            ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                    restApiUtil.constructRequestEntity(bundle));
            if (Objects.isNull(responseEntity.getBody())) {
                throw new Validation(1006);
            }
            Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
            householdMemberDTO.setId(response.get(Constants.FHIR_RESOURCE_RELATED_PERSON).get(Constants.ZERO));
        } else {
            householdMemberDTO.setId(id);
        }
        return householdMemberDTO;
    }

    /**
     * Add Entry in bundle for member
     *
     * @param householdMemberDTO member details
     * @param bundle             FHIR bundle
     * @return member reference
     */
    private String postBundleHouseholdMember(HouseholdMemberDTO householdMemberDTO, Bundle bundle) {
        String uuid = fhirUtils.getUniqueId();
        String url = StringUtil.concatString(Constants.FHIR_RESOURCE_RELATED_PERSON, Constants.BACK_SLASH,
                Constants.FHIR_BASE_URL, householdMemberDTO.getHouseholdRelationship(), uuid);
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, householdMemberDTO.getHouseholdRelationship(), uuid);
        RelatedPerson relatedPerson = fhirMapper.setRelatedPerson(householdMemberDTO, new RelatedPerson());
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, relatedPerson, bundle, householdMemberDTO.getProvenance());
        return url;
    }

    /**
     * Add Entry in bundle for Device
     *
     * @param uuid         unique Id
     * @param householdDTO Household details
     * @param bundle       FHIR Bundle Object
     * @return Device Reference
     */
    private String postBundleDevice(String uuid, HouseholdDTO householdDTO, Bundle bundle) {
        uuid = fhirUtils.getUniqueId();
        String url = StringUtil.concatString(Constants.FHIR_RESOURCE_DEVICE, Constants.BACK_SLASH,
                Constants.FHIR_BASE_URL, Constants.FHIR_RESOURCE_DEVICE, uuid);
        Device device = fhirMapper.setDeviceEntity(householdDTO, new Device());
        fhirUtils.setBundle(url, StringUtil.concatString(Constants.FHIR_BASE_URL, Constants.FHIR_RESOURCE_DEVICE, uuid),
                Bundle.HTTPVerb.POST, device, bundle, householdDTO.getProvenance());
        return url;

    }

    /**
     * Add Entry in bundle for Location
     *
     * @param uuid         unique Id
     * @param householdDTO Household details
     * @param bundle       FHIR Bundle Object
     * @return Location Reference
     */
    private String postBundleLocation(String uuid, HouseholdDTO householdDTO, Bundle bundle) {
        String url = StringUtil.concatString(Constants.FHIR_RESOURCE_LOCATION, Constants.BACK_SLASH, Constants.FHIR_BASE_URL,
                Constants.FHIR_RESOURCE_LOCATION, uuid);
        Location location = fhirMapper.setLocation(new Location(), householdDTO);
        fhirUtils.setBundle(url, StringUtil.concatString(Constants.FHIR_BASE_URL, Constants.FHIR_RESOURCE_LOCATION,
                uuid), Bundle.HTTPVerb.POST, location, bundle, householdDTO.getProvenance());
        return url;
    }

    @Override
    public HouseholdDTO updateHousehold(HouseholdDTO householdDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Bundle groupValue = getHouseholdById(householdDTO.getId());
        groupValue.getEntry().forEach(entry -> {
            Group group = (Group) entry.getResource();
            group = fhirMapper.setGroup(householdDTO, group);
            fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_GROUP, Constants.BACK_SLASH,
                    householdDTO.getId()), StringUtil.concatString(Constants.FHIR_BASE_URL,
                    householdDTO.getId()), Bundle.HTTPVerb.PUT, group, bundle, householdDTO.getProvenance());
        });
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        return !Objects.isNull(response.get(Constants.FHIR_RESOURCE_GROUP)) ? householdDTO : null;
    }

    @Override
    public HouseholdMemberDTO updateHouseholdMember(HouseholdMemberDTO householdMemberDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Bundle bundleResponse = getHouseholdMemberById(householdMemberDTO.getId());
        bundleResponse.getEntry().forEach(entry -> {
            RelatedPerson relatedPerson = (RelatedPerson) entry.getResource();
            fhirMapper.setRelatedPerson(householdMemberDTO, relatedPerson);
            String url = StringUtil.concatString(Constants.FHIR_RESOURCE_RELATED_PERSON,
                    Constants.BACK_SLASH, householdMemberDTO.getId());
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, householdMemberDTO.getId());
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.PUT, relatedPerson, bundle, householdMemberDTO.getProvenance());
        });
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        return !Objects.isNull(response.get(Constants.FHIR_RESOURCE_RELATED_PERSON)) ? householdMemberDTO : null;
    }

    @Override
    public HouseholdDTO getHousehold(String groupId) {
        Bundle bundle = getHouseholdById(groupId);
        return fhirMapper.mapGroupResourceIntoHouseHold(bundle);
    }

    /**
     * Get Household member by id
     *
     * @param memberId member
     * @return Bundle Object
     */
    private Bundle getHouseholdMemberById(String memberId) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search().forResource(RelatedPerson.class)
                .where(RelatedPerson.RES_ID.exactly().identifier(memberId))
                .returnBundle(Bundle.class).execute();
    }

    /**
     * Get Household member by Identifier patientId
     *
     * @param patientId patientId value
     * @return Bundle Object
     */
    private Bundle getRelatedPersonByPatientId(String patientId) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search().forResource(RelatedPerson.class)
                .where(RelatedPerson.IDENTIFIER.exactly().systemAndValues(Constants.EXAMPLE_SYSTEM_URL, patientId))
                .returnBundle(Bundle.class).execute();
    }

    /**
     * get household members by patientId
     *
     * @param patientId a household member PatientId.
     * @return HouseholdMemberDTO object
     */
    public HouseholdMemberDTO getHouseholdMemberByPatientId(String patientId) {
        List<HouseholdMemberDTO> householdMemberDTOS = fhirMapper.mapRelatedPersonToHouseholdmember(getRelatedPersonByPatientId(patientId));
        if (!Objects.isNull(householdMemberDTOS) && householdMemberDTOS.isEmpty()) {
            throw new DataNotFoundException(1007);
        }
        return householdMemberDTOS.getFirst();
    }

    /**
     * Get Household by id
     *
     * @param groupId household id
     * @return Bundle Object
     */
    private Bundle getHouseholdById(String groupId) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search().forResource(Group.class)
                .where(Group.RES_ID.exactly().identifier(groupId))
                .returnBundle(Bundle.class).execute();
    }


}
