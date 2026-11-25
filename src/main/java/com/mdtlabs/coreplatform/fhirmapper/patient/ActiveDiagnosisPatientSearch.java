package com.mdtlabs.coreplatform.fhirmapper.patient;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;

/**
 * Shared Patient-search clauses for an active Hypertension or Diabetes diagnosis.
 * Community My Patients and the nurse dashboard diagnosis counts both use this builder so the
 * identifier system and active-diagnosis SearchParameter stay one implementation.
 * <p>
 * My Patients applies the enrollment/NCD encounter gate ({@link #appendEncounterTypeFilter(String)}).
 * The dashboard diagnosis counts ({@link #diagnosisPatientCountUrl}) leave it out on purpose: an active
 * diagnosis Condition is only written by registration, NCD medical review, confirm-diagnosis and
 * patient-status flows, so it already implies an enrolled/NCD patient. The {@code _has:Encounter}
 * reverse join is the most expensive part of the query, and prod measurements gave identical counts
 * without it.
 */
public final class ActiveDiagnosisPatientSearch {

    private ActiveDiagnosisPatientSearch() {
    }

    /**
     * Appends one {@code _has:Condition:subject:active-diagnosis} clause. The custom SearchParameter
     * emits the diagnosis identifier only when that same Condition is clinically active.
     *
     * @param url     search URL so far
     * @param disease diagnosis identifier value, {@link Constants#HYPERTENSION} or {@link Constants#DIABETES}
     * @return URL with the clause appended
     */
    public static String appendActiveDiagnosisClause(String url, String disease) {
        return StringUtil.concatString(url, Constants.HAS_CONDITION_ACTIVE_DIAGNOSIS,
                FhirIdentifierConstants.PATIENT_STATUS_DIAGNOSIS_SYSTEM_URL, Constants.VERTICAL_BAR, disease);
    }

    /**
     * Appends the diagnosis clause for a My Patients health-condition chip.
     * {@code both} appends Diabetes and then Hypertension, which FHIR ANDs.
     * An unknown or missing value leaves the URL unchanged.
     *
     * @param url              search URL so far
     * @param healthCondition  chip value ({@code hypertension}, {@code diabetes}, or {@code both})
     * @return URL with the matching active-diagnosis clause(s)
     */
    public static String appendHealthCondition(String url, String healthCondition) {
        if (Objects.isNull(healthCondition)) {
            return url;
        }
        switch (healthCondition.toLowerCase(Locale.ROOT)) {
            case Constants.DIABETES_LOWERCASE:
                return appendActiveDiagnosisClause(url, Constants.DIABETES);
            case Constants.HYPERTENSION_LOWERCASE:
                return appendActiveDiagnosisClause(url, Constants.HYPERTENSION);
            case Constants.BOTH_LOWERCASE:
                return appendActiveDiagnosisClause(
                        appendActiveDiagnosisClause(url, Constants.DIABETES), Constants.HYPERTENSION);
            default:
                return url;
        }
    }

    /**
     * Restricts the search to patients who have an enrollment or NCD encounter.
     *
     * @param url search URL so far
     * @return URL with the encounter-type identifier filter appended
     */
    public static String appendEncounterTypeFilter(String url) {
        return StringUtil.concatString(url, Constants.HAS_ENCOUNTER_TYPE_IDENTIFIER,
                FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, Constants.VERTICAL_BAR, Constants.ENROLLMENT,
                Constants.COMMA, FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, Constants.VERTICAL_BAR,
                Constants.NCD);
    }

    /**
     * Builds {@code union-id} identifiers in the same form as the community patient list.
     * A null list is left to the caller: the patient list still fails rather than dropping the filter.
     *
     * @param villageIds village ids already scoped to one chiefdom
     * @return identifier tokens
     */
    public static List<String> unionIdentifiers(List<String> villageIds) {
        return villageIds.stream()
                .map(villageId -> StringUtil.concatString(FhirIdentifierConstants.UNION_SYSTEM_URL,
                        Constants.VERTICAL_BAR, villageId))
                .toList();
    }

    /**
     * Restricts the search to patients whose registration completed inside the range, using the
     * Patient {@code enrollment-at} SearchParameter, which My Patients' registration-date filter also
     * uses. The bounds are used as given, so a caller that passes the dashboard's date range gets the
     * same instants the {@code registered} metric uses.
     *
     * @param url       search URL so far
     * @param startDate inclusive range start
     * @param endDate   inclusive range end
     * @return URL with the {@code enrollment-at} ge/le clauses appended
     */
    public static String appendEnrollmentDateRange(String url, String startDate, String endDate) {
        return StringUtil.concatString(url,
                Constants.PATIENT_ENROLLMENT_AT, Constants.FHIR_DATE_GREATER_OR_EQUAL, startDate,
                Constants.PATIENT_ENROLLMENT_AT, Constants.FHIR_DATE_LESS_OR_EQUAL, endDate);
    }

    /**
     * Patient {@code _summary=count} URL for one diagnosis cohort inside a resolved village set,
     * limited to patients registered inside a date range. The range filters the patient population
     * by registration completion; it never looks at when the diagnosis was recorded. When either
     * bound is null no date clause is added. An empty village set is rejected so the identifier
     * filter cannot be omitted. No enrollment/NCD encounter gate is applied (see the class Javadoc).
     *
     * @param villageIds      chiefdom village ids; required and non-empty
     * @param healthCondition {@code hypertension}, {@code diabetes}, or {@code both}
     * @param startDate       inclusive registration range start, or null for no date filter
     * @param endDate         inclusive registration range end, or null for no date filter
     * @return the count URL
     */
    public static String diagnosisPatientCountUrl(List<Long> villageIds, String healthCondition,
            String startDate, String endDate) {
        List<String> identifiers = unionIdentifiers(toVillageIdStrings(villageIds));
        if (identifiers.isEmpty()) {
            throw new IllegalArgumentException("Village scope is required for a diagnosis patient count");
        }
        String scoped = StringUtil.concatString(Constants.PATIENT_TOTAL_PARAMS,
                String.format(Constants.PATIENT_IDENTIFIER, String.join(Constants.COMMA, identifiers)));
        String diagnosed = appendHealthCondition(scoped, healthCondition);
        if (diagnosed.equals(scoped)) {
            throw new IllegalArgumentException("Unsupported diagnosis count: " + healthCondition);
        }
        String eligible = diagnosed;
        if (Objects.nonNull(startDate) && Objects.nonNull(endDate)) {
            eligible = appendEnrollmentDateRange(eligible, startDate, endDate);
        }
        return StringUtil.concatString(eligible, Constants.AND, Constants.TOTAL_COUNT_PARAM);
    }

    private static List<String> toVillageIdStrings(List<Long> villageIds) {
        if (Objects.isNull(villageIds) || villageIds.isEmpty()) {
            return List.of();
        }
        return villageIds.stream().filter(Objects::nonNull).map(String::valueOf).toList();
    }
}
