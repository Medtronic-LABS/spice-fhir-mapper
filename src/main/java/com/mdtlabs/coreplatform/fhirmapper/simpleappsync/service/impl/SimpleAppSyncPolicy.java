package com.mdtlabs.coreplatform.fhirmapper.simpleappsync.service.impl;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;

/**
 * <p>
 * What the SimpleApp synchronisation may read and write, so that even the job user's token cannot be used for more than
 * simple-integration-service does:
 * </p>
 * <ul>
 *   <li>{@code /resource} and {@code /changes} read only the configured types ({@code SIMPLEAPP_SYNC_RESOURCE_TYPES});</li>
 *   <li>a Subscription must be simple-integration-service's own REST hook: id {@code simpleapp-<partition>-<type>},
 *       criteria {@code <Type>?} for a configured type ({@code SIMPLEAPP_SUBSCRIPTION_RESOURCE_TYPES}), endpoint
 *       {@code <SIMPLEAPP_HOOK_BASE_URL>/<partition>/<Type>}, no payload (fhir-server then sends an empty notification, so no
 *       resource and no patient data travels on the hook), and no header but the hook token. Without a hook URL no
 *       Subscription is written.</li>
 * </ul>
 *
 * @author UHIS Team
 * @since Dec 08, 2026
 */
@Component
public class SimpleAppSyncPolicy {

    private static final String LIST_SEPARATOR = ",";
    private static final String HEADER_SEPARATOR = ":";
    private static final String PATH_SEPARATOR = "/";
    private static final String PARTITION_SEPARATOR = "-";

    private final Set<String> readableTypes;
    private final Set<String> subscriptionTypes;
    private final String hookBaseUrl;

    /**
     * @param readableTypes     comma-separated types {@code /resource} and {@code /changes} may read
     * @param subscriptionTypes comma-separated types a Subscription may watch
     * @param hookBaseUrl       simple-integration-service's hook URL; blank refuses every Subscription
     */
    public SimpleAppSyncPolicy(@Value(Constants.SIMPLEAPP_SYNC_PROP_RESOURCE_TYPES) String readableTypes,
            @Value(Constants.SIMPLEAPP_SYNC_PROP_SUBSCRIPTION_TYPES) String subscriptionTypes,
            @Value(Constants.SIMPLEAPP_SYNC_PROP_HOOK_BASE_URL) String hookBaseUrl) {
        this.readableTypes = parseTypes(readableTypes);
        this.subscriptionTypes = parseTypes(subscriptionTypes);
        this.hookBaseUrl = StringUtils.stripEnd(StringUtils.trimToEmpty(hookBaseUrl), PATH_SEPARATOR);
    }

    /**
     * @return {@code type} when the synchronisation reads it
     * @throws BadRequestException when it does not
     */
    public String requireReadableType(String type) {
        if (Objects.isNull(type) || !readableTypes.contains(type)) {
            throw new BadRequestException(Constants.SIMPLEAPP_SYNC_TYPE_NOT_ALLOWED, List.of(String.valueOf(type)));
        }
        return type;
    }

    /**
     * Refuses any Subscription other than simple-integration-service's REST hook of one type in {@code partitionId}.
     * Nothing the caller sent is quoted back (a header may carry the hook token).
     *
     * @throws BadRequestException naming the first rule the Subscription breaks
     */
    public void requireOwnSubscription(int partitionId, String id, String criteria, String endpoint, String payload, List<String> headers) {
        if (hookBaseUrl.isEmpty()) {
            throw refused("no hook URL is configured for fhir-mapper (SIMPLEAPP_HOOK_BASE_URL)");
        }
        String type = Strings.CS.removeEnd(criteria, Constants.SIMPLEAPP_SYNC_SUBSCRIPTION_CRITERIA_SUFFIX);
        if (Objects.isNull(criteria) || !criteria.endsWith(Constants.SIMPLEAPP_SYNC_SUBSCRIPTION_CRITERIA_SUFFIX)
                || Objects.isNull(type) || !subscriptionTypes.contains(type)) {
            throw refused("the criteria must be <Type>? for one of " + subscriptionTypes);
        }
        if (!(Constants.SIMPLEAPP_SYNC_SUBSCRIPTION_ID_PREFIX + partitionId + PARTITION_SEPARATOR + type.toLowerCase(Locale.ROOT)).equals(id)) {
            throw refused("the id must be " + Constants.SIMPLEAPP_SYNC_SUBSCRIPTION_ID_PREFIX + "<partition>-<type>");
        }
        if (!(hookBaseUrl + PATH_SEPARATOR + partitionId + PATH_SEPARATOR + type).equals(endpoint)) {
            throw refused("the endpoint must be the SimpleApp hook URL of the partition and type");
        }
        if (StringUtils.isNotBlank(payload)) {
            throw refused("a Subscription has no payload: the hook carries no resource");
        }
        List<String> sent = Objects.isNull(headers) ? List.of() : headers.stream().filter(StringUtils::isNotBlank).toList();
        if (sent.size() > 1 || sent.stream().anyMatch(header -> !isHookTokenHeader(header))) {
            throw refused("the only header allowed is " + Constants.SIMPLEAPP_SYNC_HOOK_TOKEN_HEADER);
        }
    }

    private static boolean isHookTokenHeader(String header) {
        int separator = header.indexOf(HEADER_SEPARATOR);
        return separator > 0 && Constants.SIMPLEAPP_SYNC_HOOK_TOKEN_HEADER.equalsIgnoreCase(header.substring(0, separator).trim())
                && StringUtils.isNotBlank(header.substring(separator + 1));
    }

    private static BadRequestException refused(String rule) {
        return new BadRequestException(Constants.SIMPLEAPP_SYNC_SUBSCRIPTION_NOT_ALLOWED, List.of(rule));
    }

    /** The configured types: trimmed, distinct; a name that is not a FHIR type name is a startup error. */
    static Set<String> parseTypes(String configured) {
        Set<String> types = new LinkedHashSet<>();
        for (String name : StringUtils.defaultString(configured).split(LIST_SEPARATOR)) {
            String type = name.trim();
            if (type.isEmpty()) {
                continue;
            }
            if (!Constants.SIMPLEAPP_SYNC_TYPE.matcher(type).matches()) {
                throw new IllegalStateException("A SimpleApp synchronisation resource type must be a FHIR type name: " + type);
            }
            types.add(type);
        }
        return Set.copyOf(types);
    }
}
