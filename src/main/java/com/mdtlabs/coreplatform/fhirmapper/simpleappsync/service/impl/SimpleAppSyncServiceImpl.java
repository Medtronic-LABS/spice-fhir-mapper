package com.mdtlabs.coreplatform.fhirmapper.simpleappsync.service.impl;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;

import ca.uhn.fhir.context.FhirContext;
import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.instance.model.api.IBaseBundle;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Provenance;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.StringType;
import org.hl7.fhir.r4.model.Subscription;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ServicesException;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppChangeDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppChangesDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppChangesRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppMemberBaseEntityIdsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppPatientRecordsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppPatientRecordsRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppPatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppRecordDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppRegisteringFacilityDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppResourceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppResourceRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppSubscriptionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppSubscriptionRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.simpleappsync.service.SimpleAppSyncService;

/**
 * <p>
 * The FHIR side of simple-app-service's synchronisation. Every read is a FHIR search or read through {@link RestApiUtil} in
 * the requested partition ({@code 0} = {@value Constants#SIMPLEAPP_SYNC_DEFAULT_TENANT}); a search whose result is a decision
 * bypasses HAPI's search cache.
 * </p>
 * <p>
 * Searches across every partition ({@code _ALL}) put the whole FHIR database under load (UHIS-3039), so the partition is
 * required for every search by something other than the resource id: {@code /changes}, {@code /patient-records} and
 * {@code /registering-facility} (reference searches), and {@code /subscription}. It stays optional only for the lookups by
 * id, {@code /resource} ({@code Type?_id=}) and {@code /member-base-entity-ids} ({@code Patient?_id=&_include=}), which
 * simple-app-service makes for references whose partition it cannot know. A failure of fhir-server surfaces as an
 * {@link IllegalStateException} (HTTP 500), never as an empty answer; only a malformed request is a 400.
 * </p>
 * <p>
 * Only the job user reaches it ({@code SimpleAppCallerInterceptor}); {@link SimpleAppSyncPolicy} limits the types read and
 * allows no Subscription but simple-app-service's own REST hook.
 * </p>
 * <p>
 * A change search pages with {@code _getpagesoffset} on {@code _sort=_lastUpdated,_id} rather than HAPI's {@code next} link,
 * which fhir-server rejects (see {@code RestApiUtil#getAllPages}).
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Service
public class SimpleAppSyncServiceImpl implements SimpleAppSyncService {

    private static final int ERROR_PARTITION = 20410;
    private static final int ERROR_TYPE = 20411;
    private static final int ERROR_SINCE = 20412;
    private static final int ERROR_LIMIT = 20413;
    private static final int ERROR_CODE = 20414;
    private static final int ERROR_ID = 20415;
    private static final int ERROR_SUBSCRIPTION = 20416;
    private static final String FHIR_FAILED = "fhir-server could not answer the SimpleApp synchronisation request: ";

    private final RestApiUtil restApiUtil;
    private final FhirContext fhirContext;
    private final SimpleAppSyncPolicy policy;

    /**
     * @param policy the types the synchronisation reads and the only Subscription it may write
     */
    public SimpleAppSyncServiceImpl(RestApiUtil restApiUtil, FhirContext fhirContext, SimpleAppSyncPolicy policy) {
        this.restApiUtil = restApiUtil;
        this.fhirContext = fhirContext;
        this.policy = policy;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SimpleAppChangesDTO changes(SimpleAppChangesRequestDTO request) {
        if (Objects.isNull(request)) {
            throw new BadRequestException(ERROR_PARTITION);
        }
        String tenant = tenant(requirePartition(request.getPartitionId()));
        String type = policy.requireReadableType(requireType(request.getResourceType()));
        if (Objects.isNull(request.getSince())) {
            throw new BadRequestException(ERROR_SINCE);
        }
        int limit = requireLimit(request.getLimit());
        boolean requireCode = request.isRequireCode();
        Set<String> skip = Objects.isNull(request.getSkipIds()) ? Set.of() : new HashSet<>(request.getSkipIds());
        int pageSize = changesPageSize(limit, skip.size());
        String url = String.format(Constants.SIMPLEAPP_SYNC_CHANGES_SEARCH, type, iso(request.getSince()), filters(request),
                requireCode ? Constants.SIMPLEAPP_SYNC_CODED_ELEMENTS : Constants.SIMPLEAPP_SYNC_ELEMENTS, pageSize);
        ChangeQuery query = new ChangeQuery(type, requireCode, request.getSince().toEpochMilli(), skip, limit);
        List<SimpleAppChangeDTO> changes = new ArrayList<>();
        int offset = 0;
        for (int page = 0; page < Constants.FHIR_MAX_SEARCH_PAGES; page++) {
            Bundle bundle = search(url + Constants.SIMPLEAPP_SYNC_PAGE_OFFSET + offset, tenant);
            List<Resource> resources = resources(bundle);
            if (resources.isEmpty()) {
                return new SimpleAppChangesDTO(changes, false);
            }
            if (collect(resources, query, changes)) {
                return new SimpleAppChangesDTO(changes, true);
            }
            // fhir-server names a next page only when there is one: no extra search just to find the end
            if (Objects.isNull(bundle.getLink(IBaseBundle.LINK_NEXT))) {
                return new SimpleAppChangesDTO(changes, false);
            }
            // a server that caps _count below what was asked returns less: the next page starts after what came back
            offset += resources.size();
            if (bundle.hasTotal() && offset >= bundle.getTotal()) {
                return new SimpleAppChangesDTO(changes, false);
            }
        }
        return new SimpleAppChangesDTO(changes, true);
    }

    /**
     * One page holds the whole answer: the limit, the ids skipped at {@code since}, and one more to tell whether more are left.
     * Every further page re-runs the search with a larger offset (the next link is not usable, see
     * {@link Constants#SIMPLEAPP_SYNC_CHANGES_SEARCH}), so a call should need one search, not several.
     */
    static int changesPageSize(int limit, int skipped) {
        return (int) Math.min((long) limit + skipped + 1, Constants.SIMPLEAPP_SYNC_CHANGES_MAX_PAGE_SIZE);
    }

    /** What one changes request asks for: the type, the code rule, the skip list at {@code since}, and the limit. */
    private record ChangeQuery(String type, boolean requireCode, long sinceMillis, Set<String> skip, int limit) {}

    /**
     * Adds one page of search results to {@code changes}, leaving out the ids the caller already has at exactly
     * {@code since}.
     *
     * @return true when the limit was reached and the page still had more results (the caller has more to read)
     */
    private boolean collect(List<Resource> resources, ChangeQuery query, List<SimpleAppChangeDTO> changes) {
        for (Resource resource : resources) {
            Instant updated = lastUpdated(resource);
            String id = resource.getIdElement().getIdPart();
            if (Objects.nonNull(updated) && updated.toEpochMilli() == query.sinceMillis() && query.skip().contains(id)) {
                continue;
            }
            if (changes.size() == query.limit()) {
                return true;
            }
            changes.add(new SimpleAppChangeDTO(query.type(), id, version(resource), updated,
                    !query.requireCode() || isCurrentCodedDiagnosis(resource)));
        }
        return false;
    }

    private static int requireLimit(Integer limit) {
        if (Objects.isNull(limit) || limit < 1 || limit > Constants.SIMPLEAPP_SYNC_MAX_LIMIT) {
            throw new BadRequestException(ERROR_LIMIT);
        }
        return limit;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SimpleAppResourceDTO resource(SimpleAppResourceRequestDTO request) {
        if (Objects.isNull(request)) {
            throw new BadRequestException(ERROR_TYPE);
        }
        String type = policy.requireReadableType(requireType(request.getResourceType()));
        String id = requireId(request.getId());
        Integer partition = request.getPartitionId();
        if (Objects.nonNull(partition) && partition < 0) {
            throw new BadRequestException(ERROR_PARTITION);
        }
        String tenant = tenant(partition);
        // Without a partition: an _id search across partitions (an id lookup, not a scan), for a reference whose partition
        // the caller cannot know.
        SimpleAppResourceDTO found = Objects.isNull(partition) ? searchById(type, id) : read(type, id, tenant);
        if (request.isWithCreationTime() && Constants.SIMPLEAPP_SYNC_FOUND.equals(found.getStatus())) {
            found.setCreatedAt(creationTime(type, id, tenant));
        }
        return found;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SimpleAppPatientRecordsDTO patientRecords(SimpleAppPatientRecordsRequestDTO request) {
        if (Objects.isNull(request)) {
            throw new BadRequestException(ERROR_ID);
        }
        String patientId = requireId(request.getPatientId());
        // A reference search (subject / actor): in the patient's partition only, never across every partition.
        String tenant = tenant(requirePartition(request.getPartitionId()));
        List<SimpleAppRecordDTO> records = new ArrayList<>();
        Set<String> types = Objects.isNull(request.getResourceTypes()) ? Set.of() : new LinkedHashSet<>(request.getResourceTypes());
        for (String type : types) {
            String parameter = Constants.SIMPLEAPP_SYNC_PATIENT_PARAMS.get(type);
            if (Objects.isNull(parameter)) {
                continue;
            }
            boolean codedOnly = request.isRequireCodedConditions() && Constants.SIMPLEAPP_SYNC_CONDITION.equals(type);
            String url = String.format(Constants.SIMPLEAPP_SYNC_PATIENT_RECORDS_SEARCH, type, parameter, patientId,
                    codedOnly ? Constants.SIMPLEAPP_SYNC_CODED_ELEMENTS : Constants.SIMPLEAPP_SYNC_ELEMENTS,
                    Constants.SIMPLEAPP_SYNC_PAGE_SIZE);
            Bundle bundle = fhir(url, () -> restApiUtil.getAllPagesWithoutSearchCache(url, tenant));
            for (Resource resource : resources(bundle)) {
                if (type.equals(resource.fhirType()) && (!codedOnly || isCurrentCodedDiagnosis(resource))) {
                    records.add(new SimpleAppRecordDTO(type, resource.getIdElement().getIdPart(), version(resource)));
                }
            }
        }
        records.sort(Comparator.comparing(SimpleAppRecordDTO::getResourceType).thenComparing(SimpleAppRecordDTO::getId));
        return new SimpleAppPatientRecordsDTO(records);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SimpleAppRegisteringFacilityDTO registeringFacility(SimpleAppPatientRequestDTO request) {
        String patientId = requireId(Objects.isNull(request) ? null : request.getPatientId());
        // A reference search (Provenance target): in the patient's partition only, never across every partition.
        String tenant = tenant(requirePartition(request.getPartitionId()));
        Bundle bundle = search(String.format(Constants.SIMPLEAPP_SYNC_PROVENANCE_SEARCH, patientId,
                Constants.SIMPLEAPP_SYNC_PROVENANCE_PAGE_SIZE), tenant);
        for (Resource resource : resources(bundle)) {
            if (!(resource instanceof Provenance provenance)) {
                continue;
            }
            for (Provenance.ProvenanceAgentComponent agent : provenance.getAgent()) {
                if (agent.hasOnBehalfOf()
                        && ResourceType.Organization.name().equals(agent.getOnBehalfOf().getReferenceElement().getResourceType())
                        && StringUtils.isNotBlank(agent.getOnBehalfOf().getReferenceElement().getIdPart())) {
                    return new SimpleAppRegisteringFacilityDTO(agent.getOnBehalfOf().getReferenceElement().getIdPart());
                }
            }
        }
        return new SimpleAppRegisteringFacilityDTO(null);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SimpleAppMemberBaseEntityIdsDTO memberBaseEntityIds(SimpleAppPatientRequestDTO request) {
        String patientId = requireId(Objects.isNull(request) ? null : request.getPatientId());
        // An _id search (with its _include): without a partition it looks the patient up by id across partitions.
        String tenant = tenant(optionalPartition(request.getPartitionId()));
        Bundle bundle = search(String.format(Constants.SIMPLEAPP_SYNC_PATIENT_WITH_MEMBERS_SEARCH, patientId), tenant);
        Set<String> values = new TreeSet<>();
        for (Resource resource : resources(bundle)) {
            if (resource instanceof RelatedPerson member) {
                for (Identifier identifier : member.getIdentifier()) {
                    if (FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL.equals(identifier.getSystem())
                            && StringUtils.isNotBlank(identifier.getValue())) {
                        values.add(identifier.getValue().trim());
                    }
                }
            }
        }
        return new SimpleAppMemberBaseEntityIdsDTO(new ArrayList<>(values));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SimpleAppSubscriptionDTO subscription(SimpleAppSubscriptionRequestDTO request) {
        if (Objects.isNull(request)) {
            throw new BadRequestException(ERROR_SUBSCRIPTION);
        }
        int partition = requirePartition(request.getPartitionId());
        String tenant = tenant(partition);
        String id = requireId(request.getId());
        if (StringUtils.isAnyBlank(request.getCriteria(), request.getEndpoint())) {
            throw new BadRequestException(ERROR_SUBSCRIPTION);
        }
        policy.requireOwnSubscription(partition, id, request.getCriteria(), request.getEndpoint(), request.getPayload(),
                request.getHeaders());
        Subscription subscription = new Subscription();
        subscription.setId(id);
        subscription.setStatus(Subscription.SubscriptionStatus.REQUESTED);
        subscription.setReason(request.getReason());
        subscription.setCriteria(request.getCriteria());
        Subscription.SubscriptionChannelComponent channel = subscription.getChannel()
                .setType(Subscription.SubscriptionChannelType.RESTHOOK)
                .setEndpoint(request.getEndpoint());
        if (Objects.nonNull(request.getHeaders())) {
            request.getHeaders().stream().filter(StringUtils::isNotBlank).map(StringType::new).forEach(channel.getHeader()::add);
        }
        String body = fhirContext.newJsonParser().encodeResourceToString(subscription);
        RestApiUtil.RawResponse response = restApiUtil.putRaw(String.format(Constants.SIMPLEAPP_SYNC_SUBSCRIPTION_RESOURCE, id), tenant,
                body);
        if (!response.isSuccess()) {
            throw new IllegalStateException(FHIR_FAILED + "the Subscription " + id + " was refused (HTTP " + response.status() + ")");
        }
        return new SimpleAppSubscriptionDTO(true);
    }

    // ---- reads -----------------------------------------------------------------------------------------------------------

    private SimpleAppResourceDTO read(String type, String id, String tenant) {
        RestApiUtil.RawResponse response = restApiUtil.readRaw(String.format(Constants.SIMPLEAPP_SYNC_READ, type, id), tenant);
        if (response.status() == HttpStatus.NOT_FOUND.value()) {
            return absent(Constants.SIMPLEAPP_SYNC_NOT_FOUND);
        }
        if (response.status() == HttpStatus.GONE.value()) {
            return absent(Constants.SIMPLEAPP_SYNC_DELETED);
        }
        if (!response.isSuccess() || StringUtils.isBlank(response.body())) {
            throw new IllegalStateException(FHIR_FAILED + type + "/" + id + " could not be read (HTTP " + response.status() + ")");
        }
        Resource resource = (Resource) fhirContext.newJsonParser().parseResource(response.body());
        return new SimpleAppResourceDTO(Constants.SIMPLEAPP_SYNC_FOUND, version(resource), lastUpdated(resource), null, response.body());
    }

    private SimpleAppResourceDTO searchById(String type, String id) {
        Bundle bundle = search(String.format(Constants.SIMPLEAPP_SYNC_BY_ID_SEARCH, type, id), null);
        for (Resource resource : resources(bundle)) {
            if (type.equals(resource.fhirType()) && id.equals(resource.getIdElement().getIdPart())) {
                return new SimpleAppResourceDTO(Constants.SIMPLEAPP_SYNC_FOUND, version(resource), lastUpdated(resource), null,
                        fhirContext.newJsonParser().encodeResourceToString(resource));
            }
        }
        return absent(Constants.SIMPLEAPP_SYNC_NOT_FOUND);
    }

    /** {@code meta.lastUpdated} of version 1; null when it cannot be read (history unavailable or the read failed). */
    private Instant creationTime(String type, String id, String tenant) {
        try {
            RestApiUtil.RawResponse response = restApiUtil.readRaw(String.format(Constants.SIMPLEAPP_SYNC_FIRST_VERSION, type, id),
                    tenant);
            if (!response.isSuccess() || StringUtils.isBlank(response.body())) {
                return null;
            }
            return lastUpdated((Resource) fhirContext.newJsonParser().parseResource(response.body()));
        } catch (RuntimeException _) {
            return null;
        }
    }

    private Bundle search(String url, String tenant) {
        return fhir(url, () -> restApiUtil.getBatchRequestWithoutSearchCache(url, tenant));
    }

    /** A FHIR failure (which RestApiUtil reports as a 400-mapped exception) becomes a 500, never an empty answer. */
    private static Bundle fhir(String url, Supplier<Bundle> call) {
        try {
            return call.get();
        } catch (ServicesException e) {
            throw new IllegalStateException(FHIR_FAILED + url, e);
        }
    }

    // ---- helpers ---------------------------------------------------------------------------------------------------------

    private static String filters(SimpleAppChangesRequestDTO request) {
        StringBuilder filters = new StringBuilder();
        if (Objects.nonNull(request.getBefore())) {
            filters.append(String.format(Constants.SIMPLEAPP_SYNC_BEFORE_PARAM, iso(request.getBefore())));
        }
        if (Objects.nonNull(request.getCodes()) && !request.getCodes().isEmpty()) {
            for (String code : request.getCodes()) {
                if (Objects.isNull(code) || !Constants.SIMPLEAPP_SYNC_CODE.matcher(code).matches()) {
                    throw new BadRequestException(ERROR_CODE);
                }
            }
            filters.append(String.format(Constants.SIMPLEAPP_SYNC_CODE_PARAM, String.join(Constants.COMMA, request.getCodes())));
        }
        return filters.toString();
    }

    /**
     * True for every non-Condition, and for a Condition SimpleApp can record: a coded diagnosis the patient has now.
     * Enrolment stores a diabetes and a hypertension Condition for every patient, inactive when the diagnosis was not
     * selected; such a Condition is not queued. Once the diagnosis is made the same Condition becomes active, and that
     * version is found as a new change.
     */
    private static boolean isCurrentCodedDiagnosis(Resource resource) {
        return !(resource instanceof Condition condition) || (isCoded(condition) && isCurrent(condition));
    }

    /**
     * Not current: a clinical status other than active / recurrence / relapse, the plain text {@code inactive} without a
     * clinical status code (how a retired diagnosis is stored), or a verification status that negates the diagnosis. A
     * Condition without a clinical status is current, as in simple-integration-service's {@code ConditionConverter}.
     */
    private static boolean isCurrent(Condition condition) {
        List<String> clinical = codesOf(condition.getClinicalStatus(), Constants.CONDITION_CLINCAL_STATUS_SYSTEM);
        boolean current = clinical.isEmpty()
                ? !Constants.CLINCAL_STATUS_CODE_INACTIVE.equalsIgnoreCase(condition.getClinicalStatus().getText())
                : Constants.SIMPLEAPP_SYNC_CURRENT_CLINICAL_STATUSES.containsAll(clinical);
        return current && codesOf(condition.getVerificationStatus(), Constants.SIMPLEAPP_SYNC_VERIFICATION_STATUS_SYSTEM).stream()
                .noneMatch(Constants.SIMPLEAPP_SYNC_NEGATED_VERIFICATION_STATUSES::contains);
    }

    /** The codes of {@code system} in a status; UHIS also puts codings of other systems there (e.g. SNOMED). */
    private static List<String> codesOf(CodeableConcept status, String system) {
        return status.getCoding().stream().filter(coding -> system.equals(coding.getSystem()) && coding.hasCode())
                .map(Coding::getCode).toList();
    }

    /**
     * A Condition is coded with at least one coding that has a code, or a UHIS diagnosis key as {@code code.text}
     * (a UHIS hypertension diagnosis has no coding); simple-integration-service applies the same rule.
     */
    private static boolean isCoded(Condition condition) {
        String text = condition.getCode().getText();
        return condition.getCode().getCoding().stream().anyMatch(Coding::hasCode)
                || (Objects.nonNull(text) && Constants.SIMPLEAPP_SYNC_TEXT_CODED_CONDITIONS.contains(text));
    }

    private static List<Resource> resources(Bundle bundle) {
        List<Resource> resources = new ArrayList<>();
        if (Objects.nonNull(bundle)) {
            for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
                if (Objects.nonNull(entry.getResource())) {
                    resources.add(entry.getResource());
                }
            }
        }
        return resources;
    }

    private static SimpleAppResourceDTO absent(String status) {
        return new SimpleAppResourceDTO(status, null, null, null, null);
    }

    private static Long version(Resource resource) {
        String versionId = resource.getMeta().getVersionId();
        if (StringUtils.isNumeric(versionId)) {
            return Long.parseLong(versionId);
        }
        return resource.getIdElement().hasVersionIdPart() && resource.getIdElement().isVersionIdPartValidLong()
                ? resource.getIdElement().getVersionIdPartAsLong() : null;
    }

    private static Instant lastUpdated(Resource resource) {
        return Objects.isNull(resource.getMeta().getLastUpdated()) ? null : resource.getMeta().getLastUpdated().toInstant();
    }

    private static String iso(Instant instant) {
        return DateTimeFormatter.ISO_INSTANT.format(instant);
    }

    private static int requirePartition(Integer partitionId) {
        if (Objects.isNull(partitionId) || partitionId < 0) {
            throw new BadRequestException(ERROR_PARTITION);
        }
        return partitionId;
    }

    private static Integer optionalPartition(Integer partitionId) {
        if (Objects.nonNull(partitionId) && partitionId < 0) {
            throw new BadRequestException(ERROR_PARTITION);
        }
        return partitionId;
    }

    /** {@code 0} is HAPI's default partition; none means across partitions. */
    static String tenant(Integer partitionId) {
        if (Objects.isNull(partitionId)) {
            return null;
        }
        return partitionId == Constants.SIMPLEAPP_SYNC_DEFAULT_PARTITION_ID ? Constants.SIMPLEAPP_SYNC_DEFAULT_TENANT
                : String.valueOf(partitionId);
    }

    private static String requireType(String type) {
        if (Objects.isNull(type) || !Constants.SIMPLEAPP_SYNC_TYPE.matcher(type).matches()) {
            throw new BadRequestException(ERROR_TYPE);
        }
        return type;
    }

    private static String requireId(String id) {
        if (Objects.isNull(id) || !Constants.SIMPLEAPP_SYNC_ID.matcher(id).matches()) {
            throw new BadRequestException(ERROR_ID);
        }
        return id;
    }
}
