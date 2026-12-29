package com.mdtlabs.coreplatform.fhirmapper.patient.service.impl;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;


import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.*;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.Appointment;
import org.hl7.fhir.r4.model.BooleanType;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Bundle.BundleType;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Coverage;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Immunization;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Provenance;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.hl7.fhir.r4.model.StringType;
import org.hl7.fhir.r4.model.codesystems.SearchComparator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ServicesException;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.MetaCodeDetails;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.CqlApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.enums.FollowUpType;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiagnosisDTO.DiseaseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.fhir.SearchPersonDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.CommonUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirAttribute;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirAttributes;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.PatientPartitionResolver;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.UserContextAsync;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.ConditionConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.EncounterConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientStatusConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PregnancyConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.SearchPersonDetailsConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.SpiceConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.SymptomConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.VitalSignsConverter;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.household.service.HouseholdService;
import com.mdtlabs.coreplatform.fhirmapper.patient.ActiveDiagnosisPatientSearch;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import com.mdtlabs.coreplatform.fhirmapper.patientvisit.service.PatientVisitService;

/**
 * <p>
 * This class is a service class to perform operation on Patient
 * operations.
 * </p>
 *
 * @author Nanthinee sugumar created on Feb 28, 2024
 */
@Service
public class PatientServiceImpl implements PatientService {

    private final FhirBundlePoster fhirBundlePoster;

    /**
     * Max Encounter references per {@code Observation?encounter=Encounter/a,Encounter/b} request to limit URL length.
     */
    private static final int PNC_MAIN_OBSERVATION_ENCOUNTER_BATCH_SIZE = 25;

    private static final Set<String> VITAL_OBSERVATION_ENRICHMENT_TYPES = Set.of(
            Constants.NCD,
            Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE,
            Constants.MEDICAL_REVIEW_VISIT_ENCOUNTER_TYPE,
            Constants.CATARACT);

    private static final Set<String> RMNCH_OBSERVATION_ENRICHMENT_TYPES = Set.of(
            Constants.PWPROFILE,
            Constants.PREGNANCYOUTCOME,
            Constants.ANC,
            Constants.PNC_MOTHER,
            Constants.FAMILY_PLANNING,
            Constants.CHILDHOOD_VISIT);

    /**
     * {@code bgType} values emitted for ANC's member-assessment-history {@code bg} key — ANC's
     * point-of-care form captures fasting/random blood sugar as separate components rather than a
     * single typed reading like NCD, so the type is inferred from which component was populated.
     */
    private static final String ANC_BLOOD_GLUCOSE_TYPE_FASTING = "Fasting";
    private static final String ANC_BLOOD_GLUCOSE_TYPE_RANDOM = "Random";

    /**
     * {@code identifier=} query value (comma-OR'd {@code system|value} tokens) restricting Encounter
     * lookups to RMNCH encounter types, keyed off the Encounter's own {@code ENCOUNTER_TYPE_SYSTEM_URL}
     * identifier. Used to scope patient-vital Observations to RMNCH encounters only, since the
     * Observation's own type identifier is a generic DTO-level category ("assessment") shared with
     * NCD/registration flows and can't discriminate on its own.
     */
    private static final String RMNCH_ENCOUNTER_TYPE_QUERY_VALUE = RMNCH_OBSERVATION_ENRICHMENT_TYPES.stream()
            .map(type -> StringUtil.concatString(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, Constants.VERTICAL_BAR, type))
            .collect(Collectors.joining(Constants.COMMA));

    /**
     * Max RelatedPerson references per {@code Encounter?participant=RelatedPerson/a,...} request.
     */
    private static final int RMNCH_ENCOUNTER_MEMBER_BATCH_SIZE = 25;

    /**
     * Max Encounter references per {@code Observation?encounter=Encounter/a,...} request when fetching
     * patient-vital observations scoped to RMNCH encounters.
     */
    private static final int RMNCH_VITAL_OBSERVATION_ENCOUNTER_BATCH_SIZE = 25;

    /**
     * How many PatientVitals-by-encounter chunks to fetch concurrently. Each chunk can take tens of
     * seconds on a large partitioned FHIR DB; running a few in parallel cuts wall-clock time for
     * {@code /patient/pregnancy/info} (and pre-sync) without changing the query shape. Bounded so
     * we stay under {@code fhir.client.max-concurrent-requests}.
     */
    private static final int RMNCH_VITAL_OBSERVATION_FETCH_CONCURRENCY = 4;

    /**
     * Max household member ids per {@code RelatedPerson?_id=a,...} request when checking TB contact
     * tracing status in {@link #enableContactTracing}.
     */
    private static final int CONTACT_TRACING_BATCH_SIZE = 25;

    private static final Set<String> FACILITY_NAME_ENRICHMENT_TYPES = Set.of(
            Constants.ENROLLMENT,
            Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE);

    private static final Set<String> COMMUNITY_VITAL_RESPONSE_KEYS =
            Set.of(Constants.BP, Constants.BG, Constants.HEIGHT, Constants.WEIGHT, Constants.BMI,
                    Constants.CVD_RISK_LEVEL, Constants.CVD_RISK_SCORE);

    private static final String VITAL_OBSERVATION_IDENTIFIER_TOKENS = buildVitalObservationIdentifierTokens();

    /** Same 8 identifier tokens as {@link #VITAL_OBSERVATION_IDENTIFIER_TOKENS}, split for client-side matching. */
    private static final Set<String> VITAL_OBSERVATION_IDENTIFIER_TOKEN_SET =
            Set.of(VITAL_OBSERVATION_IDENTIFIER_TOKENS.split(Constants.COMMA));

    /**
     * Max RelatedPerson participants per batched PNC fallback {@link Constants#PNC_MOTHER_ENCOUNTERS_BY_MEMBERS_QUERY}
     * request to bound URL length while avoiding per-member round-trips.
     */
    private static final int PNC_FALLBACK_MEMBER_BATCH_SIZE = 25;

    /**
     * Max RelatedPerson participants per member-assessment-history FHIR request to bound URL length.
     * Larger {@code memberIds} lists are chunked and merged before in-memory pagination.
     */
    private static final int MEMBER_ASSESSMENT_MEMBER_BATCH_SIZE = PNC_FALLBACK_MEMBER_BATCH_SIZE;

    /**
     * Default page size when callers omit {@code limit}. Lowered from 1000 to keep a full page's
     * _revinclude Observations / _include Organizations comfortably under HAPI's default
     * include-count cap (see review on UHIS-1649). Note: spice-service's offline sync always
     * sends an explicit {@code limit} (currently 1000), so this default doesn't apply to that
     * traffic — it only bounds callers that don't set a limit.
     */
    private static final int DEFAULT_ASSESSMENT_HISTORY_PAGE_LIMIT = 500;

    /**
     * Encounter types that may carry BP/glucose/CVD for nurse follow-up riskStatus/cvdRisk.
     * Community offline sync stamps {@code NCD}; older paths use {@code assessment};
     * facility reviews use {@code ncdmedicalreview}.
     */
    private static final List<String> FOLLOW_UP_VITALS_ENCOUNTER_TYPES = List.of(
            Constants.ASSESSMENT,
            Constants.NCD,
            Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE);

    /**
     * Max RelatedPerson performers per batched FINAL ANC_VISIT_NUMBER backfill request to bound URL length
     * while eliminating the previous one-request-per-member pattern.
     */
    private static final int ANC_FINAL_PERFORMER_BATCH_SIZE = 25;

    /**
     * Upper-bound on how many FINAL ANC_VISIT_NUMBER observations we allow back per member in the chunked
     * backfill. Each pregnancy episode contributes one observation; a small multiplier leaves headroom for
     * members with multiple episodes without requesting a full-size page.
     */
    private static final int ANC_FINAL_OBSERVATIONS_PER_MEMBER = 10;

    /**
     * Number of latest PNC_MOTHER encounters to allow per member inside the fallback query. The caller only needs
     * the single most-recent encounter per member, so a small multiplier keeps the payload small while still
     * tolerating duplicate/near-duplicate encounters in the server's {@code _sort=-date} ordering.
     */
    private static final int PNC_FALLBACK_ENCOUNTERS_PER_MEMBER = 3;

    /**
     * Requested {@code _count} hint per member on the sync-time PNC_MOTHER search. This is a
     * page size multiplier, not a completeness cap — {@link #fetchPncMotherEncountersForMembers}
     * follows FHIR {@code next} links until the window is exhausted (the server may also return
     * fewer than {@code _count} per page).
     */
    private static final int PNC_SYNC_ENCOUNTERS_PER_MEMBER = 10;

    private final FhirMapper fhirMapper;

    private final PatientPartitionResolver patientPartitionResolver;

    @Autowired
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Autowired
    private FhirUtils fhirUtils;

    @Autowired
    private RestApiUtil restApiUtil;

    public PatientServiceImpl(FhirBundlePoster fhirBundlePoster, FhirMapper fhirMapper,
            CommonConverter commonConverter, PatientPartitionResolver patientPartitionResolver) {
        this.patientPartitionResolver = patientPartitionResolver;
        this.fhirBundlePoster = fhirBundlePoster;
        this.fhirMapper = fhirMapper;
        this.commonConverter = commonConverter;
    }

    @Autowired
    private HouseholdService householdService;

    @Autowired
    private CqlApiInterface cqlApiInterface;

    @Autowired
    private SearchPersonDetailsConverter searchPersonDetailsConverter;

    private SymptomConverter symptomConverter;

    @Autowired
    private PatientConverter patientConverter;

    @Autowired
    private PatientStatusConverter patientStatusConverter;

    @Autowired
    private SpiceConverter spiceConverter;

    @Autowired
    private PregnancyConverter pregnancyConverter;

    private EncounterConverter encounterConverter;

    @Autowired
    private ConditionConverter conditionConverter;

    private final CommonConverter commonConverter;

    @Autowired
    private VitalSignsConverter vitalSignsConverter;

    @Autowired
    private PatientVisitService patientVisitService;

    @Autowired
    private AdminServiceApiInterface adminServiceApiInterface;

    @Value("${app.smart-anc}")
    private Boolean isSmartAnc;

    @Value("${app.parallel-treatment-sub-bundles:false}")
    private boolean parallelTreatmentSubBundles;

    @Value("${app.followup.optimized-query-enabled:false}")
    private boolean followUpOptimizedQueryEnabled;

    @Value("${app.followup.compare-optimized-query:false}")
    private boolean followUpCompareOptimizedQuery;

    @Value("${app.tb-confirmation-lab-test-id}")
    private String tbConfirmationLabTestId;

    /**
     * Follow-up enrichment chunks one request may have in flight at once. This is a per-request
     * cap, not a pod-wide one: the pod-wide FHIR limit is {@code fhir.client.max-concurrent-requests}
     * in {@link RestApiUtil}. {@code 1} or less runs every chunk serially on the request thread.
     */
    @Value("${app.follow-up.enrichment-parallelism:6}")
    private int followUpEnrichmentParallelism;

    /** Members / ids per follow-up enrichment FHIR GET (participant= / performer= / encounter= / identifier=). */
    @Value("${app.follow-up.enrichment-chunk-size:50}")
    private int followUpEnrichmentChunkSize;

    /**
     * Virtual-thread-per-task executor for blocking follow-up enrichment GETs; {@code null} means
     * run serially. It never queues one request behind another; {@link #fetchChunksInParallel}
     * caps each request at {@link #followUpEnrichmentParallelism} chunks in flight.
     */
    private ExecutorService followUpEnrichmentExecutor;

    private static final int DEFAULT_FOLLOW_UP_ENRICHMENT_CHUNK_SIZE = 50;

    private static final ThreadLocal<FollowUpQueryMetrics> FOLLOW_UP_QUERY_METRICS = new ThreadLocal<>();

    /**
     * Per-request counters for follow-up list FHIR performance logging (no PII). The FHIR counters
     * are atomic because enrichment chunks update them from worker threads.
     */
    private static final class FollowUpQueryMetrics {
        private final AtomicInteger fhirCallCount = new AtomicInteger();
        private final AtomicLong fhirExecutionMs = new AtomicLong();
        private int candidateCount;
        private int pageCount;
        private String primaryResource;
    }

    private enum FollowUpPrimaryMode {
        RELATED_PERSON,
        SERVICE_REQUEST,
        APPOINTMENT
    }

    @PostConstruct
    void initFollowUpEnrichmentExecutor() {
        if (followUpEnrichmentParallelism <= 1) {
            return;
        }
        followUpEnrichmentExecutor = Executors.newThreadPerTaskExecutor(
                Thread.ofVirtual().name("followup-enrich-", 1).factory());
    }

    @PreDestroy
    void shutdownFollowUpEnrichmentExecutor() {
        if (Objects.nonNull(followUpEnrichmentExecutor)) {
            followUpEnrichmentExecutor.shutdownNow();
        }
    }

    @Autowired
    public void setSymptomConverter(SymptomConverter symptomConverter) {
        this.symptomConverter = symptomConverter;
    }

    @Autowired
    public void setEncounterConverter(EncounterConverter encounterConverter) {
        this.encounterConverter = encounterConverter;
    }

    /**
     * Search Patient
     *
     * @param patientRequestDTO patientRequestDTO
     * @return PatientRequest Object
     */
    @Override
    public Map<String, Object> getPatientList(PatientRequestDTO patientRequestDTO) {
        long startedAt = System.currentTimeMillis();
        Bundle bundle = new Bundle();
        Map<String, Object> responseMap = new HashMap<>();
        List<String> villageIdentifiers = buildVillageIdentifiers(patientRequestDTO);
        List<String> excludedServiceRequestList = new ArrayList<>();
        String url = buildBasePatientUrl(patientRequestDTO, villageIdentifiers, excludedServiceRequestList);
        String filterUrl = constructUrlWithFilter(patientRequestDTO);
        // The list query carries the caller's own _count/_getpagesoffset, so fetch just that page.
        long listStartedAt = System.currentTimeMillis();
        patientSearchWithFilter(StringUtil.concatString(url, filterUrl), patientRequestDTO, bundle, false);
        long listDurationMs = System.currentTimeMillis() - listStartedAt;
        List<PatientDTO> patientList = bundle.getEntry().stream()
                .filter(entry -> ResourceType.Patient.equals(entry.getResource().getResourceType()))
                .map(entry -> {
                    PatientDTO patientDTO = new PatientDTO();
                    Patient patient = (Patient) entry.getResource();
                    return fhirMapper.toPatient(patient, patientDTO);
                })
                .toList();
        long countStartedAt = System.currentTimeMillis();
        Integer totalCount = getPatientCount(patientRequestDTO, excludedServiceRequestList,
                filterUrl, villageIdentifiers);
        long countDurationMs = System.currentTimeMillis() - countStartedAt;
        Logger.logInfo(StringUtil.concatString(
                "[getPatientList] skip=", String.valueOf(patientRequestDTO.getSkip()),
                " limit=", String.valueOf(patientRequestDTO.getLimit()),
                " listDurationMs=", String.valueOf(listDurationMs),
                " listResultCount=", String.valueOf(patientList.size()),
                " countDurationMs=", String.valueOf(countDurationMs),
                " totalCount=", String.valueOf(totalCount),
                " totalDurationMs=", String.valueOf(System.currentTimeMillis() - startedAt)));
        responseMap.put(Constants.TOTAL_COUNT, totalCount);
        responseMap.put(Constants.PATIENT_LIST, patientList);
        responseMap.put(Constants.REFERENCE_PATIENT_ID, patientList.isEmpty() ? null : patientList.getLast().getId());
        return responseMap;
    }

    private List<String> buildVillageIdentifiers(PatientRequestDTO request) {
        if (Objects.nonNull(request.getPatientFilter())
                && Objects.nonNull(request.getPatientFilter().getVillageId())) {
            request.setVillageIds(List.of(request.getPatientFilter().getVillageId().toString()));
        }
        return ActiveDiagnosisPatientSearch.unionIdentifiers(request.getVillageIds());
    }

    private String buildBasePatientUrl(PatientRequestDTO request, List<String> villageIdentifiers,
            List<String> excludedServiceRequestList) {
        String url = String.format(Constants.PATIENT_LIST_PARAMS, request.getLimit(), request.getSkip());
        if (!excludedServiceRequestList.isEmpty()) {
            url = StringUtil.concatString(url, String.format(Constants.PATIENT_REFERENCE_FILTER_PARAM,
                    String.join(Constants.COMMA, excludedServiceRequestList)));
        }
        if (!villageIdentifiers.isEmpty()) {
            url = StringUtil.concatString(url,
                    String.format(Constants.PATIENT_IDENTIFIER, String.join(Constants.COMMA, villageIdentifiers)));
        }
        if (Objects.nonNull(request.getPatientFilter())
                && Objects.nonNull(request.getPatientFilter().getSubVillageId())) {
            String subVillageIdentifier =
                    StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL, Constants.VERTICAL_BAR,
                            String.valueOf(request.getPatientFilter().getSubVillageId()));

            url = StringUtil.concatString(url,
                    String.format(Constants.PATIENT_IDENTIFIER, subVillageIdentifier));
        }
        return url;
    }

    /**
     * <p>
     * Resolves the total match count from FHIR using {@code _summary=count} on the same filter
     * set as the paged list, rather than walking every matching Patient resource. Counts across
     * the text sub-queries are summed; the sum can marginally over-count a person who matches two
     * different text params (e.g. national-id and phone), which is the same trade-off already
     * accepted by {@link #getRelatedPersonTotalCount}.
     * </p>
     *
     * @param patientRequestDTO  Contains the request parameters for filtering patients.
     * @param existsIds          A list of existing patient IDs to exclude from the count.
     * @param filterUrl          An optional URL for additional filtering of patients.
     * @param villageIdentifiers Pre-built list of UNION_SYSTEM_URL|villageId strings
     *                           (already computed by buildVillageIdentifiers in the calling method).
     * @return The total count of patients based on the given criteria.
     */
    private Integer getPatientCount(PatientRequestDTO patientRequestDTO, List<String> existsIds, String filterUrl,
            List<String> villageIdentifiers) {
        String url = Constants.PATIENT_TOTAL_PARAMS;
        if (!existsIds.isEmpty()) {
            url = StringUtil.concatString(url, String.format(Constants.PATIENT_REFERENCE_FILTER_PARAM,
                    String.join(Constants.COMMA, existsIds)));
        }
        if (!villageIdentifiers.isEmpty()) {
            url = StringUtil.concatString(url,
                    String.format(Constants.PATIENT_IDENTIFIER, String.join(Constants.COMMA, villageIdentifiers)));
        }
        if (Objects.nonNull(patientRequestDTO.getPatientFilter())
                && Objects.nonNull(patientRequestDTO.getPatientFilter().getSubVillageId())) {
            String subVillageIdentifier =
                    StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL, Constants.VERTICAL_BAR,
                            String.valueOf(patientRequestDTO.getPatientFilter().getSubVillageId()));
            url = StringUtil.concatString(url, String.format(Constants.PATIENT_IDENTIFIER, subVillageIdentifier));
        }
        int total = 0;
        for (String queryUrl : buildPatientListSearchUrls(StringUtil.concatString(url, filterUrl),
                patientRequestDTO)) {
            String countUrl = StringUtil.concatString(queryUrl, Constants.AND, Constants.TOTAL_COUNT_PARAM);
            // _summary=count returns the tally in Bundle.total with no entries, so nothing to page.
            Bundle bundle = getPatientListByUrl(countUrl, false);
            if (Objects.nonNull(bundle)) {
                total += bundle.getTotal();
            }
        }
        return total;
    }

    /**
     * <p>
     * Resolves the total match count from FHIR using {@code _summary=count} on the same filter
     * set as the paged search, rather than counting the fetched page. Counts across the text
     * sub-queries are summed; the sum can marginally over-count a person who matches two
     * different text params (e.g. national-id and phone), which is an acceptable trade-off for
     * avoiding a full unpaged fetch.
     * </p>
     *
     * @param patientRequestDTO Contains the request parameters for filtering patients.
     * @param searchFilters     The shared village/status/QR filter clause.
     * @return The total count of matching RelatedPersons.
     */
    private long getRelatedPersonTotalCount(PatientRequestDTO patientRequestDTO, String searchFilters) {
        long total = 0L;
        for (String queryUrl : buildSearchQueryUrls(patientRequestDTO, Constants.RELATED_PERSON_TOTAL_PARAMS,
                searchFilters)) {
            String countUrl = StringUtil.concatString(queryUrl, Constants.AND, Constants.TOTAL_COUNT_PARAM);
            // _summary=count returns the tally in Bundle.total with no entries, so nothing to page.
            Bundle bundle = getPatientListByUrl(countUrl, false);
            if (Objects.nonNull(bundle)) {
                total += bundle.getTotal();
            }
        }
        return total;
    }

    /**
     * GET Patient In FHIR based on searchText and status
     *
     * @param url               Server Url
     * @param patientRequestDTO request Details
     * @param bundle            Bundle Object
     */
    private void patientSearchWithFilter(String url, PatientRequestDTO patientRequestDTO, Bundle bundle,
            boolean fetchAllPages) {
        for (String queryUrl : buildPatientListSearchUrls(url, patientRequestDTO)) {
            getMergedBundle(getPatientListByUrl(queryUrl, fetchAllPages), bundle);
        }
    }

    /**
     * Expands {@code searchText} into the concrete Patient search URLs that
     * {@link #patientSearchWithFilter} and {@link #getPatientCount} share. Classification
     * (numeric / alphanumeric / name) is unchanged so list and count stay on the same filter set.
     * An empty list means the search text did not match any branch and no FHIR call should be made.
     */
    private List<String> buildPatientListSearchUrls(String url, PatientRequestDTO patientRequestDTO) {
        if (Objects.isNull(patientRequestDTO.getSearchText())) {
            return List.of(url);
        }
        String searchText = patientRequestDTO.getSearchText();
        List<String> urls = new ArrayList<>();
        if (CommonUtil.isAllNumeric(searchText)) {
            urls.add(StringUtil.concatString(url, String.format(Constants.PATIENT_PARAMS_NATIONAL_ID, searchText)));
            urls.add(StringUtil.concatString(url, String.format(Constants.PATIENT_PHONE_SEARCH_PARAM, searchText)));
        } else if (!CommonUtil.isValidSearchData(searchText, Constants.ALPHA_AND_NUMERIC)) {
            urls.add(StringUtil.concatString(url, String.format(Constants.PATIENT_PARAMS_NATIONAL_ID, searchText)));
        } else if (!CommonUtil.isValidSearchData(searchText, Constants.ALPHA_NUMERIC_WITH_SPACE)) {
            urls.add(StringUtil.concatString(url, String.format(Constants.PATIENT_PARAMS_NAME, searchText)));
            if (!searchText.trim().contains(Constants.EMPTY_SPACE)) {
                urls.add(StringUtil.concatString(url,
                        String.format(Constants.PATIENT_PARAMS_NATIONAL_ID, searchText)));
            }
        }
        return urls;
    }

    /**
     * Add Filter to patientList Query
     *
     * @param patientRequestDTO RequestDetails
     * @return Url to search
     */
    private String constructUrlWithFilter(PatientRequestDTO patientRequestDTO) {
        String url = Constants.EMPTY_STRING;
        PatientFilterRequestDTO filterRequestDTO = patientRequestDTO.getPatientFilter();
        if (Objects.nonNull(filterRequestDTO)) {
            if (Constants.NOT_ENROLLED.equals(filterRequestDTO.getPatientStatus())) {
                url = StringUtil.concatString(url, String.format(Constants.IDENTIFIER_NOT,
                        FhirIdentifierConstants.PATIENT_REGISTERED_SYSTEM_URL, Constants.STRING_TRUE));
            } else if (Constants.ENROLLED.equals(filterRequestDTO.getPatientStatus())) {
                url = StringUtil.concatString(url, String.format(Constants.PATIENT_IDENTIFIER,
                                FhirIdentifierConstants.PATIENT_REGISTERED_SYSTEM_URL), Constants.VERTICAL_BAR,
                        Constants.STRING_TRUE);
            }
            url = appendEnrollmentFilter(url, filterRequestDTO);
        }
        if (!Objects.isNull(patientRequestDTO.getFilter())) {
            PatientFilterDTO filterDTO = patientRequestDTO.getFilter();
            if (!Objects.isNull(filterDTO.getPatientStatus()) && !filterDTO.getPatientStatus().isEmpty()) {
                url = StringUtil.concatString(url, String.format(Constants.PATIENT_STATUS_FILTER_PARAM,
                        String.join(Constants.COMMA, filterDTO.getPatientStatus())));
            }
            if (!Objects.isNull(filterDTO.getVisitDate()) && !filterDTO.getVisitDate().isEmpty()) {
                String startDate;
                String endDate;
                if (Constants.ONE == filterDTO.getVisitDate().size()) {
                    startDate = fhirUtils.getFhirDateString(filterDTO.getVisitDate().getFirst());
                    endDate = fhirUtils.getFhirDateString(filterDTO.getVisitDate().getFirst());
                } else {
                    startDate = fhirUtils.getFhirDateString(Constants.TODAY);
                    endDate = fhirUtils.getFhirDateString(Constants.TOMORROW);
                }
                url = StringUtil.concatString(url,
                        String.format(Constants.PATIENT_VISIT_DATE_FILTER, startDate, endDate));
            }
        }
        url = appendHealthConditionFilter(url, filterRequestDTO);
        return appendEncounterTypeFilter(url);
    }

    /**
     * Appends health condition search parameters to the FHIR query URL.
     * <p>
     * Adds a {@code _has:Condition} filter per requested disease (diabetes, hypertension, or
     * both) using the custom {@code active-diagnosis} token SearchParameter
     * (`fhir-mapper/.../resources/fhir/searchparams/Condition_Active_Diagnosis_Search_Parameter.json`),
     * whose FHIRPath expression only emits the diagnosis identifier when that same Condition is
     * clinically active. A single clause is therefore self-contained and correct - unlike
     * combining separate {@code identifier}/{@code clinical-status} clauses, it doesn't rely on
     * two independent {@code _has} checks landing on the same Condition instance. For "both",
     * the two clauses are AND'd (FHIR's standard repeated-parameter semantics), each
     * independently requiring its own active Condition to exist - correct for an intersection
     * requirement since a patient can have separate Hypertension/Diabetes Conditions.
     * </p>
     *
     * @param url           Base FHIR search URL.
     * @param filterRequest Patient filter containing health condition criteria.
     * @return URL with the active-diagnosis clause(s) appended when applicable.
     */
    private String appendHealthConditionFilter(String url, PatientFilterRequestDTO filterRequest) {
        if (Objects.isNull(filterRequest) || Objects.isNull(filterRequest.getHealthCondition())) {
            return url;
        }
        return ActiveDiagnosisPatientSearch.appendHealthCondition(url, filterRequest.getHealthCondition());
    }

    /**
     * Restricts /patient/list to patients who have at least one Encounter tagged as a nurse
     * enrollment or a CHW NCD assessment. Encounter "type" here is an {@code identifier}
     * (system={@link FhirIdentifierConstants#ENCOUNTER_TYPE_SYSTEM_URL}), not
     * {@code Encounter.type}/{@code .class} - values {@code enrollment} and {@code NCD} are the
     * ones actually written by the registration and NCD assessment flows respectively.
     *
     * @param url Base FHIR search URL.
     * @return URL with the {@code _has:Encounter} identifier filter appended.
     */
    private String appendEncounterTypeFilter(String url) {
        return ActiveDiagnosisPatientSearch.appendEncounterTypeFilter(url);
    }

    /**
     * Appends enrollment date search parameters to the FHIR query URL.
     * <p>
     * Supports predefined ranges ({@code today}, {@code yesterday}, {@code week}, {@code month})
     * or a custom {@code startDate}/{@code endDate} map on the filter request.
     * When no registration date criteria is present, the URL is returned unchanged.
     * </p>
     *
     * @param url           Base FHIR search URL.
     * @param filterRequest Patient filter containing registration date criteria.
     * @return URL with {@code enrollment-at} ge/le parameters appended when applicable.
     */
    private String appendEnrollmentFilter(String url, PatientFilterRequestDTO filterRequest) {
        if (Objects.isNull(filterRequest)) {
            return url;
        }
        OffsetDateTime startDate;
        OffsetDateTime endDate;
        String registrationDate = filterRequest.getRegistrationDate();
        if (Objects.nonNull(registrationDate)) {
            OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
            switch (registrationDate.toLowerCase()) {
                case Constants.TODAY:
                    startDate = now.toLocalDate()
                            .atStartOfDay()
                            .atOffset(ZoneOffset.UTC);
                    endDate = startDate.plusDays(1).minusSeconds(1);
                    break;

                case Constants.YESTERDAY:
                    startDate = now.minusDays(1)
                            .toLocalDate()
                            .atStartOfDay()
                            .atOffset(ZoneOffset.UTC);
                    endDate = startDate.plusDays(1).minusSeconds(1);
                    break;

                case Constants.THIS_WEEK:
                    startDate = now.minusDays(7)
                            .toLocalDate()
                            .atStartOfDay()
                            .atOffset(ZoneOffset.UTC);
                    endDate = now;
                    break;

                case Constants.THIS_MONTH:
                    startDate = now.minusDays(30)
                            .toLocalDate()
                            .atStartOfDay()
                            .atOffset(ZoneOffset.UTC);
                    endDate = now;
                    break;

                default:
                    return url;
            }

        } else {
            Map<String, Date> customRegistrationDate =
                    filterRequest.getCustomRegistrationDate();
            if (Objects.isNull(customRegistrationDate)
                    || Objects.isNull(customRegistrationDate.get(Constants.START_DATE))
                    || Objects.isNull(customRegistrationDate.get(Constants.END_DATE))) {
                return url;
            }

            startDate = customRegistrationDate.get(Constants.START_DATE)
                    .toInstant()
                    .atOffset(ZoneOffset.UTC);
            endDate = customRegistrationDate.get(Constants.END_DATE)
                    .toInstant()
                    .atOffset(ZoneOffset.UTC);
        }

        url = StringUtil.concatString(url,
                Constants.PATIENT_ENROLLMENT_AT,
                "ge" + startDate.toLocalDate());
        url = StringUtil.concatString(url,
                Constants.PATIENT_ENROLLMENT_AT,
                "le" + endDate.toLocalDate());
        return url;
    }

    /**
     * Get Patient by URL params
     *
     * @param url url details
     * @return Bundle
     */
    /**
     * Runs a patient/member search.
     * <p>
     * {@code fetchAllPages} distinguishes the two kinds of caller. A caller rendering one page of
     * results already carries {@code _count}/{@code _getpagesoffset} for the page it wants, and must
     * fetch exactly that page. A caller that has to see every match - counting distinct ids, for
     * instance - passes true and gets the pages walked and unioned for it.
     * </p>
     * <p>
     * Scoped to the caller's district (UHIS-1885). Unscoped {@code getBatchRequest()}/
     * {@code getAllPages()} would hit HAPI's {@code _ALL} cross-partition tenant under partition mode.
     * </p>
     */
    private Bundle getPatientListByUrl(String url, boolean fetchAllPages) {
        return fetchAllPages
                ? restApiUtil.getAllPagesForCurrentUser(url)
                : restApiUtil.getBatchRequestForCurrentUser(url);
    }


    /**
     * Get Patient details
     *
     * @param requestDTO patient Details
     * @return PatientRequest Object
     */
    @Override
    public PatientDetailsDTO getPatientDetails(RequestDTO requestDTO) {
        PatientDetailsDTO patientDetailsDTO = new PatientDetailsDTO();
        Bundle bundle = getPatientDetailsByPatientId(requestDTO.getPatientId());
        HouseholdMemberDTO householdMemberDTO = householdService.getHouseholdMemberByPatientId(requestDTO.getPatientId());
        if (Objects.isNull(householdMemberDTO)) {
            throw new DataNotFoundException(1007);
        }
        if (Constants.ZERO == bundle.getTotal()) {
            populatePatientDetailsFromHouseholdOnly(patientDetailsDTO, householdMemberDTO);
        } else {
            populatePatientDetailsFromPatient(patientDetailsDTO, requestDTO, householdMemberDTO, bundle);
        }
        applyHouseholdContextToPatientDetails(patientDetailsDTO, householdMemberDTO);
        applyFullNameAsFirstName(patientDetailsDTO, householdMemberDTO);
        return patientDetailsDTO;
    }

    /**
     * Returns the patient's complete name in {@code firstName} and leaves {@code middleName} and
     * {@code lastName} empty (UHIS-3951, UHIS-4150).
     * <p>
     * The mobile patient edit form has one "Full Name" field bound to {@code firstName} and a hidden
     * {@code lastName} field. Both are prefilled from this response, so a split name showed only the
     * first part, and saving sent the old last name back and stored it again.
     * </p>
     * <p>
     * The full name comes from the member's RelatedPerson name text and its first, middle and last
     * name parts. When every word of the parts appears in the text, in the same order (ignoring case
     * and extra spaces), the text is returned: it is complete, and it also covers a name with no given
     * parts, whose parts were cut from the text and miss its middle words. Otherwise the parts joined
     * with a space are returned, because the text is incomplete or damaged (for example saved without
     * a space, or without the middle name). The patient name is the last fallback.
     * </p>
     *
     * @param patientDetailsDTO  patient details whose name fields are rewritten
     * @param householdMemberDTO household member mapped from the patient's RelatedPerson
     */
    private void applyFullNameAsFirstName(PatientDetailsDTO patientDetailsDTO,
            HouseholdMemberDTO householdMemberDTO) {
        String text = StringUtils.normalizeSpace(householdMemberDTO.getName());
        String nameParts = StringUtils.normalizeSpace(Stream.of(householdMemberDTO.getFirstName(),
                        householdMemberDTO.getMiddleName(), householdMemberDTO.getLastName())
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining(Constants.EMPTY_SPACE)));
        String fullName = StringUtils.isBlank(nameParts) || containsWordsInOrder(text, nameParts)
                ? text : nameParts;
        if (StringUtils.isBlank(fullName)) {
            fullName = StringUtils.normalizeSpace(patientDetailsDTO.getName());
        }
        patientDetailsDTO.setFirstName(StringUtils.defaultIfBlank(fullName, null));
        patientDetailsDTO.setMiddleName(null);
        patientDetailsDTO.setLastName(null);
    }

    /**
     * Checks whether every word of {@code words} appears in {@code text} as a whole word, in the same
     * order, ignoring case. Both values must already have single spaces between words.
     *
     * @param text  the name text to search
     * @param words the name parts joined with a space
     * @return true when all the words are found in order, false otherwise or when the text is blank
     */
    private boolean containsWordsInOrder(String text, String words) {
        if (StringUtils.isBlank(text)) {
            return false;
        }
        String[] textWords = text.split(Constants.EMPTY_SPACE);
        int index = 0;
        for (String word : words.split(Constants.EMPTY_SPACE)) {
            while (index < textWords.length && !Strings.CI.equals(textWords[index], word)) {
                index++;
            }
            if (index == textWords.length) {
                return false;
            }
            index++;
        }
        return true;
    }

    private void populatePatientDetailsFromHouseholdOnly(PatientDetailsDTO patientDetailsDTO,
            HouseholdMemberDTO householdMemberDTO) {
        patientDetailsDTO.setPatientId(householdMemberDTO.getPatientId());
        patientDetailsDTO.setName(householdMemberDTO.getName());
        patientDetailsDTO.setFirstName(householdMemberDTO.getFirstName());
        patientDetailsDTO.setMiddleName(householdMemberDTO.getMiddleName());
        patientDetailsDTO.setLastName(householdMemberDTO.getLastName());
        patientDetailsDTO.setBirthDate(householdMemberDTO.getDateOfBirth());
        patientDetailsDTO.setPhoneNumber(householdMemberDTO.getPhoneNumber());
        patientDetailsDTO.setGender(householdMemberDTO.getGender().toLowerCase());
        patientDetailsDTO.setMemberId(householdMemberDTO.getId());
        patientDetailsDTO.setVillageId(householdMemberDTO.getVillageId() != null
                ? String.valueOf(householdMemberDTO.getVillageId()) : null);
        patientDetailsDTO.setIsActive(householdMemberDTO.getIsActive());
    }

    private void populatePatientDetailsFromPatient(PatientDetailsDTO patientDetailsDTO, RequestDTO requestDTO,
            HouseholdMemberDTO householdMemberDTO, Bundle bundle) {
        PatientDTO patientDTO = new PatientDTO();
        Patient[] patientHolder = new Patient[1];
        bundle.getEntry().forEach(entry -> {
            Patient patient = (Patient) entry.getResource();
            patientHolder[0] = patient;
            Identifier identifier = patient.getIdentifier().stream()
                    .filter(value -> value.getSystem().equals(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL))
                    .findFirst().orElse(null);
            fhirMapper.toPatient(patient, patientDTO);
            if (Objects.nonNull(identifier) && Objects.nonNull(identifier.getValue())) {
                patientDetailsDTO.setPregnancyStatus(fhirAssessmentMapper.extractStatus(identifier.getValue(),
                        List.of(Constants.REFERRED, Constants.ON_TREATMENT, Constants.RECOVERED)));
            }
        });
        patientDetailsDTO.setPatientId(patientDTO.getPatientId());
        patientDetailsDTO.setName(patientDTO.getName());
        patientDetailsDTO.setFirstName(householdMemberDTO.getFirstName());
        patientDetailsDTO.setMiddleName(householdMemberDTO.getMiddleName());
        patientDetailsDTO.setLastName(householdMemberDTO.getLastName());
        patientDetailsDTO.setBirthDate(patientDTO.getBirthDate());
        patientDetailsDTO.setAge(patientDTO.getAge().intValue());
        patientDetailsDTO.setPhoneNumber(patientDTO.getPhoneNumber());
        patientDetailsDTO.setPhoneNumberCategory(patientDTO.getPhoneNumberCategory());
        patientDetailsDTO.setGender(patientDTO.getGender().toLowerCase());
        patientDetailsDTO.setId(patientDTO.getId());
        patientDetailsDTO.setPatientReference(patientDTO.getId());
        patientDetailsDTO.setMemberId(householdMemberDTO.getId());
        Boolean isPregnant = patientDTO.getIsPregnant();
        if (isPregnant == null) {
            isPregnant = householdMemberDTO.getIsPregnant();
        }
        patientDetailsDTO.setIsPregnant(isPregnant);
        patientDetailsDTO.setIdentityType(patientDTO.getIdentityType());
        patientDetailsDTO.setIdentityValue(patientDTO.getIdentityValue());
        patientDetailsDTO.setEnrollmentAt(patientDTO.getEnrollmentAt());
        patientDetailsDTO.setProgramId(patientDTO.getProgramId());
        patientDetailsDTO.setPatientStatus(patientDTO.getPatientStatus());
        patientDetailsDTO.setVillageId(householdMemberDTO.getVillageId() != null
                ? String.valueOf(householdMemberDTO.getVillageId()) : null);
        patientDetailsDTO.setSubVillageId(householdMemberDTO.getSubVillageId() != null
                ? String.valueOf(householdMemberDTO.getSubVillageId()) : null);
        patientDetailsDTO.setIsActive(householdMemberDTO.getIsActive());
        requestDTO.setPatientReference(patientDTO.getId());
        requestDTO.setType(null);
        patientDetailsDTO.setDiagnosis(getPatientDiagnosis(requestDTO, Boolean.TRUE, Boolean.FALSE));
        setPatientHealthHistoryAndConfirmDiagnosis(requestDTO, patientDetailsDTO);
        setNextMedicalReviewDate(patientDetailsDTO, householdMemberDTO.getId());
        setLastReviewDate(patientDetailsDTO, householdMemberDTO.getId());
        getTbPatientVitals(patientDetailsDTO);
        getHIVPatientVitals(patientDetailsDTO);
        setPatientBioMetrics(patientDetailsDTO, householdMemberDTO.getId());
        if (patientHolder[0] != null) {
            searchPersonDetailsConverter.setLastRefillDetails(patientDetailsDTO, patientHolder[0]);
        }
    }

    private void applyHouseholdContextToPatientDetails(PatientDetailsDTO patientDetailsDTO,
            HouseholdMemberDTO householdMemberDTO) {
        patientDetailsDTO.setVillage(householdMemberDTO.getSubVillage());
        patientDetailsDTO.setRelationship(householdMemberDTO.getRelationship());
        patientDetailsDTO.setMotherPatientId(householdMemberDTO.getMotherPatientId());
        patientDetailsDTO.setCreatedByRoleName(householdMemberDTO.getCreatedByRoleName());
        if (Objects.nonNull(householdMemberDTO.getHouseholdId())) {
            RequestDTO householdRequestDTO = new RequestDTO();
            householdRequestDTO.setId(householdMemberDTO.getHouseholdId());
            HouseholdDTO householdDTO =
                    householdService.getHouseholdList(householdRequestDTO).stream().findFirst().orElse(null);
            patientDetailsDTO.setHouseHoldId(householdMemberDTO.getHouseholdId());
            patientDetailsDTO.setHouseHoldNumber(Objects.nonNull(householdDTO) ? householdDTO.getHouseholdNo() : null);
        }
        if (patientDetailsDTO.getHouseHoldNumber() == null) {
            patientDetailsDTO.setHouseHoldNumber(householdMemberDTO.getHouseNumber());
        }
        patientDetailsDTO.setPregnancyDetails(getPatientPregnancyDetails(patientDetailsDTO.getId(),
                patientDetailsDTO.getMemberId(), patientDetailsDTO.getPatientId()));
        patientDetailsDTO.setIsEmtctFlow(shallShowEMTCT(patientDetailsDTO.getPregnancyDetails().getLastMenstrualPeriod(),
                patientDetailsDTO.getMemberId()));
    }

    /**
     * Retrieves patient conditions and populates health history and confirmed
     * diagnosis details in the patient details DTO.
     *
     * @param requestDTO request containing the patient reference
     * @param patientDetailsDTO target DTO to be populated
     */
    private void setPatientHealthHistoryAndConfirmDiagnosis(RequestDTO requestDTO,
            PatientDetailsDTO patientDetailsDTO) {
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(
                String.format(Constants.PATIENT_CONDITION_QUERY, requestDTO.getPatientReference()));

        List<String> confirmDiagnosis = new ArrayList<>();
        PatientHealthHistoryDTO patientHealthHistoryDTO = new PatientHealthHistoryDTO();

        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Condition.class::isInstance)
                .map(Condition.class::cast)
                .forEach(condition -> processCondition(condition, patientHealthHistoryDTO, confirmDiagnosis));

        ConfirmDiagnosisDTO diagnosisUpdateDTO = getConfirmDiagnosisFromDiagnosisUpdate(requestDTO.getPatientReference());
        Optional.ofNullable(diagnosisUpdateDTO.getDiagnosis()).stream().flatMap(List::stream)
                .filter(entry -> !Constants.OTHER_LOWER_CASE.equals(entry.get(Constants.VALUE)))
                .map(entry -> entry.get(Constants.NAME))
                .filter(StringUtils::isNotBlank)
                .forEach(confirmDiagnosis::add);

        patientDetailsDTO.setPatientHealthHistory(patientHealthHistoryDTO);
        patientDetailsDTO.setPatientConfirmDiagnosis(confirmDiagnosis);
        patientDetailsDTO.setConfirmDiagnosis(diagnosisUpdateDTO);
    }

    /**
     * Reads diagnoses confirmed via the confirm-diagnosis/update flow (NCD, Mental
     * Health, Maternal Health, HIV, Other Conditions - {@link FhirConstants#CONFIRM_DIAGNOSIS_TYPE_MAP}),
     * reusing the same name-resolution logic as {@link FhirAssessmentMapper#mapToDiagnosis} so
     * display names stay consistent with the confirm-diagnosis read endpoint. Each returned
     * entry keeps its raw category value (e.g. "dmType2", "prehypertension") alongside the
     * resolved name, letting callers match against the diagnosis master's own {@code value}
     * column instead of fragile display-text matching.
     *
     * @param patientReference patient FHIR id
     * @return confirmed diagnosis details for the patient
     */
    private ConfirmDiagnosisDTO getConfirmDiagnosisFromDiagnosisUpdate(String patientReference) {
        String identifiers = String.join(Constants.COMMA, FhirConstants.CONFIRM_DIAGNOSIS_TYPE_MAP.values());
        Bundle bundle = restApiUtil.getAllPagesForCurrentUser(String.format(
                Constants.CONDITION_QUERY_VERIFICATION_STATUS_WITH_IDENTIFIER, patientReference, identifiers));
        if (Objects.isNull(bundle) || bundle.getEntry().isEmpty()) {
            return new ConfirmDiagnosisDTO();
        }
        return fhirAssessmentMapper.mapToDiagnosis(bundle);
    }

    /**
     * Populates the next medical review date from the latest scheduled
     * medical-review {@link Appointment} for the member. The combined
     * medical-review create flow schedules this appointment via
     * {@code updateNCDAppointment}; this read path surfaces it back on the patient
     * details (the legacy {@code getPatientDetails} path previously did not).
     *
     * @param patientDetailsDTO target DTO to be populated
     * @param memberReference   the member (RelatedPerson) FHIR id
     */
    private void setNextMedicalReviewDate(PatientDetailsDTO patientDetailsDTO, String memberReference) {
        if (Objects.isNull(memberReference)) {
            return;
        }
        Bundle appointmentBundle = restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_PATIENT_APPOINTMENT,
                memberReference, FhirIdentifierConstants.APPOINTMENT_TYPE_SYSTEM_URL,
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE));
        if (Objects.nonNull(appointmentBundle) && !appointmentBundle.getEntry().isEmpty()) {
            Appointment appointment = (Appointment) appointmentBundle.getEntry().getFirst().getResource();
            patientDetailsDTO.setNextMedicalReviewDate(appointment.getStart());
        }
    }

    /**
     * Populates the last review date, and the latest symptomsLog.compliance/hasSymptoms values,
     * from the most recent NCD medical-review {@link Encounter} for the member. This Encounter is
     * the single one shared by every artifact (BP log, glucose log, lab test, prescription, finalize)
     * created during an NCD review visit (see {@code NcdMedicalReviewEncounterResolver}),
     * so its latest {@code period.start} represents the date of the last review
     * without the duplicate-Encounter inflation that {@code medicalreviewvisit}
     * has (see dashboard-count's {@code medicalReview} count, which switched to
     * {@code ncdmedicalreview} for the same reason).
     *
     * @param patientDetailsDTO target DTO to be populated
     * @param memberReference   the member (RelatedPerson) FHIR id
     */
    private void setLastReviewDate(PatientDetailsDTO patientDetailsDTO, String memberReference) {
        if (Objects.isNull(memberReference)) {
            return;
        }
        // Fetch enough ncdmedicalreview Encounters to pick the true latest by period.start.
        // Relying on _sort=-date&_count=1 alone can return an older visit when the index/sort
        // order disagrees with period.start (Tele Support then sticks on the first follow-up).
        String participantRef = StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                Constants.FORWARD_SLASH, memberReference);
        Bundle encounterBundle = restApiUtil.getBatchRequestForCurrentUser(String.format(
                Constants.GET_NCD_MEDICAL_REVIEW_ENCOUNTERS_BY_PARTICIPANTS,
                participantRef, FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL,
                Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE, Constants.NATIONAL_ID_LOOKUP_BATCH_SIZE));
        if (Objects.nonNull(encounterBundle) && !encounterBundle.getEntry().isEmpty()) {
            Encounter encounter = selectLatestNcdMedicalReviewEncounter(encounterBundle);
            if (Objects.isNull(encounter)) {
                return;
            }
            if (encounter.hasPeriod() && encounter.getPeriod().hasStart()) {
                patientDetailsDTO.setLastReviewDate(encounter.getPeriod().getStart());
            }
            extractNcdCompliance(encounter).ifPresent(patientDetailsDTO::setCompliance);
            extractNcdHasSymptoms(encounter).map(Boolean::parseBoolean).ifPresent(patientDetailsDTO::setHasSymptoms);
            extractNcdPatientStatus(encounter).ifPresent(patientDetailsDTO::setNcdStatus);
            patientDetailsDTO.setSymptoms(fetchNcdSymptoms(encounter.getIdPart()));
        }
    }

    /**
     * Fetches all NCD symptom Observations (Hypertension- and Diabetes-type alike, see
     * {@code SymptomConverter#createSymptomObservation}) recorded against the given
     * ncdmedicalreview Encounter and resolves them to one combined list of display text.
     *
     * @param encounterId the ncdmedicalreview Encounter FHIR id
     * @return the combined list of symptom display names for that visit
     */
    private List<String> fetchNcdSymptoms(String encounterId) {
        String url = StringUtil.concatString(Constants.OBSERVATION, Constants.QUESTION_MARK,
                String.format(Constants.IDENTIFIER_PARAM, StringUtil.concatString(
                        FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL, Constants.VERTICAL_BAR,
                        Constants.OBSERVATION_PATIENT_SYMPTOM, Constants.NCD_SYMPTOM)),
                Constants.AND, String.format(Constants.ENCOUNTER_PARAM,
                        StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH, encounterId)));
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(url);
        if (Objects.isNull(bundle) || bundle.getEntry().isEmpty()) {
            return new ArrayList<>();
        }
        bundle.getEntry().removeIf(entry ->
                Observation.ObservationStatus.CANCELLED.equals(((Observation) entry.getResource()).getStatus()));
        return bundle.getEntry().isEmpty() ? new ArrayList<>() : symptomConverter.getSymptomListByBundle(bundle, true);
    }

    /**
     * Processes a condition resource and updates either patient health history
     * or confirmed diagnosis information based on the condition identifier.
     *
     * @param condition FHIR condition resource
     * @param patientHealthHistoryDTO patient health history DTO
     * @param confirmDiagnosis collection of confirmed diagnoses
     */
    private void processCondition(Condition condition, PatientHealthHistoryDTO patientHealthHistoryDTO,
            List<String> confirmDiagnosis) {

        if (condition.getIdentifier() == null || condition.getIdentifier().isEmpty()) {
            return;
        }
        Identifier identifier = condition.getIdentifier().getFirst();
        if (identifier == null || StringUtils.isBlank(identifier.getSystem())) {
            return;
        }

        String system = identifier.getSystem();
        String value = identifier.getValue();

        if (FhirIdentifierConstants.PATIENT_HEALTH_HISTORY_SYSTEM_URL.equals(system)) {
            updateHealthHistory(condition, patientHealthHistoryDTO, value);
            return;
        }

        if (FhirIdentifierConstants.PATIENT_STATUS_DIAGNOSIS_SYSTEM_URL.equals(system)) {
            updateDiagnosis(condition, confirmDiagnosis, value);
        }
    }

    /**
     * Updates the patient health history DTO based on the supplied condition type
     * and clinical status.
     *
     * @param condition FHIR condition resource
     * @param healthHistoryDTO patient health history DTO to update
     * @param conditionType health history condition identifier
     */
    private void updateHealthHistory(Condition condition, PatientHealthHistoryDTO healthHistoryDTO,
            String conditionType) {

        String status = getConditionStatus(condition);

        if (status == null) {
            return;
        }

        switch (conditionType) {
            case MetaCodeConstants.HEART_ATTACK -> healthHistoryDTO.setHeartAttack(status);
            case MetaCodeConstants.KIDNEY_DISEASE -> healthHistoryDTO.setKidneyDisease(status);
            case MetaCodeConstants.STROKE -> healthHistoryDTO.setStroke(status);
            case MetaCodeConstants.COPD -> healthHistoryDTO.setCopd(status);
            default -> {
                // No action required
            }
        }
    }

    /**
     * Converts a condition's clinical status into a YES/NO value.
     *
     * @param condition FHIR condition resource
     * @return YES for active conditions, NO for inactive conditions,
     * otherwise null
     */
    private String getConditionStatus(Condition condition) {

        return switch (condition.getClinicalStatus().getText()) {
            case FhirConstants.ACTIVE -> FhirConstants.YES;
            case FhirConstants.INACTIVE -> FhirConstants.NO;
            default -> null;
        };
    }

    /**
     * Extracts confirmed diagnosis information from the supplied condition and
     * adds it to the diagnosis collection.
     *
     * @param condition FHIR condition resource
     * @param confirmDiagnosis collection of confirmed diagnoses
     * @param diagnosisType diagnosis identifier
     */
    private void updateDiagnosis(Condition condition, List<String> confirmDiagnosis, String diagnosisType) {
        if (!FhirConstants.ACTIVE.equals(condition.getClinicalStatus().getText())) {
            return;
        }
        switch (diagnosisType) {
            case Constants.HYPERTENSION, Constants.DIABETES ->{
                if (condition.hasSeverity()&& condition.getSeverity().getText()!=null) {
                    confirmDiagnosis.add(condition.getSeverity().getText());
                } else {
                    confirmDiagnosis.add(diagnosisType);
                }
            }
            default -> confirmDiagnosis.add(diagnosisType);
        }
    }

    /**
     * Determines whether the EMTCT (Elimination of Mother-To-Child Transmission) workflow
     * should be triggered based on the patient's last menstrual period and other criteria.
     *
     * @param lastMenstrualPeriod The date of the patient's last menstrual period. Must not be null to evaluate.
     * @param memberReference A unique reference identifier for the patient. Must not be null to evaluate.
     * @return A Boolean value indicating whether the EMTCT workflow should be shown. Returns Boolean.TRUE
     *         if the workflow should be triggered based on criteria; otherwise, returns Boolean.FALSE.
     */
    private Boolean shallShowEMTCT(Date lastMenstrualPeriod, String memberReference) {
        Boolean result = Boolean.FALSE;
        if (Objects.nonNull(lastMenstrualPeriod) && Objects.nonNull(memberReference)) {
            String lastMenstrualPeriodFhirFormat =
                    new SimpleDateFormat(Constants.FHIR_SEARCH_DATE_FORMAT).format(lastMenstrualPeriod);
            Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_LATEST_EMTCT_ENCOUNTER,
                    memberReference,
                    lastMenstrualPeriodFhirFormat));
            AtomicReference<Date> lastEmtctAssessedDate = new AtomicReference<>();
            AtomicReference<Date> nextEmtctVisitDate = new AtomicReference<>();
            AtomicReference<Boolean> isInconclusive = new AtomicReference<>(Boolean.FALSE);
            if (!bundle.getEntry().isEmpty()) {
                bundle.getEntry().forEach(entry -> {
                    if (ResourceType.Encounter.equals(entry.getResource().getResourceType())) {
                        Encounter encounter = (Encounter) entry.getResource();
                        lastEmtctAssessedDate.set(encounter.getPeriod().getStart());
                    } else if (ResourceType.ServiceRequest.equals(entry.getResource().getResourceType())) {
                        ServiceRequest serviceRequest = (ServiceRequest) entry.getResource();
                        nextEmtctVisitDate.set(serviceRequest.getOccurrenceDateTimeType().getValue());
                    } else if (ResourceType.Observation.equals(entry.getResource().getResourceType())) {
                        Observation observation = (Observation) entry.getResource();
                        if (Constants.HIV_SCREENING_DETAILS.equals(observation.getCode().getText())) {
                            observation.getComponent().forEach(component -> {
                                if (component.hasValue() && component.getValue() instanceof CodeableConcept value) {
                                    if (Constants.INCONCLUSIVE.equalsIgnoreCase(value.getText())) {
                                        isInconclusive.set(Boolean.TRUE);
                                    }
                                }
                            });
                        }
                    }
                });
            }
            int diffCurrNev = Objects.nonNull(nextEmtctVisitDate.get()) ?
                    DateUtil.getCalendarDiff(nextEmtctVisitDate.get(), new Date()) : Constants.MINUS_ONE;
            int diffLmpCurr = DateUtil.getCalendarDiff(lastMenstrualPeriod, new Date());
            int diffLmpLea = Objects.nonNull(lastEmtctAssessedDate.get()) ?
                    DateUtil.getCalendarDiff(lastMenstrualPeriod, lastEmtctAssessedDate.get()) : Constants.MINUS_ONE;
            if ((isInconclusive.get() && diffCurrNev >= 0) || (diffLmpCurr <= Constants.FIRST_TRIMESTER_END_DAYS && Objects.isNull(lastEmtctAssessedDate.get())) // Condition to show eMTCT in First Trimester Days
                    || (diffLmpCurr > Constants.FIRST_TRIMESTER_END_DAYS && diffLmpCurr <= Constants.SECOND_TRIMESTER_END_DAYS && diffLmpLea <= Constants.FIRST_TRIMESTER_END_DAYS) // Condition to show eMTCT in Second Trimester Days
                    || (diffLmpCurr > Constants.SECOND_TRIMESTER_END_DAYS && diffLmpLea <= Constants.SECOND_TRIMESTER_END_DAYS)) { // Condition to show eMTCT in Third Trimester Days
                result = Boolean.TRUE;
            }
        }
        return result;
    }

    /**
     * get PatientTB details
     *
     * @param patientDetailsDTO
     */
    private void getTbPatientVitals(PatientDetailsDTO patientDetailsDTO) {
        applyTbPatientVitals(patientDetailsDTO, getPatientVitalObservations(List.of(patientDetailsDTO.getMemberId())));
    }

    /**
     * Same as {@link #getTbPatientVitals(PatientDetailsDTO)}, but scoped to {@code districtCode} -
     * for callers whose own ambient user context has no resolvable district (e.g. the offline-sync
     * JOB_USER account), but who already resolved one from the write's own provenance.
     */
    private void getTbPatientVitals(PatientDetailsDTO patientDetailsDTO, String districtCode) {
        applyTbPatientVitals(patientDetailsDTO,
                getPatientVitalObservations(List.of(patientDetailsDTO.getMemberId()), districtCode));
    }

    private void applyTbPatientVitals(PatientDetailsDTO patientDetailsDTO, Bundle observationBundle) {
        observationBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(resource -> resource instanceof Observation)
                .map(resource -> (Observation) resource)
                .forEach(observation -> {
                    String observationCode = observation.getCode().getText();
                    switch (observationCode) {
                        case Constants.TB_IMR_STATUS:
                            patientDetailsDTO.setTbIMRCompleted(observation.getValueBooleanType().getValue());
                            break;
                        case Constants.TB_PRESUMPTIVE_NO:
                            patientDetailsDTO.setPresumptiveTbNo(observation.getValueStringType().getValue());
                            break;
                        default:
                            break;
                    }
                    if (Objects.nonNull(observation.getSubject())) {
                        patientDetailsDTO.setPatientReference(fhirUtils.getIdFromReference(observation.getSubject().getReference()));
                    }
                });
    }


    /**
     * get PatientHIV details
     *
     * @param patientDetailsDTO
     */
    private void getHIVPatientVitals(PatientDetailsDTO patientDetailsDTO) {
        Bundle observationBundle = getPatientVitalObservations(List.of(patientDetailsDTO.getMemberId()));
        observationBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(resource -> resource instanceof Observation)
                .map(resource -> (Observation) resource)
                .forEach(observation -> {
                    String observationCode = observation.getCode().getText();
                    switch (observationCode) {
                        case Constants.HIV_FLOW_TYPE:
                            patientDetailsDTO.setHivIMRCompleted(Boolean.TRUE);
                            break;
                        case Constants.ART_CODE:
                            patientDetailsDTO.setArtCode(observation.getValueStringType().getValue());
                            break;
                        case Constants.HIV_POPULATION_TYPE:
                            List<String> populationTypes = CommonUtil.getListOfStringValues(observation.getValueStringType().getValue());
                            List<String> texts = new ArrayList<>();
                            for (String populationType: populationTypes){
                                if (populationType.contains(Constants.UNDER_SCORE)) {
                                    String[] others = populationType.split(Constants.UNDER_SCORE);
                                    if (Constants.OTHER_LOWER_CASE.equals(others[0].strip()) &&  1 < others.length) {
                                        texts.add(StringUtil.concatString(Constants.OTHER, Constants.HIGHFIN, others[1].strip()));
                                    }
                                } else {
                                    texts.add(fhirUtils.getText(populationType));
                                }
                            }
                            patientDetailsDTO.setPopulationTypes(texts);
                            break;
                        case Constants.EMTCT_HIV_ENTRY_POINT:
                            patientDetailsDTO.setEntryPoint(getObservationComponent(observation, Constants.ENTRY_POINT));
                            patientDetailsDTO.setOtherEntryPoint(getObservationComponent(observation, Constants.OTHER_ENTRY_POINT));
                            break;
                        case Constants.ANC_REG_NUMBER:
                            patientDetailsDTO.setAncRegNumber(observation.getValueIntegerType().getValue());
                            break;
                        case Constants.EMTCT_ENROLL_DATE:
                            patientDetailsDTO.setEmtctEnrollDate(observation.getValueDateTimeType().getValue());
                            break;
                        case Constants.IS_HIV_TESTED_POSITIVE:
                            patientDetailsDTO.setHivTestedPositive(Boolean.TRUE.equals(observation.getValueBooleanType().getValue()));
                            break;
                        case Constants.MARITAL_STATUS:
                            patientDetailsDTO.setMaritalStatus(fhirUtils.getText(observation.getValueStringType().getValue()));
                            break;
                        case Constants.PREGNANCY_BREAST_FEED_STATUS:
                            patientDetailsDTO.setPregnancyBreastFeedStatus(fhirUtils.getText(observation.getValueStringType().getValue()));
                            break;
                        case Constants.BMI:
                            patientDetailsDTO.setBmi(observation.getValueQuantity().getValue().doubleValue());
                            break;
                        default:
                            break;
                    }
                    if (Objects.nonNull(observation.getSubject())) {
                        patientDetailsDTO.setPatientReference(fhirUtils.getIdFromReference(observation.getSubject().getReference()));
                    }
                });
    }

    private void setPatientBioMetrics(PatientDetailsDTO patientDetailsDTO, String memberId) {
        // Height and weight: identifier=PatientVitals, status=preliminary
        Bundle heightWeightBundle = fhirAssessmentMapper.getPatientBasicDetails(memberId,
                List.of(Constants.HEIGHT, Constants.WEIGHT));
        // Regular smoker: identifier=regularSmoker, status=final
        String smokerUrl = String.format(Constants.PATIENT_BASIC_DETAILS_FINAL_PARAMS,
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL, Constants.OBSERVATION_REGULAR_SMOKER,
                MetaCodeConstants.REGULAR_SMOKER_KEY,
                StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, memberId));
        Bundle smokerBundle = restApiUtil.getBatchRequestForCurrentUser(smokerUrl);
        SearchPersonDetailsDTO tempDTO = new SearchPersonDetailsDTO();
        heightWeightBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Observation.class::isInstance)
                .map(r -> (Observation) r)
                .forEach(obs -> spiceConverter.setObservationDetails(obs, tempDTO));
        smokerBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Observation.class::isInstance)
                .map(r -> (Observation) r)
                .forEach(obs -> spiceConverter.setObservationDetails(obs, tempDTO));
        BioMetricsDTO bioMetricsDTO = new BioMetricsDTO();
        spiceConverter.setHeightDetails(tempDTO.getHeightObservation(), bioMetricsDTO);
        spiceConverter.setWeightDetails(tempDTO.getWeightObservation(), bioMetricsDTO);
        spiceConverter.setRegularSmokerDetails(tempDTO.getRegularSmokerObservation(), bioMetricsDTO);
        patientDetailsDTO.setHeight(bioMetricsDTO.getHeight());
        patientDetailsDTO.setWeight(bioMetricsDTO.getWeight());
        patientDetailsDTO.setIsRegularSmoker(bioMetricsDTO.getIsRegularSmoker());
    }

    @Override
    public void updatePatientTbVitals(String memberId, ProvenanceDTO provenanceDTO, Bundle bundle, String patientReference) {
        fhirAssessmentMapper.updateVitalObservationsStatus(List.of(Constants.TB_IMR_STATUS, Constants.TB_PRESUMPTIVE_NO), bundle,
                memberId, provenanceDTO);
        setTbConfirmPatient(bundle, Constants.NO, patientReference, provenanceDTO);
        String investigationUrl = String.format(Constants.TB_INVESTIGATION_LIST,
                FhirIdentifierConstants.LAB_TEST_ID_URL, tbConfirmationLabTestId,
                StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, patientReference),
                String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS)));
        Bundle investigatedBundle = restApiUtil.getAllPages(investigationUrl,
                fhirBundlePoster.resolveDistrictCode(provenanceDTO.getOrganizationId()));
        investigatedBundle.getEntry().forEach(resource -> {
            if (resource.getResource() instanceof DiagnosticReport diagnosticReport) {
                if (DiagnosticReport.DiagnosticReportStatus.REGISTERED.equals(diagnosticReport.getStatus())) {
                    diagnosticReport.setStatus(DiagnosticReport.DiagnosticReportStatus.CANCELLED);
                }
                boolean identifierExists = diagnosticReport.getIdentifier().stream()
                        .anyMatch(identifier -> FhirIdentifierConstants.TB_RECOVERED_INVESTIGATION_URL
                                .equals(identifier.getSystem()));
                if (!identifierExists) {
                    diagnosticReport.addIdentifier().setSystem(FhirIdentifierConstants.TB_RECOVERED_INVESTIGATION_URL)
                            .setValue(Constants.RECOVERED);
                }
                fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_DIAGNOSTIC_REPORT,
                                Constants.FORWARD_SLASH, diagnosticReport.getIdPart()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, diagnosticReport.getIdPart()),
                        Bundle.HTTPVerb.PUT, diagnosticReport, bundle, provenanceDTO);
                fhirBundlePoster.post(bundle);
            }
        });
    }

    @Override
    public void updatePatientTbStatus(FollowUpDTO followUpDTO) {
        PatientDetailsDTO patientDetailsDTO = new PatientDetailsDTO();
        Bundle bundle = new Bundle().setType(BundleType.TRANSACTION);
        patientDetailsDTO.setMemberId(followUpDTO.getMemberId());
        getTbPatientVitals(patientDetailsDTO,
                fhirBundlePoster.resolveDistrictCode(followUpDTO.getProvenance().getOrganizationId()));
        if (patientDetailsDTO.isTbIMRCompleted()) {
            updatePatientTbVitals(followUpDTO.getMemberId(), followUpDTO.getProvenance(), bundle, patientDetailsDTO.getPatientReference());
            fhirBundlePoster.post(bundle);
        }
    }

    /**
     * get PatientPregnancyDetails
     *
     * @param id patient Id
     * @return PregnancyDetailsDTO
     */
    public PregnancyDetailsDTO getPatientPregnancyDetails(String id, String memberId, String patientId) {
        PregnancyDetailsDTO pregnancyDetailsDTO = new PregnancyDetailsDTO();
        if (Boolean.TRUE.equals(isSmartAnc) && Objects.nonNull(patientId)) {
            try {
                Map<String, Object> results = cqlApiInterface.getAncResultByPatientId(patientId,
                        CommonUtil.getAuthToken(), CommonUtil.getClient()).getBody();
                pregnancyDetailsDTO.setSmartAncContactDetails(Objects.isNull(results) || results.isEmpty()
                        ? null : new ObjectMapper().writeValueAsString(results));
            } catch (JacksonException _) {
                throw new ServicesException(1005);
            }
        }
        Map<String, PregnancyInfo> pregnancyInfo = getPrimaryPregnancyInfoFromPatientVitals(List.of(memberId));
        PregnancyInfo primary = pregnancyInfo.get(memberId);
        if (primary != null) {
            pregnancyDetailsDTO.setLastMenstrualPeriod(primary.getLastMenstrualPeriod());
            pregnancyDetailsDTO.setEstimatedDeliveryDate(primary.getEstimatedDeliveryDate());
            pregnancyDetailsDTO.setGestationalAge(String.valueOf(primary.getGestationalAge()));
            pregnancyDetailsDTO.setAncVisitMedicalReview(primary.getAncMedicalReviewVisitNo());
            pregnancyDetailsDTO.setPncVisitMedicalReview(primary.getPncMotherMedicalReviewVisitNo());
            pregnancyDetailsDTO.setDateOfDelivery(primary.getDateOfDelivery());
            pregnancyDetailsDTO.setPncCreatedDate(primary.getPncCreatedDate());
            pregnancyDetailsDTO.setNoOfNeonates(primary.getNoOfNeonates());
            pregnancyDetailsDTO.setNeonatePatientId(primary.getNeonatePatientId());
            pregnancyDetailsDTO.setNeonatalOutcomes(primary.getNeonateOutcome());
            pregnancyDetailsDTO.setAncVisitNumber(primary.getAncVisitNo());
        }
        return pregnancyDetailsDTO;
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
     * {@inheritDoc}
     */
    @Override
    public Boolean validateIdentifier(String identifierSystem, String identifierValue) {
        if (Objects.isNull(identifierSystem) || identifierSystem.trim().isEmpty()
                || Objects.isNull(identifierValue) || identifierValue.trim().isEmpty()) {
            return Boolean.FALSE;
        }
        // Intentionally cross-district (UHIS-2180 follow-up): this identifier-uniqueness check
        // must see matches registered in ANY district, so this stays on the unscoped (_ALL) read.
        Bundle bundle = restApiUtil.getBatchRequest(String.format(Constants.GET_PATIENT_BY_IDENTIFIER_COUNT_ONE,
            StringUtil.concatString(FhirIdentifierConstants.BASE_URL, identifierSystem), identifierValue));
        return Objects.nonNull(bundle) && Objects.nonNull(bundle.getTotal()) && bundle.getTotal() > 0;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PatientDetailsDTO validateDuplicateNudge(BioDataDTO bioData, String memberId) {
        if (Objects.isNull(bioData)) {
            throw new DataNotAcceptableException(1018);
        }
        String nationalId = StringUtils.trimToEmpty(bioData.getIdentityValue());
        if (StringUtils.isBlank(nationalId)) {
            return null;
        }
        String currentMemberId = StringUtils.trimToEmpty(memberId);
        // UHIS-3529: duplicate check is limited to the caller's district (no cross-partition _ALL search).
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(
                Constants.GET_RELATED_PERSON_BY_IDENTIFIER_COUNT,
                FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID, nationalId));
        if (Objects.isNull(bundle) || bundle.getEntry().isEmpty()) {
            return null;
        }
        List<RelatedPerson> duplicates = bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Objects::nonNull)
                .filter(resource -> ResourceType.RelatedPerson.equals(resource.getResourceType()))
                .map(RelatedPerson.class::cast)
                .filter(relatedPerson -> isNationalIdDuplicate(relatedPerson, nationalId, currentMemberId))
                .toList();
        // Several referred (not enrolled) members can share a national ID, alongside at most one
        // enrolled one: the enrolled member wins, otherwise the first referred member is returned.
        return duplicates.stream()
                .filter(relatedPerson -> !isNonRegisteredRelatedPerson(relatedPerson))
                .findFirst()
                .or(() -> duplicates.stream().findFirst())
                .map(relatedPerson -> searchPersonDetailsConverter.convertToPatientDetails(
                        relatedPerson,
                        new PatientDetailsDTO()))
                .orElse(null);
    }

    /**
     * Checks if the related person is a duplicate of the member being registered: it is active,
     * it is not the member itself, and it carries the same national ID.
     *
     * @param relatedPerson related person found by the national ID search
     * @param nationalId national id being registered
     * @param currentMemberId id of the member being registered, empty when it is a new member
     * @return true if the related person is a different member with the same national ID
     */
    private boolean isNationalIdDuplicate(RelatedPerson relatedPerson, String nationalId, String currentMemberId) {
        if (!relatedPerson.getActive()) {
            return false;
        }
        if (StringUtils.isNotBlank(currentMemberId)
                && Objects.equals(relatedPerson.getIdElement().getIdPart(), currentMemberId)) {
            return false;
        }
        return relatedPerson.getIdentifier().stream()
                .filter(identifier -> Objects.nonNull(identifier.getSystem()) && Objects.nonNull(identifier.getValue()))
                .anyMatch(identifier -> isNationalIdSystem(identifier.getSystem())
                        && Objects.equals(StringUtils.trim(identifier.getValue()), nationalId));
    }

    /**
     * Checks if the system is a national id system.
     *
     * @param system system
     * @return true if the system is a national id system, otherwise false
     */
    private boolean isNationalIdSystem(String system) {
        return Objects.equals(system, FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID);
    }

    /**
     * Checks whether the related person is a referred member that has not been enrolled yet.
     * If {@code patient-registered} identifier is absent, treat as not registered (same as value false).
     * Value {@code true} is set on enrollment and marks an enrolled member.
     */
    private boolean isNonRegisteredRelatedPerson(RelatedPerson relatedPerson) {
        Optional<String> registeredValue = relatedPerson.getIdentifier().stream()
                .filter(identifier -> Objects.nonNull(identifier.getSystem()) && isPatientRegisteredSystem(identifier.getSystem()))
                .map(Identifier::getValue)
                .filter(Objects::nonNull)
                .findFirst();
        if (registeredValue.isEmpty()) {
            return true;
        }
        return !Strings.CI.equals(StringUtils.trimToEmpty(registeredValue.get()), Constants.STRING_TRUE);
    }

    /**
     * Checks if the system is a patient registered system.
     *
     * @param system system
     * @return true if the system is a patient registered system, otherwise false
     */
    private boolean isPatientRegisteredSystem(String system) {
        return Objects.equals(system, FhirIdentifierConstants.PATIENT_REGISTERED_SYSTEM_URL)
                || Objects.equals(system, Constants.SP_PATIENT_REGISTERED)
                || Strings.CS.endsWith(system, StringUtil.concatString(Constants.FORWARD_SLASH, Constants.SP_PATIENT_REGISTERED));
    }

    /**
     * Get Patient details by Identifier patientId
     *
     * @param id patientId value
     * @return Bundle Object
     */
    public Bundle getPatientDetailsByPatientReference(String id, Boolean showActive) {
        // District-scoped to the acting user's own ambient district: every caller looks up a
        // specific patient within its own request flow, not a cross-user search.
        if (Boolean.TRUE.equals(showActive)) {
            return restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_PATIENT_BY_PATIENT_REFERENCE, id).concat(Constants.PATIENT_ACTIVE_STATUS));
        }
        return restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_PATIENT_BY_PATIENT_REFERENCE, id));
    }

    /**
     * Get Related Person details by member id
     *
     * @param id member Id value
     * @return {@link RelatedPerson} Object
     */
    public RelatedPerson getRelatedPersonByMemberId(String id) {
        return householdService.getRelatedPersonById(id);
    }

    /**
     * {@inheritDoc}
     */
    public PatientDTO getPatientOrRelatedPersonById(RequestDTO requestData) {
        PatientDTO patientDTO = new PatientDTO();
        Bundle bundle = getPatientDetailsByPatientReference(requestData.getPatientId(), Boolean.FALSE);
        if (Objects.nonNull(bundle) && !bundle.getEntry().isEmpty()) {
            Patient patient = (Patient) bundle.getEntry().getFirst().getResource();
            patientDTO = fhirMapper.toPatient(patient, patientDTO);
        } else {
            // Handling Non-Patient Records Using Related Person Details.
            patientDTO = fhirMapper.relatedPersonToPatient(
                    getRelatedPersonByMemberId(requestData.getPatientId()), patientDTO);
            patientDTO.setMemberReference(patientDTO.getId());
            patientDTO.setId(null);
        }
        if (Objects.nonNull(patientDTO.getVillageId())) {
            VillageDTO villageDTO = adminServiceApiInterface.getVillageDetailsByVillageId(CommonUtil.getAuthToken(),
                    CommonUtil.getClient(), new SearchRequestDTO(Long.valueOf(patientDTO.getVillageId())));
            patientDTO.setChiefdomId(String.valueOf(villageDTO.getChiefdomId()));
        }
        Bundle vitalResponsBundle = fhirAssessmentMapper.getPatientBasicDetails(patientDTO.getMemberReference(),
                List.of(Constants.HEIGHT, Constants.WEIGHT, Constants.BMI));
        spiceConverter.addBundleEntries(vitalResponsBundle, bundle);
        BioMetricsDTO bioMetricsDTO = new BioMetricsDTO();
        SearchPersonDetailsDTO searchPersonDetailsDTO;
        if (Objects.nonNull(bundle) && !bundle.getEntry().isEmpty()) {
            searchPersonDetailsDTO = processSearchPatientDetails(bundle);
            spiceConverter.setBmiDetails(searchPersonDetailsDTO.getBmiObservation(), bioMetricsDTO);
            spiceConverter.setHeightDetails(searchPersonDetailsDTO.getHeightObservation(), bioMetricsDTO);
            spiceConverter.setWeightDetails(searchPersonDetailsDTO.getWeightObservation(), bioMetricsDTO);
        }
        patientDTO.setWeight(bioMetricsDTO.getWeight());
        patientDTO.setBmi(bioMetricsDTO.getBmi());
        patientDTO.setHeight(bioMetricsDTO.getHeight());
        return patientDTO;
    }

    /**
     * search Patient
     *
     * @param patientRequestDTO patientRequestDTO
     * @return List<PatientDTO>
     */
    public Map<String, Object> searchPatient(PatientRequestDTO patientRequestDTO) {
        // Village scope + status + QR are ANDed together and shared by both the page and count queries.
        String searchFilters = buildSearchFilters(patientRequestDTO);

        Bundle groupValue = new Bundle();
        String listUrl = String.format(Constants.RELATED_PERSON_LIST_PARAMS, patientRequestDTO.getLimit(),
                patientRequestDTO.getSkip());
        for (String queryUrl : buildSearchQueryUrls(patientRequestDTO, listUrl, searchFilters)) {
            getMergedBundle(getPatientListByUrl(queryUrl, false), groupValue);
        }

        List<PatientDTO> filteredPatient = deduplicate(mapRelatedPersonSearchResults(groupValue));

        Map<String, Object> responseMap = new HashMap<>();
        responseMap.put(Constants.TOTAL_COUNT, getRelatedPersonTotalCount(patientRequestDTO, searchFilters));
        responseMap.put(Constants.PATIENT_LIST, filteredPatient);
        responseMap.put(Constants.REFERENCE_PATIENT_ID,
                filteredPatient.isEmpty() ? null : filteredPatient.getLast().getMemberId());
        return responseMap;
    }

    /**
     * Builds the shared filter clause (village scope + enrollment status + QR code) that is ANDed
     * onto both the paged search and the count query. QR is treated as a normal composable filter
     * rather than a mutually exclusive search mode.
     *
     * @param patientRequestDTO the search request
     * @return the concatenated FHIR filter clause (may be empty)
     */
    private String buildSearchFilters(PatientRequestDTO patientRequestDTO) {
        return StringUtil.concatString(
                buildVillageFilter(patientRequestDTO.getVillageIds()),
                buildStatusFilter(patientRequestDTO.getStatus()),
                buildQrFilter(patientRequestDTO.getSearchQRValue()),
                buildMedicineDispenseFilter(patientRequestDTO.getMedicineDispense()));
    }

    /**
     * When {@code medicineDispense} is {@code true}, restricts the results to members who have an
     * active prescription. This is an NCD-only filter: NCD prescriptions set
     * {@code MedicationRequest.requester} to the member's {@code RelatedPerson}, so the members can
     * be matched with a plain root-level reverse-chain ({@code _has}) - no chained {@code _has}
     * (which HAPI does not support) is needed.
     *
     * @param medicineDispense the medicine-prescribed flag from the request
     * @return the FHIR filter clause, or empty when the flag is not set/false
     */
    private String buildMedicineDispenseFilter(Boolean medicineDispense) {
        return Boolean.TRUE.equals(medicineDispense)
                ? Constants.HAS_ACTIVE_MEDICATION_REQUEST
                : Constants.EMPTY_STRING;
    }

    private String buildVillageFilter(List<String> villageIds) {
        if (Objects.isNull(villageIds) || villageIds.isEmpty()) {
            return Constants.EMPTY_STRING;
        }
        List<String> villageIdentifiers = villageIds.stream()
                .map(village -> StringUtil.concatString(FhirIdentifierConstants.UNION_SYSTEM_URL,
                        Constants.VERTICAL_BAR, String.valueOf(village)))
                .toList();
        return String.format(Constants.IDENTIFIER_QUERY, String.join(Constants.COMMA, villageIdentifiers));
    }

    /**
     * Maps the requested enrollment status onto the RelatedPerson's mirrored {@code patient-status}
     * identifier:
     * <ul>
     *     <li>{@code ENROLLED} - members whose status is ENROLLED.</li>
     *     <li>{@code NOT_ENROLLED} - members whose status is not ENROLLED (also matches members with
     *     no status / no Patient resource, via the token {@code :not} modifier).</li>
     *     <li>{@code null}/blank - no status filter; a plain RelatedPerson search regardless of
     *     whether a Patient resource exists.</li>
     * </ul>
     *
     * @param status the requested status filter
     * @return the FHIR filter clause for the status
     */
    private String buildStatusFilter(String status) {
        if (Constants.ENROLLED.equalsIgnoreCase(status)) {
            return String.format(Constants.IDENTIFIER_QUERY, StringUtil.concatString(
                    FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL, Constants.VERTICAL_BAR, Constants.ENROLLED));
        }
        if (Constants.NOT_ENROLLED.equalsIgnoreCase(status)) {
            return String.format(Constants.IDENTIFIER_NOT,
                    FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL, Constants.ENROLLED);
        }
        return Constants.EMPTY_STRING;
    }

    private String buildQrFilter(String searchQRValue) {
        if (StringUtils.isBlank(searchQRValue)) {
            return Constants.EMPTY_STRING;
        }
        return String.format(Constants.IDENTIFIER_QUERY, StringUtil.concatString(
                FhirIdentifierConstants.PATIENT_QR_CODE_SYSTEM_URL, Constants.VERTICAL_BAR, searchQRValue));
    }

    /**
     * Expands the free-text search into the concrete FHIR query URLs, appending the shared filter
     * clause. When no search text is supplied a single query is returned so village/status/QR-only
     * searches work. The classification (numeric, alphanumeric, name) mirrors the previous behaviour
     * to keep results consistent for existing clients.
     *
     * @param patientRequestDTO the search request
     * @param baseUrl           the RelatedPerson base URL (list or count)
     * @param searchFilters     the shared village/status/QR filter clause
     * @return the list of fully-built query URLs to execute
     */
    private List<String> buildSearchQueryUrls(PatientRequestDTO patientRequestDTO, String baseUrl,
            String searchFilters) {
        List<String> urls = new ArrayList<>();
        String searchText = patientRequestDTO.getSearchText();
        if (StringUtils.isBlank(searchText)) {
            // No free text: run a query when a QR value is present, or when a standalone filter such
            // as medicineDispense is applied, so those filters can list all matching members in
            // scope. A text-less, QR-less, filter-less request still returns no results.
            if (StringUtils.isNotBlank(patientRequestDTO.getSearchQRValue())
                    || Boolean.TRUE.equals(patientRequestDTO.getMedicineDispense())) {
                urls.add(StringUtil.concatString(baseUrl, searchFilters));
            }
        } else if (CommonUtil.isAllNumeric(searchText)) {
            urls.add(StringUtil.concatString(baseUrl,
                    String.format(Constants.PATIENT_PARAMS_NATIONAL_ID, searchText), searchFilters));
            urls.add(StringUtil.concatString(baseUrl,
                    String.format(Constants.PATIENT_PARAMS_TELECOM, searchText), searchFilters));
        } else if (!CommonUtil.isValidSearchData(searchText, Constants.ALPHA_AND_NUMERIC)) {
            urls.add(StringUtil.concatString(baseUrl,
                    String.format(Constants.PATIENT_PARAMS_NATIONAL_ID, searchText), searchFilters));
        } else if (!CommonUtil.isValidSearchData(searchText, Constants.ALPHA_NUMERIC_WITH_SPACE)) {
            urls.add(StringUtil.concatString(baseUrl,
                    String.format(Constants.PATIENT_PARAMS_NAME, searchText), searchFilters));
            if (!searchText.trim().contains(Constants.EMPTY_SPACE)) {
                urls.add(StringUtil.concatString(baseUrl,
                        String.format(Constants.PATIENT_PARAMS_NATIONAL_ID, searchText), searchFilters));
            }
        }
        return urls;
    }

    private List<PatientDTO> deduplicate(List<PatientDTO> patients) {
        List<PatientDTO> distinct = new ArrayList<>();
        patients.forEach(patient -> {
            if (!distinct.contains(patient)) {
                distinct.add(patient);
            }
        });
        return distinct;
    }

    private List<PatientDTO> mapRelatedPersonSearchResults(Bundle bundle) {
        List<PatientDTO> patients = new ArrayList<>();
        if (Objects.isNull(bundle) || Objects.isNull(bundle.getEntry())) {
            return patients;
        }
        bundle.getEntry().forEach(entry -> {
            if (entry.getResource() instanceof RelatedPerson relatedPerson) {
                PatientDTO patientDTO = new PatientDTO();
                fhirMapper.relatedPersonToPatient(relatedPerson, patientDTO);
                patients.add(patientDTO);
            }
        });
        return patients;
    }

    /**
     * Merge a bundle
     *
     * @param bundleValue  bundle
     * @param mergedBundle bundle
     */
    public void getMergedBundle(Bundle bundleValue, Bundle mergedBundle) {
        bundleValue.getEntry().forEach(mergedBundle::addEntry);
    }

    /**
     * Get Patient pregnancy status by Patient FHIR id
     *
     * @param requestDTO Request DTO
     * @return String
     */
    public String getPregnancyStatus(RequestDTO requestDTO) {
        HouseholdMemberDTO householdMember = householdService.getHouseholdMemberById(requestDTO.getMemberId());
        String pregnancyStatus = (Objects.nonNull(requestDTO.getEncounterType()) &&
                requestDTO.getEncounterType().equals(Constants.PREGNANCY_ANC_MEDICAL_REVIEW)) ? Constants.PREGNANCY : null;
        if (Objects.isNull(householdMember)) {
            Logger.logWarn(StringUtil.concatString(
                    "Household member not found; unable to determine pregnancy status for encounterId=",
                    String.valueOf(requestDTO.getEncounterId()), ", encounterType=",
                    String.valueOf(requestDTO.getEncounterType()), ", memberId=",
                    String.valueOf(requestDTO.getMemberId())));
        } else if (Constants.FEMALE.equalsIgnoreCase(householdMember.getGender())) {
            Map<String, PregnancyInfo> pregnancyInfoMap = getPrimaryPregnancyInfoFromPatientVitals(
                    List.of(requestDTO.getMemberId()));
            PregnancyInfo pregnancyInfo = pregnancyInfoMap.get(requestDTO.getMemberId());
            Date pncDeliveryDate = Objects.nonNull(pregnancyInfo.getDateOfDelivery()) ? pregnancyInfo.getDateOfDelivery() :
                    pregnancyInfo.getPncCreatedDate();
            long weeks = DateUtil.daysSincePastInWeeks(pncDeliveryDate);
            if (!Objects.isNull(pncDeliveryDate) && weeks < Constants.SEVEN) {
                pregnancyStatus = Constants.POSTPARTUM;
            } else if (!Objects.isNull(pncDeliveryDate) && DateUtil.daysSincePastInMonths(pncDeliveryDate) < Constants.SIXTEEN) {
                pregnancyStatus = Constants.LACTATING;
            }
        }
        return Objects.nonNull(pregnancyStatus) ? Constants.PATIENT_STATUS_DISPLAY_NAMES.get(pregnancyStatus.toLowerCase()) : pregnancyStatus;
    }

    /**
     * Get Summary patient status Details
     *
     * @param patient      patient Object
     * @param showStatus   Map of status to show
     * @return patient status list
     */
    public List<Map<String, String>> getSummaryStatus(Patient patient, Map<String, Boolean> showStatus) {
        List<Map<String, String>> statusList = new ArrayList<>();
        String onTreatmentDisplayName = Constants.PATIENT_STATUS_DISPLAY_NAMES.get(Constants.ON_TREATMENT.toLowerCase());
        String recoveredDisplayName = Constants.PATIENT_STATUS_DISPLAY_NAMES.get(Constants.RECOVERED.toLowerCase());
        String pregnancyStatus = Boolean.TRUE.equals(showStatus.get(Constants.SHOW_PREGNANCY)) ? Constants.PREGNANCY : null;
        PatientDTO patientDTO = new PatientDTO();
        fhirMapper.toPatient(patient, patientDTO);
        if (Constants.FEMALE.equalsIgnoreCase(patientDTO.getGender())) {
            Map<String, PregnancyInfo> pregnancyInfoMap = getPrimaryPregnancyInfoFromPatientVitals(
                    List.of(patientDTO.getMemberReference()));
            PregnancyInfo pregnancyInfo = pregnancyInfoMap.get(patientDTO.getMemberReference());
            Date pncDeliveryDate = Objects.nonNull(pregnancyInfo.getDateOfDelivery()) ? pregnancyInfo.getDateOfDelivery() :
                    pregnancyInfo.getPncCreatedDate();
            if (Boolean.TRUE.equals(patientDTO.getIsPregnant())) {
                if (Objects.isNull(pncDeliveryDate)) {
                    pregnancyStatus = Constants.PREGNANCY;
                }
            } else {
                long weeks = DateUtil.daysSincePastInWeeks(pncDeliveryDate);
                if (!Objects.isNull(pncDeliveryDate) && weeks < Constants.SEVEN) {
                    pregnancyStatus = Constants.POSTPARTUM;
                } else if (!Objects.isNull(pncDeliveryDate) && DateUtil.daysSincePastInMonths(pncDeliveryDate) < Constants.SIXTEEN) {
                    pregnancyStatus = Constants.LACTATING;
                }
            }
        }
        pregnancyStatus = !Objects.isNull(pregnancyStatus) ?
                Constants.PATIENT_STATUS_DISPLAY_NAMES.get(pregnancyStatus.toLowerCase()) : pregnancyStatus;

        if (Boolean.TRUE.equals(showStatus.get(Constants.SHOW_ON_TREATMENT))) {
            statusList.add(Map.of(Constants.VALUE, Constants.ON_TREATMENT, Constants.NAME,
                    Objects.isNull(pregnancyStatus) ? onTreatmentDisplayName :
                            StringUtil.concatString(pregnancyStatus, Constants.COMMA, Constants.EMPTY_SPACE,
                                    onTreatmentDisplayName)));
        }
        if (Boolean.TRUE.equals(showStatus.get(Constants.SHOW_RECOVERED))) {
            statusList.add(Map.of(Constants.VALUE, Constants.RECOVERED, Constants.NAME,
                    Objects.isNull(pregnancyStatus) ? recoveredDisplayName :
                            StringUtil.concatString(pregnancyStatus, Constants.COMMA, Constants.EMPTY_SPACE,
                                    recoveredDisplayName)));
        }
        if (Boolean.TRUE.equals(showStatus.get(Constants.SHOW_DIED))) {
            statusList.add(Map.of(Constants.VALUE, Constants.DIED, Constants.NAME, Constants.DIED));
        }

        if (Boolean.TRUE.equals(showStatus.get(Constants.SHOW_REFERRED))) {
            statusList.add(Map.of(Constants.VALUE, Constants.REFERRED, Constants.NAME,
                    Objects.isNull(pregnancyStatus) ? Constants.REFERRED :
                            StringUtil.concatString(pregnancyStatus, Constants.COMMA, Constants.EMPTY_SPACE,
                                    Constants.REFERRED)));
        }

        if (Boolean.TRUE.equals(showStatus.get(Constants.SHOW_RETEST))) {
            statusList.add(Map.of(Constants.VALUE, Constants.RETEST, Constants.NAME,
                    Objects.isNull(pregnancyStatus) ? Constants.PATIENT_STATUS_DISPLAY_NAMES.get(Constants.RETEST.toLowerCase()) :
                            StringUtil.concatString(pregnancyStatus, Constants.COMMA, Constants.EMPTY_SPACE,
                                    Constants.PATIENT_STATUS_DISPLAY_NAMES.get(Constants.RETEST.toLowerCase()))));
        }
        return statusList;
    }

    /**
     * Update Patient status Based on PregnancyDetails
     *
     * @param dateValue deliveryDate
     * @param status    Current Status
     * @return Status
     */
    private String getPregnancyDetails(Date dateValue, String status, Boolean isPregnant) {
        String iccmStatus = fhirAssessmentMapper.extractStatus(status, Constants.PREGNANCY_STATUS);

        if (Boolean.TRUE.equals(isPregnant)) {
            if (Objects.isNull(dateValue)) {
                status = fhirAssessmentMapper.setIccmStatus(iccmStatus, Constants.PREGNANCY);
            }
        } else {
            long weeks = DateUtil.daysSincePastInWeeks(dateValue);
            if (!Objects.isNull(dateValue) && weeks < Constants.SEVEN) {
                status = fhirAssessmentMapper.setIccmStatus(iccmStatus, Constants.POSTPARTUM);
            } else if (!Objects.isNull(dateValue) && DateUtil.daysSincePastInMonths(dateValue) < Constants.SIXTEEN) {
                status = fhirAssessmentMapper.setIccmStatus(iccmStatus, Constants.LACTATING);
            } else {
                status = iccmStatus;
            }
        }
        return status;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ResponseEntity<FhirResponseDTO> updateStatusOfServiceRequest(RequestDTO requestDTO) {
        Bundle bundle = new Bundle().setType(BundleType.TRANSACTION);
        Bundle responseBundle = getServiceRequestByPatientId(requestDTO.getCategory(),
                requestDTO.getTicketType(), Constants.COMPLETED_SMALLER_CASE, requestDTO.getMemberId());
        responseBundle.getEntry().forEach(entry -> {
            if (String.valueOf(ResourceType.ServiceRequest).equals(String.valueOf(entry.getResource().getResourceType()))) {
                ServiceRequest serviceRequest = (ServiceRequest) entry.getResource();
                String id = fhirUtils.getIdFromHistoryUrl(serviceRequest.getId());
                serviceRequest.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL.equals(identifier.getSystem())) {
                        identifier.setValue(requestDTO.getPatientStatus());
                    }
                });

                if (Constants.RECOVERED.equals(requestDTO.getPatientStatus())) {
                    serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.COMPLETED);
                    serviceRequest.setPriority(ServiceRequest.ServiceRequestPriority.ROUTINE);
                }

                fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.ServiceRequest), Constants.FORWARD_SLASH, id),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, id),
                        Bundle.HTTPVerb.PUT, serviceRequest, bundle, requestDTO.getProvenance());
            }
        });
        return bundle.getEntry().isEmpty() ? null : fhirBundlePoster.post(bundle);
    }

    /**
     * Create New patient in FHIR
     *
     * @param patientId patientId Details
     * @param bundle    Bundle Object
     * @return String Patient Reference
     */
    public Map<String, String> createPatient(String patientId, Bundle bundle, ProvenanceDTO provenance) {
        return createPatient(householdService.getHouseholdMemberByPatientId(patientId), bundle, provenance);
    }

    /**
     * Resolves a household member by its stable FHIR RelatedPerson id when available, falling back to
     * the patient-id identifier lookup (which throws 1007 when nothing matches). The patient-id can change
     * after NCD registration, so the member id is the reliable key.
     *
     * @param memberId  FHIR RelatedPerson id, may be blank
     * @param patientId patient-id identifier value, used as fallback
     * @return HouseholdMemberDTO
     */
    private HouseholdMemberDTO resolveHouseholdMember(String memberId, String patientId) {
        HouseholdMemberDTO householdMemberDTO = StringUtils.isNotBlank(memberId)
                ? householdService.getHouseholdMemberById(memberId) : null;
        return Objects.nonNull(householdMemberDTO) ? householdMemberDTO
                : householdService.getHouseholdMemberByPatientId(patientId);
    }

    /**
     * Create New patient in FHIR for an already resolved household member
     *
     * @param householdMemberDTO resolved member
     * @param bundle             Bundle Object
     * @param provenance         provenance details
     * @return Map of member id and patient reference
     */
    private Map<String, String> createPatient(HouseholdMemberDTO householdMemberDTO, Bundle bundle, ProvenanceDTO provenance) {
        Map<String, String> patientDetail = new HashMap<>();
        patientDetail.put(Constants.MEMBER_ID, householdMemberDTO.getId());
        validatePatient(householdMemberDTO);
        String url = StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH);
        if (!Objects.isNull(householdMemberDTO.getPatientReference())) {
            url = StringUtil.concatString(url, householdMemberDTO.getPatientReference());
        } else {
            String uuid = fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            url = StringUtil.concatString(url, Constants.FHIR_BASE_URL, uuid);
            Patient patient = fhirAssessmentMapper.setPatient(new Patient(),
                    householdMemberDTO,
                    provenance.getUserId());
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, patient, bundle, provenance);
            if ("present".equalsIgnoreCase(householdMemberDTO.getDisability())) {
                addDisabilityConditionToBundle(fullUrl, bundle, provenance);
            }
        }
        patientDetail.put(String.valueOf(ResourceType.Patient), url);
        return patientDetail;
    }

    /**
     * {@inheritDoc}
     */
    public EnrollmentResponseDTO updatePatient(EnrollmentRequestDTO enrollmentRequestDto) {
        Bundle transcationBundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Bundle bundle = null;
        EnrollmentResponseDTO enrollmentResponseDTO = new EnrollmentResponseDTO();
        if (!Objects.isNull(enrollmentRequestDto.getPatientReference())) {
            bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_PATIENT_BY_PATIENT_REFERENCE,
                    enrollmentRequestDto.getPatientReference()));
        }
        if (Objects.isNull(bundle) || bundle.getEntry().isEmpty()) {
            throw new DataNotFoundException(1007);
        }
        Patient patient = (Patient) bundle.getEntry().getFirst().getResource();
        patientConverter.mapPatient(patient, null, enrollmentRequestDto, Constants.PATIENT_UPDATION_TYPE);
        fhirUtils.markLastServiceDate(patient);
        updatePregnancyStatus(patient, null, enrollmentRequestDto);
        updateCoverage(patient, enrollmentRequestDto, transcationBundle);
        updatePatientHealthHistoryConditions(patient, enrollmentRequestDto, transcationBundle);
        updateRegularSmokerObservation(patient, enrollmentRequestDto, transcationBundle);
        updateVitalObservations(patient, enrollmentRequestDto, transcationBundle);
        fhirUtils.setBundle(StringUtil.concatString(ResourceType.Patient.toString(), Constants.FORWARD_SLASH,
                        patient.getIdPart()), StringUtil.concatString(Constants.FHIR_BASE_URL, patient.getIdPart()),
                Bundle.HTTPVerb.PUT, patient, transcationBundle, enrollmentRequestDto.getProvenance()
        );
        if (patient.getIdentifier().stream().anyMatch(patientIdentifier -> Objects.equals(patientIdentifier.getValue(),
                Constants.ENROLLED))) {
            bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_MEMBER_ID,
                    fhirUtils.getIdFromReference(patient.getLink().getFirst().getOther().getReference())));
            if (Objects.isNull(bundle) || bundle.getEntry().isEmpty()) {
                throw new DataNotFoundException(1007);
            }
            RelatedPerson relatedPerson = (RelatedPerson) bundle.getEntry().getFirst().getResource();
            patientConverter.mapRelatedPerson(relatedPerson, enrollmentRequestDto, Constants.PATIENT_UPDATION_TYPE);
            updatePregnancyStatus(null, relatedPerson, enrollmentRequestDto);
            fhirUtils.setBundle(
                    StringUtil.concatString(ResourceType.RelatedPerson.toString(), Constants.FORWARD_SLASH,
                            relatedPerson.getIdPart()),
                    StringUtil.concatString(Constants.FHIR_BASE_URL, relatedPerson.getIdPart()),
                    Bundle.HTTPVerb.PUT, relatedPerson, transcationBundle, enrollmentRequestDto.getProvenance()
            );
        }
        fhirBundlePoster.post(transcationBundle);
        patientConverter.convertToEnrollmentResponseDTO(patient, enrollmentResponseDTO);
        return enrollmentResponseDTO;
    }

    public void updateCoverage(Patient patient, EnrollmentRequestDTO enrollmentRequestDTO, Bundle transactionBundle) {
        if (Objects.nonNull(enrollmentRequestDTO.getBioData().getInsuranceStatus())) {
            Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.COVERAGE_BY_PATIENT_PARAMS,
                    StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, patient.getIdPart())));
            if (!Objects.isNull(bundle) && !bundle.getEntry().isEmpty()) {
                Coverage coverage = (Coverage) bundle.getEntry().getFirst().getResource();
                String url = StringUtil.concatString(String.valueOf(ResourceType.Coverage), Constants.FORWARD_SLASH,
                        coverage.getIdPart());
                if (Boolean.TRUE.equals(enrollmentRequestDTO.getBioData().getInsuranceStatus())) {
                    coverage.setStatus(Coverage.CoverageStatus.ACTIVE);
                    coverage.setSubscriberId(enrollmentRequestDTO.getBioData().getInsuranceId());
                    if (Objects.nonNull(enrollmentRequestDTO.getBioData().getInsuranceType())) {
                        coverage.setType(enrollmentRequestDTO.getBioData().getInsuranceType().equalsIgnoreCase(MetaCodeConstants.OTHER) ?
                                fhirUtils.createCodeableConcept(MetaCodeConstants.OTHER + Constants.HIGHFIN + enrollmentRequestDTO.getBioData().getOtherInsurance()) :
                                fhirUtils.createCodeableConcept(enrollmentRequestDTO.getBioData().getInsuranceType()));
                    }

                    coverage.setBeneficiary(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Patient),
                            Constants.FORWARD_SLASH, patient.getIdPart())));
                } else {
                    coverage.setStatus(Coverage.CoverageStatus.CANCELLED);
                }
                fhirUtils.setBundle(url, Constants.EMPTY_SPACE, Bundle.HTTPVerb.PUT, coverage, transactionBundle,
                        enrollmentRequestDTO.getProvenance());
            } else {
                createCoverage(enrollmentRequestDTO, patient.getIdPart(), transactionBundle);
            }
        }
    }

    /**
     * Updates (or creates, if absent) the heartAttack/kidneyDisease/stroke/copd
     * health history Condition resources for a patient on the update path.
     *
     * @param patient               the FHIR patient being updated
     * @param enrollmentRequestDto  the update request, may carry patientHealthHistory
     * @param transactionBundle     the FHIR bundle to add Condition entries to
     */
    private void updatePatientHealthHistoryConditions(Patient patient, EnrollmentRequestDTO enrollmentRequestDto,
            Bundle transactionBundle) {
        PatientHealthHistoryDTO patientHealthHistoryDTO = enrollmentRequestDto.getPatientHealthHistory();
        if (Objects.isNull(patientHealthHistoryDTO)) {
            return;
        }
        Map<String, Condition> conditionMap = getConditionsForPatient(patient.getIdPart());
        upsertHealthHistoryCondition(conditionMap, MetaCodeConstants.HEART_ATTACK,
                patientHealthHistoryDTO.getHeartAttack(), patient, enrollmentRequestDto, transactionBundle);
        upsertHealthHistoryCondition(conditionMap, MetaCodeConstants.KIDNEY_DISEASE,
                patientHealthHistoryDTO.getKidneyDisease(), patient, enrollmentRequestDto, transactionBundle);
        upsertHealthHistoryCondition(conditionMap, MetaCodeConstants.STROKE,
                patientHealthHistoryDTO.getStroke(), patient, enrollmentRequestDto, transactionBundle);
        upsertHealthHistoryCondition(conditionMap, MetaCodeConstants.COPD,
                patientHealthHistoryDTO.getCopd(), patient, enrollmentRequestDto, transactionBundle);
    }

    /**
     * Retrieves all Condition resources for the given patient, keyed by
     * identifier value, so an existing health history Condition can be
     * looked up and PUT-updated instead of always POST-created.
     *
     * @param patientId FHIR id of the patient
     * @return map of identifier value to Condition resource
     */
    private Map<String, Condition> getConditionsForPatient(String patientId) {
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(FhirConstants.CONDITION_BY_PATIENT_ID, patientId));
        if (Objects.isNull(bundle) || bundle.getEntry().isEmpty()) {
            return Collections.emptyMap();
        }
        return bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Condition.class::isInstance)
                .map(Condition.class::cast)
                .flatMap(condition -> condition.getIdentifier().stream()
                        .map(identifier -> Map.entry(identifier.getValue(), condition)))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (existing, replacement) -> existing));
    }

    /**
     * Builds the Condition for a single health history flag and adds it to the
     * bundle as a PUT (existing Condition found) or POST (no prior Condition).
     * A null value means the field was not sent in the update request, so it is
     * skipped rather than overwritten.
     *
     * @param conditionMap          existing Conditions for the patient, keyed by identifier value
     * @param healthHistoryCode     one of the {@link MetaCodeConstants} health history codes
     * @param value                 "Yes"/"No" value from the request, or null if not supplied
     * @param patient               the FHIR patient being updated
     * @param enrollmentRequestDto  the update request
     * @param transactionBundle     the FHIR bundle to add the Condition entry to
     */
    private void upsertHealthHistoryCondition(Map<String, Condition> conditionMap, String healthHistoryCode,
            String value, Patient patient, EnrollmentRequestDTO enrollmentRequestDto, Bundle transactionBundle) {
        if (Objects.isNull(value)) {
            return;
        }
        Condition existingCondition = conditionMap.get(healthHistoryCode);
        Condition condition = conditionConverter.convertHealthHistoryToCondition(existingCondition, healthHistoryCode,
                value, null, enrollmentRequestDto.getProvenance().getModifiedDate());
        patientStatusConverter.setReference(condition, patient.getIdPart(), null,
                enrollmentRequestDto.getMemberReference());
        if (Objects.nonNull(existingCondition)) {
            fhirUtils.setBundle(
                    StringUtil.concatString(String.valueOf(ResourceType.Condition), Constants.FORWARD_SLASH,
                            existingCondition.getIdPart()),
                    StringUtil.concatString(Constants.FHIR_BASE_URL, existingCondition.getIdPart()),
                    Bundle.HTTPVerb.PUT, condition, transactionBundle, enrollmentRequestDto.getProvenance());
        } else {
            String url = StringUtil.concatString(FhirConstants.CONDITION_IDENTIFIER_URL, Constants.HYPHEN,
                    healthHistoryCode);
            fhirUtils.setBundle(
                    StringUtil.concatString(String.valueOf(ResourceType.Condition), Constants.FORWARD_SLASH, url),
                    url, Bundle.HTTPVerb.POST, condition, transactionBundle, enrollmentRequestDto.getProvenance());
        }
    }

    /**
     * Updates (or creates, if absent) the regular-smoker Observation for a
     * patient on the update path.
     *
     * @param patient               the FHIR patient being updated
     * @param enrollmentRequestDto  the update request, may carry bioMetrics.isRegularSmoker
     * @param transactionBundle     the FHIR bundle to add the Observation entry to
     */
    private void updateRegularSmokerObservation(Patient patient, EnrollmentRequestDTO enrollmentRequestDto,
            Bundle transactionBundle) {
        BioMetricsDTO bioMetricsDTO = enrollmentRequestDto.getBioMetrics();
        if (Objects.isNull(bioMetricsDTO) || Objects.isNull(bioMetricsDTO.getIsRegularSmoker())) {
            return;
        }
        String url = String.format(Constants.GET_OBSERVATION_BY_IDENTIFIER,
                Observation.ObservationStatus.FINAL.name().toLowerCase(),
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL + Constants.VERTICAL_BAR
                        + Constants.OBSERVATION_REGULAR_SMOKER,
                String.format(FhirConstants.PATIENT_ID, patient.getIdPart()));
        Bundle observationBundle = restApiUtil.getBatchRequestForCurrentUser(url);
        Observation observation = commonConverter.createRegularSmokerObservation(bioMetricsDTO.getIsRegularSmoker(),
                enrollmentRequestDto.getProvenance().getModifiedDate());
        commonConverter.setObservationText(observation, FhirConstants.REGULAR_SMOKER);
        observation.setSubject(new Reference(String.format(FhirConstants.PATIENT_ID, patient.getIdPart())));
        observation.addPerformer(new Reference(String.format(FhirConstants.PATIENT_ID, patient.getIdPart())));
        if (Objects.nonNull(enrollmentRequestDto.getMemberReference())) {
            observation.addPerformer(new Reference(String.format(FhirConstants.RELATED_PERSON_ID,
                    enrollmentRequestDto.getMemberReference())));
        }
        if (Objects.nonNull(observationBundle) && !observationBundle.getEntry().isEmpty()) {
            Observation existingObservation = (Observation) observationBundle.getEntry().getFirst().getResource();
            observation.setId(existingObservation.getIdPart());
        }
        commonConverter.setObservationDetailsInBundle(transactionBundle, observation,
                FhirConstants.REGULAR_SMOKER_IDENTIFIER_URL, enrollmentRequestDto.getProvenance());
    }

    /**
     * Updates (or creates, if absent) the height/weight/bmi vital Observations
     * for a patient on the update path. Reuses {@code fhirAssessmentMapper.createVitalObservation}
     * / {@code createValueObservation}, which already look up the existing Observation for the
     * member + type and PUT-update it, so no separate lookup is needed here (unlike the
     * health-history Conditions and regular-smoker Observation above, which have no such helper).
     *
     * @param patient               the FHIR patient being updated
     * @param enrollmentRequestDto  the update request, may carry bioMetrics height/weight/bmi
     * @param transactionBundle     the FHIR bundle to add the Observation entries to
     */
    private void updateVitalObservations(Patient patient, EnrollmentRequestDTO enrollmentRequestDto,
            Bundle transactionBundle) {
        BioMetricsDTO bioMetricsDTO = enrollmentRequestDto.getBioMetrics();
        if (Objects.isNull(bioMetricsDTO)) {
            return;
        }
        EncounterDetailsDTO encounterDetailsDTO = new EncounterDetailsDTO();
        encounterDetailsDTO.setProvenance(enrollmentRequestDto.getProvenance());
        encounterDetailsDTO.setMemberId(enrollmentRequestDto.getMemberReference());
        encounterDetailsDTO.setPatientReference(patient.getIdPart());
        // No encounter is created in this transaction bundle (unlike registration), so leave the
        // encounter id unset — setting a placeholder here made HAPI reject the whole bundle with
        // HAPI-1094: Resource Encounter/... not found, specified in path: Observation.encounter.
        if (Objects.nonNull(bioMetricsDTO.getHeight())) {
            fhirAssessmentMapper.createVitalObservation(transactionBundle, encounterDetailsDTO,
                    MetaCodeConstants.HEIGHT_KEY, bioMetricsDTO.getHeight(), patient.getIdPart());
        }
        if (Objects.nonNull(bioMetricsDTO.getWeight())) {
            fhirAssessmentMapper.createVitalObservation(transactionBundle, encounterDetailsDTO,
                    MetaCodeConstants.WEIGHT_KEY, bioMetricsDTO.getWeight(), patient.getIdPart());
        }
        if (Objects.nonNull(bioMetricsDTO.getBmi())) {
            fhirAssessmentMapper.createVitalObservation(transactionBundle, encounterDetailsDTO,
                    MetaCodeConstants.BMI_KEY, bioMetricsDTO.getBmi(), patient.getIdPart());
        }
    }

    /**
     * Writes {@code bioMetrics.isPregnant} onto the Patient and/or RelatedPerson
     * pregnancy-status extension, matching registration. A null value means the
     * field was not sent, so the existing extension is left unchanged.
     *
     * @param patient              FHIR Patient to update, or null to skip
     * @param relatedPerson        FHIR RelatedPerson to update, or null to skip
     * @param enrollmentRequestDto the update request, may carry bioMetrics.isPregnant
     */
    private void updatePregnancyStatus(Patient patient, RelatedPerson relatedPerson,
            EnrollmentRequestDTO enrollmentRequestDto) {
        BioMetricsDTO bioMetricsDTO = enrollmentRequestDto.getBioMetrics();
        if (Objects.isNull(bioMetricsDTO) || Objects.isNull(bioMetricsDTO.getIsPregnant())) {
            return;
        }
        Boolean isPregnant = bioMetricsDTO.getIsPregnant();
        if (Objects.nonNull(patient)) {
            fhirAssessmentMapper.setPregnancyStatus(isPregnant, patient);
        }
        if (Objects.nonNull(relatedPerson)) {
            fhirAssessmentMapper.setPregnancyStatus(isPregnant, relatedPerson);
        }
    }

    /**
     * Get Patient and validate and set FHIRId.
     *
     * @param householdMemberDTO patient Details
     */
    private void validatePatient(HouseholdMemberDTO householdMemberDTO) {
        Bundle bundle = getPatientDetailsByPatientId(householdMemberDTO.getPatientId());
        if (!bundle.getEntry().isEmpty()) {
            bundle.getEntry().forEach(entry -> {
                Patient patient = (Patient) entry.getResource();
                householdMemberDTO.setPatientReference(fhirUtils.getIdFromHistoryUrl(patient.getId()));
            });
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ReferralTicketDTO> getReferralTicketes(String patientId, String memberId, String serviceRequestId, String type,
                                                       String assessmentType) {
        List<ReferralTicketDTO> referralTicketDTOS = new ArrayList<>();
        Bundle bundle = getServiceRequestByPatientId(patientId, memberId, serviceRequestId, Boolean.TRUE, type, Boolean.TRUE);
        Map<String, Resource> resourceMap = new HashMap<>();
        Map<String, Provenance> providencdeResourceMap = new TreeMap<>();
        List<Map<String, Object>> referredDates = new ArrayList<>();
        //Create Resource Map
        bundle.getEntry().forEach(entry -> {
            if (ResourceType.Provenance.equals(entry.getResource().getResourceType())) {
                Provenance provenance = (Provenance) entry.getResource();
                if (!provenance.getAgent().getFirst().isEmpty() &&
                        !provenance.getAgent().getFirst().getRole().isEmpty() &&
                        Constants.POST.equals(provenance.getAgent().getFirst().getRole().getFirst().getText())) {
                    providencdeResourceMap.put(provenance.getTarget().getFirst().getReferenceElement().getIdPart(),
                            provenance);
                }
            } else {
                String resourceType = String.valueOf(entry.getResource().getResourceType());
                resourceMap.put(StringUtil.concatString(resourceType, Constants.FORWARD_SLASH,
                        fhirUtils.getIdFromHistoryUrl(entry.getResource().getId())), entry.getResource());
            }
        });

        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (String.valueOf(ResourceType.ServiceRequest).equals(String.valueOf(entry.getResource().getResourceType()))) {
                ServiceRequest serviceRequest = (ServiceRequest) entry.getResource();
                serviceRequest.getIdentifier().forEach(value -> {
                    if (value.getSystem().equals(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL) &&
                            value.getValue().contains(Constants.REFERRED)) {
                        String id = fhirUtils.getIdFromHistoryUrl(serviceRequest.getId());
                        Map<String, Object> referredDate = new HashMap<>();
                        referredDate.put(Constants.ID, id);
                        Date initialReferredDate = providencdeResourceMap.get(serviceRequest.getIdPart()).getRecorded();
                        referredDate.put(Constants.DATE, initialReferredDate);
                        referredDates.add(referredDate);
                    }
                });
            }
        }
        if (!referredDates.isEmpty()) {
            referredDates.sort(
                    Collections.reverseOrder(Comparator.comparingInt(o -> Integer.parseInt((String) o.get(Constants.ID)))));
            ServiceRequest serviceRequest = (ServiceRequest) resourceMap.get(
                    StringUtil.concatString(String.valueOf(ResourceType.ServiceRequest), Constants.FORWARD_SLASH,
                            String.valueOf(referredDates.getFirst().get(Constants.ID))));
            ReferralTicketDTO referralTicketDTO = new ReferralTicketDTO();
            Date initialReferredDate = providencdeResourceMap.get(serviceRequest.getIdPart()).getRecorded();
            referralTicketDTO = fhirAssessmentMapper.setReferralTicket(serviceRequest, referralTicketDTO, resourceMap,
                    providencdeResourceMap);
            referralTicketDTO.setReferredDate(initialReferredDate);
            referralTicketDTO.setDateOfOnset(serviceRequest.getAuthoredOn());
            referralTicketDTOS.add(referralTicketDTO);
            referralTicketDTOS.getFirst().setReferredDates(referredDates);
        }
        return referralTicketDTOS;
    }

    /**
     * Create Referral Ticket For Patient
     *
     * @param referralTicketDTO referralTicket Details
     */
    @Override
    public ReferralDetailsDTO createReferralTicket(ReferralDetailsDTO referralTicketDTO, Bundle bundle,
                                                   boolean createRecord, boolean updatePrevious, Boolean isPregnant) {
        if (Constants.REFERRED.equalsIgnoreCase(referralTicketDTO.getPatientStatus()) && !Objects.isNull(
                referralTicketDTO.getPatientId())) {
            Map<String, String> patientRefDetails = createPatient(referralTicketDTO.getPatientId(), bundle, referralTicketDTO.getProvenance());
            referralTicketDTO.setPatientReference(patientRefDetails.get(String.valueOf(ResourceType.Patient)));
        }

        String uuidServiceRequest = fhirUtils.getUniqueId();
        if (Objects.isNull(isPregnant)) {
            HouseholdMemberDTO householdMemberDTO = householdService.getHouseholdMemberById(
                    referralTicketDTO.getMemberId());
            if (Objects.isNull(householdMemberDTO)) {
                Logger.logWarn(StringUtil.concatString(
                        "Household member not found; skipping pregnancy-status lookup for referral ticket, memberId=",
                        String.valueOf(referralTicketDTO.getMemberId())));
            } else if (Constants.FEMALE.equalsIgnoreCase(householdMemberDTO.getGender())) {
                Map<String, PregnancyInfo> pregnancyInfoMap = getPrimaryPregnancyInfoFromPatientVitals(
                        List.of(householdMemberDTO.getId()),
                        fhirBundlePoster.resolveDistrictCode(referralTicketDTO.getProvenance().getOrganizationId()));
                PregnancyInfo pregnancyInfo = pregnancyInfoMap.get(householdMemberDTO.getId());
                Date pncDeliveryDate = Objects.nonNull(pregnancyInfo.getDateOfDelivery()) ? pregnancyInfo.getDateOfDelivery() :
                        pregnancyInfo.getPncCreatedDate();
                String status = getPregnancyDetails(pncDeliveryDate, referralTicketDTO.getPatientStatus(), null);
                referralTicketDTO.setPatientStatus(status);
            }
        } else if (Boolean.TRUE.equals(isPregnant)) {
            referralTicketDTO.setPatientStatus(
                    fhirAssessmentMapper.setIccmStatus(referralTicketDTO.getPatientStatus(), Constants.PREGNANCY));
        } else {
            String status = getPregnancyDetails(referralTicketDTO.getDateOfDelivery(), referralTicketDTO.getPatientStatus(),
                    Boolean.FALSE);
            referralTicketDTO.setPatientStatus(status);
        }

        String id = StringUtil.concatString(String.valueOf(ResourceType.ServiceRequest), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, uuidServiceRequest);
        ServiceRequest serviceRequest = fhirAssessmentMapper.createReferralTicket(referralTicketDTO);
        if (updatePrevious) {
            updatePreviousServiceRequest(referralTicketDTO, serviceRequest);
        }
        HouseholdMemberDTO householdMemberDTO = householdService.getHouseholdMemberById(referralTicketDTO.getMemberId());
        if (Objects.isNull(householdMemberDTO)) {
            Logger.logWarn(StringUtil.concatString(
                    "Household member not found; keeping existing patientId for referral ticket, memberId=",
                    String.valueOf(referralTicketDTO.getMemberId())));
        } else {
            referralTicketDTO.setPatientId(householdMemberDTO.getPatientId());
        }
        fhirUtils.setBundle(id, StringUtil.concatString(Constants.FHIR_BASE_URL, uuidServiceRequest),
                Bundle.HTTPVerb.POST, serviceRequest, bundle, referralTicketDTO.getProvenance());
        if (createRecord) {
            fhirBundlePoster.post(bundle);
        }
        return referralTicketDTO;
    }

    /**
     * Create Referral Ticket For Patient
     *
     * @param referralTicketDTO referralTicket Details
     */
    public ReferralDetailsDTO createReferralTicketForMedicalReview(ReferralDetailsDTO referralTicketDTO, Bundle bundle,
                                                                   boolean createRecord, boolean updatePrevious) {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientStatus(Constants.REFERRED);
        requestDTO.setMemberId(referralTicketDTO.getMemberId());
        requestDTO.setTicketType(Constants.MEDICAL_REVIEW);
        requestDTO.setProvenance(referralTicketDTO.getProvenance());
        if (Constants.ICCM.equals(referralTicketDTO.getCategory()) || Constants.RMNCH.equals(referralTicketDTO.getCategory())) {
            requestDTO.setCategory(!referralTicketDTO.getCategory().equals(Constants.RMNCH) ?
                    StringUtil.concatString(Constants.ICCM, Constants.COMMA, Constants.RMNCH, Constants.COMMA,
                            Constants.CHILDHOOD_VISIT) :
                    StringUtil.concatString(Constants.ICCM, Constants.COMMA, Constants.RMNCH, Constants.COMMA,
                            Constants.CHILDHOOD_VISIT, Constants.COMMA, Constants.RMNCH_VISIT));
        } else if (Constants.TB.equals(referralTicketDTO.getCategory())) {
            requestDTO.setCategory(StringUtil.concatString(Constants.TB));
        }
        requestDTO.setReason(null);
        requestDTO.setEncounterId(StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH,
                referralTicketDTO.getEncounterId()));
        requestDTO.setCloseReferralTicket(Boolean.TRUE);
        requestDTO.setClosedReason(Constants.REFERRED);
        requestDTO.setClosedEncounterType(referralTicketDTO.getAssessmentName());
        referralTicketDTO.setEncounterType(referralTicketDTO.getAssessmentName());
        if (Objects.nonNull(requestDTO.getCategory())) {
            updateReferralTicketByMemberId(requestDTO, bundle);
        }
        if (!Objects.isNull(referralTicketDTO.getCategory()) && referralTicketDTO.getCategory().equals(Constants.TB)) {
            String patientReference = referralTicketDTO.getPatientReference();
            if (!Objects.isNull(patientReference) && patientReference.contains(Constants.PATIENT)) {
                patientReference = fhirUtils.getIdFromReference(patientReference);
            }
            referralTicketDTO.getEncounter().setPatientReference(patientReference);
            referralTicketDTO.getEncounter().setId(referralTicketDTO.getEncounterId());
            fhirAssessmentMapper.createVitalObservation(bundle, referralTicketDTO.getEncounter(), Constants.TB_IMR_STATUS,
                    Boolean.TRUE, patientReference);
            if (referralTicketDTO.isTbIMRCompleted()) {
                String tbResult = checkTbPatient(patientReference,
                        fhirBundlePoster.resolveDistrictCode(referralTicketDTO.getProvenance().getOrganizationId()));
                if (tbResult.equals(Constants.YES) && (Objects.isNull(referralTicketDTO.getPreviousTbStatus()) || referralTicketDTO.getPreviousTbStatus().equals(Constants.NO))) {
                    if (Objects.nonNull(referralTicketDTO.getHouseholdId())) {
                        enableContactTracing(referralTicketDTO.getHouseholdId(), referralTicketDTO.getMemberId(), bundle, referralTicketDTO.getProvenance());
                    }
                } else if (tbResult.equals(Constants.NO) && (Objects.isNull(referralTicketDTO.getPreviousTbStatus()) || referralTicketDTO.getPreviousTbStatus().equals(Constants.YES))) {
                    updateTBContactTracingStatus(referralTicketDTO.getMemberId(), referralTicketDTO.getProvenance(), bundle, Constants.NA);
                } else if (tbResult.equals(Constants.NO)) {
                    referralTicketDTO.setContactTracingStatus(Constants.NA);
                    updateTBContactTracingStatus(referralTicketDTO.getMemberId(), referralTicketDTO.getProvenance(), bundle, Constants.NA);
                }
                referralTicketDTO.setTbConfirmationStatus(tbResult);
                setTbConfirmPatient(bundle, tbResult, patientReference, referralTicketDTO.getProvenance());
            }
        }
        if (!Objects.isNull(referralTicketDTO.getEncounterId())) {
            fhirAssessmentMapper.updateEncounterStatusDetails(
                    fhirUtils.getIdFromResourceUrl(referralTicketDTO.getEncounterId()),
                    referralTicketDTO.getProvenance(), Constants.REFERRED, bundle);
        }
        return createReferralTicket(referralTicketDTO, bundle, createRecord, updatePrevious, null);
    }

    @Override
    public String checkTbPatient(String patientReference) {
        String investigationUrl = String.format(Constants.INVESTIGATION_LIST,
                FhirIdentifierConstants.LAB_TEST_ID_URL, tbConfirmationLabTestId, patientReference,
                String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS)), String.valueOf(Constants.MAX_LIMIT));
        Bundle investigatedBundle = restApiUtil.getBatchRequestForCurrentUser(investigationUrl);
        return resolveTbStatusFromInvestigations(investigatedBundle);
    }

    /**
     * Same as {@link #checkTbPatient(String)}, but scoped to {@code districtCode} - for callers
     * whose own ambient user context has no resolvable district (e.g. the offline-sync JOB_USER
     * account), but who already resolved one from the write's own provenance.
     */
    @Override
    public String checkTbPatient(String patientReference, String districtCode) {
        String investigationUrl = String.format(Constants.INVESTIGATION_LIST,
                FhirIdentifierConstants.LAB_TEST_ID_URL, tbConfirmationLabTestId, patientReference,
                String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS)), String.valueOf(Constants.MAX_LIMIT));
        Bundle investigatedBundle = restApiUtil.getBatchRequest(investigationUrl, districtCode);
        return resolveTbStatusFromInvestigations(investigatedBundle);
    }

    private String resolveTbStatusFromInvestigations(Bundle investigatedBundle) {
        Map<String, String> tbStatus = new HashMap<>();
        AtomicReference<Boolean> checkUpdated = new AtomicReference<>(Boolean.FALSE);
        investigatedBundle.getEntry().forEach(entry -> {
            if (entry.getResource() instanceof DiagnosticReport diagnosticReport
                    && !checkTBInvestigationRecovered(diagnosticReport)) {
                applyTbStatusFromDiagnosticReport(diagnosticReport, investigatedBundle, tbStatus, checkUpdated);
            }
        });
        return tbStatus.getOrDefault(Constants.STATUS, Constants.NO);
    }

    private void applyTbStatusFromDiagnosticReport(DiagnosticReport diagnosticReport, Bundle investigatedBundle,
            Map<String, String> tbStatus, AtomicReference<Boolean> checkUpdated) {
        if (Objects.isNull(diagnosticReport.getResult()) || diagnosticReport.getResult().isEmpty()) {
            tbStatus.put(Constants.STATUS, Constants.NO);
            return;
        }
        diagnosticReport.getResult().forEach(result ->
                applyTbStatusFromMatchingObservation(fhirUtils.getIdFromReference(result.getReference()),
                        investigatedBundle, tbStatus, checkUpdated));
    }

    private void applyTbStatusFromMatchingObservation(String observationId, Bundle investigatedBundle,
            Map<String, String> tbStatus, AtomicReference<Boolean> checkUpdated) {
        investigatedBundle.getEntry().forEach(investigationEntry -> {
            if (investigationEntry.getResource() instanceof Observation observation
                    && observation.getIdPart().equals(observationId)) {
                applyTbStatusFromObservation(observation, tbStatus, checkUpdated);
            }
        });
    }

    private void applyTbStatusFromObservation(Observation observation, Map<String, String> tbStatus,
            AtomicReference<Boolean> checkUpdated) {
        if (Boolean.TRUE.equals(checkUpdated.get())) {
            return;
        }
        boolean isGeneXpert = observation.getCode().getText().toLowerCase()
                .contains(Constants.GENE_XPERT_MTB.toLowerCase());
        if (isGeneXpert && observation.getValueStringType().getValue().contains(Constants.POSITIVE)) {
            checkUpdated.set(Boolean.TRUE);
            tbStatus.put(Constants.STATUS, Constants.YES);
            return;
        }
        tbStatus.put(Constants.STATUS, Constants.NO);
    }

    /**
     * Check tb investigation recovered status
     *
     * @param diagnosticReport
     * @return boolean
     */
    private boolean checkTBInvestigationRecovered(DiagnosticReport diagnosticReport) {
        return diagnosticReport.getIdentifier().stream()
                .anyMatch(identifier -> FhirIdentifierConstants.TB_RECOVERED_INVESTIGATION_URL
                        .equals(identifier.getSystem()));
    }

    @Override
    public void setTbConfirmPatient(Bundle bundle, String tbValue, String patientReference, ProvenanceDTO provenanceDTO) {
        Bundle patientBundle = getPatientDetailsByPatientReference(patientReference,Boolean.TRUE);
        if (Constants.ZERO >= patientBundle.getTotal()) {
            return;
        }
        Patient patient = (Patient) patientBundle.getEntry().getFirst().getResource();
        updateTbConfirmStatus(patient, tbValue);
        updateTbConfirmDate(patient, tbValue, provenanceDTO);

        String patientId = patient.getIdPart();
        String bundleUrl = StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, patientId);
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, patientId);

        fhirUtils.setBundle(bundleUrl, fullUrl, Bundle.HTTPVerb.PUT, patient, bundle, provenanceDTO);
    }

    /**
     * Update TB Confirm Status
     *
     * @param patient patient
     * @param tbValue tb value
     */
    private void updateTbConfirmStatus(Patient patient, String tbValue) {
        if (checkIdentifier(patient, FhirIdentifierConstants.TB_CONFIRM_PATIENT)) {
            patient.getIdentifier().add(new Identifier()
                    .setSystem(FhirIdentifierConstants.TB_CONFIRM_PATIENT)
                    .setValue(tbValue));
        } else {
            patient.getIdentifier().stream()
                    .filter(identifier -> FhirIdentifierConstants.TB_CONFIRM_PATIENT.equals(identifier.getSystem()))
                    .findFirst()
                    .ifPresent(identifier -> identifier.setValue(tbValue));
        }
    }

    /**
     * Update TB Confirm Date
     *
     * @param patient patient
     * @param tbValue tb value
     * @param provenanceDTO provenanceDTO
     */
    private void updateTbConfirmDate(Patient patient, String tbValue, ProvenanceDTO provenanceDTO) {
        boolean isTbConfirmed = tbValue.equalsIgnoreCase(Constants.YES);
        boolean hasModifiedDate = Objects.nonNull(provenanceDTO.getModifiedDate());

        SimpleDateFormat dateFormat = new SimpleDateFormat(Constants.DATE_FORMAT_YYYY_MM_DD);

        if (isTbConfirmed && hasModifiedDate && checkIdentifier(patient, FhirIdentifierConstants.TB_CONFIRM_DATE)) {
            patient.getIdentifier().add(new Identifier()
                    .setSystem(FhirIdentifierConstants.TB_CONFIRM_DATE)
                    .setValue(dateFormat.format(provenanceDTO.getModifiedDate())));
        }

        if (!isTbConfirmed) {
            patient.getIdentifier().removeIf(identifier ->
                    identifier.getSystem().equals(FhirIdentifierConstants.TB_CONFIRM_DATE));
        }
    }

    /**
     * Check Identifier
     *
     * @param patient patient
     * @param system system
     * @return boolean
     */
    private boolean checkIdentifier(Patient patient, String system) {
        return patient.getIdentifier().stream().noneMatch(identifier -> identifier.getSystem().equals(system));
    }

    /**
     * Update Previous ServiceRequest status and authored on
     *
     * @param referralDetailsDTO    ticket Details
     * @param currentServiceRequest new ServiceRequest
     */
    private ResponseEntity updatePreviousServiceRequest(ReferralDetailsDTO referralDetailsDTO,
                                                        ServiceRequest currentServiceRequest) {
        Bundle bundle = new Bundle().setType(BundleType.TRANSACTION);
        String requestUrl = String.format(Constants.PREVIOUS_SERVICE_REQUEST,
                FhirIdentifierConstants.TICKET_CATEGORY_SYSTEM_URL,
                referralDetailsDTO.getCategory(), FhirIdentifierConstants.TICKET_TYPE_SYSTEM_URL,
                referralDetailsDTO.getType(), StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                        Constants.FORWARD_SLASH, referralDetailsDTO.getMemberId()));
        Bundle bundleEncounter = restApiUtil.getBatchRequestForCurrentUser(requestUrl);
        bundleEncounter.getEntry().forEach(entry -> {
            ServiceRequest serviceRequest = (ServiceRequest) entry.getResource();
            currentServiceRequest.setAuthoredOn(
                    !Objects.isNull(serviceRequest.getAuthoredOn()) ? serviceRequest.getAuthoredOn() :
                            referralDetailsDTO.getProvenance().getModifiedDate());
            serviceRequest.setPriority(ServiceRequest.ServiceRequestPriority.ROUTINE);
            String id = serviceRequest.getIdPart();
            String url = StringUtil.concatString(String.valueOf(ResourceType.ServiceRequest), Constants.FORWARD_SLASH,
                    id);
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, id);
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.PUT, serviceRequest, bundle,
                    referralDetailsDTO.getProvenance());
        });
        return bundleEncounter.getEntry().isEmpty() ? null :
                fhirBundlePoster.post(bundle);
    }

    /**
     * Return ServiceRequest Based on patientId and req Id
     *
     * @param patientFhirId    patient FHIR id
     * @param serviceRequestId Service request Id
     * @return Bundle Object
     */
    private Bundle getServiceRequestByPatientId(String patientFhirId, String memberId, String serviceRequestId, Boolean includeResources,
                                                String type, boolean skipRecovered) {
        String url;
        if (!Objects.isNull(memberId)) {
            url = String.format(Constants.SERVICE_REQUEST_PERFORMER_QUERY,
                    StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, memberId));
        } else {
            url = String.format(Constants.SERVICE_REQUEST_QUERY,
                    StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, patientFhirId));
        }
        if (Boolean.TRUE.equals(includeResources)) {
            url = StringUtil.concatString(url, Constants.INCLUDE_SUB_RESOURCES);
        }

        if (Boolean.TRUE.equals(skipRecovered)) {
            url = StringUtil.concatString(url,
                    String.format(Constants.IDENTIFIER_NOT, FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL,
                            Constants.RECOVERED));
        }

        if (!Objects.isNull(serviceRequestId)) {
            url = StringUtil.concatString(url, String.format(Constants.ID_WHERE,
                    StringUtil.concatString(String.valueOf(ResourceType.ServiceRequest), Constants.FORWARD_SLASH,
                            serviceRequestId)));
        }

        if (!Objects.isNull(type)) {
            url = StringUtil.concatString(url, String.format(Constants.SERVICE_REQUEST_STATUS_REQUISITION_QUERY,
                    FhirIdentifierConstants.TICKET_TYPE_SYSTEM_URL, type));
        }
        return restApiUtil.getAllPagesForCurrentUser(url);
    }

    /**
     * Create BMI Observation
     *
     * @param observationDto Observation Details
     * @param bundle         Bundle Object
     */
    public void createBMIObservation(ObservationDTO observationDto, Bundle bundle) {
        fhirUtils.initiateCodesMap();
        if (!Objects.isNull(observationDto.getEncounter().getPatientReference()) && (!observationDto.getEncounter().getPatientReference().contains(Constants.PATIENT))) {
            observationDto.getEncounter().setPatientReference(StringUtil.concatString(Constants.PATIENT, Constants.FORWARD_SLASH, observationDto.getEncounter().getPatientReference()));
        }
        Observation observation = fhirAssessmentMapper.setObservation(observationDto.getEncounter(),
                Constants.BMI_DETAILS, Constants.BMI_DETAILS);
        String id = fhirUtils.getUniqueId();
        String urlSign = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, id);

        fhirAssessmentMapper.createObservationComponent(observation.getEffectiveDateTimeType().getValue(),
                Constants.DATE, observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(observationDto.getHeight(),
                Constants.HEIGHT, observation.getComponent(), Constants.CM);
        fhirAssessmentMapper.createObservationComponent(observationDto.getWeight(),
                Constants.WEIGHT, observation.getComponent(), Constants.KG);
        fhirAssessmentMapper.createObservationComponent(observationDto.getBmi(),
                Constants.BMI,
                observation.getComponent(), Constants.KGM2);
        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL, id), Bundle.HTTPVerb.POST,
                observation, bundle, observationDto.getEncounter().getProvenance());
    }

    /**
     * Return ServiceRequest Based on patientId and req Id
     *
     * @param category Service request category
     * @param type     Type of service request
     * @param status   Service request status
     * @param memberId Member Id
     * @return Bundle Object
     */
    private Bundle getServiceRequestByPatientId(String category, String type, String status,
                                                String memberId) {
        String url = String.format(Constants.SERVICE_REQUEST_QUERY_PERFORMER,
                StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH,
                        memberId));
        if (!Objects.isNull(status)) {
            url = String.format(StringUtil.concatString(url, Constants.SERVICE_REQUEST_STATUS_NOT_COMPLETE_QUERY));
        }

        if (!Objects.isNull(category)) {
            url = StringUtil.concatString(url, String.format(Constants.SERVICE_REQUEST_STATUS_ENCOUNTER_TYPE_QUERY,
                    FhirIdentifierConstants.TICKET_CATEGORY_SYSTEM_URL, category));
        }

        if (!Objects.isNull(type)) {
            url = StringUtil.concatString(url, String.format(Constants.SERVICE_REQUEST_STATUS_REQUISITION_QUERY,
                    FhirIdentifierConstants.TICKET_TYPE_SYSTEM_URL, type));
        }
        return restApiUtil.getBatchRequestForCurrentUser(url);
    }

    /*
     * {@inheritDoc}
     */
    public void createDiagnosis(DiagnosisDTO diagnosis) {
        fhirUtils.initiateCodesMap();
        if (Objects.isNull(diagnosis.getPatientId())) {
            throw new SpiceValidation(2002);
        }
        if(StringUtils.isNotBlank(diagnosis.getOtherNotes())) {
            DiseaseDTO diseaseDTO = new DiseaseDTO();
            diseaseDTO.setDiseaseCategory(Constants.OTHER_NOTES);
            diseaseDTO.setDiseaseCondition(diagnosis.getOtherNotes());
            diseaseDTO.setType(diagnosis.getType());
            diagnosis.getDiseases().add(diseaseDTO);
        }
        Bundle bundle = new Bundle().setType(BundleType.TRANSACTION);
        String patientId;
        Map<String, Condition> patientConditions = new HashMap<>();
        if (Objects.isNull(diagnosis.getPatientReference()) && !Objects.isNull(diagnosis.getPatientId())) {
            Map<String, String> patient = createPatient(diagnosis.getPatientId(), bundle, diagnosis.getProvenance());
            patientId = patient.get(String.valueOf(ResourceType.Patient));
        } else {
            patientId = StringUtil.concatString(String.valueOf(ResourceType.Patient),
                    Constants.FORWARD_SLASH, diagnosis.getPatientReference());
            patientConditions = getPatientConditions(diagnosis.getPatientReference(), diagnosis.getType());
        }
        List<String> dieasesList = new ArrayList<>();
        for (DiseaseDTO diseaseCondition : diagnosis.getDiseases()) {
            String diseaseName = StringUtils.isEmpty(diseaseCondition.getDiseaseCondition()) ? diseaseCondition.getDiseaseCategory()
                    : diseaseCondition.getDiseaseCondition();
            if (!patientConditions.containsKey(diseaseName)) {
                Condition condition = new Condition();
                condition.addIdentifier()
                        .setSystem(FhirIdentifierConstants.CONDITION_SYSTEM_URL)
                        .setValue(Objects.isNull(diseaseCondition.getType()) ? Constants.DIAGNOSIS : (diseaseCondition.getType().equals(Constants.SITE_OF_DISEASE) ? Constants.SITE_OF_DISEASE : (diseaseCondition.getType().equals(Constants.ORGAN_AFFECTED) ? Constants.ORGAN_AFFECTED : Constants.DIAGNOSIS)));
                condition.addIdentifier().setSystem(FhirIdentifierConstants.CONDITION_DISEASE_TYPE_URL).setValue(diagnosis.getType());
                condition.addIdentifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL).setValue(diagnosis.getVillageId());
                condition.setCategory(List.of(fhirUtils.createCodeableConcept(diseaseCondition.getDiseaseCategory())));
                condition.setCode(fhirUtils.createCodeableConcept(diseaseName));
                CodeableConcept codeableConcept = new CodeableConcept();
                Coding coding = new Coding(Constants.CONDITION_CLINCAL_STATUS_SYSTEM, Constants.CLINCAL_STATUS_CODE_ACTIVE, Constants.CLINCAL_STATUS_DISPLAY_ACTIVE);
                codeableConcept.setCoding(List.of(coding));
                condition.setClinicalStatus(codeableConcept);
                condition.setRecordedDate(new Date());
                condition.setSubject(new Reference(patientId));
                if (Objects.nonNull(diagnosis.getMemberId())) {
                    condition.setAsserter(new Reference(
                            String.format(FhirConstants.RELATED_PERSON_ID, diagnosis.getMemberId())));
                }
                String uuid = fhirUtils.getUniqueId();
                String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
                String url = StringUtil.concatString(String.valueOf(ResourceType.Condition), Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
                fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, condition, bundle, diagnosis.getProvenance());
            }
            dieasesList.add(diseaseName);
        }

        for (Map.Entry<String, Condition> entry : patientConditions.entrySet()) {
            if (!dieasesList.contains(entry.getKey())) {
                updateDiagnosisStatus(entry.getValue(), diagnosis, bundle);
            }
        }
        fhirBundlePoster.post(bundle);
    }

    /*
     * {@inheritDoc}
     */
    public List<DiseaseDTO> getPatientDiagnosis(RequestDTO request, Boolean isMedicalReviewSummary,
                                                boolean includeAllCategories) {
        if (Objects.isNull(request.getPatientReference())) {
            return new ArrayList<>();
        }
        fhirUtils.initiateCodesMap();
        Bundle bundle;
        if (!Objects.isNull(request.getType()) && request.getType().equals(Constants.TB)) {
            bundle = restApiUtil.getAllPagesForCurrentUser(String.format(Constants.CONDITION_QUERY_FOR_TB, request.getPatientReference(), Constants.DIAGNOSIS, Constants.SITE_OF_DISEASE, Constants.ORGAN_AFFECTED, request.getType()));
        } else {
            bundle = restApiUtil.getAllPagesForCurrentUser(!Objects.isNull(request.getType()) ?
                    String.format(Constants.CONDITION_QUERY, request.getPatientReference(), request.getType()) :
                    String.format(Constants.CONDITION_QUERY_WITHOUT_TYPE, request.getPatientReference()));
        }
        List<DiagnosisDTO.DiseaseDTO> diseases = new ArrayList<>();
        Set<String> diseaseCategory = new HashSet<>();
        if (!Objects.isNull(bundle.getEntry()) && !bundle.getEntry().isEmpty()) {
            bundle.getEntry().forEach(resource -> {
                DiseaseDTO diseaseDTO = fhirAssessmentMapper.mapToDiagnosis((Condition) resource.getResource(),
                        isMedicalReviewSummary, request.getType());
                if (!Objects.isNull(request.getType()) && request.getType().equals(Constants.TB)) {
                    Condition condition = (Condition) resource.getResource();
                    condition.getIdentifier().forEach(condtionIdentifier -> {
                        if (condtionIdentifier.getSystem().equals(FhirIdentifierConstants.CONDITION_SYSTEM_URL)) {
                            diseaseDTO.setType(condtionIdentifier.getValue().equals(Constants.SITE_OF_DISEASE)
                                    ? Constants.SITE_OF_DISEASE : (condtionIdentifier.getValue().equals(Constants.ORGAN_AFFECTED)
                                    ? Constants.ORGAN_AFFECTED : diseaseDTO.getType())
                            );
                        }
                    });
                }
                if (includeAllCategories || !diseaseCategory.contains(diseaseDTO.getDiseaseCategory())) {
                    diseaseCategory.add(diseaseDTO.getDiseaseCategory());
                    diseases.add(diseaseDTO);
                }

            });
        }
        return diseases;
    }

    /**
     * Gets patient conditions.
     *
     * @param patientId
     * @return Map<String, Condition>
     */
    private Map<String, Condition> getPatientConditions(String patientId, String type) {
        Bundle bundle = Constants.TB.equals(type) ? restApiUtil.getAllPagesForCurrentUser(String.format(Constants.CONDITION_QUERY_FOR_TB, patientId, Constants.DIAGNOSIS, Constants.SITE_OF_DISEASE, Constants.ORGAN_AFFECTED, type)) :
                restApiUtil.getAllPagesForCurrentUser(String.format(Constants.CONDITION_QUERY, patientId, type));
        Map<String, Condition> patientConditions = new HashMap<>();
        if (!Objects.isNull(bundle.getEntry()) && !bundle.getEntry().isEmpty()) {
            bundle.getEntry().forEach(resource -> {
                Condition condition = (Condition) resource.getResource();
                patientConditions.put(condition.getCode().getText(), condition);
            });
        }
        return patientConditions;
    }

    /**
     * {@inheritDoc}
     */
    public void setPatientReferenceInEncounterDetails(EncounterDetailsDTO encounterDetails, Bundle bundle) {
        if (Objects.isNull(encounterDetails.getPatientReference()) || Objects.isNull(encounterDetails.getMemberId())) {
            if (Boolean.TRUE.equals(encounterDetails.getIsPatientCreationNeeded())) {
                HouseholdMemberDTO member = resolveHouseholdMember(encounterDetails.getMemberId(), encounterDetails.getPatientId());
                encounterDetails.setPatientId(member.getPatientId());
                Map<String, String> patientRefDetails = createPatient(member, bundle, encounterDetails.getProvenance());
                encounterDetails.setMemberId(patientRefDetails.get(Constants.MEMBER_ID));
                encounterDetails.setPatientReference(patientRefDetails.get(String.valueOf(ResourceType.Patient)));
            } else {
                HouseholdMemberDTO householdMemberDTO = resolveHouseholdMember(encounterDetails.getMemberId(), encounterDetails.getPatientId());
                encounterDetails.setMemberId(householdMemberDTO.getId());
                encounterDetails.setPatientId(householdMemberDTO.getPatientId());
            }
            
        } else {
            encounterDetails.setPatientReference(StringUtil.concatString(String.valueOf(ResourceType.Patient),
                    Constants.FORWARD_SLASH,
                    encounterDetails.getPatientReference()));
        }
    }

    /**
     * {@inheritDoc}
     */
    public String createOrUpdateMedicalReviewEncounter(String encounterId, EncounterDetailsDTO encounterDetailsDTO,
                                                       String encounterType, String partOfEncounter, Bundle bundle) {
        String encounterReference;
        if (StringUtils.isEmpty(encounterId)) {
            encounterReference = fhirAssessmentMapper.createEncounter(encounterDetailsDTO, bundle,
                    encounterType, partOfEncounter);
        } else {
            fhirAssessmentMapper.updateEncounter(encounterDetailsDTO, bundle,
                    encounterType, partOfEncounter);
            encounterReference = StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER,
                    Constants.FORWARD_SLASH, encounterId);
        }
        encounterDetailsDTO.setId(encounterReference);
        return encounterReference;
    }

    /**
     * Updates diagnosis status.
     *
     * @param condition
     * @param diagnosis
     * @param bundle
     */
    private void updateDiagnosisStatus(Condition condition, DiagnosisDTO diagnosis, Bundle bundle) {
        CodeableConcept codeableConcept = new CodeableConcept();
        Coding coding = new Coding(Constants.CONDITION_CLINCAL_STATUS_SYSTEM, Constants.CLINCAL_STATUS_CODE_INACTIVE, Constants.CLINCAL_STATUS_DISPLAY_INACTIVE);
        codeableConcept.setCoding(List.of(coding));
        condition.setClinicalStatus(codeableConcept);

        String id = fhirUtils.getIdFromHistoryUrl(condition.getId());
        fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Condition), Constants.FORWARD_SLASH, id),
                StringUtil.concatString(Constants.FHIR_BASE_URL, id),
                Bundle.HTTPVerb.PUT, condition, bundle, diagnosis.getProvenance());
    }

    /**
     * {@inheritDoc}
     */
    public List<PregnancyInfo> getPregnancyInfoByVillages(RequestDTO request) {
        List<PregnancyInfo> pregnancyInfoList = new ArrayList<>();
        List<String> memberIds = householdService.getHouseholdMemberByVillagesWithPatientVitals(request.getVillageIds(),
                request.getLastSyncTime(), request.getCurrentSyncTime(), List.of(Constants.ID), request.getSkip(), request.getLimit());
        if (!memberIds.isEmpty()) {
            Map<String, List<PregnancyInfo>> pregnancyInfoByMember = getPregnancyInfoFromPatientVitals(memberIds);
            pregnancyInfoByMember.forEach((memberId, list) -> {
                for (PregnancyInfo pregnancyInfo : list) {
                    pregnancyInfo.setHouseholdMemberId(memberId);
                    pregnancyInfoList.add(pregnancyInfo);
                }
            });
            enrichPncMotherJsonFieldsInPregnancyInfos(request, pregnancyInfoList);
        }
        return pregnancyInfoList;
    }

    /**
     * Enriches pregnancyInfos with PNC-mother JSON fields (`pncIllness`, `highRiskMother`, `gapsInPnc`)
     * from main PNC observations so mobile receives them under pregnancyInfos (not member assessments).
     */
    private void enrichPncMotherJsonFieldsInPregnancyInfos(RequestDTO request, List<PregnancyInfo> pregnancyInfos) {
        if (!isValidPncMotherEnrichmentInput(request, pregnancyInfos)) {
            return;
        }
        Map<String, PregnancyInfo> byMemberEpisode = new HashMap<>();
        Map<String, PregnancyInfo> latestByMember = new HashMap<>();
        indexPregnancyInfosByMemberAndEpisode(pregnancyInfos, byMemberEpisode, latestByMember);
        if (byMemberEpisode.isEmpty()) {
            return;
        }
        // Shared cache of main PNC observation per encounter id. Populated by processPncMotherEncounters
        // and reused by fillMissingPncFieldsFromLatestEncounters so the fallback path does not refetch
        // observations already loaded during the sync-time-filtered pass.
        Map<String, Observation> mainPncByEncounterId = new HashMap<>();
        // Member-scoped PNC_MOTHER search (chunked) instead of a village-wide Encounter
        // query with _revinclude/_include. Village-wide scans were the fetch-synced-data
        // timeout hotspot for SKs with many villages.
        Bundle encounterBundle = fetchPncMotherEncountersForMembers(
                new ArrayList<>(latestByMember.keySet()), request);
        processPncMotherEncounters(encounterBundle, byMemberEpisode, latestByMember, mainPncByEncounterId);
        fillMissingPncFieldsFromLatestEncounters(latestByMember, mainPncByEncounterId);
    }

    /**
     * For each member whose latest PregnancyInfo still has all three PNC fields null after
     * sync-time-filtered enrichment, resolves the most recent PNC_MOTHER encounter (without
     * sync-time restriction) and applies its pncIllness / highRiskMother / gapsInPnc components.
     * <p>
     * This fallback is for members with <em>no</em> matching encounter in the sync window (or no
     * main PNC observation on those encounters). It does not restore truncated window visits:
     * it ignores last/current sync time and only fills the latest pregnancy when all three
     * fields are still null. Sync-window multi-visit completeness comes from next-link paging
     * in {@link #fetchPncMotherEncountersForMembers}.
     * </p>
     */
    private void fillMissingPncFieldsFromLatestEncounters(Map<String, PregnancyInfo> latestByMember,
                                                          Map<String, Observation> mainPncByEncounterId) {
        List<String> memberIdsWithMissingPnc = latestByMember.entrySet().stream()
                .filter(e -> isPncFieldsMissing(e.getValue()))
                .map(Map.Entry::getKey)
                .toList();
        if (memberIdsWithMissingPnc.isEmpty()) {
            return;
        }
        Map<String, Encounter> latestEncounterByMember = fetchLatestPncMotherEncounterPerMember(memberIdsWithMissingPnc);
        if (latestEncounterByMember.isEmpty()) {
            return;
        }
        List<String> encounterIds = latestEncounterByMember.values().stream()
                .map(Encounter::getIdPart)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();
        List<String> missingFromCache = encounterIds.stream()
                .filter(id -> !mainPncByEncounterId.containsKey(id))
                .toList();
        if (!missingFromCache.isEmpty()) {
            mainPncByEncounterId.putAll(getMainPncObservationsByEncounterIds(missingFromCache));
        }
        latestEncounterByMember.forEach((memberId, encounter) -> {
            PregnancyInfo target = latestByMember.get(memberId);
            Observation observation = mainPncByEncounterId.get(encounter.getIdPart());
            if (target != null && observation != null) {
                applyPncMotherJsonComponents(observation, target);
            }
        });
    }

    private static boolean isPncFieldsMissing(PregnancyInfo pi) {
        return pi != null
                && pi.getPncIllness() == null
                && pi.getHighRiskMother() == null
                && pi.getGapsInPnc() == null;
    }

    /**
     * Fetches the latest PNC_MOTHER {@link Encounter} per member using chunked
     * {@code participant=RelatedPerson/a,RelatedPerson/b,...} searches to bound URL length while
     * replacing the previous one-request-per-member loop.
     */
    private Map<String, Encounter> fetchLatestPncMotherEncounterPerMember(List<String> memberIds) {
        Map<String, Encounter> latestByMember = new HashMap<>();
        for (int i = 0; i < memberIds.size(); i += PNC_FALLBACK_MEMBER_BATCH_SIZE) {
            int end = Math.min(i + PNC_FALLBACK_MEMBER_BATCH_SIZE, memberIds.size());
            List<String> chunk = memberIds.subList(i, end);
            accumulateLatestPncMotherEncountersForChunk(chunk, latestByMember);
        }
        return latestByMember;
    }

    private void accumulateLatestPncMotherEncountersForChunk(List<String> chunk,
                                                             Map<String, Encounter> latestByMember) {
        String participantRefs = buildRelatedPersonParticipantRefs(chunk);
        String url = String.format(Constants.PNC_MOTHER_ENCOUNTERS_BY_MEMBERS_QUERY,
                FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL,
                Constants.PNC_MOTHER,
                participantRefs,
                chunk.size() * PNC_FALLBACK_ENCOUNTERS_PER_MEMBER);
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(url);
        if (bundle == null || bundle.getEntry() == null) {
            return;
        }
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (entry.getResource() instanceof Encounter encounter) {
                String memberId = extractRelatedPersonId(encounter);
                if (StringUtils.isNotBlank(memberId)) {
                    Encounter existing = latestByMember.get(memberId);
                    if (existing == null || isNewerEncounter(encounter, existing)) {
                        latestByMember.put(memberId, encounter);
                    }
                }
            }
        }
    }

    private static boolean isNewerEncounter(Encounter candidate, Encounter existing) {
        return encounterPeriodStartMillis(candidate) > encounterPeriodStartMillis(existing);
    }

    private static long encounterPeriodStartMillis(Encounter encounter) {
        if (encounter != null && encounter.hasPeriod() && encounter.getPeriod().hasStart()) {
            return encounter.getPeriod().getStart().getTime();
        }
        return 0L;
    }

    private boolean isValidPncMotherEnrichmentInput(RequestDTO request, List<PregnancyInfo> pregnancyInfos) {
        return pregnancyInfos != null && !pregnancyInfos.isEmpty()
                && request != null
                && request.getVillageIds() != null
                && !request.getVillageIds().isEmpty();
    }

    private void indexPregnancyInfosByMemberAndEpisode(List<PregnancyInfo> pregnancyInfos,
                                                       Map<String, PregnancyInfo> byMemberEpisode,
                                                       Map<String, PregnancyInfo> latestByMember) {
        for (PregnancyInfo pi : pregnancyInfos) {
            if (pi == null || StringUtils.isBlank(pi.getHouseholdMemberId())) {
                continue;
            }
            String memberId = pi.getHouseholdMemberId();
            String episode = pi.getPregnancyEpisodeId() == null ? "" : pi.getPregnancyEpisodeId();
            byMemberEpisode.put(memberId + "::" + episode, pi);
            PregnancyInfo current = latestByMember.get(memberId);
            if (current == null || comparePregnancyByRecency(pi, current) > 0) {
                latestByMember.put(memberId, pi);
            }
        }
    }

    /**
     * Loads PNC_MOTHER encounters for the given members using chunked
     * {@code participant=RelatedPerson/a,...} searches (and optional sync-time filters).
     * Each chunk follows FHIR {@code next} links so {@code _count} is a page size, not a hard
     * cap — a 25-member batch can exceed {@code chunkSize × 10} matching encounters in the
     * window, and HAPI may also return fewer than requested.
     * Replaces the previous village-wide {@link Constants#ENCOUNTER_BY_VILLAGE_QUERY} which
     * pulled every encounter in the village set plus ServiceRequest/_include participant.
     */
    private Bundle fetchPncMotherEncountersForMembers(List<String> memberIds, RequestDTO request) {
        Bundle merged = new Bundle();
        if (memberIds == null || memberIds.isEmpty()) {
            return merged;
        }
        Date lastSyncTime = request == null ? null : request.getLastSyncTime();
        Date currentSyncTime = request == null ? null : request.getCurrentSyncTime();
        for (int i = 0; i < memberIds.size(); i += PNC_FALLBACK_MEMBER_BATCH_SIZE) {
            int end = Math.min(i + PNC_FALLBACK_MEMBER_BATCH_SIZE, memberIds.size());
            List<String> chunk = memberIds.subList(i, end);
            String url = String.format(Constants.PNC_MOTHER_ENCOUNTERS_BY_MEMBERS_QUERY,
                    FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL,
                    Constants.PNC_MOTHER,
                    buildRelatedPersonParticipantRefs(chunk),
                    chunk.size() * PNC_SYNC_ENCOUNTERS_PER_MEMBER);
            url = appendSyncTimeFilters(url, lastSyncTime, currentSyncTime);
            collectPncMotherEncounterPages(url, merged);
        }
        return merged;
    }

    /**
     * Exhausts one PNC_MOTHER search by following {@link RestApiUtil#getNextPage(Bundle)} until
     * there is no next link (or an empty page). Prefer next-links over raising {@code _count}.
     */
    private void collectPncMotherEncounterPages(String url, Bundle merged) {
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(url);
        while (bundle != null && bundle.hasEntry()) {
            addBundleEntries(bundle, merged);
            bundle = restApiUtil.getNextPage(bundle);
        }
    }

    private static void addBundleEntries(Bundle source, Bundle target) {
        if (source != null && source.hasEntry()) {
            source.getEntry().forEach(target::addEntry);
        }
    }

    /**
     * Loads main PNC observations for all PNC_MOTHER encounters in the bundle in a single batched search
     * ({@link #getMainPncObservationsByEncounterIds}) and copies their JSON components onto the matching
     * {@link PregnancyInfo}. The loaded observations are exposed via {@code mainPncByEncounterId} so the
     * fallback pass ({@link #fillMissingPncFieldsFromLatestEncounters}) can reuse them without refetching.
     */
    private void processPncMotherEncounters(Bundle encounterBundle, Map<String, PregnancyInfo> byMemberEpisode,
                                            Map<String, PregnancyInfo> latestByMember,
                                            Map<String, Observation> mainPncByEncounterId) {
        if (encounterBundle == null || encounterBundle.getEntry() == null || encounterBundle.getEntry().isEmpty()) {
            return;
        }
        List<Encounter> pncMotherEncounters = new ArrayList<>();
        for (Bundle.BundleEntryComponent entry : encounterBundle.getEntry()) {
            Encounter encounter = getPncMotherEncounter(entry);
            if (encounter != null) {
                pncMotherEncounters.add(encounter);
            }
        }
        if (pncMotherEncounters.isEmpty()) {
            return;
        }
        List<String> encounterIdParts = pncMotherEncounters.stream()
                .map(Encounter::getIdPart)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();
        mainPncByEncounterId.putAll(getMainPncObservationsByEncounterIds(encounterIdParts));
        for (Encounter encounter : pncMotherEncounters) {
            PregnancyInfo target = resolvePregnancyInfoTarget(encounter, byMemberEpisode, latestByMember);
            if (target == null) {
                continue;
            }
            Observation pncObservation = mainPncByEncounterId.get(encounter.getIdPart());
            if (pncObservation != null) {
                applyPncMotherJsonComponents(pncObservation, target);
            }
        }
    }

    private Encounter getPncMotherEncounter(Bundle.BundleEntryComponent entry) {
        if (!(entry.getResource() instanceof Encounter encounter)) {
            return null;
        }
        if (!Constants.PNC_MOTHER.equals(extractEncounterType(encounter))) {
            return null;
        }
        return encounter;
    }

    private PregnancyInfo resolvePregnancyInfoTarget(Encounter encounter, Map<String, PregnancyInfo> byMemberEpisode,
                                                     Map<String, PregnancyInfo> latestByMember) {
        String memberId = extractRelatedPersonId(encounter);
        if (StringUtils.isBlank(memberId)) {
            return null;
        }
        String episodeId = extractEpisodeId(encounter);
        PregnancyInfo target = byMemberEpisode.get(memberId + "::" + (episodeId == null ? "" : episodeId));
        if (target != null) {
            return target;
        }
        return latestByMember.get(memberId);
    }

    /**
     * Loads the "main" PNC mother {@link Observation} per encounter id with a small number of batched FHIR searches
     * ({@code encounter=Encounter/a,Encounter/b,...}) instead of one request per encounter.
     */
    private Map<String, Observation> getMainPncObservationsByEncounterIds(List<String> encounterIdParts) {
        Map<String, Observation> result = new HashMap<>();
        if (encounterIdParts == null || encounterIdParts.isEmpty()) {
            return result;
        }
        List<String> distinctIds = encounterIdParts.stream()
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();
        for (int i = 0; i < distinctIds.size(); i += PNC_MAIN_OBSERVATION_ENCOUNTER_BATCH_SIZE) {
            int end = Math.min(i + PNC_MAIN_OBSERVATION_ENCOUNTER_BATCH_SIZE, distinctIds.size());
            mergeMainPncObservationsFromChunk(distinctIds.subList(i, end), result);
        }
        return result;
    }

    private void mergeMainPncObservationsFromChunk(List<String> chunk, Map<String, Observation> result) {
        String encounterRefs = chunk.stream()
                .map(id -> StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH, id))
                .collect(Collectors.joining(Constants.COMMA));
        String url = String.format(Constants.GET_OBSERVATION_BY_ENCOUNTER_REFS, encounterRefs);
        Bundle obsBundle = restApiUtil.getAllPagesForCurrentUser(url);
        if (obsBundle == null || obsBundle.getEntry() == null) {
            return;
        }
        for (Bundle.BundleEntryComponent entry : obsBundle.getEntry()) {
            putMainPncObservationFromBundleEntry(entry, result);
        }
    }

    private void putMainPncObservationFromBundleEntry(Bundle.BundleEntryComponent entry,
                                                      Map<String, Observation> result) {
        if (!(entry.getResource() instanceof Observation observation)) {
            return;
        }
        if (!observation.hasEncounter() || !observation.getEncounter().hasReference()) {
            return;
        }
        String encId = observation.getEncounter().getReferenceElement().getIdPart();
        if (StringUtils.isBlank(encId) || result.containsKey(encId) || !isMainPncMotherObservation(observation)) {
            return;
        }
        result.put(encId, observation);
    }

    private boolean isMainPncMotherObservation(Observation observation) {
        boolean isMainPncByIdentifier = observation.getIdentifier().stream()
                .anyMatch(id -> FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(id.getSystem())
                        && Constants.PNC.equals(id.getValue()));
        return isMainPncByIdentifier || (observation.hasCode() && Constants.PNC.equals(observation.getCode().getText()));
    }

    private void applyPncMotherJsonComponents(Observation observation, PregnancyInfo pregnancyInfo) {
        for (Observation.ObservationComponentComponent component : observation.getComponent()) {
            String componentCode = getPncComponentCode(component);
            String raw = getObservationComponentRawValue(component);
            if (componentCode != null && StringUtils.isNotBlank(raw)) {
                applyPncMotherJsonComponentValue(componentCode, raw, pregnancyInfo);
            }
        }
    }

    private String getPncComponentCode(Observation.ObservationComponentComponent component) {
        if (component == null || !component.hasCode()) {
            return null;
        }
        return component.getCode().getText();
    }

    private void applyPncMotherJsonComponentValue(String componentCode, String raw, PregnancyInfo pregnancyInfo) {
        switch (componentCode) {
            case Constants.PNC_COMPONENT_PNC_ILLNESS -> pregnancyInfo.setPncIllness(raw);
            case Constants.PNC_COMPONENT_MOTHER_RISKS -> pregnancyInfo.setHighRiskMother(raw);
            case Constants.PNC_COMPONENT_PNC_GAPS -> pregnancyInfo.setGapsInPnc(raw);
            default -> {
                // ignore non-PNC mother JSON component codes
            }
        }
    }

    private String getObservationComponentRawValue(Observation.ObservationComponentComponent component) {
        if (component == null || !component.hasValue()) {
            return null;
        }
        if (component.hasValueStringType()) {
            return component.getValueStringType().getValue();
        }
        if (component.hasValueCodeableConcept() && component.getValueCodeableConcept().hasText()) {
            return component.getValueCodeableConcept().getText();
        }
        return null;
    }

    /**
     * {@inheritDoc}
     */
    public PregnancyDetailsDTO getLatestPregnancyDetails(RequestDTO request) {
        PregnancyDetailsDTO pregnancyDetails = new PregnancyDetailsDTO();
        Bundle bundle = getLatestANCMedicalReview(restApiUtil, request.getPatientReference());
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (ResourceType.Observation.equals(entry.getResource().getResourceType())) {
                Observation observation = (Observation) entry.getResource();
                if (Constants.PREGNANCY_ANC_MEDICAL_REVIEW.equals(observation.getCode().getText())
                                   || Constants.HIV_MEDICAL_REVIEW.equals(observation.getCode().getText())) {
                    observation.getComponent().forEach(component -> {
                        String componentText = component.getCode().getText();
                        switch (componentText) {
                            case Constants.BMI:
                                pregnancyDetails.setBmi(component.getValueQuantity().getValue().doubleValue());
                                break;
                            case Constants.LAST_MENSTRUAL_PERIOD:
                                pregnancyDetails.setLastMenstrualPeriod(component.getValueDateTimeType().getValue());
                                break;
                            case Constants.ESTIMATED_DELIVERY_DATE:
                                pregnancyDetails.setEstimatedDeliveryDate(component.getValueDateTimeType().getValue());
                                break;
                            case Constants.GESTATIONAL_AGE:
                                pregnancyDetails.setGestationalAge(String.valueOf(component.getValueQuantity()
                                        .getValue()));
                                break;
                            case Constants.NO_OF_FETUS:
                                pregnancyDetails.setNoOfFetus(String.valueOf(component.getValueQuantity().getValue()));
                                break;
                            case Constants.GRAVIDA:
                                pregnancyDetails.setGravida(String.valueOf(component.getValueQuantity().getValue()));
                                break;
                            case Constants.PARITY:
                                pregnancyDetails.setParity(String.valueOf(component.getValueQuantity().getValue()));
                                break;
                            case Constants.PATIENT_BLOOD_GROUP:
                                pregnancyDetails.setPatientBloodGroup(component.getValueCodeableConcept().getText());
                                break;
                        }
                    });
                } else if (Constants.PREGNANCY_HISTORY.equals(observation.getCode().getText())) {
                    observation.getComponent().forEach(component -> {
                        pregnancyDetails.getPregnancyHistory().add(fhirUtils.getText(component.getCode().getText()));
                    });
                    if (!observation.getNote().isEmpty()) {
                        pregnancyDetails.setPregnancyHistoryNotes(observation.getNote().getFirst().getText());
                    }
                }
            }
        }
        return pregnancyDetails;
    }

    /**
     * Get latest ANC medical review details
     *
     * @param restApiUtil       RestApiUtil instance
     * @param patientReference  Patient reference
     * @return Bundle containing the latest ANC medical review details
     */
    private Bundle getLatestANCMedicalReview(RestApiUtil restApiUtil, String patientReference) {
        String[] encounterTypes = {Constants.EMTCT_HIV_MEDICAL_REVIEW,
                Constants.PREGNANCY_ANC_MEDICAL_REVIEW
        };
        for (String encounterType : encounterTypes) {
            String url = String.format(Constants.GET_LATEST_ANC_MEDICAL_REVIEW_DETAILS,
                    FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL,
                    encounterType,
                    FhirIdentifierConstants.VISIT_NUMBER_SYSTEM_URL,
                    Constants.ONE,
                    patientReference);

            Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(url);

            if (!bundle.getEntry().isEmpty()) {
                return bundle;
            }
        }
        return new Bundle();
    }

    /**
     * Get patient vitals information from member
     *
     * @param request - request data
     * @return Pregnancy Info map
     */
    public PregnancyInfo getPatientVitals(RequestDTO request) {
        Map<String, PregnancyInfo> pregnancyInfo = getPrimaryPregnancyInfoFromPatientVitals(List.of(request.getMemberId()));
        return pregnancyInfo.get(request.getMemberId());
    }

    /**
     * Get pregnancy information from patient vital observations, grouped by pregnancy episode.
     * Returns one PregnancyInfo per (memberId, pregnancyEpisodeId). Legacy observations without
     * pregnancyEpisodeId are grouped under empty string.
     *
     * @param memberIds List of member Ids
     * @return Map of memberId to list of PregnancyInfo (one per pregnancy episode)
     */
    @Override
    public Map<String, List<PregnancyInfo>> getPregnancyInfoFromPatientVitals(List<String> memberIds) {
        return getPregnancyInfoFromPatientVitals(memberIds, null);
    }

    /**
     * Same as {@link #getPregnancyInfoFromPatientVitals(List)}, but scoped to {@code districtCode}
     * when non-blank - for callers whose own ambient user context has no resolvable district (e.g.
     * the offline-sync JOB_USER account), but who already resolved one from the write's own
     * provenance. Not exposed on {@link PatientService} - only used as a same-class helper by
     * {@link #createReferralTicket} today.
     */
    private Map<String, List<PregnancyInfo>> getPregnancyInfoFromPatientVitals(List<String> memberIds, String districtCode) {
        Map<String, Map<String, PregnancyInfo>> memberEpisodeMap = new HashMap<>();
        memberIds.forEach(memberId -> memberEpisodeMap.put(memberId, new HashMap<>()));
        getRmnchPatientVitalObservations(memberIds, districtCode)
                .forEach(observation -> processObservationForPregnancyInfo(observation, memberEpisodeMap));
        applyAncWeightFromEncounters(toPerformerReferences(memberIds), memberEpisodeMap, districtCode);
        fillMissingAncVisitNoFromFinalObservations(memberEpisodeMap, districtCode);
        Map<String, List<PregnancyInfo>> result = new HashMap<>();
        memberEpisodeMap.forEach((memberId, episodeMap) ->
                result.put(memberId, new ArrayList<>(episodeMap.values())));
        return result;
    }

    private void processObservationForPregnancyInfo(Observation observation,
                                                     Map<String, Map<String, PregnancyInfo>> memberEpisodeMap) {
        String memberId = fhirUtils.getIdFromReference(observation.getPerformer().getFirst().getReference());
        String episodeId = extractPregnancyEpisodeIdentifierFromObservation(observation);
        PregnancyInfo pregnancyInfo = getOrCreatePregnancyInfo(memberEpisodeMap, memberId, episodeId);
        updatePregnancyInfoStartEndDates(pregnancyInfo, observation);
        applyObservationToPregnancyInfo(observation, pregnancyInfo);
    }

    /**
     * After preliminary observations are processed, ancVisitNo may be null for episodes whose
     * ANC_VISIT_NUMBER observation was marked FINAL by closeAncDetails (e.g. after a
     * pregnancyOutcome assessment). This method queries the FINAL ANC_VISIT_NUMBER observation
     * for those episodes and applies the value so the field is not lost on fetch-synced-data.
     * Scoped to {@code districtCode} when non-blank.
     * <p>
     * Issues a small number of batched FHIR searches with a comma-separated
     * {@code performer=RelatedPerson/a,RelatedPerson/b,...} list (chunked by
     * {@link #ANC_FINAL_PERFORMER_BATCH_SIZE} to bound URL length) instead of one request per
     * member, matching observations to pregnancy episodes client-side via the performer reference
     * and (when available) the pregnancy-episode identifier.
     * </p>
     */
    private void fillMissingAncVisitNoFromFinalObservations(Map<String, Map<String, PregnancyInfo>> memberEpisodeMap,
                                                             String districtCode) {
        List<Map.Entry<String, Map<String, PregnancyInfo>>> membersWithMissing = memberEpisodeMap.entrySet().stream()
                .filter(entry -> hasAnyMissingAncVisitNo(entry.getValue()))
                .toList();
        if (membersWithMissing.isEmpty()) {
            return;
        }
        for (int i = 0; i < membersWithMissing.size(); i += ANC_FINAL_PERFORMER_BATCH_SIZE) {
            int end = Math.min(i + ANC_FINAL_PERFORMER_BATCH_SIZE, membersWithMissing.size());
            applyFinalAncVisitNumbersForMemberChunk(membersWithMissing.subList(i, end), districtCode);
        }
    }

    private static boolean hasAnyMissingAncVisitNo(Map<String, PregnancyInfo> episodeMap) {
        if (episodeMap == null || episodeMap.isEmpty()) {
            return false;
        }
        return episodeMap.values().stream().anyMatch(pi -> pi != null && pi.getAncVisitNo() == null);
    }

    /**
     * Applies FINAL ANC visit numbers for a chunk of members, scoped to {@code districtCode} when
     * non-blank.
     */
    private void applyFinalAncVisitNumbersForMemberChunk(
            List<Map.Entry<String, Map<String, PregnancyInfo>>> chunk, String districtCode) {
        String performerRefs = chunk.stream()
                .map(entry -> StringUtil.concatString(
                        String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, entry.getKey()))
                .collect(Collectors.joining(Constants.COMMA));
        // Allow a generous per-member padding so multiple episodes per member can be returned in one response
        // without paging; small multiplier keeps the total result size bounded.
        String url = String.format(Constants.PATIENT_BASIC_DETAILS_FINAL_PARAMS,
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                Constants.PATIENT_VITAL_INFORMATION,
                Constants.ANC_VISIT_NUMBER,
                performerRefs) + "&_count=" + (chunk.size() * ANC_FINAL_OBSERVATIONS_PER_MEMBER);
        Bundle finalBundle = StringUtils.isBlank(districtCode) ? restApiUtil.getBatchRequestForCurrentUser(url)
                : restApiUtil.getBatchRequest(url, districtCode);
        if (finalBundle == null || finalBundle.getEntry() == null) {
            return;
        }
        Map<String, List<Observation>> finalObservationsByMember = groupFinalAncVisitNumberObservationsByMember(finalBundle);
        for (Map.Entry<String, Map<String, PregnancyInfo>> memberEntry : chunk) {
            List<Observation> memberObservations = finalObservationsByMember.getOrDefault(memberEntry.getKey(), List.of());
            if (memberObservations.isEmpty()) {
                continue;
            }
            for (Map.Entry<String, PregnancyInfo> episodeEntry : memberEntry.getValue().entrySet()) {
                applyBestFinalAncVisitNumberIfStillMissing(episodeEntry, memberObservations);
            }
        }
    }

    private Map<String, List<Observation>> groupFinalAncVisitNumberObservationsByMember(Bundle finalBundle) {
        Map<String, List<Observation>> byMember = new HashMap<>();
        for (Bundle.BundleEntryComponent entry : finalBundle.getEntry()) {
            if (entry.getResource() instanceof Observation observation && !observation.getPerformer().isEmpty()) {
                String memberId = fhirUtils.getIdFromReference(observation.getPerformer().getFirst().getReference());
                if (StringUtils.isNotBlank(memberId)) {
                    byMember.computeIfAbsent(memberId, key -> new ArrayList<>()).add(observation);
                }
            }
        }
        return byMember;
    }

    private void applyBestFinalAncVisitNumberIfStillMissing(Map.Entry<String, PregnancyInfo> episodeEntry,
                                                            List<Observation> finalObservations) {
        PregnancyInfo pregnancyInfo = episodeEntry.getValue();
        if (pregnancyInfo.getAncVisitNo() != null) {
            return;
        }
        Observation best = selectBestFinalAncVisitNumberObservation(finalObservations, episodeEntry.getKey());
        if (best != null) {
            applyAncVisitNumberObservation(best, pregnancyInfo);
        }
    }

    private Observation selectBestFinalAncVisitNumberObservation(List<Observation> finals, String targetEpisodeId) {
        return finals.stream()
                .filter(o -> matchesEpisodeForFinalAncVisitBackfill(o, targetEpisodeId))
                .max(Comparator.comparing(this::getObservationEffectiveDate,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .orElse(null);
    }

    private static String extractPregnancyEpisodeIdentifierFromObservation(Observation observation) {
        if (observation == null || !observation.hasIdentifier()) {
            return "";
        }
        return observation.getIdentifier().stream()
                .filter(id -> FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL.equals(id.getSystem()))
                .map(Identifier::getValue)
                .findFirst()
                .orElse("");
    }

    private static boolean matchesEpisodeForFinalAncVisitBackfill(Observation observation, String targetEpisodeId) {
        String obsEpisode = extractPregnancyEpisodeIdentifierFromObservation(observation);
        if (StringUtils.isNotBlank(targetEpisodeId)) {
            return targetEpisodeId.equals(obsEpisode);
        }
        return StringUtils.isBlank(obsEpisode);
    }

    private PregnancyInfo getOrCreatePregnancyInfo(Map<String, Map<String, PregnancyInfo>> memberEpisodeMap,
                                                   String memberId, String episodeId) {
        Map<String, PregnancyInfo> episodeMap = memberEpisodeMap.computeIfAbsent(memberId, k -> new HashMap<>());
        return episodeMap.computeIfAbsent(episodeId, k -> {
            PregnancyInfo pi = new PregnancyInfo();
            pi.setPregnancyEpisodeId(k.isEmpty() ? null : k);
            return pi;
        });
    }

    /**
     * Updates pregnancy episode start/end from observation effective date.
     * Uses effectiveDateTime when present; otherwise effectivePeriod.start. Existing behavior unchanged.
     */
    private void updatePregnancyInfoStartEndDates(PregnancyInfo pregnancyInfo, Observation observation) {
        Date effectiveDate = getObservationEffectiveDate(observation);
        if (effectiveDate == null) {
            return;
        }
        if (pregnancyInfo.getStartAt() == null || effectiveDate.before(pregnancyInfo.getStartAt())) {
            pregnancyInfo.setStartAt(effectiveDate);
        }
        if (pregnancyInfo.getEndAt() == null || effectiveDate.after(pregnancyInfo.getEndAt())) {
            pregnancyInfo.setEndAt(effectiveDate);
        }
    }

    /**
     * Returns the effective date of an observation from effectiveDateTime or effectivePeriod.start.
     * Preserves same result as prior use of getEffectiveDateTimeType() when effectiveDateTime is present.
     */
    private Date getObservationEffectiveDate(Observation observation) {
        if (observation == null) {
            return null;
        }
        if (observation.hasEffectiveDateTimeType()) {
            return observation.getEffectiveDateTimeType().getValue();
        }
        if (observation.hasEffectivePeriod() && observation.getEffectivePeriod().hasStart()) {
            return observation.getEffectivePeriod().getStart();
        }
        return null;
    }

    private void applyObservationToPregnancyInfo(Observation observation, PregnancyInfo pregnancyInfo) {
        String observationCode = observation.getCode().getText();
        switch (observationCode) {
            case Constants.ANC_VISIT_NUMBER -> applyAncVisitNumberObservation(observation, pregnancyInfo);
            case Constants.WEIGHT -> applyWeightObservation(observation, pregnancyInfo);
            case Constants.LAST_MENSTRUAL_PERIOD ->
                    pregnancyInfo.setLastMenstrualPeriod(observation.getValueDateTimeType().getValue());
            case Constants.ESTIMATED_DELIVERY_DATE ->
                    pregnancyInfo.setEstimatedDeliveryDate(observation.getValueDateTimeType().getValue());
            case Constants.PNC_VISIT_NUMBER ->
                    pregnancyInfo.setPncVisitNo(observation.getValueIntegerType().getValue());
            case Constants.DATE_OF_DELIVERY -> applyDateOfDeliveryObservation(observation, pregnancyInfo);
            case Constants.PNC_CREATED_DATE ->
                    pregnancyInfo.setPncCreatedDate(observation.getValueDateTimeType().getValue());
            case Constants.NO_OF_NEONATES ->
                    pregnancyInfo.setNoOfNeonates(observation.getValueIntegerType().getValue());
            case Constants.NEONATE_OUTCOME ->
                    pregnancyInfo.setNeonateOutcome(observation.getValueStringType().getValue());
            case Constants.NEONATE_PATIENT_ID ->
                    pregnancyInfo.setNeonatePatientId(observation.getValueStringType().getValue());
            case Constants.CHILDHOOD_VISIT_NUMBER ->
                    pregnancyInfo.setChildVisitNo(observation.getValueIntegerType().getValue());
            case Constants.PREGNANCY_ANC_MEDICAL_REVIEW ->
                    pregnancyInfo.setAncMedicalReviewVisitNo(observation.getValueIntegerType().getValue());
            case Constants.PNC_MOTHER_MEDICAL_REVIEW ->
                    pregnancyInfo.setPncMotherMedicalReviewVisitNo(observation.getValueIntegerType().getValue());
            case Constants.NEONATE_DEATH_RECORDED_BY_PHU ->
                    pregnancyInfo.setIsNeonateDeathRecordedByPHU(observation.getValueBooleanType().getValue());
            case Constants.GESTATIONAL_AGE ->
                    pregnancyInfo.setGestationalAge(observation.getValueIntegerType().getValue());
            case Constants.GRAVIDA -> applyGravidaObservation(observation, pregnancyInfo);
            case Constants.PARITY -> applyParityObservation(observation, pregnancyInfo);
            case Constants.NUMBER_OF_LIVING_CHILDREN -> applyNumberOfLivingChildrenObservation(observation, pregnancyInfo);
            case Constants.AGE_OF_LAST_CHILD -> applyAgeOfLastChildObservation(observation, pregnancyInfo);
            case Constants.PREVIOUS_PREGNANCY_COMPLICATIONS ->
                    setPregnancyInfoStringFromObservation(observation, pregnancyInfo::setPreviousPregnancyComplications);
            case Constants.PREGNANT_WOMAN_EXISTING_ILLNESS ->
                    setPregnancyInfoStringFromObservation(observation, pregnancyInfo::setPregnantWomanExistingIllness);
            case Constants.PREGNANT_WOMAN_ON_TREATMENT ->
                    setPregnancyInfoStringFromObservation(observation, pregnancyInfo::setPregnantWomanOnTreatment);
            case Constants.HIGH_RISK_PREGNANT_WOMAN ->
                    setPregnancyInfoStringFromObservation(observation, pregnancyInfo::setHighRiskPregnantWoman);
            case Constants.GAPS_IN_ANC ->
                    setPregnancyInfoStringFromObservation(observation, pregnancyInfo::setGapsInAnc);
            case Constants.COMPLICATIONS_DURING_DELIVERY ->
                    setPregnancyInfoStringFromObservation(observation, pregnancyInfo::setComplicationsDuringDelivery);
            case Constants.TYPE_OF_ABORTION -> applyTypeOfAbortionObservation(observation, pregnancyInfo);
            case Constants.IS_DELIVERY_AT_HOME -> applyIsDeliveryAtHomeObservation(observation, pregnancyInfo);
            case Constants.NEONATE_HOUSEHOLD_MEMBER_LOCAL_ID ->
                    applyNeonateHouseholdMemberLocalIdObservation(observation, pregnancyInfo);
            default -> { /* Ignore unknown observation types not mapped to PregnancyInfo */ }
        }
    }

    private void applyWeightObservation(Observation observation, PregnancyInfo pregnancyInfo) {
        if (observation.hasValueQuantity() && observation.getValueQuantity().hasValue()) {
            double value = observation.getValueQuantity().getValue().doubleValue();
            pregnancyInfo.setWeight(value);
            pregnancyInfo.setAncWeight(value);
        }
    }

    /**
     * Multiple ANC_VISIT_NUMBER observations (one per visit) fold into this single per-episode
     * field, and the underlying FHIR fetch carries no {@code _sort} - so observations can arrive
     * in any order, not chronological. Gate the overwrite on effective date (mirroring
     * {@code ancVisitDate}'s own comparison) instead of taking whichever observation is processed
     * last, otherwise an earlier visit's number can clobber a later one's (UHIS-2484).
     */
    private void applyAncVisitNumberObservation(Observation observation, PregnancyInfo pregnancyInfo) {
        Date effectiveDate = getObservationEffectiveDate(observation);
        if (effectiveDate == null) {
            effectiveDate = pregnancyInfo.getEndAt() != null ? pregnancyInfo.getEndAt() : pregnancyInfo.getStartAt();
        }
        boolean isLatestSoFar = effectiveDate != null
                && (pregnancyInfo.getAncVisitDate() == null || effectiveDate.after(pregnancyInfo.getAncVisitDate()));
        if (observation.hasValueIntegerType() && (isLatestSoFar || pregnancyInfo.getAncVisitNo() == null)) {
            pregnancyInfo.setAncVisitNo(observation.getValueIntegerType().getValue());
        }
        if (isLatestSoFar) {
            pregnancyInfo.setAncVisitDate(effectiveDate);
        }
    }

    private void applyDateOfDeliveryObservation(Observation observation, PregnancyInfo pregnancyInfo) {
        String type = Objects.toString(
                FhirAttributes.getString(observation, FhirAttribute.OBSERVATION_ENCOUNTER_TYPE), Constants.EMPTY_SPACE);
        pregnancyInfo.setIsDeliveryAtHome(Constants.ASSESSMENT.equals(type));
        pregnancyInfo.setDateOfDelivery(observation.getValueDateTimeType().getValue());
    }

    private void applyGravidaObservation(Observation observation, PregnancyInfo pregnancyInfo) {
        Integer gravida = getIntegerFromObservation(observation);
        if (gravida != null) {
            pregnancyInfo.setGravida(gravida);
        }
    }

    private void applyParityObservation(Observation observation, PregnancyInfo pregnancyInfo) {
        Integer parity = getIntegerFromObservation(observation);
        if (parity != null) {
            pregnancyInfo.setParity(parity);
        }
    }

    private void applyNumberOfLivingChildrenObservation(Observation observation, PregnancyInfo pregnancyInfo) {
        Integer value = getIntegerFromObservation(observation);
        if (value != null) {
            pregnancyInfo.setNumberOfLivingChildren(value);
        }
    }

    private void applyAgeOfLastChildObservation(Observation observation, PregnancyInfo pregnancyInfo) {
        if (observation.hasValueDateTimeType()) {
            pregnancyInfo.setAgeOfLastChild(observation.getValueDateTimeType().getValue());
        }
    }

    private void applyTypeOfAbortionObservation(Observation observation, PregnancyInfo pregnancyInfo) {
        if (observation.hasValueStringType()) {
            pregnancyInfo.setTypeOfAbortion(observation.getValueStringType().getValue());
        }
    }

    private void applyIsDeliveryAtHomeObservation(Observation observation, PregnancyInfo pregnancyInfo) {
        if (observation.hasValueBooleanType()) {
            pregnancyInfo.setIsDeliveryAtHome(observation.getValueBooleanType().getValue());
        }
    }

    private void applyNeonateHouseholdMemberLocalIdObservation(Observation observation, PregnancyInfo pregnancyInfo) {
        if (observation.hasValueIntegerType()) {
            pregnancyInfo.setNeonateHouseholdMemberLocalId(
                    observation.getValueIntegerType().getValue().longValue());
        } else if (observation.hasValueStringType()) {
            try {
                pregnancyInfo.setNeonateHouseholdMemberLocalId(
                        Long.parseLong(observation.getValueStringType().getValue()));
            } catch (NumberFormatException _) {
                // ignore
            }
        }
    }

    /**
     * Gets primary (merged) pregnancy info per member for backward compatibility.
     * Picks the pregnancy with the most recent activity using startAt/endAt (encounter dates).
     * Uses endAt (last encounter) first, then startAt (first encounter) as fallback.
     * Works for all cases including abortion where dateOfDelivery is not available.
     */
    @Override
    public Map<String, PregnancyInfo> getPrimaryPregnancyInfoFromPatientVitals(List<String> memberIds) {
        return getPrimaryPregnancyInfoFromPatientVitals(memberIds, null);
    }

    /**
     * Same as {@link #getPrimaryPregnancyInfoFromPatientVitals(List)}, but scoped to
     * {@code districtCode} when non-blank - for callers whose own ambient user context has no
     * resolvable district (e.g. the offline-sync JOB_USER account), but who already resolved one
     * from the write's own provenance. Not exposed on {@link PatientService} - only used as a
     * same-class helper by {@link #createReferralTicket} today.
     */
    private Map<String, PregnancyInfo> getPrimaryPregnancyInfoFromPatientVitals(List<String> memberIds, String districtCode) {
        Map<String, List<PregnancyInfo>> byMember = getPregnancyInfoFromPatientVitals(memberIds, districtCode);
        Map<String, PregnancyInfo> result = new HashMap<>();
        byMember.forEach((memberId, list) ->
                result.put(memberId, list.isEmpty() ? new PregnancyInfo() : selectPrimaryPregnancy(list)));
        return result;
    }

    private PregnancyInfo selectPrimaryPregnancy(List<PregnancyInfo> list) {
        return list.stream()
                .max(this::comparePregnancyByRecency)
                .orElse(list.get(0));
    }

    private int comparePregnancyByRecency(PregnancyInfo a, PregnancyInfo b) {
        Date da = Objects.requireNonNullElse(a.getEndAt(), a.getStartAt());
        Date db = Objects.requireNonNullElse(b.getEndAt(), b.getStartAt());
        if (da == null && db == null) return 0;
        if (da == null) return -1;
        if (db == null) return 1;
        return da.compareTo(db);
    }

    /**
     * Extracts an integer from an Observation that may have valueIntegerType or valueStringType.
     *
     * @param observation the FHIR Observation
     * @return the integer value, or null if not present or not parseable
     */
    private Integer getIntegerFromObservation(Observation observation) {
        if (observation.hasValueIntegerType()) {
            return observation.getValueIntegerType().getValue();
        }
        if (observation.hasValueStringType()) {
            try {
                return Integer.parseInt(observation.getValueStringType().getValue());
            } catch (NumberFormatException _) {
                return null;
            }
        }
        return null;
    }

    private void setPregnancyInfoStringFromObservation(Observation observation,
                                                       java.util.function.Consumer<String> setter) {
        if (observation.hasValueCodeableConcept() && observation.getValueCodeableConcept().hasCoding()) {
            setter.accept(codingsToJson(observation.getValueCodeableConcept().getCoding()));
        } else if (observation.hasValueStringType()) {
            setter.accept(observation.getValueStringType().getValue());
        }
    }

    /**
     * Shared by {@link #setPregnancyInfoStringFromObservation} and
     * {@link #findObservationCodeableConceptListAsJson} so the CodeableConcept-list-to-JSON
     * serialization (display if present else code, blanks filtered) stays identical for both.
     */
    private List<String> codingsToDisplayOrCode(List<Coding> codings) {
        return codings.stream()
                .map(coding -> StringUtils.isNotBlank(coding.getDisplay()) ? coding.getDisplay() : coding.getCode())
                .filter(StringUtils::isNotBlank)
                .toList();
    }

    private String codingsToJson(List<Coding> codings) {
        try {
            return new ObjectMapper().writeValueAsString(codingsToDisplayOrCode(codings));
        } catch (JacksonException _) {
            throw new ServicesException(1005);
        }
    }

    private List<String> toPerformerReferences(List<String> memberIds) {
        return memberIds.stream().map(id ->
                StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, id)).toList();
    }

    /**
     * Fetches ANC encounters grouped by (memberId, episodeId), finds the latest encounter per episode,
     * then fetches ancMedicalHistoryPhysicalExamination observations for those encounters only
     * and extracts the weight component value. This ensures ancWeight is accurately tied to the
     * correct pregnancy episode. Scoped to {@code districtCode} when non-blank.
     */
    private void applyAncWeightFromEncounters(List<String> performers,
                                              Map<String, Map<String, PregnancyInfo>> memberEpisodeMap,
                                              String districtCode) {
        Bundle encounterBundle = fetchAncEncounters(performers, districtCode);
        if (!encounterBundle.hasEntry()) {
            return;
        }
        Map<String, String> latestEncIdByMemberEpisode = findLatestEncounterPerEpisode(encounterBundle);
        if (latestEncIdByMemberEpisode.isEmpty()) {
            return;
        }
        Set<String> latestEncounterIds = new HashSet<>(latestEncIdByMemberEpisode.values());
        Map<String, Double> weightByEncounterId = fetchAncWeightsByEncounterIds(latestEncounterIds, districtCode);
        applyEncounterWeightsToPregnancyInfos(latestEncIdByMemberEpisode, weightByEncounterId, memberEpisodeMap);
    }

    /**
     * ANC encounters for the given RelatedPerson performers, chunked to bound URL length
     * and scoped to {@code districtCode} when non-blank.
     */
    private Bundle fetchAncEncounters(List<String> performers, String districtCode) {
        Bundle merged = new Bundle();
        if (performers == null || performers.isEmpty()) {
            return merged;
        }
        for (int i = 0; i < performers.size(); i += RMNCH_ENCOUNTER_MEMBER_BATCH_SIZE) {
            int end = Math.min(i + RMNCH_ENCOUNTER_MEMBER_BATCH_SIZE, performers.size());
            String url = String.format(Constants.ANC_ENCOUNTER_QUERY,
                    FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL,
                    Constants.ANC,
                    String.join(Constants.COMMA, performers.subList(i, end)));
            addBundleEntries(fetchAllPagesForDistrict(url, districtCode), merged);
        }
        return merged;
    }

    /**
     * Groups encounters by (memberId, episodeId) and keeps the latest encounter per group.
     * Key format in the returned map: "memberId::episodeId" -> encounterId.
     */
    private Map<String, String> findLatestEncounterPerEpisode(Bundle encounterBundle) {
        Map<String, String> latestEncIdByKey = new HashMap<>();
        Map<String, Date> latestDateByKey = new HashMap<>();
        encounterBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Encounter.class::isInstance)
                .map(Encounter.class::cast)
                .forEach(enc -> trackLatestEncounter(enc, latestEncIdByKey, latestDateByKey));
        return latestEncIdByKey;
    }

    private void trackLatestEncounter(Encounter enc,
                                      Map<String, String> latestEncIdByKey,
                                      Map<String, Date> latestDateByKey) {
        String memberId = extractRelatedPersonId(enc);
        String episodeId = extractEpisodeId(enc);
        if (memberId == null || episodeId == null) {
            return;
        }
        String key = memberId + "::" + episodeId;
        Date date = (enc.hasPeriod() && enc.getPeriod().hasStart()) ? enc.getPeriod().getStart() : null;
        Date existing = latestDateByKey.get(key);
        if (existing == null || (date != null && date.after(existing))) {
            latestEncIdByKey.put(key, enc.getIdElement().getIdPart());
            latestDateByKey.put(key, date);
        }
    }

    private String extractEpisodeId(Encounter encounter) {
        return encounter.getIdentifier().stream()
                .filter(id -> FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL.equals(id.getSystem()))
                .map(Identifier::getValue)
                .findFirst()
                .orElse(null);
    }

    /**
     * Fetches ANC weights for the given encounter IDs, chunked to bound URL length
     * and scoped to {@code districtCode} when non-blank.
     */
    private Map<String, Double> fetchAncWeightsByEncounterIds(Set<String> encounterIds, String districtCode) {
        Map<String, Double> weightByEncounterId = new HashMap<>();
        if (encounterIds == null || encounterIds.isEmpty()) {
            return weightByEncounterId;
        }
        List<String> ids = new ArrayList<>(encounterIds);
        for (int i = 0; i < ids.size(); i += RMNCH_VITAL_OBSERVATION_ENCOUNTER_BATCH_SIZE) {
            int end = Math.min(i + RMNCH_VITAL_OBSERVATION_ENCOUNTER_BATCH_SIZE, ids.size());
            collectAncWeightsForEncounterChunk(ids.subList(i, end), weightByEncounterId, districtCode);
        }
        return weightByEncounterId;
    }

    private void collectAncWeightsForEncounterChunk(List<String> encounterIdChunk,
                                                    Map<String, Double> weightByEncounterId,
                                                    String districtCode) {
        String encounterRefs = encounterIdChunk.stream()
                .map(id -> StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH, id))
                .collect(Collectors.joining(Constants.COMMA));
        String url = String.format(Constants.OBSERVATION_BY_ENCOUNTER_AND_TYPE,
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                Constants.ANC_MEDICAL_HISTORY_PHYSICAL_EXAM,
                encounterRefs,
                encounterIdChunk.size());
        Bundle obsBundle = fetchBundleForDistrict(url, districtCode);
        if (obsBundle == null || !obsBundle.hasEntry()) {
            return;
        }
        obsBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Observation.class::isInstance)
                .map(Observation.class::cast)
                .forEach(obs -> putAncWeightFromObservation(obs, weightByEncounterId));
    }

    private void putAncWeightFromObservation(Observation obs, Map<String, Double> weightByEncounterId) {
        Double weight = extractWeightFromComponents(obs);
        if (weight != null && obs.hasEncounter()) {
            String encId = obs.getEncounter().getReferenceElement().getIdPart();
            weightByEncounterId.put(encId, weight);
        }
    }

    private Bundle fetchBundleForDistrict(String url, String districtCode) {
        return StringUtils.isBlank(districtCode) ? restApiUtil.getBatchRequestForCurrentUser(url)
                : restApiUtil.getBatchRequest(url, districtCode);
    }

    /**
     * Paged counterpart of {@link #fetchBundleForDistrict(String, String)}, for a bounded search whose
     * full result set is needed. Keeps the same district scoping on every page.
     */
    private Bundle fetchAllPagesForDistrict(String url, String districtCode) {
        return StringUtils.isBlank(districtCode) ? restApiUtil.getAllPagesForCurrentUser(url)
                : restApiUtil.getAllPages(url, districtCode);
    }

    private Double extractWeightFromComponents(Observation observation) {
        if (!observation.hasComponent()) {
            return null;
        }
        for (Observation.ObservationComponentComponent component : observation.getComponent()) {
            if (component.hasCode() && Constants.WEIGHT.equals(component.getCode().getText())
                    && component.hasValueQuantity() && component.getValueQuantity().hasValue()) {
                return component.getValueQuantity().getValue().doubleValue();
            }
        }
        return null;
    }

    /**
     * Maps weights from encounter IDs back to the correct PregnancyInfo via (memberId, episodeId).
     */
    private void applyEncounterWeightsToPregnancyInfos(Map<String, String> latestEncIdByMemberEpisode,
                                                       Map<String, Double> weightByEncounterId,
                                                       Map<String, Map<String, PregnancyInfo>> memberEpisodeMap) {
        latestEncIdByMemberEpisode.forEach((key, encounterId) -> {
            Double weight = weightByEncounterId.get(encounterId);
            if (weight == null) {
                return;
            }
            String[] parts = key.split("::", 2);
            String memberId = parts[0];
            String episodeId = parts.length > 1 ? parts[1] : "";
            Map<String, PregnancyInfo> episodeMap = memberEpisodeMap.get(memberId);
            if (episodeMap != null) {
                PregnancyInfo pi = episodeMap.get(episodeId);
                if (pi != null) {
                    pi.setAncWeight(weight);
                }
            }
        });
    }

    /**
     * Get patient vital observations by member Ids
     *
     * @param memberIds Member Ids
     * @return - Bundle Object
     */
    private Bundle getPatientVitalObservations(List<String> memberIds) {
        String url = String.format(Constants.PATIENT_VITAL_OBSERVATION_LIST_PARAMS,
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                Constants.PATIENT_VITAL_INFORMATION,
                String.join(Constants.COMMA, toPerformerReferences(memberIds)));
        return restApiUtil.getAllPagesForCurrentUser(url);
    }

    /**
     * Same as {@link #getPatientVitalObservations(List)}, but scoped to {@code districtCode} - for
     * callers whose own ambient user context has no resolvable district (e.g. the offline-sync
     * JOB_USER account), but who already resolved one from the write's own provenance.
     */
    private Bundle getPatientVitalObservations(List<String> memberIds, String districtCode) {
        String url = String.format(Constants.PATIENT_VITAL_OBSERVATION_LIST_PARAMS,
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                Constants.PATIENT_VITAL_INFORMATION,
                String.join(Constants.COMMA, toPerformerReferences(memberIds)));
        return restApiUtil.getAllPages(url, districtCode);
    }

    /**
     * Get RMNCH-only patient vital observations by member Ids, for building {@link PregnancyInfo}.
     * Resolves the members' RMNCH encounters first (by the Encounter's own encounter-type identifier),
     * then fetches PatientVitalInformation observations scoped to just those encounters. This excludes
     * NCD/registration/TB/HIV vitals, which carry the same generic PatientVitalInformation
     * observation-type tag but belong to non-RMNCH encounters (e.g. "enrollment", "NCD").
     * Scoped to {@code districtCode} when non-blank.
     *
     * @param memberIds Member Ids
     * @param districtCode optional district partition
     * @return List of matching Observations
     */
    private List<Observation> getRmnchPatientVitalObservations(List<String> memberIds, String districtCode) {
        List<String> encounterIds = fetchRmnchEncounterIdsForMembers(memberIds, districtCode);
        if (encounterIds.isEmpty()) {
            return List.of();
        }
        List<List<String>> chunks = new ArrayList<>();
        for (int i = 0; i < encounterIds.size(); i += RMNCH_VITAL_OBSERVATION_ENCOUNTER_BATCH_SIZE) {
            int end = Math.min(i + RMNCH_VITAL_OBSERVATION_ENCOUNTER_BATCH_SIZE, encounterIds.size());
            chunks.add(List.copyOf(encounterIds.subList(i, end)));
        }
        if (chunks.size() == 1) {
            return fetchPatientVitalObservationsForEncounterChunk(chunks.get(0), districtCode);
        }
        // Each wave submits up to RMNCH_VITAL_OBSERVATION_FETCH_CONCURRENCY chunk fetches, then joins
        // them. future.join() surfaces any failure as an unchecked CompletionException with the original
        // cause preserved, so a failed chunk propagates without a bespoke catch here.
        List<Observation> observations = new ArrayList<>();
        for (int waveStart = 0; waveStart < chunks.size(); waveStart += RMNCH_VITAL_OBSERVATION_FETCH_CONCURRENCY) {
            int waveEnd = Math.min(waveStart + RMNCH_VITAL_OBSERVATION_FETCH_CONCURRENCY, chunks.size());
            List<CompletableFuture<List<Observation>>> futures = new ArrayList<>(waveEnd - waveStart);
            for (int j = waveStart; j < waveEnd; j++) {
                List<String> chunk = chunks.get(j);
                futures.add(UserContextAsync.supplyAsync(
                        () -> fetchPatientVitalObservationsForEncounterChunk(chunk, districtCode)));
            }
            futures.forEach(future -> observations.addAll(future.join()));
        }
        return observations;
    }

    /**
     * Fetches RMNCH encounter IDs for the given members, scoped to {@code districtCode} when
     * non-blank - for callers whose own ambient user context has no resolvable district (e.g.
     * the offline-sync JOB_USER account), but who already resolved one from the write's own
     * provenance.
     */
    private List<String> fetchRmnchEncounterIdsForMembers(List<String> memberIds, String districtCode) {
        List<String> performerRefs = toPerformerReferences(memberIds);
        List<String> encounterIds = new ArrayList<>();
        for (int i = 0; i < performerRefs.size(); i += RMNCH_ENCOUNTER_MEMBER_BATCH_SIZE) {
            int end = Math.min(i + RMNCH_ENCOUNTER_MEMBER_BATCH_SIZE, performerRefs.size());
            String url = String.format(Constants.RMNCH_ENCOUNTER_QUERY_BY_PARTICIPANTS,
                    RMNCH_ENCOUNTER_TYPE_QUERY_VALUE,
                    String.join(Constants.COMMA, performerRefs.subList(i, end)));
            Bundle bundle = fetchAllPagesForDistrict(url, districtCode);
            if (bundle == null || bundle.getEntry() == null) {
                continue;
            }
            bundle.getEntry().stream()
                    .map(Bundle.BundleEntryComponent::getResource)
                    .filter(Encounter.class::isInstance)
                    .map(Encounter.class::cast)
                    .map(Encounter::getIdPart)
                    .filter(StringUtils::isNotBlank)
                    .forEach(encounterIds::add);
        }
        return encounterIds;
    }

    /**
     * Fetches patient vital observations for a chunk of encounter IDs, scoped to
     * {@code districtCode} when non-blank.
     */
    private List<Observation> fetchPatientVitalObservationsForEncounterChunk(List<String> encounterIdChunk, String districtCode) {
        String encounterRefs = encounterIdChunk.stream()
                .map(id -> StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH, id))
                .collect(Collectors.joining(Constants.COMMA));
        String url = String.format(Constants.PATIENT_VITAL_OBSERVATION_BY_ENCOUNTERS_PARAMS,
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                Constants.PATIENT_VITAL_INFORMATION,
                encounterRefs);
        Bundle bundle = fetchAllPagesForDistrict(url, districtCode);
        if (bundle == null || bundle.getEntry() == null) {
            return List.of();
        }
        return bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Observation.class::isInstance)
                .map(Observation.class::cast)
                .filter(PatientServiceImpl::isPreliminaryObservation)
                .toList();
    }

    /**
     * Client-side replacement for the {@code status=preliminary} search token that was dropped from
     * {@link Constants#PATIENT_VITAL_OBSERVATION_BY_ENCOUNTERS_PARAMS} (see that constant for why).
     * The result set is identical to the old server-side filter - only the location of the filter
     * moved, off a non-selective token index and onto the already-fetched, encounter-scoped page.
     */
    private static boolean isPreliminaryObservation(Observation observation) {
        return Observation.ObservationStatus.PRELIMINARY.equals(observation.getStatus());
    }

    /**
     * {@inheritDoc}
     */
    public Patient getPatientById(String patientId) {
        Patient patient = null;
        Bundle bundle = getPatientDetailsByPatientId(patientId);
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            patient = (Patient) entry.getResource();
        }
        return patient;
    }


    public void deletePatientByPatientId(RequestDTO requestDTO) {
        if (Objects.isNull(requestDTO.getPatientId())) {
            throw new DataNotAcceptableException(2002);
        }
        String districtCode = fhirBundlePoster.resolveDistrictCode(requestDTO.getProvenance().getOrganizationId());
        Bundle patientBundle = restApiUtil.getBatchRequest(String.format(Constants.GET_PATIENT_BY_PATIENT_REFERENCE, requestDTO.getPatientId()), districtCode);
        Patient patient = (Patient) patientBundle.getEntry().getFirst().getResource();
        Bundle relatedPersonBundle = restApiUtil.getBatchRequest(String.format(Constants.GET_MEMBER_ID, patient.getLink().get(Constants.ZERO).getOther().getReferenceElement().getIdPart()), districtCode);
        RelatedPerson relatedPerson = (RelatedPerson) relatedPersonBundle.getEntry().getFirst().getResource();

        if (!Objects.isNull(requestDTO.getReason())) {
            patient.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_DELETE_REASON_IDENTIFIER_URL)
                    .setValue(Objects.nonNull(requestDTO.getOtherReason()) ? StringUtil.concatString(Constants.OTHER ,
                            Constants.EMPTY_SPACE,  Constants.HYPHEN, Constants.EMPTY_SPACE,
                            requestDTO.getOtherReason()) : requestDTO.getReason());
            if(Constants.PATIENT_DEAD.equals(requestDTO.getReason())) {
                patient.setDeceased(new BooleanType(Boolean.TRUE));
            }
        }
        patient.setActive(Boolean.FALSE);
        relatedPerson.setActive(Boolean.FALSE);
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        fhirUtils.setBundleUsingId(patient.getIdPart(),
                Constants.EMPTY_SPACE,
                Bundle.HTTPVerb.PUT,
                patient,
                bundle,
                requestDTO.getProvenance());
        fhirUtils.setBundleUsingId(relatedPerson.getIdPart(),
                Constants.EMPTY_SPACE,
                Bundle.HTTPVerb.PUT,
                relatedPerson,
                bundle,
                requestDTO.getProvenance());
        fhirBundlePoster.post(bundle);
    }

    /**
     * {@inheritDoc}
     */
    public String createPatientByPatientId(RequestDTO requestDTO) {
        if (Objects.isNull(requestDTO.getPatientId())) {
            throw new DataNotAcceptableException(2002);
        }
        Bundle bundle = new Bundle().setType(BundleType.TRANSACTION);
        Map<String, String> patientRefDetails = createPatient(requestDTO.getPatientId(),
                bundle, requestDTO.getProvenance());
        if (bundle.getEntry().isEmpty()) {
            return fhirUtils.getIdFromResourceUrl(patientRefDetails.get(String.valueOf(ResourceType.Patient)));
        }
        ResponseEntity<FhirResponseDTO> responseEntity = fhirBundlePoster.post(bundle);
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        return response.get(String.valueOf(ResourceType.Patient)).get(Constants.ZERO);
    }

    /**
     * {@inheritDoc}
     */
    public void updatePatientStatus(Bundle bundle, Boolean pregnancyStatus, ProvenanceDTO provenanceDTO,
                                    String patientId, Boolean isActive, String deceasedReason) {
        Patient patient = null;
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (entry.getResource() instanceof Patient) {
                patient = (Patient) entry.getResource();
                if (Objects.nonNull(pregnancyStatus)) {
                    patient = (Patient) fhirAssessmentMapper.setPregnancyStatus(pregnancyStatus, patient);
                }
                if (Objects.nonNull(isActive)) {
                    patient.setActive(isActive);
                }
            }
        }
        if (Objects.isNull(patient)) {
            patient = getPatientById(patientId);
            if (Objects.nonNull(patient)) {
                if (Objects.nonNull(pregnancyStatus)) {
                    patient = (Patient) fhirAssessmentMapper.setPregnancyStatus(pregnancyStatus, patient);
                }
                if (Objects.nonNull(isActive)) {
                    patient.setActive(isActive);
                }
                fhirUtils.setBundleUsingId(patient.getIdPart(),
                        Constants.EMPTY_SPACE,
                        Bundle.HTTPVerb.PUT,
                        patient,
                        bundle,
                        provenanceDTO);
            }
        }
        RelatedPerson relatedPerson = householdService.getRelatedPersonByPatientId(patientId,
                fhirBundlePoster.resolveDistrictCode(provenanceDTO.getOrganizationId()));
        if (Objects.isNull(relatedPerson)) {
            return;
        }
        if (Objects.nonNull(pregnancyStatus)) {
            relatedPerson = (RelatedPerson) fhirAssessmentMapper.setPregnancyStatus(pregnancyStatus, relatedPerson);
        }
        if (Objects.nonNull(isActive)) {
            relatedPerson.setActive(isActive);
            if (!isActive) {
                relatedPerson.getIdentifier().stream()
                        .filter(identifier -> FhirIdentifierConstants.CONTACT_TRACING_SYSTEM_URL.equals(identifier.getSystem()))
                        .findFirst().ifPresent(identifier -> identifier.setValue(Constants.NA));
            }

        }
        if (Objects.nonNull(isActive) && isActive.equals(Boolean.FALSE) && Objects.nonNull(deceasedReason)) {
            relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.DECEASED_REASON_URL)
                    .setValue(deceasedReason);
        }
        fhirUtils.setBundleUsingId(relatedPerson.getIdPart(),
                Constants.EMPTY_SPACE,
                Bundle.HTTPVerb.PUT,
                relatedPerson,
                bundle,
                provenanceDTO);
    }

    /**
     * Get active service request bundle by member id
     *
     * @param requestDTO Request Object
     * @return Bundle Object
     */
    private Bundle getActiveServiceRequestByMemberId(RequestDTO requestDTO) {
        List<String> statuses = Objects.nonNull(requestDTO.getTicketStatuses()) ? requestDTO.getTicketStatuses() :
                List.of(Constants.ACTIVE, Constants.DRAFT, Constants.ON_HOLD, Constants.UNKNOWN);
        String url = String.format(Constants.GET_SERVICE_REQUEST_BY_PERFORMER,
                StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH,
                        requestDTO.getMemberId()),
                String.join(Constants.COMMA, statuses));
        if (Objects.nonNull(requestDTO.getTicketType())) {
            url = StringUtil.concatString(url, String.format(Constants.SERVICE_REQUEST_STATUS_REQUISITION_QUERY,
                    FhirIdentifierConstants.TICKET_TYPE_SYSTEM_URL, requestDTO.getTicketType()));
        }
        if (Objects.nonNull(requestDTO.getPriority())) {
            url = StringUtil.concatString(url,
                    String.format(Constants.PRIORITY_QUERY_PARAMS, requestDTO.getPriority()));
        }
        if (Objects.nonNull(requestDTO.getCategory())) {
            url = StringUtil.concatString(url,
                    String.format(Constants.IDNTIFIER_WHERE, FhirIdentifierConstants.TICKET_CATEGORY_SYSTEM_URL,
                            requestDTO.getCategory()));
        }
        if (Objects.nonNull(requestDTO.getEncounterType())) {
            url = StringUtil.concatString(url,
                    String.format(Constants.IDNTIFIER_WHERE, FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL,
                            requestDTO.getEncounterType()));
        }
        return restApiUtil.getBatchRequest(url,
                fhirBundlePoster.resolveDistrictCode(requestDTO.getProvenance().getOrganizationId()));
    }

    /**
     * Create Referral Ticket  for Recovered status
     *
     * @param requestDTO Request Details
     * @param bundle     Bundle Object
     */
    private String createReferralTicketForRecovered(RequestDTO requestDTO, Bundle bundle) {
        String uuidServiceRequest = fhirUtils.getUniqueId();
        String id = StringUtil.concatString(String.valueOf(ResourceType.ServiceRequest), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, uuidServiceRequest);
        ReferralDetailsDTO referralDetailsDTO = new ReferralDetailsDTO();
        referralDetailsDTO.setEncounterType(requestDTO.getClosedEncounterType());
        referralDetailsDTO.setType(requestDTO.getTicketType());
        referralDetailsDTO.setPatientReference(requestDTO.getPatientReference());
        referralDetailsDTO.setCategory(requestDTO.getCategory());
        referralDetailsDTO.setMemberId(requestDTO.getMemberId());
        referralDetailsDTO.setPatientStatus(requestDTO.getPatientStatus());
        referralDetailsDTO.setProvenance(requestDTO.getProvenance());
        referralDetailsDTO.setReferredReason(requestDTO.getClosedReason());
        ServiceRequest serviceRequest = fhirAssessmentMapper.createReferralTicket(referralDetailsDTO);
        fhirUtils.setBundle(id, StringUtil.concatString(Constants.FHIR_BASE_URL, uuidServiceRequest),
                Bundle.HTTPVerb.POST, serviceRequest, bundle, referralDetailsDTO.getProvenance());
        return id;
    }

    /**
     * {@inheritDoc}
     */
    public void updateReferralTicketByMemberId(RequestDTO requestDTO, Bundle bundle) {
        Bundle referralBundle = Objects.isNull(bundle) ? new Bundle().setType(BundleType.TRANSACTION) : bundle;
        String uuid = fhirUtils.getUniqueId();
        Bundle serviceRequestBundle = getActiveServiceRequestByMemberId(requestDTO);
        if (Constants.MEDICAL_REVIEW.equalsIgnoreCase(requestDTO.getTicketType()) &&
                requestDTO.getPatientStatus().toLowerCase().contains(Constants.RECOVERED.toLowerCase()) &&
                !Constants.SKIP_STATUS_CATEGORY.contains(requestDTO.getCategory())) {
            String status = fhirAssessmentMapper.extractStatus(requestDTO.getPatientStatus(),
                    List.of(Constants.RECOVERED));
        }
        String recoveredTicketId = (!serviceRequestBundle.getEntry().isEmpty() &&
                Constants.RECOVERED.toLowerCase().contains(requestDTO.getPatientStatus().toLowerCase())) ?
                createReferralTicketForRecovered(requestDTO, referralBundle) : null;
        AtomicBoolean isPreviousStatus = new AtomicBoolean(Boolean.FALSE);
        serviceRequestBundle.getEntry().forEach(entry -> {
            ServiceRequest serviceRequest = (ServiceRequest) entry.getResource();
            String id = fhirUtils.getIdFromHistoryUrl(serviceRequest.getId());
            String instructions = serviceRequest.getPatientInstruction();
            if (Objects.nonNull(requestDTO.getReason())) {
                List<String> reasons = Arrays.stream(requestDTO.getReason().split(Constants.COMMA)).map(String::trim)
                        .sorted().toList();
                if (Objects.nonNull(instructions) && !reasons.equals(
                        Arrays.stream(instructions.split(Constants.COMMA)).map(String::trim).sorted().toList())) {
                    return;
                }
            }
            serviceRequest.getIdentifier().stream()
                    .filter(identifier -> FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL.equals(
                            identifier.getSystem()))
                    .forEach(identifier -> identifier.setValue(requestDTO.getPatientStatus()));
            if (requestDTO.getPatientStatus().toLowerCase().contains(Constants.RECOVERED.toLowerCase()) ||
                    Boolean.TRUE.equals(requestDTO.getCloseReferralTicket())) {
                if (Boolean.TRUE.equals(requestDTO.getUpdatePriorityStatus()) && Boolean.FALSE.equals(isPreviousStatus.get())
                        && Objects.nonNull(serviceRequest.getPriority()) && Constants.URGENT.equals(serviceRequest.getPriority().toCode())) {
                    updatePreviousServiceRequest(requestDTO.getMemberId(),requestDTO.getCategory(),
                            referralBundle, requestDTO.getProvenance());
                    isPreviousStatus.set(Boolean.TRUE);
                }
                serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.COMPLETED);
                serviceRequest.setPriority(ServiceRequest.ServiceRequestPriority.ROUTINE);
                if (Constants.AUTO_CLOSE_REASONS.contains(requestDTO.getClosedReason())) {
                    serviceRequest.getNote().add(new Annotation().setText(Constants.AUTO_ClOSED_TICKET)
                            .setTime(requestDTO.getProvenance().getModifiedDate()));
                }
                FhirAttributes.add(serviceRequest, FhirAttribute.CLOSED_REASON, requestDTO.getClosedReason());
                if (!Objects.isNull(requestDTO.getEncounterId())) {
                    serviceRequest.addSupportingInfo(new Reference(
                            !requestDTO.getEncounterId().contains(ResourceType.Encounter.toString()) ?
                                    StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH,
                                            requestDTO.getEncounterId()) : requestDTO.getEncounterId()));
                }

                if (!Objects.isNull(recoveredTicketId)) {
                    serviceRequest.addSupportingInfo(new Reference(recoveredTicketId));
                }
            }
            String category = serviceRequest.getIdentifier().stream()
                    .filter(identifier -> FhirIdentifierConstants.TICKET_CATEGORY_SYSTEM_URL.equals(
                            identifier.getSystem())).map(identifier->identifier.getValue()).findFirst()
                    .orElse(null);
            ReferralDetailsDTO referralDetailsDTO = new ReferralDetailsDTO();
            referralDetailsDTO.setEncounterType(requestDTO.getEncounterType());
            referralDetailsDTO.setCategory(category);
            referralDetailsDTO.setMemberId(requestDTO.getMemberId());
            referralDetailsDTO.setPatientStatus(requestDTO.getPatientStatus());
            referralDetailsDTO.setPatientId(requestDTO.getPatientId());
            fhirUtils.setBundle(
                    StringUtil.concatString(String.valueOf(ResourceType.ServiceRequest), Constants.FORWARD_SLASH, id),
                    StringUtil.concatString(Constants.FHIR_BASE_URL, uuid, id), Bundle.HTTPVerb.PUT, serviceRequest, referralBundle,
                    requestDTO.getProvenance());
            if (Objects.nonNull(bundle)) {
                return;
            }
            if (!referralBundle.getEntry().isEmpty()) {
                fhirBundlePoster.post(referralBundle);
            }

        });
    }

    /**
     * Update previous service request for medical review tickets
     *
     * @param memberId      - Member ID
     * @param category      - Category
     * @param bundle        - Bundle
     * @param provenanceDTO - Provenance
     */
    private void updatePreviousServiceRequest(String memberId, String category, Bundle bundle, ProvenanceDTO provenanceDTO) {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPriority(Constants.ROUTINE);
        requestDTO.setCategory(category);
        requestDTO.setMemberId(memberId);
        requestDTO.setTicketType(Constants.MEDICAL_REVIEW);
        requestDTO.setProvenance(provenanceDTO);
        Bundle serviceBundle = getActiveServiceRequestByMemberId(requestDTO);
        ServiceRequest serviceRequest = !serviceBundle.getEntry().isEmpty() ? (ServiceRequest) serviceBundle.getEntry().getFirst().getResource() : null;
        if (Objects.nonNull(serviceRequest)) {
            String uuid = fhirUtils.getUniqueId();
            String id = fhirUtils.getIdFromHistoryUrl(serviceRequest.getId());
            serviceRequest.setPriority(ServiceRequest.ServiceRequestPriority.URGENT);
            Identifier patientStatusIdentifier = serviceRequest.getIdentifier().stream()
                    .filter(identifier -> FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(
                            identifier.getSystem())).findFirst().orElse(null);
            if (Objects.nonNull(patientStatusIdentifier)) {
                serviceRequest.getIdentifier().stream()
                        .filter(identifier -> FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL.equals(
                                identifier.getSystem()))
                        .forEach(identifier -> identifier.setValue(patientStatusIdentifier.getValue()));
            }
            fhirUtils.setBundle(
                    StringUtil.concatString(String.valueOf(ResourceType.ServiceRequest), Constants.FORWARD_SLASH, id),
                    StringUtil.concatString(Constants.FHIR_BASE_URL, uuid, id), Bundle.HTTPVerb.PUT, serviceRequest, bundle,
                    requestDTO.getProvenance());
        }
    }

    /**
     * Close previous childhood details
     *
     * @param requestDTO Assessment Details
     * @param bundle     Bundle object
     */
    public void closeChildhoodDetails(Bundle bundle, RequestDTO requestDTO) {
        fhirAssessmentMapper.updateVitalObservationsStatus(List.of(Constants.CHILDHOOD_VISIT_NUMBER), bundle,
                requestDTO.getMemberId(), requestDTO.getProvenance());
        requestDTO.setCategory(StringUtil.concatString(Constants.CHILDHOOD_VISIT, Constants.COMMA, Constants.CHILD_VISIT));
        closeRmnchReferralTickets(requestDTO, bundle, null);
    }

    /**
     * Close previous PNC details
     *
     * @param requestDTO Assessment Details
     * @param bundle   Bundle object
     */
    public void closePncDetails(Bundle bundle, RequestDTO requestDTO) {
        fhirAssessmentMapper.updateVitalObservationsStatus(!requestDTO.isAncStarted() ?
                        List.of(Constants.PNC_VISIT_NUMBER, Constants.PNC_CREATED_DATE, Constants.PNC_MOTHER_MEDICAL_REVIEW, Constants.NO_OF_NEONATES,
                                Constants.NEONATE_PATIENT_ID, Constants.NEONATE_OUTCOME, Constants.NEONATE_DEATH_RECORDED_BY_PHU) :
                        List.of(Constants.PNC_VISIT_NUMBER, Constants.PNC_CREATED_DATE, Constants.PNC_MOTHER_MEDICAL_REVIEW, Constants.NO_OF_NEONATES,
                                Constants.NEONATE_PATIENT_ID, Constants.DATE_OF_DELIVERY, Constants.NEONATE_OUTCOME,
                                Constants.NEONATE_DEATH_RECORDED_BY_PHU), bundle, requestDTO.getMemberId(),
                requestDTO.getProvenance());
        requestDTO.setCategory(StringUtil.concatString(Constants.RMNCH, Constants.COMMA, Constants.RMNCH_VISIT));
        closeRmnchReferralTickets(requestDTO, bundle, null);
    }

    /**
     * Close previous PNC Neonate details
     *
     * @param requestDTO Assessment Details
     * @param bundle   Bundle object
     */
    public void closePncNeonateDetails(Bundle bundle, RequestDTO requestDTO) {
        requestDTO.setCategory(StringUtil.concatString(Constants.RMNCH, Constants.COMMA, Constants.RMNCH_VISIT));
        closeRmnchReferralTickets(requestDTO, bundle, Constants.PNC_NEONATE);
    }

    /**
     * Close previous ANC details
     *
     * @param requestDTO Assessment Details
     * @param bundle   Bundle object
     */
    public void closeAncDetails(Bundle bundle, RequestDTO requestDTO) {
        fhirAssessmentMapper.updateVitalObservationsStatus(List.of(Constants.LAST_MENSTRUAL_PERIOD, Constants.ANC_VISIT_NUMBER, Constants.ESTIMATED_DELIVERY_DATE,
                        Constants.PREGNANCY_ANC_MEDICAL_REVIEW), bundle, requestDTO.getMemberId(),
                requestDTO.getProvenance());
        requestDTO.setCategory(StringUtil.concatString(Constants.RMNCH, Constants.COMMA, Constants.RMNCH_VISIT));
        closeRmnchReferralTickets(requestDTO, bundle, null);
    }

    /**
     * Close RMNCH referral Ticket by memberId
     *
     * @param encounterType Encounter details
     * @param bundle        Bundle object
     */
    private void closeRmnchReferralTickets(RequestDTO requestDTO, Bundle bundle, String encounterType) {
        requestDTO.setReason(null);
        requestDTO.setPatientStatus(
                Constants.MISCARRIAGE.equals(requestDTO.getClosedReason()) ? Constants.REFERRED : Constants.RECOVERED);
        requestDTO.setEncounterType(encounterType);
        requestDTO.setTicketType(
                StringUtil.concatString(Constants.MEDICAL_REVIEW, Constants.COMMA, Constants.ASSESSMENT));
        updateReferralTicketByMemberId(requestDTO, bundle);
    }

    /**
     * Close All referral tickets
     *
     * @param bundle          Bundle Object
     * @param memberId        MemberId
     * @param encounterId     EncounterId
     * @param provenance      provenanceDetails
     * @param assessmentType  assessmentType
     */
    public void handlePatientDeath(String assessmentType, Bundle bundle, String memberId, String encounterId,
                                   ProvenanceDTO provenance) {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId(memberId);
        requestDTO.setEncounterId(encounterId);
        requestDTO.setProvenance(provenance);
        requestDTO.setPatientStatus(Constants.RECOVERED);
        requestDTO.setCategory(StringUtil.concatString(Constants.RMNCH, Constants.COMMA, Constants.ICCM,
                Constants.COMMA, Constants.CHILDHOOD_VISIT, Constants.COMMA, Constants.RMNCH_VISIT, Constants.COMMA,
                Constants.CHILD_VISIT, Constants.COMMA, Constants.TB, Constants.COMMA, Constants.FAMILY_PLANNING,
                Constants.COMMA, Constants.NCD, Constants.COMMA, Constants.CBS));
        requestDTO.setTicketType(
                StringUtil.concatString(Constants.MEDICAL_REVIEW, Constants.COMMA, Constants.ASSESSMENT));
        requestDTO.setClosedEncounterType(assessmentType);
        requestDTO.setClosedReason(Constants.PATIENT_DEAD);
        requestDTO.setCloseReferralTicket(Boolean.TRUE);
        updateReferralTicketByMemberId(requestDTO, bundle);
        fhirAssessmentMapper.updateVitalObservationsStatus(
                List.of(Constants.LAST_MENSTRUAL_PERIOD, Constants.ANC_VISIT_NUMBER, Constants.ESTIMATED_DELIVERY_DATE,
                        Constants.PREGNANCY_ANC_MEDICAL_REVIEW, Constants.PNC_VISIT_NUMBER, Constants.DATE_OF_DELIVERY, Constants.PNC_MOTHER_MEDICAL_REVIEW,
                        Constants.NO_OF_NEONATES, Constants.NEONATE_PATIENT_ID, Constants.CHILDHOOD_VISIT_NUMBER,
                        Constants.NEONATE_OUTCOME, Constants.PNC_CREATED_DATE), bundle, requestDTO.getMemberId(),
                requestDTO.getProvenance());
    }

    //need to remove in prod
    /*
     * Update patient old status
     *
     * @param bundle          Bundle object
     * @param patientStatus   Patient status
     * @param provenanceDTO   Provenance details
     * @param memberId Patient reference
     */
    public void updatePatientOldStatus(Bundle bundle, String patientStatus, ProvenanceDTO provenanceDTO,
                                           String memberId) {
            Patient patient = fetchPatientByMemberId(memberId, provenanceDTO);
            if (Objects.nonNull(patient)) {
                if (!patient.getIdentifier().stream().anyMatch(
                        identifier -> identifier.getSystem().equals(FhirIdentifierConstants.PATIENT_OLD_STATUS_SYSTEM_URL))) {
                    patient.getIdentifier().add(new Identifier().setSystem(FhirIdentifierConstants.PATIENT_OLD_STATUS_SYSTEM_URL)
                            .setValue(patientStatus));
                } else {
                    if (patient.getIdentifier() != null && patientStatus != null) {
                        for (Identifier identifier : patient.getIdentifier()) {
                            if (FhirIdentifierConstants.PATIENT_OLD_STATUS_SYSTEM_URL.equals(identifier.getSystem())) {
                                identifier.setValue(patientStatus);
                            }
                        }
                    }
                }
                fhirUtils.setBundleUsingId(patient.getIdPart(), Constants.EMPTY_SPACE, Bundle.HTTPVerb.PUT, patient, bundle,
                        provenanceDTO);
        }
    }

    /**
     * Get patient details by patient reference
     *
     * @param memberId patient reference
     * @return Patient
     */
    private Patient fetchPatientByMemberId(String memberId, ProvenanceDTO provenanceDTO) {
        if (Objects.nonNull(memberId)) {
            Bundle patientBundle =
                    restApiUtil.getBatchRequest(String.format(Constants.GET_PATIENT_BY_MEMBER_ID,
                            StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, memberId)),
                            fhirBundlePoster.resolveDistrictCode(provenanceDTO.getOrganizationId()));
            if (Objects.nonNull(patientBundle) && !patientBundle.getEntry().isEmpty()) {
                return (Patient) patientBundle.getEntry().getFirst().getResource();
            }
        }
        return null;
    }

    /**
     * {@inheritDoc}
     */
    public Map<String, Object> searchPatients(PatientRequestDTO requestDTO) {
        String url = constructSearchURL(requestDTO);
        Map<String, Object> response = new HashMap<>();
        if (Constants.ZERO == requestDTO.getSkip()) {
            response.put(Constants.TOTAL_COUNT, getCount(url));
        }
        List<PatientDetailsDTO> searchPersonDetails = new ArrayList<>();
        if (!response.containsKey(Constants.TOTAL_COUNT) ||
                !response.get(Constants.TOTAL_COUNT).equals(Constants.ZERO)) {
            if (Objects.isNull(requestDTO.getSort())) {
                url = StringUtil.concatString(url, Constants.LAST_UPDATED_DESC_SORT);
            } else {
                url = addSortInURL(url, requestDTO);
                url = url.replace(ResourceType.Patient.toString(), ResourceType.RelatedPerson.toString())
                        .replace(RelatedPerson.SP_PATIENT, Constants.SP_RELATED_PERSON);
                url = url.replace(StringUtil.concatString(Constants.SP_RELATED_PERSON, Constants.HYPHEN, Constants.STATUS),
                        Constants.SP_PATIENT_STATUS);
            }
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.PAGINATE_PARAMS,
                    requestDTO.getLimit(), requestDTO.getSkip()));
            Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(url);
            SearchPersonDetailsDTO personDetailsDTO;
            for (Bundle.BundleEntryComponent component : bundle.getEntry()) {
                personDetailsDTO = processSearchPatients(component);
                if (Objects.nonNull(personDetailsDTO.getRelatedPerson())) {
                    searchPersonDetails.add(
                            searchPersonDetailsConverter.convertToPatientDetails(personDetailsDTO.getRelatedPerson(),
                                    new PatientDetailsDTO()));
                } else if (Objects.nonNull(personDetailsDTO.getPatient())) {
                    searchPersonDetails.add(
                            patientConverter.convertToPatientDetails(personDetailsDTO.getPatient(),
                                    new PatientDetailsDTO()));
                }
            }
            if (searchPersonDetails.isEmpty()) {
                Logger.logInfo("No mapping related person found for the search");
            }
        }
        response.put(Constants.PATIENT_LIST, searchPersonDetails);
        response.put(Constants.REFERENCE_PATIENT_ID, null);
        return response;
    }

    /**
     * {@inheritDoc}
     */
    public Map<String, Object> listPatients(PatientRequestDTO requestDTO) {
        String url = constructListURL(requestDTO);
        Map<String, Object> response = new HashMap<>();
        if (requestDTO.getSkip() == Constants.ZERO) {
            response.put(Constants.TOTAL_COUNT, getCount(url));
        }
        List<PatientDetailsDTO> patientList = new ArrayList<>();
        if (!response.containsKey(Constants.TOTAL_COUNT) ||
                !response.get(Constants.TOTAL_COUNT).equals(Constants.ZERO)) {
            if (Objects.nonNull(requestDTO.getSort())) {
                url = addSortInURL(url, requestDTO);
            } else {
                url = StringUtil.concatString(url, Constants.LAST_UPDATED_DESC_SORT);
            }
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.PAGINATE_PARAMS,
                    requestDTO.getLimit(), requestDTO.getSkip()));
            Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(url);
            patientList = addPatients(patientList, bundle);
        }
        response.put(Constants.PATIENT_LIST, patientList);
        return response;
    }

    /**
     * Adds patients from the given FHIR Bundle to the provided patient list.
     *
     * @param patientList the list to which patients will be added
     * @param bundle the FHIR Bundle containing patient resources
     * @return the updated list of patient details
     */
    private List<PatientDetailsDTO> addPatients(List<PatientDetailsDTO> patientList, Bundle bundle) {
        for (Bundle.BundleEntryComponent component: bundle.getEntry()) {
            if (component.getResource() instanceof Patient patient) {
                patientList.add(patientConverter.convertToPatientDetails(patient, new PatientDetailsDTO()));
            }
        }
        return patientList;
    }

    /**
     * {@inheritDoc}
     */
    public Map<String, PatientDetailsDTO> listNcdPatients(PatientRequestDTO requestDTO) {
        String url = constructSearch(requestDTO);
        if (!(Constants.ZERO == requestDTO.getLimit() && Constants.ZERO == requestDTO.getSkip())) {
            url = StringUtil.concatString(url, Constants.AND, String.format(Constants.PAGINATE_PARAMS,
                    requestDTO.getLimit(), requestDTO.getSkip()));
        }
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(url);
        Map<String, PatientDetailsDTO> patientDetails = new HashMap<>();
        for (Bundle.BundleEntryComponent component: bundle.getEntry()) {
            Patient patient = (Patient) component.getResource();
            patientDetails.put(patient.getIdPart(),
                    patientConverter.convertToPatientDetails(patient, new PatientDetailsDTO()));
        }
        Set<String> patientIds = patientDetails.keySet();
        if (requestDTO.isReferredReasonsRequired() && !patientIds.isEmpty()) {
            url = String.format(Constants.SERVICE_REQUEST_BY_PATIENT_ID_QUERY,
                    String.join(Constants.COMMA, patientDetails.keySet()));
            bundle = restApiUtil.getBatchRequestForCurrentUser(url);
            for (Bundle.BundleEntryComponent component : bundle.getEntry()) {
                ServiceRequest serviceRequest = (ServiceRequest) component.getResource();
                PatientDetailsDTO patientDetailsDTO = patientDetails.get(
                        serviceRequest.getSubject().getReference().split(Constants.FORWARD_SLASH)[1]);
                patientDetailsDTO.setReferredReasons(Arrays.stream(
                        serviceRequest.getPatientInstruction().split(Constants.FORWARD_SLASH)).toList());
                patientDetails.put(patientDetailsDTO.getPatientId(), patientDetailsDTO);
            }
        }
        return patientDetails;
    }

    private String constructSearch(PatientRequestDTO requestDTO) {
        String url = StringUtil.concatString(ResourceType.Patient.toString(), Constants.QUESTION_MARK,
                String.format(Constants.ID_WHERE, requestDTO.getId()));
        url = StringUtil.concatString(url, Constants.AND);
        if (Objects.nonNull(requestDTO.getSearchText()) && !requestDTO.getSearchText().isEmpty()) {
            requestDTO.setSearchText(requestDTO.getSearchText().replace(Constants.EMPTY_SPACE, Constants.EMPTY_STRING));
            if (CommonUtil.isAllNumeric(requestDTO.getSearchText())) {
                Logger.logInfo("Search the patient by phone number");
                url = StringUtil.concatString(url, Constants.SP_NATIONAL_ID_VIRTUAL_ID_PHONE,
                        Constants.PARAMQUALIFIER_STRING_CONTAINS);
            } else if (CommonUtil.isAllAlphabetic(requestDTO.getSearchText())) {
                Logger.logInfo("Search the patient by name");
                url = StringUtil.concatString(url, Constants.SP_NAME_NATIONAL_ID,
                        Constants.PARAMQUALIFIER_STRING_CONTAINS);
            } else {
                url = StringUtil.concatString(url, Constants.SP_NATIONAL_ID,
                        ca.uhn.fhir.rest.api.Constants.PARAMQUALIFIER_STRING_CONTAINS);
            }
            url = StringUtil.concatString(url, Constants.EQUAL_SYMBOL, Constants.SEARCH_TEXT_FILL_UP);
            url = url.replace(Constants.SEARCH_TEXT_FILL_UP, requestDTO.getSearchText());
        }
        return url;
    }

    /**
     * Constructs a search URL based on the given PatientRequestDTO.
     *
     * @param requestDTO the PatientRequestDTO containing search parameters
     * @return the constructed search URL as a String
     */
    private String constructSearchURL(PatientRequestDTO requestDTO) {
        requestDTO.setSearchText(requestDTO.getSearchText().replace(Constants.EMPTY_SPACE, Constants.EMPTY_STRING));
        String url = StringUtil.concatString(ResourceType.RelatedPerson.toString(), Constants.QUESTION_MARK,
                RelatedPerson.SP_ACTIVE, Constants.EQUAL_SYMBOL, String.valueOf(Boolean.TRUE));
        if (Objects.nonNull(requestDTO.getSiteId()) && (Constants.ASSESSMENT.equalsIgnoreCase(requestDTO.getType())
                || Constants.MT_PATIENTS.equalsIgnoreCase(requestDTO.getType())
                || Constants.INVESTIGATION.equalsIgnoreCase(requestDTO.getType())
                || Constants.NUTRITION_LIFESTYLE.equalsIgnoreCase(requestDTO.getType())
                || Constants.DISPENSE.equalsIgnoreCase(requestDTO.getType()))) {
            url = StringUtil.concatString(url, Constants.IDENTIFIER_QUERY);
            List<String> siteIds = Arrays.stream(requestDTO.getSiteId().split(","))
                    .map(id -> StringUtil.concatString(FhirIdentifierConstants.ORGANIZATION_ID_SYSTEM_URL,
                            Constants.VERTICAL_BAR, String.valueOf(id))).toList();
            url = String.format(url, String.join(Constants.COMMA, siteIds));
        }
        if (Objects.nonNull(requestDTO.getCountryId())
                && (Constants.REGISTRATION.equalsIgnoreCase(requestDTO.getType()))) {
            url = StringUtil.concatString(url, String.format(Constants.IDENTIFIER_QUERY,
                    StringUtil.concatString(FhirIdentifierConstants.COUNTRY_ID_SYSTEM_URL,
                            Constants.VERTICAL_BAR, requestDTO.getCountryId())));
        }
        url = getUrlBySearchType(url, requestDTO);
        if (Constants.REGISTRATION.equalsIgnoreCase(requestDTO.getType())) {
            url = StringUtil.concatString(url, Constants.AND,
                    Constants.SP_PATIENT_STATUS,
                    Constants.EQUAL_SYMBOL, FhirConstants.SCREENED, Constants.COMMA,
            FhirConstants.ASSESSED, Constants.COMMA, FhirConstants.MEDICAL_REVIEWED);
        } else if (Constants.NUTRITION_LIFESTYLE.equalsIgnoreCase(requestDTO.getType())) {
            url = constructUrlForNutrition(url);
        } else if (Constants.INVESTIGATION.equalsIgnoreCase(requestDTO.getType())) {
            url = constructUrlForInvestigation(url);
        } else if (Constants.DISPENSE.equalsIgnoreCase(requestDTO.getType())) {
            url = constructUrlForDispense(url);
        }
        if (Objects.nonNull(requestDTO.getFilter()) || Objects.nonNull(requestDTO.getSort())) {
            if (!Constants.REGISTRATION.equalsIgnoreCase(requestDTO.getType())) {
                if (Objects.nonNull(requestDTO.getFilter())
                        && Constants.ENROLLED.equalsIgnoreCase(requestDTO.getFilter().getEnrollmentStatus())) {
                    url = StringUtil.concatString(url, Constants.AND,
                            Constants.SP_PATIENT_STATUS,
                            Constants.EQUAL_SYMBOL, Constants.ENROLLED);
                } else if (Objects.nonNull(requestDTO.getFilter())
                        && Constants.NOT_ENROLLED.equalsIgnoreCase(requestDTO.getFilter().getEnrollmentStatus())) {
                    url = StringUtil.concatString(url, Constants.AND,
                            Constants.SP_PATIENT_STATUS, Constants.EQUAL_SYMBOL,
                            FhirConstants.SCREENED, Constants.COMMA,
                            FhirConstants.ASSESSED, Constants.COMMA,
                            FhirConstants.MEDICAL_REVIEWED);
                }
            }
            if (Objects.nonNull(requestDTO.getFilter())) {
                url = addFilterInURL(url, requestDTO);
            }
        }
        url = url.replace(Constants.SEARCH_TEXT_FILL_UP, requestDTO.getSearchText());
        if (!Constants.INVESTIGATION.equalsIgnoreCase(requestDTO.getType())
                && !Constants.REGISTRATION.equalsIgnoreCase(requestDTO.getType())) {
            url = url.replace(ResourceType.Patient.toString(), ResourceType.RelatedPerson.toString())
                    .replace(RelatedPerson.SP_PATIENT, Constants.SP_RELATED_PERSON);
            url = url.replace(StringUtil.concatString(Constants.SP_RELATED_PERSON, Constants.HYPHEN, Constants.STATUS),
                    Constants.SP_PATIENT_STATUS);
        }
        return url;
    }

    /**
     * <p>
     * Adds filter parameters to the given URL based on the SearchType.
     * </p>
     *
     * @param url The URL to which filter parameters will be added.
     * @param requestDTO The PatientRequestDTO containing filter parameters.
     * @return The URL with filter parameters added.
     */
    private String getUrlBySearchType(String url, PatientRequestDTO requestDTO) {
        url = StringUtil.concatString(url, Constants.AND);
        String searchType = Objects.nonNull(requestDTO.getSearchType())
                ? requestDTO.getSearchType().toLowerCase() : Constants.EMPTY_STRING;
        switch (searchType) {
            case RelatedPerson.SP_PHONE:
                url = StringUtil.concatString(url, Constants.SP_PHONE);
                break;
            case Constants.SP_NATIONAL_ID:
                url = StringUtil.concatString(url, Constants.SP_NATIONAL_ID);
                break;
            case Constants.SP_VIRTUAL_ID:
                url = StringUtil.concatString(url, Constants.SP_VIRTUAL_ID);
                break;
            case RelatedPerson.SP_NAME:
                url = StringUtil.concatString(url, RelatedPerson.SP_NAME);
                break;
            default:
                if (CommonUtil.isAllNumeric(requestDTO.getSearchText())) {
                    url = StringUtil.concatString(url, Constants.SP_NATIONAL_ID_VIRTUAL_ID_PHONE,
                            Constants.PARAMQUALIFIER_STRING_CONTAINS);
                } else if (CommonUtil.isAllAlphabetic(requestDTO.getSearchText())) {
                    url = StringUtil.concatString(url, Constants.SP_NAME_NATIONAL_ID,
                            Constants.PARAMQUALIFIER_STRING_CONTAINS);
                } else {
                    url = StringUtil.concatString(url, Constants.SP_NATIONAL_ID,
                            Constants.PARAMQUALIFIER_STRING_CONTAINS);
                }
                break;
        }
        return StringUtil.concatString(url, Constants.EQUAL_SYMBOL, Constants.SEARCH_TEXT_FILL_UP);
    }

    /**
     * <p>
     * Constructs a list URL based on the given PatientRequestDTO.
     * </p>
     *
     * @param requestDTO the PatientRequestDTO containing list parameters
     * @return the constructed list URL as a String
     */
    private String constructListURL(PatientRequestDTO requestDTO) {
        String url =
                StringUtil.concatString(ResourceType.Patient.toString(),
                        Constants.QUESTION_MARK, RelatedPerson.SP_ACTIVE, Constants.EQUAL_SYMBOL, String.valueOf(Boolean.TRUE),
                        Constants.AND, Constants.SP_LIST_PATIENT_REGISTRATION, Constants.EQUAL_SYMBOL,
                        requestDTO.getSiteId());
        if (Constants.NUTRITION_LIFESTYLE.equalsIgnoreCase(requestDTO.getType())) {
            url = constructUrlForNutrition(url);
        } else if (Constants.INVESTIGATION.equalsIgnoreCase(requestDTO.getType())) {
            if (Objects.nonNull(requestDTO.getFilter())
                    && Objects.nonNull(requestDTO.getFilter().getLabTestReferredOn())) {
                Map<String, String> datesForFilter = getDatesFilter(requestDTO.getFilter(), new HashMap<>());
                url = StringUtil.concatString(url,
                        Constants.AND,
                        Constants.PARAM_HAS, Constants.COLON,
                        ResourceType.DiagnosticReport.toString(), Constants.COLON,
                        DiagnosticReport.SP_PATIENT, Constants.COLON,
                        Constants.SP_REGISTERED_ISSUED, Constants.EQUAL_SYMBOL,
                        SearchComparator.GE.toCode(),
                        datesForFilter.get(Constants.LAB_TEST_REFERRED_START_DATE),
                        Constants.AND,
                        Constants.PARAM_HAS, Constants.COLON,
                        ResourceType.DiagnosticReport.toString(), Constants.COLON,
                        DiagnosticReport.SP_PATIENT, Constants.COLON,
                        Constants.SP_REGISTERED_ISSUED, Constants.EQUAL_SYMBOL,
                        SearchComparator.LE.toCode(),
                        datesForFilter.get(Constants.LAB_TEST_REFERRED_END_DATE));
            } else {
                url = constructUrlForInvestigation(url);
            }
        } else if (Constants.DISPENSE.equalsIgnoreCase(requestDTO.getType())) {
            if (Objects.nonNull(requestDTO.getFilter())
                    && Objects.nonNull(requestDTO.getFilter().getPrescriptionReferredOn())) {
                Map<String, String> datesForFilter = getDatesFilter(requestDTO.getFilter(), new HashMap<>());
                url = StringUtil.concatString(url,
                        Constants.AND,
                        Constants.PARAM_HAS, Constants.COLON,
                        ResourceType.MedicationRequest.toString(), Constants.COLON,
                        MedicationRequest.SP_PATIENT, Constants.COLON,
                        Constants.SP_ACTIVE_AUTHORED_ON, Constants.EQUAL_SYMBOL,
                        SearchComparator.GE.toCode(),
                        datesForFilter.get(Constants.PRESCRIPTION_REFERRED_START_DATE),
                        Constants.AND,
                        Constants.PARAM_HAS, Constants.COLON,
                        ResourceType.MedicationRequest.toString(), Constants.COLON,
                        MedicationRequest.SP_PATIENT, Constants.COLON,
                        Constants.SP_ACTIVE_AUTHORED_ON, Constants.EQUAL_SYMBOL,
                        SearchComparator.LE.toCode(),
                        datesForFilter.get(Constants.PRESCRIPTION_REFERRED_END_DATE));
            } else {
                url = constructUrlForDispense(url);
            }
        }
        if (Objects.nonNull(requestDTO.getFilter())) {
            url = addFilterInURL(url, requestDTO);
        }
        return url;
    }

    /**
     * <p>
     * Constructs a URL for nutrition lifestyle based on the given URL.
     * </p>
     *
     * @param url the URL to be modified
     * @return the modified URL as a String
     */
    private String constructUrlForNutrition(String url) {
        url = StringUtil.concatString(url, Constants.AND,
                Constants.PARAM_HAS, Constants.COLON,
                ResourceType.Observation.toString(), Constants.COLON,
                Observation.SP_PATIENT, Constants.COLON,
                Constants.SP_NUTRITION_LIFESTYLE_STATUS, Constants.EQUAL_SYMBOL,
                Observation.ObservationStatus.REGISTERED.toCode());
        return url;
    }

    /**
     * <p>
     * Constructs a URL for dispense based on the given URL.
     * </p>
     *
     * @param url the URL to be modified
     * @return the modified URL as a String
     */
    private String constructUrlForDispense(String url) {
        url = StringUtil.concatString(url, Constants.AND,
                Constants.PARAM_HAS, Constants.COLON,
                ResourceType.MedicationRequest.toString(), Constants.COLON,
                MedicationRequest.SP_PATIENT, Constants.COLON,
                MedicationRequest.SP_STATUS, Constants.EQUAL_SYMBOL,
                MedicationRequest.MedicationRequestStatus.ACTIVE.toCode());
        return url;
    }

    /**
     * <p>
     * Constructs a URL for investigation based on the given URL.
     * </p>
     *
     * @param url the URL to be modified
     * @return the modified URL as a String
     */
    private String constructUrlForInvestigation(String url) {
        url = url.replace(Constants.SP_RELATED_PERSON, DiagnosticReport.SP_PATIENT);
        url = url.replace(ResourceType.RelatedPerson.toString(), ResourceType.Patient.toString());
        url = StringUtil.concatString(url, Constants.AND,
                Constants.PARAM_HAS, Constants.COLON,
                ResourceType.DiagnosticReport.toString(), Constants.COLON,
                DiagnosticReport.SP_PATIENT, Constants.COLON,
                DiagnosticReport.SP_STATUS, Constants.EQUAL_SYMBOL,
                DiagnosticReport.DiagnosticReportStatus.REGISTERED.toCode());
        return url;
    }

    /**
     * Adds filters to the given URL based on the provided PatientRequestDTO.
     *
     * @param url the URL to which filters will be added
     * @param patientRequestDTO the PatientRequestDTO containing filter parameters
     * @return the updated URL with filters applied
     */
    private String addFilterInURL(String url, PatientRequestDTO patientRequestDTO) {
        Map<String, String> datesForFilter = getDatesFilter(patientRequestDTO.getFilter(), new HashMap<>());
        if (Constants.ENROLLED.equalsIgnoreCase(patientRequestDTO.getFilter().getEnrollmentStatus())) {
            url = url.replace(StringUtil.concatString(Constants.SP_LIST_PATIENT_REGISTRATION),
                    StringUtil.concatString(Constants.SP_PATIENT_STATUS, Constants.EQUAL_SYMBOL,
                            Constants.ENROLLED, Constants.AND, Patient.SP_ORGANIZATION));
        } else if (Constants.NOT_ENROLLED.equalsIgnoreCase(patientRequestDTO.getFilter().getEnrollmentStatus())) {
            url = url.concat(StringUtil.concatString(Constants.AND, Constants.SP_PATIENT_STATUS, Constants.EQUAL_SYMBOL,
                    FhirConstants.SCREENED, Constants.COMMA,
                    FhirConstants.ASSESSED, Constants.COMMA,
                    FhirConstants.MEDICAL_REVIEWED));
        }
        if (Boolean.TRUE.equals(patientRequestDTO.getFilter().getIsRedRiskPatient())) {
            url = url.concat(Constants.FILTER_RED_RISK);
        }
        if (Objects.nonNull(patientRequestDTO.getFilter().getCvdRiskLevel())) {
            url = url.concat(Constants.FILTER_CVD_RISK_LEVEL)
                    .concat(patientRequestDTO.getFilter().getCvdRiskLevel());
        }
        if (Objects.nonNull(patientRequestDTO.getFilter().getAssessmentDate())) {
            url = url.concat(Constants.FILTER_ASSESSMENT_DATE).concat(SearchComparator.GE.toCode())
                    .concat(datesForFilter.get(Constants.ASSESSMENT_START_DATE));
            url = url.concat(Constants.FILTER_ASSESSMENT_DATE).concat(SearchComparator.LE.toCode())
                    .concat(datesForFilter.get(Constants.ASSESSMENT_END_DATE));

        }
        if (Objects.nonNull(patientRequestDTO.getFilter().getMedicalReviewDate())) {
            url = url.concat(Constants.FILTER_MEDICAL_REVIEW_DATE).concat(SearchComparator.GE.toCode())
                    .concat(datesForFilter.get(Constants.MEDICAL_REVIEW_START_DATE));
            url = url.concat(Constants.FILTER_MEDICAL_REVIEW_DATE).concat(SearchComparator.LE.toCode())
                    .concat(datesForFilter.get(Constants.MEDICAL_REVIEW_END_DATE));
        }
        return url;
    }

    /**
     * Adds sorting parameters to the given URL based on the provided PatientRequestDTO.
     *
     * @param url the URL to which sorting parameters will be added
     * @param patientRequestDTO the PatientRequestDTO containing sorting parameters
     * @return the updated URL with sorting parameters applied
     */
    private String addSortInURL(String url, PatientRequestDTO patientRequestDTO) {
        if (Boolean.TRUE.equals(patientRequestDTO.getSort().getIsHighLowBg())) {
            url = url.replace(ResourceType.Patient.toString(), ResourceType.Observation.toString());
            url = url.replace(ResourceType.RelatedPerson.toString(), ResourceType.Observation.toString());
            url =
                    url.replace(Constants.AND, StringUtil.concatString(Constants.AND, RelatedPerson.SP_PATIENT,
                            Constants.PERIOD)).replace(Constants.QUESTION_MARK,
                            StringUtil.concatString(Constants.QUESTION_MARK,
                                    RelatedPerson.SP_PATIENT,
                                    Constants.PERIOD));
            url = url.concat(Constants.INCLUDE_OBSERVATION_PATIENT);
            url = StringUtil.concatString(url, Constants.AND, Observation.SP_IDENTIFIER, Constants.EQUAL_SYMBOL,
                    FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL, Constants.VERTICAL_BAR,
                    Constants.OBSERVATION_VITAL_SIGNS);
            url = url.concat(Constants.SORT_HIGH_LOW_BG);
        } else if (Boolean.TRUE.equals(patientRequestDTO.getSort().getIsHighLowBp())) {
            url = url.replace(ResourceType.Patient.toString(), ResourceType.Observation.toString());
            url = url.replace(ResourceType.RelatedPerson.toString(), ResourceType.Observation.toString());
            url = url.replace(Constants.AND, StringUtil.concatString(Constants.AND, RelatedPerson.SP_PATIENT,
                    Constants.PERIOD)).replace(Constants.QUESTION_MARK, StringUtil.concatString(Constants.QUESTION_MARK,
                    RelatedPerson.SP_PATIENT,
                    Constants.PERIOD));
            url = url.concat(Constants.INCLUDE_OBSERVATION_PATIENT);
            url = StringUtil.concatString(url, Constants.AND, Observation.SP_IDENTIFIER, Constants.EQUAL_SYMBOL,
                    FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL, Constants.VERTICAL_BAR,
                    Constants.OBSERVATION_VITAL_SIGNS);
            url = url.concat(Constants.SORT_HIGH_LOW_BP);
        } else if (Boolean.TRUE.equals(patientRequestDTO.getSort().getIsAssessmentDueDate())) {
            url = url.replace(ResourceType.Patient.toString(), ResourceType.Appointment.toString());
            url = url.replace(ResourceType.RelatedPerson.toString(), ResourceType.Appointment.toString());
            url = url.replace(Constants.AND, StringUtil.concatString(Constants.AND, RelatedPerson.SP_PATIENT,
                    Constants.PERIOD)).replace(Constants.QUESTION_MARK, StringUtil.concatString(Constants.QUESTION_MARK,
                    RelatedPerson.SP_PATIENT,
                    Constants.PERIOD));
            url =
                    url.concat(StringUtil.concatString(Constants.AND, RelatedPerson.SP_IDENTIFIER,
                            Constants.EQUAL_SYMBOL, FhirIdentifierConstants.APPOINTMENT_TYPE_SYSTEM_URL,
                            Constants.VERTICAL_BAR, Constants.HYPERTENSION_DIAGNOSIS_VALUE));
            url = url.concat(Constants.INCLUDE_APPOINTMENT_PATIENT);
            url = url.concat(Constants.SORT_ASSESSMENT_DATE);
        } else if (Boolean.TRUE.equals(patientRequestDTO.getSort().getIsMedicalReviewDueDate())) {
            url = url.replace(ResourceType.Patient.toString(), ResourceType.Appointment.toString());
            url = url.replace(ResourceType.RelatedPerson.toString(), ResourceType.Appointment.toString());
            url = url.replace(Constants.AND, StringUtil.concatString(Constants.AND, RelatedPerson.SP_PATIENT,
                    Constants.PERIOD)).replace(Constants.QUESTION_MARK, StringUtil.concatString(Constants.QUESTION_MARK,
                    RelatedPerson.SP_PATIENT,
                    Constants.PERIOD));
            url = url.concat(StringUtil.concatString(Constants.AND, RelatedPerson.SP_IDENTIFIER,
                    Constants.EQUAL_SYMBOL, FhirIdentifierConstants.APPOINTMENT_TYPE_SYSTEM_URL,
                    Constants.VERTICAL_BAR, Constants.MEDICAL_REVIEW.toLowerCase()));
            url = url.concat(Constants.INCLUDE_APPOINTMENT_PATIENT);
            url = url.concat(Constants.SORT_MEDICAL_REVIEW_DATE);
        } else if (Boolean.TRUE.equals(patientRequestDTO.getSort().getIsRedRisk())) {
            url = url.concat(Constants.SORT_RED_RISK);
        }
        return url;
    }

    /**
     * Get count by URL
     *
     * @param url - URL
     * @return - Total count return in bundle
     */
    private int getCount(String url) {
        if (url.startsWith(ResourceType.RelatedPerson.toString())
                || url.startsWith(ResourceType.Patient.toString())) {
            url = StringUtil.concatString(url, Constants.AND, Constants.PARAM_COUNT, Constants.EQUAL_SYMBOL, Constants.ZERO_STRING);
        } else {
            url = StringUtil.concatString(url,
                    Constants.AND, Constants.PARAM_SEARCH_TOTAL_MODE, Constants.EQUAL_SYMBOL, Constants.ACCURATE,
                    Constants.AND, Constants.PARAM_COUNT, Constants.EQUAL_SYMBOL, String.valueOf(Constants.MAX_LIMIT));
        }
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(url);
        return bundle.getEntry().size() != bundle.getTotal() ? Math.abs(bundle.getEntry().size() - bundle.getTotal()) :
                bundle.getTotal();
    }


    /**
     * Process search patient details bundle and
     * convert into person details DTO
     *
     * @param entryComponent - Search patient FHIR bundle Entity.
     * @return converted PersonDetailsDTO entity.
     */
    private SearchPersonDetailsDTO processSearchPatients(Bundle.BundleEntryComponent entryComponent) {
        SearchPersonDetailsDTO searchPersonDetailsDTO = new SearchPersonDetailsDTO();

        if (entryComponent.getResource() instanceof RelatedPerson relatedPersonResource) {
            searchPersonDetailsDTO.setRelatedPerson(relatedPersonResource);
        } else if (entryComponent.getResource() instanceof Patient patient) {
            searchPersonDetailsDTO.setPatient(patient);
        }
        return searchPersonDetailsDTO;
    }

    /**
     * {@inheritDoc}
     */
    public PatientDetailsDTO searchPatientDetails(RequestDTO requestDTO) {
        return searchPatientDetails(requestDTO, Boolean.TRUE.equals(requestDTO.getScopeToCurrentUser()));
    }

    private PatientDetailsDTO searchPatientDetails(RequestDTO requestDTO, boolean scopeToCurrentUser) {
        String searchRelatedPersonQuery = String.format(
                Constants.SEARCH_RELATED_PERSON,
                requestDTO.getId());
        // Cross-district unless the caller opts in with scopeToCurrentUser (UHIS-2180 follow-up): left unscoped
        // by default so callers other than tele-support keep the existing cross-district lookup.
        Bundle bundle = scopeToCurrentUser
                ? restApiUtil.getBatchRequestForCurrentUser(searchRelatedPersonQuery)
                : restApiUtil.getBatchRequest(searchRelatedPersonQuery);
        String searchVitalSigns = String.format(Constants.SEARCH_VITAL_SIGNS_BY_RELATED_PERSON, FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                Constants.OBSERVATION_VITAL_SIGNS,
                requestDTO.getId());
        Bundle vitalResponsBundle = scopeToCurrentUser
                ? restApiUtil.getBatchRequestForCurrentUser(searchVitalSigns)
                : restApiUtil.getBatchRequest(searchVitalSigns);
        spiceConverter.addBundleEntries(vitalResponsBundle, bundle);
        PatientDetailsDTO patientDetailsDTO = new PatientDetailsDTO();
        SearchPersonDetailsDTO searchPersonDetailsDTO;
        if (Objects.nonNull(bundle) && !bundle.getEntry().isEmpty()) {
            searchPersonDetailsDTO = processSearchPatientDetails(bundle);
            patientDetailsDTO = scopeToCurrentUser
                    ? searchPersonDetailsConverter.constructSearchPersonDetails(searchPersonDetailsDTO,
                            requestDTO.getType(), true)
                    : searchPersonDetailsConverter.constructSearchPersonDetails(searchPersonDetailsDTO,
                            requestDTO.getType());
            if (!Objects.isNull(searchPersonDetailsDTO.getPatient())) {
                requestDTO.setPatientReference(searchPersonDetailsDTO.getPatient().getIdPart());
                patientDetailsDTO.setPatientReference(searchPersonDetailsDTO.getPatient().getIdPart());
                ConfirmDiagnosisDTO confirmDiagnosisDTO = getPatientDiagnosisDetails(requestDTO, Boolean.TRUE);
                ConfirmDiagnosisDTO diagnosisDTOS = addMentalHealthDetails(patientDetailsDTO, confirmDiagnosisDTO);
                patientDetailsDTO.setConfirmDiagnosis(diagnosisDTOS);
                patientDetailsDTO.setPatientConfirmDiagnosis(extractConfirmDiagnosisNames(diagnosisDTOS));
            } else {
                addMentalHealthDetails(patientDetailsDTO, null);
            }
            patientDetailsDTO.setInitialReviewed(patientVisitService.getPatientMedicalReviewStatus(requestDTO.getId()));
            if (Objects.nonNull(searchPersonDetailsDTO.getRelatedPerson())) {
                patientDetailsDTO.setProvisionalDiagnosis(
                        getProvisionalDiagnosisDetails(searchPersonDetailsDTO.getRelatedPerson().getIdPart(),
                                scopeToCurrentUser));
            }
        } else {
            Logger.logInfo("No mapping related person found for search Id" + requestDTO.getId());
        }
        return patientDetailsDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<PatientDetailsDTO> getPatientDetailsByVillageIds(RequestDTO requestDTO) {
        List<PatientDetailsDTO> patientDetails = new ArrayList<>();
        List<String> villageIdentifiers = requestDTO.getVillageIds().stream()
                .map(village -> StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL,
                        Constants.VERTICAL_BAR, String.valueOf(village))).toList();
        String url = String.format(Constants.RELATED_PERSON_QUERY_BASED_ON_VILLAGE, String.join(Constants.COMMA, villageIdentifiers));
        Calendar calendar = Calendar.getInstance();
        if (Objects.nonNull(requestDTO.getLastSyncTime())) {
            calendar.setTime(requestDTO.getLastSyncTime());
            url = StringUtil.concatString(url,
                    String.format(Constants.LAST_UPDATED_GE_PARAM, DateUtil.getISOString(calendar)));
        }
        calendar.setTime(requestDTO.getCurrentSyncTime());
        url = StringUtil.concatString(url,
                String.format(Constants.LAST_UPDATED_LT_PARAM, DateUtil.getISOString(calendar)));
        url = StringUtil.concatString(url, Constants.AND, String.format(Constants.PAGINATE_PARAMS,
                requestDTO.getLimit(), requestDTO.getSkip()));
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(url);

        if (Objects.nonNull(bundle) && !bundle.getEntry().isEmpty()) {
            Map<String, Patient> patientMap = new HashMap<>();
            Map<String, RelatedPerson> relatedPersonMap = new HashMap<>();
            Map<String, SearchPersonDetailsDTO> searchPersonDetailsMap = new HashMap<>();
            for (Bundle.BundleEntryComponent component: bundle.getEntry()) {
                if (component.getResource() instanceof RelatedPerson relatedPerson) {
                    relatedPersonMap.put(relatedPerson.getIdPart(), relatedPerson);
                } else if (component.getResource() instanceof Patient patient) {
                    patientMap.put(patient.getIdPart(), patient);
                }
            }
            Set<String> relatedPersonIds = relatedPersonMap.keySet();
            Bundle vitalResponsBundle = null;
            if (!relatedPersonIds.isEmpty()) {
                String searchVitalSignsUrl = String.format(Constants.SEARCH_VITAL_SIGNS_BY_RELATED_PERSONS,
                        FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                        FhirConstants.VITAL_SIGNS_IDENTIFIER,
                        String.join(Constants.COMMA, relatedPersonIds));
                searchVitalSignsUrl = StringUtil.concatString(searchVitalSignsUrl, Constants.AND,
                        String.format(Constants.COUNT_PARAM, relatedPersonIds.size()));
                vitalResponsBundle = restApiUtil.getBatchRequestForCurrentUser(searchVitalSignsUrl);
            }
            if (Objects.nonNull(vitalResponsBundle) && !vitalResponsBundle.getEntry().isEmpty()) {
                for (Bundle.BundleEntryComponent component : vitalResponsBundle.getEntry()) {
                    if (component.getResource() instanceof Observation observation) {
                        String relatedPersonId = observation.getPerformer().stream()
                                .filter(reference -> reference != null &&
                                        reference.getReference() != null &&
                                        !reference.getReference().isEmpty() &&
                                        reference.getReference().contains(ResourceType.RelatedPerson.name()))
                                .findFirst()
                                .map(reference -> reference.getReference().split(Constants.FORWARD_SLASH)[1])
                                .orElse(null);
                        if (Objects.nonNull(relatedPersonId)) {
                            SearchPersonDetailsDTO searchPersonDetailsDTO = searchPersonDetailsMap.getOrDefault(
                                    relatedPersonId, new SearchPersonDetailsDTO());
                            spiceConverter.setObservationDetails(observation, searchPersonDetailsDTO);
                            searchPersonDetailsMap.put(relatedPersonId, searchPersonDetailsDTO);
                        }
                    }
                }
            }
            for (String relatedPersonId : relatedPersonMap.keySet()) {
                SearchPersonDetailsDTO searchPersonDetailsDTO = searchPersonDetailsMap.getOrDefault(relatedPersonId,
                        new SearchPersonDetailsDTO());
                RelatedPerson relatedPerson = relatedPersonMap.get(relatedPersonId);
                searchPersonDetailsDTO.setRelatedPerson(relatedPerson);
                searchPersonDetailsDTO.setPatient(patientMap.get(
                        fhirUtils.getIdFromReference(relatedPerson.getPatient().getReference())));
                PatientDetailsDTO patientDetailDTO = searchPersonDetailsConverter
                        .constructSearchPersonDetails(searchPersonDetailsDTO, Constants.OFFLINE_ASSESSMENT);
                if (!Objects.isNull(searchPersonDetailsDTO.getPatient())) {
                    requestDTO.setPatientReference(searchPersonDetailsDTO.getPatient().getIdPart());
                    ConfirmDiagnosisDTO confirmDiagnosisDTO = getPatientDiagnosisDetails(requestDTO, Boolean.TRUE);
                    ConfirmDiagnosisDTO diagnosisDTOS = addMentalHealthDetails(patientDetailDTO, confirmDiagnosisDTO);
                    patientDetailDTO.setConfirmDiagnosis(diagnosisDTOS);
                } else {
                    addMentalHealthDetails(patientDetailDTO, null);
                }
                patientDetailDTO.setIsActive(Objects.nonNull(searchPersonDetailsDTO.getPatient())
                        ? searchPersonDetailsDTO.getPatient().getActive()
                        : searchPersonDetailsDTO.getRelatedPerson().getActive());
                patientDetails.add(patientDetailDTO);
            }
        }
        return patientDetails;
    }

    /**
     * <P>
     * Retrieves the provisional diagnosis details for a given patient.
     * </P>
     *
     * @param memberId the ID of the patient whose provisional diagnosis details are to be retrieved
     * @return a List of Strings containing the text of each provisional diagnosis
     */
    private List<String> getProvisionalDiagnosisDetails(String memberId, boolean scopeToCurrentUser) {
        List<String> provisionalDiagnosis = new ArrayList<>();
        String url =  String.format(Constants.PROVISIONAL_DIAGNOSIS_QUERY, memberId);
        // Cross-district unless the caller opts in with scopeToCurrentUser (UHIS-2180 follow-up): left unscoped
        // by default so callers other than tele-support keep the existing cross-district lookup.
        Bundle bundle = scopeToCurrentUser
                ? restApiUtil.getAllPagesForCurrentUser(url)
                : restApiUtil.getAllPages(url);
        if (!Objects.isNull(bundle.getEntry()) && !bundle.getEntry().isEmpty()) {
            provisionalDiagnosis = fhirAssessmentMapper.getProvisionalDiagnosisDetails(bundle);
        }
        return provisionalDiagnosis;
    }

    private ConfirmDiagnosisDTO addMentalHealthDetails(PatientDetailsDTO patientDetailsDTO, ConfirmDiagnosisDTO confirmDiagnosisDTO) {
        List<String> mentalLevels = new ArrayList<>();
        if (Objects.isNull(confirmDiagnosisDTO) || (Objects.nonNull(confirmDiagnosisDTO)
                && (Objects.isNull(confirmDiagnosisDTO.getMentalHealthLevels())
                || confirmDiagnosisDTO.getMentalHealthLevels().isEmpty()))) {
            if (isPhqScoreAtOrAbove(patientDetailsDTO.getPhq4FirstScore(), Constants.TWO)) {
                mentalLevels.add(Constants.GAD7);
            }
            if (isPhqScoreAtOrAbove(patientDetailsDTO.getPhq4SecondScore(), Constants.TWO)) {
                mentalLevels.add(Constants.PHQ9);
            }
        }
        if (Objects.nonNull(confirmDiagnosisDTO) && Objects.nonNull(confirmDiagnosisDTO.getMentalHealthLevels()) &&
                !confirmDiagnosisDTO.getMentalHealthLevels().isEmpty()) {
            mentalLevels.addAll(confirmDiagnosisDTO.getMentalHealthLevels());
        }
        if(mentalLevels.isEmpty()) {
            mentalLevels.add(Constants.PHQ4);
        }
        patientDetailsDTO.setMentalHealthLevels(mentalLevels);
        return confirmDiagnosisDTO;
    }

    /**
     * Flattens confirm-diagnosis map entries to display names for {@code patientConfirmDiagnosis}.
     */
    private List<String> extractConfirmDiagnosisNames(ConfirmDiagnosisDTO confirmDiagnosisDTO) {
        if (Objects.isNull(confirmDiagnosisDTO) || Objects.isNull(confirmDiagnosisDTO.getDiagnosis())
                || confirmDiagnosisDTO.getDiagnosis().isEmpty()) {
            return new ArrayList<>();
        }
        return confirmDiagnosisDTO.getDiagnosis().stream()
                .map(diagnosis -> diagnosis.get(Constants.NAME))
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();
    }

    private boolean isPhqScoreAtOrAbove(String score, int threshold) {
        if (Objects.isNull(score) || score.isBlank()) {
            return false;
        }
        try {
            return threshold <= (int) Double.parseDouble(score.trim());
        } catch (NumberFormatException exception) {
            Logger.logError("Invalid PHQ score value: " + score, exception);
            return false;
        }
    }

    /**
     * Process search patient details bundle and
     * convert into person details DTO
     *
     * @param bundle - Search patient FHIR bundle Entity.
     * @return converted PersonDetailsDTO entity.
     */
    private SearchPersonDetailsDTO processSearchPatientDetails(Bundle bundle) {
        SearchPersonDetailsDTO searchPersonDetailsDTO = new SearchPersonDetailsDTO();

        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .forEach(resource -> {
                    if (resource instanceof RelatedPerson relatedPersonResource) {
                        searchPersonDetailsDTO.setRelatedPerson(relatedPersonResource);
                    } else if (resource instanceof Observation observationResource) {
                        spiceConverter.setObservationDetails(observationResource, searchPersonDetailsDTO);
                    } else if (resource instanceof Patient patientResource) {
                        searchPersonDetailsDTO.setPatient(patientResource);
                    }
                });
        return searchPersonDetailsDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PregnancyDetailsDTO createPregnancyDetails(PregnancyDetailsDTO pregnancyDetailsDTO) {
        fhirUtils.initiateCodesMap();
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String url = String.format(Constants.GET_MEMBER_ID, pregnancyDetailsDTO.getMemberReference());
        Bundle relatedPersonBundle = restApiUtil.getBatchRequestForCurrentUser(url);
        RelatedPerson relatedPerson = (RelatedPerson) relatedPersonBundle.getEntry().getFirst().getResource();
        Patient patient = null;
        if (Objects.nonNull(pregnancyDetailsDTO.getPatientReference())) {
            patient = restApiUtil.getPatientById(StringUtil.concatString(restApiUtil.getReadBaseUrlForCurrentUser(), FhirConstants.PATIENT,
                    Constants.FORWARD_SLASH, pregnancyDetailsDTO.getPatientReference()));
        } else {
            patient = patientConverter.createPatientFromRelatedPerson(relatedPerson);
        }
        if (Objects.nonNull(pregnancyDetailsDTO.getNcdPatientStatus())) {
            createPatientStatus(pregnancyDetailsDTO, bundle);
        }
        if (Objects.nonNull(pregnancyDetailsDTO.getActualDeliveryDate())) {
            Bundle conditionBundle = restApiUtil.getAllPagesForCurrentUser(String.format(Constants.CONDITION_QUERY_VERIFICATION_STATUS, pregnancyDetailsDTO.getPatientReference()));
            for (Bundle.BundleEntryComponent resource : conditionBundle.getEntry()) {
                Condition condition = (Condition) resource.getResource();
                condition.getIdentifier().forEach(identifier -> {
                    if (identifier.getSystem().equals(FhirIdentifierConstants.PATIENT_DIAGNOSIS_NCD_IDENTIFIER_SYSTEM_URL)) {
                        Condition ncdCondition = removeNCDDiagnosis(condition);
                        commonConverter.setConditionInBundle(bundle, ncdCondition,
                                FhirConstants.PATIENT_STATUS_DIABETES_IDENTIFIER_URL, Boolean.TRUE,
                                pregnancyDetailsDTO.getProvenance());
                    } else if (identifier.getSystem().equals(FhirIdentifierConstants.PATIENT_DIAGNOSIS_PREGNANCY_IDENTIFIER_URL)) {
                        Condition maternalHealthCondition = removeMaternalHealthDiagnosis(condition);
                        commonConverter.setConditionInBundle(bundle, maternalHealthCondition,
                                FhirConstants.PATIENT_STATUS_DIABETES_IDENTIFIER_URL, Boolean.TRUE,
                                pregnancyDetailsDTO.getProvenance());
                    }
                });
            }
            pregnancyDetailsDTO.setIsPregnant(Boolean.FALSE);
            pregnancyDetailsDTO.setIsPregnancyRisk(Boolean.FALSE);
        }

        Encounter encounter = encounterConverter.createEncounter(patient, relatedPerson, null, null,
                Objects.isNull(pregnancyDetailsDTO.getProvenance().getModifiedDate())
                        ? new Date() : pregnancyDetailsDTO.getProvenance().getModifiedDate());
        if (Objects.nonNull(pregnancyDetailsDTO.getPatientVisitId())) {
            encounter.setPartOf(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Encounter),
                    Constants.FORWARD_SLASH, pregnancyDetailsDTO.getPatientVisitId())));
        }
        encounter.setStatus(Encounter.EncounterStatus.INPROGRESS);
        encounter.setServiceProvider(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Organization),
                Constants.FORWARD_SLASH, pregnancyDetailsDTO.getProvenance().getOrganizationId())));
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(pregnancyDetailsDTO.getType());

        Observation pregnancyObservation = createPregnancyObservation(pregnancyDetailsDTO, encounter);
        Observation temperatureObservation = createTemperatureObservation(pregnancyDetailsDTO, encounter);
        Observation weightObservation = createWeightObservation(pregnancyDetailsDTO, encounter);
        Condition diagnosisCondition = createDiagnosisCondition(pregnancyDetailsDTO, encounter, patient, relatedPerson);

        commonConverter.setPatientDetailsInBundle(bundle, patient, FhirConstants.PATIENT_IDENTIFIER_URL,
                pregnancyDetailsDTO.getProvenance());
        commonConverter.setResourceInBundle(bundle, encounter, FhirConstants.ENCOUNTER_IDENTIFIER_URL,
                FhirConstants.ENCOUNTER_ID, String.valueOf(ResourceType.Encounter), pregnancyDetailsDTO.getProvenance());
        commonConverter.setResourceInBundle(bundle, diagnosisCondition, FhirConstants.CONDITION_IDENTIFIER_URL,
                FhirConstants.CONDITION_ID, String.valueOf(ResourceType.Condition), pregnancyDetailsDTO.getProvenance());

        setObservationDetails(bundle, pregnancyObservation, FhirConstants.PREGNANCY_IDENTIFIER_URL, patient,
                relatedPerson, pregnancyDetailsDTO.getProvenance());
        setObservationDetails(bundle, temperatureObservation, FhirConstants.TEMPERATURE_IDENTIFIER_URL,
                patient, relatedPerson, pregnancyDetailsDTO.getProvenance());
        setObservationDetails(bundle, weightObservation, FhirConstants.WEIGHT_IDENTIFIER_URL,
                patient, relatedPerson, pregnancyDetailsDTO.getProvenance());

        Observation vitalSignsObservation = createVitalSignsObservation(bundle, relatedPerson,
                pregnancyDetailsDTO.getProvenance());
        setObservationDetails(bundle, vitalSignsObservation, FhirConstants.VITAL_SIGNS_IDENTIFIER_URL,
                patient, null, pregnancyDetailsDTO.getProvenance());

        fhirBundlePoster.post(bundle);
        return pregnancyDetailsDTO;
    }

    /**
     * <p>
     * Removes maternal health diagnoses from the given pregnancy details.
     * </p>
     *
     * @param maternalHealthCondition The condition,
     *                            including any maternal health diagnoses to be removed.
     */
    private Condition removeMaternalHealthDiagnosis(Condition maternalHealthCondition) {
        maternalHealthCondition.setVerificationStatus(fhirUtils.setCodes(Constants.UNCONFIRMED));
        return maternalHealthCondition;
    }

    /**
     * <p>
     * Removes NCD diagnoses from the given pregnancy details.
     * </p>
     *
     * @param ncdCondition The condition,
     *                            including any NCD diagnoses to be removed.
     */
    private Condition removeNCDDiagnosis(Condition ncdCondition) {
        List<CodeableConcept> categories = ncdCondition.getCategory();
        List<CodeableConcept> newCategories = new ArrayList<>();
        categories.forEach(category -> {
            if (!category.getText().equals(Constants.GESTATIONAL_DIABETES_MELLITUS)) {
                newCategories.add(category);
            }
        });
        ncdCondition.setCategory(newCategories);
        if (newCategories.isEmpty()) {
            ncdCondition.setVerificationStatus(fhirUtils.setCodes(Constants.UNCONFIRMED));
        }
        return ncdCondition;
    }

    /**
     * Creates a FHIR Condition resource for disability when a Patient is created from a member with disability present.
     *
     * @param subjectReference FullUrl or reference to the Patient (e.g. urn:uuid:xxx or Patient/id).
     * @return Condition with code "Disability", active clinical status, subject set to the given reference.
     */
    private Condition createDisabilityCondition(String subjectReference) {
        Condition condition = new Condition();
        condition.addIdentifier()
                .setSystem(FhirIdentifierConstants.CONDITION_TYPE_SYSTEM_URL)
                .setValue("disability");
        CodeableConcept code = new CodeableConcept();
        code.addCoding(new Coding(FhirIdentifierConstants.DISABILITY_CONDITION_SYSTEM_URL, "disability", "Disability"));
        code.setText("Disability");
        condition.setCode(code);
        CodeableConcept clinicalStatus = new CodeableConcept();
        clinicalStatus.addCoding(new Coding(Constants.CONDITION_CLINCAL_STATUS_SYSTEM, Constants.CLINCAL_STATUS_CODE_ACTIVE, Constants.CLINCAL_STATUS_DISPLAY_ACTIVE));
        condition.setClinicalStatus(clinicalStatus);
        condition.setVerificationStatus(fhirUtils.setCodes(Constants.UNCONFIRMED));
        condition.setRecordedDate(new Date());
        condition.setSubject(new Reference(subjectReference));
        return condition;
    }

    /**
     * Creates a disability Condition and adds it to the given bundle. Used when creating a patient with disability present.
     *
     * @param subjectFullUrl fullUrl or reference of the Patient
     * @param bundle         FHIR transaction bundle
     * @param provenance     provenance for the bundle entry
     */
    private void addDisabilityConditionToBundle(String subjectFullUrl, Bundle bundle, ProvenanceDTO provenance) {
        Condition disabilityCondition = createDisabilityCondition(subjectFullUrl);
        String conditionUuid = fhirUtils.getUniqueId();
        String conditionFullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, conditionUuid);
        String conditionUrl = StringUtil.concatString(String.valueOf(ResourceType.Condition), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, conditionUuid);
        fhirUtils.setBundle(conditionUrl, conditionFullUrl, Bundle.HTTPVerb.POST, disabilityCondition, bundle, provenance);
    }

    /**
     * Process and create FHIR weight observation based on given
     * pregnancy details
     *
     * @param pregnancyDetailsDTO    The pregnancy details
     * @param encounter     The FHIR Encounter entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createWeightObservation(PregnancyDetailsDTO pregnancyDetailsDTO, Encounter encounter) {
        Observation observation = null;
        if (Objects.nonNull(pregnancyDetailsDTO.getWeight())) {
            observation = commonConverter.createBasicObservation(pregnancyDetailsDTO.getWeight(),
                    pregnancyDetailsDTO.getProvenance().getModifiedDate(), MetaCodeConstants.WEIGHT_KEY,
                    FhirConstants.KG_CODE, FhirConstants.WEIGHT, Constants.OBSERVATION_WEIGHT);
            commonConverter.setObservationEncounterAndOrganization(observation, null, encounter);
            commonConverter.setObservationText(observation, FhirConstants.WEIGHT);
        }
        return  observation;
    }

    /**
     * Create a new pregnancy observation based on the pregnancy details.
     *
     * @param pregnancyDetailsDTO The assessment details for the given patient.
     * @param encounter           The FHIR Encounter entity.
     * @return {@link Observation} Converted FHIR Observation entity.
     */
    private Observation createPregnancyObservation(PregnancyDetailsDTO pregnancyDetailsDTO, Encounter encounter) {
        String url = String.format(Constants.FETCH_LATEST_OBSERVATION_QUERY, FhirConstants.PREGNANCY.toLowerCase(),
                Observation.ObservationStatus.PRELIMINARY.name().toLowerCase(),
                pregnancyDetailsDTO.getMemberReference());
        Bundle pregnancyBundle = restApiUtil.getBatchRequestForCurrentUser(url);
        Observation observation = null;
        if (pregnancyBundle.getEntry().isEmpty()) {
            observation = pregnancyConverter.createPregnancyObservation(pregnancyDetailsDTO);
        } else {
            Observation pregnancyObservation = (Observation) pregnancyBundle.getEntry().getFirst().getResource();
            observation = pregnancyConverter.updatePregnancyObservation(pregnancyObservation, pregnancyDetailsDTO);
        }
        commonConverter.setObservationEncounterAndOrganization(observation, null, encounter);
        return observation;
    }

    /**
     * Process and create FHIR Temperature observation based on given
     * assessment details
     *
     * @param pregnancyDetailsDTO The patient pregnancy details
     * @param encounter           The FHIR Encounter entity
     * @return Converted FHIR Observation entity.
     */
    private Observation createTemperatureObservation(PregnancyDetailsDTO pregnancyDetailsDTO, Encounter encounter) {
        Observation observation = null;
        if (Objects.nonNull(pregnancyDetailsDTO.getTemperature())) {
            observation = commonConverter.createBasicObservation(pregnancyDetailsDTO.getTemperature(),
                    pregnancyDetailsDTO.getProvenance().getModifiedDate(), MetaCodeConstants.TEMPERATURE_KEY,
                    FhirConstants.CELSIUS_CODE, FhirConstants.TEMPERATURE, Constants.OBSERVATION_TEMPERATURE);
            commonConverter.setObservationEncounterAndOrganization(observation, null, encounter);
            commonConverter.setObservationText(observation, FhirConstants.TEMPERATURE);
        }
        return observation;
    }

    /**
     * Set observation details in FHIR bundle resource
     *
     * @param bundle        The FHIR bundle resource
     * @param observation   The FHIR Observation entity
     * @param identifierUrl The Observation identifier url
     */
    private void setObservationDetails(Bundle bundle, Observation observation, String identifierUrl,
                                       Patient patient, RelatedPerson relatedPerson, ProvenanceDTO provenanceDTO) {
        if (Objects.nonNull(observation)) {
            commonConverter.setObservationReference(observation, patient, relatedPerson);
            commonConverter.setObservationDetailsInBundle(bundle, observation, identifierUrl, provenanceDTO);
            observation.addPerformer(new Reference(String.format(FhirConstants.ORGANIZATION_ID,
                    provenanceDTO.getOrganizationId())));
        }
    }

    /**
     * Create the condition for the pregnancy diagnosis
     *
     * @param pregnancyDetailsDTO pregnanciesDetailsDTO which contains the patient pregnancy details
     * @param encounter           the encounter resource
     * @param patient             the patient resource
     * @param relatedPerson       the related person resource
     * @return condition resource
     */
    private Condition createDiagnosisCondition(PregnancyDetailsDTO pregnancyDetailsDTO, Encounter encounter,
                                               Patient patient, RelatedPerson relatedPerson) {
        Condition condition = null;
        if (Objects.nonNull(pregnancyDetailsDTO.getDiagnosis()) && !pregnancyDetailsDTO.getDiagnosis().isEmpty()) {
            condition = getPregnancyCondition(pregnancyDetailsDTO.getMemberReference());
            conditionConverter.convertPregnancyDiagnosisToCondition(condition, pregnancyDetailsDTO);
            commonConverter.setConditionMetaDetails(condition, encounter, patient, relatedPerson);
            condition.setText(commonConverter.getNarrative(FhirConstants.PREGNANCY));
        }
        return condition;
    }

    /**
     * Fetch the condition associated with the patient pregnancy observation
     *
     * @param relatedPersonFhirId related person fhir id to fetch the condition
     * @return the condition associated with the patient pregnancy observation
     */
    private Condition getPregnancyCondition(String relatedPersonFhirId) {
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(
                Constants.PREGNANCY_CONDITION_QUERY, FhirConstants.PREGNANCY, relatedPersonFhirId));
        if (bundle.getEntry().isEmpty()) {
            return new Condition();
        }
        return (Condition) bundle.getEntry().get(0).getResource();
    }

    /**
     * Process and create FHIR vital signs observation based on given
     * bundle details
     *
     * @param bundle        The FHIR bundle entity it contains patient vital observations.
     * @param relatedPerson The FHIR RelatedPerson entity.
     * @param provenanceDTO The ProvenanceDTO entity to store performers information
     * @return Converted FHIR Observation entity.
     */
    private Observation createVitalSignsObservation(Bundle bundle, RelatedPerson relatedPerson,
                                                    ProvenanceDTO provenanceDTO) {
        VitalSignsDTO vitalSignsDTO = new VitalSignsDTO();
        vitalSignsDTO.setRelatedPersonId(relatedPerson.getIdPart());
        vitalSignsDTO.setProvenanceDTO(provenanceDTO);
        vitalSignsDTO.setPregnancyObservation(commonConverter.getObservationFromBundleByIdentifier(
                bundle, FhirConstants.PREGNANCY_IDENTIFIER_URL));
        vitalSignsDTO.setTemperatureObservation(commonConverter.getObservationFromBundleByIdentifier(
                bundle, FhirConstants.TEMPERATURE_IDENTIFIER_URL));
        vitalSignsDTO.setWeightObservation(commonConverter.getObservationFromBundleByIdentifier(
                bundle, FhirConstants.WEIGHT_IDENTIFIER_URL));
        Observation observation = vitalSignsConverter.createOrUpdateVitalSigns(vitalSignsDTO, bundle);
        commonConverter.setObservationText(observation, FhirConstants.VITAL_SIGNS);
        return observation;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PregnancyDetailsDTO getPregnancyDetails(RequestDTO requestData) {
        fhirUtils.initiateCodesMap();
        PregnancyDetailsDTO pregnancyDetailsDTO = new PregnancyDetailsDTO();
        pregnancyDetailsDTO.setMemberReference(requestData.getId());
        setDiagnosisInPregnancyDetailsDTO(pregnancyDetailsDTO, requestData);
        setPregnancyDetails(pregnancyDetailsDTO, requestData);
        return pregnancyDetailsDTO;
    }

    /**
     * Set the pregnancy information in pregnancy details dto.
     *
     * @param pregnancyDetailsDTO {@link PregnancyDetailsDTO} to set the diagnosis information
     * @param requestData {@link RequestDTO} to fetch the pregnancy information.
     */
    private void setPregnancyDetails(PregnancyDetailsDTO pregnancyDetailsDTO, RequestDTO requestData) {
        String searchVitalSigns = String.format(Constants.SEARCH_VITAL_SIGNS_BY_RELATED_PERSON,
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL, Constants.OBSERVATION_VITAL_SIGNS,
                requestData.getId());
        Bundle vitalResponsBundle = restApiUtil.getBatchRequestForCurrentUser(searchVitalSigns);
        if (Objects.nonNull(vitalResponsBundle) && !vitalResponsBundle.getEntry().isEmpty()) {
            SearchPersonDetailsDTO searchPersonDetailsDTO = processSearchPatientDetails(vitalResponsBundle);
            if (Objects.nonNull(searchPersonDetailsDTO.getPregnancyObservation())) {
                pregnancyConverter.convertObservationToPregnancyDetails(pregnancyDetailsDTO,
                        searchPersonDetailsDTO.getPregnancyObservation());
            }
            if (Objects.nonNull(searchPersonDetailsDTO.getTemperatureObservation())
                    && Objects.nonNull(searchPersonDetailsDTO.getTemperatureObservation().getValueQuantity())) {
                pregnancyDetailsDTO.setTemperature(
                        searchPersonDetailsDTO.getTemperatureObservation().getValueQuantity().getValue().doubleValue());
            }
            if (Objects.nonNull(searchPersonDetailsDTO.getWeightObservation())
                    && Objects.nonNull(searchPersonDetailsDTO.getWeightObservation().getValueQuantity()) ) {
                pregnancyDetailsDTO.setWeight(
                        searchPersonDetailsDTO.getWeightObservation().getValueQuantity().getValue().doubleValue());
            }
        } else {
            Logger.logInfo("No mapping related person found for search Id : " + requestData.getId());
        }
    }

    /**
     * Set the diagnosis information in pregnancy details dto.
     *
     * @param pregnancyDetailsDTO {@link PregnancyDetailsDTO} to set the diagnosis information
     * @param requestData {@link RequestDTO} to fetch the pregnancy information.
     */
    private void setDiagnosisInPregnancyDetailsDTO(PregnancyDetailsDTO pregnancyDetailsDTO, RequestDTO requestData) {
        List<Map<String, String>> diagnosis = new ArrayList<>();
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.PREGNANCY_CONDITION_QUERY,
                FhirConstants.PREGNANCY, requestData.getId()));
        if (!bundle.getEntry().isEmpty()) {
            Condition condition = (Condition) bundle.getEntry().getFirst().getResource();
            for (CodeableConcept codeableConcept : condition.getCategory()) {
                MetaCodeDetails metaCodeDetails = fhirUtils.getCodeDetails().get(codeableConcept.getText());
                Map<String, String> diagnosisMap = new HashMap<>();
                diagnosisMap.put(Constants.NAME, Objects.isNull(metaCodeDetails) ? null : metaCodeDetails.getText());
                diagnosisMap.put(Constants.VALUE, codeableConcept.getText());
                diagnosis.add(diagnosisMap);
            }
            pregnancyDetailsDTO.setDiagnosisTime(condition.getOnsetDateTimeType().getValue());
            pregnancyDetailsDTO.setDiagnosis(diagnosis);
        }
    }

    /**
     * Populates the provided map with date filters based on the medical review date and assessment date
     * from the given PatientFilterDTO.
     *
     * @param patientFilterDTO the PatientFilterDTO containing the date filters
     * @param map the map to be populated with date filters
     * @return the map populated with date filters
     */
    private Map<String, String> getDatesFilter(PatientFilterDTO patientFilterDTO, Map<String, String> map) {
        Map<String, String> dateMap = CommonUtils.getDatesUsingUserTimezone();
        if (Objects.nonNull(patientFilterDTO.getMedicalReviewDate())) {
            if (patientFilterDTO.getMedicalReviewDate().equalsIgnoreCase(Constants.TODAY)) {
                map.put(Constants.MEDICAL_REVIEW_START_DATE, dateMap.get(Constants.TODAY_START_DATE));
                map.put(Constants.MEDICAL_REVIEW_END_DATE, dateMap.get(Constants.TODAY_END_DATE));
            } else if (patientFilterDTO.getMedicalReviewDate().equalsIgnoreCase(Constants.TOMORROW)) {
                map.put(Constants.MEDICAL_REVIEW_START_DATE, dateMap.get(Constants.TOMORROW_START_DATE));
                map.put(Constants.MEDICAL_REVIEW_END_DATE, dateMap.get(Constants.TOMORROW_END_DATE));
            }
        }

        if (Objects.nonNull(patientFilterDTO.getAssessmentDate())) {
            if (patientFilterDTO.getAssessmentDate().equalsIgnoreCase(Constants.TODAY)) {
                map.put(Constants.ASSESSMENT_START_DATE, dateMap.get(Constants.TODAY_START_DATE));
                map.put(Constants.ASSESSMENT_END_DATE, dateMap.get(Constants.TODAY_END_DATE));
            } else if (patientFilterDTO.getAssessmentDate().equalsIgnoreCase(Constants.TOMORROW)) {
                map.put(Constants.ASSESSMENT_START_DATE, dateMap.get(Constants.TOMORROW_START_DATE));
                map.put(Constants.ASSESSMENT_END_DATE, dateMap.get(Constants.TOMORROW_END_DATE));
            }
        }

        if (Objects.nonNull(patientFilterDTO.getLabTestReferredOn())) {
            if (patientFilterDTO.getLabTestReferredOn().equalsIgnoreCase(Constants.TODAY)) {
                map.put(Constants.LAB_TEST_REFERRED_START_DATE, dateMap.get(Constants.TODAY_START_DATE));
                map.put(Constants.LAB_TEST_REFERRED_END_DATE, dateMap.get(Constants.TODAY_END_DATE));
            } else if (patientFilterDTO.getLabTestReferredOn().equalsIgnoreCase(Constants.YESTERDAY)) {
                map.put(Constants.LAB_TEST_REFERRED_START_DATE, dateMap.get(Constants.YESTERDAY_START_DATE));
                map.put(Constants.LAB_TEST_REFERRED_END_DATE, dateMap.get(Constants.YESTERDAY_END_DATE));
            } else if (Constants.TOMORROW.equalsIgnoreCase(patientFilterDTO.getLabTestReferredOn())) {
                map.put(Constants.LAB_TEST_REFERRED_START_DATE, dateMap.get(Constants.TOMORROW_START_DATE));
                map.put(Constants.LAB_TEST_REFERRED_END_DATE, dateMap.get(Constants.TOMORROW_END_DATE));
            }
        }

        if (Objects.nonNull(patientFilterDTO.getPrescriptionReferredOn())) {
            if (patientFilterDTO.getPrescriptionReferredOn().equalsIgnoreCase(Constants.TODAY)) {
                map.put(Constants.PRESCRIPTION_REFERRED_START_DATE, dateMap.get(Constants.TODAY_START_DATE));
                map.put(Constants.PRESCRIPTION_REFERRED_END_DATE, dateMap.get(Constants.TODAY_END_DATE));
            } else if (patientFilterDTO.getPrescriptionReferredOn().equalsIgnoreCase(Constants.YESTERDAY)) {
                map.put(Constants.PRESCRIPTION_REFERRED_START_DATE, dateMap.get(Constants.YESTERDAY_START_DATE));
                map.put(Constants.PRESCRIPTION_REFERRED_END_DATE, dateMap.get(Constants.YESTERDAY_END_DATE));
            } else if (Constants.TOMORROW.equalsIgnoreCase(patientFilterDTO.getPrescriptionReferredOn())) {
                map.put(Constants.PRESCRIPTION_REFERRED_START_DATE, dateMap.get(Constants.TOMORROW_START_DATE));
                map.put(Constants.PRESCRIPTION_REFERRED_END_DATE, dateMap.get(Constants.TOMORROW_END_DATE));
            }
        }
        return map;
    }

    /*
     * {@inheritDoc}
     */
    public ConfirmDiagnosisDTO getPatientDiagnosisDetails(RequestDTO request, boolean isFromDetails) {
        Logger.logInfo("Patient reference to get diagnosis details is: " + request.getPatientReference());
        ConfirmDiagnosisDTO confirmDiagnosisDTO = new ConfirmDiagnosisDTO();
        if (Objects.isNull(request.getPatientReference())) {
            return new ConfirmDiagnosisDTO();
        }
        String url = null;
        fhirUtils.initiateCodesMap();
        if (!isFromDetails) {
            String commaSeparatedString = String.join(Constants.COMMA,
                    Objects.requireNonNullElse(request.getDiagnosisType(), Collections.emptyList()));
            commaSeparatedString = commaSeparatedString.concat(Constants.COMMA_OTHER);
            url =  String.format(Constants.CONDITION_QUERY_VERIFICATION_STATUS_WITH_IDENTIFIER, request.getPatientReference(), commaSeparatedString);
        } else {
            url =  String.format(Constants.CONDITION_QUERY_VERIFICATION_STATUS, request.getPatientReference());
        }
        Bundle bundle = restApiUtil.getAllPagesForCurrentUser(url);
        if (!Objects.isNull(bundle.getEntry()) && !bundle.getEntry().isEmpty()) {
            confirmDiagnosisDTO = fhirAssessmentMapper.mapToDiagnosis(bundle);
        }
        return confirmDiagnosisDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void updateReferredSite(ScreeningLogRequestDTO requestDTO) {
        String memberFhirId = requestDTO.getMemberReference();
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(requestDTO.getUserId().toString());
        provenanceDTO.setOrganizationId(requestDTO.getSiteId().toString());
        provenanceDTO.setModifiedDate(requestDTO.getScreeningDateTime());
        Bundle relatedPersonbundle = restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_MEMBER_ID, memberFhirId));
        List<Bundle.BundleEntryComponent> entries = relatedPersonbundle.getEntry();
        RelatedPerson relatedPerson = null;
        if (entries.isEmpty()) {
            throw new DataNotAcceptableException(2004);
        } else {
            relatedPerson = (RelatedPerson) relatedPersonbundle.getEntry().getFirst().getResource();
        }
        String patientFhirId = relatedPerson.getPatient().getReferenceElement().getIdPart();
        relatedPerson.getIdentifier().forEach(identifier -> {
            if (FhirIdentifierConstants.ORGANIZATION_ID_SYSTEM_URL.equals(identifier.getSystem())) {
                identifier.setValue(String.valueOf(requestDTO.getSiteId()));
            }
        });
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        fhirUtils.setBundle(StringUtil.concatString(FhirConstants.RELATED_PERSON,
                        Constants.FORWARD_SLASH, memberFhirId),
                StringUtil.concatString(Constants.FHIR_BASE_URL, memberFhirId),
                Bundle.HTTPVerb.PUT, relatedPerson, bundle, provenanceDTO);

        if (!Objects.isNull(patientFhirId)) {
            Bundle patientBundle = getPatientDetailsByPatientReference(patientFhirId,Boolean.TRUE);
            List<Bundle.BundleEntryComponent> patientBundleEntries = patientBundle.getEntry();
            Patient patient = null;
            if (!patientBundleEntries.isEmpty()) {
                patient = (Patient) patientBundle.getEntry().getFirst().getResource();
            }
            Organization organization = new Organization();
            organization.setId(String.valueOf(requestDTO.getSiteId()));
            commonConverter.setPatientOrganization(patient, organization);
            fhirUtils.setBundle(StringUtil.concatString(FhirConstants.PATIENT, Constants.FORWARD_SLASH, patientFhirId),
                    StringUtil.concatString(Constants.FHIR_BASE_URL, patientFhirId), Bundle.HTTPVerb.PUT, patient, bundle, provenanceDTO);
        }
        fhirBundlePoster.post(bundle);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Boolean updatePregnancyANCRisk(PregnancyDetailsDTO pregnancyDetailsDTO) {
        Boolean isUpdated = Boolean.FALSE;
        if (Objects.nonNull(pregnancyDetailsDTO.getIsPregnancyRisk())) {
            fhirUtils.initiateCodesMap();
            Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
            String relatedPersonUrl = String.format(Constants.GET_MEMBER_ID,
                    pregnancyDetailsDTO.getMemberReference());
            Bundle relatedPersonBundle = restApiUtil.getBatchRequestForCurrentUser(relatedPersonUrl);
            RelatedPerson relatedPerson = (RelatedPerson) relatedPersonBundle.getEntry().getFirst().getResource();
            Patient patient = null;
            if (Objects.nonNull(pregnancyDetailsDTO.getPatientReference())) {
                patient = restApiUtil.getPatientById(StringUtil.concatString(restApiUtil.getReadBaseUrlForCurrentUser(), FhirConstants.PATIENT,
                        Constants.FORWARD_SLASH, pregnancyDetailsDTO.getPatientReference()));
            }
            Observation observation = null;
            String url = String.format(Constants.FETCH_LATEST_OBSERVATION_QUERY, FhirConstants.PREGNANCY.toLowerCase(),
                    Observation.ObservationStatus.PRELIMINARY.name().toLowerCase(),
                    pregnancyDetailsDTO.getMemberReference());
            Bundle pregnancyBundle = restApiUtil.getBatchRequestForCurrentUser(url);
            if (!pregnancyBundle.getEntry().isEmpty()) {
                Observation pregnancyObservation = (Observation) pregnancyBundle.getEntry().getFirst().getResource();
                observation = pregnancyConverter.updatePregnancyObservation(pregnancyObservation, pregnancyDetailsDTO);
                setObservationDetails(bundle, observation, FhirConstants.PREGNANCY_IDENTIFIER_URL, patient,
                        relatedPerson, pregnancyDetailsDTO.getProvenance());
                Observation vitalSignsObservation = createVitalSignsObservation(bundle, relatedPerson,
                        pregnancyDetailsDTO.getProvenance());
                setObservationDetails(bundle, vitalSignsObservation, FhirConstants.VITAL_SIGNS_IDENTIFIER_URL,
                        patient, relatedPerson, pregnancyDetailsDTO.getProvenance());
                fhirBundlePoster.post(bundle);
                isUpdated = Boolean.TRUE;
            }
        }
        return isUpdated;
    }

    /**
     * {@inheritDoc}
     */
    public Patient createPatientByMemberReference(String memberReference, ProvenanceDTO provenanceDTO,
                                                  Bundle transactionBundle) {
        Patient patient = null;
        String uuid = fhirUtils.getUniqueId();
        Bundle bundle =
                restApiUtil.getBatchRequestForCurrentUser(StringUtil.concatString(ResourceType.RelatedPerson.name(),
                        Constants.QUESTION_MARK, RelatedPerson.SP_RES_ID, Constants.EQUAL_SYMBOL,
                        memberReference));
        RelatedPerson relatedPerson = null;
        if (Objects.nonNull(bundle) && Objects.nonNull(bundle.getEntry()) && !bundle.getEntry().isEmpty()) {
            if (bundle.getEntry().getFirst().getResource() instanceof RelatedPerson relatedPersonResource) {
                relatedPerson = relatedPersonResource;
            }
        }
        if (Objects.nonNull(relatedPerson)) {
            patient = patientConverter.createPatientFromRelatedPerson(relatedPerson);
            String fullUrl = Constants.FHIR_BASE_URL.concat(uuid);
            String url =
                    String.valueOf(ResourceType.Patient).concat(Constants.FORWARD_SLASH)
                            .concat(Constants.FHIR_BASE_URL)
                            .concat(uuid);
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, patient, transactionBundle, provenanceDTO);
            patient.setId(fullUrl);
            if (isDisabilityPresent(relatedPerson)) {
                addDisabilityConditionToBundle(fullUrl, transactionBundle, provenanceDTO);
            }
        }
        return patient;
    }

    /**
     * Returns true if the RelatedPerson has a disability extension with value "present".
     */
    private boolean isDisabilityPresent(RelatedPerson relatedPerson) {
        if (relatedPerson == null || relatedPerson.getExtension() == null) {
            return false;
        }
        return relatedPerson.getExtension().stream()
                .filter(e -> FhirIdentifierConstants.DISABILITY_EXTENSION_URL.equals(e.getUrl()))
                .map(e -> e.getValue())
                .filter(StringType.class::isInstance)
                .map(v -> ((StringType) v).getValue())
                .anyMatch("present"::equalsIgnoreCase);
    }

    @Override
    public void updatePatientDeceased(HouseholdMemberDTO householdMemberDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String deceasedReason = StringUtils.isNotBlank(householdMemberDTO.getDeceasedReason())
                ? householdMemberDTO.getDeceasedReason()
                : Constants.DIED;
        String patientId = StringUtils.isNotBlank(householdMemberDTO.getPatientId())
                ? householdMemberDTO.getPatientId()
                : householdMemberDTO.getPatientReference();
        // TC writes must go to the patient's own partition, not the TC facility's district (HAPI-0960).
        patientPartitionResolver.scopeTelecounselorToPatientPartition(householdMemberDTO.getId(), patientId);
        if (StringUtils.isBlank(patientId)) {
            Patient patient = fetchPatientByMemberId(householdMemberDTO.getId(), householdMemberDTO.getProvenance());
            if (Objects.nonNull(patient)) {
                patientId = patient.getIdPart();
            }
        }
        if (StringUtils.isNotBlank(patientId)) {
            updatePatientStatus(bundle, null, householdMemberDTO.getProvenance(), patientId,
                    Boolean.FALSE, deceasedReason);
        } else if (StringUtils.isNotBlank(householdMemberDTO.getId())) {
            markRelatedPersonInactive(bundle, householdMemberDTO.getId(),
                    householdMemberDTO.getProvenance(), deceasedReason);
        }
        handlePatientDeath(null, bundle, householdMemberDTO.getId(), null, householdMemberDTO.getProvenance());
        fhirBundlePoster.post(bundle);
    }

    /**
     * Marks a RelatedPerson inactive (and records deceased reason) when Patient id is unavailable.
     * Tele Support lists query {@code RelatedPerson?active=true}, so this removes deceased members.
     */
    private void markRelatedPersonInactive(Bundle bundle, String memberId, ProvenanceDTO provenance,
            String deceasedReason) {
        RelatedPerson relatedPerson = householdService.getRelatedPersonById(memberId,
                fhirBundlePoster.resolveDistrictCode(provenance.getOrganizationId()));
        if (Objects.isNull(relatedPerson)) {
            return;
        }
        relatedPerson.setActive(Boolean.FALSE);
        if (StringUtils.isNotBlank(deceasedReason)) {
            relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.DECEASED_REASON_URL)
                    .setValue(deceasedReason);
        }
        fhirUtils.setBundleUsingId(relatedPerson.getIdPart(), Constants.EMPTY_SPACE, Bundle.HTTPVerb.PUT,
                relatedPerson, bundle, provenance);
    }

    private void createPatientStatus(PregnancyDetailsDTO pregnancyDetailsDTO, Bundle bundle) {
        fhirUtils.initiateCodesMap();
        pregnancyDetailsDTO.getProvenance().setModifiedDate(new Date());
        String url = String.format(Constants.PATIENT_STATUS_CONDITION_QUERY, pregnancyDetailsDTO.getPatientReference(),
                Constants.PATIENT_STATUS_FIELD);
        Bundle resultBundle = restApiUtil.getBatchRequestForCurrentUser(url);

        AtomicReference<Condition> diabetesCondition = new AtomicReference<>();
        AtomicReference<Condition> hypertensionCondition = new AtomicReference<>();
        resultBundle.getEntry().stream().map(Bundle.BundleEntryComponent::getResource)
                .filter(Condition.class::isInstance)
                .map(Condition.class::cast)
                .forEach(condition -> {
                    if (condition.getIdentifier().getFirst().getValue().equals(Constants.DIABETES)) {
                        diabetesCondition.set(condition);
                    }
                    if (condition.getIdentifier().getFirst().getValue().equals(Constants.HYPERTENSION)) {
                        hypertensionCondition.set(condition);
                    }
                });
        PatientStatusDTO patientStatusDTO = new PatientStatusDTO();
        patientStatusDTO.setNcdPatientStatus(pregnancyDetailsDTO.getNcdPatientStatus());
        patientStatusDTO.setProvenance(pregnancyDetailsDTO.getProvenance());
        patientStatusDTO.setMemberReference(pregnancyDetailsDTO.getMemberReference());
        patientStatusDTO.setPatientReference(pregnancyDetailsDTO.getPatientReference());
        patientStatusDTO.setPatientVisitId(pregnancyDetailsDTO.getPatientVisitId());
        commonConverter.createOrUpdateDiabetesAndHypertensionPatientStatus(patientStatusDTO, bundle,
                diabetesCondition, hypertensionCondition, Objects.nonNull(diabetesCondition.get()));
        if (Constants.KNOWN_PATIENT.equals(patientStatusDTO.getNcdPatientStatus().getDiabetesStatus())
                || Constants.KNOWN_PATIENT.equals(patientStatusDTO.getNcdPatientStatus().getHypertensionStatus())) {
            Condition confirmedNCDCondition = commonConverter.getConfirmDiagnosis(patientStatusDTO.getPatientReference(), Constants.NCD);
            commonConverter.updateNCDKnownStatus(patientStatusDTO, bundle, confirmedNCDCondition, Objects.nonNull(confirmedNCDCondition));
        }
    }

    /**
     * Create coverage for the insurance data of the patient
     *
     * @param request  request containing the enrollment data
     * @param patientReference the fhir ID of the patient resource
     * @param bundle the bundle to be saved in database
     */
    private void createCoverage(EnrollmentRequestDTO request, String patientReference, Bundle bundle) {
        String uuid = fhirUtils.getUniqueId();
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        String url = StringUtil.concatString(String.valueOf(ResourceType.Coverage), Constants.FORWARD_SLASH, fullUrl);
        Coverage coverage = new Coverage();
        coverage.setBeneficiary(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, patientReference)));
        if (Boolean.TRUE.equals(request.getBioData().getInsuranceStatus())) {
            coverage.setStatus(Coverage.CoverageStatus.ACTIVE);
            coverage.setSubscriberId(request.getBioData().getInsuranceId());
            coverage.setType(request.getBioData().getInsuranceType().equalsIgnoreCase(MetaCodeConstants.OTHER) ?
                    fhirUtils.createCodeableConcept(MetaCodeConstants.OTHER + Constants.HIGHFIN + request.getBioData().getOtherInsurance()) :
                    fhirUtils.createCodeableConcept(request.getBioData().getInsuranceType()));
        } else {
            coverage.setStatus(Coverage.CoverageStatus.CANCELLED);
        }
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, coverage, bundle, request.getProvenance());
    }

    /**
     * {@inheritDoc}
     */
    public List<TreatmentDetailsDTO> getTreatmentDetails(RequestDTO request) {

        if (request.getVillageIds() == null || request.getVillageIds().isEmpty()) {
            return new ArrayList<>();
        }
        List<String> villageIdentifiers = request.getVillageIds().stream()
                .map(village -> StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL,
                        Constants.VERTICAL_BAR, String.valueOf(village))).toList();

        String villageIdentifier = String.join(Constants.COMMA, villageIdentifiers);
        // Fetch Patient
        String patientUrl = StringUtil.concatString(String.format(Constants.PATIENT_IDENTIFIER_QUERY, villageIdentifier), String.format(Constants.PATIENT_IDENTIFIER,
                        StringUtil.concatString(FhirIdentifierConstants.TB_CONFIRM_PATIENT, Constants.VERTICAL_BAR, Constants.YES)), Constants.AND,
                String.format(Constants.PAGINATE_PARAMS, request.getLimit(), request.getSkip()));
        Bundle patientBundle = restApiUtil.getBatchRequestForCurrentUser(patientUrl);
        if (patientBundle == null || patientBundle.getEntry().isEmpty()) {
            return Collections.emptyList();
        }

        Map<String, Map<String, Object>> resultMap = new HashMap<>();
        for (Bundle.BundleEntryComponent entry : patientBundle.getEntry()) {
            Resource resource = entry.getResource();
            if (resource instanceof Patient patient) {
                processPatient(patient, resultMap);
            }
        }
        // Fetch Medication, Condition and ServiceRequest bundles concurrently. They all key off
        // the same patient-id set, have no inter-dependencies, and account for ~3 sequential
        // FHIR round-trips per treatment-details page. Running them in parallel cuts page
        // latency from ~3x single-call to ~1x single-call. Mutation of resultMap is performed
        // serially on the caller thread after the bundles come back, so we keep resultMap as a
        // plain HashMap and avoid concurrent-collection overhead. RestApiUtil.inFlightLimiter
        // still bounds total FHIR concurrency, so this does NOT inflate server load.
        fetchAndApplyTreatmentDetailSubBundles(resultMap);
        // Map resultMap to DTO list
        return mapToTreatmentDetails(resultMap);
    }

    /**
     * Fetches the Medication, Condition and ServiceRequest bundles and applies each to
     * {@code resultMap}.
     *
     * <p>Default is <b>sequential</b>: under load the parallel fan-out caused bursty
     * concurrency that OOM-killed the upstream FHIR server (it has no per-client
     * concurrency cap in HAPI). Flip {@code app.parallel-treatment-sub-bundles=true}
     * only after raising FHIR server heap and adding a shared bounded executor.</p>
     */
    private void fetchAndApplyTreatmentDetailSubBundles(Map<String, Map<String, Object>> resultMap) {
        if (parallelTreatmentSubBundles) {
            fetchAndApplyTreatmentDetailSubBundlesParallel(resultMap);
            return;
        }
        applyMedicationBundle(fetchMedicationBundle(resultMap), resultMap);
        applyConditionBundle(fetchConditionBundle(resultMap), resultMap);
        applyServiceRequestBundle(fetchServiceRequestBundle(resultMap), resultMap);
    }

    private void fetchAndApplyTreatmentDetailSubBundlesParallel(Map<String, Map<String, Object>> resultMap) {
        CompletableFuture<Bundle> medicationF = UserContextAsync.supplyAsync(() -> fetchMedicationBundle(resultMap));
        CompletableFuture<Bundle> conditionF  = UserContextAsync.supplyAsync(() -> fetchConditionBundle(resultMap));
        CompletableFuture<Bundle> serviceReqF = UserContextAsync.supplyAsync(() -> fetchServiceRequestBundle(resultMap));
        try {
            CompletableFuture.allOf(medicationF, conditionF, serviceReqF).join();
            applyMedicationBundle(medicationF.get(), resultMap);
            applyConditionBundle(conditionF.get(), resultMap);
            applyServiceRequestBundle(serviceReqF.get(), resultMap);
        } catch (CompletionException | InterruptedException | ExecutionException e) {
            if (e instanceof InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw new CompletionException("Interrupted during parallel treatment-detail bundle fetch", ie);
            }
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            if (cause instanceof Error err) {
                throw err;
            }
            if (cause instanceof RuntimeException re) {
                throw re;
            }
            throw new CompletionException("Parallel treatment-detail bundle fetch failed", cause);
        }
    }

    /**
     * <p>
     * Used to fetch the medication resource based on patient Ids
     * <p/>
     *
     * @param resultMap {@link Map} The MedicationRequest resource value stored against patient id saved in this map
     */
    /**
     * IO-only: fetches the medication bundle. Safe to run on a worker thread since it only
     * reads {@code resultMap.keySet()} (the keys are built synchronously in getTreatmentDetails
     * before this is called and are not mutated further).
     */
    private Bundle fetchMedicationBundle(Map<String, Map<String, Object>> resultMap) {
        String patientIdQuery = resultMap.keySet().stream()
                .map(id -> StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, id))
                .collect(Collectors.joining(Constants.COMMA));
        String medicationUrl = String.format(Constants.PRESCRIPTION_LIST_PARAMS, patientIdQuery, Constants.ACTIVE);
        return restApiUtil.getAllPagesForCurrentUser(medicationUrl);
    }

    private void applyMedicationBundle(Bundle medicationBundle, Map<String, Map<String, Object>> resultMap) {
        if (medicationBundle == null || medicationBundle.getEntry() == null) {
            return;
        }
        for (Bundle.BundleEntryComponent entry : medicationBundle.getEntry()) {
            Resource resource = entry.getResource();
            if (resource instanceof MedicationRequest medicationRequest) {
                processMedicationRequest(medicationRequest, resultMap);
            }
        }
    }

    /**
     * <p>
     * Used to fetch the condition resource based on patient Ids
     * <p/>
     *
     * @param resultMap {@link Map} The Condition resource value stored against patient id saved in this map
     */
    /** IO-only: fetches the condition bundle. See {@link #fetchMedicationBundle}. */
    private Bundle fetchConditionBundle(Map<String, Map<String, Object>> resultMap) {
        String patientIdQuery = resultMap.keySet().stream()
                .map(id -> StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, id))
                .collect(Collectors.joining(Constants.COMMA));
        String conditionUrl = StringUtil.concatString(String.format(Constants.CONDITION_IDENTIFIER_QUERY,
                        patientIdQuery, FhirIdentifierConstants.CONDITION_SYSTEM_URL), Constants.VERTICAL_BAR, Constants.DIAGNOSIS,
                (String.format(Constants.PATIENT_IDENTIFIER, FhirIdentifierConstants.CONDITION_DISEASE_TYPE_URL)),
                Constants.VERTICAL_BAR, Constants.TB, Constants.CLINICAL_STATUS_CODE, Constants.AND, String.format(Constants.COUNT_PARAM, Constants.MAX_LIMIT));
        return restApiUtil.getBatchRequestForCurrentUser(conditionUrl);
    }

    private void applyConditionBundle(Bundle conditionBundle, Map<String, Map<String, Object>> resultMap) {
        if (conditionBundle == null || conditionBundle.getEntry() == null) {
            return;
        }
        for (Bundle.BundleEntryComponent entry : conditionBundle.getEntry()) {
            Resource resource = entry.getResource();
            if (resource instanceof Condition condition) {
                processCondition(condition, resultMap);
            }
        }
    }

    /**
     * <p>
     * Used to fetch the service request resource based on patient Ids
     * <p/>
     *
     * @param resultMap {@link Map} The ServiceRequest resource value stored against patient id saved in this map
     */
    /** IO-only: fetches the service-request bundle. See {@link #fetchMedicationBundle}. */
    private Bundle fetchServiceRequestBundle(Map<String, Map<String, Object>> resultMap) {
        String patientIdQuery = resultMap.keySet().stream()
                .map(id -> StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, id))
                .collect(Collectors.joining(Constants.COMMA));
        String serviceRequestUrl = StringUtil.concatString(String.format(Constants.SERVICE_REQUEST_IDENTIFIER, patientIdQuery,
                        StringUtil.concatString(FhirIdentifierConstants.TICKET_CATEGORY_SYSTEM_URL,
                                Constants.VERTICAL_BAR, Constants.TB),StringUtil.concatString(FhirIdentifierConstants.TICKET_TYPE_SYSTEM_URL,
                        Constants.VERTICAL_BAR,Constants.MEDICAL_REVIEW, Constants.AND, String.format(Constants.COUNT_PARAM, Constants.MAX_LIMIT))));
        return restApiUtil.getBatchRequestForCurrentUser(serviceRequestUrl);
    }

    private void applyServiceRequestBundle(Bundle serviceRequestBundle, Map<String, Map<String, Object>> resultMap) {
        if (serviceRequestBundle == null || serviceRequestBundle.getEntry() == null) {
            return;
        }
        Set<String> processedPatientIds = new HashSet<>();
        for (Bundle.BundleEntryComponent entry : serviceRequestBundle.getEntry()) {
            Resource resource = entry.getResource();
            if (resource instanceof ServiceRequest serviceRequest) {
                String patientId = serviceRequest.getSubject().getReferenceElement().getIdPart();
                // Process only the first (latest due to sort) ServiceRequest per patient
                if (processedPatientIds.contains(patientId)) {
                    continue;
                }
                processedPatientIds.add(patientId);
                processServiceRequest(serviceRequest, resultMap);
            }
        }
    }

    /**
     * <p>
     * Used to fetch the related person id from Patient resource.
     * <p/>
     *
     * @param  patient - Patient resource.
     * @param  resultMap {@link Map} The RelatedPerson id stored against patient id saved in this map.
     */
    private void processPatient(Patient patient, Map<String, Map<String, Object>> resultMap) {
        String patientId = patient.getIdElement().getIdPart();
        Map<String, Object> data = resultMap.computeIfAbsent(patientId, k -> new HashMap<>());
        // Extract TB confirmed date
        if (patient.hasIdentifier()) {
            for (Identifier identifier : patient.getIdentifier()) {
                if (FhirIdentifierConstants.TB_CONFIRM_DATE.equals(identifier.getSystem()) && identifier.hasValue()) {
                    data.put(Constants.TB_CONFIRMED_DATE,
                            Date.from(LocalDate.parse(identifier.getValue())
                                    .atStartOfDay(ZoneOffset.UTC)
                                    .toInstant()));
                    break;
                }
            }
        }

        if (patient.hasLink()) {
            for (Patient.PatientLinkComponent link : patient.getLink()) {
                if (link.hasOther() && link.getOther().getReference().startsWith(Constants.RELATED_PERSON)) {
                    String memberId = link.getOther().getReference().split(Constants.FORWARD_SLASH)[1];
                    data.put(Constants.MEMBER_ID, memberId);
                    data.put(Constants.TB, Boolean.TRUE);
                    break;
                }
            }
        }
    }

    /**
     * <p>
     * Used to fetch the medication request from medicationRequest resource.
     * <p/>
     *
     * @param  medicationRequest - MedicationRequest resource.
     * @param  resultMap {@link Map} The MedicationRequest resource is stored against patient id saved in this map.
     */
    private void processMedicationRequest(MedicationRequest medicationRequest, Map<String, Map<String, Object>> resultMap) {
        String patientId = medicationRequest.getSubject().getReferenceElement().getIdPart();
        List<MedicationRequest> medicationRequests =
                (List<MedicationRequest>) resultMap.computeIfAbsent(patientId, k -> new HashMap<>())
                        .computeIfAbsent(Constants.MEDICATION_REQUEST, k -> new ArrayList<>());
        medicationRequests.add(medicationRequest);
    }

    /**
     * <p>
     * Used to fetch the condition from condition resource.
     * <p/>
     *
     * @param  condition - Condition resource.
     * @param  resultMap {@link Map} The Condition resource is stored against patient id saved in this map.
     */
    private void processCondition(Condition condition, Map<String, Map<String, Object>> resultMap) {
        String patientId = condition.getSubject().getReferenceElement().getIdPart();
        List<Condition> conditions =
                (List<Condition>) resultMap.computeIfAbsent(patientId, k -> new HashMap<>())
                        .computeIfAbsent(Constants.CONDITION, k -> new ArrayList<>());
        conditions.add(condition);
    }

    /**
     * <p>
     * Used to fetch the service request from service request resource.
     * <p/>
     *
     * @param  serviceRequest - ServiceRequest resource.
     * @param  resultMap {@link Map} The ServiceRequest resource is stored against patient id saved in this map.
     */
    private void processServiceRequest(ServiceRequest serviceRequest, Map<String, Map<String, Object>> resultMap) {
        String patientId = serviceRequest.getSubject().getReferenceElement().getIdPart();
        Map<String, Object> data = resultMap.computeIfAbsent(patientId, k -> new HashMap<>());
        data.put(Constants.TREATMENT_START_DATE, serviceRequest.getAuthoredOn());
    }

    /**
     * <p>
     * Used to fetch List of TreatmentDetailsDTO from the resultMap.
     * <p/>
     *
     * @param  resultMap {@link Map} The Encounter resource is stored against patient id saved in this map.
     * @return List<TreatmentDetailsDTO> - Returns List of treatment details DTO.
     */
    private List<TreatmentDetailsDTO> mapToTreatmentDetails(Map<String, Map<String, Object>> resultMap) {
        List<TreatmentDetailsDTO> treatmentDetails = new ArrayList<>();
        for (Map.Entry<String, Map<String, Object>> entry : resultMap.entrySet()) {
            Map<String, Object> data = entry.getValue();
            TreatmentDetailsDTO treatmentDetailsDTO = new TreatmentDetailsDTO();
            treatmentDetailsDTO.setMemberId((String) data.get(Constants.MEMBER_ID));
            treatmentDetailsDTO.setIsTbConfirmed((Boolean) data.get(Constants.TB));
            treatmentDetailsDTO.setTreatmentStartDate((Date) data.get(Constants.TREATMENT_START_DATE));
            treatmentDetailsDTO.setTbConfirmationDate((Date) data.get(Constants.TB_CONFIRMED_DATE));
            // Map medication requests
            List<PrescriptionDTO> prescriptions = new ArrayList<>();
            if (data.get(Constants.MEDICATION_REQUEST) instanceof List<?>) {
                ((List<MedicationRequest>) data.get(Constants.MEDICATION_REQUEST)).forEach(medicationRequest -> {
                    PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(medicationRequest);
                    prescriptionDTO.setPrescriptionId(medicationRequest.getIdPart());
                    prescriptions.add(prescriptionDTO);
                });
            }
            treatmentDetailsDTO.setPrescriptions(prescriptions);
            // Map diagnosis
            if (data.get(Constants.CONDITION) instanceof List<?> conditionList && !conditionList.isEmpty()) {
                Condition condition = ((List<Condition>) conditionList).get(0);
                treatmentDetailsDTO.setDiagnosis(fhirUtils.getText(condition.getCode().getText()));
                treatmentDetailsDTO.setDateDiagnosed(condition.getRecordedDate());
            }
            treatmentDetails.add(treatmentDetailsDTO);
        }
        return treatmentDetails;
    }

    @Override
    public Map<String, String> checkTbPatientForSummary(String patientReference) {
        String investigationUrl = String.format(Constants.INVESTIGATION_LIST,
                FhirIdentifierConstants.LAB_TEST_ID_URL, tbConfirmationLabTestId, patientReference,
                String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS)), String.valueOf(Constants.ONE));
        Bundle investigatedBundle = restApiUtil.getBatchRequestForCurrentUser(investigationUrl);
        Map<String, String> tbStatus = new HashMap<>();
        AtomicReference<Boolean> checkUpdated = new AtomicReference<>(Boolean.FALSE);
        investigatedBundle.getEntry().forEach(entry -> {
            if (entry.getResource() instanceof DiagnosticReport diagnosticReport) {
                boolean identifierExists = checkTBInvestigationRecovered(diagnosticReport);
                if (!identifierExists) {
                    if (Objects.nonNull(diagnosticReport.getResult()) && !diagnosticReport.getResult().isEmpty()) {
                        diagnosticReport.getResult().stream().forEach(id -> {
                            String observationId = fhirUtils.getIdFromReference(id.getReference());
                            investigatedBundle.getEntry().forEach(investigationEntry -> {
                                if (investigationEntry.getResource() instanceof Observation observation && observation.getIdPart().equals(observationId)) {
                                    if (observation.getCode().getText().toLowerCase().contains(Constants.GENE_XPERT_MTB.toLowerCase())) {
                                        tbStatus.put(Constants.TB_INVESTIGATION_STATUS, Constants.YES);
                                        checkUpdated.set(Boolean.TRUE);
                                    } else if (checkUpdated.get().equals(Boolean.FALSE)) {
                                        tbStatus.put(Constants.TB_INVESTIGATION_STATUS, Constants.NO);
                                    }
                                }
                            });
                        });
                    } else {
                        tbStatus.put(Constants.TB_INVESTIGATION_STATUS, Constants.NO);
                    }
                }
            }
        });
        if (tbStatus.isEmpty()) {
            tbStatus.put(Constants.TB_INVESTIGATION_STATUS, Constants.NA);
        }
        return tbStatus;
    }

    /**
     * Updates the contact tracing status for a specific member in the provided FHIR Bundle.
     * <p>
     * This method searches within the given {@code bundle} for resources related to tuberculosis (TB) contact tracing
     * associated with the specified {@code memberId}. It modifies or adds relevant FHIR resources (such as Observations or
     * Task statuses) to reflect the new {@code status}.
     *
     * @param memberId       the unique identifier of the member whose TB contact tracing status is being updated
     * @param provenanceDTO  the provenance data capturing who made the change and when
     * @param bundle         the FHIR Bundle containing the member’s existing data and resources to be updated
     * @param status         the new contact tracing status to be applied (e.g., "completed", "pending", "not-traced")
     * @return               the updated FHIR Bundle reflecting the new TB contact tracing status
     */
    @Override
    public Bundle updateTBContactTracingStatus(String memberId, ProvenanceDTO provenanceDTO, Bundle bundle, String status) {
        String searchRelatedPersonQuery = String.format(
                Constants.SEARCH_RELATED_PERSON,
                memberId);
        Bundle relatedPersonBundle = restApiUtil.getBatchRequest(searchRelatedPersonQuery,
                fhirBundlePoster.resolveDistrictCode(provenanceDTO.getOrganizationId()));
        String url = StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                Constants.FORWARD_SLASH, memberId);
        relatedPersonBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(resource -> resource instanceof RelatedPerson)
                .map(resource -> (RelatedPerson) resource)
                .forEach(relatedPerson -> {
                    relatedPerson.getIdentifier().stream()
                            .filter(identifier -> FhirIdentifierConstants.CONTACT_TRACING_SYSTEM_URL.equals(identifier.getSystem()))
                            .findFirst().ifPresentOrElse(identifier -> identifier.setValue(status), () -> relatedPerson.addIdentifier()
                                    .setSystem(FhirIdentifierConstants.CONTACT_TRACING_SYSTEM_URL)
                                    .setValue(status));
                    String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, memberId);
                    fhirUtils.setBundle(url,
                            fullUrl,
                            Bundle.HTTPVerb.PUT,
                            relatedPerson,
                            bundle,
                            provenanceDTO);
                });
        return bundle;
    }

    /**
     * Enables contact tracing for a specific household member and updates the FHIR Bundle accordingly.
     * <p>
     * This method activates or flags contact tracing for the given {@code memberId} and {@code householdId}
     * by creating or modifying relevant FHIR resources (e.g., Flag, Observation, Task) in the provided {@code bundle}.
     *
     * @param householdId    the ID of the household to which the member belongs
     * @param memberId       the ID of the member for whom contact tracing is to be enabled
     * @param bundle         the FHIR Bundle containing existing resources to be updated or extended
     * @param provenanceDTO  provenance information used to record who enabled tracing and when
     * @return               the updated FHIR Bundle with resources reflecting that contact tracing is now enabled
     */
    @Override
    public Bundle enableContactTracing(String householdId, String memberId, Bundle bundle, ProvenanceDTO provenanceDTO) {
        long startTime = System.currentTimeMillis();
        String districtCode = fhirBundlePoster.resolveDistrictCode(provenanceDTO.getOrganizationId());
        Bundle groupBundle = restApiUtil.getBatchRequest(
                String.format(Constants.GET_HOUSEHOLD_PARAMS, householdId, Constants.ONE), districtCode);
        List<String> otherHouseholdMemberIds = new ArrayList<>();
        groupBundle.getEntry().forEach(entry -> {
            Group groupRes = (Group) entry.getResource();
            groupRes.getCharacteristic().forEach(charV -> {
                if (charV.getValue() instanceof Reference) {
                    String[] parts = charV.getValueReference().getReference().split(Constants.FORWARD_SLASH);
                    String householdMemberId = parts[1];
                    if (parts[0].startsWith(String.valueOf(ResourceType.RelatedPerson))) {
                        if (!householdMemberId.equals(memberId)) {
                            otherHouseholdMemberIds.add(householdMemberId);
                        } else {
                            updateTBContactTracingStatus(householdMemberId, provenanceDTO, bundle, Constants.NA);
                        }
                    }
                }
            });
        });
        Map<String, String> tbPatientStatusByMemberId = new HashMap<>();
        for (List<String> chunk : FhirUtils.partition(otherHouseholdMemberIds, CONTACT_TRACING_BATCH_SIZE)) {
            String searchRelatedPersonQuery = String.format(
                    Constants.SEARCH_RELATED_PERSON_BATCH, String.join(Constants.COMMA, chunk), chunk.size());
            Bundle relatedPersonBundle = restApiUtil.getBatchRequest(searchRelatedPersonQuery, districtCode);
            Set<String> requestedMemberIds = new HashSet<>(chunk);
            relatedPersonBundle.getEntry().stream()
                    .map(Bundle.BundleEntryComponent::getResource)
                    .filter(Patient.class::isInstance)
                    .map(Patient.class::cast)
                    .forEach(patient -> collectTBContactTracingStatus(patient, requestedMemberIds,
                            tbPatientStatusByMemberId));
        }
        otherHouseholdMemberIds.forEach(householdMemberId -> {
            String tbPatientStatus = tbPatientStatusByMemberId.get(householdMemberId);
            if (Objects.isNull(tbPatientStatus) || !tbPatientStatus.equals(Constants.YES)) {
                updateTBContactTracingStatus(householdMemberId, provenanceDTO, bundle, Constants.YES);
            }
        });
        Logger.logInfo(StringUtil.concatString("[enableContactTracing] completed in ",
                String.valueOf(System.currentTimeMillis() - startTime), " ms"));
        return bundle;
    }

    /**
     * <p>
     * Records {@code patient}'s TB-confirmed status against every household member in
     * {@code requestedMemberIds} that the patient links to.
     * </p>
     * <p>
     * {@code Patient.link} is a list and the RelatedPerson pulled in by {@code _revinclude} is not
     * guaranteed to be its first entry - a patient may also carry {@code seealso}/{@code replaces} links
     * to other resources. Reading only {@code getLink().getFirst()} therefore filed the status under the
     * wrong id whenever another link came first, which left the real member absent from the map, treated
     * as not TB-confirmed, and flipped a confirmed member's contact tracing to YES. Matching against the
     * ids actually requested in this chunk keys the status correctly whatever the link order, and covers
     * a patient linked to more than one member of the same household.
     * </p>
     * <p>
     * An untyped link is preferred over a typed one ({@code seealso}, {@code replaces}, ...), and typed
     * links are used only when no untyped link matches. {@code seealso} means "this other record may be
     * the same person", so it can point at a <em>different</em> household member; attributing this
     * patient's TB status to that member would mark them confirmed and silently suppress their contact
     * tracing, which is the worse direction to get wrong. The typed fallback still matters: a member whose
     * only link is {@code seealso} would otherwise never resolve a status and would be re-flagged on every
     * call, which is the very bug this method exists to fix.
     * </p>
     *
     * @param patient                   patient returned by the batched RelatedPerson search
     * @param requestedMemberIds        household member ids requested in the current chunk
     * @param tbPatientStatusByMemberId accumulator, keyed by household member id
     */
    private void collectTBContactTracingStatus(Patient patient, Set<String> requestedMemberIds,
                                               Map<String, String> tbPatientStatusByMemberId) {
        Optional<String> tbPatientStatus = patient.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.TB_CONFIRM_PATIENT.equals(identifier.getSystem()))
                .map(Identifier::getValue)
                .findFirst();
        if (tbPatientStatus.isEmpty() || Objects.isNull(patient.getLink())) {
            return;
        }
        List<String> primaryMemberIds = new ArrayList<>();
        List<String> secondaryMemberIds = new ArrayList<>();
        for (Patient.PatientLinkComponent link : patient.getLink()) {
            String relatedPersonId = requestedMemberIdFromLink(link, requestedMemberIds);
            if (Objects.nonNull(relatedPersonId)) {
                if (link.hasType()) {
                    secondaryMemberIds.add(relatedPersonId);
                } else {
                    primaryMemberIds.add(relatedPersonId);
                }
            }
        }
        List<String> memberIds = primaryMemberIds.isEmpty() ? secondaryMemberIds : primaryMemberIds;
        memberIds.forEach(relatedPersonId ->
                tbPatientStatusByMemberId.put(relatedPersonId, tbPatientStatus.get()));
    }

    /**
     * Resolves {@code link} to the household member id it points at, but only when that id is one of
     * {@code requestedMemberIds} and the link can denote a RelatedPerson.
     *
     * @param link                 patient link under test
     * @param requestedMemberIds   household member ids requested in the current chunk
     * @return the matching household member id, or {@code null} when the link does not resolve to one
     */
    private String requestedMemberIdFromLink(Patient.PatientLinkComponent link,
                                            Set<String> requestedMemberIds) {
        Reference other = link.getOther();
        if (Objects.isNull(other) || Objects.isNull(other.getReference())
                || !isRelatedPersonReference(other)) {
            return null;
        }
        String relatedPersonId = fhirUtils.getIdFromReference(other.getReference());
        return requestedMemberIds.contains(relatedPersonId) ? relatedPersonId : null;
    }

    /**
     * <p>
     * Whether {@code reference} can denote a RelatedPerson. An untyped reference is accepted, since a
     * bare id carries no type to contradict; a reference typed as anything else is rejected so a
     * {@code Patient} link cannot claim a household member id that happens to collide with it.
     * </p>
     *
     * @param reference link target under test
     * @return true when the reference is a RelatedPerson or carries no resource type
     */
    private boolean isRelatedPersonReference(Reference reference) {
        String resourceType = reference.getReferenceElement().getResourceType();
        return Objects.isNull(resourceType)
                || String.valueOf(ResourceType.RelatedPerson).equals(resourceType);
    }

    /**
     * Retrieves the value of a specific observation component based on its type.
     *
     * @param observation the Observation resource containing components
     * @param type        the type of the component to retrieve
     * @return the value of the component as a String, or null if not found
     */
    private String getObservationComponent(Observation observation,String type) {
        Optional<String> value = observation.getComponent().stream().filter(component -> component.getCode().getText().equals(type))
                .map(component -> fhirUtils.getText(component.getValueCodeableConcept().getText())).findFirst();
        return value.orElse(null);
    }

    @Override
    public List<AssessmentHistoryItemDTO> getMemberAssessmentHistory(RequestDTO request) {
        Logger.logInfo("[getMemberAssessmentHistory] fhir-mapper called: memberId=" + request.getMemberId()
                + ", memberIds=" + request.getMemberIds()
                + ", villageIds=" + request.getVillageIds()
                + ", practitionerId=" + request.getPractitionerId()
                + ", skip=" + request.getSkip() + ", limit=" + request.getLimit()
                + ", lastSyncTime=" + request.getLastSyncTime() + ", currentSyncTime=" + request.getCurrentSyncTime());
        List<String> scopedMemberIds = resolveAssessmentHistoryMemberIds(request);
        if (scopedMemberIds.size() > MEMBER_ASSESSMENT_MEMBER_BATCH_SIZE) {
            List<AssessmentHistoryItemDTO> result =
                    getMemberAssessmentHistoryPaginatedAcrossMemberIdChunks(request, scopedMemberIds);
            Logger.logInfo("[getMemberAssessmentHistory] returning " + result.size()
                    + " items (chunked memberIds) for skip=" + request.getSkip());
            return result;
        }
        String url = buildMemberAssessmentHistoryUrl(request);
        if (Objects.isNull(url)) {
            Logger.logInfo("[getMemberAssessmentHistory] no memberId, memberIds, villageIds, or practitionerId — returning []");
            return List.of();
        }
        Logger.logInfo("[getMemberAssessmentHistory] built FHIR url: " + url);
        List<AssessmentHistoryItemDTO> result = fetchAssessmentHistoryFromUrl(url);
        Logger.logInfo("[getMemberAssessmentHistory] returning " + result.size() + " items for skip=" + request.getSkip());
        return result;
    }

    @Override
    public List<AssessmentHistoryItemDTO> buildLightweightAssessmentHistory(Bundle bundle) {
        if (Objects.isNull(bundle) || Objects.isNull(bundle.getEntry()) || bundle.getEntry().isEmpty()) {
            return List.of();
        }
        Map<String, List<ServiceRequest>> encounterIdToServiceRequests = new HashMap<>();
        List<Encounter> encounters = new ArrayList<>();
        classifyBundleEntries(bundle, encounters, encounterIdToServiceRequests, new HashMap<>(), new HashMap<>());
        return buildAssessmentHistoryItems(encounters, encounterIdToServiceRequests, new HashMap<>(),
                new HashMap<>(), new HashMap<>(), new HashMap<>());
    }

    private List<AssessmentHistoryItemDTO> fetchAssessmentHistoryFromUrl(String url) {
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(url);
        if (Objects.isNull(bundle) || Objects.isNull(bundle.getEntry()) || bundle.getEntry().isEmpty()) {
            return List.of();
        }
        Map<String, List<ServiceRequest>> encounterIdToServiceRequests = new HashMap<>();
        Map<String, List<Observation>> encounterIdToObservations = new HashMap<>();
        Map<String, Organization> organizationById = new HashMap<>();
        List<Encounter> encounters = new ArrayList<>();
        classifyBundleEntries(bundle, encounters, encounterIdToServiceRequests, encounterIdToObservations,
                organizationById);
        Map<String, String> pregnancyEpisodeIdByEncounterId = new HashMap<>();
        Map<String, String> patientReferenceByEncounterId = new HashMap<>();
        Map<String, String> facilityIdByEncounterId = new HashMap<>();
        Map<String, String> ncdPatientStatusByEncounterId = new HashMap<>();
        List<AssessmentHistoryItemDTO> result = buildAssessmentHistoryItems(encounters, encounterIdToServiceRequests,
                pregnancyEpisodeIdByEncounterId, patientReferenceByEncounterId, facilityIdByEncounterId,
                ncdPatientStatusByEncounterId);
        enrichAssessmentHistoryFieldsParallel(result, pregnancyEpisodeIdByEncounterId, patientReferenceByEncounterId,
                ncdPatientStatusByEncounterId, encounterIdToObservations, facilityIdByEncounterId, organizationById);
        return result;
    }

    /**
     * Runs the four independent per-item assessment-history enrichment steps concurrently instead of
     * sequentially: observations (+ conditions), facility names, next-follow-up dates and child
     * immunization history. Each writes a disjoint field on the same {@code result} items
     * ({@code observations}/{@code customStatus}, {@code facilityName}, {@code nextFollowUpDate},
     * {@code immunization} respectively) and reads only from lookup maps already fully built before
     * this call, so there is no ordering dependency between them. This is a latency-neutrality
     * prerequisite for no longer trusting the Encounter search's Observation revinclude (see
     * {@link #backfillMissingRevincludedObservations}) — without it, making the dedicated Observation
     * fetch unconditional would add sequential latency instead of running alongside the other three
     * steps. Bounded by the same {@code RestApiUtil} semaphore
     * ({@code fhir.client.max-concurrent-requests}) that already gates every outbound FHIR call, so
     * this does not raise peak FHIR-server concurrency beyond what the app already allows.
     */
    private void enrichAssessmentHistoryFieldsParallel(List<AssessmentHistoryItemDTO> result,
            Map<String, String> pregnancyEpisodeIdByEncounterId, Map<String, String> patientReferenceByEncounterId,
            Map<String, String> ncdPatientStatusByEncounterId, Map<String, List<Observation>> encounterIdToObservations,
            Map<String, String> facilityIdByEncounterId, Map<String, Organization> organizationById) {
        CompletableFuture<Void> observationsF = UserContextAsync.supplyAsync(() -> {
            enrichAssessmentHistoryObservations(result, pregnancyEpisodeIdByEncounterId, patientReferenceByEncounterId,
                    ncdPatientStatusByEncounterId, encounterIdToObservations);
            return null;
        });
        CompletableFuture<Void> facilitiesF = UserContextAsync.supplyAsync(() -> {
            enrichAssessmentHistoryFacilities(result, facilityIdByEncounterId, organizationById);
            return null;
        });
        CompletableFuture<Void> followUpDatesF = UserContextAsync.supplyAsync(() -> {
            enrichAssessmentHistoryNextFollowUpDates(result);
            return null;
        });
        CompletableFuture<Void> immunizationF = UserContextAsync.supplyAsync(() -> {
            enrichChildImmunizationHistory(result);
            return null;
        });
        CompletableFuture.allOf(observationsF, facilitiesF, followUpDatesF, immunizationF).join();
    }

    /**
     * Fills {@code immunization} on CHILD_IMMUNIZATION items by reading the Immunization FHIR
     * resources tied to each encounter directly (vaccine name, given/missed status, date given,
     * missed reason) — full fidelity, no JSON blob, kept separate from the generic
     * {@code observations} map so it can't affect any other assessment type.
     */
    private void enrichChildImmunizationHistory(List<AssessmentHistoryItemDTO> items) {
        List<AssessmentHistoryItemDTO> childImmunizationItems = items.stream()
                .filter(item -> Constants.CHILD_IMMUNIZATION.equals(item.getServiceProvided()))
                .filter(item -> StringUtils.isNotBlank(item.getEncounterId()))
                .toList();
        if (childImmunizationItems.isEmpty()) {
            return;
        }
        Set<String> encounterIds = childImmunizationItems.stream()
                .map(AssessmentHistoryItemDTO::getEncounterId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<String, List<Immunization>> immunizationsByEncounter = fetchImmunizationsGroupedByEncounterId(encounterIds);
        for (AssessmentHistoryItemDTO item : childImmunizationItems) {
            List<Immunization> immunizations = immunizationsByEncounter.getOrDefault(item.getEncounterId(), List.of());
            item.setImmunization(immunizations.stream().map(this::mapImmunizationToChildVaccinationDTO).toList());
        }
    }

    private Map<String, List<Immunization>> fetchImmunizationsGroupedByEncounterId(Collection<String> encounterIdParts) {
        Map<String, List<Immunization>> result = new HashMap<>();
        if (encounterIdParts == null || encounterIdParts.isEmpty()) {
            return result;
        }
        List<String> batch = new ArrayList<>(PNC_MAIN_OBSERVATION_ENCOUNTER_BATCH_SIZE);
        for (String encounterId : encounterIdParts) {
            if (StringUtils.isBlank(encounterId)) {
                continue;
            }
            batch.add(encounterId);
            if (batch.size() == PNC_MAIN_OBSERVATION_ENCOUNTER_BATCH_SIZE) {
                mergeImmunizationsFromChunk(batch, result);
                batch.clear();
            }
        }
        if (!batch.isEmpty()) {
            mergeImmunizationsFromChunk(batch, result);
        }
        return result;
    }

    private void mergeImmunizationsFromChunk(List<String> chunk, Map<String, List<Immunization>> result) {
        String encounterRefs = buildEncounterRefs(chunk);
        String url = String.format(Constants.GET_IMMUNIZATION_BY_ENCOUNTER_REFS, encounterRefs);
        mergeImmunizationsFromBundle(restApiUtil.getAllPagesForCurrentUser(url), result);
    }

    private String buildEncounterRefs(List<String> encounterIds) {
        return encounterIds.stream()
                .map(id -> StringUtil.concatString(String.valueOf(ResourceType.Encounter),
                        Constants.FORWARD_SLASH, id))
                .collect(Collectors.joining(Constants.COMMA));
    }

    private void mergeImmunizationsFromBundle(Bundle immunizationBundle, Map<String, List<Immunization>> result) {
        if (immunizationBundle == null || immunizationBundle.getEntry() == null) {
            return;
        }
        for (Bundle.BundleEntryComponent entry : immunizationBundle.getEntry()) {
            if (entry.getResource() instanceof Immunization immunization
                    && immunization.hasEncounter() && immunization.getEncounter().hasReference()) {
                String encId = fhirUtils.getIdFromReference(immunization.getEncounter().getReference());
                if (StringUtils.isNotBlank(encId)) {
                    result.computeIfAbsent(encId, k -> new ArrayList<>()).add(immunization);
                }
            }
        }
    }

    private ChildVaccinationDTO mapImmunizationToChildVaccinationDTO(Immunization immunization) {
        ChildVaccinationDTO dto = new ChildVaccinationDTO();
        if (immunization.hasVaccineCode() && immunization.getVaccineCode().hasCoding()) {
            dto.setVaccineName(immunization.getVaccineCode().getCodingFirstRep().getCode());
        }
        dto.setStatus(mapImmunizationStatusToChildVaccinationStatus(immunization.getStatus()));
        if (immunization.hasOccurrenceDateTimeType()) {
            dto.setVaccinatedDate(immunization.getOccurrenceDateTimeType().getValue());
        }
        if (immunization.hasStatusReason() && immunization.getStatusReason().hasCoding()) {
            dto.setReason(immunization.getStatusReason().getCodingFirstRep().getCode());
        }
        return dto;
    }

    /**
     * Mirrors ImmunisationServiceImpl's private status mapping — duplicated (not shared) because
     * ImmunisationServiceImpl already depends on PatientService, so injecting ImmunisationService
     * here would create a circular dependency.
     */
    private String mapImmunizationStatusToChildVaccinationStatus(Immunization.ImmunizationStatus status) {
        if (Objects.isNull(status)) {
            return null;
        }
        return switch (status) {
            case COMPLETED -> Constants.VACCINATED;
            case ENTEREDINERROR -> Constants.MISSED;
            case NOTDONE -> Constants.UPCOMING;
            default -> null;
        };
    }

    /**
     * Fills {@code nextFollowUpDate} on ncdmedicalreview items from the scheduled medical-review
     * {@link Appointment}'s {@code start} date (the same resource
     * {@code updateNCDAppointment}/{@code addOrUpdateNextVisitDate} writes to and
     * {@code setNextMedicalReviewDate} reads back on the patient-details path). Only fills items
     * that don't already have a next-follow-up date from a referral {@link ServiceRequest}.
     */
    private void enrichAssessmentHistoryNextFollowUpDates(List<AssessmentHistoryItemDTO> items) {
        List<AssessmentHistoryItemDTO> targets = items.stream()
                .filter(item -> Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE.equals(item.getServiceProvided()))
                .filter(item -> StringUtils.isNotBlank(item.getHouseholdMemberId()))
                .filter(item -> Objects.isNull(item.getNextFollowUpDate()))
                .toList();
        if (targets.isEmpty()) {
            return;
        }
        List<String> memberIds = targets.stream()
                .map(AssessmentHistoryItemDTO::getHouseholdMemberId)
                .distinct()
                .toList();
        Map<String, Date> nextFollowUpDateByMemberId = fetchMedicalReviewAppointmentStartsByMemberId(memberIds);
        if (nextFollowUpDateByMemberId.isEmpty()) {
            return;
        }
        for (AssessmentHistoryItemDTO item : targets) {
            Date nextFollowUpDate = nextFollowUpDateByMemberId.get(item.getHouseholdMemberId());
            if (Objects.nonNull(nextFollowUpDate)) {
                item.setNextFollowUpDate(nextFollowUpDate);
            }
        }
    }

    private Map<String, Date> fetchMedicalReviewAppointmentStartsByMemberId(List<String> memberIds) {
        Map<String, Date> result = new HashMap<>();
        List<String> batch = new ArrayList<>(PNC_MAIN_OBSERVATION_ENCOUNTER_BATCH_SIZE);
        for (String memberId : memberIds) {
            batch.add(memberId);
            if (batch.size() == PNC_MAIN_OBSERVATION_ENCOUNTER_BATCH_SIZE) {
                mergeMedicalReviewAppointmentStarts(batch, result);
                batch.clear();
            }
        }
        if (!batch.isEmpty()) {
            mergeMedicalReviewAppointmentStarts(batch, result);
        }
        return result;
    }

    private void mergeMedicalReviewAppointmentStarts(List<String> memberIds, Map<String, Date> result) {
        String actorRefs = memberIds.stream()
                .map(id -> StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, id))
                .collect(Collectors.joining(Constants.COMMA));
        String url = String.format(Constants.GET_MEDICAL_REVIEW_APPOINTMENTS_BY_ACTORS, actorRefs,
                FhirIdentifierConstants.APPOINTMENT_TYPE_SYSTEM_URL, Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE);
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(url);
        if (Objects.isNull(bundle) || Objects.isNull(bundle.getEntry())) {
            return;
        }
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Appointment.class::isInstance)
                .map(Appointment.class::cast)
                .forEach(appointment -> {
                    String memberId = extractAppointmentRelatedPersonId(appointment);
                    if (StringUtils.isNotBlank(memberId) && appointment.hasStart()) {
                        result.putIfAbsent(memberId, appointment.getStart());
                    }
                });
    }

    private String extractAppointmentRelatedPersonId(Appointment appointment) {
        return appointment.getParticipant().stream()
                .filter(p -> Objects.nonNull(p.getActor()) && Objects.nonNull(p.getActor().getReference())
                        && p.getActor().getReference().contains(String.valueOf(ResourceType.RelatedPerson)))
                .map(p -> fhirUtils.getIdFromReference(p.getActor().getReference()))
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    /**
     * Resolves each Encounter's serviceProvider Organization into a facility name. The Organization
     * resources normally arrive already included on the initial Encounter search (see
     * {@link Constants#ASSESSMENT_HISTORY_ENCOUNTER_INCLUDES}), grouped by id into
     * {@code organizationById} by {@link #classifyBundleEntries} — no separate FHIR call needed.
     * If the server-side include yields nothing (e.g. an include cap on a large bundle), falls
     * back to a dedicated Organization batch fetch so facility names aren't silently dropped.
     */
    private void enrichAssessmentHistoryFacilities(List<AssessmentHistoryItemDTO> items,
            Map<String, String> facilityIdByEncounterId, Map<String, Organization> organizationById) {
        if (items.isEmpty() || facilityIdByEncounterId.isEmpty()) {
            return;
        }
        Map<String, String> facilityNameById = new HashMap<>();
        organizationById.forEach((id, organization) -> {
            if (StringUtils.isNotBlank(organization.getName())) {
                facilityNameById.put(id, organization.getName());
            }
        });
        if (facilityNameById.isEmpty()) {
            facilityNameById.putAll(fetchFacilityNamesByIds(
                    facilityIdByEncounterId.values().stream().distinct().toList()));
        }
        if (facilityNameById.isEmpty()) {
            return;
        }
        for (AssessmentHistoryItemDTO item : items) {
            String facilityId = facilityIdByEncounterId.get(item.getEncounterId());
            String facilityName = StringUtils.isNotBlank(facilityId) ? facilityNameById.get(facilityId) : null;
            if (StringUtils.isNotBlank(facilityName)) {
                item.setFacilityName(facilityName);
            }
        }
    }

    /**
     * Fallback batch-resolve of Organization names by id, mirroring the lookup used for referral
     * site names in {@code enrichFollowUpListWithServiceRequests}. Only invoked when the
     * assessment-history include didn't return the Organizations inline.
     */
    private Map<String, String> fetchFacilityNamesByIds(List<String> facilityIds) {
        Map<String, String> facilityNameById = new HashMap<>();
        if (facilityIds.isEmpty()) {
            return facilityNameById;
        }
        Bundle organizationBundle = restApiUtil.getAllPagesForCurrentUser(String.format(Constants.ORGANIZATION_PARAMS,
                String.join(Constants.COMMA, facilityIds)));
        if (Objects.isNull(organizationBundle) || Objects.isNull(organizationBundle.getEntry())
                || organizationBundle.getEntry().isEmpty()) {
            return facilityNameById;
        }
        organizationBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Organization.class::isInstance)
                .map(Organization.class::cast)
                .forEach(organization -> {
                    if (StringUtils.isNotBlank(organization.getName())) {
                        facilityNameById.put(organization.getIdElement().getIdPart(), organization.getName());
                    }
                });
        return facilityNameById;
    }

    private List<AssessmentHistoryItemDTO> getMemberAssessmentHistoryPaginatedAcrossMemberIdChunks(
            RequestDTO request, List<String> memberIds) {
        Map<String, AssessmentHistoryItemDTO> itemsByEncounterId = new LinkedHashMap<>();
        for (int i = 0; i < memberIds.size(); i += MEMBER_ASSESSMENT_MEMBER_BATCH_SIZE) {
            int end = Math.min(i + MEMBER_ASSESSMENT_MEMBER_BATCH_SIZE, memberIds.size());
            mergeAssessmentHistoryByEncounterId(itemsByEncounterId,
                    fetchAllAssessmentHistoryPagesForParticipants(memberIds.subList(i, end), request));
        }
        List<AssessmentHistoryItemDTO> merged = new ArrayList<>(itemsByEncounterId.values());
        merged.sort(assessmentHistoryVisitDateDescending());
        return paginateAssessmentHistory(merged, request.getSkip(), request.getLimit());
    }

    private static void mergeAssessmentHistoryByEncounterId(
            Map<String, AssessmentHistoryItemDTO> itemsByEncounterId,
            List<AssessmentHistoryItemDTO> chunkItems) {
        for (AssessmentHistoryItemDTO item : chunkItems) {
            if (item != null && StringUtils.isNotBlank(item.getEncounterId())) {
                itemsByEncounterId.putIfAbsent(item.getEncounterId(), item);
            }
        }
    }

    private List<AssessmentHistoryItemDTO> fetchAllAssessmentHistoryPagesForParticipants(
            List<String> memberIds, RequestDTO request) {
        String participantRefs = buildRelatedPersonParticipantRefs(memberIds);
        int pageLimit = resolveAssessmentHistoryPageLimit(request.getLimit());
        List<AssessmentHistoryItemDTO> allItems = new ArrayList<>();
        int skip = 0;
        List<AssessmentHistoryItemDTO> pageItems = fetchAssessmentHistoryPageForParticipants(
                participantRefs, request, skip, pageLimit);
        allItems.addAll(pageItems);
        // NOTE: do NOT break on size<pageLimit. FHIR _count is a hint and HAPI can return
        // fewer matches than _count on a non-final page. Only an empty page is a correct
        // termination signal (mirrors spice-service PatientServiceImpl#getMemberAssessmentHistory).
        while (!pageItems.isEmpty()) {
            skip += pageLimit;
            pageItems = fetchAssessmentHistoryPageForParticipants(participantRefs, request, skip, pageLimit);
            allItems.addAll(pageItems);
        }
        return allItems;
    }

    private List<AssessmentHistoryItemDTO> fetchAssessmentHistoryPageForParticipants(
            String participantRefs, RequestDTO request, int skip, int pageLimit) {
        String url = finalizeMemberAssessmentHistoryUrl(
                buildMembersParticipantBaseUrl(participantRefs, skip, pageLimit), request);
        return fetchAssessmentHistoryFromUrl(url);
    }

    private static int resolveAssessmentHistoryPageLimit(int limit) {
        return limit > 0 ? limit : DEFAULT_ASSESSMENT_HISTORY_PAGE_LIMIT;
    }

    private static List<AssessmentHistoryItemDTO> paginateAssessmentHistory(
            List<AssessmentHistoryItemDTO> items, int skip, int limit) {
        int pageLimit = resolveAssessmentHistoryPageLimit(limit);
        if (skip >= items.size()) {
            return List.of();
        }
        int end = Math.min(skip + pageLimit, items.size());
        return new ArrayList<>(items.subList(skip, end));
    }

    private static Comparator<AssessmentHistoryItemDTO> assessmentHistoryVisitDateDescending() {
        return Comparator.comparing(AssessmentHistoryItemDTO::getVisitDate,
                Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private List<String> resolveAssessmentHistoryMemberIds(RequestDTO request) {
        if (StringUtils.isNotBlank(request.getMemberId())) {
            return List.of(request.getMemberId().trim());
        }
        return normalizeMemberIds(request.getMemberIds());
    }

    private static List<String> normalizeMemberIds(List<String> memberIds) {
        if (Objects.isNull(memberIds) || memberIds.isEmpty()) {
            return List.of();
        }
        return memberIds.stream()
                .filter(StringUtils::isNotBlank)
                .map(String::trim)
                .distinct()
                .toList();
    }

    private String buildRelatedPersonParticipantRefs(List<String> memberIds) {
        return memberIds.stream()
                .map(id -> StringUtil.concatString(
                        String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, id))
                .collect(Collectors.joining(Constants.COMMA));
    }

    /**
     * Vitals/RMNCH Observations are no longer fetched from FHIR here — they arrive already
     * revincluded on the initial Encounter search (see
     * {@link Constants#ASSESSMENT_HISTORY_ENCOUNTER_INCLUDES}), grouped by encounter id into
     * {@code encounterIdToObservations} by {@link #classifyBundleEntries}. Only Condition
     * (keyed by Patient, not Encounter — can't be revincluded off the Encounter search) still
     * requires a separate FHIR call.
     */
    private void enrichAssessmentHistoryObservations(List<AssessmentHistoryItemDTO> items,
            Map<String, String> pregnancyEpisodeIdByEncounterId, Map<String, String> patientReferenceByEncounterId,
            Map<String, String> ncdPatientStatusByEncounterId,
            Map<String, List<Observation>> encounterIdToObservations) {
        if (items == null || items.isEmpty()) {
            return;
        }
        List<AssessmentHistoryItemDTO> enrichableItems = new ArrayList<>();
        Set<String> vitalEncounterIds = new LinkedHashSet<>();
        Set<String> rmnchEncounterIds = new LinkedHashSet<>();
        Set<String> enrollmentPatientReferences = new LinkedHashSet<>();
        collectAssessmentHistoryEnrichmentTargets(items, enrichableItems, vitalEncounterIds, rmnchEncounterIds,
                enrollmentPatientReferences, patientReferenceByEncounterId);
        if (enrichableItems.isEmpty()) {
            return;
        }
        backfillMissingRevincludedObservations(vitalEncounterIds, rmnchEncounterIds, encounterIdToObservations);
        Map<String, List<Observation>> vitalObservationsByEncounter =
                fetchVitalObservationsGroupedByEncounterId(vitalEncounterIds, encounterIdToObservations);
        Map<String, List<Observation>> rmnchObservationsByEncounter =
                fetchEncounterObservationsGroupedByEncounterId(rmnchEncounterIds, encounterIdToObservations);
        Map<String, List<Condition>> conditionsByPatientReference =
                fetchConditionsGroupedByPatientReference(enrollmentPatientReferences);
        applyAssessmentHistoryObservations(enrichableItems, vitalObservationsByEncounter, rmnchObservationsByEncounter,
                conditionsByPatientReference, pregnancyEpisodeIdByEncounterId, patientReferenceByEncounterId,
                ncdPatientStatusByEncounterId);
        applyAssessmentHistorySymptoms(enrichableItems, encounterIdToObservations);
    }

    /**
     * The shared Encounter search's {@code _revinclude=Observation:encounter} can silently
     * truncate when a page pulls in more combined resources than HAPI's default include-count
     * cap allows — this gets worse the larger the batch (e.g. a village-scoped sync covering
     * many members at once), independent of the Encounter {@code _count} page size. When that
     * happens, an encounter that genuinely has Observations ends up with none in
     * {@code encounterIdToObservations}, indistinguishable from an encounter that legitimately
     * has none. HAPI gives no error/warning when it truncates, so rather than trying to detect
     * truncation directly, backfill every encounter that came back empty with a small dedicated
     * (non-revinclude) Observation fetch scoped to just those ids — cheap, and immune to the same
     * cap since it's not combined with an Encounter search.
     */
    private void backfillMissingRevincludedObservations(Set<String> vitalEncounterIds,
            Set<String> rmnchEncounterIds, Map<String, List<Observation>> encounterIdToObservations) {
        Set<String> missingEncounterIds = new LinkedHashSet<>();
        for (String encounterId : vitalEncounterIds) {
            if (isObservationBucketEmpty(encounterId, encounterIdToObservations)) {
                missingEncounterIds.add(encounterId);
            }
        }
        for (String encounterId : rmnchEncounterIds) {
            if (isObservationBucketEmpty(encounterId, encounterIdToObservations)) {
                missingEncounterIds.add(encounterId);
            }
        }
        if (missingEncounterIds.isEmpty()) {
            return;
        }
        fetchObservationsGroupedByEncounterId(missingEncounterIds)
                .forEach((encounterId, observations) -> encounterIdToObservations.merge(encounterId, observations,
                        (existing, fetched) -> fetched));
    }

    private boolean isObservationBucketEmpty(String encounterId,
            Map<String, List<Observation>> encounterIdToObservations) {
        List<Observation> observations = encounterIdToObservations.get(encounterId);
        return observations == null || observations.isEmpty();
    }

    /**
     * Fetches Observations for every id in {@code encounterIdParts} in chunks of
     * {@link #PNC_MAIN_OBSERVATION_ENCOUNTER_BATCH_SIZE}, firing all chunk requests concurrently
     * instead of one at a time. Safe without extra locking beyond a {@link ConcurrentHashMap}: chunks
     * partition {@code encounterIdParts} into disjoint id sets, so no two chunk threads ever write to
     * the same encounter's observation list — only concurrent inserts of *different* keys, which
     * {@link ConcurrentHashMap#computeIfAbsent} handles safely. Bounded by the same {@code RestApiUtil}
     * semaphore as every other outbound FHIR call, so this does not raise peak FHIR-server concurrency.
     */
    private Map<String, List<Observation>> fetchObservationsGroupedByEncounterId(Collection<String> encounterIdParts) {
        Map<String, List<Observation>> result = new ConcurrentHashMap<>();
        if (encounterIdParts == null || encounterIdParts.isEmpty()) {
            return result;
        }
        List<String> distinctIds = encounterIdParts.stream().filter(StringUtils::isNotBlank).toList();
        List<CompletableFuture<Void>> chunkFutures = new ArrayList<>();
        for (int i = 0; i < distinctIds.size(); i += PNC_MAIN_OBSERVATION_ENCOUNTER_BATCH_SIZE) {
            List<String> chunk = distinctIds.subList(i, Math.min(i + PNC_MAIN_OBSERVATION_ENCOUNTER_BATCH_SIZE, distinctIds.size()));
            chunkFutures.add(UserContextAsync.supplyAsync(() -> {
                mergeObservationsFromEncounterChunk(chunk, result);
                return null;
            }));
        }
        CompletableFuture.allOf(chunkFutures.toArray(new CompletableFuture[0])).join();
        return result;
    }

    private void mergeObservationsFromEncounterChunk(List<String> chunk, Map<String, List<Observation>> result) {
        String encounterRefs = buildEncounterRefs(chunk);
        String url = String.format(Constants.GET_OBSERVATION_BY_ENCOUNTER_REFS, encounterRefs);
        Bundle bundle = restApiUtil.getAllPagesForCurrentUser(url);
        if (bundle == null || bundle.getEntry() == null) {
            return;
        }
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (entry.getResource() instanceof Observation observation
                    && observation.hasEncounter() && observation.getEncounter().hasReference()) {
                String encId = fhirUtils.getIdFromReference(observation.getEncounter().getReference());
                if (StringUtils.isNotBlank(encId)) {
                    result.computeIfAbsent(encId, k -> new ArrayList<>()).add(observation);
                }
            }
        }
    }

    private void collectAssessmentHistoryEnrichmentTargets(List<AssessmentHistoryItemDTO> items,
            List<AssessmentHistoryItemDTO> enrichableItems, Set<String> vitalEncounterIds,
            Set<String> rmnchEncounterIds, Set<String> enrollmentPatientReferences,
            Map<String, String> patientReferenceByEncounterId) {
        for (AssessmentHistoryItemDTO item : items) {
            if (isEnrollmentEnrichment(item.getServiceProvided())) {
                String patientReference = patientReferenceByEncounterId.get(item.getEncounterId());
                if (StringUtils.isNotBlank(patientReference)) {
                    enrichableItems.add(item);
                    enrollmentPatientReferences.add(patientReference);
                }
            } else if (shouldEnrichObservations(item.getServiceProvided())
                    && StringUtils.isNotBlank(item.getEncounterId())) {
                enrichableItems.add(item);
                if (isVitalObservationEnrichment(item.getServiceProvided())) {
                    vitalEncounterIds.add(item.getEncounterId());
                } else {
                    rmnchEncounterIds.add(item.getEncounterId());
                }
            }
        }
    }

    private void applyAssessmentHistoryObservations(List<AssessmentHistoryItemDTO> enrichableItems,
            Map<String, List<Observation>> vitalObservationsByEncounter,
            Map<String, List<Observation>> rmnchObservationsByEncounter,
            Map<String, List<Condition>> conditionsByPatientReference,
            Map<String, String> pregnancyEpisodeIdByEncounterId, Map<String, String> patientReferenceByEncounterId,
            Map<String, String> ncdPatientStatusByEncounterId) {
        for (AssessmentHistoryItemDTO item : enrichableItems) {
            Map<String, String> observationMap = buildAssessmentHistoryObservationMap(item,
                    vitalObservationsByEncounter, rmnchObservationsByEncounter, conditionsByPatientReference,
                    pregnancyEpisodeIdByEncounterId, patientReferenceByEncounterId);
            applyNcdPatientStatusToObservationMap(item, observationMap, ncdPatientStatusByEncounterId);
            if (!observationMap.isEmpty()) {
                item.setObservations(observationMap);
            }
        }
    }

    private void applyAssessmentHistorySymptoms(List<AssessmentHistoryItemDTO> enrichableItems,
            Map<String, List<Observation>> encounterIdToObservations) {
        for (AssessmentHistoryItemDTO item : enrichableItems) {
            if (!isSymptomEnrichmentEncounter(item.getServiceProvided())) {
                continue;
            }
            Map<String, String> observationMap = item.getObservations();
            if (observationMap == null) {
                observationMap = new HashMap<>();
            }
            appendSymptomsToObservationMap(observationMap, item.getEncounterId(), encounterIdToObservations);
            if (!observationMap.isEmpty()) {
                item.setObservations(observationMap);
            }
        }
    }

    private boolean isSymptomEnrichmentEncounter(String serviceProvided) {
        if (StringUtils.isBlank(serviceProvided)) {
            return false;
        }
        return Constants.NCD.equalsIgnoreCase(serviceProvided)
                || Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE.equalsIgnoreCase(serviceProvided);
    }

    private void appendSymptomsToObservationMap(Map<String, String> observationMap, String encounterId,
            Map<String, List<Observation>> encounterIdToObservations) {
        if (StringUtils.isBlank(encounterId) || encounterIdToObservations == null) {
            return;
        }
        List<String> symptoms = extractSymptomTextsFromObservations(
                encounterIdToObservations.getOrDefault(encounterId, List.of()));
        if (!symptoms.isEmpty()) {
            observationMap.put(Constants.ASSESSMENT_HISTORY_SYMPTOMS,
                    String.join(StringUtil.concatString(Constants.COMMA, Constants.EMPTY_SPACE), symptoms));
        }
    }

    private List<String> extractSymptomTextsFromObservations(List<Observation> observations) {
        List<String> symptoms = new ArrayList<>();
        for (Observation observation : observations) {
            if (Observation.ObservationStatus.CANCELLED.equals(observation.getStatus())) {
                continue;
            }
            if (isSignsObservation(observation)) {
                appendSignsObservationComponents(observation, symptoms);
            } else if (isNcdSymptomObservation(observation)) {
                Bundle bundle = new Bundle();
                bundle.addEntry().setResource(observation);
                symptoms.addAll(symptomConverter.getSymptomListByBundle(bundle, true));
            }
        }
        return symptoms.stream().filter(StringUtils::isNotBlank).distinct().toList();
    }

    private boolean isSignsObservation(Observation observation) {
        return hasObservationTypeIdentifier(observation, Constants.SIGNS);
    }

    private boolean isNcdSymptomObservation(Observation observation) {
        return hasObservationTypeIdentifier(observation,
                StringUtil.concatString(Constants.OBSERVATION_PATIENT_SYMPTOM, Constants.NCD_SYMPTOM));
    }

    private boolean hasObservationTypeIdentifier(Observation observation, String typeValue) {
        if (!observation.hasIdentifier()) {
            return false;
        }
        return observation.getIdentifier().stream()
                .filter(Identifier::hasSystem)
                .filter(Identifier::hasValue)
                .anyMatch(identifier -> FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(identifier.getSystem())
                        && typeValue.equals(identifier.getValue()));
    }

    private void appendSignsObservationComponents(Observation observation, List<String> symptoms) {
        for (Observation.ObservationComponentComponent component : observation.getComponent()) {
            if (!component.hasCode() || StringUtils.isBlank(component.getCode().getText())) {
                continue;
            }
            String sign = component.getCode().getText().trim();
            if (!Constants.YES.equalsIgnoreCase(sign) && !Constants.NO.equalsIgnoreCase(sign)) {
                symptoms.add(symptomConverter.resolveSymptomDisplayName(sign));
            }
        }
    }

    private Map<String, String> buildAssessmentHistoryObservationMap(AssessmentHistoryItemDTO item,
            Map<String, List<Observation>> vitalObservationsByEncounter,
            Map<String, List<Observation>> rmnchObservationsByEncounter,
            Map<String, List<Condition>> conditionsByPatientReference,
            Map<String, String> pregnancyEpisodeIdByEncounterId,
            Map<String, String> patientReferenceByEncounterId) {
        if (isEnrollmentEnrichment(item.getServiceProvided())) {
            String patientReference = patientReferenceByEncounterId.get(item.getEncounterId());
            List<Condition> conditions = conditionsByPatientReference.getOrDefault(patientReference, List.of());
            return buildEnrollmentHealthHistoryMap(conditions);
        }
        boolean isVital = isVitalObservationEnrichment(item.getServiceProvided());
        List<Observation> observations = isVital
                ? vitalObservationsByEncounter.getOrDefault(item.getEncounterId(), List.of())
                : rmnchObservationsByEncounter.getOrDefault(item.getEncounterId(), List.of());
        return isVital
                ? buildVitalsMapFromObservations(observations)
                : buildRmnchObservationsMap(item, observations, pregnancyEpisodeIdByEncounterId);
    }

    private void applyNcdPatientStatusToObservationMap(AssessmentHistoryItemDTO item,
            Map<String, String> observationMap, Map<String, String> ncdPatientStatusByEncounterId) {
        if (!Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE.equals(item.getServiceProvided())) {
            return;
        }
        String ncdPatientStatus = ncdPatientStatusByEncounterId.get(item.getEncounterId());
        if (StringUtils.isNotBlank(ncdPatientStatus)) {
            observationMap.put(Constants.NCD_PATIENT_STATUS, ncdPatientStatus);
        }
    }

    private boolean shouldEnrichObservations(String serviceProvided) {
        return isVitalObservationEnrichment(serviceProvided) || isRmnchObservationEnrichment(serviceProvided)
                || isOtherServicesObservationEnrichment(serviceProvided)
                || isChildhoodVisitObservationEnrichment(serviceProvided);
    }

    private boolean isVitalObservationEnrichment(String serviceProvided) {
        return serviceProvided != null && VITAL_OBSERVATION_ENRICHMENT_TYPES.contains(serviceProvided);
    }

    private boolean isRmnchObservationEnrichment(String serviceProvided) {
        return serviceProvided != null && RMNCH_OBSERVATION_ENRICHMENT_TYPES.contains(serviceProvided);
    }

    private boolean isOtherServicesObservationEnrichment(String serviceProvided) {
        return Constants.OTHER_SERVICES.equals(serviceProvided);
    }

    private boolean isChildhoodVisitObservationEnrichment(String serviceProvided) {
        return Constants.CHILDHOOD_VISIT.equals(serviceProvided);
    }

    private boolean isEnrollmentEnrichment(String serviceProvided) {
        return Constants.ENROLLMENT.equals(serviceProvided);
    }

    /**
     * Filters the already-revincluded {@code encounterIdToObservations} down to the vitals-type
     * encounters, keeping only Observations matching the same 8 identifier tokens
     * ({@link #VITAL_OBSERVATION_IDENTIFIER_TOKEN_SET}) the old server-side
     * {@code identifier=} query filter used — replicates that filter client-side since
     * {@code _revinclude} has no equivalent "and filter by identifier" option.
     */
    private Map<String, List<Observation>> fetchVitalObservationsGroupedByEncounterId(
            Collection<String> encounterIdParts, Map<String, List<Observation>> encounterIdToObservations) {
        Map<String, List<Observation>> result = new HashMap<>();
        if (encounterIdParts == null || encounterIdParts.isEmpty()) {
            return result;
        }
        for (String encounterId : encounterIdParts) {
            if (StringUtils.isBlank(encounterId)) {
                continue;
            }
            List<Observation> matching = encounterIdToObservations.getOrDefault(encounterId, List.of()).stream()
                    .filter(this::isVitalObservation)
                    .toList();
            if (!matching.isEmpty()) {
                result.put(encounterId, matching);
            }
        }
        return result;
    }

    private boolean isVitalObservation(Observation observation) {
        if (!observation.hasIdentifier()) {
            return false;
        }
        return observation.getIdentifier().stream()
                .filter(Identifier::hasSystem)
                .filter(Identifier::hasValue)
                .anyMatch(identifier -> VITAL_OBSERVATION_IDENTIFIER_TOKEN_SET.contains(StringUtil.concatString(
                        identifier.getSystem(), Constants.VERTICAL_BAR, identifier.getValue())));
    }

    /**
     * Filters the already-revincluded {@code encounterIdToObservations} down to the RMNCH-type
     * encounters — unfiltered by identifier, same as the old server-side query for this bucket.
     */
    private Map<String, List<Observation>> fetchEncounterObservationsGroupedByEncounterId(
            Collection<String> encounterIdParts, Map<String, List<Observation>> encounterIdToObservations) {
        Map<String, List<Observation>> result = new HashMap<>();
        if (encounterIdParts == null || encounterIdParts.isEmpty()) {
            return result;
        }
        for (String encounterId : encounterIdParts) {
            if (StringUtils.isBlank(encounterId)) {
                continue;
            }
            List<Observation> observations = encounterIdToObservations.get(encounterId);
            if (observations != null && !observations.isEmpty()) {
                result.put(encounterId, observations);
            }
        }
        return result;
    }

    /**
     * Batch-fetches health-history/confirm-diagnosis {@link Condition}s for enrollment entries in
     * member assessment history, grouped by patient id. Conditions are linked to the Patient (set at
     * enrollment), not to a specific Encounter, so this batches by patient reference rather than by
     * encounter id like the vitals/RMNCH enrichment above.
     */
    private Map<String, List<Condition>> fetchConditionsGroupedByPatientReference(
            Collection<String> patientReferences) {
        Map<String, List<Condition>> result = new HashMap<>();
        if (patientReferences == null || patientReferences.isEmpty()) {
            return result;
        }
        List<String> batch = new ArrayList<>(PNC_MAIN_OBSERVATION_ENCOUNTER_BATCH_SIZE);
        for (String patientReference : patientReferences) {
            if (StringUtils.isBlank(patientReference)) {
                continue;
            }
            batch.add(patientReference);
            if (batch.size() == PNC_MAIN_OBSERVATION_ENCOUNTER_BATCH_SIZE) {
                mergeConditionsFromChunk(batch, result);
                batch.clear();
            }
        }
        if (!batch.isEmpty()) {
            mergeConditionsFromChunk(batch, result);
        }
        return result;
    }

    private void mergeConditionsFromChunk(List<String> chunk, Map<String, List<Condition>> result) {
        String patientRefs = buildPatientRefs(chunk);
        String url = String.format(Constants.GET_CONDITIONS_BY_PATIENT_REFS, patientRefs);
        mergeConditionsFromBundle(restApiUtil.getAllPagesForCurrentUser(url), result);
    }

    private String buildPatientRefs(List<String> patientIds) {
        return patientIds.stream()
                .map(id -> StringUtil.concatString(String.valueOf(ResourceType.Patient),
                        Constants.FORWARD_SLASH, id))
                .collect(Collectors.joining(Constants.COMMA));
    }

    private void mergeConditionsFromBundle(Bundle conditionBundle, Map<String, List<Condition>> result) {
        if (conditionBundle == null || conditionBundle.getEntry() == null) {
            return;
        }
        for (Bundle.BundleEntryComponent entry : conditionBundle.getEntry()) {
            if (entry.getResource() instanceof Condition condition
                    && condition.hasSubject() && condition.getSubject().hasReference()) {
                String patientId = fhirUtils.getIdFromReference(condition.getSubject().getReference());
                if (StringUtils.isNotBlank(patientId)) {
                    result.computeIfAbsent(patientId, k -> new ArrayList<>()).add(condition);
                }
            }
        }
    }


    /**
     * FHIR identifier tokens for vital observations across app types:
     * non-community uses observation-type (bloodPressure, bloodGlucose, …);
     * community (SK) uses vitals-type (bp, bg, height, weight).
     */
    private static String buildVitalObservationIdentifierTokens() {
        List<String> tokens = new ArrayList<>(8);
        Stream.of(
                Constants.OBSERVATION_BLOOD_PRESSURE,
                Constants.OBSERVATION_BLOOD_GLUCOSE,
                Constants.OBSERVATION_HEIGHT,
                Constants.OBSERVATION_WEIGHT)
                .forEach(type -> tokens.add(StringUtil.concatString(
                        FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                        Constants.VERTICAL_BAR,
                        type)));
        COMMUNITY_VITAL_RESPONSE_KEYS.forEach(type -> tokens.add(StringUtil.concatString(
                FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL,
                Constants.VERTICAL_BAR,
                type)));
        return String.join(Constants.COMMA, tokens);
    }

    /**
     * Flattens an enrollment patient's health-history/confirm-diagnosis {@link Condition}s into the
     * generic {@code observations} map, reusing the same {@link #processCondition} routing already
     * used by {@code patient/patientDetails}.
     */
    private Map<String, String> buildEnrollmentHealthHistoryMap(List<Condition> conditions) {
        Map<String, String> observationMap = new LinkedHashMap<>();
        if (conditions == null || conditions.isEmpty()) {
            return observationMap;
        }
        PatientHealthHistoryDTO healthHistory = new PatientHealthHistoryDTO();
        List<String> confirmDiagnosis = new ArrayList<>();
        conditions.forEach(condition -> processCondition(condition, healthHistory, confirmDiagnosis));
        if (StringUtils.isNotBlank(healthHistory.getHeartAttack())) {
            observationMap.put(MetaCodeConstants.HEART_ATTACK, healthHistory.getHeartAttack());
        }
        if (StringUtils.isNotBlank(healthHistory.getStroke())) {
            observationMap.put(MetaCodeConstants.STROKE, healthHistory.getStroke());
        }
        if (StringUtils.isNotBlank(healthHistory.getKidneyDisease())) {
            observationMap.put(MetaCodeConstants.KIDNEY_DISEASE, healthHistory.getKidneyDisease());
        }
        if (StringUtils.isNotBlank(healthHistory.getCopd())) {
            observationMap.put(MetaCodeConstants.COPD, healthHistory.getCopd());
        }
        if (!confirmDiagnosis.isEmpty()) {
            observationMap.put(Constants.CONFIRM_DIAGNOSIS,
                    String.join(StringUtil.concatString(Constants.COMMA, Constants.EMPTY_SPACE), confirmDiagnosis));
        }
        return observationMap;
    }

    private Map<String, String> buildVitalsMapFromObservations(List<Observation> observations) {
        Map<String, String> vitals = new LinkedHashMap<>();
        for (Observation observation : observations) {
            resolveVitalResponseKey(observation).ifPresent(key -> {
                if (Constants.BG.equals(key)) {
                    appendBloodGlucoseVital(vitals, observation);
                } else {
                    putIfPresent(vitals, key, formatVitalObservationValue(observation, key));
                }
            });
        }
        return vitals;
    }

    private void appendBloodGlucoseVital(Map<String, String> vitals, Observation observation) {
        putIfPresent(vitals, Constants.BG, formatBloodGlucose(observation));
        putIfPresent(vitals, Constants.BG_TYPE, extractBloodGlucoseType(observation));
    }

    private String extractBloodGlucoseType(Observation observation) {
        GlucoseLogDTO glucoseLogDTO = new GlucoseLogDTO();
        spiceConverter.setGlucoseLogDTO(observation, glucoseLogDTO);
        return glucoseLogDTO.getGlucoseType();
    }

    private Optional<String> resolveVitalResponseKey(Observation observation) {
        Optional<String> communityKey = Optional.empty();
        for (Identifier identifier : observation.getIdentifier()) {
            if (FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {
                Optional<String> observationTypeKey = mapObservationTypeToVitalKey(identifier.getValue());
                if (observationTypeKey.isPresent()) {
                    return observationTypeKey;
                }
            } else if (communityKey.isEmpty()
                    && FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL.equals(identifier.getSystem())
                    && COMMUNITY_VITAL_RESPONSE_KEYS.contains(identifier.getValue())) {
                communityKey = Optional.of(identifier.getValue());
            }
        }
        return communityKey;
    }

    private Optional<String> mapObservationTypeToVitalKey(String observationType) {
        if (observationType == null) {
            return Optional.empty();
        }
        return switch (observationType) {
            case Constants.OBSERVATION_BLOOD_PRESSURE -> Optional.of(Constants.BP);
            case Constants.OBSERVATION_BLOOD_GLUCOSE -> Optional.of(Constants.BG);
            case Constants.OBSERVATION_HEIGHT -> Optional.of(Constants.HEIGHT);
            case Constants.OBSERVATION_WEIGHT -> Optional.of(Constants.WEIGHT);
            default -> Optional.empty();
        };
    }

    private String formatVitalObservationValue(Observation observation, String vitalKey) {
        return switch (vitalKey) {
            case Constants.BP -> formatBloodPressure(observation);
            case Constants.BG -> formatBloodGlucose(observation);
            case Constants.HEIGHT, Constants.WEIGHT, Constants.BMI -> formatQuantityObservationValue(observation);
            case Constants.CVD_RISK_LEVEL -> formatStringObservationValue(observation);
            case Constants.CVD_RISK_SCORE -> formatCvdRiskScoreObservationValue(observation);
            default -> null;
        };
    }

    private String formatStringObservationValue(Observation observation) {
        if (!observation.hasValueStringType() || observation.getValueStringType().getValue() == null) {
            return null;
        }
        return observation.getValueStringType().getValue();
    }

    private String formatIntegerObservationValue(Observation observation) {
        if (!observation.hasValueIntegerType() || observation.getValueIntegerType().getValue() == null) {
            return null;
        }
        return String.valueOf(observation.getValueIntegerType().getValue());
    }

    /**
     * Community CVD score may be stored as integer or quantity depending on the write path.
     */
    private String formatCvdRiskScoreObservationValue(Observation observation) {
        String integerValue = formatIntegerObservationValue(observation);
        if (StringUtils.isNotBlank(integerValue)) {
            return integerValue;
        }
        return formatQuantityObservationValue(observation);
    }

    private String formatBloodPressure(Observation observation) {
        BpLogDTO bpLogDTO = new BpLogDTO();
        spiceConverter.setBpLogDTO(observation, bpLogDTO);
        double systolic = bpLogDTO.getAvgSystolic();
        double diastolic = bpLogDTO.getAvgDiastolic();
        if (systolic > 0 && diastolic > 0) {
            return (int) systolic + Constants.FORWARD_SLASH + (int) diastolic;
        }
        if (systolic > 0) {
            return String.valueOf((int) systolic);
        }
        return formatIndividualBloodPressureReading(observation);
    }

    private String formatIndividualBloodPressureReading(Observation observation) {
        int systolic = 0;
        int diastolic = 0;
        for (Observation.ObservationComponentComponent component : observation.getComponent()) {
            if (!component.hasCode() || !component.hasValueQuantity()
                    || component.getValueQuantity().getValue() == null) {
                continue;
            }
            String text = component.getCode().getText();
            if (text != null && text.startsWith(MetaCodeConstants.SYSTOLIC_BLOOD_PRESSURE)) {
                systolic = component.getValueQuantity().getValue().intValue();
            }
            if (text != null && text.startsWith(MetaCodeConstants.DIASTOLIC_BLOOD_PRESSURE)) {
                diastolic = component.getValueQuantity().getValue().intValue();
            }
            if (systolic > 0 && diastolic > 0) {
                return systolic + Constants.FORWARD_SLASH + diastolic;
            }
        }
        return null;
    }

    private String formatBloodGlucose(Observation observation) {
        if (observation.hasValueQuantity() && observation.getValueQuantity().getValue() != null) {
            return formatNumericValue(observation.getValueQuantity().getValue().doubleValue());
        }
        GlucoseLogDTO glucoseLogDTO = new GlucoseLogDTO();
        spiceConverter.setGlucoseLogDTO(observation, glucoseLogDTO);
        if (glucoseLogDTO.getGlucoseValue() == null) {
            return null;
        }
        return formatNumericValue(glucoseLogDTO.getGlucoseValue());
    }

    private String formatQuantityObservationValue(Observation observation) {
        if (!observation.hasValueQuantity() || observation.getValueQuantity().getValue() == null) {
            return null;
        }
        return formatNumericValue(observation.getValueQuantity().getValue().doubleValue());
    }

    private String formatNumericValue(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    private void putIfPresent(Map<String, String> map, String key, String value) {
        if (StringUtils.isNotBlank(value)) {
            map.put(key, value);
        }
    }

    private Map<String, String> buildRmnchObservationsMap(AssessmentHistoryItemDTO item, List<Observation> observations,
            Map<String, String> pregnancyEpisodeIdByEncounterId) {
        if (StringUtils.isBlank(item.getServiceProvided())) {
            return Map.of();
        }
        List<Observation> safeObservations = observations == null ? List.of() : observations;
        Map<String, String> result = new LinkedHashMap<>();
        switch (item.getServiceProvided()) {
            case Constants.PWPROFILE -> populatePwProfileObservations(result, safeObservations,
                    pregnancyEpisodeIdByEncounterId.get(item.getEncounterId()));
            case Constants.PREGNANCYOUTCOME -> populatePregnancyOutcomeObservations(result, safeObservations,
                    pregnancyEpisodeIdByEncounterId.get(item.getEncounterId()));
            case Constants.ANC -> populateAncObservations(result, safeObservations,
                    pregnancyEpisodeIdByEncounterId.get(item.getEncounterId()));
            case Constants.PNC_MOTHER -> populatePncMotherObservations(result, safeObservations,
                    pregnancyEpisodeIdByEncounterId.get(item.getEncounterId()));
            case Constants.CHILDHOOD_VISIT -> populateChildhoodVisitObservations(result, safeObservations,
                    pregnancyEpisodeIdByEncounterId.get(item.getEncounterId()));
            case Constants.FAMILY_PLANNING -> populateFamilyPlanningObservations(result, safeObservations);
            case Constants.OTHER_SERVICES -> populateOtherServicesObservations(result, safeObservations);
            default -> { /* no RMNCH observation mapping for this service type */ }
        }
        return result;
    }

    private void populatePwProfileObservations(Map<String, String> result, List<Observation> observations,
            String pregnancyEpisodeId) {
        putIfPresent(result, Constants.GRAVIDA, findObservationValueByCodeText(observations, Constants.GRAVIDA));
        putIfPresent(result, Constants.PARITY, findObservationValueByCodeText(observations, Constants.PARITY));
        putIfPresent(result, Constants.LAST_MENSTRUAL_PERIOD,
                findObservationValueByCodeText(observations, Constants.LAST_MENSTRUAL_PERIOD));
        putIfPresent(result, Constants.ESTIMATED_DELIVERY_DATE,
                findObservationValueByCodeText(observations, Constants.ESTIMATED_DELIVERY_DATE));
        putIfPresent(result, Constants.AGE_OF_LAST_CHILD,
                findObservationValueByCodeText(observations, Constants.AGE_OF_LAST_CHILD));
        putIfPresent(result, Constants.NUMBER_OF_LIVING_CHILDREN,
                findObservationValueByCodeText(observations, Constants.NUMBER_OF_LIVING_CHILDREN));
        putIfPresent(result, Constants.PREGNANCY_EPISODE_ID, pregnancyEpisodeId);
    }

    private void populatePregnancyOutcomeObservations(Map<String, String> result, List<Observation> observations,
            String pregnancyEpisodeId) {
        putIfPresent(result, Constants.MODE_OF_DELIVERY,
                findComponentValueOnObservation(observations, Constants.PREGNANCY_OUTCOME_DELIVERY,
                        Constants.MODE_OF_DELIVERY));
        putIfPresent(result, Constants.DATE_OF_DELIVERY,
                findObservationValueByCodeText(observations, Constants.DATE_OF_DELIVERY));
        putIfPresent(result, Constants.ANC_VISITS_OTHER_PROVIDERS,
                findComponentValueOnObservation(observations, Constants.ANC_SERVICES_BIRTH_PREPAREDNESS,
                        Constants.ANC_VISITS_OTHER_PROVIDERS));
        putIfPresent(result, Constants.ANY_COMPLICATIONS_DURING_DELIVERY,
                findComponentValueOnObservation(observations, Constants.PREGNANCY_OUTCOME_DELIVERY,
                        Constants.ANY_COMPLICATIONS_DURING_DELIVERY));
        putIfPresent(result, Constants.COMPLICATIONS_DURING_DELIVERY,
                findComponentValueOnObservation(observations, Constants.PREGNANCY_OUTCOME_DELIVERY,
                        Constants.COMPLICATIONS_DURING_DELIVERY));
        putIfPresent(result, Constants.LIVE_BIRTH_NUMBERS,
                findComponentValueOnObservation(observations, Constants.PREGNANCY_OUTCOME_DELIVERY,
                        Constants.LIVE_BIRTH_NUMBERS));
        putIfPresent(result, Constants.STILL_BIRTH_NUMBERS,
                findComponentValueOnObservation(observations, Constants.PREGNANCY_OUTCOME_DELIVERY,
                        Constants.STILL_BIRTH_NUMBERS));
        result.put(Constants.MATERNAL_DEATH,
                hasObservationWithCode(observations, Constants.PREGNANCY_OUTCOME_MATERNAL_DEATH)
                        ? Constants.YES : Constants.NO);
        result.put(Constants.ABORTION,
                hasObservationWithCode(observations, Constants.PREGNANCY_OUTCOME_ABORTION)
                        ? Constants.YES : Constants.NO);
        putIfPresent(result, Constants.TYPE_OF_ABORTION,
                findComponentValueOnObservation(observations, Constants.PREGNANCY_OUTCOME_ABORTION,
                        Constants.TYPE_OF_ABORTION));
        result.put(Constants.NEWBORN_DEATH_NUMBERS, String.valueOf(countNewbornDeaths(observations)));
        putIfPresent(result, Constants.PREGNANCY_EPISODE_ID, pregnancyEpisodeId);
    }

    private boolean hasObservationWithCode(List<Observation> observations, String observationCodeText) {
        for (Observation observation : observations) {
            if (observation.hasCode() && observationCodeText.equals(observation.getCode().getText())) {
                return true;
            }
        }
        return false;
    }

    private int countNewbornDeaths(List<Observation> observations) {
        int count = 0;
        for (Observation observation : observations) {
            if (!observation.hasCode()
                    || !Constants.PREGNANCY_OUTCOME_NEWBORN.equals(observation.getCode().getText())) {
                continue;
            }
            if (!isAffirmativeYes(findComponentValue(observation, Constants.IS_BABY_ALIVE))) {
                count++;
            }
        }
        return count;
    }

    private boolean isAffirmativeYes(String value) {
        return StringUtils.isNotBlank(value)
                && (Constants.YES.equalsIgnoreCase(value) || Constants.YES_CODE.equalsIgnoreCase(value));
    }

    private void populateAncObservations(Map<String, String> result, List<Observation> observations,
            String pregnancyEpisodeId) {
        putIfPresent(result, Constants.ANC_VISIT_NUMBER,
                findObservationValueByCodeText(observations, Constants.ANC_VISIT_NUMBER));
        putIfPresent(result, Constants.WEIGHT,
                findComponentValueOnObservation(observations, Constants.ANC_MEDICAL_HISTORY_PHYSICAL_EXAM,
                        Constants.WEIGHT));
        putIfPresent(result, Constants.BMI,
                findComponentValueOnObservation(observations, Constants.ANC_MEDICAL_HISTORY_PHYSICAL_EXAM,
                        Constants.BMI));
        putIfPresent(result, Constants.FUNDAL_HEIGHT,
                findComponentValueOnObservation(observations, Constants.ANC_MEDICAL_HISTORY_PHYSICAL_EXAM,
                        Constants.FUNDAL_HEIGHT));
        putIfPresent(result, Constants.HEMOGLOBIN,
                findComponentValueOnObservation(observations, Constants.ANC_POINT_OF_CARE_INVESTIGATIONS,
                        Constants.HEMOGLOBIN));
        putIfPresent(result, Constants.PREGNANT_WOMAN_EXISTING_ILLNESS,
                findObservationCodeableConceptListAsJson(observations, Constants.PREGNANT_WOMAN_EXISTING_ILLNESS));
        putIfPresent(result, Constants.HIGH_RISK_PREGNANT_WOMAN,
                findObservationValueByCodeText(observations, Constants.HIGH_RISK_PREGNANT_WOMAN));
        putIfPresent(result, Constants.GAPS_IN_ANC,
                findObservationValueByCodeText(observations, Constants.GAPS_IN_ANC));
        putIfPresent(result, Constants.PREGNANCY_EPISODE_ID, pregnancyEpisodeId);
        populateAncVitalsIntoObservationMap(result, observations);
    }

    /**
     * Surfaces ANC's blood pressure/blood sugar readings under the same {@code bp}/{@code bg}/
     * {@code bgType} keys the NCD vitals path ({@link #buildVitalsMapFromObservations}) already
     * emits, so downstream consumers don't need service-type-specific parsing.
     */
    private void populateAncVitalsIntoObservationMap(Map<String, String> result, List<Observation> observations) {
        putIfPresent(result, Constants.BP, formatAncBloodPressure(observations));
        populateAncBloodGlucose(result, observations);
    }

    private String formatAncBloodPressure(List<Observation> observations) {
        String systolic = findComponentValueOnObservation(observations, Constants.ANC_MEDICAL_HISTORY_PHYSICAL_EXAM,
                Constants.SYSTOLIC);
        if (StringUtils.isBlank(systolic)) {
            return null;
        }
        String diastolic = findComponentValueOnObservation(observations, Constants.ANC_MEDICAL_HISTORY_PHYSICAL_EXAM,
                Constants.DIASTOLIC);
        return StringUtils.isNotBlank(diastolic) ? systolic + Constants.FORWARD_SLASH + diastolic : systolic;
    }

    /**
     * ANC's point-of-care form only ever populates one of {@code bloodSugarFasting}/
     * {@code bloodSugarRandom}/{@code bloodSugar} per visit, so the first non-blank of the three
     * (fasting, then random, then the untyped generic reading) determines both {@code bg} and,
     * where applicable, {@code bgType}.
     */
    private void populateAncBloodGlucose(Map<String, String> result, List<Observation> observations) {
        String fasting = findComponentValueOnObservation(observations, Constants.ANC_POINT_OF_CARE_INVESTIGATIONS,
                Constants.BLOOD_SUGAR_FASTING);
        if (StringUtils.isNotBlank(fasting)) {
            result.put(Constants.BG, fasting);
            result.put(Constants.BG_TYPE, ANC_BLOOD_GLUCOSE_TYPE_FASTING);
            return;
        }
        String random = findComponentValueOnObservation(observations, Constants.ANC_POINT_OF_CARE_INVESTIGATIONS,
                Constants.BLOOD_SUGAR_RANDOM);
        if (StringUtils.isNotBlank(random)) {
            result.put(Constants.BG, random);
            result.put(Constants.BG_TYPE, ANC_BLOOD_GLUCOSE_TYPE_RANDOM);
            return;
        }
        putIfPresent(result, Constants.BG,
                findComponentValueOnObservation(observations, Constants.ANC_POINT_OF_CARE_INVESTIGATIONS,
                        Constants.BLOOD_SUGAR));
    }

    private void populatePncMotherObservations(Map<String, String> result, List<Observation> observations,
            String pregnancyEpisodeId) {
        putIfPresent(result, Constants.PNC_VISIT_NUMBER,
                findObservationValueByCodeText(observations, Constants.PNC_VISIT_NUMBER));
        putIfPresent(result, Constants.PARITY, findObservationValueByCodeText(observations, Constants.PARITY));
        putIfPresent(result, Constants.NUMBER_OF_LIVING_CHILDREN,
                findObservationValueByCodeText(observations, Constants.NUMBER_OF_LIVING_CHILDREN));
        putIfPresent(result, Constants.HEMOGLOBIN,
                findComponentValueAcrossObservations(observations, Constants.HEMOGLOBIN));
        putIfPresent(result, Constants.PNC_COMPONENT_PNC_ILLNESS,
                findComponentValueOnObservation(observations, Constants.PNC, Constants.PNC_COMPONENT_PNC_ILLNESS));
        putIfPresent(result, Constants.HIGH_RISK_MOTHER,
                findComponentValueOnObservation(observations, Constants.PNC, Constants.PNC_COMPONENT_MOTHER_RISKS));
        putIfPresent(result, Constants.GAPS_IN_PNC,
                findComponentValueOnObservation(observations, Constants.PNC, Constants.PNC_COMPONENT_PNC_GAPS));
        putIfPresent(result, Constants.PREGNANCY_EPISODE_ID, pregnancyEpisodeId);
    }

    private void populateChildhoodVisitObservations(Map<String, String> result, List<Observation> observations,
            String pregnancyEpisodeId) {
        putIfPresent(result, Constants.CHILD_VISIT_NO,
                findComponentValueOnObservation(observations, Constants.CHILDHOOD, Constants.VISIT_NO));
        putIfPresent(result, Constants.CHILD_CONGENITAL_DEFECT,
                findComponentValueOnObservation(observations, Constants.CHILDHOOD, Constants.CONGENITAL_DEFECT));
        putIfPresent(result, Constants.PREGNANCY_EPISODE_ID, pregnancyEpisodeId);
    }

    private void populateFamilyPlanningObservations(Map<String, String> result, List<Observation> observations) {
        putIfPresent(result, Constants.FAMILY_PLANNING_METHODS, resolveFamilyPlanningMethods(observations));
        putIfPresent(result, Constants.DESIRE_FOR_CHILDREN_IN_FUTURE,
                findComponentValueOnObservation(observations, Constants.FAMILY_PLANNING,
                        Constants.DESIRE_FOR_CHILDREN_IN_FUTURE));
        putIfPresent(result, Constants.NUMBER_OF_LIVING_CHILDREN,
                findComponentValueOnObservation(observations, Constants.FAMILY_PLANNING,
                        Constants.NUMBER_OF_LIVING_CHILDREN));
    }

    /**
     * History only needs the free-text Other Services note. Yes/no screening keys stay on FHIR
     * but are omitted from the response.
     */
    private void populateOtherServicesObservations(Map<String, String> result, List<Observation> observations) {
        for (Observation observation : observations) {
            if (isMappableOtherServicesObservation(observation)) {
                putIfPresent(result, Constants.OTHER_SERVICES_OTHERS_DESCRIPTION,
                        findComponentValue(observation, Constants.OTHER_SERVICES_OTHERS_DESCRIPTION));
            }
        }
    }

    private boolean isMappableOtherServicesObservation(Observation observation) {
        return isOtherServicesObservation(observation)
                && observation.hasComponent()
                && !Observation.ObservationStatus.CANCELLED.equals(observation.getStatus());
    }

    private boolean isOtherServicesObservation(Observation observation) {
        if (observation.hasCode() && Constants.OTHER_SERVICES.equals(observation.getCode().getText())) {
            return true;
        }
        return hasObservationTypeIdentifier(observation, Constants.OTHER_SERVICES);
    }

    /**
     * FP methods are stored on a separate Observation ({@code identifier/code = familyPlanningMethods})
     * with one component per selected method. Legacy data may still attach a single method component
     * to the main {@code FAMILY_PLANNING} observation.
     */
    private String resolveFamilyPlanningMethods(List<Observation> observations) {
        List<String> methods = new ArrayList<>();
        for (Observation observation : observations) {
            if (!isFamilyPlanningMethodsObservation(observation)) {
                continue;
            }
            collectComponentValues(observation, Constants.FAMILY_PLANNING_METHODS, methods);
        }
        if (methods.isEmpty()) {
            return findComponentValueOnObservation(observations, Constants.FAMILY_PLANNING,
                    Constants.FAMILY_PLANNING_METHODS);
        }
        return String.join(Constants.COMMA, methods);
    }

    private boolean isFamilyPlanningMethodsObservation(Observation observation) {
        if (observation.hasCode()
                && Constants.FAMILY_PLANNING_METHODS.equals(observation.getCode().getText())) {
            return true;
        }
        for (Identifier identifier : observation.getIdentifier()) {
            if (FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(identifier.getSystem())
                    && Constants.FAMILY_PLANNING_METHODS.equals(identifier.getValue())) {
                return true;
            }
        }
        return false;
    }

    private void collectComponentValues(Observation observation, String componentCode, List<String> target) {
        if (observation == null || !observation.hasComponent()) {
            return;
        }
        for (Observation.ObservationComponentComponent component : observation.getComponent()) {
            if (component.hasCode() && componentCode.equals(component.getCode().getText())) {
                String value = extractComponentValue(component);
                if (StringUtils.isNotBlank(value)) {
                    target.add(value);
                }
            }
        }
    }

    private String findObservationValueByCodeText(List<Observation> observations, String codeText) {
        for (Observation observation : observations) {
            if (!observation.hasCode() || !codeText.equals(observation.getCode().getText())) {
                continue;
            }
            Integer integerValue = getIntegerFromObservation(observation);
            if (integerValue != null) {
                return String.valueOf(integerValue);
            }
            String quantityValue = formatQuantityObservationValue(observation);
            if (StringUtils.isNotBlank(quantityValue)) {
                return quantityValue;
            }
            if (observation.hasValueStringType()) {
                return observation.getValueStringType().getValue();
            }
            if (observation.hasValueCodeableConcept()) {
                return formatCodeableConceptValue(observation.getValueCodeableConcept());
            }
            if (observation.hasValueDateTimeType()) {
                return observation.getValueDateTimeType().getValueAsString();
            }
        }
        return null;
    }

    /**
     * Same JSON-array-of-codes serialization used for PregnancyInfo (see
     * {@link #setPregnancyInfoStringFromObservation}, via the shared {@link #codingsToJson} /
     * {@link #codingsToDisplayOrCode} helpers), e.g. {@code ["heartDisease","tuberculosis"]},
     * so assessment-history observations stay consistent with the fetch-synced-data pregnancyInfos shape.
     */
    private String findObservationCodeableConceptListAsJson(List<Observation> observations, String codeText) {
        for (Observation observation : observations) {
            List<String> codes = matchesCodeableConceptObservation(observation, codeText)
                    ? codingsToDisplayOrCode(observation.getValueCodeableConcept().getCoding())
                    : List.of();
            if (!codes.isEmpty()) {
                return codingsToJson(observation.getValueCodeableConcept().getCoding());
            }
        }
        return null;
    }

    private boolean matchesCodeableConceptObservation(Observation observation, String codeText) {
        return observation.hasCode() && codeText.equals(observation.getCode().getText())
                && observation.hasValueCodeableConcept() && observation.getValueCodeableConcept().hasCoding();
    }

    private String findComponentValueOnObservation(List<Observation> observations, String observationCodeText,
            String componentCode) {
        for (Observation observation : observations) {
            if (!observation.hasCode() || !observationCodeText.equals(observation.getCode().getText())) {
                continue;
            }
            String value = findComponentValue(observation, componentCode);
            if (StringUtils.isNotBlank(value)) {
                return value;
            }
        }
        return null;
    }

    private String findComponentValueAcrossObservations(List<Observation> observations, String componentCode) {
        for (Observation observation : observations) {
            String value = findComponentValue(observation, componentCode);
            if (StringUtils.isNotBlank(value)) {
                return value;
            }
        }
        return null;
    }

    private String findComponentValue(Observation observation, String componentCode) {
        if (observation == null || !observation.hasComponent()) {
            return null;
        }
        for (Observation.ObservationComponentComponent component : observation.getComponent()) {
            if (component.hasCode() && componentCode.equals(component.getCode().getText())) {
                return extractComponentValue(component);
            }
        }
        return null;
    }

    private String extractComponentValue(Observation.ObservationComponentComponent component) {
        if (component == null || !component.hasValue()) {
            return null;
        }
        if (component.hasValueQuantity() && component.getValueQuantity().getValue() != null) {
            return formatNumericValue(component.getValueQuantity().getValue().doubleValue());
        }
        if (component.hasValueIntegerType()) {
            return String.valueOf(component.getValueIntegerType().getValue());
        }
        if (component.hasValueStringType()) {
            return component.getValueStringType().getValue();
        }
        if (component.hasValueCodeableConcept()) {
            return formatCodeableConceptValue(component.getValueCodeableConcept());
        }
        return null;
    }

    private String formatCodeableConceptValue(CodeableConcept codeableConcept) {
        if (codeableConcept == null) {
            return null;
        }
        if (codeableConcept.hasText()) {
            return codeableConcept.getText();
        }
        if (codeableConcept.hasCoding()) {
            return codeableConcept.getCoding().stream()
                    .map(coding -> StringUtils.isNotBlank(coding.getDisplay()) ? coding.getDisplay() : coding.getCode())
                    .filter(StringUtils::isNotBlank)
                    .collect(Collectors.joining(Constants.COMMA));
        }
        return null;
    }

    private String buildMemberAssessmentHistoryUrl(RequestDTO request) {
        return finalizeMemberAssessmentHistoryUrl(buildMemberAssessmentHistoryBaseUrl(request), request);
    }

    private String buildMemberAssessmentHistoryBaseUrl(RequestDTO request) {
        if (StringUtils.isNotBlank(request.getMemberId())) {
            return String.format(Constants.ENCOUNTER_BY_MEMBER_PARTICIPANT_QUERY,
                    request.getMemberId(), request.getLimit(), request.getSkip());
        }
        List<String> memberIds = normalizeMemberIds(request.getMemberIds());
        if (!memberIds.isEmpty()) {
            return buildMembersParticipantBaseUrl(
                    buildRelatedPersonParticipantRefs(memberIds), request.getSkip(), request.getLimit());
        }
        if (Objects.nonNull(request.getVillageIds()) && !request.getVillageIds().isEmpty()) {
            String villageIdentifiers = request.getVillageIds().stream()
                    .map(v -> StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL,
                            Constants.VERTICAL_BAR, String.valueOf(v)))
                    .collect(Collectors.joining(Constants.COMMA));
            return String.format(Constants.ENCOUNTER_BY_VILLAGE_QUERY,
                    villageIdentifiers, request.getLimit(), request.getSkip());
        }
        return null;
    }

    private String buildMembersParticipantBaseUrl(String participantRefs, int skip, int limit) {
        return String.format(Constants.ENCOUNTER_BY_MEMBERS_PARTICIPANT_QUERY,
                participantRefs, resolveAssessmentHistoryPageLimit(limit), skip);
    }

    private String finalizeMemberAssessmentHistoryUrl(String url, RequestDTO request) {
        if (StringUtils.isNotBlank(request.getPractitionerId())) {
            if (Objects.nonNull(url)) {
                url = appendPractitionerParticipantFilter(url, request.getPractitionerId());
            } else {
                url = String.format(Constants.ENCOUNTER_BY_PRACTITIONER_PARTICIPANT_QUERY,
                        request.getPractitionerId().trim(), request.getLimit(), request.getSkip());
            }
        }
        if (Objects.isNull(url)) {
            return null;
        }
        url = appendSyncTimeFilters(url, request.getLastSyncTime(), request.getCurrentSyncTime());
        return StringUtil.concatString(url, Constants.ASSESSMENT_HISTORY_ENCOUNTER_INCLUDES);
    }

    private String appendPractitionerParticipantFilter(String url, String practitionerId) {
        return StringUtil.concatString(url, Constants.AND,
                String.format(Constants.ENCOUNTER_PARTICIPANT_PRACTITIONER_PARAM, practitionerId.trim()));
    }

    @Override
    public List<PregnancyInfo> getPregnancyInfoByMember(RequestDTO request) {
        if (StringUtils.isBlank(request.getMemberId())) {
            return List.of();
        }
        Map<String, List<PregnancyInfo>> byMember =
                getPregnancyInfoFromPatientVitals(List.of(request.getMemberId()));
        List<PregnancyInfo> pregnancyInfos = new ArrayList<>(
                byMember.getOrDefault(request.getMemberId(), List.of()));
        pregnancyInfos.forEach(info -> info.setHouseholdMemberId(request.getMemberId()));
        return pregnancyInfos;
    }

    private String appendSyncTimeFilters(String url, Date lastSyncTime, Date currentSyncTime) {
        if (Objects.nonNull(lastSyncTime)) {
            url = StringUtil.concatString(url, Constants.AND,
                    String.format(Constants.LAST_SYNC_QUERY_PARAMS, lastSyncTime.toInstant().toString()));
        }
        if (Objects.nonNull(currentSyncTime)) {
            url = StringUtil.concatString(url, Constants.AND,
                    String.format(Constants.CURRENT_SYNC_QUERY_PARAMS, currentSyncTime.toInstant().toString()));
        }
        return url;
    }

    /**
     * Splits the Encounter-search response bundle into its constituent resource types. The query
     * (see {@link Constants#ASSESSMENT_HISTORY_ENCOUNTER_INCLUDES}) revincludes Observations and
     * includes each Encounter's service-provider Organization in the same bundle, so both are
     * grouped here too — {@code encounterIdToObservations} and {@code organizationById} replace what
     * used to be separate follow-up FHIR calls in {@link #enrichAssessmentHistoryObservations} and
     * {@link #enrichAssessmentHistoryFacilities}.
     */
    private void classifyBundleEntries(Bundle bundle, List<Encounter> encounters,
                                        Map<String, List<ServiceRequest>> encounterIdToServiceRequests,
                                        Map<String, List<Observation>> encounterIdToObservations,
                                        Map<String, Organization> organizationById) {
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            Resource resource = entry.getResource();
            if (resource instanceof Encounter encounter) {
                encounters.add(encounter);
            } else if (resource instanceof ServiceRequest serviceRequest && serviceRequest.hasEncounter()) {
                String encId = fhirUtils.getIdFromReference(serviceRequest.getEncounter().getReference());
                encounterIdToServiceRequests.computeIfAbsent(encId, k -> new ArrayList<>()).add(serviceRequest);
            } else if (resource instanceof Observation observation && observation.hasEncounter()
                    && observation.getEncounter().hasReference()) {
                String encId = fhirUtils.getIdFromReference(observation.getEncounter().getReference());
                if (StringUtils.isNotBlank(encId)) {
                    encounterIdToObservations.computeIfAbsent(encId, k -> new ArrayList<>()).add(observation);
                }
            } else if (resource instanceof Organization organization) {
                organizationById.put(organization.getIdElement().getIdPart(), organization);
            }
        }
    }

    private List<AssessmentHistoryItemDTO> buildAssessmentHistoryItems(
            List<Encounter> encounters, Map<String, List<ServiceRequest>> encounterIdToServiceRequests,
            Map<String, String> pregnancyEpisodeIdByEncounterId, Map<String, String> patientReferenceByEncounterId,
            Map<String, String> facilityIdByEncounterId, Map<String, String> ncdPatientStatusByEncounterId) {
        List<AssessmentHistoryItemDTO> history = new ArrayList<>();
        // Keyed by (memberId, serviceProvided), NOT memberId alone: encounters arrive sorted -date,
        // so the first encounter seen per key is that key's most recent. Keying by memberId alone
        // meant a member's first-seen encounter of ANY type (e.g. an ANC visit) consumed the "latest"
        // flag for every OTHER assessment type of theirs (e.g. medicalreviewvisit) that sorted after
        // it, leaving those types with zero or, once a later encounter of that type got its own
        // (still wrong) memberId-only check, duplicate latestVisit=true - confirmed against real data:
        // 515/983 member+serviceProvided groups with 2+ encounters had duplicate latestVisit=true,
        // 156 had none. Still scoped to a single page (this method runs once per fhir-mapper page); //NOSONAR
        // a member+serviceProvided pair whose encounters straddle a page boundary can still get
        // latestVisit=true on more than one page - fixing that requires computing this after all
        // pages are merged (e.g. in spice-service), which is a larger change than this page-local fix.
        Set<String> seenMemberServiceKeys = new HashSet<>();
        for (Encounter encounter : encounters) {
            String encounterId = encounter.getIdPart();
            String memberId = extractRelatedPersonId(encounter);
            List<ServiceRequest> serviceRequests = encounterIdToServiceRequests.getOrDefault(encounterId, List.of());
            AssessmentHistoryItemDTO item = createAssessmentHistoryItem(encounter, encounterId, memberId);
            collectAssessmentHistoryLookups(encounter, encounterId, item.getServiceProvided(),
                    pregnancyEpisodeIdByEncounterId, patientReferenceByEncounterId, facilityIdByEncounterId,
                    ncdPatientStatusByEncounterId);
            item.setCustomStatus(extractAssessmentCustomStatus(encounter));
            applyReferralAndFollowUp(item, serviceRequests);
            String memberServiceKey = memberId + Constants.VERTICAL_BAR + item.getServiceProvided();
            boolean isLatest = Objects.nonNull(memberId) && seenMemberServiceKeys.add(memberServiceKey);
            item.setLatestVisit(isLatest);
            history.add(item);
        }
        return history;
    }

    private AssessmentHistoryItemDTO createAssessmentHistoryItem(Encounter encounter, String encounterId,
            String memberId) {
        AssessmentHistoryItemDTO item = new AssessmentHistoryItemDTO();
        item.setHouseholdMemberId(memberId);
        item.setPractitionerId(extractPractitionerId(encounter));
        item.setVisitDate(encounter.hasPeriod() && encounter.getPeriod().hasStart()
                ? encounter.getPeriod().getStart() : null);
        item.setServiceProvided(extractEncounterType(encounter));
        item.setEncounterId(encounterId);
        item.setShasthyaShebikaId(extractShasthyaShebikaId(encounter));
        return item;
    }

    /**
     * Reads the SS (Shasthya Shebika) tagged on the Encounter at creation (UHIS-2556).
     */
    private String extractShasthyaShebikaId(Encounter encounter) {
        return encounter.getIdentifier().stream()
                .filter(id -> FhirIdentifierConstants.ASSESSMENT_SHASTHYA_SHEBIKA_ID_SYSTEM_URL.equals(id.getSystem()))
                .map(Identifier::getValue)
                .findFirst()
                .orElse(null);
    }

    private void collectAssessmentHistoryLookups(Encounter encounter, String encounterId, String serviceProvided,
            Map<String, String> pregnancyEpisodeIdByEncounterId, Map<String, String> patientReferenceByEncounterId,
            Map<String, String> facilityIdByEncounterId, Map<String, String> ncdPatientStatusByEncounterId) {
        String pregnancyEpisodeId = extractEpisodeId(encounter);
        if (StringUtils.isNotBlank(pregnancyEpisodeId)) {
            pregnancyEpisodeIdByEncounterId.put(encounterId, pregnancyEpisodeId);
        }
        String patientId = extractPatientId(encounter);
        if (StringUtils.isNotBlank(patientId)) {
            patientReferenceByEncounterId.put(encounterId, patientId);
        }
        if (StringUtils.isNotBlank(serviceProvided) && FACILITY_NAME_ENRICHMENT_TYPES.contains(serviceProvided)) {
            String facilityId = extractFacilityId(encounter);
            if (StringUtils.isNotBlank(facilityId)) {
                facilityIdByEncounterId.put(encounterId, facilityId);
            }
        }
        if (Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE.equals(serviceProvided)) {
            extractNcdPatientStatus(encounter)
                    .ifPresent(patientStatus -> ncdPatientStatusByEncounterId.put(encounterId, patientStatus));
        }
    }

    /**
     * Reads the patientStatus (CONTROLLED/UNCONTROLLED) extension stamped on the ncdmedicalreview
     * Encounter (see {@code NcdMedicalReviewServiceImpl#applyStringExtension}).
     */
    private Optional<String> extractNcdPatientStatus(Encounter encounter) {
        return extractEncounterStringExtension(encounter, FhirIdentifierConstants.NCD_PATIENT_STATUS_EXTENSION_URL);
    }

    /**
     * Reads the symptomsLog.compliance extension stamped on the ncdmedicalreview Encounter.
     */
    private Optional<String> extractNcdCompliance(Encounter encounter) {
        return extractEncounterStringExtension(encounter, FhirIdentifierConstants.NCD_COMPLIANCE_EXTENSION_URL);
    }

    /**
     * Reads the symptomsLog.hasSymptoms extension (stored as "true"/"false") stamped on the
     * ncdmedicalreview Encounter.
     */
    private Optional<String> extractNcdHasSymptoms(Encounter encounter) {
        return extractEncounterStringExtension(encounter, FhirIdentifierConstants.NCD_HAS_SYMPTOMS_EXTENSION_URL);
    }

    private Optional<String> extractEncounterStringExtension(Encounter encounter, String extensionUrl) {
        if (!encounter.hasExtension()) {
            return Optional.empty();
        }
        return encounter.getExtension().stream()
                .filter(ext -> extensionUrl.equals(ext.getUrl()))
                .filter(ext -> ext.getValue() instanceof StringType)
                .map(ext -> ((StringType) ext.getValue()).getValue())
                .filter(StringUtils::isNotBlank)
                .findFirst();
    }

    private String extractFacilityId(Encounter encounter) {
        if (!encounter.hasServiceProvider() || !encounter.getServiceProvider().hasReference()) {
            return null;
        }
        return fhirUtils.getIdFromReference(encounter.getServiceProvider().getReference());
    }

    private String extractRelatedPersonId(Encounter encounter) {
        if (!encounter.hasParticipant()) {
            return null;
        }
        return encounter.getParticipant().stream()
                .filter(p -> Objects.nonNull(p.getIndividual()) && Objects.nonNull(p.getIndividual().getReference())
                        && p.getIndividual().getReference().contains(String.valueOf(ResourceType.RelatedPerson)))
                .map(p -> fhirUtils.getIdFromReference(p.getIndividual().getReference()))
                .findFirst()
                .orElse(null);
    }

    private String extractPractitionerId(Encounter encounter) {
        if (!encounter.hasParticipant()) {
            return null;
        }
        return encounter.getParticipant().stream()
                .filter(p -> Objects.nonNull(p.getIndividual()) && Objects.nonNull(p.getIndividual().getReference())
                        && p.getIndividual().getReference().contains(String.valueOf(ResourceType.Practitioner)))
                .map(p -> fhirUtils.getIdFromReference(p.getIndividual().getReference()))
                .findFirst()
                .orElse(null);
    }

    private String extractPatientId(Encounter encounter) {
        if (!encounter.hasSubject() || !encounter.getSubject().hasReference()) {
            return null;
        }
        return fhirUtils.getIdFromReference(encounter.getSubject().getReference());
    }

    private String extractEncounterType(Encounter encounter) {
        return encounter.getIdentifier().stream()
                .filter(id -> FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL.equals(id.getSystem()))
                .map(Identifier::getValue)
                .findFirst()
                .orElse(null);
    }

    private List<String> extractAssessmentCustomStatus(Encounter encounter) {
        if (!encounter.hasExtension()) {
            return List.of();
        }
        return encounter.getExtension().stream()
                .filter(ext -> FhirIdentifierConstants.ASSESSMENT_CUSTOM_STATUS_EXTENSION_URL.equals(ext.getUrl()))
                .filter(ext -> ext.getValue() instanceof StringType)
                .map(ext -> ((StringType) ext.getValue()).getValue())
                .filter(StringUtils::isNotBlank)
                .toList();
    }

    private void applyReferralAndFollowUp(AssessmentHistoryItemDTO item, List<ServiceRequest> serviceRequests) {
        for (ServiceRequest sr : serviceRequests) {
            if (sr.hasStatus() && ServiceRequest.ServiceRequestStatus.ACTIVE.equals(sr.getStatus())) {
                item.setReferralStatus(Constants.REFERRED);
                item.setReferralReason(sr.hasPatientInstruction() ? sr.getPatientInstruction() : null);
            }
            if (sr.hasOccurrence() && Objects.nonNull(sr.getOccurrenceDateTimeType())
                    && Objects.nonNull(sr.getOccurrenceDateTimeType().getValue())) {
                item.setNextFollowUpDate(sr.getOccurrenceDateTimeType().getValue());
            }
            sr.getIdentifier().stream()
                    .filter(id -> FhirIdentifierConstants.REFERRAL_FACILITY_TYPE_SYSTEM_URL.equals(id.getSystem()))
                    .map(Identifier::getValue)
                    .findFirst()
                    .ifPresent(item::setReferralFacilityType);
        }
    }

    /**
     * {@inheritDoc}
     * <p>
     * Eligibility for SCREENED / REFERRED / tele-support is decided after FHIR fetch. RelatedPersons
     * are scanned in pages, filtered, then {@code skip}/{@code limit} are applied on the eligible
     * set. The scan stops once {@code skip + limit + 1} eligible members are found, so
     * {@code totalCount} is a lookahead, not the full list size: {@code skip + rows returned}, plus
     * one when another page exists. Mobile pages while loaded &lt; totalCount, so this keeps paging
     * working without the cost of counting everything. A date sort orders only the rows scanned.
     * </p>
     */
    @Override
    public ResponseListDTO<FollowUpListDTO> getFollowUpListByUnionIds(PatientRequestDTO patientRequestDTO) {
        FollowUpType followUpTypeEnum = FollowUpType.from(patientRequestDTO.getFollowUpType());
        boolean isTeleSupportFollowUp = followUpTypeEnum != null && followUpTypeEnum.isTeleSupport();
        validateFollowUpListRequest(patientRequestDTO, isTeleSupportFollowUp);

        int limit = patientRequestDTO.getLimit() > Constants.ZERO ? patientRequestDTO.getLimit() : 15;
        int skip = Math.max(patientRequestDTO.getSkip(), Constants.ZERO);
        boolean sortRequested = isFollowUpSortRequested(patientRequestDTO.getPatientSort());

        FOLLOW_UP_QUERY_METRICS.set(new FollowUpQueryMetrics());
        long totalStartMs = System.currentTimeMillis();
        try {
            boolean useOptimized = shouldUseOptimizedFollowUpQuery(patientRequestDTO);
            Map<String, FollowUpListDTO> eligibleByMemberId = collectEligibleFollowUps(
                    patientRequestDTO, isTeleSupportFollowUp, limit, skip, useOptimized);
            if (useOptimized && followUpCompareOptimizedQuery) {
                compareOptimizedFollowUpResults(patientRequestDTO, isTeleSupportFollowUp, limit, skip,
                        eligibleByMemberId);
            }
            List<FollowUpListDTO> allEligible = new ArrayList<>(eligibleByMemberId.values());
            if (sortRequested) {
                allEligible.sort(buildFollowUpComparator(patientRequestDTO.getPatientSort(), followUpTypeEnum));
            }
            int fromIndex = Math.min(skip, allEligible.size());
            int toIndex = Math.min(skip + limit, allEligible.size());
            List<FollowUpListDTO> followUpList = new ArrayList<>(allEligible.subList(fromIndex, toIndex));

            FollowUpQueryMetrics metrics = FOLLOW_UP_QUERY_METRICS.get();
            logFollowUpQueryMetrics(patientRequestDTO, limit, skip, metrics, eligibleByMemberId.size(),
                    followUpList.size(), System.currentTimeMillis() - totalStartMs);
            boolean hasMore = allEligible.size() > skip + limit;
            long totalCount = (long) skip + followUpList.size() + (hasMore ? Constants.ONE : Constants.ZERO);
            return new ResponseListDTO<>(followUpList, totalCount);
        } finally {
            FOLLOW_UP_QUERY_METRICS.remove();
        }
    }

    private boolean shouldUseOptimizedFollowUpQuery(PatientRequestDTO patientRequestDTO) {
        if (!followUpOptimizedQueryEnabled || StringUtils.isNotBlank(patientRequestDTO.getSearchText())) {
            return false;
        }
        FollowUpType type = FollowUpType.from(patientRequestDTO.getFollowUpType());
        return type != null && (type.isServiceRequestBased() || type.isTeleSupport());
    }

    private void compareOptimizedFollowUpResults(PatientRequestDTO patientRequestDTO,
            boolean isTeleSupportFollowUp, int limit, int skip,
            Map<String, FollowUpListDTO> optimizedEligible) {
        Map<String, FollowUpListDTO> legacyEligible = collectEligibleFollowUps(
                patientRequestDTO, isTeleSupportFollowUp, limit, skip, false);
        Set<String> optimizedIds = new HashSet<>(optimizedEligible.keySet());
        Set<String> legacyIds = new HashSet<>(legacyEligible.keySet());
        Set<String> onlyOptimized = new HashSet<>(optimizedIds);
        onlyOptimized.removeAll(legacyIds);
        Set<String> onlyLegacy = new HashSet<>(legacyIds);
        onlyLegacy.removeAll(optimizedIds);
        Logger.logInfo(StringUtil.concatString(
                "[getFollowUpListByUnionIds] OLD vs NEW compare followUpType=",
                patientRequestDTO.getFollowUpType(),
                " optimizedCount=", String.valueOf(optimizedIds.size()),
                " legacyCount=", String.valueOf(legacyIds.size()),
                " onlyOptimizedCount=", String.valueOf(onlyOptimized.size()),
                " onlyLegacyCount=", String.valueOf(onlyLegacy.size())));
    }

    private void logFollowUpQueryMetrics(PatientRequestDTO patientRequestDTO, int limit, int skip,
            FollowUpQueryMetrics metrics, int eligibleCount, int pageResultCount, long totalMs) {
        int unionCount = Objects.nonNull(patientRequestDTO.getUnionId())
                ? patientRequestDTO.getUnionId().size() : Constants.ZERO;
        int siteCount = StringUtils.isBlank(patientRequestDTO.getSiteId()) ? Constants.ZERO
                : (int) Arrays.stream(patientRequestDTO.getSiteId().split(Constants.COMMA))
                        .map(String::trim)
                        .filter(StringUtils::isNotBlank)
                        .count();
        Logger.logInfo(StringUtil.concatString(
                "[getFollowUpListByUnionIds] metrics followUpType=",
                patientRequestDTO.getFollowUpType(),
                " primaryResource=", StringUtils.defaultString(metrics.primaryResource),
                " unionCount=", String.valueOf(unionCount),
                " siteCount=", String.valueOf(siteCount),
                " skip=", String.valueOf(skip),
                " limit=", String.valueOf(limit),
                " pages=", String.valueOf(metrics.pageCount),
                " fhirCallCount=", String.valueOf(metrics.fhirCallCount.get()),
                " fhirExecutionMs=", String.valueOf(metrics.fhirExecutionMs.get()),
                " candidateCount=", String.valueOf(metrics.candidateCount),
                " eligibleCount=", String.valueOf(eligibleCount),
                " pageResultCount=", String.valueOf(pageResultCount),
                " totalExecutionMs=", String.valueOf(totalMs)));
    }

    /**
     * Issues one follow-up FHIR GET, scoped to the caller's district (UHIS-1885). Unscoped
     * {@code getBatchRequest()} would hit HAPI's {@code _ALL} cross-partition tenant under
     * partition mode. This is a per-user nurse/facility dashboard (site- or union-scoped), not a
     * system-wide search, so ambient district scoping is the same contract as
     * {@link #getPatientListByUrl}.
     */
    private Bundle followUpFhirGet(String url) {
        FollowUpQueryMetrics metrics = FOLLOW_UP_QUERY_METRICS.get();
        long startMs = System.currentTimeMillis();
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(url);
        if (Objects.nonNull(metrics)) {
            metrics.fhirCallCount.incrementAndGet();
            metrics.fhirExecutionMs.addAndGet(System.currentTimeMillis() - startMs);
        }
        return bundle;
    }

    /**
     * Paged counterpart of {@link #followUpFhirGet(String)}, for the follow-up batch searches whose
     * bounded {@code _count} means one response no longer carries the whole result set. The elapsed
     * time covers the entire page walk; {@code fhirCallCount} counts the logical query rather than
     * each page, since paging happens inside {@link RestApiUtil}. Every page stays on the caller's
     * district — {@link RestApiUtil#getAllPages(String)} would silently widen to {@code _ALL}.
     */
    private Bundle followUpFhirGetAllPages(String url) {
        FollowUpQueryMetrics metrics = FOLLOW_UP_QUERY_METRICS.get();
        long startMs = System.currentTimeMillis();
        Bundle bundle = restApiUtil.getAllPagesForCurrentUser(url);
        if (Objects.nonNull(metrics)) {
            metrics.fhirCallCount.incrementAndGet();
            metrics.fhirExecutionMs.addAndGet(System.currentTimeMillis() - startMs);
        }
        return bundle;
    }

    private Bundle followUpFhirNext(Bundle current) {
        FollowUpQueryMetrics metrics = FOLLOW_UP_QUERY_METRICS.get();
        long startMs = System.currentTimeMillis();
        Bundle bundle = restApiUtil.getNextPage(current);
        if (Objects.nonNull(metrics) && Objects.nonNull(bundle)) {
            metrics.fhirCallCount.incrementAndGet();
            metrics.fhirExecutionMs.addAndGet(System.currentTimeMillis() - startMs);
        }
        return bundle;
    }

    /**
     * Splits {@code items} into chunks of {@code app.follow-up.enrichment-chunk-size} and runs
     * {@code fetch} once per chunk on the follow-up executor. Results come back in chunk order.
     * <p>
     * Concurrency is capped per request: a {@link Semaphore} of
     * {@code app.follow-up.enrichment-parallelism} permits, created for this call, keeps at most
     * that many chunks of this request in flight. Other requests have their own permits, so one
     * request with many chunks never queues another. Submission stops early once a chunk fails.
     * <p>
     * {@code fetch} must only call FHIR and parse the response. It must not touch the follow-up DTOs
     * or the shared member map: callers apply the results on the request thread, in order.
     * {@link UserContextAsync} copies the user context and internal assertion to the worker, so the
     * district partition and auth headers are the same as on the request thread. The caller's
     * {@link FollowUpQueryMetrics} instance is bound on the worker so the follow-up FHIR wrappers
     * still count every call. If any chunk fails, the original exception is rethrown and no partial
     * result is returned.
     */
    private <E, T> List<T> fetchChunksInParallel(List<E> items, Function<List<E>, T> fetch) {
        List<List<E>> chunks = partitionFollowUpChunks(items);
        if (Objects.isNull(followUpEnrichmentExecutor) || chunks.size() <= 1) {
            List<T> results = new ArrayList<>(chunks.size());
            chunks.forEach(chunk -> results.add(fetch.apply(chunk)));
            return results;
        }
        FollowUpQueryMetrics metrics = FOLLOW_UP_QUERY_METRICS.get();
        Semaphore permits = new Semaphore(followUpEnrichmentParallelism);
        List<CompletableFuture<T>> futures = new ArrayList<>(chunks.size());
        for (List<E> chunk : chunks) {
            try {
                permits.acquire();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                futures.forEach(future -> future.cancel(true));
                throw new IllegalStateException("Interrupted while fetching follow-up enrichment chunks", e);
            }
            futures.add(UserContextAsync.supplyAsync(() -> {
                try {
                    return fetchChunkWithMetrics(chunk, fetch, metrics);
                } finally {
                    permits.release();
                }
            }, followUpEnrichmentExecutor));
            if (futures.stream().anyMatch(CompletableFuture::isCompletedExceptionally)) {
                break;
            }
        }
        try {
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        } catch (CompletionException e) {
            throw unwrapFollowUpChunkFailure(e);
        }
        List<T> results = new ArrayList<>(futures.size());
        futures.forEach(future -> results.add(future.join()));
        return results;
    }

    /**
     * Fetches every chunk with {@link #fetchChunksInParallel}, then hands each chunk and its result
     * to {@code apply} on the caller thread, in the original chunk order.
     */
    private <E, T> void fetchChunksThenApply(List<E> items, Function<List<E>, T> fetch,
            BiConsumer<List<E>, T> apply) {
        List<List<E>> chunks = partitionFollowUpChunks(items);
        List<T> results = fetchChunksInParallel(items, fetch);
        for (int index = 0; index < chunks.size(); index++) {
            apply.accept(chunks.get(index), results.get(index));
        }
    }

    private <E> List<List<E>> partitionFollowUpChunks(List<E> items) {
        int chunkSize = followUpEnrichmentChunkSize > 0
                ? followUpEnrichmentChunkSize : DEFAULT_FOLLOW_UP_ENRICHMENT_CHUNK_SIZE;
        List<List<E>> chunks = new ArrayList<>();
        for (int index = 0; index < items.size(); index += chunkSize) {
            chunks.add(List.copyOf(items.subList(index, Math.min(index + chunkSize, items.size()))));
        }
        return chunks;
    }

    private static <E, T> T fetchChunkWithMetrics(List<E> chunk, Function<List<E>, T> fetch,
            FollowUpQueryMetrics metrics) {
        FollowUpQueryMetrics previous = FOLLOW_UP_QUERY_METRICS.get();
        FOLLOW_UP_QUERY_METRICS.set(metrics);
        try {
            return fetch.apply(chunk);
        } finally {
            if (Objects.isNull(previous)) {
                FOLLOW_UP_QUERY_METRICS.remove();
            } else {
                FOLLOW_UP_QUERY_METRICS.set(previous);
            }
        }
    }

    /** Rethrows the chunk's own exception so a parallel failure looks the same as a serial one. */
    private static RuntimeException unwrapFollowUpChunkFailure(CompletionException e) {
        Throwable cause = e.getCause();
        if (cause instanceof RuntimeException runtimeException) {
            return runtimeException;
        }
        if (cause instanceof Error error) {
            throw error;
        }
        return e;
    }

    /**
     * True when the caller asked for any date-based ordering ({@code isScreeningDueDate},
     * {@code isLastReviewDate}, {@code isNextReviewDate}). The follow-up scan already covers the
     * full eligible list so {@code totalCount} is complete. This flag only decides whether that
     * list is reordered before the page is sliced.
     */
    private boolean isFollowUpSortRequested(PatientSortRequestDTO patientSort) {
        return Objects.nonNull(patientSort)
                && (Objects.nonNull(patientSort.getIsScreeningDueDate())
                    || Objects.nonNull(patientSort.getIsLastReviewDate())
                    || Objects.nonNull(patientSort.getIsNextReviewDate()));
    }

    /**
     * Builds the comparator for the requested sort mode. SCREENED/REFERRED sort on
     * {@code screeningDateTime}; the tele-support types (OVERDUE/MISSED_VISIT/LTF) share the same
     * {@code lastReviewDate}/{@code nextMedicalReviewDate} comparator so the logic isn't triplicated.
     * A stable {@code memberId} tiebreak is always appended so equal-date rows don't reorder
     * nondeterministically across paginated requests.
     */
    private Comparator<FollowUpListDTO> buildFollowUpComparator(PatientSortRequestDTO patientSort,
            FollowUpType followUpType) {
        Comparator<FollowUpListDTO> comparator = null;
        if (followUpType == FollowUpType.SCREENED || followUpType == FollowUpType.REFERRED) {
            if (Objects.nonNull(patientSort.getIsScreeningDueDate())) {
                comparator = dateComparator(FollowUpListDTO::getScreeningDateTime,
                        patientSort.getIsScreeningDueDate());
            }
        } else if (Objects.nonNull(followUpType) && followUpType.isTeleSupport()) {
            if (Objects.nonNull(patientSort.getIsLastReviewDate())) {
                comparator = dateComparator(FollowUpListDTO::getLastReviewDate,
                        patientSort.getIsLastReviewDate());
            } else if (Objects.nonNull(patientSort.getIsNextReviewDate())) {
                comparator = dateComparator(FollowUpListDTO::getNextMedicalReviewDate,
                        patientSort.getIsNextReviewDate());
            }
        }
        Comparator<FollowUpListDTO> tiebreak = Comparator.comparing(FollowUpListDTO::getMemberId,
                Comparator.nullsLast(Comparator.naturalOrder()));
        return Objects.nonNull(comparator) ? comparator.thenComparing(tiebreak) : tiebreak;
    }

    /**
     * Nulls always sort last, regardless of direction. {@code descending} is built into the
     * {@code Date} order before {@code nullsLast} wraps it, so reversing the direction never moves
     * nulls to the front.
     */
    private static Comparator<FollowUpListDTO> dateComparator(
            Function<FollowUpListDTO, Date> extractor, boolean descending) {
        Comparator<Date> dateOrder = descending
                ? Comparator.<Date>naturalOrder().reversed()
                : Comparator.naturalOrder();
        return Comparator.comparing(extractor, Comparator.nullsLast(dateOrder));
    }

    /**
     * Scans primary FHIR pages, applies type-specific enrichment and eligibility filters, and
     * returns eligible members in FHIR result order. The scan runs to the end of the result
     * (bounded by the safety caps below) so {@code totalCount} is the whole list, not the
     * first page. The caller still returns only {@code skip + limit} rows.
     * <p>
     * Pages are walked via the FHIR server's own {@code Bundle.link("next")} (a stable, persisted
     * search cursor) rather than recomputed {@code _getpagesoffset} math, so concurrent writes during
     * a scan can't shift the underlying result set and cause pages to be skipped or repeated.
     * </p>
     * <p>
     * When {@code useOptimized} is true (and searchText is absent), SCREENED/REFERRED pages are
     * ServiceRequest-first and tele-support pages are Appointment-first, with RelatedPerson included.
     * </p>
     */
    private Map<String, FollowUpListDTO> collectEligibleFollowUps(PatientRequestDTO patientRequestDTO,
            boolean isTeleSupportFollowUp, int limit, int skip, boolean useOptimized) {
        int pageSize = Math.max(limit, Constants.FOLLOW_UP_BACKFILL_PAGE_SIZE);
        int neededEligible = skip + limit;
        // The scan walks FHIR pages of a fixed size via Bundle.link("next") until enough members are
        // eligible. Sizing a page to the caller's (possibly retried, doubled) limit made one huge
        // ServiceRequest-first page whose _include of RelatedPersons came back incomplete, so members were
        // dropped and the scan ended early. Only the searchText path needs one larger page.
        int scanPageSize = Constants.FOLLOW_UP_BACKFILL_PAGE_SIZE;
        FollowUpPrimaryMode primaryMode = resolveFollowUpPrimaryMode(patientRequestDTO, useOptimized);
        FollowUpQueryMetrics metrics = FOLLOW_UP_QUERY_METRICS.get();
        if (Objects.nonNull(metrics)) {
            metrics.primaryResource = primaryMode.name();
        }

        // Name / id search already narrows the FHIR set; one larger page is enough (RelatedPerson-first).
        if (StringUtils.isNotBlank(patientRequestDTO.getSearchText())) {
            return collectSearchTextEligibleFollowUps(patientRequestDTO, isTeleSupportFollowUp, pageSize,
                    neededEligible, metrics);
        }

        return scanEligibleFollowUpPages(patientRequestDTO, isTeleSupportFollowUp, scanPageSize, neededEligible,
                primaryMode);
    }

    private Map<String, FollowUpListDTO> collectSearchTextEligibleFollowUps(PatientRequestDTO patientRequestDTO,
            boolean isTeleSupportFollowUp, int pageSize, int neededEligible, FollowUpQueryMetrics metrics) {
        int searchFetchSize = Math.max(pageSize, neededEligible);
        Bundle searchBundle = fetchFollowUpRelatedPersons(patientRequestDTO, isTeleSupportFollowUp,
                searchFetchSize, Constants.ZERO);
        Map<String, FollowUpListDTO> batch =
                mapRelatedPersonsToFollowUpList(searchBundle);
        if (Objects.nonNull(metrics)) {
            metrics.candidateCount += batch.size();
            metrics.pageCount++;
        }
        enrichAndFilterFollowUpBatch(batch, patientRequestDTO, isTeleSupportFollowUp,
                FollowUpPrimaryMode.RELATED_PERSON);
        return batch;
    }

    private Map<String, FollowUpListDTO> scanEligibleFollowUpPages(PatientRequestDTO patientRequestDTO,
            boolean isTeleSupportFollowUp, int pageSize, int neededEligible, FollowUpPrimaryMode primaryMode) {
        Map<String, FollowUpListDTO> eligibleByMemberId = new LinkedHashMap<>();
        Set<String> seenMemberIds = new HashSet<>();
        FollowUpQueryMetrics metrics = FOLLOW_UP_QUERY_METRICS.get();
        int page = 0;
        long scanStartMs = System.currentTimeMillis();
        Bundle pageBundle = fetchFollowUpPrimaryPage(patientRequestDTO, isTeleSupportFollowUp, pageSize,
                primaryMode);
        boolean continueScanning = Objects.nonNull(pageBundle);
        while (continueScanning) {
            Map<String, FollowUpListDTO> batch = mapFollowUpPrimaryPage(pageBundle, patientRequestDTO,
                    primaryMode);
            batch.keySet().removeIf(seenMemberIds::contains);
            page++;
            if (Objects.nonNull(metrics)) {
                metrics.pageCount = page;
                metrics.candidateCount += batch.size();
            }
            if (batch.isEmpty()) {
                continueScanning = false;
            } else {
                seenMemberIds.addAll(batch.keySet());
                enrichAndFilterFollowUpBatch(batch, patientRequestDTO, isTeleSupportFollowUp, primaryMode);
                eligibleByMemberId.putAll(batch);
                continueScanning = shouldContinueFollowUpScan(patientRequestDTO, eligibleByMemberId,
                        neededEligible, page, scanStartMs);
                if (continueScanning) {
                    pageBundle = followUpFhirNext(pageBundle);
                    continueScanning = Objects.nonNull(pageBundle);
                }
            }
        }
        return eligibleByMemberId;
    }

    private boolean shouldContinueFollowUpScan(PatientRequestDTO patientRequestDTO,
            Map<String, FollowUpListDTO> eligibleByMemberId, int neededEligible, int page, long scanStartMs) {
        // One row past skip + limit is enough: it tells the caller another page exists. No exact
        // total is computed, so the scan never walks the whole list.
        if (eligibleByMemberId.size() > neededEligible) {
            return false;
        }
        if (page >= Constants.FOLLOW_UP_BACKFILL_MAX_PAGES) {
            Logger.logError(StringUtil.concatString(
                    "[getFollowUpListByUnionIds] Backfill scan hit the safety cap of ",
                    String.valueOf(Constants.FOLLOW_UP_BACKFILL_MAX_PAGES),
                    " pages before finding enough eligible follow-ups (found ",
                    String.valueOf(eligibleByMemberId.size()), ", needed ",
                    String.valueOf(neededEligible),
                    ") - response is incomplete. followUpType=", patientRequestDTO.getFollowUpType(),
                    " unionId=", String.valueOf(patientRequestDTO.getUnionId()),
                    " siteId=", patientRequestDTO.getSiteId()));
            return false;
        }
        if (System.currentTimeMillis() - scanStartMs >= Constants.FOLLOW_UP_BACKFILL_MAX_DURATION_MS) {
            Logger.logError(StringUtil.concatString(
                    "[getFollowUpListByUnionIds] Backfill scan hit the safety time cap of ",
                    String.valueOf(Constants.FOLLOW_UP_BACKFILL_MAX_DURATION_MS),
                    "ms after ", String.valueOf(page),
                    " pages before finding enough eligible follow-ups (found ",
                    String.valueOf(eligibleByMemberId.size()), ", needed ",
                    String.valueOf(neededEligible),
                    ") - response is incomplete. followUpType=", patientRequestDTO.getFollowUpType(),
                    " unionId=", String.valueOf(patientRequestDTO.getUnionId()),
                    " siteId=", patientRequestDTO.getSiteId()));
            return false;
        }
        return true;
    }

    private FollowUpPrimaryMode resolveFollowUpPrimaryMode(PatientRequestDTO patientRequestDTO,
            boolean useOptimized) {
        if (!useOptimized) {
            return FollowUpPrimaryMode.RELATED_PERSON;
        }
        FollowUpType type = FollowUpType.from(patientRequestDTO.getFollowUpType());
        if (type != null && type.isServiceRequestBased()) {
            return FollowUpPrimaryMode.SERVICE_REQUEST;
        }
        if (type != null && type.isTeleSupport()) {
            return FollowUpPrimaryMode.APPOINTMENT;
        }
        return FollowUpPrimaryMode.RELATED_PERSON;
    }

    private Bundle fetchFollowUpPrimaryPage(PatientRequestDTO patientRequestDTO,
            boolean isTeleSupportFollowUp, int pageSize, FollowUpPrimaryMode primaryMode) {
        return switch (primaryMode) {
            case SERVICE_REQUEST -> fetchFollowUpServiceRequests(patientRequestDTO, pageSize);
            case APPOINTMENT -> fetchFollowUpAppointments(patientRequestDTO, pageSize);
            case RELATED_PERSON -> fetchFollowUpRelatedPersons(patientRequestDTO, isTeleSupportFollowUp,
                    pageSize, Constants.ZERO);
        };
    }

    private Map<String, FollowUpListDTO> mapFollowUpPrimaryPage(Bundle pageBundle,
            PatientRequestDTO patientRequestDTO, FollowUpPrimaryMode primaryMode) {
        return switch (primaryMode) {
            case SERVICE_REQUEST -> mapServiceRequestFirstBundle(pageBundle, patientRequestDTO.getFollowUpType());
            case APPOINTMENT -> mapAppointmentFirstBundle(pageBundle);
            case RELATED_PERSON -> mapRelatedPersonsToFollowUpList(pageBundle);
        };
    }

    private void enrichAndFilterFollowUpBatch(Map<String, FollowUpListDTO> followUpByMemberId,
            PatientRequestDTO patientRequestDTO, boolean isTeleSupportFollowUp,
            FollowUpPrimaryMode primaryMode) {
        if (followUpByMemberId.isEmpty()) {
            return;
        }
        enrichFollowUpListByType(followUpByMemberId, patientRequestDTO.getFollowUpType(), primaryMode);
        enrichFollowUpListWithCvdRiskFromEncounters(followUpByMemberId);
        if (isTeleSupportFollowUp) {
            enrichFollowUpListWithLatestAssessmentCvd(followUpByMemberId, patientRequestDTO);
            enrichFollowUpListWithConfirmDiagnosis(followUpByMemberId, patientRequestDTO);
            applyTeleSupportDateRangeFilter(followUpByMemberId, patientRequestDTO);
        }
        enrichFollowUpListWithRedRiskDetails(followUpByMemberId, patientRequestDTO);
        applyNurseFollowUpFilters(followUpByMemberId, patientRequestDTO);
    }

    private Bundle fetchFollowUpRelatedPersons(PatientRequestDTO patientRequestDTO,
            boolean isTeleSupportFollowUp, int limit, int skip) {
        String baseUrl = buildFollowUpRelatedPersonUrl(patientRequestDTO, isTeleSupportFollowUp, limit, skip);
        if (StringUtils.isBlank(patientRequestDTO.getSearchText())) {
            Logger.logDebug(StringUtil.concatString("[getFollowUpListByUnionIds] RelatedPerson FHIR GET -> ",
                    RestApiUtil.redactQueryValues(baseUrl)));
            return followUpFhirGet(baseUrl);
        }
        List<String> urls = buildFollowUpSearchQueryUrls(baseUrl, patientRequestDTO.getSearchText());
        Bundle mergedBundle = new Bundle();
        if (urls.isEmpty()) {
            return mergedBundle;
        }
        for (String url : urls) {
            Logger.logDebug(StringUtil.concatString("[getFollowUpListByUnionIds] RelatedPerson FHIR GET -> ",
                    RestApiUtil.redactQueryValues(url)));
            Bundle page = followUpFhirGet(url);
            if (Objects.nonNull(page) && Objects.nonNull(page.getEntry())) {
                getMergedBundle(page, mergedBundle);
            }
        }
        return mergedBundle;
    }

    private Bundle fetchFollowUpServiceRequests(PatientRequestDTO patientRequestDTO, int pageSize) {
        String url = buildFollowUpServiceRequestFirstUrl(patientRequestDTO, pageSize);
        Logger.logDebug(StringUtil.concatString("[getFollowUpListByUnionIds] ServiceRequest-first FHIR GET -> ",
                RestApiUtil.redactQueryValues(url)));
        return followUpFhirGet(url);
    }

    private Bundle fetchFollowUpAppointments(PatientRequestDTO patientRequestDTO, int pageSize) {
        String url = buildFollowUpAppointmentFirstUrl(patientRequestDTO, pageSize);
        Logger.logDebug(StringUtil.concatString("[getFollowUpListByUnionIds] Appointment-first FHIR GET -> ",
                RestApiUtil.redactQueryValues(url)));
        return followUpFhirGet(url);
    }

    /**
     * Builds the optimized SCREENED/REFERRED primary query. Geography and registration filters are
     * chained onto {@code performer:RelatedPerson}; ServiceRequest itself is not filtered by
     * patient-status (preserves legacy Java preference / eligibility semantics).
     */
    private String buildFollowUpServiceRequestFirstUrl(PatientRequestDTO patientRequestDTO, int pageSize) {
        if (Objects.isNull(patientRequestDTO.getUnionId()) || patientRequestDTO.getUnionId().isEmpty()) {
            throw new BadRequestException(1010);
        }
        String url = String.format(Constants.FOLLOW_UP_SERVICE_REQUEST_FIRST_PARAMS, pageSize);
        if (FhirConstants.SCREENED.equalsIgnoreCase(patientRequestDTO.getFollowUpType())) {
            url = StringUtil.concatString(url, ncdEncounterTypeFilter());
        }
        List<String> unionIdentifiers = patientRequestDTO.getUnionId().stream()
                .map(unionId -> StringUtil.concatString(FhirIdentifierConstants.UNION_SYSTEM_URL,
                        Constants.VERTICAL_BAR, String.valueOf(unionId)))
                .toList();
        url = StringUtil.concatString(url, String.format(Constants.PERFORMER_RELATED_PERSON_IDENTIFIER,
                String.join(Constants.COMMA, unionIdentifiers)));
        url = StringUtil.concatString(url, String.format(Constants.PERFORMER_RELATED_PERSON_IDENTIFIER_NOT,
                FhirIdentifierConstants.PATIENT_REGISTERED_SYSTEM_URL, Constants.STRING_TRUE));
        if (StringUtils.isNotBlank(patientRequestDTO.getVillageId())) {
            String villageIdentifier = StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL,
                    Constants.VERTICAL_BAR, patientRequestDTO.getVillageId().trim());
            url = StringUtil.concatString(url, String.format(Constants.PERFORMER_RELATED_PERSON_IDENTIFIER,
                    villageIdentifier));
        }
        return url;
    }

    /**
     * Builds the optimized tele-support primary query. Scopes via chained
     * {@code actor:RelatedPerson} organization-id + patient-registered filters and restricts to
     * medical-review appointments (the type legacy Java uses for {@code nextMedicalReviewDate}).
     */
    private String buildFollowUpAppointmentFirstUrl(PatientRequestDTO patientRequestDTO, int pageSize) {
        if (StringUtils.isBlank(patientRequestDTO.getSiteId())) {
            throw new BadRequestException(1010);
        }
        String url = String.format(Constants.FOLLOW_UP_APPOINTMENT_FIRST_PARAMS, pageSize,
                FhirIdentifierConstants.APPOINTMENT_TYPE_SYSTEM_URL,
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE);
        List<String> siteIdentifiers = Arrays.stream(patientRequestDTO.getSiteId().split(Constants.COMMA))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .map(siteId -> StringUtil.concatString(FhirIdentifierConstants.ORGANIZATION_ID_SYSTEM_URL,
                        Constants.VERTICAL_BAR, siteId))
                .toList();
        if (siteIdentifiers.isEmpty()) {
            throw new BadRequestException(1010);
        }
        url = StringUtil.concatString(url, String.format(Constants.ACTOR_RELATED_PERSON_IDENTIFIER,
                String.join(Constants.COMMA, siteIdentifiers)));
        url = StringUtil.concatString(url, String.format(Constants.ACTOR_RELATED_PERSON_IDENTIFIER,
                StringUtil.concatString(FhirIdentifierConstants.PATIENT_REGISTERED_SYSTEM_URL,
                        Constants.VERTICAL_BAR, Constants.STRING_TRUE)));
        if (StringUtils.isNotBlank(patientRequestDTO.getVillageId())) {
            String villageIdentifier = StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL,
                    Constants.VERTICAL_BAR, patientRequestDTO.getVillageId().trim());
            url = StringUtil.concatString(url, String.format(Constants.ACTOR_RELATED_PERSON_IDENTIFIER,
                    villageIdentifier));
        }
        return appendAppointmentDateBounds(url, patientRequestDTO);
    }

    /**
     * Narrows the Appointment-first search on {@code Appointment.start}, which becomes
     * {@code nextMedicalReviewDate}. Always {@code lt now}: a future appointment never passes
     * {@link #isEligibleForTeleSupportFollowUp}. With a dateRange / customDate window, also
     * {@code ge start - 1 day} and {@code le end + 1 day}. Every bound is a superset of the Java
     * checks, which stay in place, so the list is unchanged; FHIR just returns fewer candidates.
     */
    private String appendAppointmentDateBounds(String url, PatientRequestDTO patientRequestDTO) {
        String result = appendAppointmentDateBound(url, Constants.FHIR_DATE_PREFIX_LT, Instant.now());
        Map<String, Date> dateFilter = resolveFollowUpDateFilter(patientRequestDTO);
        Date startDate = dateFilter.get(Constants.START_DATE);
        Date endDate = dateFilter.get(Constants.END_DATE);
        if (Objects.nonNull(startDate)) {
            result = appendAppointmentDateBound(result, Constants.FHIR_DATE_PREFIX_GE, startDate.toInstant()
                    .minus(Constants.FOLLOW_UP_APPOINTMENT_DATE_WINDOW_MARGIN_DAYS, ChronoUnit.DAYS));
        }
        if (Objects.nonNull(endDate)) {
            result = appendAppointmentDateBound(result, Constants.FHIR_DATE_PREFIX_LE, endDate.toInstant()
                    .plus(Constants.FOLLOW_UP_APPOINTMENT_DATE_WINDOW_MARGIN_DAYS, ChronoUnit.DAYS));
        }
        return result;
    }

    /**
     * Formats the bound as UTC ISO-8601 ({@code ...Z}). A {@code +hh:mm} offset can't be sent: the
     * RestTemplate URI template leaves {@code +} raw (decoded as a space by the server) and re-encodes
     * a pre-encoded {@code %2B} to {@code %252B}. {@code Z} needs no encoding and is the same instant.
     */
    private String appendAppointmentDateBound(String url, String prefix, Instant value) {
        return StringUtil.concatString(url, String.format(Constants.FOLLOW_UP_APPOINTMENT_DATE_PARAM, prefix,
                DateTimeFormatter.ISO_INSTANT.format(value.truncatedTo(ChronoUnit.SECONDS))));
    }

    /**
     * Maps a ServiceRequest-first Bundle (with included performers) into FollowUp DTOs keyed by
     * RelatedPerson id. Picks the preferred ServiceRequest per member using the same rules as the
     * legacy enrichment path.
     */
    private Map<String, FollowUpListDTO> mapServiceRequestFirstBundle(Bundle bundle, String followUpType) {
        Map<String, FollowUpListDTO> followUpByMemberId = new LinkedHashMap<>();
        if (Objects.isNull(bundle) || Objects.isNull(bundle.getEntry())) {
            return followUpByMemberId;
        }
        Map<String, RelatedPerson> relatedPersonById = indexIncludedRelatedPersons(bundle);
        Map<String, ServiceRequest> bestServiceRequestByMember = new LinkedHashMap<>();
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(ServiceRequest.class::isInstance)
                .map(ServiceRequest.class::cast)
                .forEach(serviceRequest -> {
                    if (isIgnoredForScreenedFollowUp(serviceRequest, followUpType)) {
                        return;
                    }
                    String memberId = extractMemberIdFromServiceRequest(serviceRequest);
                    if (StringUtils.isBlank(memberId) || !relatedPersonById.containsKey(memberId)) {
                        return;
                    }
                    ServiceRequest existing = bestServiceRequestByMember.get(memberId);
                    if (Objects.isNull(existing)
                            || isPreferredServiceRequest(serviceRequest, existing, followUpType)) {
                        bestServiceRequestByMember.put(memberId, serviceRequest);
                    }
                });
        bestServiceRequestByMember.forEach((memberId, serviceRequest) -> {
            RelatedPerson relatedPerson = relatedPersonById.get(memberId);
            FollowUpListDTO followUp = mapRelatedPersonToFollowUpList(relatedPerson);
            applyServiceRequestToFollowUp(serviceRequest, followUp);
            followUpByMemberId.put(memberId, followUp);
        });
        return followUpByMemberId;
    }

    /**
     * Maps an Appointment-first Bundle (with included actors) into FollowUp DTOs keyed by
     * RelatedPerson id. Uses first-seen medical-review start under {@code _sort=-_lastUpdated}
     * (same as legacy {@code putIfAbsent}).
     */
    private Map<String, FollowUpListDTO> mapAppointmentFirstBundle(Bundle bundle) {
        Map<String, FollowUpListDTO> followUpByMemberId = new LinkedHashMap<>();
        if (Objects.isNull(bundle) || Objects.isNull(bundle.getEntry())) {
            return followUpByMemberId;
        }
        Map<String, RelatedPerson> relatedPersonById = indexIncludedRelatedPersons(bundle);
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Appointment.class::isInstance)
                .map(Appointment.class::cast)
                .forEach(appointment -> {
                    String memberId = extractAppointmentRelatedPersonId(appointment);
                    if (StringUtils.isBlank(memberId) || !relatedPersonById.containsKey(memberId)
                            || !appointment.hasStart()) {
                        return;
                    }
                    FollowUpListDTO followUp = followUpByMemberId.get(memberId);
                    if (Objects.isNull(followUp)) {
                        RelatedPerson relatedPerson = relatedPersonById.get(memberId);
                        followUp = mapRelatedPersonToFollowUpList(relatedPerson);
                        followUp.setNextMedicalReviewDate(appointment.getStart());
                        followUpByMemberId.put(memberId, followUp);
                        Logger.logDebug(StringUtil.concatString(
                                "[getFollowUpListByUnionIds] Appointment-first RelatedPerson id=", memberId));
                    }
                });
        return followUpByMemberId;
    }

    private Map<String, RelatedPerson> indexIncludedRelatedPersons(Bundle bundle) {
        Map<String, RelatedPerson> relatedPersonById = new HashMap<>();
        if (Objects.isNull(bundle) || Objects.isNull(bundle.getEntry())) {
            return relatedPersonById;
        }
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(RelatedPerson.class::isInstance)
                .map(RelatedPerson.class::cast)
                .forEach(relatedPerson -> relatedPersonById.putIfAbsent(
                        relatedPerson.getIdElement().getIdPart(), relatedPerson));
        return relatedPersonById;
    }

    /**
     * Expands free-text search into RelatedPerson query URLs using the same classification as
     * {@link #searchPatient(PatientRequestDTO)} (national id / phone / name).
     */
    private List<String> buildFollowUpSearchQueryUrls(String baseUrl, String searchText) {
        if (CommonUtil.isAllNumeric(searchText)) {
            return List.of(
                    StringUtil.concatString(baseUrl, String.format(Constants.PATIENT_PARAMS_NATIONAL_ID, searchText)),
                    StringUtil.concatString(baseUrl, String.format(Constants.PATIENT_PARAMS_TELECOM, searchText)));
        }
        if (!CommonUtil.isValidSearchData(searchText, Constants.ALPHA_AND_NUMERIC)) {
            return List.of(StringUtil.concatString(baseUrl,
                    String.format(Constants.PATIENT_PARAMS_NATIONAL_ID, searchText)));
        }
        return buildAlphaNumericFollowUpSearchUrls(baseUrl, searchText);
    }

    /**
     * Builds RelatedPerson search URLs for alpha-numeric free text (name, and national id when
     * the value has no spaces).
     */
    private List<String> buildAlphaNumericFollowUpSearchUrls(String baseUrl, String searchText) {
        if (CommonUtil.isValidSearchData(searchText, Constants.ALPHA_NUMERIC_WITH_SPACE)) {
            return List.of();
        }
        List<String> urls = new ArrayList<>();
        urls.add(StringUtil.concatString(baseUrl, String.format(Constants.PATIENT_PARAMS_NAME, searchText)));
        if (!searchText.trim().contains(Constants.EMPTY_SPACE)) {
            urls.add(StringUtil.concatString(baseUrl,
                    String.format(Constants.PATIENT_PARAMS_NATIONAL_ID, searchText)));
        }
        return urls;
    }

    /**
     * Resolves {@code dateRange} / {@code customDate} for tele-support follow-ups and keeps members
     * whose {@code nextMedicalReviewDate} falls within the resolved window (inclusive).
     * For {@code daily}, the window is yesterday in the user timezone (see
     * {@link #resolveFollowUpDateFilter}).
     */
    private void applyTeleSupportDateRangeFilter(Map<String, FollowUpListDTO> followUpByMemberId,
            PatientRequestDTO request) {
        if (followUpByMemberId.isEmpty()) {
            return;
        }
        Map<String, Date> dateFilter = resolveFollowUpDateFilter(request);
        Date startDate = dateFilter.get(Constants.START_DATE);
        Date endDate = dateFilter.get(Constants.END_DATE);
        if (Objects.isNull(startDate) && Objects.isNull(endDate)) {
            return;
        }
        followUpByMemberId.entrySet().removeIf(entry -> !matchesNextMedicalReviewDateRange(
                entry.getValue(), startDate, endDate));
    }

    private boolean matchesNextMedicalReviewDateRange(FollowUpListDTO followUp, Date startDate, Date endDate) {
        if (Objects.isNull(followUp) || Objects.isNull(followUp.getNextMedicalReviewDate())) {
            return false;
        }
        Date nextMedicalReviewDate = followUp.getNextMedicalReviewDate();
        if (Objects.nonNull(startDate) && nextMedicalReviewDate.before(startDate)) {
            return false;
        }
        return Objects.isNull(endDate) || !nextMedicalReviewDate.after(endDate);
    }

    /**
     * Resolves start/end for tele-support date filters: daily, weekly, monthly, or customDate.
     * Returns an empty map when no date filter should be applied.
     * <p>
     * {@code daily} is intentionally mapped to <strong>yesterday</strong> (user timezone), not today:
     * tele-support eligibility already requires {@code nextMedicalReviewDate} to be at least one
     * complete day in the past, so a "today" window can never match. Mobile clients still send
     * {@code "daily"}.
     * </p>
     */
    private Map<String, Date> resolveFollowUpDateFilter(PatientRequestDTO request) {
        if (Objects.isNull(request)) {
            return new HashMap<>();
        }
        String userTimezone = resolveUserTimezoneOffset();
        String dateRange = request.getDateRange();
        if (Constants.FOLLOWUP_DAILY.equalsIgnoreCase(dateRange)) {
            return yesterdayWindow(userTimezone);
        }
        if (Constants.FOLLOWUP_WEEKLY.equalsIgnoreCase(dateRange)) {
            return currentWeekWindow(userTimezone);
        }
        if (Constants.FOLLOWUP_MONTHLY.equalsIgnoreCase(dateRange)) {
            return currentMonthWindow(userTimezone);
        }
        return customFollowUpDateWindow(request);
    }

    private Map<String, Date> yesterdayWindow(String userTimezone) {
        return dateWindow(
                DateUtil.formatDate(DateUtil.getUserTimezoneTime(userTimezone, Constants.ONE, Boolean.FALSE)),
                DateUtil.formatDate(DateUtil.getUserTimezoneTime(userTimezone, Constants.ONE, Boolean.TRUE)));
    }

    private Map<String, Date> currentWeekWindow(String userTimezone) {
        String startDate = DateUtil.getStartDayOfWeekByUserTimeZone(userTimezone);
        String endDate = DateUtil.ConvertDateToString(
                DateUtil.addDateWithTimezone(DateUtil.formatDate(startDate), Constants.INT_SEVEN, userTimezone));
        return dateWindow(DateUtil.formatDate(startDate), DateUtil.formatDate(endDate));
    }

    private Map<String, Date> currentMonthWindow(String userTimezone) {
        return dateWindow(
                DateUtil.formatDate(DateUtil.getStartDayOfMonthByUserTimeZone(userTimezone)),
                DateUtil.formatDate(DateUtil.getUserTimezoneTime(userTimezone, Constants.ZERO, Boolean.TRUE)));
    }

    private Map<String, Date> customFollowUpDateWindow(PatientRequestDTO request) {
        if (!hasCompleteCustomFollowUpDate(request)) {
            return new HashMap<>();
        }
        return dateWindow(request.getCustomDate().get(Constants.START_DATE),
                request.getCustomDate().get(Constants.END_DATE));
    }

    private Map<String, Date> dateWindow(Date startDate, Date endDate) {
        Map<String, Date> dateFilter = new HashMap<>();
        dateFilter.put(Constants.START_DATE, startDate);
        dateFilter.put(Constants.END_DATE, endDate);
        return dateFilter;
    }

    private boolean hasCompleteCustomFollowUpDate(PatientRequestDTO request) {
        return Objects.nonNull(request.getCustomDate())
                && Objects.nonNull(request.getCustomDate().get(Constants.START_DATE))
                && Objects.nonNull(request.getCustomDate().get(Constants.END_DATE));
    }

    private String resolveUserTimezoneOffset() {
        try {
            String offset = userTimezoneOffset();
            if (StringUtils.isNotBlank(offset)) {
                return offset;
            }
        } catch (Exception _) {
            // Fall back to default timezone when user context is unavailable.
        }
        return Constants.BD_TIMEZONE_OFFSET;
    }

    private String userTimezoneOffset() {
        UserContextDTO user = UserContextHolder.getUserDto();
        if (Objects.isNull(user) || Objects.isNull(user.getTimezone())) {
            return null;
        }
        return user.getTimezone().getOffset();
    }

    private void validateFollowUpListRequest(PatientRequestDTO patientRequestDTO, boolean isTeleSupportFollowUp) {
        if (isTeleSupportFollowUp) {
            if (StringUtils.isBlank(patientRequestDTO.getSiteId())) {
                throw new BadRequestException(1010);
            }
            return;
        }
        if (Objects.isNull(patientRequestDTO.getUnionId()) || patientRequestDTO.getUnionId().isEmpty()) {
            throw new BadRequestException(1010);
        }
    }

    private String buildFollowUpRelatedPersonUrl(PatientRequestDTO patientRequestDTO,
            boolean isTeleSupportFollowUp, int limit, int skip) {
        String url = String.format(Constants.RELATED_PERSON_LIST_PARAMS, limit, skip);
        if (isTeleSupportFollowUp) {
            List<String> siteIdentifiers = Arrays.stream(patientRequestDTO.getSiteId().split(Constants.COMMA))
                    .map(String::trim)
                    .filter(StringUtils::isNotBlank)
                    .map(siteId -> StringUtil.concatString(FhirIdentifierConstants.ORGANIZATION_ID_SYSTEM_URL,
                            Constants.VERTICAL_BAR, siteId))
                    .toList();
            if (siteIdentifiers.isEmpty()) {
                throw new BadRequestException(1010);
            }
            url = StringUtil.concatString(url,
                    String.format(Constants.IDENTIFIER_QUERY, String.join(Constants.COMMA, siteIdentifiers)));
        } else {
            List<String> unionIdentifiers = patientRequestDTO.getUnionId().stream()
                    .map(unionId -> StringUtil.concatString(FhirIdentifierConstants.UNION_SYSTEM_URL,
                            Constants.VERTICAL_BAR, String.valueOf(unionId)))
                    .toList();
            url = StringUtil.concatString(url,
                    String.format(Constants.IDENTIFIER_QUERY, String.join(Constants.COMMA, unionIdentifiers)));
        }
        url = appendFollowUpTypeFilters(url, patientRequestDTO.getFollowUpType());
        url = appendFollowUpVillageFilter(url, patientRequestDTO.getVillageId());
        return url;
    }

    private String appendFollowUpVillageFilter(String url, String villageId) {
        if (StringUtils.isBlank(villageId)) {
            return url;
        }
        String villageIdentifier = StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL,
                Constants.VERTICAL_BAR, villageId.trim());
        return StringUtil.concatString(url, String.format(Constants.IDENTIFIER_QUERY, villageIdentifier));
    }

    private Map<String, FollowUpListDTO> mapRelatedPersonsToFollowUpList(Bundle relatedPersonBundle) {
        Map<String, FollowUpListDTO> followUpByMemberId = new LinkedHashMap<>();
        if (Objects.isNull(relatedPersonBundle.getEntry())) {
            return followUpByMemberId;
        }
        relatedPersonBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(RelatedPerson.class::isInstance)
                .map(RelatedPerson.class::cast)
                .forEach(relatedPerson -> {
                    FollowUpListDTO followUp = mapRelatedPersonToFollowUpList(relatedPerson);
                    followUpByMemberId.put(relatedPerson.getIdElement().getIdPart(), followUp);
                    Logger.logDebug(StringUtil.concatString("[getFollowUpListByUnionIds] RelatedPerson id=",
                            relatedPerson.getIdElement().getIdPart()));
                });
        return followUpByMemberId;
    }

    private void enrichFollowUpListByType(Map<String, FollowUpListDTO> followUpByMemberId, String followUpType,
            FollowUpPrimaryMode primaryMode) {
        if (followUpByMemberId.isEmpty()) {
            return;
        }
        if (isServiceRequestBasedFollowUpType(followUpType)
                && primaryMode != FollowUpPrimaryMode.SERVICE_REQUEST) {
            enrichFollowUpListWithServiceRequests(followUpByMemberId, followUpType);
        }
        if (isAppointmentBasedFollowUpType(followUpType)
                && primaryMode != FollowUpPrimaryMode.APPOINTMENT) {
            enrichFollowUpListWithAppointments(followUpByMemberId);
        }
        if (isAppointmentBasedFollowUpType(followUpType)) {
            // Resolves lastReviewDate, which the tele-support eligibility filter below buckets on.
            enrichFollowUpListWithLatestNcdMedicalReviewEncounter(followUpByMemberId);
            // referredSite (CC/UHC) depends on lastReviewDate resolved above.
            enrichFollowUpListWithPrescribedFacilityReferral(followUpByMemberId);
        }
        applyFollowUpTypeEligibilityFilter(followUpByMemberId, followUpType);
        enrichFollowUpListWithPatients(followUpByMemberId);
    }

    private boolean isServiceRequestBasedFollowUpType(String followUpType) {
        FollowUpType type = FollowUpType.from(followUpType);
        return type != null && type.isServiceRequestBased();
    }

    private boolean isAppointmentBasedFollowUpType(String followUpType) {
        FollowUpType type = FollowUpType.from(followUpType);
        return type != null && type.isTeleSupport();
    }

    /**
     * Restricts the SCREENED and REFERRED follow-up lists to members who are not yet registered
     * at a Health Facility (permanent exclusion after facility visit / enrollment).
     * OVERDUE, MISSED_VISIT, and LTF require registered (enrolled) members only.
     */
    private String appendFollowUpTypeFilters(String url, String followUpType) {
        FollowUpType type = FollowUpType.from(followUpType);
        if (FollowUpType.SCREENED == type || FollowUpType.REFERRED == type) {
            return StringUtil.concatString(url, String.format(Constants.IDENTIFIER_NOT,
                    FhirIdentifierConstants.PATIENT_REGISTERED_SYSTEM_URL, Constants.STRING_TRUE));
        }
        if (type != null && type.isTeleSupport()) {
            return StringUtil.concatString(url, String.format(Constants.PATIENT_IDENTIFIER,
                    StringUtil.concatString(FhirIdentifierConstants.PATIENT_REGISTERED_SYSTEM_URL,
                            Constants.VERTICAL_BAR, Constants.STRING_TRUE)));
        }
        return url;
    }

    private void applyFollowUpTypeEligibilityFilter(Map<String, FollowUpListDTO> followUpByMemberId,
            String followUpType) {
        if (followUpByMemberId.isEmpty() || StringUtils.isBlank(followUpType)) {
            return;
        }
        FollowUpType type = FollowUpType.from(followUpType);
        if (type == null) {
            return;
        }
        if (FollowUpType.SCREENED == type) {
            followUpByMemberId.entrySet().removeIf(entry -> !isEligibleForScreenedFollowUp(entry.getValue()));
        } else if (FollowUpType.REFERRED == type) {
            followUpByMemberId.entrySet().removeIf(entry -> !isEligibleForReferredFollowUp(entry.getValue()));
        } else if (type.isTeleSupport()) {
            followUpByMemberId.entrySet()
                    .removeIf(entry -> !isEligibleForTeleSupportFollowUp(entry.getValue(), type));
        }
    }

    private boolean isEligibleForScreenedFollowUp(FollowUpListDTO followUp) {
        if (Objects.isNull(followUp) || Objects.isNull(followUp.getScreeningDateTime())) {
            return false;
        }
        return DateUtil.daysSincePast(followUp.getScreeningDateTime())
                > Constants.SCREENED_FOLLOWUP_GRACE_PERIOD_DAYS;
    }

    /**
     * Referred tab: NCD referral ServiceRequest must be present and still active
     * (facility visit not completed). Registered members are already excluded in the FHIR query.
     */
    private boolean isEligibleForReferredFollowUp(FollowUpListDTO followUp) {
        if (Objects.isNull(followUp) || StringUtils.isBlank(followUp.getServiceRequestId())) {
            return false;
        }
        if (Objects.isNull(followUp.getScreeningDateTime())) {
            return false;
        }
        return Boolean.TRUE.equals(followUp.getReferAssessment());
    }

    /**
     * Tele Support categories are bucketed by days since {@code lastReviewDate}:
     * OVERDUE (1-89 days), MISSED_VISIT (90-365 days), LTF (366+ days).
     * <p>
     * {@code nextMedicalReviewDate} only gates entry into the three categories — a patient who
     * still has an upcoming review has not missed a visit and belongs in none of them. It is not
     * used to pick the category; the card's "days overdue" indicator is still derived from it
     * separately (see {@code applyReferredDateSince} in spice-service).
     * </p>
     */
    private boolean isEligibleForTeleSupportFollowUp(FollowUpListDTO followUp, FollowUpType followUpType) {
        if (Objects.isNull(followUp) || Objects.isNull(followUp.getNextMedicalReviewDate())
                || Objects.isNull(followUp.getLastReviewDate())) {
            return false;
        }
        if (DateUtil.daysSincePast(followUp.getNextMedicalReviewDate())
                < Constants.TELE_SUPPORT_OVERDUE_MIN_DAYS) {
            return false;
        }
        return followUpType.matchesTeleSupportEligibility(
                DateUtil.daysSincePast(followUp.getLastReviewDate()));
    }

    private void enrichFollowUpListWithAppointments(Map<String, FollowUpListDTO> followUpByMemberId) {
        List<String> memberIds = new ArrayList<>(followUpByMemberId.keySet());
        fetchChunksThenApply(memberIds, this::fetchAppointmentDatesByMemberId,
                (chunk, appointmentDatesByMember) -> chunk.forEach(memberId -> {
                    FollowUpListDTO followUp = followUpByMemberId.get(memberId);
                    Map<String, Date> datesByType = appointmentDatesByMember.get(memberId);
                    if (Objects.isNull(followUp) || Objects.isNull(datesByType)) {
                        return;
                    }
                    followUp.setNextMedicalReviewDate(
                            datesByType.get(Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE));
                }));
    }

    private Map<String, Map<String, Date>> fetchAppointmentDatesByMemberId(List<String> memberIds) {
        Map<String, Map<String, Date>> result = new HashMap<>();
        if (memberIds.isEmpty()) {
            return result;
        }
        String actorRefs = memberIds.stream()
                .map(memberId -> StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                        Constants.FORWARD_SLASH, memberId))
                .collect(Collectors.joining(Constants.COMMA));
        String url = String.format(Constants.GET_APPOINTMENTS_BY_ACTORS, actorRefs);
        Logger.logDebug(StringUtil.concatString("[getFollowUpListByUnionIds] Appointment FHIR GET -> ",
                RestApiUtil.redactQueryValues(url)));
        Bundle bundle = followUpFhirGetAllPages(url);
        if (Objects.isNull(bundle) || Objects.isNull(bundle.getEntry())) {
            return result;
        }
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Appointment.class::isInstance)
                .map(Appointment.class::cast)
                .forEach(appointment -> {
                    String memberId = extractAppointmentRelatedPersonId(appointment);
                    String appointmentType = extractAppointmentType(appointment);
                    if (StringUtils.isBlank(memberId) || StringUtils.isBlank(appointmentType)
                            || !appointment.hasStart()) {
                        return;
                    }
                    result.computeIfAbsent(memberId, ignored -> new HashMap<>())
                            .putIfAbsent(appointmentType, appointment.getStart());
                });
        return result;
    }

    private String extractAppointmentType(Appointment appointment) {
        if (Objects.isNull(appointment.getIdentifier())) {
            return null;
        }
        return appointment.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.APPOINTMENT_TYPE_SYSTEM_URL.equals(identifier.getSystem()))
                .map(Identifier::getValue)
                .filter(StringUtils::isNotBlank)
                .findFirst()
                .orElse(null);
    }

    private FollowUpListDTO mapRelatedPersonToFollowUpList(RelatedPerson relatedPerson) {
        FollowUpListDTO followUp = new FollowUpListDTO();
        String memberId = relatedPerson.getIdElement().getIdPart();
        followUp.setId(parseLongSafely(memberId));
        followUp.setMemberId(memberId);
        applyRelatedPersonName(relatedPerson, followUp);
        applyRelatedPersonDemographics(relatedPerson, followUp);
        String village = applyRelatedPersonIdentifiers(relatedPerson, followUp);
        if (StringUtils.isNotBlank(followUp.getIdentityValue()) && StringUtils.isBlank(followUp.getIdentityType())) {
            followUp.setIdentityType(FhirConstants.NATIONAL_ID);
        }
        followUp.setAddress(buildAddress(extractSubVillage(relatedPerson), village));
        return followUp;
    }

    private void applyRelatedPersonName(RelatedPerson relatedPerson, FollowUpListDTO followUp) {
        if (Objects.isNull(relatedPerson.getName()) || relatedPerson.getName().isEmpty()
                || Objects.isNull(relatedPerson.getName().getFirst())) {
            return;
        }
        String fullName = relatedPerson.getName().getFirst().getText();
        followUp.setFirstName(fullName);
        if (Objects.isNull(fullName) || !fullName.contains(Constants.EMPTY_SPACE)) {
            return;
        }
        String[] nameParts = fullName.split(Constants.EMPTY_SPACE, Constants.TWO);
        followUp.setFirstName(nameParts[Constants.ZERO]);
        if (nameParts.length > Constants.ONE) {
            followUp.setLastName(nameParts[Constants.ONE]);
        }
    }

    private void applyRelatedPersonDemographics(RelatedPerson relatedPerson, FollowUpListDTO followUp) {
        if (Objects.nonNull(relatedPerson.getGender())) {
            followUp.setGender(relatedPerson.getGender().toCode());
        }
        if (Objects.nonNull(relatedPerson.getBirthDate())) {
            followUp.setAge(((Number) DateUtil.yearsSincePast(relatedPerson.getBirthDate())).intValue());
        }
        if (Objects.nonNull(relatedPerson.getTelecom()) && !relatedPerson.getTelecom().isEmpty()) {
            followUp.setPhoneNumber(relatedPerson.getTelecom().getFirst().getValue());
        }
    }

    private String extractSubVillage(RelatedPerson relatedPerson) {
        if (Objects.isNull(relatedPerson.getAddress()) || relatedPerson.getAddress().isEmpty()
                || Objects.isNull(relatedPerson.getAddress().getFirst().getCity())) {
            return null;
        }
        return relatedPerson.getAddress().getFirst().getCity();
    }

    private String applyRelatedPersonIdentifiers(RelatedPerson relatedPerson, FollowUpListDTO followUp) {
        if (Objects.isNull(relatedPerson.getIdentifier())) {
            return null;
        }
        for (Identifier identifier : relatedPerson.getIdentifier()) {
            applyRelatedPersonIdentifier(identifier, followUp);
        }
        return FhirAttributes.getString(relatedPerson, FhirAttribute.VILLAGE_NAME);
    }

    private void applyRelatedPersonIdentifier(Identifier identifier, FollowUpListDTO followUp) {
        if (FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL.equals(identifier.getSystem())) {
            followUp.setPatientId(identifier.getValue());
        } else if (FhirIdentifierConstants.UNION_SYSTEM_URL.equals(identifier.getSystem())) {
            followUp.setUnionId(parseLongSafely(identifier.getValue()));
        } else if (FhirIdentifierConstants.VILLAGE_SYSTEM_URL.equals(identifier.getSystem())) {
            followUp.setVillageId(parseLongSafely(identifier.getValue()));
        } else if (FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {
            followUp.setIdentityType(identifier.getValue());
        } else if (FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID.equals(identifier.getSystem())) {
            followUp.setIdentityValue(identifier.getValue());
            followUp.setNationalId(identifier.getValue());
        }
    }

    private void enrichFollowUpListWithServiceRequests(Map<String, FollowUpListDTO> followUpByMemberId,
            String followUpType) {
        List<String> memberIds = new ArrayList<>(followUpByMemberId.keySet());
        fetchChunksThenApply(memberIds,
                chunk -> fetchServiceRequestsByPerformers(chunk, "[getFollowUpListByUnionIds] ServiceRequest FHIR GET -> ",
                        FhirConstants.SCREENED.equalsIgnoreCase(followUpType)),
                (chunk, serviceRequestBundle) -> applyPreferredServiceRequests(followUpByMemberId,
                        serviceRequestBundle, followUpType));
        enrichReferralSiteNames(followUpByMemberId);
    }

    /** One {@code ServiceRequest?performer=} search (all pages) for a chunk of members. */
    private Bundle fetchServiceRequestsByPerformers(List<String> memberIds, String logPrefix) {
        return fetchServiceRequestsByPerformers(memberIds, logPrefix, false);
    }

    /**
     * Same search, optionally limited to NCD requests so FHIR does not return ANC, childhood-visit, family
     * planning, ... requests that the SCREENED follow-up list discards anyway.
     */
    private Bundle fetchServiceRequestsByPerformers(List<String> memberIds, String logPrefix, boolean ncdOnly) {
        String performers = memberIds.stream()
                .map(memberId -> StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                        Constants.FORWARD_SLASH, memberId))
                .collect(Collectors.joining(Constants.COMMA));
        String serviceRequestUrl = String.format(Constants.SERVICE_REQUEST_PERFORMER_QUERY, performers);
        if (ncdOnly) {
            serviceRequestUrl = StringUtil.concatString(serviceRequestUrl, ncdEncounterTypeFilter());
        }
        Logger.logDebug(StringUtil.concatString(logPrefix, RestApiUtil.redactQueryValues(serviceRequestUrl)));
        return followUpFhirGetAllPages(serviceRequestUrl);
    }

    private void applyPreferredServiceRequests(Map<String, FollowUpListDTO> followUpByMemberId,
            Bundle serviceRequestBundle, String followUpType) {
        if (Objects.isNull(serviceRequestBundle) || Objects.isNull(serviceRequestBundle.getEntry())) {
            return;
        }
        Map<String, ServiceRequest> bestServiceRequestByMember = new HashMap<>();
        serviceRequestBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(ServiceRequest.class::isInstance)
                .map(ServiceRequest.class::cast)
                .forEach(serviceRequest -> {
                    if (isIgnoredForScreenedFollowUp(serviceRequest, followUpType)) {
                        return;
                    }
                    String memberId = extractMemberIdFromServiceRequest(serviceRequest);
                    if (Objects.isNull(memberId) || !followUpByMemberId.containsKey(memberId)) {
                        return;
                    }
                    ServiceRequest existing = bestServiceRequestByMember.get(memberId);
                    if (Objects.isNull(existing)
                            || isPreferredServiceRequest(serviceRequest, existing, followUpType)) {
                        bestServiceRequestByMember.put(memberId, serviceRequest);
                    }
                });
        bestServiceRequestByMember.forEach((memberId, serviceRequest) ->
                applyServiceRequestToFollowUp(serviceRequest, followUpByMemberId.get(memberId)));
    }

    private void enrichReferralSiteNames(Map<String, FollowUpListDTO> followUpByMemberId) {
        List<String> organizationIds = followUpByMemberId.values().stream()
                .map(FollowUpListDTO::getReferredSite)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();
        if (organizationIds.isEmpty()) {
            return;
        }

        Bundle organizationBundle = followUpFhirGetAllPages(String.format(Constants.ORGANIZATION_PARAMS,
                String.join(Constants.COMMA, organizationIds)));
        if (Objects.isNull(organizationBundle.getEntry()) || organizationBundle.getEntry().isEmpty()) {
            return;
        }

        Map<String, String> organizationNameById = new HashMap<>();
        organizationBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Organization.class::isInstance)
                .map(Organization.class::cast)
                .forEach(organization -> {
                    if (StringUtils.isNotBlank(organization.getName())) {
                        organizationNameById.put(organization.getIdElement().getIdPart(), organization.getName());
                    }
                });

        followUpByMemberId.values().forEach(followUp -> {
            if (StringUtils.isNotBlank(followUp.getReferredSite())) {
                String organizationName = organizationNameById.get(followUp.getReferredSite());
                if (StringUtils.isNotBlank(organizationName)) {
                    followUp.setReferredSite(organizationName);
                }
            }
        });
    }

    private boolean isPreferredServiceRequest(ServiceRequest candidate, ServiceRequest current, String followUpType) {
        if (StringUtils.isBlank(followUpType)) {
            return true;
        }
        boolean candidateMatches = isServiceRequestMatchingFollowUpType(candidate, followUpType);
        boolean currentMatches = isServiceRequestMatchingFollowUpType(current, followUpType);
        if (candidateMatches && !currentMatches) {
            return true;
        }
        if (!candidateMatches && currentMatches) {
            return false;
        }
        Date candidateDate = candidate.getAuthoredOn();
        Date currentDate = current.getAuthoredOn();
        if (Objects.nonNull(candidateDate) && Objects.nonNull(currentDate)) {
            return candidateDate.after(currentDate);
        }
        return Objects.isNull(currentDate);
    }

    private void applyServiceRequestToFollowUp(ServiceRequest serviceRequest, FollowUpListDTO followUp) {
        if (Objects.isNull(followUp)) {
            return;
        }

        followUp.setServiceRequestId(serviceRequest.getIdElement().getIdPart());
        followUp.setScreeningDateTime(serviceRequest.getAuthoredOn());
        followUp.setCreatedAt(serviceRequest.getAuthoredOn());
        if (serviceRequest.hasOccurrenceDateTimeType()) {
            followUp.setNextMedicalReviewDate(serviceRequest.getOccurrenceDateTimeType().getValue());
            followUp.setAssessmentDate(serviceRequest.getOccurrenceDateTimeType().getValue());
        }
        if (StringUtils.isNotBlank(serviceRequest.getPatientInstruction())) {
            followUp.setReferredReasons(parseReferredReasons(serviceRequest.getPatientInstruction()));
        }
        followUp.setReferAssessment(ServiceRequest.ServiceRequestStatus.ACTIVE.equals(serviceRequest.getStatus()));
        String referralFacilityType = extractReferralFacilityType(serviceRequest);
        if (StringUtils.isNotBlank(referralFacilityType)) {
            followUp.setReferredSite(referralFacilityType);
        } else {
            followUp.setReferredSite(extractReferredSiteId(serviceRequest));
        }
        String encounterId = extractEncounterIdFromServiceRequest(serviceRequest);
        if (StringUtils.isNotBlank(encounterId)) {
            followUp.setEncounterId(encounterId);
            followUp.setScreeningLogId(parseLongSafely(encounterId));
        }

        Logger.logDebug(StringUtil.concatString("[getFollowUpListByUnionIds] ServiceRequest id=",
                serviceRequest.getIdElement().getIdPart(), " memberId=", followUp.getMemberId()));
    }

    private List<String> parseReferredReasons(String patientInstruction) {
        if (StringUtils.isBlank(patientInstruction)) {
            return List.of();
        }
        if (patientInstruction.contains(Constants.FORWARD_SLASH)) {
            return Arrays.stream(patientInstruction.split(Constants.FORWARD_SLASH))
                    .map(String::trim)
                    .filter(StringUtils::isNotBlank)
                    .toList();
        }
        return List.of(patientInstruction.trim());
    }

    private String extractReferralFacilityType(ServiceRequest serviceRequest) {
        if (Objects.isNull(serviceRequest.getIdentifier())) {
            return null;
        }
        return serviceRequest.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.REFERRAL_FACILITY_TYPE_SYSTEM_URL
                        .equals(identifier.getSystem()))
                .map(Identifier::getValue)
                .filter(StringUtils::isNotBlank)
                .findFirst()
                .orElse(null);
    }

    private void enrichFollowUpListWithPatients(Map<String, FollowUpListDTO> followUpByMemberId) {
        // patientId is read here on the request thread, so the parallel fetch never touches a DTO.
        List<FollowUpPatientLookup> withPatientId = followUpByMemberId.values().stream()
                .filter(dto -> StringUtils.isNotBlank(dto.getPatientId()))
                .map(dto -> new FollowUpPatientLookup(dto.getPatientId(), dto))
                .toList();
        fetchChunksThenApply(withPatientId, this::fetchPatientsForChunk, this::applyPatientDetailsFromChunk);
    }

    /** A follow-up row and its patient id, captured before the parallel Patient fetch. */
    private record FollowUpPatientLookup(String patientId, FollowUpListDTO followUp) {
    }

    /**
     * Batches the per-member Patient lookup into a single FHIR identifier-OR search per chunk
     * instead of one HTTP round-trip per member (previously an N+1 call pattern).
     */
    private Bundle fetchPatientsForChunk(List<FollowUpPatientLookup> chunk) {
        Set<String> patientIds = new HashSet<>();
        chunk.forEach(lookup -> patientIds.add(lookup.patientId()));
        String identifiers = patientIds.stream()
                .map(patientId -> StringUtil.concatString(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL,
                        Constants.VERTICAL_BAR, patientId))
                .collect(Collectors.joining(Constants.COMMA));
        return followUpFhirGetAllPages(String.format(Constants.GET_PATIENTS_BY_IDENTIFIERS, identifiers));
    }

    private void applyPatientDetailsFromChunk(List<FollowUpPatientLookup> chunk, Bundle patientBundle) {
        Map<String, FollowUpListDTO> followUpByPatientId = new HashMap<>();
        chunk.forEach(lookup -> followUpByPatientId.putIfAbsent(lookup.patientId(), lookup.followUp()));
        if (Objects.isNull(patientBundle) || Objects.isNull(patientBundle.getEntry())) {
            return;
        }
        patientBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Patient.class::isInstance)
                .map(Patient.class::cast)
                .forEach(patient -> {
                    String patientId = extractPatientIdIdentifier(patient);
                    FollowUpListDTO followUp = followUpByPatientId.get(patientId);
                    if (Objects.isNull(followUp)) {
                        return;
                    }
                    PatientDetailsDTO patientDetails = patientConverter.convertToPatientDetails(patient,
                            new PatientDetailsDTO());
                    applyPatientDetailsToFollowUp(followUp, patientDetails, patient);
                });
    }

    private String extractPatientIdIdentifier(Patient patient) {
        if (Objects.isNull(patient.getIdentifier())) {
            return null;
        }
        return patient.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL.equals(identifier.getSystem()))
                .map(Identifier::getValue)
                .filter(StringUtils::isNotBlank)
                .findFirst()
                .orElse(null);
    }

    private void applyPatientDetailsToFollowUp(FollowUpListDTO followUp, PatientDetailsDTO patientDetails,
            Patient patient) {
        applyPatientReferenceAndEnrollment(followUp, patient);
        applyRiskAndDiagnosisDetails(followUp, patientDetails);
        applyIdentityDetails(followUp, patientDetails);
    }

    private void applyPatientReferenceAndEnrollment(FollowUpListDTO followUp, Patient patient) {
        if (Objects.isNull(patient)) {
            return;
        }
        if (Objects.nonNull(patient.getIdElement())) {
            followUp.setPatientReference(patient.getIdElement().getIdPart());
        }
        if (Objects.nonNull(patient.getExtension())) {
            patient.getExtension().stream()
                    .filter(extension -> Constants.EXTENSION_ENROLLMENT_URL.equals(extension.getUrl()))
                    .filter(extension -> extension.getValue() instanceof DateTimeType)
                    .map(extension -> ((DateTimeType) extension.getValue()).getValue())
                    .findFirst()
                    .ifPresent(followUp::setEnrollmentAt);
        }
    }

    private void applyRiskAndDiagnosisDetails(FollowUpListDTO followUp, PatientDetailsDTO patientDetails) {
        if (Objects.nonNull(patientDetails.getCvdRiskLevel())) {
            followUp.setCvdRiskLevel(patientDetails.getCvdRiskLevel());
        }
        if (Objects.nonNull(patientDetails.getCvdRiskScore())) {
            followUp.setCvdRiskScore(patientDetails.getCvdRiskScore());
        }
        // riskStatus for nurse follow-up filters is computed from BP/glucose vitals
        // (high / low / normal), not from Patient riskLevel.
        if (Objects.nonNull(patientDetails.getIsReferred())) {
            followUp.setReferAssessment(patientDetails.getIsReferred());
        }
        if (Objects.nonNull(patientDetails.getPatientConfirmDiagnosis())
                && !patientDetails.getPatientConfirmDiagnosis().isEmpty()) {
            followUp.setComorbidities(patientDetails.getPatientConfirmDiagnosis());
        }
    }

    private void applyIdentityDetails(FollowUpListDTO followUp, PatientDetailsDTO patientDetails) {
        if (Objects.nonNull(patientDetails.getIdentityType()) && Objects.isNull(followUp.getIdentityType())) {
            followUp.setIdentityType(patientDetails.getIdentityType());
        }
        if (Objects.nonNull(patientDetails.getIdentityValue())) {
            if (Objects.isNull(followUp.getIdentityValue())) {
                followUp.setIdentityValue(patientDetails.getIdentityValue());
            }
            if (Objects.isNull(followUp.getNationalId())) {
                followUp.setNationalId(patientDetails.getIdentityValue());
            }
        }
        if (StringUtils.isNotBlank(followUp.getIdentityValue()) && StringUtils.isBlank(followUp.getIdentityType())) {
            followUp.setIdentityType(FhirConstants.NATIONAL_ID);
        }
    }

    private boolean isServiceRequestMatchingFollowUpType(ServiceRequest serviceRequest, String followUpType) {
        if (StringUtils.isBlank(followUpType)) {
            return true;
        }
        String patientStatus = serviceRequest.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem()))
                .map(Identifier::getValue)
                .findFirst()
                .orElse(null);
        if (FhirConstants.SCREENED.equalsIgnoreCase(followUpType)) {
            Logger.logInfo(StringUtil.concatString("[getFollowUpListByUnionIds] patientStatus=", patientStatus,
                    " screened=", String.valueOf(FhirConstants.SCREENED.equalsIgnoreCase(patientStatus)),
                    " referred=", String.valueOf(Constants.REFERRED.equalsIgnoreCase(patientStatus))));
            return isNcdEncounterType(serviceRequest)
                    && StringUtils.isNotBlank(patientStatus)
                    && (FhirConstants.SCREENED.equalsIgnoreCase(patientStatus)
                    || Constants.REFERRED.equalsIgnoreCase(patientStatus));
        }
        if (Constants.REFERRED.equalsIgnoreCase(followUpType)) {
            return Constants.REFERRED.equalsIgnoreCase(patientStatus)
                    && isNcdTicketCategory(serviceRequest)
                    && ServiceRequest.ServiceRequestStatus.ACTIVE.equals(serviceRequest.getStatus());
        }
        return StringUtils.isNotBlank(patientStatus) && followUpType.equalsIgnoreCase(patientStatus);
    }

    /**
     * True when the ServiceRequest belongs to the NCD programme. Other programmes (ANC, childhood visit,
     * family planning, PNC, cataract, ...) stamp their own {@code encounter-type} and must not appear in
     * the NCD SCREENED follow-up list. A request with no {@code encounter-type} is treated as NCD
     * (legacy tickets), matching the report ETL's {@code is_ncd_service_request}.
     */
    private boolean isNcdEncounterType(ServiceRequest serviceRequest) {
        if (Objects.isNull(serviceRequest.getIdentifier())) {
            return true;
        }
        String encounterType = serviceRequest.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL.equals(identifier.getSystem()))
                .map(Identifier::getValue)
                .findFirst()
                .orElse(null);
        return StringUtils.isBlank(encounterType) || Constants.NCD.equalsIgnoreCase(encounterType.trim());
    }

    /**
     * SCREENED lists NCD screenings only: a non-NCD ServiceRequest (ANC, childhood visit, family planning,
     * cataract, ...) is dropped before the per-member pick, so a member whose only requests are non-NCD
     * has no screening request and is removed by {@link #isEligibleForScreenedFollowUp}.
     */
    private boolean isIgnoredForScreenedFollowUp(ServiceRequest serviceRequest, String followUpType) {
        return FhirConstants.SCREENED.equalsIgnoreCase(followUpType) && !isNcdEncounterType(serviceRequest);
    }

    /** {@code &identifier=<encounter-type system>|NCD}: the FHIR-side twin of {@link #isNcdEncounterType}. */
    private String ncdEncounterTypeFilter() {
        return String.format(Constants.IDENTIFIER_QUERY, StringUtil.concatString(
                FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, Constants.VERTICAL_BAR, Constants.NCD));
    }

    private boolean isNcdTicketCategory(ServiceRequest serviceRequest) {
        if (Objects.isNull(serviceRequest.getIdentifier())) {
            return false;
        }
        return serviceRequest.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.TICKET_CATEGORY_SYSTEM_URL.equals(identifier.getSystem()))
                .map(Identifier::getValue)
                .anyMatch(Constants.NCD::equalsIgnoreCase);
    }

    private String extractMemberIdFromServiceRequest(ServiceRequest serviceRequest) {
        if (Objects.isNull(serviceRequest.getPerformer())) {
            return null;
        }
        return serviceRequest.getPerformer().stream()
                .map(Reference::getReference)
                .filter(Objects::nonNull)
                .filter(reference -> reference.contains(String.valueOf(ResourceType.RelatedPerson)))
                .map(reference -> reference.split(Constants.FORWARD_SLASH)[Constants.ONE])
                .findFirst()
                .orElse(null);
    }

    private String extractReferredSiteId(ServiceRequest serviceRequest) {
        if (Objects.isNull(serviceRequest.getPerformer())) {
            return null;
        }
        return serviceRequest.getPerformer().stream()
                .map(Reference::getReference)
                .filter(Objects::nonNull)
                .filter(reference -> reference.contains(String.valueOf(ResourceType.Organization)))
                .map(reference -> reference.split(Constants.FORWARD_SLASH)[Constants.ONE])
                .findFirst()
                .orElse(null);
    }

    private String extractEncounterIdFromServiceRequest(ServiceRequest serviceRequest) {
        if (serviceRequest.hasEncounter() && serviceRequest.getEncounter().hasReference()) {
            return fhirUtils.getIdFromReference(serviceRequest.getEncounter().getReference());
        }
        return null;
    }

    private String buildAddress(String subVillage, String village) {
        if (StringUtils.isNotBlank(subVillage) && StringUtils.isNotBlank(village)) {
            return StringUtil.concatString(subVillage, Constants.COMMA, Constants.EMPTY_SPACE, village);
        }
        if (StringUtils.isNotBlank(subVillage)) {
            return subVillage;
        }
        return village;
    }

    private void mergeObservationsFromBundle(Bundle obsBundle, Map<String, List<Observation>> result) {
        if (obsBundle == null || obsBundle.getEntry() == null) {
            return;
        }
        for (Bundle.BundleEntryComponent entry : obsBundle.getEntry()) {
            if (entry.getResource() instanceof Observation observation
                    && observation.hasEncounter()
                    && observation.getEncounter().hasReference()) {
                String encId = fhirUtils.getIdFromReference(observation.getEncounter().getReference());
                if (StringUtils.isNotBlank(encId)) {
                    result.computeIfAbsent(encId, k -> new ArrayList<>()).add(observation);
                }
            }
        }
    }

    /**
     * Sets {@code riskStatus} and CVD fields from Observations on each member's latest vitals
     * Encounter — the later of community/clinical assessment types ({@code assessment}, {@code NCD})
     * or {@code ncdmedicalreview} by {@code period.start}. Ticket/ServiceRequest {@code encounterId}
     * is left unchanged for call-register matching; when no candidate exists, falls back to that
     * encounterId.
     * <p>
     * Community offline NCD assessments stamp encounter-type {@code NCD} (not {@code assessment}),
     * so both types must be considered.
     */
    private void enrichFollowUpListWithCvdRiskFromEncounters(Map<String, FollowUpListDTO> followUpByMemberId) {
        Map<String, String> vitalsEncounterIdByMemberId = new HashMap<>();
        resolveLatestVitalsEncounterIds(followUpByMemberId, vitalsEncounterIdByMemberId);
        List<String> encounterIds = vitalsEncounterIdByMemberId.values().stream()
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();
        if (!encounterIds.isEmpty()) {
            applyCvdRiskFromEncounterChunks(followUpByMemberId, vitalsEncounterIdByMemberId, encounterIds);
        }
        applyDefaultRiskFields(followUpByMemberId);
    }

    /**
     * Resolves the Encounter id to use for riskStatus/CVD/patientType: later of latest assessment /
     * community NCD / ncdmedicalreview per member, else the follow-up's existing {@code encounterId}.
     */
    private void resolveLatestVitalsEncounterIds(Map<String, FollowUpListDTO> followUpByMemberId,
            Map<String, String> vitalsEncounterIdByMemberId) {
        if (followUpByMemberId.isEmpty()) {
            return;
        }
        List<String> memberIds = new ArrayList<>(followUpByMemberId.keySet());
        fetchChunksThenApply(memberIds, this::fetchLatestVitalsCandidateEncountersByMemberId,
                (chunk, latestVitalsByMemberId) -> chunk.forEach(memberId -> putResolvedVitalsEncounterId(
                        vitalsEncounterIdByMemberId, followUpByMemberId, latestVitalsByMemberId, memberId)));
    }

    /**
     * Resolves one member's vitals Encounter id from the latest candidate map, falling back to the
     * follow-up's existing {@code encounterId} when absent.
     */
    private void putResolvedVitalsEncounterId(Map<String, String> idResult,
            Map<String, FollowUpListDTO> followUpByMemberId,
            Map<String, Encounter> latestVitalsByMemberId, String memberId) {
        Encounter latest = latestVitalsByMemberId.get(memberId);
        String vitalsEncounterId = Objects.nonNull(latest) && Objects.nonNull(latest.getIdElement())
                ? latest.getIdElement().getIdPart() : null;
        if (StringUtils.isBlank(vitalsEncounterId)) {
            FollowUpListDTO followUp = followUpByMemberId.get(memberId);
            if (Objects.nonNull(followUp)) {
                vitalsEncounterId = followUp.getEncounterId();
            }
        }
        if (StringUtils.isNotBlank(vitalsEncounterId)) {
            idResult.put(memberId, vitalsEncounterId);
        }
    }

    /**
     * Fetches the latest Encounter per member across assessment-family and ncdmedicalreview types.
     */
    private Map<String, Encounter> fetchLatestVitalsCandidateEncountersByMemberId(List<String> memberIds) {
        Map<String, Encounter> latestByMemberId = new HashMap<>();
        for (String encounterType : FOLLOW_UP_VITALS_ENCOUNTER_TYPES) {
            Map<String, Encounter> latestOfType = fetchLatestEncountersByMemberId(memberIds, encounterType);
            latestOfType.forEach((memberId, encounter) ->
                    latestByMemberId.merge(memberId, encounter, this::pickLaterEncounter));
        }
        return latestByMemberId;
    }

    /**
     * Returns the Encounter with the later {@code period.start}; nulls lose to non-null.
     */
    private Encounter pickLaterEncounter(Encounter first, Encounter second) {
        if (Objects.isNull(first)) {
            return second;
        }
        if (Objects.isNull(second)) {
            return first;
        }
        return isLaterNcdMedicalReview(second, first) ? second : first;
    }

    private void applyCvdRiskFromEncounterChunks(Map<String, FollowUpListDTO> followUpByMemberId,
            Map<String, String> vitalsEncounterIdByMemberId, List<String> encounterIds) {
        fetchChunksThenApply(encounterIds, this::fetchObservationsByEncounterIds,
                (chunk, observationsByEncounter) -> followUpByMemberId.forEach((memberId, followUp) ->
                        applyCvdRiskForEncounterObservations(followUp, observationsByEncounter,
                                vitalsEncounterIdByMemberId.get(memberId))));
    }

    private Map<String, List<Observation>> fetchObservationsByEncounterIds(List<String> encounterIds) {
        String encounterRefs = encounterIds.stream()
                .map(id -> StringUtil.concatString(String.valueOf(ResourceType.Encounter),
                        Constants.FORWARD_SLASH, id))
                .collect(Collectors.joining(Constants.COMMA));
        Bundle observationBundle = followUpFhirGetAllPages(
                String.format(Constants.GET_OBSERVATION_BY_ENCOUNTER_REFS, encounterRefs));
        Map<String, List<Observation>> observationsByEncounter = new HashMap<>();
        mergeObservationsFromBundle(observationBundle, observationsByEncounter);
        return observationsByEncounter;
    }

    private void applyCvdRiskForEncounterObservations(FollowUpListDTO followUp,
            Map<String, List<Observation>> observationsByEncounter, String vitalsEncounterId) {
        if (Objects.isNull(followUp) || StringUtils.isBlank(vitalsEncounterId)) {
            return;
        }
        List<Observation> observations = observationsByEncounter.get(vitalsEncounterId);
        if (Objects.isNull(observations) || observations.isEmpty()) {
            return;
        }
        // Overwrite ticket/patient CVD so riskStatus and cvdRisk reflect the latest vitals encounter.
        followUp.setCvdRiskScore(null);
        followUp.setCvdRiskLevel(null);
        followUp.setRiskStatus(null);
        followUp.setCrisisLastReading(null);
        applyCvdRiskFromObservations(followUp, observations);
        applyComputedRiskStatusFromObservations(followUp, observations);
    }

    private void applyDefaultRiskFields(Map<String, FollowUpListDTO> followUpByMemberId) {
        followUpByMemberId.values().forEach(followUp -> {
            if (StringUtils.isBlank(followUp.getRiskStatus())) {
                followUp.setRiskStatus(Constants.RISK_STATUS_NORMAL);
            }
            if (Objects.isNull(followUp.getCrisisLastReading())) {
                followUp.setCrisisLastReading(Boolean.FALSE);
            }
        });
    }

    private boolean hasPatientTypeFilter(PatientRequestDTO request) {
        return Objects.nonNull(request)
                && Objects.nonNull(request.getPatientFilter())
                && StringUtils.isNotBlank(request.getPatientFilter().getPatientType());
    }

    private boolean hasRedRiskPatientTypeFilter(PatientRequestDTO request) {
        return hasPatientTypeFilter(request)
                && Constants.PATIENT_TYPE_RED_RISK.equals(
                normalizePatientType(request.getPatientFilter().getPatientType()));
    }

    /**
     * Loads Missed Visit / LTF Red Risk compound-path inputs: NCD medical-review visit count,
     * earliest medical-review date (tenure), and hasSymptoms when not already set.
     * OVERDUE only needs crisis last-reading (already set from encounter Observations).
     */
    private void enrichFollowUpListWithRedRiskDetails(Map<String, FollowUpListDTO> followUpByMemberId,
            PatientRequestDTO request) {
        if (followUpByMemberId.isEmpty() || !hasRedRiskPatientTypeFilter(request)) {
            return;
        }
        FollowUpType followUpType = FollowUpType.from(request.getFollowUpType());
        if (Objects.isNull(followUpType) || !followUpType.isTeleSupport()) {
            return;
        }
        if (FollowUpType.OVERDUE == followUpType) {
            return;
        }
        List<String> memberIds = new ArrayList<>(followUpByMemberId.keySet());
        fetchChunksThenApply(memberIds, this::fetchRedRiskNcdReviewEncounters,
                (chunk, bundle) -> applyRedRiskEncounterMetadataFromChunk(followUpByMemberId, chunk, bundle));
    }

    private Bundle fetchRedRiskNcdReviewEncounters(List<String> memberIds) {
        String participantRefs = memberIds.stream()
                .map(memberId -> StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                        Constants.FORWARD_SLASH, memberId))
                .collect(Collectors.joining(Constants.COMMA));
        // Fetch enough history to count visits and resolve the earliest medical-review date.
        String url = String.format(Constants.GET_NCD_MEDICAL_REVIEW_ENCOUNTERS_BY_PARTICIPANTS,
                participantRefs, FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL,
                Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE, Math.max(memberIds.size() * 20, 50));
        Logger.logDebug(StringUtil.concatString(
                "[getFollowUpListByUnionIds] Red Risk NCD Encounter FHIR GET -> ", RestApiUtil.redactQueryValues(url)));
        return followUpFhirGet(url);
    }

    private void applyRedRiskEncounterMetadataFromChunk(Map<String, FollowUpListDTO> followUpByMemberId,
            List<String> memberIds, Bundle bundle) {
        if (Objects.isNull(bundle) || Objects.isNull(bundle.getEntry())) {
            return;
        }

        Map<String, Integer> visitCountByMemberId = new HashMap<>();
        Map<String, Date> firstMedicalReviewByMemberId = new HashMap<>();
        Map<String, Boolean> hasSymptomsByMemberId = new HashMap<>();

        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Encounter.class::isInstance)
                .map(Encounter.class::cast)
                .forEach(encounter -> accumulateRedRiskEncounterMetadata(encounter, followUpByMemberId,
                        visitCountByMemberId, firstMedicalReviewByMemberId, hasSymptomsByMemberId));

        memberIds.forEach(memberId -> applyRedRiskMetadataToFollowUp(followUpByMemberId.get(memberId),
                memberId, visitCountByMemberId, firstMedicalReviewByMemberId, hasSymptomsByMemberId));
    }

    private void accumulateRedRiskEncounterMetadata(Encounter encounter,
            Map<String, FollowUpListDTO> followUpByMemberId,
            Map<String, Integer> visitCountByMemberId,
            Map<String, Date> firstMedicalReviewByMemberId,
            Map<String, Boolean> hasSymptomsByMemberId) {
        String memberId = extractRelatedPersonId(encounter);
        if (StringUtils.isBlank(memberId) || !followUpByMemberId.containsKey(memberId)) {
            return;
        }
        visitCountByMemberId.merge(memberId, 1, Integer::sum);
        if (encounter.hasPeriod() && encounter.getPeriod().hasStart()) {
            Date start = encounter.getPeriod().getStart();
            firstMedicalReviewByMemberId.merge(memberId, start,
                    (existing, candidate) -> candidate.before(existing) ? candidate : existing);
        }
        // Bundle is sorted by -date; first time we see a member is the latest encounter.
        if (!hasSymptomsByMemberId.containsKey(memberId)) {
            extractNcdHasSymptoms(encounter)
                    .map(Boolean::parseBoolean)
                    .ifPresent(value -> hasSymptomsByMemberId.put(memberId, value));
        }
    }

    private void applyRedRiskMetadataToFollowUp(FollowUpListDTO followUp, String memberId,
            Map<String, Integer> visitCountByMemberId,
            Map<String, Date> firstMedicalReviewByMemberId,
            Map<String, Boolean> hasSymptomsByMemberId) {
        if (Objects.isNull(followUp)) {
            return;
        }
        followUp.setNcdMedicalReviewCount(visitCountByMemberId.getOrDefault(memberId, Constants.ZERO));
        Date firstMedicalReviewDate = firstMedicalReviewByMemberId.get(memberId);
        if (Objects.nonNull(firstMedicalReviewDate)) {
            followUp.setFirstMedicalReviewDate(firstMedicalReviewDate);
        }
        if (Objects.isNull(followUp.getHasSymptoms()) && hasSymptomsByMemberId.containsKey(memberId)) {
            followUp.setHasSymptoms(hasSymptomsByMemberId.get(memberId));
        }
    }

    private boolean hasCvdRiskFilter(PatientRequestDTO request) {
        return Objects.nonNull(request)
                && Objects.nonNull(request.getPatientFilter())
                && StringUtils.isNotBlank(request.getPatientFilter().getCvdRisk());
    }

    private boolean hasDiagnosisTypeFilter(PatientRequestDTO request) {
        return Objects.nonNull(request)
                && Objects.nonNull(request.getPatientFilter())
                && StringUtils.isNotBlank(request.getPatientFilter().getDiagnosisType());
    }

    /**
     * Loads CVD risk from each member's latest assessment Observations (BP components and/or
     * standalone {@code vitals-type|cvdRisk*} Observations) when a cvdRisk filter is present and
     * encounter-based enrichment left score/level blank. Fallback for tele-support tabs.
     */
    private void enrichFollowUpListWithLatestAssessmentCvd(Map<String, FollowUpListDTO> followUpByMemberId,
            PatientRequestDTO request) {
        if (followUpByMemberId.isEmpty()
                || (!hasCvdRiskFilter(request) && !hasRedRiskPatientTypeFilter(request))) {
            return;
        }
        List<String> memberIdsNeedingCvd = followUpByMemberId.entrySet().stream()
                .filter(entry -> Objects.nonNull(entry.getValue())
                        && (StringUtils.isBlank(entry.getValue().getCvdRiskScore())
                        || StringUtils.isBlank(entry.getValue().getCvdRiskLevel())))
                .map(Map.Entry::getKey)
                .toList();
        if (memberIdsNeedingCvd.isEmpty()) {
            return;
        }
        fetchChunksThenApply(memberIdsNeedingCvd, this::fetchLatestAssessmentCvdObservations,
                (chunk, bundle) -> applyLatestAssessmentCvdFromChunk(followUpByMemberId, bundle));
    }

    private Bundle fetchLatestAssessmentCvdObservations(List<String> memberIds) {
        String performerRefs = memberIds.stream()
                .map(memberId -> StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                        Constants.FORWARD_SLASH, memberId))
                .collect(Collectors.joining(Constants.COMMA));
        String identifierTokens = buildCvdObservationIdentifierTokens();
        String url = String.format(Constants.GET_CVD_OBSERVATIONS_BY_PERFORMERS, identifierTokens,
                performerRefs, Math.max(memberIds.size() * 5, 25));
        Logger.logDebug(StringUtil.concatString("[getFollowUpListByUnionIds] CVD Observation FHIR GET -> ",
                RestApiUtil.redactQueryValues(url)));
        return followUpFhirGet(url);
    }

    private void applyLatestAssessmentCvdFromChunk(Map<String, FollowUpListDTO> followUpByMemberId,
            Bundle bundle) {
        if (Objects.isNull(bundle) || Objects.isNull(bundle.getEntry())) {
            return;
        }
        // Results are sorted by -_lastUpdated; apply first non-blank score/level per member.
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Observation.class::isInstance)
                .map(Observation.class::cast)
                .forEach(observation -> {
                    String memberId = extractObservationRelatedPersonId(observation);
                    if (StringUtils.isBlank(memberId)) {
                        return;
                    }
                    FollowUpListDTO followUp = followUpByMemberId.get(memberId);
                    if (Objects.isNull(followUp)) {
                        return;
                    }
                    applyCvdRiskFromObservations(followUp, List.of(observation));
                });
    }

    private String buildCvdObservationIdentifierTokens() {
        return String.join(Constants.COMMA,
                StringUtil.concatString(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                        Constants.VERTICAL_BAR, Constants.OBSERVATION_BLOOD_PRESSURE),
                StringUtil.concatString(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                        Constants.VERTICAL_BAR, Constants.OBSERVATION_VITAL_SIGNS),
                StringUtil.concatString(FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL,
                        Constants.VERTICAL_BAR, Constants.CVD_RISK_SCORE),
                StringUtil.concatString(FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL,
                        Constants.VERTICAL_BAR, Constants.CVD_RISK_LEVEL),
                StringUtil.concatString(FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL,
                        Constants.VERTICAL_BAR, Constants.BP));
    }

    private String extractObservationRelatedPersonId(Observation observation) {
        if (Objects.isNull(observation.getPerformer()) || observation.getPerformer().isEmpty()) {
            return null;
        }
        return observation.getPerformer().stream()
                .map(Reference::getReference)
                .filter(StringUtils::isNotBlank)
                .filter(reference -> reference.contains(String.valueOf(ResourceType.RelatedPerson)))
                .map(reference -> fhirUtils.getIdFromReference(reference))
                .filter(StringUtils::isNotBlank)
                .findFirst()
                .orElse(null);
    }

    /**
     * Loads active Diabetes/Hypertension Conditions from confirm-diagnosis/update
     * ({@code patient-diagnosis-status}) when a diagnosisType filter is present.
     */
    private void enrichFollowUpListWithConfirmDiagnosis(Map<String, FollowUpListDTO> followUpByMemberId,
            PatientRequestDTO request) {
        if (followUpByMemberId.isEmpty() || !hasDiagnosisTypeFilter(request)) {
            return;
        }
        List<String> patientReferences = followUpByMemberId.values().stream()
                .map(FollowUpListDTO::getPatientReference)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();
        if (patientReferences.isEmpty()) {
            return;
        }
        Map<String, Set<String>> diagnosisTypesByPatientRef = new HashMap<>();
        fetchChunksThenApply(patientReferences, this::fetchActiveNcdDiagnosisConditions,
                (chunk, bundle) -> mergeActiveNcdDiagnosisTypesFromChunk(bundle, diagnosisTypesByPatientRef));
        followUpByMemberId.values().forEach(followUp -> {
            if (Objects.isNull(followUp) || StringUtils.isBlank(followUp.getPatientReference())) {
                return;
            }
            Set<String> types = diagnosisTypesByPatientRef.getOrDefault(followUp.getPatientReference(), Set.of());
            followUp.setHasDiabetes(types.contains(Constants.DIABETES));
            followUp.setHasHypertension(types.contains(Constants.HYPERTENSION));
        });
    }

    private Bundle fetchActiveNcdDiagnosisConditions(List<String> patientReferences) {
        String patientRefs = buildPatientRefs(patientReferences);
        String url = String.format(Constants.GET_ACTIVE_NCD_DIAGNOSIS_CONDITIONS_BY_PATIENT_REFS, patientRefs,
                Constants.DIABETES, Constants.HYPERTENSION);
        Logger.logDebug(StringUtil.concatString("[getFollowUpListByUnionIds] Diagnosis Condition FHIR GET -> ",
                RestApiUtil.redactQueryValues(url)));
        return followUpFhirGetAllPages(url);
    }

    private void mergeActiveNcdDiagnosisTypesFromChunk(Bundle bundle,
            Map<String, Set<String>> diagnosisTypesByPatientRef) {
        if (Objects.isNull(bundle) || Objects.isNull(bundle.getEntry())) {
            return;
        }
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Condition.class::isInstance)
                .map(Condition.class::cast)
                .forEach(condition -> {
                    String patientRef = fhirUtils.getIdFromReference(condition.getSubject().getReference());
                    String diagnosisType = extractPatientStatusDiagnosisType(condition);
                    if (StringUtils.isBlank(patientRef) || StringUtils.isBlank(diagnosisType)) {
                        return;
                    }
                    diagnosisTypesByPatientRef
                            .computeIfAbsent(patientRef, ignored -> new HashSet<>())
                            .add(diagnosisType);
                });
    }

    private String extractPatientStatusDiagnosisType(Condition condition) {
        if (Objects.isNull(condition.getIdentifier()) || condition.getIdentifier().isEmpty()) {
            return null;
        }
        return condition.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.PATIENT_STATUS_DIAGNOSIS_SYSTEM_URL
                        .equals(identifier.getSystem())
                        || Constants.DIABETES.equalsIgnoreCase(identifier.getValue())
                        || Constants.HYPERTENSION.equalsIgnoreCase(identifier.getValue()))
                .map(Identifier::getValue)
                .filter(StringUtils::isNotBlank)
                .map(value -> {
                    if (Constants.DIABETES.equalsIgnoreCase(value)) {
                        return Constants.DIABETES;
                    }
                    if (Constants.HYPERTENSION.equalsIgnoreCase(value)) {
                        return Constants.HYPERTENSION;
                    }
                    return null;
                })
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    /**
     * Sets {@code encounterId} and {@code lastReviewDate} on tele-support follow-ups from each
     * member's latest {@code ncdmedicalreview} Encounter (sorted by -date in the FHIR query). The
     * Encounter's {@code period.start} is the date of the last review — the same source
     * {@code setLastReviewDate} uses on the patient-details path — and it decides which of
     * OVERDUE / MISSED_VISIT / LTF the member falls into.
     * <p>
     * {@code patientType} is set elsewhere ({@link #applyComputedRiskStatusFromObservations}) from
     * the patient's latest BP/BG reading captured by any user, on any visit type — not from this
     * NCD-review-specific Encounter.
     */
    private void enrichFollowUpListWithLatestNcdMedicalReviewEncounter(
            Map<String, FollowUpListDTO> followUpByMemberId) {
        if (followUpByMemberId.isEmpty()) {
            return;
        }
        List<String> memberIds = new ArrayList<>(followUpByMemberId.keySet());
        fetchChunksThenApply(memberIds, this::fetchLatestNcdMedicalReviewEncountersByMemberId,
                (chunk, latestEncounterByMemberId) -> chunk.forEach(memberId -> applyLatestNcdMedicalReview(
                        followUpByMemberId.get(memberId), latestEncounterByMemberId.get(memberId))));
    }

    private void applyLatestNcdMedicalReview(FollowUpListDTO followUp, Encounter encounter) {
        if (Objects.isNull(followUp) || Objects.isNull(encounter) || Objects.isNull(encounter.getIdElement())) {
            return;
        }
        String encounterId = encounter.getIdElement().getIdPart();
        if (StringUtils.isNotBlank(encounterId)) {
            followUp.setEncounterId(encounterId);
        }
        if (encounter.hasPeriod() && encounter.getPeriod().hasStart()) {
            followUp.setLastReviewDate(encounter.getPeriod().getStart());
        }
        extractNcdHasSymptoms(encounter)
                .map(Boolean::parseBoolean)
                .ifPresent(followUp::setHasSymptoms);
    }

    private Map<String, Encounter> fetchLatestNcdMedicalReviewEncountersByMemberId(List<String> memberIds) {
        return fetchLatestEncountersByMemberId(memberIds, Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE);
    }

    /**
     * Batch-fetches Encounters of the given type for RelatedPerson participants and keeps the
     * one with the latest {@code period.start} per member.
     */
    private Map<String, Encounter> fetchLatestEncountersByMemberId(List<String> memberIds, String encounterType) {
        Map<String, Encounter> result = new LinkedHashMap<>();
        if (memberIds.isEmpty() || StringUtils.isBlank(encounterType)) {
            return result;
        }
        String participantRefs = memberIds.stream()
                .map(memberId -> StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                        Constants.FORWARD_SLASH, memberId))
                .collect(Collectors.joining(Constants.COMMA));
        String url = String.format(Constants.GET_ENCOUNTERS_BY_TYPE_AND_PARTICIPANTS,
                participantRefs, FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL,
                encounterType, Math.max(memberIds.size() * 5, 25));
        Logger.logDebug(StringUtil.concatString("[getFollowUpListByUnionIds] Encounter type=", encounterType,
                " FHIR GET -> ", RestApiUtil.redactQueryValues(url)));
        Bundle bundle = followUpFhirGet(url);
        if (Objects.isNull(bundle) || Objects.isNull(bundle.getEntry())) {
            return result;
        }
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Encounter.class::isInstance)
                .map(Encounter.class::cast)
                .filter(encounter -> hasEncounterTypeIdentifier(encounter, encounterType))
                .forEach(encounter -> {
                    String memberId = extractRelatedPersonId(encounter);
                    if (StringUtils.isBlank(memberId)) {
                        return;
                    }
                    Encounter current = result.get(memberId);
                    if (Objects.isNull(current) || isLaterNcdMedicalReview(encounter, current)) {
                        result.put(memberId, encounter);
                    }
                });
        return result;
    }

    private boolean hasEncounterTypeIdentifier(Encounter encounter, String encounterType) {
        if (Objects.isNull(encounter) || !encounter.hasIdentifier() || StringUtils.isBlank(encounterType)) {
            return false;
        }
        return encounter.getIdentifier().stream()
                .anyMatch(identifier -> FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL.equals(identifier.getSystem())
                        && encounterType.equalsIgnoreCase(identifier.getValue()));
    }

    /**
     * OVERDUE / MISSED_VISIT / LTF: referredSite defaults to UHC, and becomes CC only when the
     * member's earliest "Prescribed Facility Update" ServiceRequest (created via
     * medical-review/update-prescribed-facility) was authored after their last medical review
     * encounter ({@code lastReviewDate}) — i.e. they were reassigned to a facility after going
     * overdue.
     */
    private void enrichFollowUpListWithPrescribedFacilityReferral(Map<String, FollowUpListDTO> followUpByMemberId) {
        followUpByMemberId.values().forEach(followUp -> followUp.setReferredSite(Constants.REFERRED_SITE_UHC));
        List<String> memberIds = new ArrayList<>(followUpByMemberId.keySet());
        Map<String, ServiceRequest> firstPrescribedFacilityRequestByMember = new HashMap<>();
        fetchChunksThenApply(memberIds,
                chunk -> fetchServiceRequestsByPerformers(chunk,
                        "[getFollowUpListByUnionIds] PrescribedFacility ServiceRequest FHIR GET -> "),
                (chunk, serviceRequestBundle) -> collectFirstPrescribedFacilityRequests(serviceRequestBundle,
                        followUpByMemberId, firstPrescribedFacilityRequestByMember));
        firstPrescribedFacilityRequestByMember.forEach((memberId, serviceRequest) ->
                markCcIfAfterLastReviewDate(serviceRequest, followUpByMemberId.get(memberId)));
    }

    private void collectFirstPrescribedFacilityRequests(Bundle serviceRequestBundle,
            Map<String, FollowUpListDTO> followUpByMemberId,
            Map<String, ServiceRequest> firstPrescribedFacilityRequestByMember) {
        if (Objects.isNull(serviceRequestBundle) || Objects.isNull(serviceRequestBundle.getEntry())) {
            return;
        }
        serviceRequestBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(ServiceRequest.class::isInstance)
                .map(ServiceRequest.class::cast)
                .filter(this::isPrescribedFacilityUpdateRequest)
                .forEach(serviceRequest -> {
                    String memberId = extractMemberIdFromServiceRequest(serviceRequest);
                    if (Objects.isNull(memberId) || !followUpByMemberId.containsKey(memberId)) {
                        return;
                    }
                    ServiceRequest existing = firstPrescribedFacilityRequestByMember.get(memberId);
                    if (Objects.isNull(existing) || isEarlierServiceRequest(serviceRequest, existing)) {
                        firstPrescribedFacilityRequestByMember.put(memberId, serviceRequest);
                    }
                });
    }

    private boolean isPrescribedFacilityUpdateRequest(ServiceRequest serviceRequest) {
        return serviceRequest.hasCode() && serviceRequest.getCode().hasText()
                && Constants.PRESCRIBED_FACILITY_UPDATE.equalsIgnoreCase(serviceRequest.getCode().getText());
    }

    /**
     * Returns every "Prescribed Facility Update" (down-referral) timestamp recorded for a member,
     * i.e. each {@code authoredOn} of a {@link ServiceRequest} created via
     * medical-review/update-prescribed-facility for the given member.
     *
     * @param memberId RelatedPerson FHIR id of the member
     * @return authoredOn dates of matching ServiceRequests, unsorted
     */
    @Override
    public List<Date> getPrescribedFacilityUpdateDates(String memberId) {
        String performer = StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                Constants.FORWARD_SLASH, memberId);
        String serviceRequestUrl = String.format(Constants.SERVICE_REQUEST_PERFORMER_QUERY, performer);
        Bundle serviceRequestBundle = followUpFhirGet(serviceRequestUrl);
        if (Objects.isNull(serviceRequestBundle.getEntry())) {
            return List.of();
        }
        return serviceRequestBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(ServiceRequest.class::isInstance)
                .map(ServiceRequest.class::cast)
                .filter(this::isPrescribedFacilityUpdateRequest)
                .map(ServiceRequest::getAuthoredOn)
                .filter(Objects::nonNull)
                .toList();
    }

    private boolean isEarlierServiceRequest(ServiceRequest candidate, ServiceRequest current) {
        Date candidateDate = candidate.getAuthoredOn();
        Date currentDate = current.getAuthoredOn();
        if (Objects.isNull(candidateDate)) {
            return false;
        }
        if (Objects.isNull(currentDate)) {
            return true;
        }
        return candidateDate.before(currentDate);
    }

    private void markCcIfAfterLastReviewDate(ServiceRequest serviceRequest, FollowUpListDTO followUp) {
        if (Objects.isNull(followUp) || Objects.isNull(followUp.getLastReviewDate())
                || Objects.isNull(serviceRequest.getAuthoredOn())) {
            return;
        }
        if (serviceRequest.getAuthoredOn().after(followUp.getLastReviewDate())) {
            followUp.setReferredSite(Constants.REFERRED_SITE_CC);
        }
    }

    /**
     * Picks the ncdmedicalreview Encounter with the latest {@code period.start} from a bundle.
     */
    private Encounter selectLatestNcdMedicalReviewEncounter(Bundle encounterBundle) {
        Encounter latest = null;
        for (Bundle.BundleEntryComponent entry : encounterBundle.getEntry()) {
            if (!(entry.getResource() instanceof Encounter encounter)) {
                continue;
            }
            if (Objects.isNull(latest) || isLaterNcdMedicalReview(encounter, latest)) {
                latest = encounter;
            }
        }
        return latest;
    }

    /**
     * {@code true} when {@code candidate}'s period.start is strictly after {@code current}'s.
     * Encounters without a period.start never displace one that has a date.
     */
    private boolean isLaterNcdMedicalReview(Encounter candidate, Encounter current) {
        Date candidateStart = candidate.hasPeriod() && candidate.getPeriod().hasStart()
                ? candidate.getPeriod().getStart() : null;
        Date currentStart = current.hasPeriod() && current.getPeriod().hasStart()
                ? current.getPeriod().getStart() : null;
        if (Objects.isNull(candidateStart)) {
            return false;
        }
        if (Objects.isNull(currentStart)) {
            return true;
        }
        return candidateStart.after(currentStart);
    }

    private void applyCvdRiskFromObservations(FollowUpListDTO followUp, List<Observation> observations) {
        for (Observation observation : observations) {
            applyCvdRiskFromVitalObservation(followUp, observation);
            applyCvdRiskFromObservationComponents(followUp, observation);
        }
    }

    /**
     * Computes nurse follow-up {@code riskStatus} from encounter BP/glucose/HbA1c
     * (high / low / normal). Missing vitals count as normal, not a stored Patient riskLevel.
     * <p>
     * Also computes, from the same BP/glucose values — captured by any user, on any visit type,
     * not just {@code ncdmedicalreview}:
     * <ul>
     * <li>{@code patientType} (Controlled/Uncontrolled) — {@code null} when there is no reading at
     * all, so the member is excluded from the Controlled/Uncontrolled filter rather than
     * defaulting into either bucket.
     * <li>{@code uncontrolledFromLatestReading}, the same Uncontrolled threshold check, exposed
     * separately for the Missed Visit / LTF Red Risk compound path
     * (see {@link #matchesRedRiskCompoundPath}).
     * </ul>
     */
    private void applyComputedRiskStatusFromObservations(FollowUpListDTO followUp,
            List<Observation> observations) {
        Double avgSystolic = null;
        Double avgDiastolic = null;
        Double glucoseValue = null;
        String glucoseType = null;

        for (Observation observation : observations) {
            Double[] bp = mergeBloodPressureFromObservation(observation);
            avgSystolic = preferNonNull(bp[0], avgSystolic);
            avgDiastolic = preferNonNull(bp[1], avgDiastolic);

            Double extractedGlucose = mergeGlucoseValueFromObservation(observation);
            glucoseValue = preferNonNull(extractedGlucose, glucoseValue);
            glucoseType = preferNonBlank(extractGlucoseTypeIfPresent(observation), glucoseType);
        }
        followUp.setRiskStatus(computeBpGlucoseRiskStatus(avgSystolic, avgDiastolic, glucoseValue, glucoseType));
        followUp.setCrisisLastReading(isCrisisLastReading(avgSystolic, avgDiastolic, glucoseValue));
        followUp.setUncontrolledFromLatestReading(
                isUncontrolledFromLatestReading(avgSystolic, avgDiastolic, glucoseValue, glucoseType));
        followUp.setPatientType(computePatientTypeFromLatestReading(avgSystolic, avgDiastolic, glucoseValue,
                glucoseType));
    }

    private Double[] mergeBloodPressureFromObservation(Observation observation) {
        if (!isBloodPressureObservation(observation)) {
            return new Double[] {null, null};
        }
        return extractAvgBloodPressure(observation);
    }

    private Double mergeGlucoseValueFromObservation(Observation observation) {
        if (!isBloodGlucoseObservation(observation)) {
            return null;
        }
        return extractGlucoseValue(observation);
    }

    private String extractGlucoseTypeIfPresent(Observation observation) {
        if (!isBloodGlucoseObservation(observation)) {
            return null;
        }
        return extractGlucoseType(observation);
    }

    private <T> T preferNonNull(T candidate, T current) {
        return Objects.nonNull(candidate) ? candidate : current;
    }

    private String preferNonBlank(String candidate, String current) {
        return StringUtils.isNotBlank(candidate) ? candidate : current;
    }

    private boolean isBloodPressureObservation(Observation observation) {
        String vitalType = extractVitalsType(observation);
        if (Constants.BP.equalsIgnoreCase(vitalType)
                || Constants.OBSERVATION_BLOOD_PRESSURE.equalsIgnoreCase(vitalType)) {
            return true;
        }
        return hasObservationType(observation, Constants.OBSERVATION_BLOOD_PRESSURE);
    }

    private boolean isBloodGlucoseObservation(Observation observation) {
        String vitalType = extractVitalsType(observation);
        if (Constants.BG.equalsIgnoreCase(vitalType)
                || Constants.OBSERVATION_BLOOD_GLUCOSE.equalsIgnoreCase(vitalType)) {
            return true;
        }
        return hasObservationType(observation, Constants.OBSERVATION_BLOOD_GLUCOSE);
    }

    private boolean hasObservationType(Observation observation, String observationType) {
        if (Objects.isNull(observation.getIdentifier()) || StringUtils.isBlank(observationType)) {
            return false;
        }
        return observation.getIdentifier().stream()
                .anyMatch(identifier -> FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL
                        .equals(identifier.getSystem())
                        && observationType.equalsIgnoreCase(identifier.getValue()));
    }

    private Double[] extractAvgBloodPressure(Observation observation) {
        Double systolic = readSystolicFromComponents(observation);
        Double diastolic = readDiastolicFromComponents(observation);
        if (isInvalidBloodPressure(systolic, diastolic)) {
            Double[] fallback = readBloodPressureFromBpLog(observation);
            systolic = preferNonNull(fallback[0], systolic);
            diastolic = preferNonNull(fallback[1], diastolic);
        }
        return new Double[] {positiveOrNull(systolic), positiveOrNull(diastolic)};
    }

    private Double readSystolicFromComponents(Observation observation) {
        if (Objects.isNull(observation.getComponent())) {
            return null;
        }
        Double systolic = null;
        for (Observation.ObservationComponentComponent component : observation.getComponent()) {
            Double value = readComponentQuantity(component);
            if (Objects.isNull(value)) {
                continue;
            }
            String text = component.getCode().getText();
            if (MetaCodeConstants.AVERAGE_SYSTOLIC_BLOOD_PRESSURE.equals(text)
                    || text.startsWith(MetaCodeConstants.SYSTOLIC_BLOOD_PRESSURE)) {
                systolic = value;
            }
        }
        return systolic;
    }

    private Double readDiastolicFromComponents(Observation observation) {
        if (Objects.isNull(observation.getComponent())) {
            return null;
        }
        Double diastolic = null;
        for (Observation.ObservationComponentComponent component : observation.getComponent()) {
            Double value = readComponentQuantity(component);
            if (Objects.isNull(value)) {
                continue;
            }
            String text = component.getCode().getText();
            if (MetaCodeConstants.AVERAGE_DIASTOLIC_BLOOD_PRESSURE.equals(text)
                    || text.startsWith(MetaCodeConstants.DIASTOLIC_BLOOD_PRESSURE)) {
                diastolic = value;
            }
        }
        return diastolic;
    }

    private Double readComponentQuantity(Observation.ObservationComponentComponent component) {
        if (Objects.isNull(component.getCode()) || StringUtils.isBlank(component.getCode().getText())
                || !component.hasValueQuantity()
                || Objects.isNull(component.getValueQuantity().getValue())) {
            return null;
        }
        return component.getValueQuantity().getValue().doubleValue();
    }

    private boolean isInvalidBloodPressure(Double systolic, Double diastolic) {
        return Objects.isNull(systolic) || Objects.isNull(diastolic) || systolic <= 0 || diastolic <= 0;
    }

    private Double[] readBloodPressureFromBpLog(Observation observation) {
        BpLogDTO bpLogDTO = new BpLogDTO();
        spiceConverter.setBpLogDTO(observation, bpLogDTO);
        Double systolic = bpLogDTO.getAvgSystolic() > 0 ? bpLogDTO.getAvgSystolic() : null;
        Double diastolic = bpLogDTO.getAvgDiastolic() > 0 ? bpLogDTO.getAvgDiastolic() : null;
        return new Double[] {systolic, diastolic};
    }

    private Double positiveOrNull(Double value) {
        return Objects.nonNull(value) && value > 0 ? value : null;
    }

    private Double extractGlucoseValue(Observation observation) {
        if (observation.hasValueQuantity() && Objects.nonNull(observation.getValueQuantity().getValue())) {
            return observation.getValueQuantity().getValue().doubleValue();
        }
        return null;
    }

    private String extractGlucoseType(Observation observation) {
        if (Objects.isNull(observation.getComponent())) {
            return null;
        }
        for (Observation.ObservationComponentComponent component : observation.getComponent()) {
            String glucoseType = resolveGlucoseTypeFromComponent(component);
            if (StringUtils.isNotBlank(glucoseType)) {
                return glucoseType;
            }
        }
        return null;
    }

    private String resolveGlucoseTypeFromComponent(Observation.ObservationComponentComponent component) {
        if (Objects.isNull(component.getCode()) || StringUtils.isBlank(component.getCode().getText())) {
            return null;
        }
        String text = component.getCode().getText().trim();
        if (MetaCodeConstants.GLUCOSE_TYPE_KEY.equalsIgnoreCase(text) && component.hasValueStringType()) {
            return component.getValueStringType().getValue();
        }
        if (Constants.FBS.equalsIgnoreCase(text) || Constants.RBS.equalsIgnoreCase(text)) {
            return text.toLowerCase();
        }
        return null;
    }

    /**
     * BP/glucose risk labels for nurse follow-up:
     * high — SBP ≥ 160 or DBP ≥ 100, or glucose ≥ 15;
     * low — SBP 140–159 or DBP 90–99, or RBS 11.1–14.9 / FBS 7.0–14.9;
     * normal — everything else, including missing BP/glucose.
     */
    private String computeBpGlucoseRiskStatus(Double avgSystolic, Double avgDiastolic, Double glucoseValue,
            String glucoseType) {
        boolean hasBpPair = Objects.nonNull(avgSystolic) && Objects.nonNull(avgDiastolic);
        boolean hasGlucose = Objects.nonNull(glucoseValue);
        if (isHighBpGlucoseRisk(hasBpPair, avgSystolic, avgDiastolic, hasGlucose, glucoseValue)) {
            return Constants.RISK_STATUS_HIGH;
        }
        String normalizedGlucoseType = StringUtils.isBlank(glucoseType) ? null : glucoseType.trim().toLowerCase();
        if (isLowBpGlucoseRisk(hasBpPair, avgSystolic, avgDiastolic, hasGlucose, glucoseValue,
                normalizedGlucoseType)) {
            return Constants.RISK_STATUS_LOW;
        }
        return Constants.RISK_STATUS_NORMAL;
    }

    private boolean isHighBpGlucoseRisk(boolean hasBpPair, Double avgSystolic, Double avgDiastolic,
            boolean hasGlucose, Double glucoseValue) {
        return (hasBpPair && (avgSystolic >= 160 || avgDiastolic >= 100))
                || (hasGlucose && glucoseValue >= 15);
    }

    /**
     * Red Risk crisis last reading: SBP ≥ 160 OR DBP ≥ 110 OR glucose ≥ 15.
     * Either BP component alone is enough (unlike {@link #isHighBpGlucoseRisk}, which requires a pair).
     */
    private boolean isCrisisLastReading(Double avgSystolic, Double avgDiastolic, Double glucoseValue) {
        boolean bpCrisis = (Objects.nonNull(avgSystolic) && avgSystolic >= Constants.RED_RISK_SBP_THRESHOLD)
                || (Objects.nonNull(avgDiastolic) && avgDiastolic >= Constants.RED_RISK_DBP_THRESHOLD);
        boolean glucoseCrisis = Objects.nonNull(glucoseValue)
                && glucoseValue >= Constants.RED_RISK_GLUCOSE_THRESHOLD;
        return bpCrisis || glucoseCrisis;
    }

    /**
     * Controlled/Uncontrolled threshold check: SBP ≥ 140 OR DBP ≥ 90, or FBS ≥ 7.0 / RBS ≥ 11.1
     * depending on glucose type. Independent of {@link #isCrisisLastReading}; callers OR the two
     * together since a crisis-level reading is always also Uncontrolled.
     */
    private boolean isAtOrAboveControlThreshold(Double avgSystolic, Double avgDiastolic, Double glucoseValue,
            String glucoseType) {
        boolean bpUncontrolled = (Objects.nonNull(avgSystolic) && avgSystolic >= Constants.PATIENT_TYPE_SBP_THRESHOLD)
                || (Objects.nonNull(avgDiastolic) && avgDiastolic >= Constants.PATIENT_TYPE_DBP_THRESHOLD);
        String normalizedGlucoseType = StringUtils.isBlank(glucoseType) ? null : glucoseType.trim().toLowerCase();
        boolean glucoseUncontrolled = Objects.nonNull(glucoseValue) && (
                (Constants.FBS.equals(normalizedGlucoseType) && glucoseValue >= Constants.PATIENT_TYPE_FBS_THRESHOLD)
                        || (Constants.RBS.equals(normalizedGlucoseType)
                        && glucoseValue >= Constants.PATIENT_TYPE_RBS_THRESHOLD));
        return bpUncontrolled || glucoseUncontrolled;
    }

    /**
     * Uncontrolled (at/above the control threshold, or crisis) from the latest BP/BG reading.
     * Used for {@code patientType}, {@code uncontrolledFromLatestReading}, and the Missed Visit /
     * LTF Red Risk compound path.
     */
    private boolean isUncontrolledFromLatestReading(Double avgSystolic, Double avgDiastolic, Double glucoseValue,
            String glucoseType) {
        return isAtOrAboveControlThreshold(avgSystolic, avgDiastolic, glucoseValue, glucoseType)
                || isCrisisLastReading(avgSystolic, avgDiastolic, glucoseValue);
    }

    /**
     * Controlled/Uncontrolled from the latest BP/BG reading captured by any user, on any visit
     * type — {@code null} when there is no reading at all.
     */
    private String computePatientTypeFromLatestReading(Double avgSystolic, Double avgDiastolic, Double glucoseValue,
            String glucoseType) {
        boolean hasAnyReading = Objects.nonNull(avgSystolic) || Objects.nonNull(avgDiastolic)
                || Objects.nonNull(glucoseValue);
        if (!hasAnyReading) {
            return null;
        }
        boolean uncontrolled = isUncontrolledFromLatestReading(avgSystolic, avgDiastolic, glucoseValue, glucoseType);
        return uncontrolled ? Constants.PATIENT_TYPE_UNCONTROLLED : Constants.PATIENT_TYPE_CONTROLLED;
    }

    private boolean isLowBpGlucoseRisk(boolean hasBpPair, Double avgSystolic, Double avgDiastolic,
            boolean hasGlucose, Double glucoseValue, String normalizedGlucoseType) {
        boolean lowGlucose = hasGlucose && (
                (Constants.RBS.equals(normalizedGlucoseType)
                        && glucoseValue >= 11.1 && glucoseValue <= 14.9)
                        || (Constants.FBS.equals(normalizedGlucoseType)
                        && glucoseValue >= 7.0 && glucoseValue <= 14.9));
        boolean lowBp = hasBpPair && (
                (avgSystolic >= 140 && avgSystolic <= 159)
                        || (avgDiastolic >= 90 && avgDiastolic <= 99));
        return lowBp || lowGlucose;
    }

    /**
     * Community NCD assessments store CVD as standalone Observations with
     * {@code vitals-type|cvdRiskScore} / {@code vitals-type|cvdRiskLevel} identifiers
     * (see {@code addCommunityNcdRiskAndReferralVitals}), not as BP components.
     */
    private void applyCvdRiskFromVitalObservation(FollowUpListDTO followUp, Observation observation) {
        String vitalType = extractVitalsType(observation);
        if (StringUtils.isBlank(vitalType)) {
            return;
        }
        if (Constants.CVD_RISK_SCORE.equals(vitalType) && StringUtils.isBlank(followUp.getCvdRiskScore())) {
            String score = formatIntegerObservationValue(observation);
            if (StringUtils.isBlank(score)) {
                score = formatStringObservationValue(observation);
            }
            if (StringUtils.isBlank(score) && observation.hasValueQuantity()
                    && Objects.nonNull(observation.getValueQuantity().getValue())) {
                score = String.valueOf(observation.getValueQuantity().getValue());
            }
            if (StringUtils.isNotBlank(score)) {
                followUp.setCvdRiskScore(score);
            }
        } else if (Constants.CVD_RISK_LEVEL.equals(vitalType) && StringUtils.isBlank(followUp.getCvdRiskLevel())) {
            String level = formatStringObservationValue(observation);
            if (StringUtils.isNotBlank(level)) {
                followUp.setCvdRiskLevel(level);
            }
        }
    }

    private String extractVitalsType(Observation observation) {
        if (Objects.isNull(observation.getIdentifier())) {
            return null;
        }
        return observation.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL.equals(identifier.getSystem()))
                .map(Identifier::getValue)
                .filter(StringUtils::isNotBlank)
                .findFirst()
                .orElse(null);
    }

    private void applyCvdRiskFromObservationComponents(FollowUpListDTO followUp, Observation observation) {
        if (Objects.isNull(observation.getComponent())) {
            return;
        }
        for (Observation.ObservationComponentComponent component : observation.getComponent()) {
            if (Objects.isNull(component.getCode()) || StringUtils.isBlank(component.getCode().getText())) {
                continue;
            }
            String codeText = component.getCode().getText();
            if (FhirConstants.CVD_RISK_SCORE.equals(codeText) && StringUtils.isBlank(followUp.getCvdRiskScore())) {
                if (component.getValue() instanceof StringType stringType) {
                    followUp.setCvdRiskScore(stringType.getValue());
                } else if (component.hasValueIntegerType()) {
                    followUp.setCvdRiskScore(component.getValueIntegerType().getValueAsString());
                } else if (component.hasValueQuantity()) {
                    followUp.setCvdRiskScore(String.valueOf(component.getValueQuantity().getValue()));
                }
            } else if (FhirConstants.CVD_RISK_LEVEL.equals(codeText)
                    && StringUtils.isBlank(followUp.getCvdRiskLevel())
                    && component.hasValueStringType()) {
                followUp.setCvdRiskLevel(component.getValueStringType().getValue());
            }
        }
    }

    private boolean hasNurseFollowUpFilters(PatientRequestDTO request) {
        if (Objects.isNull(request)) {
            return false;
        }
        PatientFilterRequestDTO filter = request.getPatientFilter();
        boolean hasPatientFilters = StringUtils.isNotBlank(request.getVillageId())
                || StringUtils.isNotBlank(request.getReferredSite())
                || (Objects.nonNull(filter) && (StringUtils.isNotBlank(filter.getCvdRisk())
                || StringUtils.isNotBlank(filter.getDiagnosisType())
                || StringUtils.isNotBlank(filter.getRiskStatus())
                || StringUtils.isNotBlank(filter.getPatientType())));
        if (hasPatientFilters) {
            return true;
        }
        FollowUpType followUpType = FollowUpType.from(request.getFollowUpType());
        if (followUpType == null || !followUpType.isTeleSupport()) {
            return false;
        }
        return StringUtils.isNotBlank(request.getSearchText())
                || !resolveFollowUpDateFilter(request).isEmpty();
    }

    private void applyNurseFollowUpFilters(Map<String, FollowUpListDTO> followUpByMemberId,
            PatientRequestDTO request) {
        if (followUpByMemberId.isEmpty() || !hasNurseFollowUpFilters(request)) {
            return;
        }
        FollowUpType followUpType = FollowUpType.from(request.getFollowUpType());
        followUpByMemberId.entrySet().removeIf(entry ->
                !matchesNurseFollowUpFilters(entry.getValue(), request, followUpType));
    }

    private boolean matchesNurseFollowUpFilters(FollowUpListDTO followUp, PatientRequestDTO request,
            FollowUpType followUpType) {
        if (Objects.isNull(followUp)) {
            return false;
        }
        PatientFilterRequestDTO filter = request.getPatientFilter();
        String referredSite = request.getReferredSite();
        String cvdRisk = Objects.nonNull(filter) ? filter.getCvdRisk() : null;
        String diagnosisType = Objects.nonNull(filter) ? filter.getDiagnosisType() : null;
        String riskStatus = Objects.nonNull(filter) ? filter.getRiskStatus() : null;
        String patientType = Objects.nonNull(filter) ? filter.getPatientType() : null;
        boolean useConfirmDiagnosis = isAppointmentBasedFollowUpType(request.getFollowUpType());

        if (StringUtils.isNotBlank(referredSite) && !matchesReferredSite(followUp.getReferredSite(), referredSite)) {
            return false;
        }
        if (StringUtils.isNotBlank(cvdRisk) && !matchesCvdRiskFilter(followUp, cvdRisk)) {
            return false;
        }
        if (StringUtils.isNotBlank(diagnosisType)
                && !matchesDiagnosisTypeFilter(followUp, diagnosisType, useConfirmDiagnosis)) {
            return false;
        }
        if (StringUtils.isNotBlank(patientType)
                && !matchesPatientTypeFilter(followUp, patientType, followUpType)) {
            return false;
        }
        return StringUtils.isBlank(riskStatus) || matchesRiskStatus(followUp.getRiskStatus(), riskStatus);
    }

    private boolean matchesPatientTypeFilter(FollowUpListDTO followUp, String filterPatientType,
            FollowUpType followUpType) {
        String normalizedFilter = normalizePatientType(filterPatientType);
        if (Constants.PATIENT_TYPE_RED_RISK.equals(normalizedFilter)) {
            return matchesRedRisk(followUp, followUpType);
        }
        return matchesPatientType(followUp.getPatientType(), filterPatientType);
    }

    /**
     * Red Risk filter:
     * <ul>
     *   <li>OVERDUE — last reading crisis only (BP ≥ 160/110 OR RBS/FBS ≥ 15)</li>
     *   <li>MISSED_VISIT / LTF — uncontrolled compound path OR crisis last reading</li>
     * </ul>
     */
    private boolean matchesRedRisk(FollowUpListDTO followUp, FollowUpType followUpType) {
        if (Objects.isNull(followUp) || Objects.isNull(followUpType) || !followUpType.isTeleSupport()) {
            return false;
        }
        boolean crisis = Boolean.TRUE.equals(followUp.getCrisisLastReading());
        if (FollowUpType.OVERDUE == followUpType) {
            return crisis;
        }
        return matchesRedRiskCompoundPath(followUp) || crisis;
    }

    /**
     * Missed Visit / LTF compound path:
     * Uncontrolled + ≥3 months since medical review + ≥1 follow-up visit
     * + (CVD &gt; 10% OR any symptom). Readings above threshold are represented by Uncontrolled.
     * <p>
     * Uses {@code uncontrolledFromLatestReading}, which applies the same threshold check as the
     * Uncontrolled leg of {@code patientType}.
     */
    private boolean matchesRedRiskCompoundPath(FollowUpListDTO followUp) {
        if (!Boolean.TRUE.equals(followUp.getUncontrolledFromLatestReading())) {
            return false;
        }
        Date medicalReviewDate = Objects.nonNull(followUp.getFirstMedicalReviewDate())
                ? followUp.getFirstMedicalReviewDate()
                : followUp.getLastReviewDate();
        if (Objects.isNull(medicalReviewDate)
                || DateUtil.daysSincePastInMonths(medicalReviewDate) < Constants.RED_RISK_MIN_MONTHS_IN_SYSTEM) {
            return false;
        }
        Integer visitCount = followUp.getNcdMedicalReviewCount();
        if (Objects.isNull(visitCount) || visitCount < Constants.RED_RISK_MIN_FOLLOW_UP_VISITS) {
            return false;
        }
        return hasCvdRiskAboveTenPercent(followUp) || Boolean.TRUE.equals(followUp.getHasSymptoms());
    }

    private boolean hasCvdRiskAboveTenPercent(FollowUpListDTO followUp) {
        Double score = parseCvdRiskScore(followUp.getCvdRiskScore());
        if (Objects.isNull(score)) {
            score = inferCvdScoreFromLevel(followUp.getCvdRiskLevel());
        }
        return Objects.nonNull(score) && score > Constants.RED_RISK_CVD_SCORE_THRESHOLD;
    }

    private boolean matchesPatientType(String actualPatientType, String filterPatientType) {
        String normalizedActual = normalizePatientType(actualPatientType);
        String normalizedFilter = normalizePatientType(filterPatientType);
        if (StringUtils.isBlank(normalizedActual) || StringUtils.isBlank(normalizedFilter)) {
            return false;
        }
        return normalizedActual.equalsIgnoreCase(normalizedFilter);
    }

    /**
     * Maps legacy medical-review {@code patientStatus} values (CONTROLLED / UN_CONTROLLED, still
     * read for {@code PatientDetailsDTO.ncdStatus}), the threshold-computed follow-up-list
     * {@code patientType}, and filter values ({@code controlled} / {@code uncontrolled} /
     * {@code redRisk}) to a single normalized form.
     */
    private String normalizePatientType(String value) {
        if (StringUtils.isBlank(value)) {
            return null;
        }
        String normalized = value.trim().toUpperCase().replace(Constants.HYPHEN, Constants.UNDER_SCORE);
        if (Constants.PATIENT_STATUS_CONTROLLED.equals(normalized)
                || Constants.PATIENT_TYPE_CONTROLLED.equalsIgnoreCase(value.trim())) {
            return Constants.PATIENT_TYPE_CONTROLLED;
        }
        if (Constants.PATIENT_STATUS_UNCONTROLLED.equals(normalized)
                || Constants.PATIENT_STATUS_UNCONTROLLED_COMPACT.equals(normalized)
                || Constants.PATIENT_TYPE_UNCONTROLLED.equalsIgnoreCase(value.trim())) {
            return Constants.PATIENT_TYPE_UNCONTROLLED;
        }
        String compact = normalized.replace(Constants.UNDER_SCORE, Constants.EMPTY_STRING);
        if ("REDRISK".equals(compact) || Constants.PATIENT_TYPE_RED_RISK.equalsIgnoreCase(value.trim())) {
            return Constants.PATIENT_TYPE_RED_RISK;
        }
        return value.trim().toLowerCase();
    }

    private boolean matchesReferredSite(String actual, String filterValue) {
        if (StringUtils.isBlank(actual)) {
            return false;
        }
        Set<String> expected = expandReferredSiteAliases(filterValue);
        String normalizedActual = actual.trim().toLowerCase();
        return expected.stream().anyMatch(value -> value.equalsIgnoreCase(normalizedActual)
                || normalizedActual.contains(value.toLowerCase()));
    }

    private Set<String> expandReferredSiteAliases(String filterValue) {
        Set<String> aliases = new HashSet<>();
        if (StringUtils.isBlank(filterValue)) {
            return aliases;
        }
        aliases.add(filterValue.trim());
        if (Constants.REFERRED_SITE_CC.equalsIgnoreCase(filterValue.trim())) {
            aliases.add(Constants.COMMUNITY_CLINIC);
        } else if (Constants.REFERRED_SITE_UHC.equalsIgnoreCase(filterValue.trim())) {
            aliases.add(Constants.UPAZILA_HEALTH_COMPLEX);
        } else if (Constants.COMMUNITY_CLINIC.equalsIgnoreCase(filterValue.trim())) {
            aliases.add(Constants.REFERRED_SITE_CC);
        } else if (Constants.UPAZILA_HEALTH_COMPLEX.equalsIgnoreCase(filterValue.trim())) {
            aliases.add(Constants.REFERRED_SITE_UHC);
        }
        return aliases;
    }

    private boolean matchesCvdRiskFilter(FollowUpListDTO followUp, String cvdRiskFilter) {
        Double score = parseCvdRiskScore(followUp.getCvdRiskScore());
        if (Objects.isNull(score)) {
            score = inferCvdScoreFromLevel(followUp.getCvdRiskLevel());
        }
        if (Objects.isNull(score)) {
            return false;
        }
        return switch (cvdRiskFilter.trim()) {
            case Constants.CVD_RISK_VERY_LOW -> score >= 0 && score < 5;
            case Constants.CVD_RISK_LOW -> score >= 5 && score < 10;
            case Constants.CVD_RISK_MODERATE -> score >= 10 && score < 20;
            case Constants.CVD_RISK_HIGH -> score >= 20 && score < 30;
            case Constants.CVD_RISK_VERY_HIGH -> score >= 30;
            default -> false;
        };
    }

    private Double parseCvdRiskScore(String score) {
        if (StringUtils.isBlank(score)) {
            return null;
        }
        try {
            return Double.parseDouble(score.trim().replace("%", Constants.EMPTY_STRING).trim());
        } catch (NumberFormatException _) {
            return null;
        }
    }

    private Double inferCvdScoreFromLevel(String level) {
        if (StringUtils.isBlank(level)) {
            return null;
        }
        String normalized = level.trim().toLowerCase().replace(Constants.EMPTY_SPACE, Constants.EMPTY_STRING);
        if (normalized.contains("verylow")) {
            return 2.0;
        }
        if (normalized.contains("veryhigh")) {
            return 35.0;
        }
        if (normalized.contains("high")) {
            return 25.0;
        }
        if (normalized.contains("moderate") || normalized.contains("medium")) {
            return 15.0;
        }
        if (normalized.contains("low")) {
            return 7.0;
        }
        return null;
    }

    private boolean matchesDiagnosisTypeFilter(FollowUpListDTO followUp, String diagnosisType,
            boolean useConfirmDiagnosis) {
        if (useConfirmDiagnosis) {
            return matchesConfirmDiagnosisType(followUp, diagnosisType);
        }
        return matchesDiagnosisType(followUp.getReferredReasons(), diagnosisType);
    }

    /**
     * Tele-support diagnosis filter: active confirm-diagnosis Conditions for Diabetes / Hypertension.
     */
    private boolean matchesConfirmDiagnosisType(FollowUpListDTO followUp, String diagnosisType) {
        if (Objects.isNull(followUp) || StringUtils.isBlank(diagnosisType)) {
            return false;
        }
        boolean hasHypertension = Boolean.TRUE.equals(followUp.getHasHypertension());
        boolean hasDiabetes = Boolean.TRUE.equals(followUp.getHasDiabetes());
        return switch (diagnosisType.trim().toLowerCase()) {
            case Constants.DIAGNOSIS_TYPE_HYPERTENSION -> hasHypertension && !hasDiabetes;
            case Constants.DIAGNOSIS_TYPE_DIABETES -> hasDiabetes && !hasHypertension;
            case Constants.DIAGNOSIS_TYPE_BOTH -> hasHypertension && hasDiabetes;
            default -> false;
        };
    }

    private boolean matchesDiagnosisType(List<String> referredReasons, String diagnosisType) {
        if (Objects.isNull(referredReasons) || referredReasons.isEmpty()) {
            return false;
        }
        String joined = String.join(Constants.COMMA, referredReasons).toUpperCase();
        boolean hasBp = joined.contains(Constants.HIGH_BP_REASON)
                || containsReasonToken(referredReasons, Constants.BP_REASON_CODE);
        boolean hasBg = joined.contains(Constants.HIGH_BG_REASON)
                || containsReasonToken(referredReasons, Constants.BG_REASON_CODE);
        return switch (diagnosisType.trim().toLowerCase()) {
            case Constants.DIAGNOSIS_TYPE_HYPERTENSION -> hasBp && !hasBg;
            case Constants.DIAGNOSIS_TYPE_DIABETES -> hasBg && !hasBp;
            case Constants.DIAGNOSIS_TYPE_BOTH -> hasBp && hasBg;
            default -> false;
        };
    }

    private boolean containsReasonToken(List<String> referredReasons, String token) {
        return referredReasons.stream()
                .filter(StringUtils::isNotBlank)
                .map(String::trim)
                .anyMatch(reason -> reason.equalsIgnoreCase(token));
    }

    private boolean matchesRiskStatus(String actualRiskStatus, String filterRiskStatus) {
        if (StringUtils.isBlank(actualRiskStatus) || StringUtils.isBlank(filterRiskStatus)) {
            return false;
        }
        return actualRiskStatus.trim().equalsIgnoreCase(filterRiskStatus.trim());
    }

    private Long parseLongSafely(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException _) {
            return null;
        }
    }

}
