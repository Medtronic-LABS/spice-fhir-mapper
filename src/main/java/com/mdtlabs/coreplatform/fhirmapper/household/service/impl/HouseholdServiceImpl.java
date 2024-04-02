package com.mdtlabs.coreplatform.fhirmapper.household.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import ca.uhn.fhir.rest.client.api.IGenericClient;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdReferenceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Device;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Quantity;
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
import com.mdtlabs.coreplatform.fhirmapper.common.CodeDetailsConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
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
        String deviceUrl = postBundleDevice(householdDTO, bundle);
        group.addMember(new Group.GroupMemberComponent().setEntity(new Reference(deviceUrl)));
        if (Objects.nonNull(householdDTO.getHouseholdMembers())) {
            for (HouseholdMemberDTO member : householdDTO.getHouseholdMembers()) {
                String url = postBundleHouseholdMember(member, bundle);
                fhirMapper.setGroupCharacteristicComponent(group.getCharacteristic(), url, member);
            }
        }
        fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_GROUP, Constants.FORWARD_SLASH,
                        Constants.FHIR_BASE_URL, Constants.FHIR_RESOURCE_GROUP, uuid),
                StringUtil.concatString(Constants.FHIR_BASE_URL,
                        Constants.FHIR_RESOURCE_GROUP, uuid),
                Bundle.HTTPVerb.POST,
                group,
                bundle,
                householdDTO.getProvenance());
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        return constructHouseholdResponse(householdDTO, responseEntity.getBody());
    }

    /**
     * Construct Response for household create, sets a Fhir id to household and member
     *
     * @param householdDTO    HouseHold and member Details
     * @param fhirResponseDTO Fhir household create Response
     * @return householdDTO - with FHIR id
     */
    private HouseholdDTO constructHouseholdResponse(HouseholdDTO householdDTO, FhirResponseDTO fhirResponseDTO) {
        householdDTO.setId(getIdFromFhirResponse(fhirResponseDTO, Constants.FHIR_RESOURCE_GROUP));
        Bundle memberBundle = getHouseholdById(householdDTO.getId());
        Map<String, String> memberIds = new HashMap<>();
        memberBundle.getEntry().forEach(entry -> {
            Group groupRes = (Group) entry.getResource();
            groupRes.getCharacteristic().forEach(charV -> {
                if (charV.getValue() instanceof Reference) {
                    String[] parts = charV.getValueReference().getReference().split(Constants.FORWARD_SLASH);
                    memberIds.put(charV.getCode().getText(), parts[1]);
                }
            });
        });
        if (Objects.nonNull(householdDTO.getHouseholdMembers())) {
            householdDTO.getHouseholdMembers().forEach(member -> {
                member.setId(memberIds.get(member.getPatientId()));
                member.setHouseholdId(householdDTO.getId());
            });
        }
        return householdDTO;
    }

    /**
     * Retrieves the ID of a specific resource from a FHIR response DTO.
     *
     * @param fhirResponseDTO FhirResponseDTO is an object that contains the response data from a FHIR
     *                        (Fast Healthcare Interoperability Resources) API. It likely includes information about a specific
     *                        resource in the FHIR system, such as a patient, practitioner, or observation.
     * @param resource        Resource is a string parameter that represents the type of resource for which you
     *                        want to retrieve the ID from the FHIR response.
     * @return Returning the ID of a specific resource from a FHIR response. If the ID is
     * found in the response for the specified resource, it will return the first ID in the list. If the ID
     * is not found or the list is empty, it will return null.
     */
    private String getIdFromFhirResponse(FhirResponseDTO fhirResponseDTO, String resource) {
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(fhirResponseDTO);
        return (!Objects.isNull(response.get(resource)) && !response.get(resource).isEmpty())
                ? response.get(resource).getFirst() : null;
    }

    @Override
    public HouseholdMemberDTO createHouseholdMember(HouseholdMemberDTO householdMemberDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Bundle groupValue = getHouseholdById(householdMemberDTO.getHouseholdId());
        groupValue.getEntry().forEach(entry -> {
            Group group = (Group) entry.getResource();
            String memberUrl = postBundleHouseholdMember(householdMemberDTO, bundle);

            fhirMapper.setGroupCharacteristicComponent(group.getCharacteristic(), memberUrl, householdMemberDTO);
            fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_GROUP, Constants.FORWARD_SLASH,
                            householdMemberDTO.getHouseholdId()),
                    StringUtil.concatString(Constants.FHIR_BASE_URL, householdMemberDTO.getHouseholdId()),
                    Bundle.HTTPVerb.PUT, group, bundle, householdMemberDTO.getProvenance());
        });
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        householdMemberDTO.setId(getIdFromFhirResponse(responseEntity.getBody(),
                Constants.FHIR_RESOURCE_RELATED_PERSON));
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
        String url = StringUtil.concatString(Constants.FHIR_RESOURCE_RELATED_PERSON, Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, householdMemberDTO.getHouseholdHeadRelationship(), uuid);
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL,
                householdMemberDTO.getHouseholdHeadRelationship(),
                uuid);
        RelatedPerson relatedPerson = fhirMapper.setRelatedPerson(householdMemberDTO, new RelatedPerson());
        fhirUtils.setBundle(url,
                fullUrl,
                Bundle.HTTPVerb.POST,
                relatedPerson,
                bundle,
                householdMemberDTO.getProvenance());
        return url;
    }

    /**
     * Add Entry in bundle for Device
     *
     * @param householdDTO Household details
     * @param bundle       FHIR Bundle Object
     * @return Device Reference
     */
    private String postBundleDevice(HouseholdDTO householdDTO, Bundle bundle) {
        String uuid = fhirUtils.getUniqueId();
        String url = StringUtil.concatString(Constants.FHIR_RESOURCE_DEVICE, Constants.FORWARD_SLASH,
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
        String url = StringUtil.concatString(Constants.FHIR_RESOURCE_LOCATION,
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                Constants.FHIR_RESOURCE_LOCATION,
                uuid);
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
            group.getCharacteristic().stream().forEach(characteristicComponent -> {
                if (characteristicComponent.getValue() instanceof Reference) {
                    String valueReference = characteristicComponent.getValueReference().getReference();
                    if (valueReference.startsWith(Constants.FHIR_RESOURCE_LOCATION)) {
                        Bundle locationBundle = getLocationByIds(List.of(fhirUtils.getIdFromReference(valueReference)));
                        locationBundle.getEntry().forEach(resource -> {
                            Location location = (Location) resource.getResource();
                            fhirMapper.setLocation(location, householdDTO);
                            fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_LOCATION,
                                            Constants.FORWARD_SLASH,
                                            fhirUtils.getIdFromHistoryUrl(location.getId())), Constants.EMPTY_SPACE,
                                    Bundle.HTTPVerb.PUT, location, bundle, householdDTO.getProvenance());
                        });
                    }
                }
            });
            group.getMember().stream().forEach(groupMemberComponent -> {
                String valueReference = groupMemberComponent.getEntity().getReference();
                if (valueReference.startsWith(Constants.FHIR_RESOURCE_DEVICE)) {
                    Bundle deviceBundle = getDeviceByIds(List.of(fhirUtils.getIdFromReference(valueReference)));
                    deviceBundle.getEntry().forEach(resource -> {
                        Device device = (Device) resource.getResource();
                        device = fhirMapper.setDeviceEntity(householdDTO, device);
                        fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_DEVICE, Constants.FORWARD_SLASH,
                                        fhirUtils.getIdFromHistoryUrl(device.getId())), Constants.EMPTY_SPACE,
                                Bundle.HTTPVerb.PUT, device, bundle, householdDTO.getProvenance());
                    });
                }
            });
            fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_GROUP, Constants.FORWARD_SLASH,
                            householdDTO.getId()),
                    Constants.EMPTY_SPACE,
                    Bundle.HTTPVerb.PUT,
                    group,
                    bundle,
                    householdDTO.getProvenance());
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
                    Constants.FORWARD_SLASH, householdMemberDTO.getId());
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, householdMemberDTO.getId());
            fhirUtils.setBundle(url,
                    fullUrl,
                    Bundle.HTTPVerb.PUT,
                    relatedPerson,
                    bundle,
                    householdMemberDTO.getProvenance());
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
        HouseholdDTO householdDTO = new HouseholdDTO();
        bundle.getEntry().forEach(entry -> {
            Group group = (Group) entry.getResource();
            fhirMapper.toHousehold(group, householdDTO);
        });
        return householdDTO;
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
                .where(RelatedPerson.IDENTIFIER.exactly().systemAndValues(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, patientId))
                .returnBundle(Bundle.class).execute();
    }

    /**
     * get household members by patientId
     *
     * @param patientId a household member PatientId.
     * @return HouseholdMemberDTO object
     */
    public HouseholdMemberDTO getHouseholdMemberByPatientId(String patientId) {
        List<HouseholdMemberDTO> householdMemberDTOS = fhirMapper.toHouseholdMembers(
                getRelatedPersonByPatientId(patientId));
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

    /**
     * Get Location by ids
     *
     * @param locationIds - Location ids
     * @return - Bundle Object
     */
    private Bundle getLocationByIds(List<String> locationIds) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search().forResource(Location.class)
                .where(Location.RES_ID.exactly().codes(locationIds))
                .count(locationIds.size())
                .returnBundle(Bundle.class).execute();
    }

    /**
     * Get Device by ids
     *
     * @param deviceIds - Device ids
     * @return - Bundle Object
     */
    private Bundle getDeviceByIds(List<String> deviceIds) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search().forResource(Device.class)
                .where(Device.RES_ID.exactly().codes(deviceIds))
                .count(deviceIds.size())
                .returnBundle(Bundle.class).execute();
    }

    /**
     * Get Household member by ids
     *
     * @param householdMemberIds - Household member ids
     * @return - Bundle Object
     */
    private Bundle getHouseholdMemberByIds(List<String> householdMemberIds) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search().forResource(RelatedPerson.class)
                .where(RelatedPerson.RES_ID.exactly().codes(householdMemberIds))
                .count(householdMemberIds.size())
                .returnBundle(Bundle.class).execute();
    }

    /**
     * Get Household by villages
     *
     * @param villages - List of villages
     * @param skip     - skip
     * @param limit    - limit
     * @return - Bundle Object
     */
    private Bundle getHouseholdByVillages(List<String> villages, int skip, int limit) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search().forResource(Group.class)
                .where(Group.IDENTIFIER.exactly().systemAndValues(FhirIdentifierConstants.VILLAGE_SYSTEM_URL, villages))
                .sort().ascending(Group.RES_ID)
                .offset(skip)
                .count(limit)
                .returnBundle(Bundle.class).execute();
    }

    /**
     * {@inheritDoc}
     */
    public List<HouseholdDTO> getHouseholdList(RequestDTO requestDTO) {
        List<HouseholdDTO> householdList = new ArrayList<>();
        HouseholdReferenceDTO householdReference = mapGroupsToHouseholds(requestDTO, householdList);
        if (!householdList.isEmpty()) {
            mapMembersToHouseholds(householdList, householdReference);
            mapLocationToHouseholds(householdList, householdReference);
            mapDeviceToHouseholds(householdList, householdReference);
        }
        return householdList;
    }

    /**
     * Map group to households
     *
     * @param request       - RequestDTO
     * @param householdList - List of household
     * @return - Household Reference DTO
     */
    private HouseholdReferenceDTO mapGroupsToHouseholds(RequestDTO request, List<HouseholdDTO> householdList) {
        HouseholdReferenceDTO householdReference = new HouseholdReferenceDTO();
        Map<String, List<String>> householdMembers = new HashMap<>();
        Map<String, String> location = new HashMap<>();
        Map<String, String> device = new HashMap<>();
        Bundle groupBundle = getHouseholdByVillages(request.getVillages(), request.getSkip(), request.getLimit());
        groupBundle.getEntry().forEach(entry -> {
            HouseholdDTO householdDTO = new HouseholdDTO();
            Group group = (Group) entry.getResource();
            String householdId = fhirUtils.getIdFromHistoryUrl(group.getId());
            householdDTO.setId(householdId);
            householdDTO.setName(group.getName());
            householdDTO.setNoOfPeople(group.getQuantity());
            group.getIdentifier().forEach(identifier -> {
                if (identifier.getSystem().equals(FhirIdentifierConstants.HOUSEHOLD_NO_SYSTEM_URL)) {
                    householdDTO.setHouseholdNo(Long.valueOf(identifier.getValue()));
                }
                if (identifier.getSystem().equals(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)) {
                    householdDTO.setVillageId(identifier.getValue());
                }
            });
            List<String> memberIds = new ArrayList<>();
            List<String> memberLocationIds = new ArrayList<>();
            List<String> deviceIds = new ArrayList<>();
            group.getCharacteristic().forEach(characteristicComponent -> {
                if (characteristicComponent.getValue() instanceof CodeableConcept || characteristicComponent.getValue() instanceof Quantity) {
                    if (characteristicComponent.getCode().getText()
                            .equals(CodeDetailsConstants.OWNED_HAND_WASHING_FACILITY_WITH_SOAP)) {
                        householdDTO.setOwnedHandWashingFacilityWithSoap(characteristicComponent.getValueCodeableConcept()
                                .getCoding().getFirst().getCode().equals(Constants.YES_CODE));
                    } else if (characteristicComponent.getCode().getText()
                            .equals(CodeDetailsConstants.OWNED_AN_IMPROVED_LATRINE)) {
                        householdDTO.setOwnedAnImprovedLatrine(characteristicComponent.getValueCodeableConcept()
                                .getCoding().getFirst().getCode().equals(Constants.YES_CODE));
                    } else if (characteristicComponent.getCode().getText()
                            .equals(CodeDetailsConstants.OWNED_TREATED_BED_NET)) {
                        householdDTO.setOwnedTreatedBedNet(characteristicComponent.getValueCodeableConcept()
                                .getCoding().getFirst().getCode().equals(Constants.YES_CODE));
                    } else if (characteristicComponent.getCode().getText().equals(CodeDetailsConstants.BED_NET_COUNT)) {
                        householdDTO.setBedNetCount(characteristicComponent.getValueQuantity().getValue().intValue());
                    }
                }
                if (characteristicComponent.getValue() instanceof Reference) {
                    String valueReference = characteristicComponent.getValueReference().getReference();
                    if (valueReference.startsWith(Constants.FHIR_RESOURCE_RELATED_PERSON)) {
                        memberIds.add(fhirUtils.getIdFromReference(valueReference));
                    } else if (valueReference.startsWith(Constants.FHIR_RESOURCE_LOCATION)) {
                        memberLocationIds.add(fhirUtils.getIdFromReference(valueReference));
                    }
                }
            });
            group.getMember().stream().forEach(groupMemberComponent -> {
                String valueReference = groupMemberComponent.getEntity().getReference();
                if (valueReference.startsWith(Constants.FHIR_RESOURCE_DEVICE)) {
                    deviceIds.add(fhirUtils.getIdFromReference(valueReference));
                }
            });
            householdMembers.put(householdDTO.getId(), memberIds);
            location.put(householdDTO.getId(), memberLocationIds.getFirst());
            device.put(householdDTO.getId(), deviceIds.getFirst());
            householdList.add(householdDTO);
        });
        householdReference.setHouseholdMembers(householdMembers);
        householdReference.setLocation(location);
        householdReference.setDevice(device);
        return householdReference;
    }


    /**
     * Map members to households
     *
     * @param householdList      - List of household
     * @param householdReference - Household Reference DTO
     */
    private void mapMembersToHouseholds(List<HouseholdDTO> householdList, HouseholdReferenceDTO householdReference) {
        Map<String, RelatedPerson> relatedPersonMap = new HashMap<>();
        Map<String, List<String>> householdMembers = householdReference.getHouseholdMembers();
        List<String> householdMemberIds = new ArrayList<>();
        householdMembers.values().stream().forEach(values -> householdMemberIds.addAll(values));
        Bundle memberBundle = getHouseholdMemberByIds(householdMemberIds);
        memberBundle.getEntry().stream().forEach(entry -> {
            RelatedPerson relatedPerson = (RelatedPerson) entry.getResource();
            relatedPersonMap.put(fhirUtils.getIdFromHistoryUrl(relatedPerson.getId()), relatedPerson);
        });
        householdList.stream().forEach(householdDTO -> {
            List<String> relatedPersonIds = householdMembers.get(householdDTO.getId());
            List<HouseholdMemberDTO> HouseholdMemberDTOList = new ArrayList<>();
            relatedPersonIds.stream().forEach(relatedPersonId -> {
                RelatedPerson relatedPerson = relatedPersonMap.get(relatedPersonId);
                HouseholdMemberDTO householdMemberDTO = fhirMapper.toHouseholdMember(relatedPerson);
                HouseholdMemberDTOList.add(householdMemberDTO);
            });
            householdDTO.setHouseholdMembers(HouseholdMemberDTOList);
        });
    }

    /**
     * Map location to households
     *
     * @param householdList      - List of household
     * @param householdReference - Household Reference DTO
     */
    private void mapLocationToHouseholds(List<HouseholdDTO> householdList, HouseholdReferenceDTO householdReference) {
        Map<String, Location> locationMap = new HashMap<>();
        Map<String, String> locations = householdReference.getLocation();
        if (!Objects.isNull(locations)) {
            List<String> locationIds = locations.values().stream().toList();
            Bundle locationBundle = getLocationByIds(locationIds);
            locationBundle.getEntry().forEach(entry -> {
                Location location = (Location) entry.getResource();
                locationMap.put(fhirUtils.getIdFromHistoryUrl(location.getId()), location);
            });
            householdList.forEach(householdDTO -> {
                Location location = locationMap.get(locations.get(householdDTO.getId()));
                householdDTO.setVillage(location.getAddress().getCity());
                householdDTO.setLandmark(location.getAddress().getText());
                householdDTO.setLatitude(location.getPosition().getLatitude().doubleValue());
                householdDTO.setLongitude(location.getPosition().getLongitude().doubleValue());
            });
        }
    }

    /**
     * Map device to households
     *
     * @param householdList      - List of household
     * @param householdReference - Household Reference DTO
     */
    private void mapDeviceToHouseholds(List<HouseholdDTO> householdList, HouseholdReferenceDTO householdReference) {
        Map<String, Device> deviceMap = new HashMap<>();
        Map<String, String> devices = householdReference.getDevice();
        List<String> deviceIds = devices.values().stream().toList();
        Bundle deviceBundle = getDeviceByIds(deviceIds);
        deviceBundle.getEntry().forEach(entry -> {
            Device device = (Device) entry.getResource();
            deviceMap.put(fhirUtils.getIdFromHistoryUrl(device.getId()), (Device) entry.getResource());
        });
        householdList.forEach(householdDTO -> {
            Device device = deviceMap.get(devices.get(householdDTO.getId()));
            device.getIdentifier().forEach(identifier -> {
                if (identifier.getSystem().equals(Constants.FHIR_DEVICE_TYPE)) {
                    householdDTO.setHeadPhoneNumber(identifier.getValue());
                }
            });
        });
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public HouseholdDTO getHouseholdByMemberPatientId(String patientId, List<String> includes) {
        Bundle bundle = getHouseHoldByCharacteristicText(String.format(Constants.GET_GROUP_BY_MEMBER_ID_PARAM, patientId));
        HouseholdDTO householdDTO = new HouseholdDTO();
        HouseholdReferenceDTO householdReference = new HouseholdReferenceDTO();
        bundle.getEntry().forEach(entry -> {
            if (Constants.FHIR_RESOURCE_GROUP.equals(entry.getResource().getResourceType().toString())) {
                Group group = (Group) entry.getResource();
                List<String> memberIds = new ArrayList<>();
                fhirMapper.toHousehold(group, householdDTO);
                group.getCharacteristic().forEach(characteristicComponent -> {
                    if (characteristicComponent.getValue() instanceof Reference) {
                        String valueReference = characteristicComponent.getValueReference().getReference();
                        if (includes.contains(Constants.FHIR_RESOURCE_RELATED_PERSON) && valueReference.startsWith(Constants.FHIR_RESOURCE_RELATED_PERSON)
                                && patientId.equals(characteristicComponent.getCode().getText())) {
                            memberIds.add(fhirUtils.getIdFromReference(valueReference));
                        } else if (includes.contains(Constants.FHIR_RESOURCE_LOCATION)
                                && valueReference.startsWith(Constants.FHIR_RESOURCE_LOCATION)) {
                            householdReference.setLocation(Map.of(householdDTO.getId(),
                                    fhirUtils.getIdFromReference(valueReference)));
                        }
                    }
                });
                householdReference.setHouseholdMembers(Map.of(householdDTO.getId(), memberIds));
                mapLocationToHouseholds(List.of(householdDTO), householdReference);
                mapMembersToHouseholds(List.of(householdDTO), householdReference);
            }
        });
        return householdDTO;
    }

    /**
     * Get Household by url
     *
     * @param url url to get resources
     *
     * @return - Bundle Object
     */
    private Bundle getHouseHoldByCharacteristicText(String url) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search().byUrl(url)
                .returnBundle(Bundle.class).execute();
    }
}
