package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;
import jakarta.annotation.PostConstruct;
import org.hl7.fhir.instance.model.api.IBaseBundle;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.ClientHttpRequest;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StreamUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.apache.commons.lang3.StringUtils;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ServicesException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.config.FhirClientProperties;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Utility class for interacting with external REST APIs, specifically for FHIR server communications.
 * <p>
 * This class provides methods to send batch requests to a FHIR server and to construct HTTP entities
 * for these requests. It uses Spring's {@link RestTemplate} for HTTP operations and HAPI FHIR's {@link FhirContext}
 * for FHIR resource parsing.
 * </p>
 *
 * @author Nandhakumar Karthikeyan created on Feb 05, 2024
 */
@Component
public class RestApiUtil {

    @Autowired
    private RestTemplate restTemplate;

    private final FhirContext fhirContext;

    private final FhirClientProperties fhirClientProperties;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    @Value("${app.fhir-partition-mode-enabled:false}")
    private boolean partitionModeEnabled;

    /**
     * How many times fhir-server may retry a write that lost a resource-version race before the
     * conflict is surfaced to us as a 409 (UHIS-3119/3223). Kept low: each retry re-runs the whole
     * transaction and holds its DB connection for the duration, and Cloud SQL already peaked at
     * 77.6% CPU during the migration load window that produced the original incident.
     */
    @Value("${app.fhir-version-conflict-max-retries:3}")
    private int versionConflictMaxRetries;

    /** HAPI's literal tenant name for cross-partition search (RequestTenantPartitionInterceptor). */
    private static final String ALL_PARTITIONS_TENANT_NAME = "_ALL";

    /**
     * {@code UserRequestRetryVersionConflictsInterceptor.HEADER_NAME} - opts a write into a
     * server-side retry when a concurrent writer wins the race to the next resource version.
     * Hardcoded rather than referenced: the constant lives in hapi-fhir-storage, a fhir-server
     * dependency that fhir-mapper does not (and should not) pull in just for a header name.
     */
    private static final String RETRY_ON_VERSION_CONFLICT_HEADER = "X-Retry-On-Version-Conflict";

    /** {@code retry; max-retries=N} - the only value form the interceptor parses. */
    private static final String RETRY_ON_VERSION_CONFLICT_VALUE = "retry; max-retries=%d";

    /** Query key {@link #getAllPages(String)} strides with, and detects a caller-pinned window by. */
    private static final String PAGE_OFFSET_KEY = "_getpagesoffset";

    /** Appended form of {@link #PAGE_OFFSET_KEY}, for URLs that already carry query parameters. */
    private static final String PAGE_OFFSET_PARAM = "&" + PAGE_OFFSET_KEY + "=";

    /** Reads the {@code _count} out of a search URL so it can be reused as the paging stride. */
    private static final Pattern COUNT_PARAM_PATTERN = Pattern.compile("[?&]_count=(\\d+)");

    private static final Logger log = LoggerFactory.getLogger(RestApiUtil.class);

    public RestApiUtil(FhirContext fhirContext, FhirClientProperties fhirClientProperties) {
        this.fhirContext = fhirContext;
        this.fhirClientProperties = fhirClientProperties;
    }

    /**
     * <p>
     * Base URL for reads. Under partition mode, HAPI's {@code UrlBaseTenantIdentificationStrategy}
     * requires a tenant segment on every request, including reads - an unscoped request does not
     * fail safely, it silently consumes the next path segment (e.g. "Patient") as an unregistered
     * tenant name. {@code _ALL} is HAPI's literal for cross-partition search
     * ({@code RequestTenantPartitionInterceptor}), matching the UHIS-1882 decision that reads stay
     * unscoped/cross-partition at launch (no per-district resolution needed for a read).
     * </p>
     * <p>
     * <b>Never use this for writes.</b> A write to {@code _ALL} is silently accepted by HAPI and
     * lands in the shared/default partition instead of erroring - verified against a live
     * partitioned server during UHIS-1883 rollout testing. Writes must keep going through
     * {@link FhirBundlePoster}, which resolves a real district and never touches this constant.
     * </p>
     */
    public String getReadBaseUrl() {
        if (!partitionModeEnabled) {
            return fhirServerUrl;
        }
        String base = fhirServerUrl.endsWith(Constants.FORWARD_SLASH) ? fhirServerUrl : fhirServerUrl + Constants.FORWARD_SLASH;
        return StringUtil.concatString(base, ALL_PARTITIONS_TENANT_NAME, Constants.FORWARD_SLASH);
    }

    /**
     * <p>
     * Base URL for a read the caller has already resolved a single district for (UHIS-1885),
     * e.g. because it reads the same organization a nearby write already targeted. Pruning to
     * one partition instead of {@code _ALL} is strictly an optimization here - falls back to the
     * unscoped {@link #getReadBaseUrl()} (still correct, just cross-partition) whenever
     * {@code districtCode} is null/blank, so callers that couldn't resolve a district never need
     * a null-check of their own.
     * </p>
     */
    public String getReadBaseUrl(String districtCode) {
        if (!partitionModeEnabled || StringUtils.isBlank(districtCode)) {
            return getReadBaseUrl();
        }
        String base = fhirServerUrl.endsWith(Constants.FORWARD_SLASH) ? fhirServerUrl : fhirServerUrl + Constants.FORWARD_SLASH;
        return StringUtil.concatString(base, districtCode, Constants.FORWARD_SLASH);
    }

    /**
     * <p>
     * {@link #getReadBaseUrl(String)} for the calling user's own district (UHIS-1885), for call
     * sites that build a full request URL themselves (e.g. a by-id fetch or a FHIR operation)
     * instead of going through {@link #getBatchRequestForCurrentUser(String)}. Same caveats apply:
     * falls back to {@link #getReadBaseUrl()} (cross-partition) when the user has no context or
     * spans more than one district, and must not be used for endpoints that are meant to stay
     * cross-district regardless of the caller. <b>Never use this for writes.</b>
     * </p>
     */
    public String getReadBaseUrlForCurrentUser() {
        return getReadBaseUrl(currentUserDistrictCode());
    }

    /**
     * Bounds the number of outbound FHIR HTTP calls in flight at once, so a burst of concurrent
     * callers (e.g. a future parallel-fetch feature) can't overwhelm fhirserver's accept queue.
     * Sized from {@code fhir.client.max-concurrent-requests} (default 80) — comfortably above
     * today's actual concurrency, so under current call patterns a permit is always immediately
     * available and this has no observable effect on behavior or latency.
     */
    private Semaphore inFlightLimiter;

    @PostConstruct
    private void initInFlightLimiter() {
        inFlightLimiter = new Semaphore(fhirClientProperties.getMaxConcurrentRequests());
    }

    /**
     * Returns the URL with every query value replaced by {@code ***}, keeping the path and the
     * parameter names. Search URLs carry patient phone numbers, names and national ids in their
     * values, so only this form may be logged or put into an exception message (UHIS-3144). Public so
     * other classes that log FHIR URLs mask them the same way (UHIS-3149).
     */
    public static String redactQueryValues(String url) {
        return Objects.isNull(url) ? null : url.replaceAll("=[^&]*", "=***");
    }

    /**
     * Runs {@code action} while holding a permit from {@link #inFlightLimiter}, blocking up to
     * {@code fhir.client.acquire-timeout-ms} for one to free up.
     */
    private <T> T withFhirClientPermit(String callLabel, Supplier<T> action) {
        boolean acquired;
        try {
            acquired = inFlightLimiter.tryAcquire(fhirClientProperties.getAcquireTimeoutMs(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
            throw new ServicesException(1006, "Interrupted waiting for a FHIR client permit: " + callLabel);
        }
        if (!acquired) {
            throw new ServicesException(1006, "Timed out waiting for a free FHIR client slot (max-concurrent-requests="
                    + fhirClientProperties.getMaxConcurrentRequests() + "): " + callLabel);
        }
        try {
            return action.get();
        } finally {
            inFlightLimiter.release();
        }
    }

    private void withFhirClientPermit(String callLabel, Runnable action) {
        withFhirClientPermit(callLabel, () -> {
            action.run();
            return null;
        });
    }

    /**
     * Sends a POST request to the specified URL with the given request entity and returns the response.
     * <p>
     * This method is used to send batch requests to the FHIR server. It expects the URL of the FHIR server
     * endpoint and an {@link HttpEntity} containing the request details. The response is wrapped in a
     * {@link ResponseEntity} with a generic type of {@link FhirResponseDTO}.
     * </p>
     *
     * @param url           The URL of the FHIR server endpoint.
     * @param requestEntity The request details wrapped in an {@link HttpEntity}.
     * @return A {@link ResponseEntity} containing the response from the FHIR server.
     */
    public ResponseEntity<FhirResponseDTO> postBatchRequest(String url, HttpEntity requestEntity) {
        return withFhirClientPermit("postBatchRequest " + url,
                () -> restTemplate.postForEntity(url, requestEntity, FhirResponseDTO.class));
    }

    /**
     * Sends a GET request to the specified URL and returns a {@link Bundle} object containing the response.
     * <p>
     * This method constructs a GET request to the FHIR server, appending the provided URL to the base FHIR server URL.
     * It uses {@link StringUtil} to concatenate the URLs. The response is parsed into a {@link Bundle} object using
     * HAPI FHIR's context and parser.
     * </p>
     *
     * @param url The URL of the FHIR server endpoint, appended to the base FHIR server URL.
     * @return A {@link Bundle} object containing the response from the FHIR server.
     */
    public Bundle getBatchRequest(String url) {
        String requestUri = StringUtil.concatString(getReadBaseUrl(), url.trim());
        return fetchBundle(requestUri);
    }

    /**
     * Same as {@link #getBatchRequest(String)}, but scoped to {@code districtCode} when the
     * caller already knows which district's data it's reading (UHIS-1885) - see
     * {@link #getReadBaseUrl(String)}.
     */
    public Bundle getBatchRequest(String url, String districtCode) {
        String requestUri = StringUtil.concatString(getReadBaseUrl(districtCode), url.trim());
        return fetchBundle(requestUri);
    }

    /**
     * <p>
     * Convenience over {@link #getBatchRequest(String, String)} for call sites whose read should
     * be scoped to whichever single district the *current request's user* belongs to (UHIS-1885) -
     * e.g. a per-user sync/list/detail endpoint. {@code districtCode} is resolved once at login
     * (see auth-service's {@code AuthenticationSuccess}) and carried ambiently via
     * {@link UserContextHolder}, so callers don't need their own resolver. Falls back to
     * {@link #getReadBaseUrl()} (cross-partition, still correct) whenever the user has no context,
     * or their villages span more than one district - same safe default as an unresolved
     * {@link #getBatchRequest(String, String)} call.
     * </p>
     * <p>
     * <b>Do not use this for endpoints that must stay cross-district regardless of who's calling</b>
     * (system-wide/admin console CRUD, search, or any dashboard whose counts span users other than
     * the caller) - those should keep calling {@link #getBatchRequest(String)} unchanged. Applying
     * this ambient scoping there would silently narrow results to the calling user's own district
     * instead of the system-wide view those endpoints are meant to return. A per-user dashboard
     * that's always scoped to the caller's own practitioner id (e.g. {@code participant=Practitioner/{self}})
     * is a self-lookup like any other and should use this method.
     * </p>
     * <p>
     * The JOB_USER account (the shared identity behind the async offline-sync consumer) is
     * normalized by {@code JobUserDistrictOverrideFilter} before this method ever runs: that filter
     * either overrides {@code districtCode} to the real target user's own district (when the
     * request carries the target user's id) or explicitly clears it, so JOB_USER's own login
     * record's district can never leak through here as a stand-in for a real user's district. This
     * method itself stays agnostic of JOB_USER - it just trusts whatever {@code districtCode} is on
     * the context by the time it runs.
     * </p>
     */
    public Bundle getBatchRequestForCurrentUser(String url) {
        return getBatchRequest(url, currentUserDistrictCode());
    }

    /**
     * The calling user's own district (see {@link #getBatchRequestForCurrentUser(String)}), or
     * {@code null} when there is no user context - callers pass it straight to
     * {@link #getReadBaseUrl(String)}, which treats a blank district as the safe cross-partition default.
     */
    private String currentUserDistrictCode() {
        UserContextDTO userDto = UserContextHolder.getUserDto();
        return Objects.nonNull(userDto) ? userDto.getDistrictCode() : null;
    }

    /**
     * <p>
     * Same as {@link #getBatchRequestForCurrentUser(String)}, but sends {@code Cache-Control: no-cache}
     * so the FHIR server runs the search against the live data instead of reusing a cached result of an
     * identical earlier search (HAPI's {@code reuse_cached_search_results_millis}; it does not drop a cached
     * search when a resource is written). Use it only where a decision is taken from the result - e.g. "does
     * this already exist" before creating - since a stale result there creates duplicates.
     * </p>
     */
    public Bundle getBatchRequestForCurrentUserWithoutSearchCache(String url) {
        UserContextDTO userDto = UserContextHolder.getUserDto();
        String districtCode = Objects.nonNull(userDto) ? userDto.getDistrictCode() : null;
        String requestUri = StringUtil.concatString(getReadBaseUrl(districtCode), url.trim());
        return fetchBundle(requestUri, true);
    }

    /**
     * Fetches the page following {@code currentPage} via its {@code Bundle.link("next")} (the
     * stable, persisted search cursor the FHIR server returns), or {@code null} once there is no
     * further page. Prefer this over recomputing {@code _getpagesoffset} by hand, since a fresh
     * offset-based query can drift under concurrent writes to the underlying resource.
     */
    public Bundle getNextPage(Bundle currentPage) {
        if (Objects.isNull(currentPage)) {
            return null;
        }
        Bundle.BundleLinkComponent nextLink = currentPage.getLink(IBaseBundle.LINK_NEXT);
        if (Objects.isNull(nextLink) || StringUtils.isBlank(nextLink.getUrl())) {
            return null;
        }
        if (!isResourceSearchUrl(nextLink.getUrl())) {
            log.warn("[getNextPage] Ignoring malformed 'next' link from FHIR server (missing resource path): {}",
                    nextLink.getUrl());
            return null;
        }
        // HAPI's next link is already percent-encoded. Sent as a String it is treated as a URI
        // template and every '%' is encoded again, so the echoed params grow on each page.
        URI nextUri;
        try {
            nextUri = URI.create(nextLink.getUrl());
        } catch (IllegalArgumentException _) {
            return fetchBundle(nextLink.getUrl());
        }
        return fetchBundle(nextUri);
    }

    /**
     * <p>
     * Fetches every page of a FHIR search and returns their union as one {@link Bundle}, so a caller can
     * consume a complete result set without any single HTTP response having to carry the whole thing.
     * {@code url} must carry a bounded {@code _count}, which doubles as the paging stride.
     * </p>
     * <p>
     * Paging walks {@code _getpagesoffset} against the original search URL, and deliberately does
     * <em>not</em> follow the bundle's {@code next} link. HAPI publishes that link as a cursor hung off
     * the base endpoint — {@code /fhir?_getpages=<uuid>&...}, with no resource path — and fhir-server's
     * {@code AuthenticationInterceptor} answers that shape with a 401, which is why
     * {@link #getNextPage(Bundle)} has to screen for a resource segment at all. Following next links
     * would therefore yield exactly one page against this deployment, silently truncating the result.
     * Do not "simplify" this back to {@link #getNextPage(Bundle)}.
     * </p>
     * <p>
     * Entries are de-duplicated by versionless id, keeping the first occurrence so page order (and with
     * it the search's {@code _sort} order) is preserved. De-duplication is load-bearing for searches
     * carrying {@code _include}/{@code _revinclude}: the offset strides over matched resources only, so
     * a shared included resource comes back on every page that references it, where a single unpaged
     * response returned it once. Without this, paging would introduce duplicates that the unpaged query
     * never produced.
     * </p>
     * <p>
     * Not safe for {@code _history} queries: their entries are distinct versions sharing one versionless
     * id, and would collapse into a single entry here. Those searches are left unpaged on purpose.
     * </p>
     * <p>
     * Paging stops at the first empty page. It deliberately does <em>not</em> stop on a merely short
     * page — {@code _count} is a hint, and HAPI can return fewer matches than requested on a page that
     * is not the last. {@link Constants#FHIR_MAX_SEARCH_PAGES} bounds the loop so a server that never
     * returns an empty page cannot hold a request thread indefinitely.
     * </p>
     *
     * @param url a bounded FHIR search URL carrying {@code _count}, relative to the FHIR server base
     * @return a Bundle holding the de-duplicated union of every page's entries
     */
    public Bundle getAllPages(String url) {
        return fetchAllPages(url, this::getBatchRequest);
    }

    /**
     * Paged equivalent of {@link #getBatchRequestForCurrentUser(String)} — the same page walk as
     * {@link #getAllPages(String)}, with every page scoped to the calling user's own district
     * (UHIS-1885). A call site that was district-scoped before it needed paging must use this rather
     * than {@link #getAllPages(String)}, which reads cross-partition and would silently widen the
     * result beyond the caller's district.
     */
    public Bundle getAllPagesForCurrentUser(String url) {
        return fetchAllPages(url, this::getBatchRequestForCurrentUser);
    }

    /**
     * Paged equivalent of {@link #getBatchRequest(String, String)} — the same page walk as
     * {@link #getAllPages(String)}, with every page scoped to {@code districtCode} (UHIS-1885). Falls
     * back to a cross-partition read per page when {@code districtCode} is blank, exactly as the
     * unpaged call does.
     */
    public Bundle getAllPages(String url, String districtCode) {
        return fetchAllPages(url, pageUrl -> getBatchRequest(pageUrl, districtCode));
    }

    /**
     * Same as {@link #getBatchRequest(String, String)}, but sends {@code Cache-Control: no-cache} so HAPI runs the search on the
     * live data instead of reusing a cached result (UHIS-3461: decisions of the SimpleApp synchronisation). A blank
     * {@code districtCode} reads across partitions.
     */
    public Bundle getBatchRequestWithoutSearchCache(String url, String districtCode) {
        return fetchBundle(StringUtil.concatString(getReadBaseUrl(districtCode), url.trim()), true);
    }

    /** Paged equivalent of {@link #getBatchRequestWithoutSearchCache(String, String)} (same page walk as {@link #getAllPages(String)}). */
    public Bundle getAllPagesWithoutSearchCache(String url, String districtCode) {
        return fetchAllPages(url, pageUrl -> getBatchRequestWithoutSearchCache(pageUrl, districtCode));
    }

    /** Status and body of a FHIR call made without the shared error handler, so 404 / 410 / 5xx can be told apart. */
    public record RawResponse(int status, String body) {

        public boolean isSuccess() {
            return status >= 200 && status < 300;
        }
    }

    /**
     * GETs {@code relativeUrl} (e.g. {@code Patient/600}) in the district's partition, or across partitions for a blank
     * {@code districtCode}, and returns the status and body as they are: a 404 or 410 is an answer here, not an exception.
     */
    public RawResponse readRaw(String relativeUrl, String districtCode) {
        return exchangeRaw(HttpMethod.GET, StringUtil.concatString(getReadBaseUrl(districtCode), relativeUrl), null);
    }

    /** PUTs {@code body} (a FHIR resource as JSON) to {@code relativeUrl} in the tenant's partition (never {@code _ALL}). */
    public RawResponse putRaw(String relativeUrl, String tenant, String body) {
        return exchangeRaw(HttpMethod.PUT, StringUtil.concatString(getWriteBaseUrl(tenant), relativeUrl), body);
    }

    /**
     * Base URL for a write into one named partition. Never {@code _ALL}: a write there lands in the default partition (see
     * {@link #getReadBaseUrl()}).
     */
    public String getWriteBaseUrl(String tenant) {
        if (StringUtils.isBlank(tenant) || ALL_PARTITIONS_TENANT_NAME.equals(tenant)) {
            throw new IllegalArgumentException("A write needs a named partition");
        }
        String base = fhirServerUrl.endsWith(Constants.FORWARD_SLASH) ? fhirServerUrl : fhirServerUrl + Constants.FORWARD_SLASH;
        return partitionModeEnabled ? StringUtil.concatString(base, tenant, Constants.FORWARD_SLASH) : base;
    }

    /**
     * One FHIR call through the shared RestTemplate's request factory (its interceptors, e.g. the internal assertion, still
     * apply) but without its error handler, which would turn every non-404 error into the same exception.
     */
    private RawResponse exchangeRaw(HttpMethod method, String url, String body) {
        // only the masked URL is logged or put in a message: search values can carry PHI (UHIS-3142 / UHIS-3144)
        String loggableUrl = redactQueryValues(url);
        log.debug("[exchangeRaw] FHIR {} -> {}", method, loggableUrl);
        return withFhirClientPermit("exchangeRaw " + loggableUrl, () -> {
            try {
                ClientHttpRequest request = restTemplate.getRequestFactory().createRequest(URI.create(url), method);
                request.getHeaders().addAll(buildHeaders());
                if (Objects.nonNull(body)) {
                    StreamUtils.copy(body, StandardCharsets.UTF_8, request.getBody());
                }
                try (ClientHttpResponse response = request.execute()) {
                    return new RawResponse(response.getStatusCode().value(),
                            StreamUtils.copyToString(response.getBody(), StandardCharsets.UTF_8));
                }
            } catch (IOException e) {
                throw new UncheckedIOException("FHIR " + method + " failed: " + loggableUrl, e);
            }
        });
    }

    /**
     * The page walk shared by the {@code getAllPages*} variants. {@code pageFetcher} performs one
     * request, and is what carries the caller's partition scoping through to every page.
     */
    private Bundle fetchAllPages(String url, Function<String, Bundle> pageFetcher) {
        int pageSize = extractPageSize(url);
        // Nothing to stride by, or the caller already pinned its own window: fetch exactly that page.
        if (pageSize <= 0 || url.contains(PAGE_OFFSET_KEY)) {
            Bundle single = pageFetcher.apply(url);
            return Objects.isNull(single) ? new Bundle() : single;
        }
        Bundle merged = new Bundle();
        Set<String> seenEntryIds = new HashSet<>();
        int offset = 0;
        boolean morePages = true;
        int pagesFetched = 0;
        while (morePages && pagesFetched < Constants.FHIR_MAX_SEARCH_PAGES) {
            Bundle page = pageFetcher.apply(url + PAGE_OFFSET_PARAM + offset);
            pagesFetched++;
            if (isEmptyPage(page)) {
                morePages = false;
            } else {
                carryTotalFromFirstPage(merged, page, offset);
                mergeUniqueEntries(merged, page, seenEntryIds);
                offset += pageSize;
                morePages = !reportedTotalReached(page, offset);
            }
        }
        if (morePages) {
            log.warn("[getAllPages] Stopped at the {}-page cap, so this result may be incomplete. url={}",
                    Constants.FHIR_MAX_SEARCH_PAGES, url);
        }
        return merged;
    }

    /** A missing or entry-less page is the end of the walk. */
    private boolean isEmptyPage(Bundle page) {
        return Objects.isNull(page) || page.getEntry().isEmpty();
    }

    /** Carries the server's reported {@code total} onto the merged bundle, from the first page only. */
    private void carryTotalFromFirstPage(Bundle merged, Bundle page, int offset) {
        if (offset == 0 && page.hasTotal()) {
            merged.setTotal(page.getTotal());
        }
    }

    /** Appends the page's entries that have not been seen earlier in this search. */
    private void mergeUniqueEntries(Bundle merged, Bundle page, Set<String> seenEntryIds) {
        for (Bundle.BundleEntryComponent entry : page.getEntry()) {
            if (isFirstOccurrence(entry, seenEntryIds)) {
                merged.addEntry(entry);
            }
        }
    }

    /**
     * True once the offset has passed a {@code total} the server reported. The server reports `total`
     * only when it has fully resolved the search — which in practice means the result fitted in this
     * page — and omits it once the result set spans pages. So a reported total the offset has already
     * passed is a reliable end, and skipping the extra "is there more?" request keeps small result sets
     * at the single GET they used to be.
     */
    private boolean reportedTotalReached(Bundle page, int offset) {
        return page.hasTotal() && offset >= page.getTotal();
    }

    /**
     * The {@code _count} carried by {@code url}, which doubles as the paging stride, or -1 when the URL
     * carries none and therefore cannot be paged by offset.
     */
    private int extractPageSize(String url) {
        Matcher matcher = COUNT_PARAM_PATTERN.matcher(url);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : -1;
    }

    /**
     * True when {@code entry} has not been seen earlier in this search, recording it as seen. An entry
     * with no resolvable id counts as new, there being nothing to compare it on.
     */
    private boolean isFirstOccurrence(Bundle.BundleEntryComponent entry, Set<String> seenEntryIds) {
        if (Objects.isNull(entry) || Objects.isNull(entry.getResource())) {
            return true;
        }
        String entryId = entry.getResource().getIdElement().toUnqualifiedVersionless().getValue();
        return StringUtils.isBlank(entryId) || seenEntryIds.add(entryId);
    }

    /**
     * True if {@code url} has an actual resource path segment after "/fhir/" (e.g. "RelatedPerson"),
     * as opposed to a bare base-endpoint URL. A "next" link missing its resource segment would
     * otherwise be sent as-is and rejected outright by the FHIR server's auth interceptor, turning a
     * normal end-of-pagination case into a spurious request failure.
     */
    private boolean isResourceSearchUrl(String url) {
        int fhirSegmentIndex = url.indexOf("/fhir/");
        return fhirSegmentIndex >= 0 && url.length() > fhirSegmentIndex + "/fhir/".length();
    }

    private Bundle fetchBundle(String requestUri) {
        return fetchBundle(requestUri, false);
    }

    private Bundle fetchBundle(String requestUri, boolean bypassSearchCache) {
        return fetchBundle(requestUri, bypassSearchCache,
                requestEntity -> restTemplate.exchange(requestUri, HttpMethod.GET, requestEntity, String.class));
    }

    private Bundle fetchBundle(URI requestUri) {
        return fetchBundle(requestUri.toString(), false,
                requestEntity -> restTemplate.exchange(requestUri, HttpMethod.GET, requestEntity, String.class));
    }

    private Bundle fetchBundle(String requestUri, boolean bypassSearchCache,
            Function<HttpEntity<?>, ResponseEntity<String>> exchange) {
        String loggableUri = redactQueryValues(requestUri);
        log.debug("[getBatchRequest] FHIR GET -> {}", loggableUri);
        HttpHeaders headers = buildHeaders();
        if (bypassSearchCache) {
            headers.setCacheControl(CacheControl.noCache().getHeaderValue());
        }
        HttpEntity<?> requestEntity = new HttpEntity<>(headers);
        return withFhirClientPermit("getBatchRequest " + loggableUri, () -> {
            long startedAt = System.currentTimeMillis();
            try {
                HttpEntity<String> res = exchange.apply(requestEntity);
                Bundle bundle = fhirContext.newJsonParser().parseResource(Bundle.class, res.getBody());
                int entryCount = (bundle != null && bundle.getEntry() != null) ? bundle.getEntry().size() : 0;
                long durationMs = System.currentTimeMillis() - startedAt;
                if (durationMs >= fhirClientProperties.getSlowGetMs()) {
                    log.info("[getBatchRequest] Slow FHIR GET responded 200, entry count={}, durationMs={}, url={}",
                            entryCount, durationMs, loggableUri);
                } else {
                    log.debug("[getBatchRequest] FHIR responded 200, entry count={}, durationMs={}, url={}",
                            entryCount, durationMs, loggableUri);
                }
                return bundle;
            } catch (DataNotFoundException e) {
                // The shared RestTemplate's error handler (RestTemplateResponseErrorHandler) remaps a 404
                // response into this exception rather than HttpClientErrorException.NotFound - catch the
                // type that is actually thrown. Only a genuine 404 is treated as "no resources"; any other
                // ServicesException (BadRequest, conflict, etc.) is left to propagate so callers cannot
                // mistake a real FHIR failure for an empty result.
                log.warn("[getBatchRequest] FHIR returned 404 (no resources at offset), treating as empty bundle. url={}, message={}", loggableUri, e.getMessage());
                return new Bundle();
            }
        });
    }

    /**
     * Constructs an {@link HttpEntity} without a body, containing only headers necessary for the request.
     * <p>
     * This method prepares an {@link HttpEntity} with headers including client identification and authorization token,
     * both retrieved from {@link CommonUtil}, and sets the content type to JSON. This entity can be used for GET requests
     * where a request body is not required.
     * </p>
     *
     * @return An {@link HttpEntity} with necessary headers and no body.
     */
    public HttpEntity constructRequestEntityWithoutBundle() {
        return new HttpEntity<>(buildHeaders());
    }

    /**
     * Builds HTTP headers for FHIR server requests, omitting null values to avoid NullPointerException
     * in OkHttp3 which does not accept null header values.
     * <p>
     * Every FHIR call fhir-mapper makes - bundle writes, deletes and reads alike - is assembled
     * here, which is why {@link #RETRY_ON_VERSION_CONFLICT_HEADER} is set at this level rather
     * than on the bundle path alone: {@link #delete(String)} and
     * {@link #constructRequestEntityWithoutBundle()} are writes that never go through
     * {@link #constructRequestEntity(Bundle)}. On a read the header is inert, since fhir-server
     * only consults it from the {@code STORAGE_VERSION_CONFLICT} pointcut, which fires during
     * writes. It is also inert against any fhir-server that has not enabled
     * {@code hapi.fhir.userRequestRetryVersionConflictsInterceptorEnabled}, so the two halves of
     * UHIS-3223 can deploy in either order.
     * </p>
     */
    private HttpHeaders buildHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set(RETRY_ON_VERSION_CONFLICT_HEADER,
                String.format(RETRY_ON_VERSION_CONFLICT_VALUE, versionConflictMaxRetries));
        String client = CommonUtil.getClient();
        if (StringUtils.isBlank(client)) {
            client = "mob";
        }
        String authToken = CommonUtil.getAuthToken();
        headers.set(Constants.CLIENT, client);
        // CommonUtil.getAuthToken() now returns null when the context holds only the
        // internal-assertion placeholder, so that case lands here too. The explicit
        // placeholder check is belt-and-braces for any caller that builds the header itself:
        // "Bearer internal-assertion" is non-blank AND correctly prefixed, so it passed the old
        // contains("null") guard and reached auth-service, which cannot parse it.
        if (Objects.nonNull(authToken) && !authToken.contains("null")
                && !authToken.contains(
                        com.mdtlabs.coreplatform.commonservice.common.Constants.INTERNAL_ASSERTION_AUTH_PLACEHOLDER)) {
            headers.set(Constants.AUTHORIZATION, authToken);
        } else {
            // Not an error: on the assertion fast path the X-Internal-Assertion header added by
            // RestTemplateConfig's interceptor is what authenticates this call.
            log.debug("buildHeaders - omitting Authorization header; relying on internal assertion. authToken={}",
                    authToken);
        }
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    /**
     * Constructs an {@link HttpEntity} with a FHIR {@link Bundle} as the body and necessary headers.
     * <p>
     * This method serializes a FHIR {@link Bundle} into a JSON string using HAPI FHIR's {@link IParser}.
     * It then constructs an {@link HttpEntity} object containing this JSON string as the body and sets
     * the necessary HTTP headers, including client identification and authorization token (retrieved from
     * {@link CommonUtil}), and sets the content type to JSON. This {@link HttpEntity} is suitable for
     * sending FHIR resources to a server via POST requests.
     * </p>
     * <p>
     * Only the entry count and the serialized length are logged, at DEBUG. The bundle JSON carries
     * patient personal data (name, phone, DOB, address, national id) and is never logged (UHIS-3144).
     * </p>
     *
     * @param bundle The FHIR {@link Bundle} to be serialized and sent in the request body.
     * @return An {@link HttpEntity} containing the serialized FHIR {@link Bundle} and necessary headers.
     */
    public HttpEntity constructRequestEntity(Bundle bundle) {
        IParser parser = fhirContext.newJsonParser();
        String bundleDto = parser.encodeResourceToString(bundle);
        log.debug("FHIR bundle entries={} chars={}", bundle.getEntry().size(), bundleDto.length());
        return new HttpEntity<>(bundleDto, buildHeaders());
    }

    public void delete(String url) {
        withFhirClientPermit("delete " + url, () -> {
            HttpEntity<Object> entity = new HttpEntity<>(buildHeaders());
            restTemplate.exchange(url, HttpMethod.DELETE, entity, String.class);
        });
    }

    public Patient getPatientById(String url) {
        return withFhirClientPermit("getPatientById " + url, () -> {
            HttpEntity<Object> entity = new HttpEntity<>(buildHeaders());

            // Use the exchange method to send the GET request with headers
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);

            // Return the body of the response
            // Parse the JSON string
            return Objects.isNull(response.getBody()) ?
                    null : fhirContext.newJsonParser().parseResource(Patient.class, response.getBody());
        });
    }

    /**
     *
     * Get the encounter by encounter id from fhir server, searching every district partition
     * ({@link #getReadBaseUrl()}). Prefer {@link #getEncounterByIdForCurrentUser(String)} unless
     * the encounter may legitimately belong to a district other than the caller's.
     *
     * @param id - the unique id of the encounter.
     * @return An {@link Encounter} the encounter of the incoming id
     */
    public Encounter getEncounterById(String id) {
        return getEncounterById(id, getReadBaseUrl());
    }

    /**
     * Same as {@link #getEncounterById(String)}, but scoped to the calling user's own district
     * (UHIS-1885) - see {@link #getReadBaseUrlForCurrentUser()}.
     */
    public Encounter getEncounterByIdForCurrentUser(String id) {
        return getEncounterById(id, getReadBaseUrlForCurrentUser());
    }

    private Encounter getEncounterById(String id, String readBaseUrl) {
        return withFhirClientPermit("getEncounterById " + id, () -> {
            HttpEntity<Object> entity = new HttpEntity<>(buildHeaders());

            // Use the exchange method to send the GET request with headers
            ResponseEntity<String> response = restTemplate.exchange(StringUtil.concatString(readBaseUrl, "Encounter/", id), HttpMethod.GET, entity, String.class);

            // Return the body of the response
            // Parse the JSON string
            return Objects.isNull(response.getBody()) ?
                    null : fhirContext.newJsonParser().parseResource(Encounter.class, response.getBody());
        });
    }

    /**
     *
     * Get the observation by observation id from fhir server, searching every district partition
     * ({@link #getReadBaseUrl()}). Prefer {@link #getObservationByIdForCurrentUser(String)} unless
     * the observation may legitimately belong to a district other than the caller's.
     *
     * @param id - the unique id of the observation.
     * @return An {@link org.hl7.fhir.r4.model.Observation} the observation of the incoming id
     */
    public Observation getObservationById(String id) {
        return getObservationById(id, getReadBaseUrl());
    }

    /**
     * Same as {@link #getObservationById(String)}, but scoped to the calling user's own district
     * (UHIS-1885) - see {@link #getReadBaseUrlForCurrentUser()}.
     */
    public Observation getObservationByIdForCurrentUser(String id) {
        return getObservationById(id, getReadBaseUrlForCurrentUser());
    }

    private Observation getObservationById(String id, String readBaseUrl) {
        return withFhirClientPermit("getObservationById " + id, () -> {
            HttpEntity<Object> entity = new HttpEntity<>(buildHeaders());

            // Use the exchange method to send the GET request with headers
            ResponseEntity<String> response = restTemplate.exchange(StringUtil.concatString(readBaseUrl, "Observation/", id), HttpMethod.GET, entity, String.class);

            // Return the body of the response
            // Parse the JSON string
            return Objects.isNull(response.getBody()) ?
                    null : fhirContext.newJsonParser().parseResource(Observation.class, response.getBody());
        });
    }

    /**
     *
     * Get bundle from the fhir server based on request bundle, searching every district partition
     * ({@link #getReadBaseUrl()}). Prefer {@link #getBundleForCurrentUser(Bundle)} unless the
     * request may legitimately span districts. This is a read-only batch of GETs; never put a
     * write entry in it, since a write to {@code _ALL} lands in the default partition.
     *
     * @param requestBundle  The request FHIR Bundle entity
     * @return response FHIR Bundle entity
     */
    public Bundle getBundle(Bundle requestBundle) {
        return getBundle(requestBundle, getReadBaseUrl());
    }

    /**
     * Same as {@link #getBundle(Bundle)}, but scoped to the calling user's own district
     * (UHIS-1885) - see {@link #getReadBaseUrlForCurrentUser()}.
     */
    public Bundle getBundleForCurrentUser(Bundle requestBundle) {
        return getBundle(requestBundle, getReadBaseUrlForCurrentUser());
    }

    private Bundle getBundle(Bundle requestBundle, String readBaseUrl) {
        return withFhirClientPermit("getBundle", () -> {
            HttpEntity<Bundle> entity = constructRequestEntity(requestBundle);
            ResponseEntity<String> response = restTemplate.exchange(
                    readBaseUrl,
                    HttpMethod.POST,
                    entity,
                    String.class
            );
            // Return the body of the response
            // Parse the JSON string
            return Objects.isNull(response.getBody()) ?
                    null : fhirContext.newJsonParser().parseResource(Bundle.class, response.getBody());
        });
    }

    /**
     * <p>
     * Get Site related Organization details of a Patient.
     * </p>
     * <p>
     * Scoped to the calling user's district (UHIS-3529): its only caller resolves a member found by
     * a national-id/name/phone identity lookup that is itself limited to the caller's district.
     * </p>
     *
     * @param memberId {@link String} - Patient Member ID
     * @return A {@link Map} containing patient details and its correspondent organization details.
     */
    public Map<String, Object> getSiteDetails(String memberId) {
        Map<String, Object> response = new HashMap<>();
        if (Objects.nonNull(memberId)) {
            String url = String.format(Constants.GET_PATIENT_BY_PATIENT_REFERENCE, memberId)
                    .concat(Constants.INCLUDE_PATIENT_ORGANIZATION).concat(Constants.PATIENT_ACTIVE_STATUS);
            Bundle bundle = getBatchRequestForCurrentUser(url);
            Patient patient = null;
            Organization organization = null;
            if (!bundle.getEntry().isEmpty()) {
                for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
                    if (entry.getResource().getResourceType().equals(ResourceType.Organization)) {
                        organization = (Organization) entry.getResource();
                    }
                    if (entry.getResource().getResourceType().equals(ResourceType.Patient)) {
                        patient = (Patient) entry.getResource();
                    }
                }
            }
            response.put(FhirConstants.PATIENT, patient);
            response.put(FhirConstants.ORGANIZATION, organization);
        }
        return response;
    }

    /**
     * <p>
     * Get Related person details based on the given URL.
     * </p>
     * <p>
     * Scoped to the calling user's district (UHIS-3529): used for the identity duplicate lookup, which
     * must not search across district partitions.
     * </p>
     *
     * @param url - A {@link String} variable with FHIR url.
     * @return {@link RelatedPerson} Retrieved Related person details.
     */
    public RelatedPerson getRelatedPerson(String url) {
        RelatedPerson relatedPersonbyId = null;
        Bundle bundle = getBatchRequestForCurrentUser(url);
        if (Objects.nonNull(bundle.getEntry()) && !bundle.getEntry().isEmpty()) {
            relatedPersonbyId = (RelatedPerson) bundle.getEntry().getFirst().getResource();
        }
        return relatedPersonbyId;
    }


}
