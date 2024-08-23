package com.mdtlabs.coreplatform.fhirmapper.common;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirCodeDTO;

/**
 * <p>
 * To define the common static parameter used all over the application.
 * </p>
 *
 * @author Nandhakumar Karthikeyan created on Feb 05, 2024
 */
public class Constants {

    // Fhir
    public static final String FHIR_BASE_URL = "urn:uuid:";
    public static final String PATIENT_VITAL_INFORMATION = "PatientVitals";
    public static final String REFERENCE_PATIENT_ID = "referencePatientId";
    public static final String FORWARD_SLASH = "/";
    public static final String COMMA = ",";
    public static final String VERTICAL_BAR = "|";
    public static final String HIGHFIN = "-";
    public static final int ZERO = 0;
    public static final Long ZERO_LONG = 0L;
    public static final int SIXTY = 60;
    public static final int TWO = 2;
    public static final double NORMAL_BIRTH_WEIGHT_VALUE = 2.5;
    public static final int NORMAL_GESTATIONAL_AGE = 37;
    public static final long SEVEN = 7;
    public static final long SIXTEEN = 16;
    public static final int THREE = 3;
    public static final int FOUR = 4;
    public static final String CREATED = "Created";
    public static final String DAYS = "days";
    public static final String ID = "id";
    public static final String MEMBER_ID = "memberId";
    public static final String TTDOSE = "ttdose";
    public static final String RISK_FACTORS = "riskFactors";
    public static final String LABOUR_DETAILS = "LabourDetails";
    public static final String MOTHER = "Mother";
    public static final String BIRTHWEIGHT = "BirthWeight";
    public static final String BIRTHWEIGHT_CATEGORY = "birthWeightCategory";
    public static final String BIRTH_HISTORY = "BirthHistory";
    public static final String GESTATIONAL_AGE = "gestationalAge";
    public static final String GESTATIONAL_AGE_CATEGORY = "gestationalAgeCategory";
    public static final String TOTAL = "total";
    public static final String STATE_OF_BABY = "stateOfBaby";
    public static final String GENERAL_CONDITION_OF_MOTHER = "generalConditionOfMother";

    public static final String DATE_AND_TIME_OF_DELIVERY = "dateAndTimeOfDelivery";
    public static final String DATE_AND_TIME_OF_LABOUR_ONSET = "dateAndTimeOfLabourOnset";
    public static final String DELIVERY_TYPE = "deliverytype";
    public static final String STATE_OF_THE_PERINEUM = "stateOfThePerineum";
    public static final String TEAR = "tear";
    public static final String PREGNANCY_ANC_NEONATE_MEDICAL_REVIEW = "NeonateDeliveryMedicalReview";
    public static final String PREGNANCY_ANC_MOTHER_MEDICAL_REVIEW = "MotherDeliveryMedicalReview";


    public static final String LABOUR = "labour";
    public static final String DATE = "date";
    public static final String ACTIVE = "active";
    public static final String PRELIMINARY = "preliminary";
    public static final String FINAl = "final";
    public static final String DRAFT = "draft";
    public static final String META = "meta";
    public static final String FHIR_OBSERVATION_ID_CODE = "ObservationIdCode";
    public static final String PREGNANCY = "Pregnant";
    public static final String POSTPARTUM = "Postpartum";
    public static final String POSTNATAL = "Postnatal";
    public static final String POST = "POST";
    public static final String LACTATING = "Lactating";
    public static final List<String> PREGNANCY_STATUS = List.of(Constants.PREGNANCY, Constants.POSTPARTUM,
            Constants.LACTATING);
    public static final List<String> SKIP_STATUS = List.of(Constants.PREGNANCY, Constants.POSTPARTUM,
            Constants.LACTATING, Constants.POSTNATAL, Constants.RECOVERED);
    public static final String FHIR_DEVICE_TYPE = "phone";
    public static final String PHONE_FHIR = "PHONE";
    public static final String FHIR_CODE_SYSTEM_V3_ROLE_CODE = "http://terminology.hl7.org/CodeSystem/v3-RoleCode";
    public static final String GENERAL_OBSERVATION = "patientInformation";
    public static final String FEVER = "Fever";
    public static final String DIARRHOEA = "Diarrhoea";
    public static final String HAS_DIARRHOEA = "HasDiarrhoea";
    public static final String SIGNS = "Signs";
    public static final String BLOODY_DIARRHOEA = "BloodyDiarrhoea";
    public static final String IS_TAKEN_TO_CLINIC = "isTakenToClinic";
    public static final String ICCM = "ICCM";
    public static final String RMNCH = "RMNCH";
    public static final String RMNCH_VISIT = "RMNCH_VISIT";
    public static final String ABOVE_5_GENERAL_MEDICAL_REVIEW = "Above5MedicalReview";
    public static final String ANC_MEDICAL_REVIEW = "AncMedicalReview";
    public static final String PNC_MEDICAL_REVIEW = "PncMedicalReview";
    public static final String PNC_MOTHER_MEDICAL_REVIEW = "PncMotherMedicalReview";

    public static final String PNC_MOTHER_MEDICAL_REVIEW_DIGANOSIS = "PNC-Mother";

    public static final String MOTHER_ALIVE = "MotherAlive";
    public static final String CHILD_ALIVE = "ChildAlive";
    public static final String PNC_MOTHER_SYSTEMIC_EXAMINATION = "PncMotherSystemicExamination";
    public static final String PNC_CHILD_PHYSICAL_EXAMINATIONS = "PncMotherPhysicalExaminations";
    public static final String PNC_CHILD_MEDICAL_REVIEW = "PncChildMedicalReview";
    public static final String BREAST_CONDITION = "BreastCondition";
    public static final String HAVE_BREATHING_PROBLEMS = "haveBreathingProblems";
    public static final String INVOLUTIONS_OF_THE_UTERUS = "InvolutionsOfTheUterus";
    public static final String BREAST_CONDITION_NOTES = "BreastConditionCondition";
    public static final String INVOLUTIONS_OF_THE_UTERUS_NOTES = "InvolutionsOfTheUterusCondition";
    public static final String PRESENTING_COMPLAINTS = "PresentingComplaints";
    public static final String APGAR_SCORE_ONE_MINUTE = "apgarScoreOneMinuteDTO";
    public static final String APGAR_SCORE_FIVE_MINUTE = "apgarScoreFiveMinuteDTO";
    public static final String APGAR_SCORE_TEN_MINUTE = "apgarScoreTenMinuteDTO";
    public static final String NEONATE_OUTCOME = "neonateOutcome";
    public static final String OBSTETRIC_EXAMINATION = "ObstetricExaminations";
    public static final String PREGNANCY_HISTORY = "PregnancyHistory";
    public static final String FUNDAL_HEIGHT = "FundalHeight";
    public static final String WEIGHT = "Weight";
    public static final String VITAL_INFORMATION = "VitalInformation";
    public static final String SYSTOLIC = "systolic";
    public static final String DIASTOLIC = "diastolic";
    public static final String PULSE = "pulse";


    public static final String BP = "Bp";
    public static final String FETAL_HEART_RATE = "FetalHeartRate";
    public static final String SYSTEMIC_EXAMINATIONS = "SystemicExaminations";
    public static final String PHYSICAL_EXAMINATIONS = "PhysicalExaminations";
    public static final String CONGENITAL_DETECT = "CongenitalDetect";
    public static final String CORD_EXAMINATION = "CordExamination";
    public static final String BREAST_FEEDING = "BreastFeeding";
    public static final String EXCLUSIVE_BREAST_FEEDING = "ExclusiveBreastFeeding";
    public static final String CLINICAL_NOTES = "clinicalNotes";
    public static final String BMI = "bmi";
    public static final String SUMMARY = "Summary";
    public static final String PHONE = "phone";
    public static final String COUGH = "Cough";
    public static final String ATTRIBUTED_TO = "attributed-to";
    public static final String PRIMARILY_ATTRIBUTED_TO = "Patients primarily attributed to";
    public static final String CLIENT = "client";
    public static final String RESPONSE = "response";
    public static final String ON_TREATMENT = "OnTreatment";
    public static final String URGENT = "urgent";
    public static final String ROUTINE = "routine";
    public static final String ON_HOLD = "on-hold";
    public static final String RECOVERED = "Recovered";
    public static final String REFERRED = "Referred";
    public static final String CHILDHOOD = "Childhood";
    public static final String STATUS = "status";
    public static final String ASSESSMENT_TYPE = "assessmentType";
    public static final String IS_EDITABLE = "is_editable";
    public static final String QUESTION_MARK = "?";
    public static final String AND = "&";
    public static final String EQUAL_TO = "=";
    public static final String LOCATION = "location";
    public static final String AUTHORIZATION = "Authorization";
    public static final String BREASTFEED = "Breastfeed";
    public static final String UNUSUAL_SLEEPY = "UnusualSleepy";
    public static final String CONVULSION = "ConvulsionPastFewDays";
    public static final String OEDEMA_OF_BOTH_FEET = "OedemaOfBothFeet";
    public static final String NO_OF_DAYS_OF_DIARRHOEA = "NoOfDaysOfDiarrhoea";
    public static final String NO_OF_DAYS_OF_FEVER = "NoOfDaysOfFever";
    public static final String NO_OF_DAYS_OF_COUGH = "NoOfDaysOfCough";
    public static final String RDT_TEST = "RDT_Test";
    public static final String CHEST_DRAWING = "ChestDrawing";
    public static final String AMOXICILLIN = "Amoxicillin";
    public static final String BREATH_PER_MINUTE = "BreathPerMinute";
    public static final String ACT = "ACT";
    public static final String TEMPERATURE = "Temperature";
    public static final String TODAY = "today";
    public static final String TOMORROW = "tomorrow";
    public static final String FHIR_SEARCH_DATE_FORMAT = "yyyy-MM-dd";
    public static final String MUAC_CODE = "MUAC";
    public static final String ZINC = "ZINC";
    public static final String ORS = "ORS";
    public static final int ONE = 1;
    public static final int FIVE = 5;
    public static final int TEN = 10;
    public static final String NOT_APPLICABLE = "N/A";
    public static final String YES_CODE = "Y";
    public static final String NO_CODE = "N";
    public static final String YES = "YES";
    public static final String NO = "NO";
    public static final String NA = "NA";
    public static final String DISPENSED = "DISPENSED";
    public static final String VOMITING = "Vomiting";
    public static final String GENERAL_DANGER_SIGNS = "generalDangerSigns";
    public static final String NUTRITIONAL_STATUS = "NutritionalStatus";
    public static final String UNIT = "unit";
    public static final String TEMPERATURE_UNIT = "°C";
    public static final String TEMPERATURE_SYSTEM = "http://unitsofmeasure.org";
    public static final String TEMPERATURE_CODE = "Cel";
    public static final String NOTES = "Notes";
    public static final String NEAREST_PHU_REFERRED_TO = "NearestPHURefferedTo";
    public static final String NEXT_VISIT_DATE = "NextVisitDate";
    public static final String SYSTEM = "system";
    public static final String CODE = "code";
    public static final String VALUE = "value";
    public static final String HAS_COUGH = "has_cough";
    public static final String GENDER = "gender";
    public static final String IN_PROGRESS = "in-progress";
    public static final String COUGH_LASTED_THAN_2_WEEKS = "cough_lasted_than_2_weeks";
    public static final String DRENCHING_SWEATS = "drenching_sweats";
    public static final String HAS_FEVER = "has_fever";
    public static final String WEIGHT_LOSS = "weight_loss";
    public static final String FHIR_HISTORY_ID_REGEX = "/_history";
    public static final String TB = "TB";
    public static final Map<String, List<FhirCodeDTO>> CODES = new HashMap<>();
    public static final String CLINIC = "Clinic";
    public static final String LOINC_URL = "http://loinc.org";
    public static final String LOW_BIRTH_WEIGHT = "Low birth weight";
    public static final String PREMATURE = "Premature";
    public static final String EMPTY_SPACE = " ";
    public static final String EMPTY_STRING = "";
    public static final String META_CODE_DETAILS_REDIS_KEY = "metaCodeDetails";
    public static final String PATIENT_LIST = "patientList";
    public static final String TOTAL_COUNT = "totalCount";
    public static final String IDENTIFIER = "identifier";
    public static final String OTHER_SYMPTOMS = "OTHER_SYMPTOMS";
    public static final String SYMPTOMS = "Symptoms";
    public static final String SYMPTOM = "symptom";
    public static final String COMPLETED = "COMPLETED";
    public static final String COMPLETED_SMALLER_CASE = "completed";
    public static final String UNKNOWN = "UNKNOWN";
    public static final String ANC = "ANC";
    public static final String PNC = "PNC";
    public static final String PNC_MOTHER = "PNC_MOTHER";
    public static final String PNC_NEONATE = "PNC_NEONATE";
    public static final String CHILDHOOD_VISIT = "CHILDHOOD_VISIT";
    public static final String PERSONAL = "personal";
    public static final String MEDICAL_REVIEW = "medicalReview";
    public static final String MEDICAL_SUPPLIES = "medicalSupplies";
    public static final String ASSESSMENT = "assessment";
    public static final String FAMILY_MEMBER = "family member";
    public static final String FRIEND = "friend";
    public static final String MALE = "male";
    public static final String FEMALE = "female";
    public static final String NON_BINARY = "non-binary";
    public static final String LAST_MENSTRUAL_PERIOD = "lastMenstrualPeriod";
    public static final String ESTIMATED_DELIVERY_DATE = "estimatedDeliveryDate";
    public static final String DATE_OF_DELIVERY = "dateOfDelivery";
    public static final String BREATHING = "BREATHING";
    public static final String VISIT_TYPE = "visitType";
    public static final String VISIT_NUMBER = "visitNumber";
    public static final String ANC_VISIT_NUMBER = "ancVisitNumber";
    public static final String PNC_VISIT_NUMBER = "pncVisitNumber";
    public static final String NO_OF_NEONATES = "noOfNeonates";
    public static final String NEONATE_PATIENT_ID = "neonatePatientId";
    public static final String CHILDHOOD_VISIT_NUMBER = "childhoodVisitNumber";
    public static final String PREGNANCY_ANC_MEDICAL_REVIEW = "pregnancyAncMedicalReview";
    public static final List<String> OBSERVATION_INTEGER_FIELDS = List.of(ANC_VISIT_NUMBER, PNC_VISIT_NUMBER,
            CHILDHOOD_VISIT_NUMBER
            , NO_OF_NEONATES, PREGNANCY_ANC_MEDICAL_REVIEW, PNC_MOTHER_MEDICAL_REVIEW, PNC_CHILD_MEDICAL_REVIEW, GESTATIONAL_AGE);
    public static final List<String> OBSERVATION_DATE_FIELDS = List.of(LAST_MENSTRUAL_PERIOD, ESTIMATED_DELIVERY_DATE
            , DATE_OF_DELIVERY);
    public static final List<String> OBSERVATION_STRING_FIELDS = List.of(NEONATE_PATIENT_ID);
    public static final String NEONATE_MEDICAL_REVIEW = "neonateMedicalReview";
    public static final int MAX_LIMIT = 99999;

    //Query Params
    public static final String PATIENT_LIST_PARAMS = "ServiceRequest?_include=ServiceRequest" +
            ":subject&priority=urgent&_count=%s&_getpagesoffset=%s&requisition=%s&subject.active=true&_sort=-subject";
    public static final String PATIENT_TOTAL_PARAMS = "ServiceRequest?priority=urgent&_elements=subject" +
            "&_count=99999&requisition=%s&subject.active=true";
    public static final String PREGNANT_SEARCH_PARAM = "&subject.pregnancy-extension-search=NO,NA";
    public static final String PREGNANT_PATIENT_LIST_PARAMS = "RelatedPerson?_count=%s&_getpagesoffset=%s&pregnancy-extension-search=YES";
    public static final String PREGNANT_TOTAL_PARAMS = "RelatedPerson?_count=0&pregnancy-extension-search=YES&active=true";
    public static final String PATIENT_SUBJECT_IDENTIFIER = "&subject.identifier=%s";
    public static final String PATIENT_IDENTIFIER = "&identifier=%s";
    public static final String PATIENT_STATUS_FILTER_PARAM = "&status=%s";
    public static final String PATIENT_ACTIVE_STATUS = "&active=true";
    public static final String PATIENT_REFERENCE_FILTER_PARAM = "&_id:not=%s";
    public static final String PATIENT_NAME_SEARCH_PARAM = "&subject.name=%s";
    public static final String PATIENT_PHONE_SEARCH_PARAM = "&subject.phone-search=%s";
    public static final String PATIENT_IDENTIFIER_SEARCH_PARAM = "&subject.patient-id-search=%s";
    public static final String PATIENT_VISIT_DATE_FILTER = "&occurrence=ge%s&occurrence=le%s";
    public static final Map<String, String> PATIENT_STATUS_FHIR_FILTER_MAPPING = Map.of(Constants.REFERRED, Constants.ACTIVE,
            Constants.ON_TREATMENT, Constants.ON_HOLD);
    public static final String PATIENT_VISIT_DATE_FILTER_PARAM = "&_has:ServiceRequest:subject:occurrence=%s";
    public static final String RELATED_PERSON_LIST_PARAMS = "RelatedPerson?_count=%s&_getpagesoffset=%s&active=true";
    public static final String HOUSEHOLD_MEMBER_WITH_PATIENT_VITALS_LIST_PARAMS = "Observation?performer.identifier=%s&" +
            "identifier=%s&status=%s&_getpagesoffset=%s&_count=%s&_elements=performer&_sort=-performer";
    public static final String PATIENT_LIST_PARAMS_TOTAL_COUNT = "Patient?identifier=%s|%s&_count=%s&_has:ServiceRequest:subject:intent=order";
    public static final String PATIENT_PARAMS_NAME = "&name:contains=%s";
    public static final String PATIENT_PARAMS_TELECOM = "&phone-search=%s";
    public static final String PATIENT_PARAMS_PATIENT_ID = "&patient-id-search=%s";
    public static final String GET_GROUP_BY_MEMBER_ID_PARAM = "Group?characteristic:text=%s";
    public static final String GET_PATIENT_WITH_OBSERVATION_PARAMS = "Observation?identifier=%s|%s&subject:_id=%s";
    public static final String HOUSEHOLD_LIST_PARAMS = "Group?identifier=%s&_getpagesoffset=%s&_count=%s&_sort=-_lastUpdated";
    public static final String PATIENT_BASIC_DETAILS_PARAMS = "Observation?identifier=%s|%s&code:text=%s&performer=%s" +
            "&status=preliminary";
    public static final String PATIENT_BASIC_DETAILS_PARAMS_USE_PATIENT = "Observation?identifier=%s|%s&code:text=%s&subject=%s" +
            "&status=preliminary";
    public static final String UPDATE_ENCOUNTER_PARAMS = "Encounter?identifier=%s|%s&status=in-progress&subject=%s";
    public static final String SERVICE_REQUEST_QUERY = "ServiceRequest?_count=9999&_sort=-_id&subject=%s";
    public static final String SERVICE_REQUEST_QUERY_PERFORMER = "ServiceRequest?_sort=-_id&performer=%s&priority=urgent";
    public static final String SERVICE_REQUEST_STATUS_NOT_COMPLETE_QUERY = "&status=on-hold,active";
    public static final String SERVICE_REQUEST_STATUS_ENCOUNTER_TYPE_QUERY = "&identifier=%s|%s";
    public static final String IDENTIFIER_QUERY = "&identifier=%s";
    public static final String SERVICE_REQUEST_STATUS_REQUISITION_QUERY = "&requisition=%s|%s";
    public static final String HOUSEHOLD_MEMBER_LIST_PARAMS = "RelatedPerson?identifier=%s&_getpagesoffset=%s&_count=%s&_sort=-_lastUpdated";
    public static final String GET_HOUSEHOLD_MEMBER_PARAMS = "RelatedPerson?identifier=%s|%s&_sort=-_id";
    public static final String GET_HOUSEHOLD_PARAMS = "Group?_id=%s&_count=%s";
    public static final String GET_ENCOUNTER_ID = "Encounter?_id=%s";
    public static final String GET_MEMBER_ID = "RelatedPerson?_id=%s";
    public static final String GET_ENCOUNTER_BY_TYPE_ID = "Encounter?identifier=%s|%s&subject=%s&_sort=-_id&_count=1";
    public static final String GET_LATEST_ENCOUNTER = "Encounter?_sort=-_lastUpdated&identifier=%s|%s&subject=%s" +
            "&_count=1";
    public static final String GET_LATEST_ENCOUNTER_WITH_VISIT_COUNT = "Encounter?_sort=-_lastUpdated&identifier=%s|%s&participant=%s" +
            "&_count=1&identifier=%s|%s";
    public static final String GET_PATIENT_BY_ID = "Patient?identifier=%s|%s";
    public static final String GET_PATIENT_BY_PATIENT_REFERENCE = "Patient?_id=%s";
    public static final String GET_PATIENT_BY_MEMBER_ID = "Patient?link=%s";
    public static final String INCLUDE_SUB_RESOURCES = "&_include=ServiceRequest:requester&_include=ServiceRequest:performer&_include=ServiceRequest:encounter&_include=ServiceRequest:subject&_revinclude=Provenance:target";
    public static final String ID_WHERE = "&_id=%s";
    public static final String IDNTIFIER_WHERE = "&identifier=%s|%s";
    public static final String PRIORITY_QUERY_PARAMS = "&priority=%s";
    public static final String IDNTIFIER_NOT = "&identifier:not=%s|%s";
    public static final String REV_INCLUDE_ENCOUNTER_OBSERVATION = "&_revinclude=Observation:encounter&_count=9999&_include=Encounter:diagnosis";
    public static final String GET_LOCATION_PARAMS = "Location?_id=%s&_count=%s";
    public static final String HOUSEHOLD_MEMBER_LIST = "RelatedPerson?_id=%s&_count=%s";
    public static final String DEVICE_LIST = "Device?_id=%s&_count=%s";
    public static final String PRACTIIONER_PARAMS = "Practitioner?_id=%s";
    public static final String ORGANIZATION_PARAMS = "Organization?_id=%s";
    public static final String PATIENT_VITAL_OBSERVATION_LIST_PARAMS = "Observation?identifier=%s|%s&performer=%s" +
            "&status=preliminary&_count=9999";
    public static final String PREVIOUS_SERVICE_REQUEST = "ServiceRequest?identifier=%s|%s&priority=urgent" +
            "&requisition=%s|%s&performer=%s";
    public static final String GET_SERVICE_REQUEST_BY_PERFORMER = "ServiceRequest?performer=%s&status=%s&_sort=-_lastUpdated";
    public static final String LAST_SYNC_QUERY_PARAMS = "_lastUpdated=gt%s";
    public static final String CURRENT_SYNC_QUERY_PARAMS = "_lastUpdated=le%s";
    public static final String PRESCRIPTION_LIST_PARAMS = "MedicationRequest?subject=%s&status=%s&_count=9999&_sort=-_id";
    public static final String INVESTIGATION_LIST_PARAMS = "DiagnosticReport?subject=%s&status=%s&_count=9999&_sort=-_id";
    public static final String PROJECTION_PARAMS = "_elements=%s";
    public static final String GET_PRESCRIPTION_PARAMS = "MedicationRequest?_id=%s";
    public static final String FHIR_ENCOUNTER_TYPE_ID = "mdtlabs.com/identifier";
    public static final String UNDER_TWO_MONTHS = "under2months";
    public static final String TITLE = "title";
    public static final String CONDITION_QUERY = "Condition?subject=Patient/%s&identifier=diagnosis&identifier=%s&clinical-status:code=active&_count=9999";
    public static final String CONDITION_QUERY_WITHOUT_TYPE = "Condition?subject=Patient/%s&identifier=diagnosis" +
            "&clinical-status:code=active&_count=9999";
    public static final String DIAGNOSTIC_REPORT_QUERY = "DiagnosticReport?_id=%s";
    public static final String DIAGNOSTIC_REPORT_QUERY_WITH_STATUS = "DiagnosticReport?subject=Patient/%s&status=%s&_count=9999";
    public static final String OBSERVATION_QUERY_WITH_ID = "Observation?_id=%s&subject=%s&_count=9999&_sort=-_id";
    public static final String MEDICAL_REVIEW_UNDER_5_DETAILS_QUERY = "Observation?subject=Patient/%s&encounter=Encounter/%s&_count=9999";
    public static final String ICCM_UNDER_2M = "iccm-under-2M";
    public static final String UNDER_TWO_MONTHS_DIAGNOSIS = "UnderTwoMonths";
    public static final String UNDER_FIVE_YEARS_DIAGNOSIS = "UnderFiveYears";
    public static final String ICCM_ABOVE_2M_5Y = "iccm-2M-5Y";
    public static final String KEY_ENCOUNTER_ID = "encounterId";
    public static final String KEY_CHILD_ENCOUNTER_ID = "childEncounterId";
    public static final String KEY_CHILD_PATIENT_REFERENCE = "childPatientReference";
    public static final String KEY_PATIENT_REFERENCE = "patientReference";
    public static final String CONDITION_CLINCAL_STATUS_SYSTEM = "http://terminology.hl7.org/CodeSystem/condition-clinical";
    public static final String CLINCAL_STATUS_CODE_ACTIVE = "active";
    public static final String CLINCAL_STATUS_DISPLAY_ACTIVE = "Active";
    public static final String CLINCAL_STATUS_CODE_INACTIVE = "inactive";
    public static final String CLINCAL_STATUS_DISPLAY_INACTIVE = "Inactive";
    public static final String LATEST_PRESCRIBED_DATE = "Latest Prescribed date";
    public static final String EXAMPLE_SYSTEM_URL = "http://example.org";
    public static final String DATE_OF_REVIEW = "dateOfReview";
    public static final String TYPE = "type";
    public static final String GET_ENCOUNTER_BY_ID_QUERY = "Encounter?_id=%s";
    public static final String GET_PRESCRIPTION_ENCOUNTER_QUERY = "Encounter?_sort=-date&subject=Patient/%s&identifier=%s&_count=9999";
    public static final String GET_INVESTIGATION_ENCOUNTER_QUERY = "Encounter?_sort=-date&subject=Patient/%s&identifier=%s&_count=9999";
    public static final String GET_PRESCRIPTION_BY_ENCOUNTER_QUERY = "MedicationRequest?encounter=Encounter/%s&status=%s&_count=9999&_sort=-_id";
    public static final String MEDICATION_REQUEST_HISTORY = "MedicationRequest/%s/_history?_count=9999";
    public static final String INVESTIGATION_HISTORY = "DiagnosticReport/%s/_history?_count=9999";
    public static final String FHIR_RESOURCE_ENCOUNTER = "Encounter";
    public static final String FHIR_RESOURCE_PATIENT = "Patient";
    public static final String FHIR_RESOURCE_MEDICATION_REQUEST = "MedicationRequest";
    public static final String STRING_TRUE = "true";
    public static final String DIFFICULTY_BREATHING = "Difficulty breathing";
    public static final String RESCUSSITATED_PROBLEM = "Rescussitated (only shown if delayed and/or difficult breathing present)";
    public static final String PRESCRIBED = "Prescribed";
    public static final String INVESTIGATED = "Investigated";
    public static final String EVERYTHING = "$everything";
    public static final String MUAC_UPPER_CASE = "MUAC";
    public static final String ABOVE_FIVE_YEARS = "AboveFiveYears";
    public static final String MR_UNDER_FIVE_YEARS = "UnderFiveYears";
    public static final String MR_UNDER_TWO_MONTHS = "UnderTwoMonths";
    public static final String RMNCH_VISIT_REASON = "%s Visit %s";
    public static final Map<String, String> RMNCH_VISIT_MAPPING = Map.of(ANC, ANC, PNC_MOTHER, PNC,
            PNC_NEONATE, PNC, CHILDHOOD_VISIT, CHILDHOOD);
    public static final String THREE_DIGIT_FORMAT_SPECIFIER = "%03d";
    public static final String FOUR_DIGIT_FORMAT_SPECIFIER = "%04d";
    public static final String OTHER_NOTES = "otherNotes";
    public static final String LATE_PRETERM = "Late Preterm";
    public static final String MODERATE_PRETERM = "Moderate Preterm";
    public static final String VERY_PRETERM = "Very Preterm";
    public static final String EXTREMELY_PRETERM = "Extremely Preterm";
    public static final String EARLY_TERM = "Early Term";
    public static final String FULL_TERM = "Full Term";
    public static final String LATE_TERM = "Late Term";
    public static final String POST_TERM = "Post Term";
    public static final String LBW = "Low Birth Weight";
    public static final String VLBW = "Very Low Birth Weight";
    public static final String ELBW = "Extremely Low Birth Weight";
    public static final String NBW = "Normal Birth Weight";
    public static final String HBW = "High Birth Weight";
    public static final String FHIR_RESOURCE_DIAGNOSTIC_REPORT = "DiagnosticReport";
    public static final String FHIR_RESOURCE_OBSERVATION = "Observation";
    public static final String FHIR_RESOURCE_PRACTITIONER = "Practitioner";

    public static final int PNC_VISIT_CLOSE_DAYS = 15;
    public static final int CHILD_VISIT_CLOSE_DAYS = 456;
    public static final String AUTO_CLOSE_CHILHOOD_REASON = "Auto Close(Child visit More than 456 Days)";
    public static final String AUTO_CLOSE_PNC_MOTHER_REASON = "Auto Close(PNC More than 15 Days)";
    public static final String AUTO_CLOSE_PNC_CHILD_REASON = "Auto Close(PNC More than 15 Days)";
    public static final String AUTO_CLOSE_ANC_REASON = "Auto Close(Due to PNC visit start)";
    public static final String AUTO_CLOSE_PNC_REASON = "Auto Close(Due to ANC visit start)";
    public static final String AUTO_CLOSE_LABOUR_REASON = "Auto Close(Due to Labour visit start)";
    public static final String AUTO_REFERRAL_TICKET = "Ticket created by our system(AutoReferral).";
    public static final String AUTO_ClOSED_TICKET = "Ticket closed by our system(AutoClose).";
    public static final String RMNCH_VISIT_COMPLETED = "VISIT COMPLETED";
    public static final String AUTO_REFERRAL = "AutoReferral";
    public static final String AUTO_CLOSE = "AutoClose";
    public static final List<String> AUTO_CLOSE_REASONS = new ArrayList<>(
            List.of(AUTO_CLOSE_CHILHOOD_REASON, AUTO_CLOSE_PNC_MOTHER_REASON, AUTO_CLOSE_PNC_CHILD_REASON,
                    AUTO_CLOSE_ANC_REASON, AUTO_CLOSE_PNC_REASON, AUTO_CLOSE_LABOUR_REASON, RMNCH_VISIT_COMPLETED));

    public static final String STRING_NAME = "String";
    public static final String DATE_NAME = "Date";
    public static final String CODE_NAME = "Code";
    public static final String QUANTITY_NAME = "Quantity";
    public static final String BOOLEAN_NAME = "Boolean";
    public static final String INTEGER_NAME = "Integer";
    public static final String DECIMAL_NAME = "Decimal";
    public static final String FINAL_STATUS = "final";
    public static final String REGISTERED_STATUS = "registered";
    public static final String PRACTITIONER = "Practitioner";
    public static final String HOUSEHOLD_COUNT = "Group?_has:Provenance:target:agent=%s&identifier=%s&_has:Provenance:target:recorded=ge%s&_has:Provenance:target:recorded=le%s&_count=0&_sort=_id";
    public static final String PATIENT_COUNT = "Patient?_has:Provenance:target:agent=%s&identifier=%s&_has:Provenance:target:recorded=ge%s&_has:Provenance:target:recorded=le%s&_count=0&_sort=_id";
    public static final String ICCM_RMNCH_COUNT = "Encounter?_has:Provenance:target:agent=%s&patient.identifier=%s&identifier=%s&_has:Provenance:target:recorded=ge%s&_has:Provenance:target:recorded=le%s&_count=0&_sort=_id";
    public static final String SERVICE_REQUEST_COUNT = "ServiceRequest?_has:Provenance:target:agent=%s&patient.identifier=%s&identifier=%s&_has:Provenance:target:recorded=ge%s&_has:Provenance:target:recorded=le%s&_count=0&_sort=_id";
    public static final String SERVICE_REQUEST_COUNT_WORSENED = "ServiceRequest?_has:Provenance:target:agent=%s&patient.identifier=%s&identifier=%s&identifier=%s&_has:Provenance:target:recorded=ge%s&_has:Provenance:target:recorded=le%s&_count=0&_sort=_id";
    public static final String HOUSEHOLD = "Household";
    public static final String HOUSEHOLD_MEMBER = "HouseholdMember";
    public static final String PATIENT = "Patient";
    public static final String WORSENED = "Worsened";
    public static final String PATIENT_STATUS = "PatientStatus";
    public static final String FOLLOW_UP_COND_VISIT = "FOllowUpCondVisit";
    public static final String PATIENT_DEAD = "Patient Dead";

    //Performance Constants
    public static final List<String> ASSESSMENTS = List.of(ANC, PNC_MOTHER, PNC_NEONATE, CHILDHOOD_VISIT,
            OTHER_SYMPTOMS, ICCM);
    public static final List<String> PATIENT_STATUS_CATEGORY = List.of(ICCM, RMNCH, CHILDHOOD);
    public static final List<String> RMNCH_ASSESSMENTS = List.of(ANC, PNC_MOTHER, PNC_NEONATE, CHILDHOOD_VISIT);
    public static final int PERFORMANCE_SEARCH_LIMIT_VALUE = 499;
    public static final String PERFORMANCE_QUERY_ENCOUNTER = "Provenance?agent=%s&_include=Provenance:target&target:Encounter.identifier=%s&agent-role=TRANS";
    public static final String PERFORMANCE_QUERY_LIMIT_SKIP = "&_count=%s&_getpagesoffset=%s";
    public static final String PERFORMANCE_QUERY_GROUP = "Provenance?agent=%s&_include=Provenance:target&target:Group.identifier=%s&agent-role=TRANS";
    public static final String PERFORMANCE_QUERY_HOUSEHOLD_MEMBER = "Provenance?agent=%s&_include=Provenance:target&target:RelatedPerson.identifier=%s&agent-role=TRANS";
    public static final String PERFORMANCE_QUERY_SERVICE_REQUEST = "Provenance?agent=%s&_include=Provenance:target" +
            "&target:ServiceRequest.performer.identifier=%s&agent-role=TRANS";
    public static final String PERFORMANCE_QUERY_DATE_FILTER = "&recorded=ge%s&recorded=le%s";
    public static final String PERFORMANCE_QUERY_RELATED_PERSON = "RelatedPerson?_id=%s";
    public static final List<String> SKIP_STATUS_CATEGORY = new ArrayList<>(
            List.of(Constants.RMNCH_VISIT));
    private Constants() {

    }
}