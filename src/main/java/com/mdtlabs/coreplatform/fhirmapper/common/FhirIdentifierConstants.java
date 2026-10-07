package com.mdtlabs.coreplatform.fhirmapper.common;

import java.util.Map;

import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

/**
 * <p>
 * To define the common static parameter used all over the application.
 * </p>
 *
 * @author Nandhakumar Karthikeyan created on Feb 05, 2024
 */
public class FhirIdentifierConstants {

    public static final String BASE_URL = FhirUtils.getFhirIdentifierUrl();
    public static final String PATIENT_ID_SYSTEM_URL = StringUtil.concatString(BASE_URL, "patient-id");
    public static final String MOTHER_PATIENT_ID_SYSTEM_URL = StringUtil.concatString(BASE_URL, "mother-patient-id");
    public static final String VILLAGE_SYSTEM_URL = StringUtil.concatString(BASE_URL, "village-id");
    /** SS (Shasthya Shebika) tagged on an Encounter by the PO/FO who created it; immutable transaction data. */
    public static final String ASSESSMENT_SHASTHYA_SHEBIKA_ID_SYSTEM_URL = StringUtil.concatString(BASE_URL, "assessment-shasthya-shebika-id");
    public static final String UNION_SYSTEM_URL = StringUtil.concatString(BASE_URL, "union-id");
    public static final String UPAZILA_SYSTEM_URL = StringUtil.concatString(BASE_URL, "upazila-id");
    public static final String DECEASED_REASON_URL = StringUtil.concatString(BASE_URL, "deceased-reason");
    public static final String OTHER_VILLAGE_NAME_URL = StringUtil.concatString(BASE_URL, "other-village-name");
    public static final String OBSERVATION_TYPE_SYSTEM_URL = StringUtil.concatString(BASE_URL, "observation-type");
    public static final String VISIT_NUMBER_SYSTEM_URL = StringUtil.concatString(BASE_URL, "visit-count");
    public static final String ENCOUNTER_TYPE_SYSTEM_URL = StringUtil.concatString(BASE_URL, "encounter-type");
    public static final String VITALS_TYPE_SYSTEM_URL = StringUtil.concatString(BASE_URL, "vitals-type");
    public static final String TYPE_SYSTEM_URL =  StringUtil.concatString(BASE_URL, "type");
    public static final String PRESCRIPTION_STATUS_SYSTEM_URL = StringUtil.concatString(BASE_URL, "prescription-status");
    public static final String INVESTIGATION_STATUS_SYSTEM_URL = StringUtil.concatString(BASE_URL, "investigation-status");
    /** Marks whether an ncdmedicalreview Encounter was the patient's first-ever one, set once at creation. */
    public static final String NCD_IS_INITIAL_REVIEW_SYSTEM_URL = StringUtil.concatString(BASE_URL, "ncd-is-initial-review");
    public static final String FOLLOW_UP_ID_SYSTEM_URL = StringUtil.concatString(BASE_URL, "follow-up-id");
    public static final String PREGNANCY_EPISODE_ID_SYSTEM_URL = StringUtil.concatString(BASE_URL, "pregnancy-episode-id");
    public static final String MEDICATION_ID_SYSTEM_URL = StringUtil.concatString(BASE_URL, "medication-id");
    public static final String RELATIONSHIP_SYSTEM_URL = StringUtil.concatString(BASE_URL, "relationship-system");
    public static final String PATIENT_STATUS_SYSTEM_URL = StringUtil.concatString(BASE_URL, "patient-status");
    public static final String CONTACT_TRACING_SYSTEM_URL = StringUtil.concatString(BASE_URL, "tb-contact-tracing-enabled");
    public static final String PATIENT_OLD_STATUS_SYSTEM_URL = StringUtil.concatString(BASE_URL, "patient-old-status");
    public static final String PATIENT_CURRENT_STATUS_SYSTEM_URL = StringUtil.concatString(BASE_URL, "patient-current-status");
    public static final String PATIENT_CURRENT_STATUS_CLOSED_REASON = StringUtil.concatString(BASE_URL, "closed-reason");
    public static final String HOUSEHOLD_NO_SYSTEM_URL = StringUtil.concatString(BASE_URL, "household-number");
    public static final String DISABILITY_PERSONS_COUNT_SYSTEM_URL = StringUtil.concatString(BASE_URL, "disability-persons-count");
    public static final String HOUSEHOLD_HEAD_OCCUPATION_SYSTEM_URL = StringUtil.concatString(BASE_URL, "household-head-occupation");
    public static final String OTHER_OCCUPATION_SYSTEM_URL = StringUtil.concatString(BASE_URL, "other-occupation");
    public static final String HOUSEHOLD_ID_SYSTEM_URL = StringUtil.concatString(BASE_URL, "household-id");
    public static final String HOUSEHOLD_TYPE_SYSTEM_URL = StringUtil.concatString(BASE_URL, "household-type");
    public static final String MONTHLY_INCOME_SYSTEM_URL = StringUtil.concatString(BASE_URL, "monthly-income");
    public static final String MONTHLY_INCOME_RANGE_SYSTEM_URL = StringUtil.concatString(BASE_URL, "monthly-income-range");
    public static final String SHASTHYA_SHEBIKA_ID_SYSTEM_URL = StringUtil.concatString(BASE_URL, "shasthya-shebika-id");
    public static final String IS_HOUSEHOLD_HEAD_SYSTEM_URL = StringUtil.concatString(BASE_URL, "is-household-head");
    public static final String TICKET_TYPE_SYSTEM_URL = StringUtil.concatString(BASE_URL, "ticket-type");
    public static final String REFERRAL_FACILITY_TYPE_SYSTEM_URL = StringUtil.concatString(BASE_URL, "referral-facility-type");
    public static final String TICKET_CATEGORY_SYSTEM_URL = StringUtil.concatString(BASE_URL, "category");
    public static final String FHIR_YES_NO_CODE = "https://fhir.loinc.org/ValueSet/LL3044-6,observation";
    public static final String CONDITION_SYSTEM_URL = StringUtil.concatString(BASE_URL, "condition");
    public static final String LAB_TEST_KEY_NAME_URL = StringUtil.concatString(BASE_URL, "lab-test-name");
    public static final String LAB_TEST_ID_URL = StringUtil.concatString(BASE_URL, "lab-test-id");
    public static final String CONDITION_DISEASE_TYPE_URL = StringUtil.concatString(BASE_URL, "disease-type");
    public static final String ORGANIZATION_ID_SYSTEM_URL = StringUtil.concatString(BASE_URL, "organization-id");
    public static final String COUNTRY_ID_SYSTEM_URL = StringUtil.concatString(BASE_URL, "country-id");
    public static final String PHONE_TYPE_SYSTEM_URL = StringUtil.concatString(BASE_URL, "phone");
    public static final String PHONE_CATEGORY_SYSTEM_URL = StringUtil.concatString(BASE_URL, "phone-category");
    public static final String MODIFIED_DATE_SYSTEM_URL = StringUtil.concatString(BASE_URL, "modified-time");
    public static final String IMMUNIZATION = StringUtil.concatString(BASE_URL, "immunization");
    public static final String EXTENSION_AGE_GROUP_TYPE = StringUtil.concatString(BASE_URL, "age-group-type");
    public static final String EXTENSION_AGE_GROUP_VALUE = StringUtil.concatString(BASE_URL, "age-group-value");
    public static final String EXTENSION_SCHEDULED_DATE = StringUtil.concatString(BASE_URL, "scheduled-date");
    public static final String EXTENSION_LAST_SERVICE_DATE = StringUtil.concatString(BASE_URL, "last-service-date");
    public static final String DEVICE_REQUEST_TYPE_SYSTEM_URL = StringUtil.concatString(BASE_URL, "device-request-type");
    public static final String PROCEDURE_TYPE_SYSTEM_URL = StringUtil.concatString(BASE_URL, "procedure-type");
    public static final String PATIENT_QR_CODE_SYSTEM_URL = StringUtil.concatString(BASE_URL, "patient-qr-code");
    public static final String HOUSE_NUMBER_SYSTEM_URL = StringUtil.concatString(BASE_URL, "house-number");

    //Extension URL
    public static final String IS_PREGNANT_EXTENSION_URL = StringUtil.concatString(BASE_URL, "fhir/StructureDefinition/pregnant-status");
    public static final String MARITAL_STATUS_EXTENSION_URL = StringUtil.concatString(BASE_URL, "fhir/StructureDefinition/marital-status");
    public static final String DISABILITY_EXTENSION_URL = StringUtil.concatString(BASE_URL, "fhir/StructureDefinition/disability");
    public static final String GUARDIAN_EXTENSION_URL = StringUtil.concatString(BASE_URL, "fhir/StructureDefinition/guardian");
    /** Repeated on Encounter: one extension per value; mobile clinical labels (e.g. normal delivery, high risk). */
    public static final String ASSESSMENT_CUSTOM_STATUS_EXTENSION_URL =
            StringUtil.concatString(BASE_URL, "fhir/StructureDefinition/assessment-custom-status");
    /** General information JSON stored on Encounter for CATARACT, NCD, EYE_CARE assessment types. */
    public static final String GENERAL_INFORMATION_EXTENSION_URL =
            StringUtil.concatString(BASE_URL, "fhir/StructureDefinition/general-information");
    /** Camp type stored on Encounter for CATARACT, NCD, EYE_CARE assessments. */
    public static final String GENERAL_INFORMATION_CAMP_TYPE_EXTENSION_URL =
            StringUtil.concatString(BASE_URL, "fhir/StructureDefinition/camp_type");
    /** Camp date stored on Encounter for CATARACT, NCD, EYE_CARE assessments. */
    public static final String GENERAL_INFORMATION_CAMP_DATE_EXTENSION_URL =
            StringUtil.concatString(BASE_URL, "fhir/StructureDefinition/camp_date");
    /** Identifier system used to make camp type searchable on Encounter. */
    public static final String GENERAL_INFORMATION_CAMP_TYPE_IDENTIFIER_SYSTEM_URL =
            StringUtil.concatString(BASE_URL, "/camp_type");
    public static final String GEOLOCATION_EXTENSION_URL = "http://hl7.org/fhir/StructureDefinition/geolocation";
    /** Patient's controlled/uncontrolled status stamped on the ncdmedicalreview Encounter. */
    public static final String NCD_PATIENT_STATUS_EXTENSION_URL =
            StringUtil.concatString(BASE_URL, "fhir/StructureDefinition/ncd-patient-status");
    /** symptomsLog.compliance stamped on the ncdmedicalreview Encounter. */
    public static final String NCD_COMPLIANCE_EXTENSION_URL =
            StringUtil.concatString(BASE_URL, "fhir/StructureDefinition/ncd-compliance");
    /** symptomsLog.hasSymptoms stamped on the ncdmedicalreview Encounter. */
    public static final String NCD_HAS_SYMPTOMS_EXTENSION_URL =
            StringUtil.concatString(BASE_URL, "fhir/StructureDefinition/ncd-has-symptoms");

    public static final String CONDITION_DISEASE_URL = StringUtil.concatString(BASE_URL, "diseaseId");
    public static final String IDENTITY_TYPE_SYSTEM_URL =  StringUtil.concatString(BASE_URL, "identity-type");
    public static final String SCREENED_LANDMARK_SYSTEM_URL =  StringUtil.concatString(BASE_URL, "screened-landmark");
    public static final String IDENTITY_VALUE_SYSTEM_URL = StringUtil.concatString(BASE_URL, "identity-value");
    public static final String VIRTUAL_ID_SYSTEM_URL = StringUtil.concatString(BASE_URL, "virtual-id");
    public static final String PROGRAM_ID_SYSTEM_URL = StringUtil.concatString(BASE_URL, "program-id");
    public static final String CARE_PLAN_SYSTEM_URL = StringUtil.concatString(BASE_URL, "careplan-type");
    public static final String APPOINTMENT_TYPE_SYSTEM_URL = StringUtil.concatString(BASE_URL, "appointment-type");
    public static final String CONDITION_TYPE_SYSTEM_URL = StringUtil.concatString(BASE_URL, "condition-type");
    /** Code system for disability Condition when creating Patient from member with disability present. */
    public static final String DISABILITY_CONDITION_SYSTEM_URL = StringUtil.concatString(BASE_URL, "disability-condition");
    public static final String MEDICATION_STATEMENT_TYPE_SYSTEM_URL = StringUtil.concatString(BASE_URL,
            "medicationstatement-type");
    public static final String NCD_MEDICAL_REVIEW_STATUS_SYSTEM_URL = StringUtil.concatString(BASE_URL, "ncd",
            "-medicalreview-status");
    public static final String IDENTITY_TYPE_NATIONAL_ID =  StringUtil.concatString(BASE_URL, "national-id");
    /** RelatedPerson: "false" or absent = not yet registered; "true" = already registered. */
    public static final String PATIENT_REGISTERED_SYSTEM_URL = StringUtil.concatString(BASE_URL, "patient-registered");
    public static final String PATIENT_HEALTH_HISTORY_SYSTEM_URL = StringUtil.concatString(BASE_URL, "patient-health-history");
    public static final String MENTAL_HEALTH_SYSTEM_URL = StringUtil.concatString(BASE_URL, "mental-health");
    public static final String HIV_SYSTEM_URL = StringUtil.concatString(BASE_URL, "hiv");
    public static final String PATIENT_REFERRAL_STATUS_SYSTEM_URL = StringUtil.concatString(BASE_URL, "is-patient",
            "-referred");
    public static final String PATIENT_RISK_LEVEL_URL = StringUtil.concatString(BASE_URL, "risk-level");
    public static final String PREGNANT_SYSTEM_URL = StringUtil.concatString(BASE_URL, "pregnant");
    public static final String IS_REVIEW_SYSTEM_URL = StringUtil.concatString(BASE_URL,"is-review");

    //confirm-diagnosis
    public static final String PATIENT_DIAGNOSIS_NCD_IDENTIFIER_SYSTEM_URL = StringUtil.concatString(BASE_URL, "patient-diagnosis-ncd");
    // still used by PatientStatusConverter.createConfirmedMentalHealthStatus - unrelated to confirm-diagnosis.
    public static final String PATIENT_DIAGNOSIS_MENTAL_HEALTH_IDENTIFIER_URL = StringUtil.concatString(BASE_URL, "patient-diagnosis-mental-health");
    public static final String PATIENT_DIAGNOSIS_PREGNANCY_IDENTIFIER_URL = StringUtil.concatString(BASE_URL, "patient-diagnosis-pregnancy");
    public static final String PATIENT_DIAGNOSIS_OTHER_IDENTIFIER_URL = StringUtil.concatString(BASE_URL, "patient-diagnosis-other");
    public static final String PATIENT_STATUS_DIAGNOSIS_SYSTEM_URL = StringUtil.concatString(BASE_URL, "patient-diagnosis-status");


    public static final String PATIENT_DELETE_REASON_IDENTIFIER_URL = StringUtil.concatString(BASE_URL, "patient-delete-reason");

    // HIV and Mental Health removed from confirm-diagnosis - see FhirConstants.CONFIRM_DIAGNOSIS_CATEGORY.
    public static final Map<String, String> CONFIRM_DIAGNOSIS_IDENTIFIER_MAP = Map.of(Constants.NCD, PATIENT_DIAGNOSIS_NCD_IDENTIFIER_SYSTEM_URL,
            Constants.MATERNAL_HEALTH, PATIENT_DIAGNOSIS_PREGNANCY_IDENTIFIER_URL,
            Constants.OTHER, PATIENT_DIAGNOSIS_OTHER_IDENTIFIER_URL);
    // dispense identifiers
    public static final String PRESCRIBED_ID_URL = StringUtil.concatString(BASE_URL, "prescription-id");
    public static final String SPICE_PRESCRIPTION_ID_SYSTEM_URL = StringUtil.concatString(BASE_URL, "spice-prescription-id");
    public static final String PRESCRIBED_DAYS_URL = StringUtil.concatString(BASE_URL, "prescribed-days");
    public static final String PRESCRIPTION_ALL_READY_FILLED_DAYS_URL = StringUtil.concatString(BASE_URL, "already-filled-days");
    public static final String PRESCRIPTION_FILLED_DAYS_URL = StringUtil.concatString(BASE_URL, "prescription-filled-days");
    public static final String META_COMORBIDITY_ID = StringUtil.concatString(BASE_URL, "comorbidity-id");
    public static final String META_COMPLICATION_ID = StringUtil.concatString(BASE_URL, "complication-id");
    public static final String META_CURRENT_MEDICATION_ID = StringUtil.concatString(BASE_URL, "current-medication-id");

    public static final String MEDICATION_GROUP_NAME_URL = StringUtil.concatString(BASE_URL, "medication-group-name");
    public static final String MEDICATION_GROUP_UNIQUE_ID_URL = StringUtil.concatString(BASE_URL, "medication-group-unique-id");
    public static final String PRESCRIBED_CATEGORY_URL = StringUtil.concatString(BASE_URL, "category-id");
    public static final String IMMUNIZATION_REASON = StringUtil.concatString(BASE_URL, "immunization-reason");
    public static final String PRESCRIBED_INSTRUCTION = StringUtil.concatString(BASE_URL, "prescribed-instruction");
    public static final String MEDICATION_REASON_FOR_CHANGE = StringUtil.concatString(BASE_URL, "reason-for-change");
    public static final String MEDICATION_REGIMEN_LINE = StringUtil.concatString(BASE_URL, "regimen-line");

    public static final String TB_CONFIRM_PATIENT = StringUtil.concatString(BASE_URL, "tb-confirmed-patient");
    public static final String TB_CONFIRM_DATE = StringUtil.concatString(BASE_URL, "tb-confirmed-date");

    // Rx Buddy Treatment Details
    public static final String TYPE_IDENTIFIER_URL = StringUtil.concatString(BASE_URL, "type");

    public static final String TB_RECOVERED_INVESTIGATION_URL = StringUtil.concatString(BASE_URL, "tb-investigation-status");

    // External / household-member specific fields
    public static final String MARITAL_STATUS_SYSTEM_URL = StringUtil.concatString(BASE_URL, "marital-status");
    public static final String DISABILITY_SYSTEM_URL = StringUtil.concatString(BASE_URL, "disability");
    public static final String VILLAGE_NAME_SYSTEM_URL = StringUtil.concatString(BASE_URL, "village-name");
    public static final String HOUSEHOLD_REFERENCE_ID_SYSTEM_URL = StringUtil.concatString(BASE_URL, "household-reference-id");
    public static final String BASE_ENTITY_ID_SYSTEM_URL = StringUtil.concatString(BASE_URL, "base-entity-id");
    public static final String CREATED_AT_SYSTEM_URL = StringUtil.concatString(BASE_URL, "created-at");
    public static final String UPDATED_AT_SYSTEM_URL = StringUtil.concatString(BASE_URL, "updated-at");
    /** Shasthya Shebika ID stored on a RelatedPerson (member). Distinct from the household-level SHASTHYA_SHEBIKA_ID_SYSTEM_URL on Group. */
    public static final String MEMBER_SHASTHYA_SHEBIKA_ID_SYSTEM_URL = StringUtil.concatString(BASE_URL, "member-shasthya-shebika-id");
    /** Shasthya Kormi ID stored on a RelatedPerson (member). Optional field. */
    public static final String MEMBER_SHASTHYA_KORMI_ID_SYSTEM_URL = StringUtil.concatString(BASE_URL, "member-shasthya-kormi-id");
    /** Spice user id who created this household member. Immutable once set on RelatedPerson. */
    public static final String MEMBER_CREATED_BY_SPICE_USER_ID_SYSTEM_URL =
            StringUtil.concatString(BASE_URL, "member-created-by-spice-user-id");
    /** Role name at member creation (e.g. SHASTIYA_KORMI, PO, FO). Immutable once set on RelatedPerson. */
    public static final String MEMBER_CREATED_BY_ROLE_NAME_SYSTEM_URL =
            StringUtil.concatString(BASE_URL, "member-created-by-role-name");
}
