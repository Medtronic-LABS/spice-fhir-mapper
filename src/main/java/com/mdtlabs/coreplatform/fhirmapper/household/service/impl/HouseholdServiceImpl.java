package com.mdtlabs.coreplatform.fhirmapper.household.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Device;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Provenance;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberSequenceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdReferenceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdSequenceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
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
        fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Group), Constants.FORWARD_SLASH,
                        Constants.FHIR_BASE_URL, String.valueOf(ResourceType.Group), uuid),
                StringUtil.concatString(Constants.FHIR_BASE_URL,
                        String.valueOf(ResourceType.Group), uuid),
                Bundle.HTTPVerb.POST,
                group,
                bundle,
                householdDTO.getProvenance());
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        constructHouseholdResponse(householdDTO, responseEntity.getBody());
        updateHouseholdIdInMemberResource(householdDTO);
        return householdDTO;
    }

    /**
     * Construct Response for household create, sets a Fhir id to household and member
     *
     * @param householdDTO    HouseHold and member Details
     * @param fhirResponseDTO Fhir household create Response
     * @return householdDTO - with FHIR id
     */
    private HouseholdDTO constructHouseholdResponse(HouseholdDTO householdDTO, FhirResponseDTO fhirResponseDTO) {
        householdDTO.setId(getIdFromFhirResponse(fhirResponseDTO, String.valueOf(ResourceType.Group)));
        Bundle groupBundle = getHouseholdByIds(List.of(householdDTO.getId()));
        Map<String, String> memberMap = new HashMap<>();
        groupBundle.getEntry().forEach(entry -> {
            Group groupRes = (Group) entry.getResource();
            groupRes.getCharacteristic().forEach(charV -> {
                if (charV.getValue() instanceof Reference) {
                    String[] parts = charV.getValueReference().getReference().split(Constants.FORWARD_SLASH);
                    memberMap.put(charV.getCode().getText(), parts[1]);
                }
            });
        });
        if (Objects.nonNull(householdDTO.getHouseholdMembers())) {
            householdDTO.getHouseholdMembers().forEach(member -> {
                member.setId(memberMap.get(member.getPatientId()));
                member.setHouseholdId(householdDTO.getId());
            });
        }
        return householdDTO;
    }

    /**
     * Update household ID in Member resource
     *
     * @param householdDTO HouseHold and member Details
     */
    private void updateHouseholdIdInMemberResource(HouseholdDTO householdDTO) {
        if (Objects.nonNull(householdDTO.getHouseholdMembers())) {
            List<String> memberIds = householdDTO.getHouseholdMembers().stream().map(HouseholdMemberDTO::getId).toList();
            Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
            Bundle memberBundle = getHouseholdMemberByIds(memberIds);
            memberBundle.getEntry().forEach(entry -> {
                RelatedPerson relatedPerson = (RelatedPerson) entry.getResource();
                String id = fhirUtils.getIdFromHistoryUrl(relatedPerson.getId());
                Identifier identifier = new Identifier();
                identifier.setSystem(FhirIdentifierConstants.HOUSEHOLD_ID_SYSTEM_URL);
                identifier.setValue(householdDTO.getId());
                relatedPerson.getIdentifier().add(identifier);
                fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, id),
                        StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), id),
                        Bundle.HTTPVerb.PUT, relatedPerson, bundle);
            });
            restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
        }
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
        Bundle groupValue = getHouseholdByIds(List.of(householdMemberDTO.getHouseholdId()));
        groupValue.getEntry().forEach(entry -> {
            Group group = (Group) entry.getResource();
            String memberUrl = postBundleHouseholdMember(householdMemberDTO, bundle);

            fhirMapper.setGroupCharacteristicComponent(group.getCharacteristic(), memberUrl, householdMemberDTO);
            fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Group), Constants.FORWARD_SLASH,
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
                String.valueOf(ResourceType.RelatedPerson)));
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
        String url = StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH,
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
        String url = StringUtil.concatString(String.valueOf(ResourceType.Device), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, String.valueOf(ResourceType.Device), uuid);
        Device device = fhirMapper.setDeviceEntity(householdDTO, new Device());
        fhirUtils.setBundle(url, StringUtil.concatString(Constants.FHIR_BASE_URL, String.valueOf(ResourceType.Device), uuid),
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
        String url = StringUtil.concatString(String.valueOf(ResourceType.Location),
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                String.valueOf(ResourceType.Location),
                uuid);
        Location location = fhirMapper.setLocation(new Location(), householdDTO);
        fhirUtils.setBundle(url, StringUtil.concatString(Constants.FHIR_BASE_URL, String.valueOf(ResourceType.Location),
                uuid), Bundle.HTTPVerb.POST, location, bundle, householdDTO.getProvenance());
        return url;
    }

    @Override
    public HouseholdDTO updateHousehold(HouseholdDTO householdDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Bundle groupValue = getHouseholdByIds(List.of(householdDTO.getId()));
        groupValue.getEntry().forEach(entry -> {
            Group group = (Group) entry.getResource();
            group = fhirMapper.setGroup(householdDTO, group);
            group.getCharacteristic().forEach(characteristicComponent -> {
                if (characteristicComponent.getValue() instanceof Reference) {
                    String valueReference = characteristicComponent.getValueReference().getReference();
                    if (valueReference.startsWith(String.valueOf(ResourceType.Location))) {
                        Bundle locationBundle = getLocationByIds(List.of(fhirUtils.getIdFromReference(valueReference)));
                        locationBundle.getEntry().forEach(resource -> {
                            Location location = (Location) resource.getResource();
                            fhirMapper.setLocation(location, householdDTO);
                            fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Location),
                                            Constants.FORWARD_SLASH,
                                            fhirUtils.getIdFromHistoryUrl(location.getId())), Constants.EMPTY_SPACE,
                                    Bundle.HTTPVerb.PUT, location, bundle, householdDTO.getProvenance());
                        });
                    }
                }
            });
            group.getMember().stream().forEach(groupMemberComponent -> {
                String valueReference = groupMemberComponent.getEntity().getReference();
                if (valueReference.startsWith(String.valueOf(ResourceType.Device))) {
                    Bundle deviceBundle = getDeviceByIds(List.of(fhirUtils.getIdFromReference(valueReference)));
                    deviceBundle.getEntry().forEach(resource -> {
                        Device device = (Device) resource.getResource();
                        device = fhirMapper.setDeviceEntity(householdDTO, device);
                        fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Device), Constants.FORWARD_SLASH,
                                        fhirUtils.getIdFromHistoryUrl(device.getId())), Constants.EMPTY_SPACE,
                                Bundle.HTTPVerb.PUT, device, bundle, householdDTO.getProvenance());
                    });
                }
            });
            fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Group), Constants.FORWARD_SLASH,
                            householdDTO.getId()),
                    Constants.EMPTY_SPACE,
                    Bundle.HTTPVerb.PUT,
                    group,
                    bundle,
                    householdDTO.getProvenance());
        });
        restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        return householdDTO;
    }

    @Override
    public HouseholdMemberDTO updateHouseholdMember(HouseholdMemberDTO householdMemberDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Bundle bundleResponse = getHouseholdMemberByIds(List.of(householdMemberDTO.getId()));
        bundleResponse.getEntry().forEach(entry -> {
            RelatedPerson relatedPerson = (RelatedPerson) entry.getResource();
            fhirMapper.setRelatedPerson(householdMemberDTO, relatedPerson);
            String url = StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                    Constants.FORWARD_SLASH, householdMemberDTO.getId());
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, householdMemberDTO.getId());
            fhirUtils.setBundle(url,
                    fullUrl,
                    Bundle.HTTPVerb.PUT,
                    relatedPerson,
                    bundle,
                    householdMemberDTO.getProvenance());
        });
        restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        return householdMemberDTO;
    }

    @Override
    public HouseholdDTO getHousehold(String groupId) {
        Bundle bundle = getHouseholdByIds(List.of(groupId));
        HouseholdDTO householdDTO = new HouseholdDTO();
        bundle.getEntry().forEach(entry -> {
            Group group = (Group) entry.getResource();
            fhirMapper.toHousehold(group, householdDTO);
        });
        return householdDTO;
    }

    /**
     * Get Household member by Identifier patientId
     *
     * @param patientId patientId value
     * @return Bundle Object
     */
    private Bundle getRelatedPersonByPatientId(String system, String patientId) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search().forResource(RelatedPerson.class)
                .where(RelatedPerson.IDENTIFIER.exactly().systemAndValues(system, patientId))
                .sort().descending(RelatedPerson.RES_ID)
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
                getRelatedPersonByPatientId(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, patientId));
        if (!Objects.isNull(householdMemberDTOS) && householdMemberDTOS.isEmpty()) {
            throw new DataNotFoundException(1007);
        }
        return householdMemberDTOS.getFirst();
    }

    /**
     * get Child by using mother patientId
     *
     * @param patientId a Mother PatientId.
     * @return HouseholdMemberDTO object
     */
    public HouseholdMemberDTO getChildMemberByMotherId(String patientId) {
        HouseholdMemberDTO householdMemberDTO = null;
        List<HouseholdMemberDTO> householdMemberDTOS = fhirMapper.toHouseholdMembers(
                getRelatedPersonByPatientId(FhirIdentifierConstants.MOTHER_PATIENT_ID_SYSTEM_URL, patientId));
        if (!Objects.isNull(householdMemberDTOS) && !householdMemberDTOS.isEmpty()) {
            householdMemberDTO = householdMemberDTOS.getFirst();
        }
        return householdMemberDTO;
    }

    /**
     * Get Household by id
     *
     * @param groupIds household ids
     * @return Bundle Object
     */
    private Bundle getHouseholdByIds(List<String> groupIds) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search().forResource(Group.class)
                .where(Group.RES_ID.exactly().codes(groupIds))
                .count(groupIds.size())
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
     * Get Household member by ids
     *
     * @param id - Household member ids
     * @return - Bundle Object
     */
    public HouseholdMemberDTO getHouseholdMemberById(String id) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        Bundle bundle = client.search().forResource(RelatedPerson.class)
                .where(RelatedPerson.RES_ID.exactly().identifier(id)).returnBundle(Bundle.class).execute();
        HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
        bundle.getEntry().forEach(relatedPerson -> {
            fhirMapper.setRelatedPerson(householdMemberDTO, (RelatedPerson) relatedPerson.getResource());
        });
        return Objects.isNull(householdMemberDTO.getId()) ? null : householdMemberDTO;
    }

    /**
     * Get Household by villages
     *
     * @param villages       - List of villages
     * @param lastSyncedTime - Last Synced time
     * @param skip           - skip
     * @param limit          - limit
     * @return - Household bundle Object
     */
    private Bundle getHouseholdByVillages(List<String> villages, Date lastSyncedTime, int skip, int limit) {
        List<String> villageIdentifiers = villages.stream().map(village ->
                StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL, Constants.VERTICAL_BAR, String.valueOf(village))).toList();
        String url = String.format(Constants.HOUSEHOLD_LIST_PARAMS, String.join(Constants.COMMA, villageIdentifiers), skip, limit);
        if (Objects.nonNull(lastSyncedTime)) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.LAST_SYNC_QUERY_PARAMS,
                    lastSyncedTime.toInstant().toString()));
        }
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search().byUrl(url)
                .returnBundle(Bundle.class).execute();
    }

    /**
     * Get Household member by villages
     *
     * @param villages       - List of villages
     * @param lastSyncedTime - Last Synced time
     * @param skip           - skip
     * @param limit
     * @return - Household member bundle Object
     */
    public Bundle getHouseholdMemberByVillages(List<String> villages, Date lastSyncedTime, int skip, int limit) {
        List<String> villageIdentifiers = villages.stream().map(village ->
                StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL, Constants.VERTICAL_BAR, String.valueOf(village))).toList();
        String url = String.format(Constants.HOUSEHOLD_MEMBER_LIST_PARAMS, String.join(Constants.COMMA, villageIdentifiers), skip, limit);
        if (Objects.nonNull(lastSyncedTime)) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.LAST_SYNC_QUERY_PARAMS,
                    lastSyncedTime.toInstant().toString()));
        }
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search().byUrl(url)
                .returnBundle(Bundle.class).execute();
    }

    /**
     * Get Resource Provenance mapping from FHIR bundle
     *
     * @param bundle - Bundle
     * @return - Resource Provenance mapping
     */
    private Map<String, HashSet<String>> getResourceProvenanceMapping(Bundle bundle) {
        Map<String, HashSet<String>> obj = new HashMap<>();
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(resource -> resource instanceof Provenance)
                .map(resource -> (Provenance) resource)
                .forEach(provenance -> {
                    String resourceId = fhirUtils.getIdFromReference(provenance.getTarget().getFirst().getReference());
                    String userId = fhirUtils.getIdFromReference(provenance.getAgent().getFirst().getWho().getReference());
                    if (!obj.containsKey(resourceId)) {
                        obj.put(resourceId, new HashSet<>());
                    }
                    obj.get(resourceId).add(userId);
                });
        return obj;
    }

    /**
     * This method is used to check whether the user created the resource
     *
     * @param obj        - Resource Provenance mapping
     * @param resourceId - Resource Id
     * @param userId     - user Id
     * @return - boolean
     */
    private boolean isUserCreatedResource(Map<String, HashSet<String>> obj, String resourceId, String userId) {
        if (Objects.nonNull(obj.get(resourceId))) {
            HashSet<String> users = obj.get(resourceId);
            if (users.size() == Constants.ONE && users.contains(userId)) {
                return Boolean.TRUE;
            }
        }
        return Boolean.FALSE;
    }

    /**
     * {@inheritDoc}
     */
    public List<HouseholdDTO> getHouseholdList(RequestDTO requestDTO) {
        List<HouseholdDTO> householdList = new ArrayList<>();
        HouseholdReferenceDTO householdReference = mapGroupsToHouseholds(requestDTO, householdList);
        if (!householdList.isEmpty()) {
            mapLocationToHouseholds(householdList, householdReference);
            mapDeviceToHouseholds(householdList, householdReference);
        }
        return householdList;
    }

    /**
     * {@inheritDoc}
     */
    public List<HouseholdMemberDTO> getHouseholdMemberList(RequestDTO request) {
        List<HouseholdMemberDTO> householdMemberList = new ArrayList<>();
        Bundle bundle = getHouseholdMemberByVillages(request.getVillageIds(),
                request.getLastSyncedTime(), request.getSkip(), request.getLimit());
        Map<String, HashSet<String>> userMemberMap = getResourceProvenanceMapping(bundle);
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(resource -> resource instanceof RelatedPerson)
                .map(resource -> (RelatedPerson) resource)
                .forEach(relatedPerson -> {
                    String memberId = fhirUtils.getIdFromHistoryUrl(relatedPerson.getId());
                    if (isUserCreatedResource(userMemberMap, memberId, Objects.nonNull(request.getLastSyncedUser()) ?
                            request.getLastSyncedUser().getFhirId() : null)) {
                        return;
                    }
                    HouseholdMemberDTO householdMemberDTO = fhirMapper.toHouseholdMember(relatedPerson);
                    householdMemberList.add(householdMemberDTO);
                });
        return householdMemberList;
    }

    /**
     * {@inheritDoc}
     */
    public HouseholdSequenceDTO getHouseholdSequenceByVillage(RequestDTO request) {
        HouseholdSequenceDTO householdSequence = new HouseholdSequenceDTO();
        AtomicReference<Long> maxSequence = new AtomicReference<>(Long.valueOf(Constants.ZERO));
        Bundle bundle = getHouseholdByVillages(List.of(request.getVillageId()), null, Constants.ZERO, Constants.MAX_LIMIT);
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(resource -> resource instanceof Group)
                .map(resource -> (Group) resource)
                .forEach(group -> {
                    group.getIdentifier().stream()
                            .filter(identifier -> identifier.getSystem().equals(FhirIdentifierConstants.HOUSEHOLD_NO_SYSTEM_URL))
                            .map(Identifier::getValue)
                            .map(Long::valueOf)
                            .forEach(value -> {
                                maxSequence.updateAndGet(currentMax -> Math.max(currentMax, value));
                            });
                });
        householdSequence.setVillageId(request.getVillageId());
        householdSequence.setSequence(maxSequence.get());
        return householdSequence;
    }

    /**
     * {@inheritDoc}
     */
    public List<HouseholdMemberSequenceDTO> getHouseholdMemberSequenceByVillage(RequestDTO request) {
        List<HouseholdMemberSequenceDTO> sequenceList = new ArrayList<>();
        Map<String, Long> sequenceMap = new HashMap<>();
        Bundle bundle = getHouseholdMemberByVillages(List.of(request.getVillageId()), null, Constants.ZERO, Constants.MAX_LIMIT);
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(resource -> resource instanceof RelatedPerson)
                .map(resource -> (RelatedPerson) resource)
                .forEach(relatedPerson -> {
                    relatedPerson.getIdentifier().stream()
                            .filter(identifier -> identifier.getSystem().equals(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL))
                            .map(Identifier::getValue)
                            .forEach(value -> {
                                String chiefdomCode = value.substring(Constants.ZERO, Constants.THREE);
                                String villageCode = value.substring(Constants.THREE, Constants.THREE + Constants.FOUR);
                                String userId = value.substring(Constants.THREE + Constants.FOUR, value.length() - Constants.FOUR);
                                Long sequence = Long.valueOf(value.substring(value.length() - Constants.FOUR));
                                String key = StringUtil.concatString(chiefdomCode, Constants.VERTICAL_BAR, villageCode, Constants.VERTICAL_BAR, userId);
                                if (!sequenceMap.containsKey(key)) {
                                    sequenceMap.put(key, Long.valueOf(Constants.ZERO));
                                    HouseholdMemberSequenceDTO householdMemberSequence = new HouseholdMemberSequenceDTO();
                                    householdMemberSequence.setChiefdomCode(chiefdomCode);
                                    householdMemberSequence.setVillageCode(villageCode);
                                    householdMemberSequence.setUserId(userId);
                                    sequenceList.add(householdMemberSequence);
                                }
                                sequenceMap.put(key, Math.max(sequenceMap.get(key), sequence));
                            });
                });
        sequenceList.forEach(sequence -> {
            String key = StringUtil.concatString(sequence.getChiefdomCode(), Constants.VERTICAL_BAR,
                    sequence.getVillageCode(), Constants.VERTICAL_BAR, sequence.getUserId());
            sequence.setSequence(sequenceMap.get(key));
        });
        return sequenceList;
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
        Map<String, String> location = new HashMap<>();
        Map<String, String> device = new HashMap<>();
        Bundle bundle = getHouseholdByVillages(request.getVillageIds(), request.getLastSyncedTime(), request.getSkip(), request.getLimit());
        Map<String, HashSet<String>> userGroupMap = getResourceProvenanceMapping(bundle);
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(resource -> resource instanceof Group)
                .map(resource -> (Group) resource)
                .forEach(group -> {
                    String groupId = fhirUtils.getIdFromHistoryUrl(group.getId());
                    if (isUserCreatedResource(userGroupMap, groupId, Objects.nonNull(request.getLastSyncedUser()) ?
                            request.getLastSyncedUser().getFhirId() : null)) {
                        return;
                    }
                    HouseholdDTO householdDTO = new HouseholdDTO();
                    fhirMapper.mapHousehold(householdDTO, group);
                    List<String> memberLocationIds = new ArrayList<>();
                    List<String> deviceIds = new ArrayList<>();
                    group.getCharacteristic().forEach(characteristicComponent -> {
                        if (characteristicComponent.getValue() instanceof Reference) {
                            String valueReference = characteristicComponent.getValueReference().getReference();
                            if (valueReference.startsWith(String.valueOf(ResourceType.Location))) {
                                memberLocationIds.add(fhirUtils.getIdFromReference(valueReference));
                            }
                        }
                    });
                    group.getMember().stream().forEach(groupMemberComponent -> {
                        String valueReference = groupMemberComponent.getEntity().getReference();
                        if (valueReference.startsWith(String.valueOf(ResourceType.Device))) {
                            deviceIds.add(fhirUtils.getIdFromReference(valueReference));
                        }
                    });
                    location.put(householdDTO.getId(), memberLocationIds.getFirst());
                    device.put(householdDTO.getId(), deviceIds.getFirst());
                    householdList.add(householdDTO);
                });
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
            if (ResourceType.RelatedPerson.equals(entry.getResource().getResourceType())) {
                RelatedPerson relatedPerson = (RelatedPerson) entry.getResource();
                relatedPersonMap.put(fhirUtils.getIdFromHistoryUrl(relatedPerson.getId()), relatedPerson);
            }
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
            locationBundle.getEntry().stream().forEach(entry -> {
                Location location = (Location) entry.getResource();
                locationMap.put(fhirUtils.getIdFromHistoryUrl(location.getId()), location);
            });
            householdList.stream().forEach(householdDTO -> {
                Location location = locationMap.get(locations.get(householdDTO.getId()));
                fhirMapper.mapHousehold(householdDTO, location);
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
            fhirMapper.mapHousehold(householdDTO, device);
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
            if (String.valueOf(ResourceType.Group).equals(entry.getResource().getResourceType().toString())) {
                Group group = (Group) entry.getResource();
                List<String> memberIds = new ArrayList<>();
                fhirMapper.toHousehold(group, householdDTO);
                group.getCharacteristic().forEach(characteristicComponent -> {
                    if (characteristicComponent.getValue() instanceof Reference) {
                        String valueReference = characteristicComponent.getValueReference().getReference();
                        if (includes.contains(String.valueOf(ResourceType.RelatedPerson)) && valueReference.startsWith(String.valueOf(ResourceType.RelatedPerson))
                                && patientId.equals(characteristicComponent.getCode().getText())) {
                            memberIds.add(fhirUtils.getIdFromReference(valueReference));
                        } else if (includes.contains(String.valueOf(ResourceType.Location))
                                && valueReference.startsWith(String.valueOf(ResourceType.Location))) {
                            householdReference.setLocation(Map.of(householdDTO.getId(),
                                    fhirUtils.getIdFromReference(valueReference)));
                        }
                    }
                });
                Map<String, List<String>>  memberMap = new HashMap<>();
                memberMap.put(householdDTO.getId(), memberIds);
                householdReference.setHouseholdMembers(memberMap);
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

    /**
     * {@inheritDoc}
     */
    public RelatedPerson getRelatedPersonByPatientId(String patientId) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return (RelatedPerson) client.search()
                .forResource(RelatedPerson.class)
                .where(RelatedPerson.IDENTIFIER.exactly()
                        .systemAndValues(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, patientId))
                .returnBundle(Bundle.class)
                .execute()
                .getEntryFirstRep()
                .getResource();
    }
}
