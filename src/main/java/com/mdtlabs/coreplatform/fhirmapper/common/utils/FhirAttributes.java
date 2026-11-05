package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.DomainResource;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.IntegerType;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.hl7.fhir.r4.model.StringType;
import org.hl7.fhir.r4.model.Type;

/**
 * Reads and writes {@link FhirAttribute}s while they move from FHIR {@code identifier} to extensions
 * (UHIS-2960).
 *
 * <ul>
 *   <li><b>Reads</b> always handle both shapes: extension first, legacy identifier as fallback.</li>
 *   <li><b>Writes</b> go to the extension (and drop the legacy identifier) when the attribute's phase
 *       is enabled. When it is disabled, a value already living in an extension is kept there
 *       (safe rollback); otherwise the legacy identifier behaviour is reproduced exactly.</li>
 * </ul>
 * Phase flags are set at startup by {@link FhirAttributesConfig}.
 */
public final class FhirAttributes {

    private static volatile boolean phase1Enabled;

    private FhirAttributes() {
    }

    public static void setPhase1Enabled(boolean enabled) {
        phase1Enabled = enabled;
    }

    /** @return true when writes for this attribute go to the extension. */
    public static boolean isWriteEnabled(FhirAttribute attribute) {
        return attribute.getPhase() == 1 && phase1Enabled;
    }

    // ---------------------------------------------------------------- reads

    /** Value as a string: extension first, legacy identifier fallback; null when absent. */
    public static String getString(DomainResource resource, FhirAttribute attribute) {
        if (resource == null) {
            return null;
        }
        Extension extension = findExtension(resource, attribute);
        if (extension != null && extension.getValue() != null) {
            return extension.getValue().primitiveValue();
        }
        return findIdentifier(resource, attribute).map(Identifier::getValue).orElse(null);
    }

    /** Integer value, or null when absent or not a valid integer. */
    public static Integer getInteger(DomainResource resource, FhirAttribute attribute) {
        String value = getString(resource, attribute);
        if (StringUtils.isBlank(value)) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException _) {
            return null;
        }
    }

    /** Long value, or null when absent or not a valid number. */
    public static Long getLong(DomainResource resource, FhirAttribute attribute) {
        String value = getString(resource, attribute);
        if (StringUtils.isBlank(value)) {
            return null;
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException _) {
            return null;
        }
    }

    // ---------------------------------------------------------------- writes

    /**
     * Upsert semantics of {@code RelatedPersonIdentifiers.setOrAdd}: a null value means "not sent"
     * and leaves the stored value unchanged.
     */
    public static void setOrAddKeepOnNull(DomainResource resource, FhirAttribute attribute, String value) {
        if (resource == null || value == null) {
            return;
        }
        write(resource, attribute, value, true);
    }

    /**
     * Upsert semantics of {@code FhirMapper.setOrAddGroupIdentifier}: a null value clears the stored
     * value (legacy blanked the identifier), a blank value is never added.
     */
    public static void setOrAddClearOnNull(DomainResource resource, FhirAttribute attribute, String value) {
        if (resource == null) {
            return;
        }
        write(resource, attribute, value, false);
    }

    /**
     * Append semantics of a plain {@code resource.addIdentifier()}: legacy always appended a new
     * identifier. With the phase enabled the single extension is upserted instead.
     */
    public static void add(DomainResource resource, FhirAttribute attribute, String value) {
        if (resource == null) {
            return;
        }
        if (isWriteEnabled(attribute) || findExtension(resource, attribute) != null) {
            writeExtension(resource, attribute, value);
            return;
        }
        addLegacyIdentifier(resource, attribute, value);
    }

    /**
     * Converts every legacy identifier of the given attributes into its extension and removes the
     * identifier. No-op for attributes whose phase is disabled. Call just before a resource is
     * written so each natural write fully converts it.
     */
    public static void migrate(DomainResource resource, FhirAttribute... attributes) {
        if (resource == null) {
            return;
        }
        for (FhirAttribute attribute : attributes) {
            if (isWriteEnabled(attribute)) {
                String legacyValue = findIdentifier(resource, attribute).map(Identifier::getValue).orElse(null);
                if (findExtension(resource, attribute) == null && StringUtils.isNotBlank(legacyValue)) {
                    resource.addExtension(new Extension(attribute.getExtensionUrl(), toType(attribute, legacyValue)));
                }
                removeLegacyIdentifiers(resource, attribute);
            }
        }
    }

    // ---------------------------------------------------------------- internals

    private static void write(DomainResource resource, FhirAttribute attribute, String value, boolean keepOnBlank) {
        if (isWriteEnabled(attribute) || findExtension(resource, attribute) != null) {
            writeExtension(resource, attribute, value);
            return;
        }
        Optional<Identifier> existing = findIdentifier(resource, attribute);
        if (existing.isPresent()) {
            existing.get().setValue(keepOnBlank ? value : Objects.toString(value, ""));
        } else if (StringUtils.isNotBlank(value)) {
            addLegacyIdentifier(resource, attribute, value);
        }
    }

    /** Sets (or removes, for a blank value) the extension and drops the legacy identifier when enabled. */
    private static void writeExtension(DomainResource resource, FhirAttribute attribute, String value) {
        resource.getExtension().removeIf(extension -> attribute.getExtensionUrl().equals(extension.getUrl()));
        if (StringUtils.isNotBlank(value)) {
            resource.addExtension(new Extension(attribute.getExtensionUrl(), toType(attribute, value)));
        }
        if (isWriteEnabled(attribute)) {
            removeLegacyIdentifiers(resource, attribute);
        }
    }

    private static Type toType(FhirAttribute attribute, String value) {
        if (attribute.getKind() == FhirAttribute.ValueKind.INTEGER) {
            try {
                return new IntegerType(Integer.parseInt(value.trim()));
            } catch (NumberFormatException _) {
                return new StringType(value);
            }
        }
        return new StringType(value);
    }

    private static Extension findExtension(DomainResource resource, FhirAttribute attribute) {
        return resource.getExtension().stream()
                .filter(extension -> attribute.getExtensionUrl().equals(extension.getUrl()))
                .findFirst()
                .orElse(null);
    }

    private static Optional<Identifier> findIdentifier(DomainResource resource, FhirAttribute attribute) {
        return identifiers(resource).stream()
                .filter(identifier -> attribute.getLegacySystem().equals(identifier.getSystem()))
                .findFirst();
    }

    private static void addLegacyIdentifier(DomainResource resource, FhirAttribute attribute, String value) {
        identifiers(resource).add(new Identifier().setSystem(attribute.getLegacySystem()).setValue(value));
    }

    private static void removeLegacyIdentifiers(DomainResource resource, FhirAttribute attribute) {
        identifiers(resource).removeIf(identifier -> attribute.getLegacySystem().equals(identifier.getSystem()));
    }

    /** Live identifier list of the resource types that carry {@link FhirAttribute}s. */
    private static List<Identifier> identifiers(DomainResource resource) {
        return switch (resource) {
            case RelatedPerson relatedPerson -> relatedPerson.getIdentifier();
            case Group group -> group.getIdentifier();
            case Observation observation -> observation.getIdentifier();
            case ServiceRequest serviceRequest -> serviceRequest.getIdentifier();
            case Patient patient -> patient.getIdentifier();
            default -> throw new IllegalArgumentException(
                    "FhirAttributes does not support resource type " + resource.fhirType());
        };
    }
}
