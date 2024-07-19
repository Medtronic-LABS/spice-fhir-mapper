package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;
import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.client.interceptor.SimpleRequestHeaderInterceptor;
import ca.uhn.fhir.validation.FhirValidator;
import ca.uhn.fhir.validation.ValidationResult;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Provenance;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.MetaCodeDetails;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.MetaCodeDetailsRepository;

/**
 * <p>
 * This class Implements FHIR util operations
 * </p>
 *
 * @author Nandhakumar Karthikeyan created on Feb 09, 2024
 */
@Component
public class FhirUtils {

    @Autowired
    private MetaCodeDetailsRepository metaCodeDetailsRepository;

    @Autowired
    private RedisTemplate<String, Map<String, MetaCodeDetails>> redisTemplate;

    private Map<String, MetaCodeDetails> codeDetails = new HashMap<>();

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    /**
     * Get FHIR IDs from FHIR response
     *
     * @param fhirResponseDTO FHIR successResponse
     * @return Map of IDs
     */
    public Map<String, List<String>> getFhirIdsFromResponse(FhirResponseDTO fhirResponseDTO) {
        Map<String, List<String>> fhirIds = new HashMap<>();
        fhirResponseDTO.getEntry().forEach(entry -> {
            Map<String, Object> fhirRes = (Map<String, Object>) entry;
            if (!Objects.isNull(fhirRes.get(Constants.RESPONSE))) {
                Map<String, Object> res = (Map<String, Object>) fhirRes.get(Constants.RESPONSE);
                if (!Objects.isNull(res.get(Constants.STATUS)) && res.get(Constants.STATUS).toString().contains(Constants.CREATED)) {
                    String locationString = !Objects.isNull(res.get(Constants.LOCATION)) ? res.get(Constants.LOCATION)
                            .toString() : "";
                    String[] parts = locationString.split(Constants.FORWARD_SLASH);
                    if (Objects.isNull(fhirIds.get(parts[0]))) {
                        fhirIds.put(parts[0], new ArrayList<>());
                    }
                    fhirIds.get(parts[0]).add(parts[1]);
                }
            }
        });
        return fhirIds;
    }

    /**
     * Create a Client for FHIR values fetch
     *
     * @param url         FHIR server url
     * @param clientValue Spice client
     * @param token       Spice auth token
     * @return Client Object
     */
    public IGenericClient getClient(String url, String clientValue, String token) {
        FhirContext fhirContext = FhirContext.forR4();
        // Create a FHIR client
        IGenericClient client = fhirContext.newRestfulGenericClient(url);
        client.registerInterceptor(new SimpleRequestHeaderInterceptor(Constants.CLIENT, clientValue));
        client.registerInterceptor(new SimpleRequestHeaderInterceptor(Constants.AUTHORIZATION, token));
        return client;
    }

    public ValidationResult getFhirValidationResult(Resource resource) {
        FhirContext fhirContext = FhirContext.forR4();
        FhirValidator validator = fhirContext.newValidator();
        return validator.validateWithResult(resource);
    }
    
    /**
     * set Bundle values
     *
     * @param url      resource url
     * @param fullUrl  resource full url
     * @param verb     request type
     * @param resource resource object
     * @param bundle   Bundle Object
     */
    public void setBundle(String url,
                          String fullUrl,
                          Bundle.HTTPVerb verb,
                          Resource resource,
                          Bundle bundle,
                          ProvenanceDTO provenance) {
        setCreatedBy(url, bundle, provenance, verb);
        bundle.addEntry().setFullUrl(fullUrl).setResource(resource).getRequest().setMethod(verb).setUrl(url);
    }

    /**
     * Add a new entry to a FHIR Bundle. The entry is created with the provided
     * FHIR Resource and HTTP verb. The full URL and the resource-specific URL are also set for the entry.
     * A Provenance resource is created and added to the Bundle for the operation.
     *
     * @param id The ID of the FHIR Resource to be added to the Bundle.
     * @param fullUrl The full URL of the FHIR Resource.
     * @param verb The HTTP verb representing the type of operation to be performed on the Resource.
     * @param resource The FHIR Resource to be added to the Bundle.
     * @param bundle The FHIR Bundle to which the Resource is to be added.
     * @param provenance The Provenance data to be associated with the operation.
     */
    public void setBundleUsingId(String id,
                          String fullUrl,
                          Bundle.HTTPVerb verb,
                          Resource resource,
                          Bundle bundle,
                          ProvenanceDTO provenance) {
        String url = resource.getResourceType().toString().concat(Constants.FORWARD_SLASH).concat(id);
        setCreatedBy(url, bundle, provenance, verb);
        bundle.addEntry().setFullUrl(fullUrl).setResource(resource).getRequest().setMethod(verb).setUrl(url);
    }

    /**
     * Set Bundle values without Provenance
     *
     * @param url      resource url
     * @param fullUrl  resource full url
     * @param verb     request type
     * @param resource resource object
     * @param bundle   Bundle Object
     */
    public void setBundle(String url, String fullUrl, Bundle.HTTPVerb verb, Resource resource, Bundle bundle) {
        bundle.addEntry().setFullUrl(fullUrl).setResource(resource).getRequest().setMethod(verb).setUrl(url);
    }

    /**
     * Create provenance Document for the resources
     *
     * @param url               FHIR Url
     * @param bundle            Bundle Object
     * @param provenanceDetails provenance Details
     */
    public void setCreatedBy(String url, Bundle bundle, ProvenanceDTO provenanceDetails, Bundle.HTTPVerb verb) {
        Provenance provenance = new Provenance();
        String uuid = getUniqueId();
        Map<String, MetaCodeDetails> codes = getCodeDetails();
        List<Coding> coding = new ArrayList<>();
        if (!Objects.isNull(codes.get(verb.toString()))) {
            codes.get(verb.toString()).getCodes().forEach(code -> {
                coding.add(new Coding()
                        .setCode(code.getCode()).setDisplay(code.getDisplay()).setSystem(code.getSystem()));
            });
        }
        provenance.setRecorded(provenanceDetails.getModifiedDate());
        provenance.addTarget(new Reference(url));
        provenance.addAgent().setOnBehalfOf(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Organization),
                Constants.FORWARD_SLASH, provenanceDetails.getOrganizationId())))
                .setWho(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Practitioner),
                Constants.FORWARD_SLASH, provenanceDetails.getUserId()))).setRole(List.of(new CodeableConcept().setCoding(coding).setText(verb.toString())));
        bundle.addEntry()
                .setFullUrl(StringUtil.concatString(Constants.FHIR_BASE_URL, uuid))
                .setResource(provenance)
                .getRequest()
                .setMethod(Bundle.HTTPVerb.POST)
                .setUrl(StringUtil.concatString(String.valueOf(ResourceType.Provenance), Constants.FORWARD_SLASH,
                        Constants.FHIR_BASE_URL, uuid));
    }

    /**
     * Get id value form history URL
     *
     * @param url Reference History URL
     * @return Id value
     */
    public String getIdFromHistoryUrl(String url) {
        String[] paths = url.split(Constants.FHIR_HISTORY_ID_REGEX)[Constants.ZERO].split(Constants.FORWARD_SLASH);
        return paths[paths.length - Constants.ONE];
    }

    /**
     * Get id value form Reference
     *
     * @param reference Reference
     * @return Id value
     */
    public String getIdFromReference(String reference) {
        String[] referencePaths = reference.split(Constants.FORWARD_SLASH);
        return referencePaths[referencePaths.length - Constants.ONE];
    }

    /**
     * Get id value form Reference
     *
     * @param reference Reference
     * @return Id value
     */
    public String getIdFromResourceUrl(String reference) {
        String[] referencePaths = reference.split(Constants.FORWARD_SLASH);
        return referencePaths.length > 1 ? referencePaths[Constants.ONE] : reference;
    }

    /**
     * Generate Unique Id For FHIR ID
     *
     * @return unique Id
     */
    public String getUniqueId() {
        return UUID.randomUUID().toString();
    }

    /**
     * {@inheritDoc}
     */
    public Map<String, List<MetaCodeDetails>> getFhirCodes() {
        List<MetaCodeDetails> codes = metaCodeDetailsRepository.findAll();
        Map<String, List<MetaCodeDetails>> codesMap = new HashMap<>();
        for (MetaCodeDetails codeDetails : codes) {
            if (!codesMap.containsKey(codeDetails.getName())) {
                codesMap.put(codeDetails.getName(), new ArrayList<>());
            }
            codesMap.get(codeDetails.getName()).add(codeDetails);
        }
        return codesMap;
    }

    /**
     * Initialze the roles map in redis
     *
     * @return Map<String, List < String>>
     */
    public Map<String, MetaCodeDetails> initiateCodesMap() {
        List<Map<String, MetaCodeDetails>> roleListRedis = new ArrayList<>();
        try {
            roleListRedis = redisTemplate.opsForList()
                    .range(Constants.META_CODE_DETAILS_REDIS_KEY, Constants.ZERO, Constants.ONE);

        } catch (Exception exception) {
            Logger.logError(exception.getMessage(), exception);
        }
        if (!Objects.isNull(roleListRedis) && roleListRedis.isEmpty()) {
            roleListRedis = loadRedisData(roleListRedis);
        }
        codeDetails = roleListRedis.get(Constants.ZERO);
        return roleListRedis.get(Constants.ZERO);
    }

    /**
     * <p>
     * Loads organization data into redis.
     * </p>
     *
     * @param roleListRedis - list of organization
     * @return List - list of organization
     */
    private List<Map<String, MetaCodeDetails>> loadRedisData(List<Map<String, MetaCodeDetails>> roleListRedis) {
        try {
            roleListRedis.clear();
            Map<String, MetaCodeDetails> codes = initiateMap();
            redisTemplate.opsForList().leftPush(Constants.META_CODE_DETAILS_REDIS_KEY, codes);
            roleListRedis = redisTemplate.opsForList()
                    .range(Constants.META_CODE_DETAILS_REDIS_KEY, Constants.ZERO, Constants.ONE);
        } catch (Exception exception) {
            Logger.logError(exception.getMessage(), exception);
        }

        return roleListRedis;
    }

    public Map<String, MetaCodeDetails> initiateMap() {
        List<MetaCodeDetails> codes = metaCodeDetailsRepository.findAll();
        Map<String, MetaCodeDetails> codesMap = new HashMap<>();
        for (MetaCodeDetails codeDetails : codes) {
            codesMap.put(codeDetails.getName(), codeDetails);
        }
        return codesMap;
    }

    /**
     * Gets a code Details
     *
     * @return Map<String, List < MetaCodeDetails>>
     */
    public Map<String, MetaCodeDetails> getCodeDetails() {
        // initiateCodesMap();
        return codeDetails;
    }

    public String getFhirBaseUrl() {
        return fhirServerUrl;
    }


    /**
     * Creates a `CodeableConcept` object with `Coding` objects based on a key and
     * its corresponding list of `MetaCodeDetails`.
     *
     * @param key The `key` parameter in the `setCodes` method is used to retrieve a list of
     *            `MetaCodeDetails` based on the provided key. This list of `MetaCodeDetails` contains information
     *            such as system, code, and display values. The method then creates a `CodeableConcept`
     * @return A CodeableConcept object
     */
    public CodeableConcept setCodes(String key) {
        MetaCodeDetails codeDetails = getCodeDetails().get(key);
        CodeableConcept codeableConcept = new CodeableConcept();
        if (!Objects.isNull(codeDetails) && !Objects.isNull(codeDetails.getCodes())) {
            codeDetails.getCodes().forEach(code -> {
                Coding coding = new Coding();
                coding.setSystem(code.getSystem());
                coding.setCode(code.getCode());
                coding.setDisplay(code.getDisplay());
                codeableConcept.addCoding(coding);
            });
        }
        codeableConcept.setText(key);
        return codeableConcept;
    }

    /**
     * Creates a `CodeableConcept` object with `Coding` objects based on a key and
     * its corresponding list of `MetaCodeDetails`.
     *
     * @param key The `key` parameter in the `setCodes` method is used to retrieve a list of
     *            `MetaCodeDetails` based on the provided key. This list of `MetaCodeDetails` contains information
     *            such as system, code, and display values. The method then creates a `CodeableConcept`
     * @return A CodeableConcept object
     */
    public String getText(String key) {
        MetaCodeDetails codeDetails = getCodeDetails().get(key);
        return !Objects.isNull(codeDetails) ? codeDetails.getText(): null;
    }

    /**
     * Get Date in FHIR format
     * @param date dateType
     * @return DateString
     */
    public String getFhirDateString(String date) {
        return new SimpleDateFormat(Constants.FHIR_SEARCH_DATE_FORMAT).format(
                DateUtil.addDate(new Date(), Constants.TODAY.equals(date) ? Constants.ZERO : Constants.ONE));
    }

    /**
     * Converts FHIR Bundle object to JSON format using a FHIR parser, and returns
     * the JSON string.
     *
     * @param bundle An object representing a FHIR Bundle. In the FHIR (Fast Healthcare Interoperability Resources) standard, a Bundle is a
     *               container for a collection of resources, such as patient records, observations, or other
     *               healthcare-related data.
     * @return String Encoded Resource
     */
    public String toString(Bundle bundle) {
        FhirContext fhirContext = FhirContext.forR4();
        IParser parser = fhirContext.newJsonParser();
        return parser.encodeResourceToString(bundle);
    }


    public CodeableConcept createCodeableConcept(String mapName) {
        CodeableConcept codeableConcept = setCodes(mapName);
        codeableConcept.setText(mapName);
        return codeableConcept;
    }

    /**
     * Converts pregnancy type Boolean to String.
     *
     * @param status    The pregnancy status to be converted. It is a Boolean value.
     * @return Returns the String value based on the pregnancy status.
     */
    public String convertPregnancyType(Boolean status) {
        return Boolean.TRUE.equals(status) ? Constants.YES : Boolean.FALSE.equals(status) ? Constants.NO : Constants.NA;
    }
 }
