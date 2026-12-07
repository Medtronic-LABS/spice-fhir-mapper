package com.mdtlabs.coreplatform.fhirmapper.household.service.impl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Device;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.SpiceServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdReferenceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MemberFhirLookupDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.UserContextAsync;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.household.service.HouseholdService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

    private static final Logger LOGGER = LoggerFactory.getLogger(HouseholdServiceImpl.class);

    @Value("${app.parallel-household-sub-bundles:false}")
    private boolean parallelHouseholdSubBundles;

    /**
     * Caps how many {@link Constants#NATIONAL_ID_LOOKUP_BATCH_SIZE}-sized chunk lookups
     * {@link #mergeMemberFhirIdsByIdentifierSystem} runs concurrently at once. Unlike
     * {@link #parallelHouseholdSubBundles} and its {@code PatientServiceImpl} counterpart (both
     * disabled by default because even a 2-4-future fan-out per request caused fhirserver to OOM
     * under load), this loop's fan-out width scales with request size - a large batch could produce
     * dozens of chunks - so it is bounded to a small fixed width rather than run all at once or
     * gated behind an on/off flag. Set to {@code 1} to fall back to fully sequential chunk
     * processing without a code change.
     */
    @Value("${app.national-id-lookup-max-concurrent-chunks:4}")
    private int nationalIdLookupMaxConcurrentChunks;

    private final AdminServiceApiInterface adminServiceApiInterface;
    private final SpiceServiceApiInterface spiceServiceApiInterface;
    private final FhirMapper fhirMapper;
    private final FhirAssessmentMapper fhirAssessmentMapper;
    private final FhirUtils fhirUtils;
    private final RestApiUtil restApiUtil;
    private final FhirBundlePoster fhirBundlePoster;

    /**
     * Max village identifier tokens per chained {@code Observation?performer.identifier=} search.
     * Wide OR lists of village tokens are the fetch-synced-data timeout hotspot for multi-village SKs.
     */
    private static final int VILLAGE_IDENTIFIER_BATCH_SIZE = 5;

    /**
     * Page size for the first-sync ({@code lastSyncTime == null}) discovery scan, which is
     * unfiltered and walks the full pregnancy-vital Observation history for the villages. Kept
     * small (UHIS-2361) because without a {@code _lastUpdated} bound each page is already scanning
     * a large unfiltered set; a smaller page keeps each individual page request under the FHIR
     * server's timeout/leak-detector window (~30s, see {@link Constants#HOUSEHOLD_MEMBER_WITH_PATIENT_VITALS_LIST_PARAMS}).
     */
    private static final int PATIENT_VITALS_MEMBER_DISCOVERY_PAGE_SIZE = 100;

    /**
     * Page size for incremental ({@code lastSyncTime != null}) discovery scans, which now carry a
     * {@code _lastUpdated} lower bound (UHIS-2736). The bound makes each page cheap regardless of
     * total village history size, so there is no need for the smaller first-sync page size - a
     * larger page here instead cuts the number of HTTP/HAPI round trips per sync. This restores the
     * pre-UHIS-2361 page size for the (now filtered) incremental case only.
     */
    private static final int PATIENT_VITALS_MEMBER_DISCOVERY_INCREMENTAL_PAGE_SIZE = 1000;

    /**
     * Spice offline sync walks pregnancy members with skip/limit across separate HTTP calls.
     * Discovery of the full unique-member set is cached for this TTL so later pages do not
     * re-scan every village chunk and Observation page. Covers a single SK sync, including
     * first sync ({@code lastSyncTime == null}).
     */
    private static final long MEMBER_DISCOVERY_CACHE_TTL_MS = TimeUnit.MINUTES.toMillis(10);

    private static final int MEMBER_DISCOVERY_CACHE_MAX_ENTRIES = 64;

    private final ConcurrentHashMap<String, CachedMemberIds> memberDiscoveryCache = new ConcurrentHashMap<>();

    private record CachedMemberIds(List<String> memberIds, long expiresAtMillis) {
        boolean isExpired() {
            return System.currentTimeMillis() > expiresAtMillis;
        }
    }

    /**
     * Chiefdom and village codes used to build patient ids are static master data (UHIS-2711).
     * Caching them per facility FHIR id / village id leaves the member sequence as the only
     * admin-service call per new member. The TTL bounds how long a corrected code can stay stale.
     */
    private static final long PATIENT_ID_CODE_CACHE_TTL_MS = TimeUnit.HOURS.toMillis(1);

    private final ConcurrentHashMap<String, CachedCode> chiefdomCodeCache = new ConcurrentHashMap<>();

    private final ConcurrentHashMap<Long, CachedCode> villageCodeCache = new ConcurrentHashMap<>();

    private record CachedCode(String code, long expiresAtMillis) {
        boolean isExpired() {
            return System.currentTimeMillis() > expiresAtMillis;
        }
    }

    public HouseholdServiceImpl(AdminServiceApiInterface adminServiceApiInterface,
            SpiceServiceApiInterface spiceServiceApiInterface,
            FhirMapper fhirMapper,
            FhirAssessmentMapper fhirAssessmentMapper,
            FhirUtils fhirUtils,
            RestApiUtil restApiUtil, FhirBundlePoster fhirBundlePoster) {
        this.fhirBundlePoster = fhirBundlePoster;
        this.adminServiceApiInterface = adminServiceApiInterface;
        this.spiceServiceApiInterface = spiceServiceApiInterface;
        this.fhirMapper = fhirMapper;
        this.fhirAssessmentMapper = fhirAssessmentMapper;
        this.fhirUtils = fhirUtils;
        this.restApiUtil = restApiUtil;
    }

    @Override
    public HouseholdDTO createHousehold(HouseholdDTO householdDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String uuid = fhirUtils.getUniqueId();
        // UHIS-3362: save the household number the caller sent (the app's own, or mHealth's on
        // migration) so the number shown on the device is the number in the database. Only a
        // request without one is numbered from the village household sequence.
        if (StringUtils.isBlank(householdDTO.getHouseholdNo())) {
            householdDTO.setHouseholdNo(String.valueOf(adminServiceApiInterface.getHouseholdSequenceByVillageId(CommonUtil.getAuthToken(),
                    CommonUtil.getClient(), new SearchRequestDTO(Long.valueOf(householdDTO.getVillageId())))));
        }
        Group group = fhirMapper.setGroup(householdDTO, new Group());
        String locationUrl = postBundleLocation(uuid, householdDTO, bundle);
        group.getCharacteristic().add(new Group.GroupCharacteristicComponent().setValue(new Reference(locationUrl)));
        if (Objects.nonNull(householdDTO.getHouseholdMembers())) {
            processHouseholdMembersWithGuardianResolution(householdDTO, bundle, group.getCharacteristic(), null);
        }
        fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Group), Constants.FORWARD_SLASH,
                        Constants.FHIR_BASE_URL, String.valueOf(ResourceType.Group), uuid),
                StringUtil.concatString(Constants.FHIR_BASE_URL,
                        String.valueOf(ResourceType.Group), uuid),
                Bundle.HTTPVerb.POST,
                group,
                bundle,
                householdDTO.getProvenance());
        ResponseEntity<FhirResponseDTO> responseEntity = fhirBundlePoster.post(bundle);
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
        return constructHouseholdResponse(householdDTO, fhirResponseDTO, false);
    }

    /**
     * Same as {@link #constructHouseholdResponse(HouseholdDTO, FhirResponseDTO)}. With
     * {@code keepSentMemberIds} (household update) a member sent with its id but without a patientId keeps
     * that id: member characteristics are keyed by patientId, so a null key would otherwise resolve to the
     * household Location characteristic, which has no code, and return the Location id as the member id.
     *
     * @param householdDTO      HouseHold and member Details
     * @param fhirResponseDTO   Fhir household Response
     * @param keepSentMemberIds true on update, to keep the id of a member sent without a patientId
     * @return householdDTO - with FHIR id
     */
    private HouseholdDTO constructHouseholdResponse(HouseholdDTO householdDTO, FhirResponseDTO fhirResponseDTO,
                                                    boolean keepSentMemberIds) {
        if (Objects.isNull(householdDTO.getId())) {
            householdDTO.setId(getIdFromFhirResponse(fhirResponseDTO, String.valueOf(ResourceType.Group)));
        }
        Bundle groupBundle = getHouseholdByIds(List.of(householdDTO.getId()),
                fhirBundlePoster.resolveDistrictCode(householdDTO.getProvenance().getOrganizationId()));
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
                boolean keepSentId = keepSentMemberIds && Objects.isNull(member.getPatientId())
                        && StringUtils.isNotBlank(member.getId());
                if (!keepSentId) {
                    member.setId(memberMap.get(member.getPatientId()));
                }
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
            // No members: skip the lookup and the empty transaction (UHIS-3051).
            if (memberIds.isEmpty()) {
                return;
            }
            Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
            Bundle memberBundle = getHouseholdMemberByIds(memberIds,
                    fhirBundlePoster.resolveDistrictCode(householdDTO.getProvenance().getOrganizationId()));
            memberBundle.getEntry().forEach(entry -> {
                RelatedPerson relatedPerson = (RelatedPerson) entry.getResource();
                String id = fhirUtils.getIdFromHistoryUrl(relatedPerson.getId());
                Identifier identifier = new Identifier();
                identifier.setSystem(FhirIdentifierConstants.HOUSEHOLD_ID_SYSTEM_URL);
                identifier.setValue(householdDTO.getId());
                relatedPerson.getIdentifier().add(identifier);
                fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, id),
                        StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), id),
                        Bundle.HTTPVerb.PUT, relatedPerson, bundle, householdDTO.getProvenance());
            });
            fhirBundlePoster.post(bundle);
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

    /**
     * {@inheritDoc}
     */
    @Override
    public HouseholdMemberDTO createHouseholdMember(HouseholdMemberDTO householdMemberDTO) {
        return createHouseholdMember(householdMemberDTO, false);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public HouseholdMemberDTO createHouseholdMember(HouseholdMemberDTO householdMemberDTO, boolean skipDateOfBirthValidation) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        if (Objects.nonNull(householdMemberDTO.getHouseholdId())) {
            Bundle groupValue = getHouseholdByIds(List.of(householdMemberDTO.getHouseholdId()),
                    fhirBundlePoster.resolveDistrictCode(householdMemberDTO.getProvenance().getOrganizationId()));
            groupValue.getEntry().forEach(entry -> {
                Group group = (Group) entry.getResource();
                String memberUrl = StringUtils.isNotBlank(householdMemberDTO.getId()) ? mapMemberToHousehold(householdMemberDTO, bundle, skipDateOfBirthValidation) : postBundleHouseholdMember(householdMemberDTO, bundle, skipDateOfBirthValidation);
                fhirMapper.setGroupCharacteristicComponent(group.getCharacteristic(), memberUrl, householdMemberDTO);
                fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Group), Constants.FORWARD_SLASH,
                                householdMemberDTO.getHouseholdId()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, householdMemberDTO.getHouseholdId()),
                        Bundle.HTTPVerb.PUT, group, bundle, householdMemberDTO.getProvenance());
            });
        } else {
            postBundleHouseholdMember(householdMemberDTO, bundle, skipDateOfBirthValidation);
        }
        ResponseEntity<FhirResponseDTO> responseEntity = fhirBundlePoster.post(bundle);
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        householdMemberDTO.setId(getIdFromFhirResponse(responseEntity.getBody(),
                String.valueOf(ResourceType.RelatedPerson)));
        if (Objects.isNull(householdMemberDTO.getHouseholdId())) {
            spiceServiceApiInterface.createHouseholdMemberLink(CommonUtil.getAuthToken(),
                    CommonUtil.getClient(), householdMemberDTO);
        }
        return householdMemberDTO;
    }

    /**
     * Set Patient Id for household member
     *
     * @param householdMemberDTO Household Member Details
     */
    private void setPatientId(HouseholdMemberDTO householdMemberDTO) {
        String facilityFhirId = householdMemberDTO.getProvenance().getOrganizationId();
        String chiefdomCode = getCachedCode(chiefdomCodeCache, facilityFhirId, fhirId -> {
            RequestDTO healthFacilityRequest = new RequestDTO();
            healthFacilityRequest.setFhirId(fhirId);
            HealthFacilityRequestDTO healthFacilityDTO =
                    adminServiceApiInterface.getHealthFacilityByFhirId(CommonUtil.getAuthToken(),
                            CommonUtil.getClient(), healthFacilityRequest);
            return healthFacilityDTO.getChiefdom().getCode();
        });
        householdMemberDTO.setPatientId(generatePatientId(Integer.parseInt(chiefdomCode),
                householdMemberDTO.getVillageId().intValue(),
                householdMemberDTO.getProvenance().getSpiceUserId()));
    }

    /**
     * Returns the cached code for the key, loading it on a miss or after the TTL. A loader that
     * throws or returns null caches nothing, so the next member retries the admin call.
     */
    private <K> String getCachedCode(ConcurrentHashMap<K, CachedCode> cache, K key, Function<K, String> loader) {
        CachedCode cached = cache.get(key);
        if (Objects.nonNull(cached) && !cached.isExpired()) {
            return cached.code();
        }
        CachedCode resolved = cache.compute(key, (ignoredKey, previous) -> {
            if (Objects.nonNull(previous) && !previous.isExpired()) {
                return previous;
            }
            String code = loader.apply(key);
            return Objects.isNull(code) ? null : new CachedCode(code, System.currentTimeMillis() + PATIENT_ID_CODE_CACHE_TTL_MS);
        });
        return Objects.isNull(resolved) ? null : resolved.code();
    }

    /**
     * Generate Patient Id
     *
     * @param chiefdomCode   Chiefdom Code
     * @param villageId      VillageId
     * @param userId         User Id
     * @return Patient Id
     */
    private String generatePatientId(int chiefdomCode, int villageId, Long userId) {
        Long count = adminServiceApiInterface.getMemberSequenceByVillageId(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), new SearchRequestDTO(Long.valueOf(villageId)));
        String villageCode = getCachedCode(villageCodeCache, Long.valueOf(villageId),
                id -> adminServiceApiInterface.getVillageDetailsByVillageId(CommonUtil.getAuthToken(),
                        CommonUtil.getClient(), new SearchRequestDTO(id)).getCode());
        return StringUtil.concatString(String.format(Constants.THREE_DIGIT_FORMAT_SPECIFIER, chiefdomCode),
                String.format(Constants.FOUR_DIGIT_FORMAT_SPECIFIER, Long.valueOf(villageCode)),
                String.valueOf(userId),
                String.format(Constants.FOUR_DIGIT_FORMAT_SPECIFIER, count));
    }

    /**
     * Add Entry in bundle for member
     *
     * @param householdMemberDTO member details
     * @param bundle             FHIR bundle
     * @return member reference
     */
    private static final String RELATED_PERSON_PATH_SEGMENT = "member";

    private String postBundleHouseholdMember(HouseholdMemberDTO householdMemberDTO, Bundle bundle, boolean skipDateOfBirthValidation) {
        return postBundleHouseholdMember(householdMemberDTO, bundle, null, skipDateOfBirthValidation);
    }

    /**
     * Adds a new household member to the bundle. When assignedFullUrl is non-null (batch sync), uses it so guardian references in the same bundle resolve.
     */
    private String postBundleHouseholdMember(HouseholdMemberDTO householdMemberDTO, Bundle bundle, String assignedFullUrl) {
        return postBundleHouseholdMember(householdMemberDTO, bundle, assignedFullUrl, false);
    }

    /**
     * {@code skipDateOfBirthValidation} lets labour/PNC neonate creation (UHIS-2102) bypass the
     * DOB-required check until the mobile app's payload for that flow is confirmed to send it.
     */
    private String postBundleHouseholdMember(HouseholdMemberDTO householdMemberDTO, Bundle bundle, String assignedFullUrl, boolean skipDateOfBirthValidation) {
        if (!skipDateOfBirthValidation) {
            validateDateOfBirthRequired(householdMemberDTO, null);
        }
        String fullUrl;
        if (StringUtils.isNotBlank(assignedFullUrl)) {
            fullUrl = assignedFullUrl;
        } else {
            String uuid = fhirUtils.getUniqueId();
            String pathSegment = StringUtils.isNotBlank(householdMemberDTO.getRelationship()) ? householdMemberDTO.getRelationship() : RELATED_PERSON_PATH_SEGMENT;
            fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, pathSegment, uuid);
        }
        String url = StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, fullUrl);
        setPatientId(householdMemberDTO);
        RelatedPerson relatedPerson = fhirMapper.setRelatedPerson(householdMemberDTO, new RelatedPerson(), fullUrl);
        fhirUtils.setBundle(url,
                fullUrl,
                Bundle.HTTPVerb.POST,
                relatedPerson,
                bundle,
                householdMemberDTO.getProvenance());
        return url;
    }

    /**
     * Map member to Household
     *
     * @param householdMemberDTO member details
     * @param bundle             FHIR bundle
     * @return member reference
     */
    private String mapMemberToHousehold(HouseholdMemberDTO householdMemberDTO, Bundle bundle) {
        return mapMemberToHousehold(householdMemberDTO, bundle, false);
    }

    private String mapMemberToHousehold(HouseholdMemberDTO householdMemberDTO, Bundle bundle, boolean skipDateOfBirthValidation) {
        Bundle bundleResponse = getHouseholdMemberByIds(List.of(householdMemberDTO.getId()),
                fhirBundlePoster.resolveDistrictCode(householdMemberDTO.getProvenance().getOrganizationId()));
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, householdMemberDTO.getId());
        bundleResponse.getEntry().forEach(entry -> {
            RelatedPerson relatedPerson = (RelatedPerson) entry.getResource();
            if (!skipDateOfBirthValidation) {
                validateDateOfBirthRequired(householdMemberDTO, relatedPerson);
            }
            relatedPerson = fhirMapper.setRelatedPerson(householdMemberDTO, relatedPerson, fullUrl);
            String url = StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                    Constants.FORWARD_SLASH, householdMemberDTO.getId());
            fhirUtils.setBundle(url,
                    fullUrl,
                    Bundle.HTTPVerb.PUT,
                    relatedPerson,
                    bundle,
                    householdMemberDTO.getProvenance());
        });
        return fullUrl;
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
        Bundle groupValue = getHouseholdByIds(List.of(householdDTO.getId()),
                fhirBundlePoster.resolveDistrictCode(householdDTO.getProvenance().getOrganizationId()));
        groupValue.getEntry().forEach(entry -> {
            Group group = (Group) entry.getResource();
            group = fhirMapper.setGroup(householdDTO, group);
            updateLocationInGroup(householdDTO, bundle, group);
            updateMembersInGroup(householdDTO, bundle, group);
            fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Group), Constants.FORWARD_SLASH,
                            householdDTO.getId()),
                    Constants.EMPTY_SPACE,
                    Bundle.HTTPVerb.PUT,
                    group,
                    bundle,
                    householdDTO.getProvenance());
        });
        ResponseEntity<FhirResponseDTO> responseEntity = fhirBundlePoster.post(bundle);
        constructHouseholdResponse(householdDTO, responseEntity.getBody(), true);
        return householdDTO;
    }

    /**
     * Update Location in Group
     *
     * @param householdDTO - Household details
     * @param bundle       - FHIR Bundle Object
     * @param group        - Group Object
     */
    private void updateLocationInGroup(HouseholdDTO householdDTO, Bundle bundle, Group group) {
        if (Objects.nonNull(householdDTO.getLatitude()) && Objects.nonNull(householdDTO.getLongitude())) {
            group.getCharacteristic().forEach(characteristicComponent -> {
                if (characteristicComponent.getValue() instanceof Reference) {
                    String valueReference = characteristicComponent.getValueReference().getReference();
                    if (valueReference.startsWith(String.valueOf(ResourceType.Location))) {
                        Bundle locationBundle = getLocationByIds(List.of(fhirUtils.getIdFromReference(valueReference)),
                                fhirBundlePoster.resolveDistrictCode(householdDTO.getProvenance().getOrganizationId()));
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
        }
    }

    /**
     * Update Members in Group
     *
     * @param householdDTO - Household details
     * @param bundle       - FHIR Bundle Object
     * @param group        - Group Object
     */
    private void updateMembersInGroup(HouseholdDTO householdDTO, Bundle bundle, Group group) {
        if (Objects.isNull(householdDTO.getHouseholdMembers())) {
            return;
        }
        processHouseholdMembersWithGuardianResolution(householdDTO, bundle, group.getCharacteristic(), householdDTO.getId());
    }

    /**
     * Builds fullUrls and guardian map, resolves guardianId for children, and adds each member to the bundle and group characteristic.
     * Used by both createHousehold and updateMembersInGroup to avoid duplication.
     *
     * @param householdDTO          household with members
     * @param bundle                FHIR transaction bundle
     * @param groupCharacteristic   group characteristic list to add member references to
     * @param householdIdForMembers when non-null (update flow), set on each member before mapping; null for create flow
     */
    private void processHouseholdMembersWithGuardianResolution(HouseholdDTO householdDTO, Bundle bundle,
                                                               List<Group.GroupCharacteristicComponent> groupCharacteristic,
                                                               String householdIdForMembers) {
        List<HouseholdMemberDTO> members = householdDTO.getHouseholdMembers();
        List<String> fullUrls = new ArrayList<>(members.size());
        Map<String, String> guardianRefMap = new HashMap<>();
        buildFullUrlsAndGuardianRefMap(members, fullUrls, guardianRefMap);
        for (int i = 0; i < members.size(); i++) {
            HouseholdMemberDTO member = members.get(i);
            resolveGuardianFhirId(member, guardianRefMap, fullUrls.get(i));
            // getOrCreateMemberUrl -> mapMemberToHousehold/postBundleHouseholdMember each validate
            // dateOfBirth themselves, with the existing record's birthDate (if any) in scope.
            String url = getOrCreateMemberUrl(member, bundle, fullUrls, i, householdIdForMembers);
            fhirMapper.setGroupCharacteristicComponent(groupCharacteristic, url, member);
        }
    }

    /**
     * Rejects a household member write when it would leave birthDate null: a brand-new member
     * (no {@code existingRelatedPerson}) always needs one, but an update that omits dateOfBirth
     * to preserve an already-stored value is allowed through - mirrors the preserve-on-null merge
     * in {@link com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper#setRelatedPerson} so a
     * partial update (e.g. a phone-number-only edit) isn't wrongly rejected.
     */
    private void validateDateOfBirthRequired(HouseholdMemberDTO householdMemberDTO, RelatedPerson existingRelatedPerson) {
        if (Objects.isNull(householdMemberDTO)) {
            throw new BadRequestException(1020, Constants.EMPTY_STRING);
        }
        boolean hasEffectiveDateOfBirth = Objects.nonNull(householdMemberDTO.getDateOfBirth())
                || (Objects.nonNull(existingRelatedPerson) && Objects.nonNull(existingRelatedPerson.getBirthDate()));
        if (!hasEffectiveDateOfBirth) {
            String identifier = StringUtils.isNotBlank(householdMemberDTO.getReferenceId())
                    ? householdMemberDTO.getReferenceId() : householdMemberDTO.getId();
            throw new BadRequestException(1020, Objects.toString(identifier, "unknown"));
        }
    }

    /**
     * Fills fullUrls and guardianRefMap (keyed by id and referenceId). List position is not a key:
     * no client sends a position as guardianId, and a position match can attach the child to the
     * wrong member when the real guardian is not in this payload (UHIS-2725).
     */
    private void buildFullUrlsAndGuardianRefMap(List<HouseholdMemberDTO> members, List<String> fullUrls,
                                                Map<String, String> guardianRefMap) {
        for (int i = 0; i < members.size(); i++) {
            HouseholdMemberDTO m = members.get(i);
            String fullUrl;
            if (StringUtils.isNotBlank(m.getId())) {
                fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, m.getId());
            } else {
                String uuid = fhirUtils.getUniqueId();
                String pathSegment = StringUtils.isNotBlank(m.getRelationship()) ? m.getRelationship() : RELATED_PERSON_PATH_SEGMENT;
                fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, pathSegment, uuid);
            }
            fullUrls.add(fullUrl);
            if (StringUtils.isNotBlank(m.getId())) {
                guardianRefMap.put(m.getId(), fullUrl);
            }
            if (StringUtils.isNotBlank(m.getReferenceId())) {
                guardianRefMap.put(m.getReferenceId(), fullUrl);
            }
        }
    }

    /**
     * Resolves a member's guardian to guardianFhirId when it has no guardianFhirId yet. Two namespaces
     * are supported so the same resolver serves both flows:
     * <ul>
     *   <li>In-app: {@code guardianId} matched against id/referenceId keys only. If it does not match
     *       a member in this payload, guardianFhirId is left unset and a warning is logged. List
     *       position is not used.</li>
     *   <li>Data migration: {@code guardianReferenceId} (the guardian member's baseEntityId,
     *       a UUID) matched against the map — members migrated keep referenceId == baseEntityId.</li>
     * </ul>
     * Any candidate whose full URL equals {@code ownFullUrl} is discarded (and the next lookup is tried),
     * so a member never self-references as its own guardian (UHIS-1011, UHIS-2725). This also covers a
     * guardianReferenceId equal to the member's own referenceId.
     */
    private void resolveGuardianFhirId(HouseholdMemberDTO member, Map<String, String> guardianRefMap,
                                       String ownFullUrl) {
        if (StringUtils.isNotBlank(member.getGuardianFhirId())) {
            return;
        }
        String resolved = null;
        String guardianKey = null;
        boolean guardianIdMissed = false;
        if (member.getGuardianId() != null) {
            guardianKey = String.valueOf(member.getGuardianId());
            resolved = guardianRefMap.get(guardianKey);
            guardianIdMissed = resolved == null;
            resolved = rejectSelfReference(resolved, ownFullUrl, member);
        }
        if (resolved == null && StringUtils.isNotBlank(member.getGuardianReferenceId())) {
            resolved = rejectSelfReference(guardianRefMap.get(member.getGuardianReferenceId()), ownFullUrl, member);
        }
        if (resolved != null) {
            member.setGuardianFhirId(resolved);
        } else if (guardianIdMissed) {
            LOGGER.warn("guardianId={} for member referenceId={} did not match any member id or referenceId; leaving guardian unset",
                    guardianKey, member.getReferenceId());
        }
    }

    private String rejectSelfReference(String resolved, String ownFullUrl, HouseholdMemberDTO member) {
        if (resolved != null && resolved.equals(ownFullUrl)) {
            LOGGER.warn("Ignoring self-referencing guardian for member referenceId={}, guardianId={}, guardianReferenceId={}",
                    member.getReferenceId(), member.getGuardianId(), member.getGuardianReferenceId());
            return null;
        }
        return resolved;
    }

    /**
     * Returns the member URL: either from mapping existing member to household or from posting new member to bundle.
     * In the update flow ({@code householdIdForMembers} non-null) the household id is set on both existing and new
     * members before mapping, so a member added to an existing household gets its household-id identifier.
     */
    private String getOrCreateMemberUrl(HouseholdMemberDTO member, Bundle bundle, List<String> fullUrls,
                                         int index, String householdIdForMembers) {
        if (householdIdForMembers != null) {
            member.setHouseholdId(householdIdForMembers);
        }
        if (StringUtils.isNotBlank(member.getId())) {
            return mapMemberToHousehold(member, bundle);
        }
        return postBundleHouseholdMember(member, bundle, fullUrls.get(index));
    }

    /**
     * Get Patient details by Identifier patientId
     *
     * @param id patientId value
     * @return Bundle Object
     */
    public Bundle getPatientDetailsByPatientId(String id) {
        return restApiUtil.getBatchRequestForCurrentUser(
                String.format(Constants.GET_PATIENT_BY_ID, FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, id));
    }

    /**
     * update patient details based on household member
     *
     * @param id                 idPart
     * @param householdMemberDTO member details
     * @param bundle             Bundle object
     */
    private void updatePatient(String id, HouseholdMemberDTO householdMemberDTO, Bundle bundle) {
        Bundle patientBundle = restApiUtil.getBatchRequest(
                String.format(Constants.GET_PATIENT_BY_ID, FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, id),
                fhirBundlePoster.resolveDistrictCode(householdMemberDTO.getProvenance().getOrganizationId()));
        if (Constants.ZERO < patientBundle.getTotal()) {
            Patient patient = (Patient) patientBundle.getEntry().getFirst().getResource();
            String practitionerId = Objects.nonNull(householdMemberDTO.getProvenance())
                    ? householdMemberDTO.getProvenance().getUserId() : null;
            fhirAssessmentMapper.setPatient(patient, householdMemberDTO, practitionerId);
            fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH,
                            patient.getIdPart()), StringUtil.concatString(Constants.FHIR_BASE_URL, patient.getIdPart()), Bundle.HTTPVerb.PUT,
                    patient, bundle, householdMemberDTO.getProvenance());
        }
    }

    @Override
    public HouseholdMemberDTO updateHouseholdMember(HouseholdMemberDTO householdMemberDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        if (StringUtils.isNotBlank(householdMemberDTO.getId()) && Objects.nonNull(householdMemberDTO.getHouseholdId())) {
            Bundle groupValue = getHouseholdByIds(List.of(householdMemberDTO.getHouseholdId()),
                    fhirBundlePoster.resolveDistrictCode(householdMemberDTO.getProvenance().getOrganizationId()));
            groupValue.getEntry().forEach(entry -> {
                Group group = (Group) entry.getResource();
                String memberUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, householdMemberDTO.getId());
                fhirMapper.setGroupCharacteristicComponent(group.getCharacteristic(), memberUrl, householdMemberDTO);
                fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Group), Constants.FORWARD_SLASH,
                                householdMemberDTO.getHouseholdId()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, householdMemberDTO.getHouseholdId()),
                        Bundle.HTTPVerb.PUT, group, bundle, householdMemberDTO.getProvenance());
            });

        }
        Bundle bundleResponse = getHouseholdMemberByIds(List.of(householdMemberDTO.getId()),
                fhirBundlePoster.resolveDistrictCode(householdMemberDTO.getProvenance().getOrganizationId()));
        bundleResponse.getEntry().forEach(entry -> {
            RelatedPerson relatedPerson = (RelatedPerson) entry.getResource();
            validateDateOfBirthRequired(householdMemberDTO, relatedPerson);
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, householdMemberDTO.getId());
            fhirMapper.setRelatedPerson(householdMemberDTO, relatedPerson, fullUrl);
            String url = StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                    Constants.FORWARD_SLASH, householdMemberDTO.getId());
            //need to be removed in future
            if (Objects.isNull(householdMemberDTO.getPatientId())) {
                relatedPerson.getIdentifier().forEach(identifier -> {
                    if (identifier.getSystem().equals(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL)) {
                        householdMemberDTO.setPatientId(identifier.getValue());
                    }
                });
            }
            //need to be removed in future
            updatePatient(householdMemberDTO.getPatientId(), householdMemberDTO, bundle);
            fhirUtils.setBundle(url,
                    fullUrl,
                    Bundle.HTTPVerb.PUT,
                    relatedPerson,
                    bundle,
                    householdMemberDTO.getProvenance());
        });
        fhirBundlePoster.post(bundle);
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
    private Bundle searchRelatedPersonByIdentifier(String system, String patientId) {
        return restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_HOUSEHOLD_MEMBER_PARAMS, system, patientId));
    }

    /**
     * get household members by patientId
     *
     * @param patientId a household member PatientId.
     * @return HouseholdMemberDTO object
     */
    public HouseholdMemberDTO getHouseholdMemberByPatientId(String patientId) {
        List<HouseholdMemberDTO> householdMemberDTOS = fhirMapper.toHouseholdMembers(
                searchRelatedPersonByIdentifier(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, patientId));
        if (!Objects.isNull(householdMemberDTOS) && householdMemberDTOS.isEmpty()) {
            throw new DataNotFoundException(1007);
        }
        return householdMemberDTOS.getFirst();
    }

    /**
     * Retrieves a household members by their IDs.
     * <p>
     * Given a household member IDs, this method retrieves the corresponding household member object.
     * It utilizes the {@link HouseholdService} to fetch the household member data from the database.
     * </p>
     *
     * @param memberIds The IDs of the household member to retrieve.
     * @return The list of HouseholdMemberDTO object corresponding to the given ID.
     */
    public List<HouseholdMemberDTO> getHouseHoldByMemberIds(List<String> memberIds) {
        Bundle memberBundle = getHouseholdMemberByIds(memberIds);
        return fhirMapper.toHouseholdMembers(memberBundle);
    }

    /**
     * Get Household by id
     *
     * @param groupIds household ids
     * @return Bundle Object
     */
    private Bundle getHouseholdByIds(List<String> groupIds) {
        return restApiUtil.getBatchRequestForCurrentUser(
                String.format(Constants.GET_HOUSEHOLD_PARAMS, String.join(Constants.COMMA, groupIds), groupIds.size()));
    }

    /**
     * Same as {@link #getHouseholdByIds(List)}, but scoped to {@code districtCode} - for write-path
     * lookups (household create/update) that already resolved the district from the request's
     * own provenance, so the read isn't left on the ambient/JOB_USER-fallback {@code _ALL} scope.
     */
    private Bundle getHouseholdByIds(List<String> groupIds, String districtCode) {
        return restApiUtil.getBatchRequest(
                String.format(Constants.GET_HOUSEHOLD_PARAMS, String.join(Constants.COMMA, groupIds), groupIds.size()),
                districtCode);
    }

    /**
     * Get Location by ids
     *
     * @param locationIds - Location ids
     * @return - Bundle Object
     */
    private Bundle getLocationByIds(List<String> locationIds) {
        return restApiUtil.getBatchRequestForCurrentUser(
                String.format(Constants.GET_LOCATION_PARAMS, String.join(Constants.COMMA, locationIds),
                        locationIds.size()));
    }

    /**
     * Same as {@link #getLocationByIds(List)}, but scoped to {@code districtCode}.
     */
    private Bundle getLocationByIds(List<String> locationIds, String districtCode) {
        return restApiUtil.getBatchRequest(
                String.format(Constants.GET_LOCATION_PARAMS, String.join(Constants.COMMA, locationIds),
                        locationIds.size()),
                districtCode);
    }

    /**
     * Get Device by ids
     *
     * @param deviceIds - Device ids
     * @return - Bundle Object
     */
    private Bundle getDeviceByIds(List<String> deviceIds) {
        return restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.DEVICE_LIST, String.join(Constants.COMMA, deviceIds), deviceIds.size()));
    }

    /**
     * Get Household member by ids
     *
     * @param householdMemberIds - Household member ids
     * @return - Bundle Object
     */
    private Bundle getHouseholdMemberByIds(List<String> householdMemberIds) {
        if (isEmptyIdList(householdMemberIds)) {
            return new Bundle();
        }
        return restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.HOUSEHOLD_MEMBER_LIST, String.join(Constants.COMMA, householdMemberIds), householdMemberIds.size()));
    }

    /**
     * Same as {@link #getHouseholdMemberByIds(List)}, but scoped to {@code districtCode}.
     */
    private Bundle getHouseholdMemberByIds(List<String> householdMemberIds, String districtCode) {
        if (isEmptyIdList(householdMemberIds)) {
            return new Bundle();
        }
        return restApiUtil.getBatchRequest(
                String.format(Constants.HOUSEHOLD_MEMBER_LIST, String.join(Constants.COMMA, householdMemberIds), householdMemberIds.size()),
                districtCode);
    }

    /**
     * An empty id list would format to {@code RelatedPerson?_id=&_count=0}, which HAPI runs as a
     * COUNT over every RelatedPerson in the district partition (UHIS-3051). Callers skip the FHIR
     * call instead; the result is the same empty bundle.
     *
     * @param ids resource ids to look up
     * @return {@code true} when there is nothing to look up
     */
    private boolean isEmptyIdList(List<String> ids) {
        return Objects.isNull(ids) || ids.isEmpty();
    }

    /**
     * Get Household member by ids
     *
     * @param id - Household member ids
     * @return - Bundle Object
     */
    public HouseholdMemberDTO getHouseholdMemberById(String id) {
        String url = String.format(Constants.GET_MEMBER_ID, id);
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(url);
        return bundle.getEntry().isEmpty() ? null : fhirMapper.toHouseholdMember((RelatedPerson) bundle.getEntry().getFirst().getResource());
    }

    /**
     * Get Household by villages
     *
     * @param villages        - List of villages
     * @param lastSyncTime    - Last Sync time
     * @param currentSyncTime - Current Sync time
     * @param projections     - List of elements to project
     * @param skip            - skip
     * @param limit           - limit
     * @return - Household bundle Object
     */
    private Bundle getHouseholdByVillages(List<String> villages, Date lastSyncTime,
                                          Date currentSyncTime, List<String> projections, int skip, int limit) {
        if (Objects.isNull(villages) || villages.isEmpty()) {
            return new Bundle();
        }
        // VILLAGE_SYSTEM_URL on Group holds sub-village id; UNION_SYSTEM_URL holds parent union/village id
        // (see FhirMapper#setGroup). Offline sync sends sub-village ids in request.villageIds; matching union-id
        // as well pulled in unrelated households under the same parent (e.g. subVillageId 1215 when only 61 was requested).
        List<String> householdIdentifiers = villages.stream().map(village ->
                StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL, Constants.VERTICAL_BAR, String.valueOf(village))).toList();
        String url = String.format(Constants.HOUSEHOLD_LIST_PARAMS, String.join(Constants.COMMA, householdIdentifiers), skip, limit);
        if (Objects.nonNull(lastSyncTime)) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.LAST_SYNC_QUERY_PARAMS,
                    lastSyncTime.toInstant().toString()));
        }
        if (Objects.nonNull(currentSyncTime)) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.CURRENT_SYNC_QUERY_PARAMS,
                    currentSyncTime.toInstant().toString()));
        }
        if (Objects.nonNull(projections) && !projections.isEmpty()) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.PROJECTION_PARAMS,
                    String.join(Constants.COMMA, projections)));
        }
        return restApiUtil.getBatchRequestForCurrentUser(url);
    }

    /**
     * V2 variant of {@link #getHouseholdByVillages(List, Date, Date, List, int, int)}:
     * walks every FHIR page internally via {@link RestApiUtil#getAllPagesForCurrentUser} instead of
     * returning one page per call, so {@link #getHouseholdListV2} doesn't need a
     * cross-service page-by-page loop. Kept separate from the original so
     * {@code /fetch-synced-data} (which still calls {@link #getHouseholdByVillages}) is unaffected.
     */
    private Bundle getHouseholdByVillagesV2(List<String> villages, Date lastSyncTime,
                                          Date currentSyncTime, List<String> projections, int limit) {
        if (Objects.isNull(villages) || villages.isEmpty()) {
            return new Bundle();
        }
        List<String> householdIdentifiers = villages.stream().map(village ->
                StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL, Constants.VERTICAL_BAR, String.valueOf(village))).toList();
        String url = String.format(Constants.HOUSEHOLD_LIST_V2_PARAMS, String.join(Constants.COMMA, householdIdentifiers), limit);
        if (Objects.nonNull(lastSyncTime)) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.LAST_SYNC_QUERY_PARAMS,
                    lastSyncTime.toInstant().toString()));
        }
        if (Objects.nonNull(currentSyncTime)) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.CURRENT_SYNC_QUERY_PARAMS,
                    currentSyncTime.toInstant().toString()));
        }
        if (Objects.nonNull(projections) && !projections.isEmpty()) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.PROJECTION_PARAMS,
                    String.join(Constants.COMMA, projections)));
        }
        return restApiUtil.getAllPagesForCurrentUser(url);
    }

    /**
     * Get Household member by villages
     *
     * @param villages        - List of villages
     * @param lastSyncTime    - Last Sync time
     * @param currentSyncTime - Current Sync time
     * @param projections     - List of elements to project
     * @param skip            - skip
     * @param limit           -limit
     * @return - Household member bundle Object
     */
    public Bundle getHouseholdMemberByVillages(List<String> villages, Date lastSyncTime,
                                               Date currentSyncTime, List<String> projections, int skip, int limit) {

       if (Objects.isNull(villages) || villages.isEmpty()) {
            return new Bundle();
        }
        List<String> villageIdentifiers = villages.stream().map(village ->
        StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL, Constants.VERTICAL_BAR, String.valueOf(village))).toList();
        String url = String.format(Constants.HOUSEHOLD_MEMBER_LIST_PARAMS, String.join(Constants.COMMA, villageIdentifiers), skip, limit);
        if (Objects.nonNull(lastSyncTime)) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.LAST_SYNC_QUERY_PARAMS,
                    lastSyncTime.toInstant().toString()));
        }
        if (Objects.nonNull(currentSyncTime)) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.CURRENT_SYNC_QUERY_PARAMS,
                    currentSyncTime.toInstant().toString()));
        }
        if (Objects.nonNull(projections) && !projections.isEmpty()) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.PROJECTION_PARAMS,
                    String.join(Constants.COMMA, projections)));
        }
        return restApiUtil.getBatchRequestForCurrentUser(url);
    }

    /**
     * V2 variant of {@link #getHouseholdMemberByVillages}: walks every FHIR page
     * internally instead of one page per call. Kept separate so {@code /fetch-synced-data} (which
     * still calls {@link #getHouseholdMemberByVillages}) is unaffected.
     */
    private Bundle getHouseholdMemberByVillagesV2(List<String> villages, Date lastSyncTime,
                                               Date currentSyncTime, List<String> projections, int limit) {

       if (Objects.isNull(villages) || villages.isEmpty()) {
            return new Bundle();
        }
        List<String> villageIdentifiers = villages.stream().map(village ->
        StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL, Constants.VERTICAL_BAR, String.valueOf(village))).toList();
        String url = String.format(Constants.HOUSEHOLD_MEMBER_LIST_V2_PARAMS, String.join(Constants.COMMA, villageIdentifiers), limit);
        if (Objects.nonNull(lastSyncTime)) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.LAST_SYNC_QUERY_PARAMS,
                    lastSyncTime.toInstant().toString()));
        }
        if (Objects.nonNull(currentSyncTime)) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.CURRENT_SYNC_QUERY_PARAMS,
                    currentSyncTime.toInstant().toString()));
        }
        if (Objects.nonNull(projections) && !projections.isEmpty()) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.PROJECTION_PARAMS,
                    String.join(Constants.COMMA, projections)));
        }
        return restApiUtil.getAllPagesForCurrentUser(url);
    }

    /**
     * Get household members whose RelatedPerson has identifier
     * member-created-by-spice-user-id = {@code userId}.
     *
     * @param createdBySpiceUserId Spice user id stored at member creation
     *                             (immutable identifier on RelatedPerson)
     * @param lastSyncTime         optional last sync filter
     * @param currentSyncTime      optional current sync filter
     * @param projections          optional FHIR element projections
     * @param skip                 page offset
     * @param limit                page size
     * @return Bundle of RelatedPerson resources, or empty bundle if
     *         {@code createdBySpiceUserId} is null
     */
    public Bundle getHouseholdMemberByUserId(Long userId, Date lastSyncTime,
            Date currentSyncTime, List<String> projections, int skip, int limit) {

        if (Objects.isNull(userId)) {
            return new Bundle();
        }
        String identifier = StringUtil.concatString(
                FhirIdentifierConstants.MEMBER_CREATED_BY_SPICE_USER_ID_SYSTEM_URL,
                Constants.VERTICAL_BAR,
                String.valueOf(userId));
        String url = String.format(Constants.HOUSEHOLD_MEMBER_LIST_PARAMS, identifier, skip, limit);
        if (Objects.nonNull(lastSyncTime)) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.LAST_SYNC_QUERY_PARAMS,
                    lastSyncTime.toInstant().toString()));
        }
        if (Objects.nonNull(currentSyncTime)) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.CURRENT_SYNC_QUERY_PARAMS,
                    currentSyncTime.toInstant().toString()));
        }
        if (Objects.nonNull(projections) && !projections.isEmpty()) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.PROJECTION_PARAMS,
                    String.join(Constants.COMMA, projections)));
        }
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("url  =========: {}", RestApiUtil.redactQueryValues(url));
        }
        return restApiUtil.getBatchRequestForCurrentUser(url);
    }

    /**
     * V2 variant of {@link #getHouseholdMemberByUserId}: walks every FHIR page
     * internally instead of one page per call. Kept separate so {@code /fetch-synced-data} (which
     * still calls {@link #getHouseholdMemberByUserId}) is unaffected.
     */
    private Bundle getHouseholdMemberByUserIdV2(Long userId, Date lastSyncTime,
            Date currentSyncTime, List<String> projections, int limit) {

        if (Objects.isNull(userId)) {
            return new Bundle();
        }
        String identifier = StringUtil.concatString(
                FhirIdentifierConstants.MEMBER_CREATED_BY_SPICE_USER_ID_SYSTEM_URL,
                Constants.VERTICAL_BAR,
                String.valueOf(userId));
        String url = String.format(Constants.HOUSEHOLD_MEMBER_LIST_V2_PARAMS, identifier, limit);
        if (Objects.nonNull(lastSyncTime)) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.LAST_SYNC_QUERY_PARAMS,
                    lastSyncTime.toInstant().toString()));
        }
        if (Objects.nonNull(currentSyncTime)) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.CURRENT_SYNC_QUERY_PARAMS,
                    currentSyncTime.toInstant().toString()));
        }
        if (Objects.nonNull(projections) && !projections.isEmpty()) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.PROJECTION_PARAMS,
                    String.join(Constants.COMMA, projections)));
        }
        return restApiUtil.getAllPagesForCurrentUser(url);
    }

    private boolean isVillageScopeSkipRole(String roleName) {
        return com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_PROGRAM_ORGANIZER.equals(roleName)
                || com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_FIELD_ORGANIZER.equals(roleName)
                || com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP.equals(roleName);
    }

    /**
     * Get Household member by villages that has patient vitals.
     * Unique member ids for the village + sync-window are discovered once (chunked FHIR
     * searches) and reused for later spice skip/limit pages in the same window.
     *
     * @param villages        - List of villages
     * @param lastSyncTime    - Last Sync time
     * @param currentSyncTime - Current Sync time
     * @param projections     - List of elements to project
     * @param skip            - skip
     * @param limit           -limit
     * @return - List of member Ids
     */
    public List<String> getHouseholdMemberByVillagesWithPatientVitals(List<String> villages, Date lastSyncTime,
            Date currentSyncTime, List<String> projections, int skip, int limit) {

        if (Objects.isNull(villages) || villages.isEmpty()) {
            return List.of();
        }
        List<String> memberIds = resolveMembersWithPatientVitals(villages, lastSyncTime, currentSyncTime);
        return paginateMemberIds(memberIds, skip, limit);
    }

    private List<String> resolveMembersWithPatientVitals(List<String> villages, Date lastSyncTime,
            Date currentSyncTime) {
        String cacheKey = memberDiscoveryCacheKey(villages, lastSyncTime, currentSyncTime);
        CachedMemberIds cached = memberDiscoveryCache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            LoggerFactory.getLogger(HouseholdServiceImpl.class)
                    .info("Pregnancy member discovery cache hit for {} villages ({} members)",
                            villages.size(), cached.memberIds().size());
            return cached.memberIds();
        }
        CachedMemberIds resolved = memberDiscoveryCache.compute(cacheKey, (ignoredKey, previous) -> {
            if (previous != null && !previous.isExpired()) {
                return previous;
            }
            LoggerFactory.getLogger(HouseholdServiceImpl.class)
                    .info("Pregnancy member discovery cache miss for {} villages; scanning FHIR",
                            villages.size());
            List<String> discovered = List.copyOf(discoverMembersWithPatientVitals(villages, lastSyncTime));
            return new CachedMemberIds(discovered, System.currentTimeMillis() + MEMBER_DISCOVERY_CACHE_TTL_MS);
        });
        evictMemberDiscoveryCache();
        return resolved.memberIds();
    }

    private LinkedHashSet<String> discoverMembersWithPatientVitals(List<String> villages, Date lastSyncTime) {
        List<String> villageIdentifiers = villages.stream()
                .map(village -> StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL,
                        Constants.VERTICAL_BAR, String.valueOf(village)))
                .toList();
        List<String> patientVitalsIdentifier = List.of(Constants.ANC_VISIT_NUMBER, Constants.LAST_MENSTRUAL_PERIOD,
                Constants.PNC_VISIT_NUMBER, Constants.DATE_OF_DELIVERY, Constants.NO_OF_NEONATES,
                Constants.NEONATE_PATIENT_ID, Constants.CHILDHOOD_VISIT_NUMBER, Constants.NEONATE_DEATH_RECORDED_BY_PHU,
                Constants.GRAVIDA).stream().map(patientVital ->
                StringUtil.concatString(FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL, Constants.VERTICAL_BAR, String.valueOf(patientVital))).toList();
        List<String> status = Objects.isNull(lastSyncTime) ? List.of(Constants.PRELIMINARY) : List.of(Constants.PRELIMINARY, Constants.FINAl);
        String vitalTokens = String.join(Constants.COMMA, patientVitalsIdentifier);
        String statusTokens = String.join(Constants.COMMA, status);

        LinkedHashSet<String> memberIds = new LinkedHashSet<>();
        for (int i = 0; i < villageIdentifiers.size(); i += VILLAGE_IDENTIFIER_BATCH_SIZE) {
            int end = Math.min(i + VILLAGE_IDENTIFIER_BATCH_SIZE, villageIdentifiers.size());
            collectMembersWithPatientVitalsForVillageChunk(
                    villageIdentifiers.subList(i, end),
                    vitalTokens,
                    statusTokens,
                    lastSyncTime,
                    memberIds);
        }
        return memberIds;
    }

    private static String memberDiscoveryCacheKey(List<String> villages, Date lastSyncTime, Date currentSyncTime) {
        UserContextDTO user = UserContextHolder.getUserDto();
        long tenantId = user == null ? 0L : user.getTenantId();
        String userId = user == null || user.getId() == null ? "" : String.valueOf(user.getId());
        List<String> sortedVillages = new ArrayList<>(villages);
        sortedVillages.sort(Comparator.nullsLast(String::compareTo));
        return tenantId + "|" + userId + "|" + String.join(Constants.COMMA, sortedVillages)
                + "|" + epochOrNull(lastSyncTime) + "|" + epochOrNull(currentSyncTime);
    }

    private static String epochOrNull(Date date) {
        return date == null ? "null" : String.valueOf(date.getTime());
    }

    private void evictMemberDiscoveryCache() {
        long now = System.currentTimeMillis();
        memberDiscoveryCache.entrySet().removeIf(entry -> entry.getValue().expiresAtMillis() <= now);
        while (memberDiscoveryCache.size() > MEMBER_DISCOVERY_CACHE_MAX_ENTRIES) {
            String oldestKey = null;
            long oldestExpiry = Long.MAX_VALUE;
            for (Map.Entry<String, CachedMemberIds> entry : memberDiscoveryCache.entrySet()) {
                if (entry.getValue().expiresAtMillis() < oldestExpiry) {
                    oldestExpiry = entry.getValue().expiresAtMillis();
                    oldestKey = entry.getKey();
                }
            }
            if (oldestKey == null) {
                break;
            }
            memberDiscoveryCache.remove(oldestKey);
        }
    }

    /**
     * Exhausts pregnancy-vital Observation pages for one village-identifier chunk and adds unique
     * RelatedPerson performer ids. Chunking keeps the chained {@code performer.identifier} OR list
     * small; next-link paging avoids a single {@code _count=9999} scan.
     * <p>
     * First sync ({@code lastSyncTime == null}) deliberately omits {@code _lastUpdated} range
     * filters. Local EXPLAIN (ANALYZE) on {@code sl_fhir} showed the chained performer search
     * already joins {@code HFJ_RES_LINK} + multiple token indexes; adding {@code RES_UPDATED} (and
     * especially pairing it with a sort) pushes Postgres into multi-minute / timeout plans for that
     * unbounded scan (UHIS-2361).
     * </p>
     * <p>
     * Incremental sync ({@code lastSyncTime != null}) instead adds a single
     * {@code _lastUpdated=ge} lower bound (UHIS-2736). Unlike the first-sync case, an incremental
     * scan's candidate set is already expected to be small (recent changes only), so the extra
     * predicate does not reproduce the first-sync full-table-scan plan risk; omitting it entirely
     * made every incremental sync re-scan the user's whole pregnancy-vital history, a 65x prod
     * regression. Intentionally a single lower bound (not also upper-bounding by
     * {@code currentSyncTime}) to keep the added predicate minimal.
     * </p>
     */
    private void collectMembersWithPatientVitalsForVillageChunk(List<String> villageIdentifierChunk,
            String vitalTokens, String statusTokens, Date lastSyncTime, Set<String> memberIds) {
        boolean incremental = Objects.nonNull(lastSyncTime);
        int pageSize = incremental ? PATIENT_VITALS_MEMBER_DISCOVERY_INCREMENTAL_PAGE_SIZE
                : PATIENT_VITALS_MEMBER_DISCOVERY_PAGE_SIZE;
        String url = String.format(Constants.HOUSEHOLD_MEMBER_WITH_PATIENT_VITALS_LIST_PARAMS,
                String.join(Constants.COMMA, villageIdentifierChunk),
                vitalTokens, statusTokens, 0, pageSize);
        if (incremental) {
            url = StringUtil.concatString(url, Constants.AND,
                    String.format(Constants.PREGNANCY_MEMBER_DISCOVERY_SYNC_WINDOW_PARAM,
                            lastSyncTime.toInstant().toString()));
        }
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(url);
        while (bundle != null && bundle.getEntry() != null && !bundle.getEntry().isEmpty()) {
            addMemberIdsFromVitalObservations(bundle, memberIds);
            bundle = restApiUtil.getNextPage(bundle);
        }
    }

    private void addMemberIdsFromVitalObservations(Bundle bundle, Set<String> memberIds) {
        if (bundle == null || bundle.getEntry() == null) {
            return;
        }
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (!(entry.getResource() instanceof Observation observation)) {
                continue;
            }
            for (Reference performer : observation.getPerformer()) {
                if (performer.hasReference()
                        && performer.getReference().startsWith(String.valueOf(ResourceType.RelatedPerson))) {
                    memberIds.add(fhirUtils.getIdFromReference(performer.getReference()));
                }
            }
        }
    }

    /**
     * Slices the discovered unique member list. Order is village-chunk then Observation {@code _id}
     * (not {@code _sort=-performer}), so a given skip/limit page can differ from pre-fix contents.
     * Offline spice aggregation uses a Set, so completeness is the union of pages, not page identity.
     */
    private static List<String> paginateMemberIds(List<String> memberIds, int skip, int limit) {
        int from = Math.max(skip, 0);
        if (from >= memberIds.size()) {
            return List.of();
        }
        int to = limit <= 0 ? memberIds.size() : Math.min(from + limit, memberIds.size());
        return new ArrayList<>(memberIds.subList(from, to));
    }

    /**
     * {@inheritDoc}
     */
    public List<HouseholdDTO> getHouseholdList(RequestDTO requestDTO) {
        List<HouseholdDTO> householdList = new ArrayList<>();
        HouseholdReferenceDTO householdReference = mapGroupsToHouseholds(requestDTO, householdList);
        if (householdList.isEmpty()) {
            return householdList;
        }
        // Default: sequential. Parallel fan-out caused bursty concurrency that OOM-killed
        // the FHIR server under load. Flip app.parallel-household-sub-bundles=true only
        // after raising FHIR server heap and adding a shared bounded executor.
        if (parallelHouseholdSubBundles) {
            fetchAndApplyHouseholdSubBundlesParallel(householdList, householdReference);
        } else {
            applyLocationBundleToHouseholds(householdList, householdReference,
                    fetchLocationBundleForHouseholds(householdReference));
            applyDeviceBundleToHouseholds(householdList, householdReference,
                    fetchDeviceBundleForHouseholds(householdReference));
        }
        return householdList;
    }

    private void fetchAndApplyHouseholdSubBundlesParallel(List<HouseholdDTO> householdList,
                                                          HouseholdReferenceDTO householdReference) {
        CompletableFuture<Bundle> locationF = UserContextAsync.supplyAsync(
                () -> fetchLocationBundleForHouseholds(householdReference));
        CompletableFuture<Bundle> deviceF = UserContextAsync.supplyAsync(
                () -> fetchDeviceBundleForHouseholds(householdReference));
        try {
            CompletableFuture.allOf(locationF, deviceF).join();
            applyLocationBundleToHouseholds(householdList, householdReference, locationF.get());
            applyDeviceBundleToHouseholds(householdList, householdReference, deviceF.get());
        } catch (CompletionException | InterruptedException | ExecutionException e) {
            if (e instanceof InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw new CompletionException("Interrupted during parallel household bundle fetch", ie);
            }
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            if (cause instanceof Error err) {
                throw err;
            }
            if (cause instanceof RuntimeException re) {
                throw re;
            }
            throw new CompletionException("Parallel household bundle fetch failed", cause);
        }
    }

    /**
     * V2 variant of {@link #getHouseholdList}: skips the Device sub-bundle fetch
     * entirely (its mapping is a no-op — see {@link com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper#mapHousehold(HouseholdDTO, org.hl7.fhir.r4.model.Device)} —
     * so fetching it here was pure waste) and uses {@link #getHouseholdByVillagesV2} so the
     * whole village result set comes back in one call. Kept separate from {@link #getHouseholdList}
     * so {@code /fetch-synced-data} is unaffected.
     */
    public List<HouseholdDTO> getHouseholdListV2(RequestDTO requestDTO) {
        List<HouseholdDTO> householdList = new ArrayList<>();
        HouseholdReferenceDTO householdReference = mapGroupsToHouseholdsV2(requestDTO, householdList);
        if (householdList.isEmpty()) {
            return householdList;
        }
        applyLocationBundleToHouseholds(householdList, householdReference,
                fetchLocationBundleForHouseholds(householdReference));
        return householdList;
    }

    /**
     * {@inheritDoc}
     */
    public List<HouseholdMemberDTO> getHouseholdMemberList(RequestDTO request) {
        List<HouseholdMemberDTO> householdMemberList = new ArrayList<>();
        Bundle bundle;
        LoggerFactory.getLogger(HouseholdServiceImpl.class).debug("roleName  =========: {}", request.getRoleName());
        if (isVillageScopeSkipRole(request.getRoleName())) {
            Long spiceUserId = Objects.isNull(request.getUserId()) ? null : request.getUserId();
            bundle = getHouseholdMemberByUserId(spiceUserId, request.getLastSyncTime(),
                    request.getCurrentSyncTime(), null, request.getSkip(), request.getLimit());
        } else {
            bundle = getHouseholdMemberByVillages(request.getVillageIds(), request.getLastSyncTime(),
                    request.getCurrentSyncTime(), null, request.getSkip(), request.getLimit());
        }
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(resource -> resource instanceof RelatedPerson)
                .map(resource -> (RelatedPerson) resource)
                .forEach(relatedPerson -> {
                    HouseholdMemberDTO householdMemberDTO = fhirMapper.toHouseholdMember(relatedPerson);
                    householdMemberList.add(householdMemberDTO);
                });
        return householdMemberList;
    }

    /**
     * V2 variant of {@link #getHouseholdMemberList}: uses the OfflineSync fetch
     * variants so the whole result set comes back in one call. Kept separate so
     * {@code /fetch-synced-data} (which still calls {@link #getHouseholdMemberList}) is unaffected.
     */
    public List<HouseholdMemberDTO> getHouseholdMemberListV2(RequestDTO request) {
        List<HouseholdMemberDTO> householdMemberList = new ArrayList<>();
        Bundle bundle;
        if (isVillageScopeSkipRole(request.getRoleName())) {
            Long spiceUserId = Objects.isNull(request.getUserId()) ? null : request.getUserId();
            bundle = getHouseholdMemberByUserIdV2(spiceUserId, request.getLastSyncTime(),
                    request.getCurrentSyncTime(), null, request.getLimit());
        } else {
            bundle = getHouseholdMemberByVillagesV2(request.getVillageIds(), request.getLastSyncTime(),
                    request.getCurrentSyncTime(), null, request.getLimit());
        }
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(RelatedPerson.class::isInstance)
                .map(RelatedPerson.class::cast)
                .forEach(relatedPerson -> {
                    HouseholdMemberDTO householdMemberDTO = fhirMapper.toHouseholdMember(relatedPerson);
                    householdMemberList.add(householdMemberDTO);
                });
        return householdMemberList;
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
        if (lacksHouseholdLookupKeys(request)) {
            return householdReference;
        }
        Map<String, String> location = new HashMap<>();
        Map<String, String> device = new HashMap<>();
        Bundle bundle = resolveHouseholdBundleForRequest(request);
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Group.class::isInstance)
                .map(Group.class::cast)
                .forEach(group -> {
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
                    if (!deviceIds.isEmpty()) {
                        device.put(householdDTO.getId(), deviceIds.getFirst());
                    }
                    householdList.add(householdDTO);
                });
        householdReference.setLocation(location);
        householdReference.setDevice(device);
        return householdReference;
    }

    /**
     * V2 variant of {@link #mapGroupsToHouseholds}: does not collect Device ids at
     * all (see {@link #getHouseholdListV2}). Kept separate so
     * {@code /fetch-synced-data} (which still calls {@link #mapGroupsToHouseholds}) is unaffected.
     */
    private HouseholdReferenceDTO mapGroupsToHouseholdsV2(RequestDTO request, List<HouseholdDTO> householdList) {
        HouseholdReferenceDTO householdReference = new HouseholdReferenceDTO();
        if (lacksHouseholdLookupKeys(request)) {
            return householdReference;
        }
        Map<String, String> location = new HashMap<>();
        Bundle bundle = resolveHouseholdBundleForRequestV2(request);
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Group.class::isInstance)
                .map(Group.class::cast)
                .forEach(group -> {
                    HouseholdDTO householdDTO = new HouseholdDTO();
                    fhirMapper.mapHousehold(householdDTO, group);
                    List<String> memberLocationIds = new ArrayList<>();
                    group.getCharacteristic().forEach(characteristicComponent -> {
                        if (characteristicComponent.getValue() instanceof Reference) {
                            String valueReference = characteristicComponent.getValueReference().getReference();
                            if (valueReference.startsWith(String.valueOf(ResourceType.Location))) {
                                memberLocationIds.add(fhirUtils.getIdFromReference(valueReference));
                            }
                        }
                    });
                    location.put(householdDTO.getId(), memberLocationIds.getFirst());
                    householdList.add(householdDTO);
                });
        householdReference.setLocation(location);
        return householdReference;
    }

    private boolean lacksHouseholdLookupKeys(RequestDTO request) {
        boolean noVillages = Objects.isNull(request.getVillageIds()) || request.getVillageIds().isEmpty();
        boolean noId = Objects.isNull(request.getId()) || request.getId().isEmpty();
        return noVillages && noId;
    }

    private Bundle resolveHouseholdBundleForRequest(RequestDTO request) {
        return Objects.nonNull(request.getId()) ? getHouseholdByIds(List.of(request.getId()))
                : getHouseholdByVillages(request.getVillageIds(), request.getLastSyncTime(),
                        request.getCurrentSyncTime(), null, request.getSkip(), request.getLimit());
    }

    private Bundle resolveHouseholdBundleForRequestV2(RequestDTO request) {
        return Objects.nonNull(request.getId()) ? getHouseholdByIds(List.of(request.getId()))
                : getHouseholdByVillagesV2(request.getVillageIds(), request.getLastSyncTime(),
                        request.getCurrentSyncTime(), null, request.getLimit());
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
        applyLocationBundleToHouseholds(householdList, householdReference, fetchLocationBundleForHouseholds(householdReference));
    }

    /** IO-only: fetches the Location bundle for the households' location ids (or null if none). */
    private Bundle fetchLocationBundleForHouseholds(HouseholdReferenceDTO householdReference) {
        Map<String, String> locations = householdReference.getLocation();
        if (Objects.isNull(locations) || locations.isEmpty()) {
            return null;
        }
        List<String> locationIds = locations.values().stream().toList();
        return getLocationByIds(locationIds);
    }

    private void applyLocationBundleToHouseholds(List<HouseholdDTO> householdList,
                                                 HouseholdReferenceDTO householdReference,
                                                 Bundle locationBundle) {
        Map<String, String> locations = householdReference.getLocation();
        if (locationBundle == null || Objects.isNull(locations)) {
            return;
        }
        Map<String, Location> locationMap = new HashMap<>();
        locationBundle.getEntry().stream().forEach(entry -> {
            Location location = (Location) entry.getResource();
            locationMap.put(fhirUtils.getIdFromHistoryUrl(location.getId()), location);
        });
        householdList.stream().forEach(householdDTO -> {
            Location location = locationMap.get(locations.get(householdDTO.getId()));
            fhirMapper.mapHousehold(householdDTO, location);
        });
    }

    /**
     * Map device to households
     *
     * @param householdList      - List of household
     * @param householdReference - Household Reference DTO
     */
    /** IO-only: fetches the Device bundle for the households' device ids (or null if none). */
    private Bundle fetchDeviceBundleForHouseholds(HouseholdReferenceDTO householdReference) {
        Map<String, String> devices = householdReference.getDevice();
        if (Objects.isNull(devices) || devices.isEmpty()) {
            return null;
        }
        List<String> deviceIds = devices.values().stream().toList();
        return getDeviceByIds(deviceIds);
    }

    private void applyDeviceBundleToHouseholds(List<HouseholdDTO> householdList,
                                               HouseholdReferenceDTO householdReference,
                                               Bundle deviceBundle) {
        Map<String, String> devices = householdReference.getDevice();
        if (deviceBundle == null || Objects.isNull(devices)) {
            return;
        }
        Map<String, Device> deviceMap = new HashMap<>();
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
                Map<String, List<String>> memberMap = new HashMap<>();
                memberMap.put(householdDTO.getId(), memberIds);
                householdReference.setHouseholdMembers(memberMap);
                mapLocationToHouseholds(List.of(householdDTO), householdReference);
                mapMembersToHouseholds(List.of(householdDTO), householdReference);
            }
        });
        return householdDTO;
    }

    /**
     * {@inheritDoc}
     */
    public HouseholdDTO getHouseholdById(String id) {
        Bundle bundle = getHouseholdByIds(List.of(id));
        HouseholdDTO householdDTO = new HouseholdDTO();
        bundle.getEntry().forEach(entry -> {
            Group group = (Group) entry.getResource();
            fhirMapper.mapHousehold(householdDTO, group);

        });
        return householdDTO;
    }

    /**
     * Get Household by url
     *
     * @param url url to get resources
     * @return - Bundle Object
     */
    private Bundle getHouseHoldByCharacteristicText(String url) {
        return restApiUtil.getBatchRequestForCurrentUser(url);
    }

    /**
     * {@inheritDoc}
     */
    public RelatedPerson getRelatedPersonByPatientId(String patientId) {
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(
                String.format(Constants.GET_HOUSEHOLD_MEMBER_PARAMS, FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, patientId));
        return extractFirstRelatedPerson(bundle);
    }

    /**
     * {@inheritDoc}
     */
    public RelatedPerson getRelatedPersonByPatientId(String patientId, String districtCode) {
        Bundle bundle = restApiUtil.getBatchRequest(
                String.format(Constants.GET_HOUSEHOLD_MEMBER_PARAMS, FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, patientId),
                districtCode);
        return extractFirstRelatedPerson(bundle);
    }

    private RelatedPerson extractFirstRelatedPerson(Bundle bundle) {
        RelatedPerson relatedPerson = null;
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            relatedPerson = (RelatedPerson) entry.getResource();
        }
        return relatedPerson;
    }

    /**
     * {@inheritDoc}
     */
    public int getRelatedPersonCountByHouseholdId(String householdId) {
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(StringUtil.concatString(String.format(Constants.GET_HOUSEHOLD_MEMBER_PARAMS,
                FhirIdentifierConstants.HOUSEHOLD_ID_SYSTEM_URL, householdId)));
        return bundle.getTotal();
    }

    /**
     * {@inheritDoc}
     */
    public HouseholdMemberDTO updateSignature(RequestDTO request) {
        Bundle bundle = restApiUtil.getBatchRequest(String.format(Constants.GET_MEMBER_ID, request.getMemberId()),
                fhirBundlePoster.resolveDistrictCode(request.getProvenance().getOrganizationId()));
        if (Objects.isNull(bundle) || bundle.getEntry().isEmpty()) {
            throw new DataNotFoundException(1007);
        }
        RelatedPerson relatedPerson = (RelatedPerson) bundle.getEntry().getFirst().getResource();
        relatedPerson.getPhoto().clear();
        if (StringUtils.isNotBlank(request.getSignature())) {
            relatedPerson.addPhoto().setUrl(request.getSignature());
        }
        Bundle updateBundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, relatedPerson.getIdPart());
        fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, relatedPerson.getIdPart()),
                fullUrl, Bundle.HTTPVerb.PUT, relatedPerson, updateBundle, request.getProvenance());
        fhirBundlePoster.post(updateBundle);
        return getHouseholdMemberById(request.getMemberId());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<PatientDTO> getMemberIdByHousehold(RequestDTO requestDTO) {
        Bundle groupBundle = getHouseholdByIds(List.of(requestDTO.getId()));

        if (Objects.isNull(groupBundle) || !groupBundle.hasEntry()) {
            return null;
        }
        List<String> memberIds =  groupBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Group.class::isInstance)
                .map(Group.class::cast)
                .flatMap(group -> group.getCharacteristic().stream())
                .filter(characteristic ->
                        characteristic.hasCode() &&
                                characteristic.getCode().hasText() &&
                                characteristic.getCode().getCoding().stream()
                                        .anyMatch(coding -> FhirIdentifierConstants.RELATIONSHIP_SYSTEM_URL.equals(coding.getSystem())) &&
                                characteristic.hasValueReference() &&
                                characteristic.getValueReference().hasReference()
                )
                .map(characteristic -> {
                    String reference = characteristic.getValueReference().getReference();
                    String[] parts = reference.split(Constants.FORWARD_SLASH);
                    return parts.length > 1 ? parts[1] : null;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        Bundle patientBundle = restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_RELATED_PERSONS, String.join(Constants.COMMA, memberIds), Integer.MAX_VALUE));
        List<PatientDTO> patientDTOS = new ArrayList<>();
        Map<String, Patient> patientResourceMap = new HashMap<>();

        patientBundle.getEntry().forEach(bundleEntryComponent -> {
            if (bundleEntryComponent.getResource() instanceof RelatedPerson relatedPerson) {
                PatientDTO patientDTO = new PatientDTO();
                patientDTO.setMemberId(relatedPerson.getIdPart());
                relatedPerson.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL.equals(identifier.getSystem())) {
                        patientDTO.setPatientId(identifier.getValue());
                    }
                });
                patientDTOS.add(patientDTO);
            } else if (bundleEntryComponent.getResource() instanceof Patient patient) {
                patient.getLink().forEach(link -> {
                    if (Objects.nonNull(link.getOther()) && StringUtils.isNotBlank(link.getOther().getReference())) {
                        if (link.getOther().getReference().contains(ResourceType.RelatedPerson.name())) {
                            patientResourceMap.put(link.getOther().getReference().split("/")[1], patient);
                        }
                    }
                });
            }
        });

        patientDTOS.forEach(patientDTO -> {
            if (!Objects.isNull(patientResourceMap.get(patientDTO.getMemberId()))) {
                patientResourceMap.get(patientDTO.getMemberId()).getIdentifier().forEach(identifier -> {
                    if (identifier.getSystem().contains(FhirIdentifierConstants.TB_CONFIRM_PATIENT)) {
                        patientDTO.setTbConfirmationStatus(identifier.getValue());
                    }
                });
            }
        });
        return patientDTOS;
    }

    /**
     * Get Related Person by id
     *
     * @param id - Related Person id
     * @return - Related Person Object
     */
    public RelatedPerson getRelatedPersonById(String id) {
        String url = String.format(Constants.GET_MEMBER_ID, id);
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(url);
        return bundle.getEntry().isEmpty() ? null : (RelatedPerson) bundle.getEntry().getFirst().getResource();
    }

    /**
     * Same as {@link #getRelatedPersonById(String)}, but scoped to {@code districtCode} - for
     * callers (e.g. the JOB_USER-authenticated offline-sync death/deceased path) that already
     * resolved the district from the write's own provenance instead of the caller's own ambient
     * (and here, nonexistent) district.
     */
    public RelatedPerson getRelatedPersonById(String id, String districtCode) {
        String url = String.format(Constants.GET_MEMBER_ID, id);
        Bundle bundle = restApiUtil.getBatchRequest(url, districtCode);
        return bundle.getEntry().isEmpty() ? null : (RelatedPerson) bundle.getEntry().getFirst().getResource();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, MemberFhirLookupDTO> getMemberFhirIdsByNationalIds(RequestDTO request) {
        if (Objects.isNull(request)) {
            return Map.of();
        }
        validateLookupSize(request.getNationalIds());
        validateLookupSize(request.getBaseEntityIds());

        Map<String, MemberFhirLookupDTO> result = new ConcurrentHashMap<>();
        mergeMemberFhirIdsByIdentifierSystem(request.getNationalIds(),
                FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID,
                relatedPerson -> extractIdentifierValue(relatedPerson,
                        FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID),
                result);
        mergeMemberFhirIdsByIdentifierSystem(request.getBaseEntityIds(),
                FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL,
                relatedPerson -> extractIdentifierValue(relatedPerson,
                        FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL),
                result);
        return result;
    }

    /**
     * Rejects a lookup list larger than {@link Constants#NATIONAL_ID_LOOKUP_MAX_REQUEST_SIZE} before
     * any FHIR call is made, so a pathologically large request fails fast instead of tying up
     * FHIR-client concurrency permits for however long that many parallel chunk searches take.
     */
    private void validateLookupSize(List<String> lookupIds) {
        if (Objects.nonNull(lookupIds) && lookupIds.size() > Constants.NATIONAL_ID_LOOKUP_MAX_REQUEST_SIZE) {
            throw new BadRequestException(1038, String.valueOf(lookupIds.size()),
                    String.valueOf(Constants.NATIONAL_ID_LOOKUP_MAX_REQUEST_SIZE));
        }
    }

    /**
     * Resolves every {@link Constants#NATIONAL_ID_LOOKUP_BATCH_SIZE}-sized chunk of {@code lookupIds}
     * in bounded-width parallel batches instead of one after another - previously wall-clock time
     * scaled linearly with {@code ceil(lookupIds.size() / NATIONAL_ID_LOOKUP_BATCH_SIZE)} sequential
     * blocking FHIR calls (see the performance investigation for this endpoint). At most
     * {@link #nationalIdLookupMaxConcurrentChunks} chunks run at once, each batch fully joined before
     * the next starts - this loop can produce far more chunks per request than the small fixed
     * fan-outs elsewhere in this class, so it deliberately does not fire every chunk at once. Chunks
     * are guaranteed disjoint (each requested value is deduped into exactly one chunk below), so
     * concurrent chunks never write the same key into {@code result} - only the map itself (a
     * {@link ConcurrentHashMap}) needs to be concurrency-safe, not the per-chunk merge logic in
     * {@link #mergeMemberFhirIdsFromIdentifierChunk}. {@link UserContextAsync} propagates the calling
     * thread's district/user context onto each worker thread so
     * {@code restApiUtil.getAllPagesForCurrentUser} still resolves the right district there.
     */
    private void mergeMemberFhirIdsByIdentifierSystem(List<String> lookupIds, String identifierSystem,
            Function<RelatedPerson, String> lookupKeyExtractor, Map<String, MemberFhirLookupDTO> result) {
        if (CollectionUtils.isEmpty(lookupIds)) {
            return;
        }

        List<String> normalizedIds = lookupIds.stream()
                .filter(StringUtils::isNotBlank)
                .map(String::trim)
                .distinct()
                .toList();

        if (normalizedIds.isEmpty()) {
            return;
        }

        List<List<String>> chunks = new ArrayList<>();
        for (int i = 0; i < normalizedIds.size(); i += Constants.NATIONAL_ID_LOOKUP_BATCH_SIZE) {
            int end = Math.min(i + Constants.NATIONAL_ID_LOOKUP_BATCH_SIZE, normalizedIds.size());
            chunks.add(normalizedIds.subList(i, end));
        }

        int concurrency = Math.max(1, nationalIdLookupMaxConcurrentChunks);
        for (int batchStart = 0; batchStart < chunks.size(); batchStart += concurrency) {
            List<List<String>> batch = chunks.subList(batchStart, Math.min(batchStart + concurrency, chunks.size()));
            List<CompletableFuture<Void>> batchFutures = batch.stream()
                    .map(chunk -> UserContextAsync.<Void>supplyAsync(() -> {
                        mergeMemberFhirIdsFromIdentifierChunk(chunk, identifierSystem, lookupKeyExtractor, result);
                        return null;
                    }))
                    .toList();
            try {
                CompletableFuture.allOf(batchFutures.toArray(new CompletableFuture[0])).join();
            } catch (CompletionException e) {
                Throwable cause = Objects.nonNull(e.getCause()) ? e.getCause() : e;
                if (cause instanceof Error err) {
                    throw err;
                }
                if (cause instanceof RuntimeException re) {
                    throw re;
                }
                throw new CompletionException("Parallel national-id chunk lookup failed", cause);
            }
        }
    }

    private void mergeMemberFhirIdsFromIdentifierChunk(List<String> lookupIds, String identifierSystem,
            Function<RelatedPerson, String> lookupKeyExtractor, Map<String, MemberFhirLookupDTO> result) {
        String identifierTokens = lookupIds.stream()
                .map(lookupId -> StringUtil.concatString(identifierSystem, Constants.VERTICAL_BAR, lookupId))
                .collect(Collectors.joining(Constants.COMMA));

        String url = String.format(Constants.GET_MEMBERS_BY_NATIONAL_IDS, identifierTokens, lookupIds.size());
        Bundle bundle = restApiUtil.getAllPagesForCurrentUser(url);
        if (Objects.isNull(bundle)) {
            bundle = new Bundle();
        }

        Set<String> requestedLookupIds = new HashSet<>(lookupIds);
        Map<String, Patient> patientByMemberId = buildPatientByMemberIdMap(bundle);

        bundle.getEntry().forEach(entry -> {
            if (!(entry.getResource() instanceof RelatedPerson relatedPerson)) {
                return;
            }

            String lookupKey = lookupKeyExtractor.apply(relatedPerson);
            if (StringUtils.isBlank(lookupKey) || !requestedLookupIds.contains(lookupKey)
                    || result.containsKey(lookupKey)) {
                return;
            }

            String memberId = fhirUtils.getIdFromHistoryUrl(relatedPerson.getId());
            String patientId = extractPatientFhirId(relatedPerson, patientByMemberId);
            result.put(lookupKey, new MemberFhirLookupDTO(memberId, patientId));
        });

        // Computed against requestedLookupIds (this chunk's own set) rather than a before/after
        // result.size() delta, since other chunks may be inserting their own (disjoint) keys into the
        // shared map concurrently - a size-delta would double-count or miss entries depending on
        // interleaving. Every id here belongs to exactly one chunk (normalizedIds is deduped before
        // chunking), so no other chunk can resolve one of these specific keys concurrently.
        long resolvedInThisChunk = requestedLookupIds.stream().filter(result::containsKey).count();
        if (resolvedInThisChunk < requestedLookupIds.size()) {
            Set<String> unresolved = new HashSet<>(requestedLookupIds);
            unresolved.removeIf(result::containsKey);
            LOGGER.warn("[getMemberFhirIdsByNationalIds] Chunk under system {} resolved {}/{} requested "
                            + "identifiers; unresolved={}. This can indicate a transient FHIR search/paging "
                            + "issue rather than a genuine no-match - retrying just these ids is expected to "
                            + "succeed if so. url={}",
                    identifierSystem, resolvedInThisChunk, requestedLookupIds.size(), unresolved, url);
        }
    }

    private Map<String, Patient> buildPatientByMemberIdMap(Bundle bundle) {
        Map<String, Patient> patientByMemberId = new HashMap<>();
        bundle.getEntry().forEach(entry -> {
            if (!(entry.getResource() instanceof Patient patient)) {
                return;
            }
            patient.getLink().forEach(link -> {
                if (!link.hasOther() || StringUtils.isBlank(link.getOther().getReference())
                        || !link.getOther().getReference().contains(ResourceType.RelatedPerson.name())) {
                    return;
                }
                String memberId = link.getOther().getReference().split(Constants.FORWARD_SLASH)[1];
                patientByMemberId.putIfAbsent(memberId, patient);
            });
        });
        return patientByMemberId;
    }

    private String extractIdentifierValue(RelatedPerson relatedPerson, String identifierSystem) {
        return relatedPerson.getIdentifier().stream()
                .filter(identifier -> identifierSystem.equals(identifier.getSystem()))
                .map(Identifier::getValue)
                .filter(StringUtils::isNotBlank)
                .findFirst()
                .orElse(null);
    }

    private String extractPatientFhirId(RelatedPerson relatedPerson, Map<String, Patient> patientByMemberId) {
        if (relatedPerson.hasPatient() && relatedPerson.getPatient().hasReference()) {
            return fhirUtils.getIdFromReference(relatedPerson.getPatient().getReference());
        }
        Patient patient = patientByMemberId.get(relatedPerson.getIdPart());
        return Objects.nonNull(patient) ? patient.getIdPart() : null;
    }
}
