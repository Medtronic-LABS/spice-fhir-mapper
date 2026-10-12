package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.List;
import java.util.Objects;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.RelatedPerson;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;

/**
 * Shared RelatedPerson identifier helpers used by nurse registration ({@code PatientConverter})
 * and community/offline member creation ({@code FhirMapper}).
 */
public final class RelatedPersonIdentifiers {

    private RelatedPersonIdentifiers() {
    }

    private record DemographicValues(String idType, String nationalId, String unionVillageId, String subVillageId,
            String patientId, String qrCode) {
    }

    /**
     * Updates an existing identifier for the given system, or adds one when missing and value is present.
     */
    public static void setOrAdd(List<Identifier> identifiers, String system, String value) {
        if (identifiers == null || value == null) {
            return;
        }
        identifiers.stream()
                .filter(identifier -> system.equals(identifier.getSystem()))
                .findFirst()
                .ifPresentOrElse(identifier -> identifier.setValue(value),
                        () -> {
                            if (StringUtils.isNotBlank(value)) {
                                identifiers.add(new Identifier().setSystem(system).setValue(value));
                            }
                        });
    }

    /**
     * Updates an existing identifier on a RelatedPerson, or adds one when missing and value is present.
     */
    public static void setOrAdd(RelatedPerson relatedPerson, String system, String value) {
        if (relatedPerson == null) {
            return;
        }
        setOrAdd(relatedPerson.getIdentifier(), system, value);
    }

    /**
     * Adds an identifier only when the system is not already present and value is non-blank.
     */
    public static void addIfAbsent(List<Identifier> identifiers, String system, String value) {
        if (identifiers == null || StringUtils.isBlank(value)) {
            return;
        }
        boolean exists = identifiers.stream().anyMatch(identifier -> system.equals(identifier.getSystem()));
        if (!exists) {
            identifiers.add(new Identifier().setSystem(system).setValue(value));
        }
    }

    /**
     * Persists {@code base-entity-id} on RelatedPerson (upsert).
     */
    public static void applyBaseEntityId(RelatedPerson relatedPerson, String baseEntityId) {
        if (StringUtils.isBlank(baseEntityId)) {
            return;
        }
        setOrAdd(relatedPerson, FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL, baseEntityId);
    }

    /**
     * Demographic identifiers shared by nurse register and offline/community member create.
     */
    private static void applyDemographicIdentifiers(List<Identifier> identifiers, DemographicValues values) {
        if (identifiers == null || values == null) {
            return;
        }
        if (StringUtils.isNotEmpty(values.idType())) {
            setOrAdd(identifiers, FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL, values.idType());
        }
        if (StringUtils.isNotEmpty(values.nationalId())) {
            setOrAdd(identifiers, FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID, values.nationalId());
        }
        if (values.unionVillageId() != null) {
            setOrAdd(identifiers, FhirIdentifierConstants.UNION_SYSTEM_URL, values.unionVillageId());
        }
        if (values.subVillageId() != null) {
            setOrAdd(identifiers, FhirIdentifierConstants.VILLAGE_SYSTEM_URL, values.subVillageId());
        }
        if (StringUtils.isNotEmpty(values.patientId())) {
            setOrAdd(identifiers, FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, values.patientId());
        }
        if (values.qrCode() != null) {
            setOrAdd(identifiers, FhirIdentifierConstants.PATIENT_QR_CODE_SYSTEM_URL, values.qrCode());
        }
    }

    /**
     * Demographic identifiers from nurse enrollment request (Patient and RelatedPerson lists).
     */
    public static void applyDemographicIdentifiersFromEnrollment(List<Identifier> identifiers,
            EnrollmentRequestDTO request) {
        if (identifiers == null || request == null) {
            return;
        }
        applyDemographicIdentifiers(identifiers, demographicValuesFromEnrollment(request));
        applyOtherVillageFromEnrollment(identifiers, request);
    }

    private static DemographicValues demographicValuesFromEnrollment(EnrollmentRequestDTO request) {
        String patientId = StringUtils.isNotEmpty(request.getPatientUniqueId()) ? request.getPatientUniqueId() : null;
        if (Objects.isNull(request.getBioData())) {
            return new DemographicValues(null, null, null, null, patientId, request.getQrCode());
        }
        String idType = StringUtils.isNotEmpty(request.getBioData().getIdentityType())
                ? request.getBioData().getIdentityType() : null;
        String nationalId = StringUtils.isNotEmpty(request.getBioData().getIdentityValue())
                ? request.getBioData().getIdentityValue() : null;
        String unionVillageId = Objects.nonNull(request.getBioData().getVillage())
                && Objects.nonNull(request.getBioData().getVillage().getId())
                ? request.getBioData().getVillage().getId().toString() : null;
        String subVillageId = Objects.nonNull(request.getBioData().getSubVillage())
                && Objects.nonNull(request.getBioData().getSubVillage().getId())
                ? request.getBioData().getSubVillage().getId().toString() : null;
        return new DemographicValues(idType, nationalId, unionVillageId, subVillageId, patientId, request.getQrCode());
    }

    private static void applyOtherVillageFromEnrollment(List<Identifier> identifiers, EnrollmentRequestDTO request) {
        if (Objects.nonNull(request.getBioData())
                && StringUtils.isNotBlank(request.getBioData().getOtherVillage())) {
            setOrAdd(identifiers, FhirIdentifierConstants.OTHER_VILLAGE_NAME_URL, request.getBioData().getOtherVillage());
        }
    }

    /**
     * Demographic identifiers from household member DTO (offline/community path).
     */
    public static void applyDemographicIdentifiersFromMember(RelatedPerson relatedPerson, HouseholdMemberDTO member) {
        if (relatedPerson == null || member == null) {
            return;
        }
        applyDemographicIdentifiers(relatedPerson.getIdentifier(), new DemographicValues(
                member.getIdType(),
                member.getNationalId(),
                member.getVillageId() != null ? String.valueOf(member.getVillageId()) : null,
                member.getSubVillageId() != null ? String.valueOf(member.getSubVillageId()) : null,
                member.getPatientId(),
                member.getQrCode()));
        if (StringUtils.isNotBlank(member.getOtherVillage())) {
            setOrAdd(relatedPerson.getIdentifier(), FhirIdentifierConstants.OTHER_VILLAGE_NAME_URL, member.getOtherVillage());
        }
    }

    /**
     * Adds member-created-by identifiers only when absent (immutable after first persist).
     */
    public static void applyCreatorIfAbsent(RelatedPerson relatedPerson, Long spiceUserId, String roleName) {
        if (relatedPerson == null) {
            return;
        }
        if (spiceUserId != null) {
            addIfAbsent(relatedPerson.getIdentifier(),
                    FhirIdentifierConstants.MEMBER_CREATED_BY_SPICE_USER_ID_SYSTEM_URL,
                    String.valueOf(spiceUserId));
        }
        addIfAbsent(relatedPerson.getIdentifier(), FhirIdentifierConstants.MEMBER_CREATED_BY_ROLE_NAME_SYSTEM_URL,
                roleName);
    }

    /**
     * Defaults member-shasthya-kormi-id from the record's creator when the client didn't send an
     * explicit value and the creator's role is SHASTIYA_KORMI. Immutable once set (addIfAbsent), so a
     * later edit by a different role doesn't silently change historical SK attribution.
     */
    public static void applyShasthyaKormiIdIfAbsent(RelatedPerson relatedPerson, Long explicitShasthyaKormiId,
            Long createdBySpiceUserId, String createdByRoleName) {
        if (relatedPerson == null) {
            return;
        }
        if (explicitShasthyaKormiId != null) {
            setOrAdd(relatedPerson, FhirIdentifierConstants.MEMBER_SHASTHYA_KORMI_ID_SYSTEM_URL,
                    String.valueOf(explicitShasthyaKormiId));
            return;
        }
        if (Constants.ROLE_SHASTIYA_KORMI.equals(createdByRoleName) && createdBySpiceUserId != null) {
            addIfAbsent(relatedPerson.getIdentifier(), FhirIdentifierConstants.MEMBER_SHASTHYA_KORMI_ID_SYSTEM_URL,
                    String.valueOf(createdBySpiceUserId));
        }
    }

    /**
     * Resolves creator from provenance with auth-context fallback, then persists if absent.
     */
    public static void applyCreatorFromProvenanceIfAbsent(RelatedPerson relatedPerson, ProvenanceDTO provenance) {
        Long spiceUserId = null;
        String roleName = null;
        if (provenance != null) {
            spiceUserId = provenance.getSpiceUserId();
            roleName = provenance.getSpiceRole();
        }
        UserContextDTO ctx = UserContextHolder.getUserDto();
        if (ctx != null && !Boolean.TRUE.equals(ctx.getIsJobUser())) {
            if (spiceUserId == null) {
                spiceUserId = ctx.getId();
            }
            if (StringUtils.isBlank(roleName) && ctx.getRoles() != null && !ctx.getRoles().isEmpty()) {
                roleName = ctx.getRoles().get(0).getName();
            }
        }
        applyCreatorIfAbsent(relatedPerson, spiceUserId, roleName);
    }

    /**
     * Shared identifiers for nurse register: {@code base-entity-id} plus creator from provenance/context.
     */
    public static void applySharedCrossPathIdentifiersFromProvenance(RelatedPerson relatedPerson,
            String baseEntityId, ProvenanceDTO provenance) {
        applyBaseEntityId(relatedPerson, baseEntityId);
        applyCreatorFromProvenanceIfAbsent(relatedPerson, provenance);
    }

    /**
     * Shared identifiers for offline/community member create: demographic, base-entity-id, and creator.
     */
    public static void applySharedCrossPathIdentifiers(RelatedPerson relatedPerson, HouseholdMemberDTO member) {
        if (member == null) {
            return;
        }
        applyDemographicIdentifiersFromMember(relatedPerson, member);
        applyBaseEntityId(relatedPerson, member.getBaseEntityId());
        applyCreatorIfAbsent(relatedPerson, member.getCreatedBySpiceUserId(), member.getCreatedByRoleName());
    }
}
