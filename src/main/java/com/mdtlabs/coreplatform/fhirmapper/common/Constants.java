package com.mdtlabs.coreplatform.fhirmapper.common;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirCodeDTO;

/**
 * <p>
 * To define the common static parameter used all over the application.
 * </p>
 *
 * @author Nandhakumar Karthikeyan created on Feb 05, 2024
 */
public class Constants extends ca.uhn.fhir.rest.api.Constants {

    // Fhir
    public static final String FHIR_BASE_URL = "urn:uuid:";
    public static final String PATIENT_VITAL_INFORMATION = "PatientVitals";
    public static final String REFERENCE_PATIENT_ID = "referencePatientId";
    public static final String FORWARD_SLASH = "/";
    public static final String COMMA = ",";
    public static final String COMMA_OTHER = ", Other";
    public static final String VERTICAL_BAR = "|";
    public static final String HIGHFIN = "-";
    public static final int ZERO = 0;
    public static final double ZERO_DOUBLE = 0.0;
    public static final int TWO = 2;
    public static final String ZERO_STRING = "0";
    public static final Long ZERO_LONG = 0L;
    public static final int SIXTY = 60;
    public static final long SEVEN = 7;
    public static final long SIXTEEN = 16;
    public static final int THREE = 3;
    public static final int FOUR = 4;
    public static final String CREATED = "Created";
    public static final String DAYS = "days";
    public static final String ID = "id";
    public static final String MEMBER_ID = "memberId";
    public static final String TT_DOSE = "ttDose";
    public static final String RISK_FACTORS = "riskFactors";
    public static final int INT_SEVEN = 7;
    public static final String ALPHA_AND_NUMERIC = "^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d]+$";
    public static final String ALPHA_NUMERIC_WITH_SPACE = "^[A-Za-z0-9]+(?: [A-Za-z0-9]+)*$";

    //BirthHistory
    public static final String BIRTHWEIGHT = "birthWeight";
    public static final String BIRTHWEIGHT_CATEGORY = "birthWeightCategory";
    public static final String BIRTH_HISTORY = "birthHistory";
    public static final String GESTATIONAL_AGE_CATEGORY = "gestationalAgeCategory";

    //HouseHold
    public static final String OWNED_HAND_WASHING_FACILITY_WITH_SOAP = "ownedHandWashingFacilityWithSoap";
    public static final String OWNED_TREATED_BED_NET = "ownedTreatedBedNet";
    public static final String OWNED_AN_IMPROVED_LATRINE = "ownedAnImprovedLatrine";
    public static final String BED_NET_COUNT = "bedNetCount";
    public static final String HAS_IMPROVED_WATER_RESOURCE = "hasImprovedWaterSource";

    //Encounter Names
    //Assessment Types
    public static final String ICCM = "ICCM";
    public static final String OTHER_SYMPTOMS = "OTHER_SYMPTOMS";
    public static final String RMNCH = "RMNCH";
    public static final String EYE_CARE = "EYE_CARE";
    public static final String CATARACT = "CATARACT";
    public static final String ANC = "ANC";
    public static final String PNC = "PNC";
    /** PNC mother Observation.component code.text for JSON-serialized illness map (round-trip with request pncIllness). */
    public static final String PNC_COMPONENT_PNC_ILLNESS = "pncIllness";
    /** PNC mother Observation.component code.text for JSON-serialized risk map (request motherRisks / response highRiskMother). */
    public static final String PNC_COMPONENT_MOTHER_RISKS = "motherRisks";
    /** PNC mother Observation.component code.text for JSON-serialized gaps list (request pncGaps / response gapsInPnc). */
    public static final String PNC_COMPONENT_PNC_GAPS = "pncGaps";
    /** Response key for {@link #PNC_COMPONENT_MOTHER_RISKS} — see {@link com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyInfo#getHighRiskMother()}. */
    public static final String HIGH_RISK_MOTHER = "highRiskMother";
    /** Response key for {@link #PNC_COMPONENT_PNC_GAPS} — see {@link com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyInfo#getGapsInPnc()}. */
    public static final String GAPS_IN_PNC = "gapsInPnc";
    public static final String PNC_MOTHER = "PNC_MOTHER";
    public static final String PNC_NEONATE = "PNC_NEONATE";
    public static final String CHILDHOOD_VISIT = "CHILDHOOD_VISIT";
    public static final String PWPROFILE = "PWPROFILE";
    public static final String PREGNANCYOUTCOME = "PREGNANCYOUTCOME";
    public static final String CHILD_IMMUNIZATION = "CHILD_IMMUNIZATION";
    public static final String OTHER_SERVICES = "OTHER_SERVICES";
    public static final String OTHER_SERVICES_OTHERS_DESCRIPTION = "osQ14OthersDescription";
    public static final String ICCM_UNDER_2M = "UNDER_TWO_MONTHS";
    public static final String ICCM_ABOVE_2M_5Y = "UNDER_FIVE_YEARS";
    //Medical Review
    public static final String ABOVE_5_GENERAL_MEDICAL_REVIEW = "ABOVE_FIVE_YEARS";
    public static final String PREGNANCY_ANC_MEDICAL_REVIEW = "ANC_REVIEW";
    public static final String TB_MEDICAL_REVIEW = "TB_REVIEW";
    public static final String PREGNANCY_ANC_MOTHER_MEDICAL_REVIEW = "MOTHER_DELIVERY_REVIEW";
    public static final String LABOUR_DETAILS = "MOTHER_LABOUR_DETAILS";
    public static final String BMI_DETAILS = "BMI_DETAILS";
    public static final String TB_TREATMENT_OUTCOME = "TB_TREATMENT_OUTCOME";
    public static final String PREGNANCY_ANC_NEONATE_MEDICAL_REVIEW = "NEONATE_BIRTH_REVIEW";
    public static final String PNC_MOTHER_MEDICAL_REVIEW = "PNC_MOTHER_REVIEW";
    public static final String PNC_CHILD_MEDICAL_REVIEW = "PNC_CHILD_REVIEW";

    //General Signs
    public static final String GENERAL_DANGER_SIGNS = "generalDangerSigns";
    public static final String VOMITING = "vomitingEverything";
    public static final String BREASTFEED = "breastfeed";
    public static final String UNUSUAL_SLEEPY = "unusualSleepy";
    public static final String CONVULSION = "convulsionPastFewDays";

    // HIV
    public static final String HIV_HISTORY = "hivHistory";
    public static final String HIV_POPULATION_TYPE = "hivPopulationType";
    public static final String IS_HIV_TESTED_BEFORE = "isHIVTestedBefore";
    public static final String HIV_TEST_DURATION = "hivTestDuration";
    public static final String HIV_A1_TEST_RESULT = "hivA1TestResult";
    public static final String HIV_A2_TEST_RESULT = "hivA2TestResult";
    public static final String HIV_A3_TEST_RESULT = "hivA3TestResult";
    public static final String REACTIVE = "Reactive";
    public static final String INCONCLUSIVE = "inconclusive";
    public static final String HIV_ENTRY_POINT = "hivEntryPoint";
    public static final String EMTCT_HIV_ENTRY_POINT = "emtctHIVEntryPoint";
    public static final String OTHER_POPULATION_TYPE="otherPopulationType";
    public static final String HIV_SYPHILLIS_DUO_TEST = "hivSyphilisDuoTest";
    public static final String HBSAG_TEST = "hbsAGTest";
    public static final String EXPECTED_DATE_OF_DELIVERY = "expectedDateOfDelivery";

    public static final int FIRST_TRIMESTER_END_DAYS = 90;
    public static final int SECOND_TRIMESTER_END_DAYS = 188;
    public static final String HIV_MEDICAL_SCREENING = "HIV_MEDICAL_SCREENING";
    public static final String EMTCT_HIV_MEDICAL_SCREENING = "EMTCT_HIV_MEDICAL_SCREENING";
    public static final String HIV_MEDICAL_REVIEW = "HIV_MEDICAL_REVIEW";
    public static final String EMTCT_HIV_MEDICAL_REVIEW = "EMTCT_HIV_MEDICAL_REVIEW";
    public static final String HIV_REVIEW = "HIV_REVIEW";
    public static final String SCREENING_CONSENT = "Screening Consent";

    public static final String WHO_CLINICAL_STAGE = "whoClinicalStage";
    public static final String CONFIRM_DIAGNOSIS = "confirmDiagnosis";
    public static final String COMORBIDITIES_COINFECTIONS = "comorbiditiesCoinfections";
    public static final String TB_STATUS = "tbStatus";
    public static final String PREGNANCY_BREAST_FEED_STATUS = "pregnancyBreastfeedStatus";
    public static final String AHD_STATUS = "ahdStatus";
    public static final String DSD_STATUS = "dsdStatus";
    public static final String MODEL = "model";
    public static final String GESTATIONAL_IN_WEEKS = "gestationalInWeeks";
    public static final String TB_PREVENTIVE_TREATMENT = "tbPreventive";
    public static final String COTRIMOXAZOLE = "cotrimoxazole";
    public static final String TB_TREATMENT = "tbTreatment";
    public static final String CRYPTOCOCCAL_MENINGITIS = "cryptococcalMeningitis";
    public static final String CD4_DETAILS = "CD4_DETAILS";
    public static final String CD4 = "CD4";
    public static final String CD4_PERCENTAGE = "CD4 Percentage";
    public static final String HIV_SCREENING_DETAILS = "HIV_SCREENING_DETAILS";
    public static final String IS_HIV_TESTED_POSITIVE = "IS_HIV_TESTED_POSITIVE";
    public static final String SP_CVD_RISK = "cvd-risk";
    public static final String EMTCT_VISIT_STATUS = "emtctVisitStatus";
    public static final String HIV_FLOW_TYPE = "hivFlowType";
    public static final String HIV_IMR = "hivImr";
    public static final String HIV_CMR = "hivCmr";
    public static final String ART_CODE = "artCode";
    public static final String ANC_REG_NUMBER = "ancRegNumber";
    public static final String EMTCT_ENROLL_DATE = "emtctEnrollDate";
    public static final String VIRAL_LOAD = "Viral Load";
    public static final String WEEK = "Week";
    public static final String WEEKS = "Weeks";
    public static final String MATERNAL_OUTCOME="maternalOutcome";
    public static final String IS_VIRAL_LOAD_TEST_RECOMMENDED="isViralLoadTestRecommended";
    public static final String CD4_VALUE = "cd4";
    public static final String CD4_PERCENTAGE_VALUE = "cd4Percentage";
    public static final String HIV_CONFIRMED_DATE = "hivConfirmedDate";
    public static final String ENTRY_POINT = "entryPoint";
    public static final String OTHER_ENTRY_POINT = "otherEntryPoint";
    public static final String POPULATION_TYPE = "hivPopulationType";

    //nutritional Status
    public static final String NUTRITIONAL_STATUS = "nutritionalStatus";
    public static final String OEDEMA_OF_BOTH_FEET = "oedemaOfBothFeet";
    public static final String MUAC_CODE = "MUAC";

    public static final String FEVER = "fever";
    public static final String DIARRHOEA = "diarrhoea";
    public static final String COUGH = "cough";

    //Diarrhoea
    public static final String BLOODY_DIARRHOEA = "bloodyDiarrhoea";
    public static final String ZINC = "zinc";
    public static final String ORS = "ORS";
    public static final String JELLY_WATER = "JellyWater";
    public static final String SSS = "sss";
    public static final String BIRTH = "birth";
    public static final String CBS_SIGNS = "cbs_signs";
    //Fever
    public static final String RDT_TEST = "RDTTest";
    public static final String ACT = "ACT";
    public static final String TEMPERATURE = "temperature";

    //Cough
    public static final String CHEST_DRAWING = "chestIndrawing";
    public static final String AMOXICILLIN = "amoxicillin";
    public static final String BREATH_PER_MINUTE = "breathsPerMinute";

    //Medication Dispense status
    public static final String UNKNOWN = "UNKNOWN";
    public static final String COMPLETED = "COMPLETED";
    public static final String DISPENSED = "DISPENSED";

    //TB
    public static final String COMORBIDITIES = "comorbidities";

    //ANC
    public static final String TAKES_FANCIDAR_TABLETS = "takesFancidarTablets";
    public static final String LAST_MENSTRUAL_PERIOD = "lastMenstrualPeriod";
    public static final String ESTIMATED_DELIVERY_DATE = "estimatedDeliveryDate";
    public static final String IS_MALE_PARTNER_PRESENT = "isMalePartnerPresent";
    public static final String SLEEPS_UNDER_BED_NET = "sleepsUnderBedNet";
    public static final String EATS_MORE_THAN_BEFORE = "eatsMoreThanBefore";
    public static final String TAKES_IRON_FLOAT_TABLETS = "takesIronFolateTablets"; //Need to add medication Dispense
    public static final String PRIORITY_PREGNANCY = "priorityPregnancy";
    public static final String MISCARRIAGE = "miscarriageOrStillbirth";
    public static final String PLACE_OF_DELIVERY = "placeOfDelivery";
    public static final String OTHER_PLACE_OF_DELIVERY = "otherPlaceOfDelivery";
    public static final String EATS_4GROUP_IRON_VITA_RICH_FOODS = "eats4GroupIronAndVitaminARichFoods";
    public static final String GESTATIONAL_AGE = "gestationalAge";
    public static final String BIRTH_PLAN_MADE = "birthPlanMade";
    public static final String DEATH_OF_MOTHER = "deathOfMother";
    public static final String STILL_BIRTH = "Still Birth";

    // ANC pregnancyInfos vitals (for fetch-synced-data)
    public static final String PREVIOUS_PREGNANCY_COMPLICATIONS = "previousPregnancyComplications";
    public static final String PREGNANT_WOMAN_EXISTING_ILLNESS = "pregnantWomanExistingIllness";
    public static final String PREGNANT_WOMAN_ON_TREATMENT = "pregnantWomanOnTreatment";
    public static final String HIGH_RISK_PREGNANT_WOMAN = "highRiskPregnantWoman";
    public static final String GAPS_IN_ANC = "gapsInAnc";
    public static final String COMPLICATIONS_DURING_DELIVERY = "complicationsDuringDelivery";
    public static final String TYPE_OF_ABORTION = "typeOfAbortion";
    public static final String NEONATE_HOUSEHOLD_MEMBER_LOCAL_ID = "neonateHouseholdMemberLocalId";
    public static final String IS_DELIVERY_AT_HOME = "isDeliveryAtHome";

    /** Pregnancy info vitals stored as valueCodeableConcept (multiple codings) instead of valueString. */
    public static final List<String> PREGNANCY_INFO_LIST_VITAL_TYPES = List.of(PREVIOUS_PREGNANCY_COMPLICATIONS,
            PREGNANT_WOMAN_EXISTING_ILLNESS, PREGNANT_WOMAN_ON_TREATMENT, HIGH_RISK_PREGNANT_WOMAN, GAPS_IN_ANC,
            COMPLICATIONS_DURING_DELIVERY);

    // ANC section Observations (new assessment)
    public static final String ANC_VACCINATION_SUPPLEMENTS = "ancVaccinationAndSupplements";
    public static final String ANC_DANGER_SIGNS = "ancDangerSignsRiskIdentification";
    public static final String ANC_MEDICAL_HISTORY_PHYSICAL_EXAM = "ancMedicalHistoryPhysicalExamination";
    public static final String ANC_POINT_OF_CARE_INVESTIGATIONS = "ancPointOfCareInvestigations";
    public static final String ANC_SERVICES_BIRTH_PREPAREDNESS = "ancServicesBirthPreparedness";
    public static final String ANC_BMI_CATEGORY = "ancBmiCategory";
    public static final String TT_TD_COMPLETED = "ttTdCompleted";
    public static final String FOLIC_ACID_TOTAL_CONSUMED = "folicAcidTotalConsumed";
    public static final String FOLIC_ACID_PROVIDED = "folicAcidProvided";
    public static final String IFA_TOTAL_CONSUMED = "ifaTotalConsumed";
    public static final String IFA_PROVIDED = "ifaProvided";
    public static final String CALCIUM_TOTAL_CONSUMED = "calciumTotalConsumed";
    public static final String CALCIUM_PROVIDED = "calciumProvided";
    public static final String DANGER_SIGNS_13_27 = "dangerSignsExperienced13To27";
    public static final String DANGER_SIGNS_12 = "dangerSignsExperienced12";
    public static final String DANGER_SIGNS_28_40 = "dangerSignsExperienced28To40";
    public static final String EDEMA = "edema";
    public static final String URINARY_ALBUMIN = "urinaryAlbumin";
    public static final String URINARY_BILIRUBIN = "urinaryBilirubin";
    public static final String URINARY_SUGAR = "urinarySugar";
    public static final String BLOOD_SUGAR = "bloodSugar";
    public static final String BLOOD_SUGAR_FASTING = "bloodSugarFasting";
    public static final String BLOOD_SUGAR_RANDOM = "bloodSugarRandom";
    public static final String HEMOGLOBIN = "hemoglobin";
    public static final String FACILITY_IDENTIFIED_FOR_DELIVERY = "facilityIdentifiedForDelivery";
    public static final String ANC_VISITS_OTHER_PROVIDERS = "ancVisitsOtherProviders";
    public static final String ANC_FROM_MEDICAL_DOCTOR = "ancFromMedicalDoctor";
    public static final String ULTRASOUND = "ultrasound";

    // Pregnancy Outcome
    public static final String PREGNANCY_OUTCOME_ABORTION = "pregnancyOutcomeAbortion";
    public static final String PREGNANCY_OUTCOME_DELIVERY = "pregnancyOutcomeDelivery";
    public static final String PREGNANCY_OUTCOME_MATERNAL_DEATH = "pregnancyOutcomeMaternalDeath";
    public static final String PREGNANCY_OUTCOME_NEWBORN = "pregnancyOutcomeNewborn";
    public static final String GESTATION_MONTH_AT_ABORTION = "gestationMonthAtAbortion";
    public static final String MODE_OF_DELIVERY = "modeOfDelivery";
    public static final String BIRTH_ATTENDANT = "birthAttendant";
    public static final String ANY_COMPLICATIONS_DURING_DELIVERY = "anyComplicationsDuringDelivery";
    public static final String TIME_OF_DEATH = "timeOfDeath";
    public static final String GESTATION_MONTH_AT_DEATH = "gestationMonthAtDeath";
    public static final String CAUSE_OF_DEATH = "causeOfDeath";
    public static final String IS_BABY_ALIVE = "isBabyAlive";
    public static final String BIRTH_WEIGHT = "birthWeight";
    public static final String SEX = "sex";
    public static final String CAUSE_OF_NEONATAL_DEATH = "causeOfNeonatalDeath";
    public static final String STILL_BIRTH_NUMBERS = "stillbirthNumbers";
    public static final String LIVE_BIRTH_NUMBERS = "liveBirthNumbers";
    public static final String MATERNAL_DEATH = "maternalDeath";
    public static final String ABORTION = "abortion";
    public static final String NEWBORN_DEATH_NUMBERS = "newbornDeathNumbers";
    public static final String PREGNANCY_EPISODE_ID = "pregnancyEpisodeId";

    //PNC
    public static final String NO_OF_NEONATES = "noOfNeonates";
    public static final String NEONATE_PATIENT_ID = "neonatePatientId";
    public static final String DATE_OF_DELIVERY = "dateOfDelivery";
    public static final String PNC_CREATED_DATE = "pncCreatedDate";
    public static final String AGE_OF_LAST_CHILD = "ageOfLastChild";
    public static final String PREGNANCY_TEST = "pregnancyTest";
    public static final String CHLORHEXIDINE = "chlorhexidine";
    public static final String FATHER_PRESENT = "fatherPresent";
    public static final String EXCLUSIVELY_BREASTFEEDING = "exclusivelyBreastfeeding";
    public static final String DEATH_OF_NEW_BORN = "deathOfNewBorn";
    public static final String LOW_BIRTH_WEIGHT = "lowBirthWeight";
    public static final String NEWBORN_REFERRED_TO_SBCU = "newBornReferredToSBCU";
    public static final String PLANNED_VISIT_DATE = "plannedVisitDate";
    public static final String ACTUAL_VISIT_DATE = "actualVisitDate";
    public static final String PENTA_OPV_GIVEN = "pentaOpvGiven";
    public static final String MEASLES_ONE_GIVEN = "measles1Given";
    public static final String YELLOW_FEVER_VACCINE_GIVEN = "yellowFeverVacineGiven";
    public static final String MEASLES_TWO_GIVEN = "measles2Given";
    public static final String POST_REFERRAL_FOLLOWUP_DONE = "postReferralFollowUpDone";

    //childHood (assessmentDetails.pncChild - JSON shape)
    public static final String VISIT_NO = "visitNo";
    public static final String CONGENITAL_DEFECT = "congenitalDefect";
    /** Response key for {@link #VISIT_NO} in member-assessment-history, matching PregnancyInfo's childVisitNo. */
    public static final String CHILD_VISIT_NO = "childVisitNo";
    /** Response key for {@link #CONGENITAL_DEFECT} in member-assessment-history. */
    public static final String CHILD_CONGENITAL_DEFECT = "childCongenitalDefect";
    public static final String CHILDHOOD_WEIGHT = "weight";
    public static final String CHILD_REFERRAL = "childReferral";
    public static final String CHILD_REFERRAL_FACILITY_TYPE = "childReferralFacilityType";
    public static final String CHILD_FEED_LAST_24_HRS = "childFeedLast24Hrs";
    public static final String OTHER_CHILD_FEED = "otherChildFeed";
    public static final String HRS_BREAST_FED = "hrsBreastFed";
    public static final String ANY_ILLNESS = "anyIllness";
    public static final String CHILD_ILLNESS_TYPE = "childIllnessType";
    public static final String MONTH_ADDITIONAL_FEED_GIVEN = "monthAdditionalFeedGiven";
    public static final String CHILD_BREAST_FEEDING = "childBreastFeeding";
    public static final String ADDITIONAL_FOOD_24_HRS = "additionalFood24Hrs";
    public static final String RECEIVED_VACCINE = "receivedVaccine";
    public static final String DERWORMING_MEDICINE = "dewormingMedicine";
    public static final String MUAC = "MUAC";
    public static final String MUAC_CM = "muacInCentimeter";

    //Summary
    public static final String NO_OF_DAYS = "noOfDays";
    public static final String NO_OF_DAYS_OF_FEVER = "noOfDaysOfFever";
    public static final String NO_OF_DAYS_OF_DIARRHOEA = "noOfDaysOfDiarrhoea";
    public static final String NO_OF_DAYS_OF_COUGH = "noOfDaysOfCough";

    public static final String SIGNS = "signs";
    public static final String SIGNS_DISPLAY_NAME = "Signs";
    /** Observation map key for tele-support / assessment-history symptom lists. */
    public static final String ASSESSMENT_HISTORY_SYMPTOMS = "symptoms";
    public static final String IS_TAKEN_TO_CLINIC = "isTakenToClinic";
    public static final String NEAREST_PHU_REFERRED_TO = "nearestPHUReferredTo";
    public static final String NEXT_VISIT_DATE = "nextVisitDate";

    //Meta Data Types
    public static final String META_UNDER_TWO_MONTHS = "UnderTwoMonths";
    public static final String META_UNDER_FIVE_YEARS = "UnderFiveYears";
    public static final String META_ABOVE_FIVE_YEARS = "AboveFiveYears";
    public static final String META_PNC_MOTHER_MEDICAL_REVIEW = "PNC-Mother";

    //Extension Types
    public static final String EXTENSION_EDUCATION_URL = "http://hl7.org/fhir/StructureDefinition/patientEducationLevel" ;
    public static final String EXTENSION_ENROLLMENT_URL = "http://hl7.org/fhir/StructureDefinition/enrollmentAt";
    public static final String EXTENSION_OCCUPATION_URL = "http://hl7.org/fhir/StructureDefinition/patientOccupation" ;

    //ABOVE FIVE YEARS
    public static final String CLINICAL_NOTES = "clinicalNotes";
    public static final String PRESENTING_COMPLAINTS = "presentingComplaints";
    public static final String SYSTEMIC_EXAMINATIONS = "systemicExaminations";
    public static final String PHYSICAL_EXAMINATIONS = "physicalExaminations";
    public static final String MEDICAL_SUPPLIES = "medicalSupplies";

    //ZERO TO TWO MONTHS Medical Review
    public static final String ACTIVITY = "activity";
    public static final String PULSE = "pulse";
    public static final String BMI = "bmi";
    public static final String FUNDAL_HEIGHT = "fundalHeight";
    public static final String GENDER = "gender";
    public static final String NEONATE_OUTCOME = "neonateOutcome";
    public static final String HEIGHT = "height";
    public static final String PATIENT_TYPE = "patient-type";
    public static final String WEIGHT = "weight";
    public static final String WAZ = "WAZ";
    public static final String WHZ = "WHZ";
    public static final String SYSTOLIC = "systolic";
    public static final String MMHG = "mmHg";
    public static final String BPM = "BPM";
    public static final String CMS = "cms";
    public static final String CM = "cm";
    public static final String MIN = "min";
    public static final String KGM2 = "kg/m2";
    public static final String KG = "kg";
    public static final String CELL_MM3 = "cells/mm3";
    public static final String PERCENTAGE = "%";
    public static final String DIASTOLIC = "diastolic";
    public static final String YELLOW_SKIN_OR_FACE_LESS_THAN_24_HRS = "yellowSkinOrFaceLessThan24hrs";
    public static final String YELLOW_PALMS_AND_SOLES = "yellowPalmsAndSoles";
    public static final String JAUNDICE_APPEARING = "jaundiceAppearing";
    public static final String NO_JAUNDICE = "noJaundice";
    public static final String SOLES_NOT_YELLOW = "solesNotYellow";
    public static final String STOPED_FEEDING = "stoppedFeeding";
    public static final String CONVULSIONS = "convulsions";
    public static final String SEVERE_CHEST_INDRAWING = "severeChestIndrawing";
    public static final String MOVES_WHEN_STIMULATED = "movesWhenStimulated";
    public static final String MOVE_ONLY_WHEN_STIMULATED_OR_NO_MOVEMENT_WHEN_STIMULATED =
            "moveWhenStimulatedOrNoMovementOnStimulation";
    public static final String LOW_BODY_TEMPERATURE = "lowBodyTemperature";
    public static final String UNBILICUS_RED_OR_DRAINING_PUS = "umbilicusRedOrDrainingPus";
    public static final String SKIN_PUSTULES = "skinPustules";
    public static final String TIME_PERIOD = "timePeriod";
    public static final String BLOOD_IN_STOOL = "bloodInStool";
    public static final String NO_MOVEMENT_ON_STIMILATION = "noMovementOnStimulation";
    public static final String RESTLESS_OR_IRRITABLE = "restlessOrIrritable";
    public static final String SUNKEN_EYES = "sunkenEyes";
    public static final String SKIN_PINCH = "skinPinch";
    public static final String EYE_TEST_OUTCOME = "eyeTestOutcome";
    public static final String GLASS_POWER = "glassPower";
    public static final String FIRST_TIME_USER = "firstTimeUser";
    public static final String HAVE_THE_GLASSES_BEEN_SOLD = "haveTheGlassesBeenSold";
    public static final String TYPE_OF_GLASS = "typeOfGlass";
    public static final String TYPE_OF_FRAME = "typeOfFrame";
    public static final String POSITIVE_VIROLOGICAL_TEST_INFANT = "hasPositiveVirologicalTestForInfant";
    public static final String IS_MOTHER_POSITIVE_AND_CHILD_NEGATIVE = "isMotherPositiveAndChildNegative";
    public static final String POSITIVE_ANTIBODY_FOR_INFANT = "hasPositiveAntibodyTestForInfant";
    public static final String IS_MOTHER_POSITIVE_AND_INFANT_NOT_TESTED = "isMotherPositiveAndInfantNotTested";
    public static final String NEGATIVE_MOTHER_AND_CHILD = "hasNegativeTestForMotherOrChild";
    public static final String ANY_BREAST_FEEDING_DIFFICULTY = "anyBreastfeedingDifficulty";
    public static final String LESS_THAN_8_BREASTFEEDS_IN_24_HRS = "lessThan8BreastfeedsIn24hrs";
    public static final String SWITCHING_BREAST_FREQUENTLY = "switchingBreastFrequently";
    public static final String NOT_INCREASING_BF_DURING_ILLNESS = "notIncreasingBFDuringIllness";
    public static final String RECEIVES_OTHER_FOOD_OR_DRINKS = "receivesOtherFoodsOrDrinks";
    public static final String MOUTH_ULCER_OR_THRUSH = "mouthUlcersOrThrush";
    public static final String UNDER_WEIGHT = "underweight";
    public static final String POSITIONING = "positioning";
    public static final String ATTACHMENT = "attachment";
    public static final String SUCKLING = "suckling";
    public static final String NO_FEEDING_PROBLEM = "noFeedingProblem";
    public static final String INAPPROPRIATE_REPLACEMENT_FEEDS = "inappropriateReplacementFeeds";
    public static final String INSUFFICENT_REPLACEMENT_FEEDS = "insufficientReplacementFeeds";
    public static final String INCORRECTLY_PREPARED_MILK = "incorrectlyPreparedMilk";
    public static final String USE_OF_FEEDING_BOTTLE = "useOfFeedingBottle";
    public static final String HIV_MOTHER_MIXING_FEEDS = "HIVMotherMixingFeeds";
    public static final String BOTTLE_FEEDING = "bottleFeeding";
    public static final String LOW_WEIGHT_FOR_AGE = "lowWeightForAge";
    public static final String THRUSH = "thrush";
    public static final String IMMUNISATION_STATUS = "immunisationStatus";
    public static final String RESPIRATION_RATE = "respirationRate";
    public static final String VIT_A_FOR_MOTHER = "vitAForMother";
    public static final String ALBENDAZOLE = "albendazole";
    public static final String BREAST_FEEDING = "breastFeeding";
    public static final String OBSERVATION_JAUNDICE = "jaundice";
    public static final String OBSERVATION_VERY_RARE_DISEASE = "verySevereDisease";
    public static final String OBSERVATION_DIARRHOEA = "diarrhoea";
    public static final String OBSERVATION_BREAST_FEEDING_PROBLEM = "breastfeedingProblem";
    public static final String OBSERVATION_NON_BREAST_FEEDING_PROBLEM = "nonBreastfeedingProblem";
    public static final String OBSERVATION_HIV_INFECTION = "hivInfection";
    public static final String OBSERVATION_CLINICAL_SUMMARY = "clinicalSummaryAndSigns";
    public static final String OBSERVATION_JAUNDICE_DISPLAY_NAME = "Jaundice";
    public static final String OBSERVATION_VERY_RARE_DISEASE_DISPLAY_NAME = "Very Severe Disease (PSBI)";
    public static final String OBSERVATION_DIARRHOEA_DISPLAY_NAME = "Diarrhoea";
    public static final String OBSERVATION_BREAST_FEEDING_PROBLEM_DISPLAY_NAME = "Feeding Problem (For all Breastfeeding)";
    public static final String OBSERVATION_NON_BREAST_FEEDING_PROBLEM_DISPLAY_NAME = "Feeding Problem (For all Non-Breastfeeding)";
    public static final String OBSERVATION_HIV_INFECTION_DISPLAY_NAME = "Check for HIV Infection";
    public static final String OBSERVATION_COUGH = "cough";
    public static final String OBSERVATION_COUGH_DISPLAY_NAME = "Cough / Difficult Breathing";
    public static final String OBSERVATION_FEVER = "fever";
    public static final String OBSERVATION_FEVER_DISPLAY_NAME = "Fever";
    public static final String OBSERVATION_ANAEMIA = "anemia";
    public static final String OBSERVATION_EAR_PROBLEM = "earProblem";
    public static final String OBSERVATION_EAR_PROBLEM_DISPLAY_NAME = "Ear Problem";
    public static final String OBSERVATION_GENERAL_DANGER_SIGNS = "generalDangerSigns";
    public static final String OBSERVATION_GENERAL_DANGER_SIGNS_DISPLAY_NAME = "General Danger Signs";
    public static final String OBSERVATION_FEVER_SIGNS = "feverSigns";
    public static final String OBSERVATION_DIARRHOEA_SIGNS = "diarrhoeaSigns";
    public static final String OBSERVATION_ANAEMIA_SIGNS = "anemiaSigns";
    public static final String OBSERVATION_HIV_RDT = "hivRDT";
    public static final String OBSERVATION_ANAEMIA_DISPLAY_NAME = "Malnutrition / Anemia";
    public static final String OBSERVATION_HIV_RDT_DISPLAY_NAME = "HIV / AIDS  RDT";
    public static final String UNABLE_TO_DRINK_OR_BREASTFEED = "unableToDrinkOrBreastfeed";
    public static final String VOMITING_EVERYTHING = "vomitingEverything";
    public static final String HISTORY_OF_CONVULSION = "historyOfConvulsion";
    public static final String CONVULSING_NOW = "convulsingNow";
    public static final String LETHARGIC_OR_UNCONSCIOUS = "lethargicOrUnconscious";
    public static final String COUGH_OR_DIFFICULT_BREATHING = "coughOrDifficultBreathing";
    public static final String CHEST_INDRAWING = "chestIndrawing";
    public static final String STRIDOR = "stridor";
    public static final String HAS_FEVER = "hasFever";
    public static final String HAS_NIGHT_SWEATS = "hasNightSweats";
    public static final String HAS_DIARRHOEA = "diarrhoea";
    public static final String IS_MOTHER_HAS_FEVER = "isMotherHasFever";
    public static final String MICROSCOPY_RESULT = "microscopyResult";
    public static final String HAS_EAR_PAIN = "hasEarPain";
    public static final String EAR_DISCHARGE = "earDischarge";
    public static final String APPETITE_TEST = "appetiteTest";
    public static final String MOTHER = "mother";
    public static final String CHILD = "child";
    public static final List<String> UNDER_2_MONTHS_EXAMINATION = List.of(OBSERVATION_JAUNDICE, OBSERVATION_VERY_RARE_DISEASE, OBSERVATION_DIARRHOEA,
            OBSERVATION_BREAST_FEEDING_PROBLEM, OBSERVATION_NON_BREAST_FEEDING_PROBLEM, OBSERVATION_HIV_INFECTION);
    public static final List<String> UNDER_5_YEARS_EXAMINATION = List.of(OBSERVATION_GENERAL_DANGER_SIGNS, OBSERVATION_COUGH, OBSERVATION_DIARRHOEA,
            OBSERVATION_FEVER, OBSERVATION_EAR_PROBLEM, OBSERVATION_ANAEMIA, OBSERVATION_HIV_RDT);
    public static final Map<String, String> UNDER_2_MONTHS_EXAMINATION_DISPLAY_NAMES_MAP = Map.of(OBSERVATION_JAUNDICE,
            OBSERVATION_JAUNDICE_DISPLAY_NAME, OBSERVATION_VERY_RARE_DISEASE,
            OBSERVATION_VERY_RARE_DISEASE_DISPLAY_NAME, OBSERVATION_DIARRHOEA, OBSERVATION_DIARRHOEA_DISPLAY_NAME,
            OBSERVATION_BREAST_FEEDING_PROBLEM, OBSERVATION_BREAST_FEEDING_PROBLEM_DISPLAY_NAME,
            OBSERVATION_NON_BREAST_FEEDING_PROBLEM, OBSERVATION_NON_BREAST_FEEDING_PROBLEM_DISPLAY_NAME,
            OBSERVATION_HIV_INFECTION, OBSERVATION_HIV_INFECTION_DISPLAY_NAME);
    public static final Map<String, String> UNDER_5_YEARS_EXAMINATION_DISPLAY_NAMES = Map.of(
            OBSERVATION_GENERAL_DANGER_SIGNS, OBSERVATION_GENERAL_DANGER_SIGNS_DISPLAY_NAME, OBSERVATION_COUGH,
            OBSERVATION_COUGH_DISPLAY_NAME, OBSERVATION_DIARRHOEA, OBSERVATION_DIARRHOEA_DISPLAY_NAME,
            OBSERVATION_FEVER, OBSERVATION_FEVER_DISPLAY_NAME, OBSERVATION_EAR_PROBLEM,
            OBSERVATION_EAR_PROBLEM_DISPLAY_NAME, OBSERVATION_ANAEMIA, OBSERVATION_ANAEMIA_DISPLAY_NAME,
            OBSERVATION_HIV_RDT, OBSERVATION_HIV_RDT_DISPLAY_NAME);
    public static final Map<String, String> UNDER_5_SIGNS = Map.of(OBSERVATION_ANAEMIA_SIGNS, OBSERVATION_ANAEMIA, OBSERVATION_FEVER_SIGNS, OBSERVATION_FEVER, OBSERVATION_DIARRHOEA_SIGNS, OBSERVATION_DIARRHOEA);


    public static final String APGAR_SCORE_ONE_MINUTE = "apgarScoreOneMinute";
    public static final String APGAR_SCORE_FIVE_MINUTE = "apgarScoreFiveMinute";
    public static final String APGAR_SCORE_TEN_MINUTE = "apgarScoreTenMinute";
    public static final String OBSTETRIC_EXAMINATION = "obstetricExaminations";
    public static final String PREGNANCY_HISTORY = "pregnancyHistory";
    public static final String BP = "bp";
    public static final String BG = "bg";
    /** Blood glucose measurement type from Observation component: {@code fbs} or {@code rbs}. */
    public static final String BG_TYPE = "bgType";
    public static final String FETAL_HEART_RATE = "fetalHeartRate";
    public static final String DOES_MOTHER_HAVE_A_DELIVERY_KIT = "doesMotherHaveADeliveryKit";

    public static final String DATE_AND_TIME_OF_LABOUR_ONSET = "dateAndTimeOfLabourOnset";
    public static final String DATE_AND_TIME_OF_DELIVERY = "dateAndTimeOfDelivery";
    public static final String DELIVERY_TYPE = "deliveryType";
    public static final String DELIVERY_BY = "deliveryBy";
    public static final String DELIVERY_AT = "deliveryAt";
    public static final String TREATMENT_OUTCOME = "treatmentOutcome";
    public static final String DELIVERY_AT_OTHER = "deliveryAtOther";
    public static final String DELIVERY_STATUS = "deliveryStatus";
    public static final String DELIVERY_BY_OTHER = "deliveryByOther";
    public static final String OTHERS_SPECIFY = "Others (Specify)";
    public static final String SPECIFY = "Specify";
    public static final String GRIMACE = "grimace";
    public static final String APPEARANCE = "appearance";
    public static final String RESPIRATION = "respiration";
    public static final String NO_OF_FETUS = "noOfFetus";
    public static final String GENERAL_CONDITION_OF_MOTHER = "generalConditionOfMother";
    public static final String STATE_OF_THE_PERINEUM = "stateOfThePerineum";
    public static final String TEAR = "tear";
    public static final String STATE_OF_BABY = "stateOfBaby";
    public static final String GRAVIDA = "gravida";
    public static final String PARITY = "parity";
    public static final String PATIENT_BLOOD_GROUP = "patientBloodGroup";
    public static final String SITE_OF_DISEASE = "siteOfDisease";
    public static final String ORGAN_AFFECTED = "organAffected";

    public static final String MOTHER_ALIVE = "motherAlive";
    public static final String CHILD_ALIVE = "childAlive";
    public static final String MATERNAL_HEALTH_ASSESSMENT = "maternalHealthAssessment";
    // Maternal health assessment component codes (PNC mother)
    public static final String GDM_PATIENT = "gdmPatient";
    public static final String DM_PATIENT = "dmPatient";
    public static final String HTN_PATIENT = "htnPatient";
    public static final String ON_TREATMENT_HTN_ECLAMPSIA = "onTreatmentHtnEclampsia";
    public static final String ON_TREATMENT_DM_GDM = "onTreatmentDmGdm";
    public static final String RANDOM_BLOOD_SUGAR_UNIT = "randomBloodSugarUnit";
    public static final String FASTING_BLOOD_SUGAR_UNIT = "fastingBloodSugarUnit";
    public static final String HEMOGLOBIN_UNIT = "hemoglobinUnit";
    public static final String WEIGHT_UNIT = "weightUnit";
    public static final String SYSTOLIC_UNIT = "systolicUnit";
    public static final String DIASTOLIC_UNIT = "diastolicUnit";
    public static final String PULSE_UNIT = "pulseUnit";
    public static final String TEMPERATURE_UNIT_KEY = "temperatureUnit";
    public static final String VITAMIN_A_CONSUMED = "vitaminAConsumed";
    public static final String IFA_TABLETS_PROVIDED = "ifaTabletsProvided";
    public static final String IFA_TABLETS_CONSUMED = "ifaTabletsConsumed";
    public static final String CALCIUM_TABLETS_PROVIDED = "calciumTabletsProvided";
    public static final String CALCIUM_TABLETS_CONSUMED = "calciumTabletsConsumed";
    public static final String RANDOM_BLOOD_SUGAR = "randomBloodSugar";
    public static final String DAYS_SINCE_DELIVERY = "daysSinceDelivery";
    public static final String POSTPARTUM_DANGER_SIGNS = "postpartumDangerSigns";
    public static final String PNC_MOTHER_SYSTEMIC_EXAMINATION = "pncMotherSystemicExamination";
    public static final String PNC_CHILD_PHYSICAL_EXAMINATIONS = "pncMotherPhysicalExaminations";
    public static final String BREAST_CONDITION = "breastCondition";
    public static final String HAVE_BREATHING_PROBLEMS = "haveBreathingProblems";
    public static final String INVOLUTIONS_OF_THE_UTERUS = "involutionsOfTheUterus";
    public static final String BREAST_CONDITION_NOTES = "breastConditionCondition";
    public static final String INVOLUTIONS_OF_THE_UTERUS_NOTES = "involutionsOfTheUterusCondition";
    public static final String CONGENITAL_DETECT = "congenitalDetect";
    public static final String CORD_EXAMINATION = "cordExamination";
    public static final String EXCLUSIVE_BREAST_FEEDING = "exclusiveBreastFeeding";

    //Patient Status
    public static final String ON_TREATMENT = "OnTreatment";
    public static final String ON_TREATMENT_DISPLAY = "On Treatment";
    public static final String RETEST = "ReTest";
    public static final String RETEST_HTS = "Retest (HTS)";
    public static final String RECOVERED = "Recovered";
    public static final String DIED = "Died";
    public static final String REFERRED = "Referred";
    public static final String HTS = "HTS";
    public static final String PREGNANCY = "Pregnant";
    public static final String POSTPARTUM = "Postpartum";
    public static final String POSTPARTUM_DISPLAYNAME = "Post Partum";
    public static final String POSTNATAL = "Postnatal";
    public static final String POST_NATAL = "Post Natal";
    public static final String NEONATE = "Neonate";
    public static final String LACTATING = "Lactating";

    public static final String SHOW_ON_TREATMENT = "showOnTreatment";
    public static final String SHOW_REFERRED = "showReferred";
    public static final String SHOW_DIED = "showDied";
    public static final String SHOW_RECOVERED = "showRecovered";
    public static final String SHOW_PREGNANCY = "showPregnancy";
    public static final String SHOW_RETEST = "showRetest";

    public static final List<String> PREGNANCY_STATUS = List.of(Constants.PREGNANCY, Constants.POSTPARTUM,
            Constants.LACTATING, Constants.POSTPARTUM_DISPLAYNAME);
    public static final List<String> PATIENT_STATUS_LIST = List.of(Constants.ON_TREATMENT, Constants.RECOVERED,
            Constants.REFERRED, Constants.ON_TREATMENT_DISPLAY);
    public static final Map<String, String> PATIENT_STATUS_DISPLAY_NAMES = Map.of(Constants.ON_TREATMENT.toLowerCase(),
            Constants.ON_TREATMENT_DISPLAY, Constants.RECOVERED.toLowerCase(), Constants.RECOVERED,
            Constants.REFERRED.toLowerCase(), Constants.REFERRED, Constants.PREGNANCY.toLowerCase(),
            Constants.PREGNANCY, Constants.POSTPARTUM.toLowerCase(), Constants.POSTPARTUM_DISPLAYNAME,
            Constants.LACTATING.toLowerCase(), Constants.LACTATING,Constants.RETEST.toLowerCase(), Constants.RETEST_HTS);

    public static final String DATE = "date";
    public static final String ACTIVE = "active";
    public static final String PRELIMINARY = "preliminary";
    public static final String FINAl = "final";
    public static final String AMENDED = "amended";
    public static final String DRAFT = "draft";
    public static final String META = "meta";
    public static final String POST = "POST";
    public static final List<String> SKIP_STATUS = List.of(Constants.PREGNANCY, Constants.POSTPARTUM,
            Constants.LACTATING, Constants.POSTNATAL, Constants.RECOVERED);
    public static final String PHONE_FHIR = "PHONE";
    public static final String FHIR_CODE_SYSTEM_V3_ROLE_CODE = "http://terminology.hl7.org/CodeSystem/v3-RoleCode";


    public static final String SUMMARY = "summary";
    public static final String ATTRIBUTED_TO = "attributed-to";
    public static final String CLIENT = "client";
    public static final String JOB_CLIENT = "job";
    public static final String RESPONSE = "response";
    public static final String URGENT = "urgent";
    public static final String ROUTINE = "routine";
    public static final String ON_HOLD = "on-hold";
    public static final String CHILDHOOD = "Childhood";
    public static final String STATUS = "status";
    public static final String ASSESSMENT_TYPE = "assessmentType";
    public static final String ASSESSMENT_LOCATION_TYPE = "assessmentLocationType";
    public static final String ASSESSMENT_CATEGORY = "assessmentCategory";
    public static final String IS_EDITABLE = "is_editable";
    public static final String QUESTION_MARK = "?";
    public static final String AND = "&";
    public static final String LOCATION = "location";
    public static final String AUTHORIZATION = "Authorization";

    /**
     * Upazila (chiefdom) id a TeleCounsellor request is scoped to, set by spice-service from the
     * request payload. Resolved by {@code TelecounselorUpazilaScopeFilter} to the Upazila's district
     * FHIR partition, so the request does not search {@code _ALL}.
     */
    public static final String HEADER_UPAZILA_ID = "X-Upazila-Id";
    public static final String TODAY = "today";
    public static final String YESTERDAY = "yesterday";
    public static final String THIS_WEEK = "week";
    public static final String THIS_MONTH = "month";
    public static final String TOMORROW = "tomorrow";
    public static final String FHIR_SEARCH_DATE_FORMAT = "yyyy-MM-dd";
    public static final int ONE = 1;
    public static final int NEGATIVE_ONE = -1;
    public static final int FIVE = 5;
    /**
     * Complete calendar days after screening/assessment before a patient appears in the SCREENED follow-up list.
     * Eligible when {@code daysSincePast(screeningDateTime) > SCREENED_FOLLOWUP_GRACE_PERIOD_DAYS} (day 6 onward).
     */
    public static final int SCREENED_FOLLOWUP_GRACE_PERIOD_DAYS = FIVE;
    /**
     * FHIR RelatedPerson page size used when backfilling follow-up lists after in-memory eligibility
     * filters (SCREENED grace period, REFERRED active referral, tele-support overdue windows).
     */
    public static final int FOLLOW_UP_BACKFILL_PAGE_SIZE = 200;
    /**
     * Safety cap on RelatedPerson pages scanned while collecting eligible follow-ups
     * ({@code FOLLOW_UP_BACKFILL_PAGE_SIZE} × this value). This is a runaway-loop backstop, not an
     * expected ceiling — hitting it is logged as an error because it means eligible follow-ups exist
     * beyond the scanned window and are missing from the response. Unions large enough to hit this
     * routinely should move to FHIR-side eligibility filtering instead of raising it further.
     */
    public static final int FOLLOW_UP_BACKFILL_MAX_PAGES = 500;
    /**
     * Wall-clock safety cap (in addition to {@code FOLLOW_UP_BACKFILL_MAX_PAGES}) on time spent
     * scanning RelatedPerson pages for follow-up eligibility. A sparse-match search across many pages
     * can otherwise run long enough to outlive the caller's auth token, turning a slow request into a
     * downstream 401 partway through instead of a bounded, gracefully incomplete response.
     */
    public static final long FOLLOW_UP_BACKFILL_MAX_DURATION_MS = 120_000L;
    /** Minimum complete calendar days past {@code nextMedicalReviewDate} for OVERDUE (inclusive). */
    /**
     * Minimum complete calendar days past {@code lastReviewDate} for OVERDUE (inclusive). Also the
     * minimum days past {@code nextMedicalReviewDate} before a member counts as having missed the
     * visit at all, which gates entry into OVERDUE / MISSED_VISIT / LTF alike.
     */
    /**
     * Minimum complete calendar days past {@code lastReviewDate} for OVERDUE (inclusive). Also the
     * minimum days past {@code nextMedicalReviewDate} before a member counts as having missed the
     * visit at all, which gates entry into OVERDUE / MISSED_VISIT / LTF alike.
     */
    public static final int TELE_SUPPORT_OVERDUE_MIN_DAYS = 1;
    /** Maximum complete calendar days past {@code lastReviewDate} for OVERDUE (inclusive). */
    public static final int TELE_SUPPORT_OVERDUE_MAX_DAYS = 89;
    /** Minimum complete calendar days past {@code lastReviewDate} for MISSED_VISIT (inclusive). */
    public static final int TELE_SUPPORT_MISSED_VISIT_MIN_DAYS = 90;
    /** Maximum complete calendar days past {@code lastReviewDate} for MISSED_VISIT (inclusive). */
    public static final int TELE_SUPPORT_MISSED_VISIT_MAX_DAYS = 365;
    public static final String OVERDUE = "OVERDUE";
    public static final String MISSED_VISIT = "MISSED_VISIT";
    public static final String LTF = "LTF";
    public static final String FOLLOWUP_DAILY = "daily";
    public static final String FOLLOWUP_WEEKLY = "weekly";
    public static final String FOLLOWUP_MONTHLY = "monthly";
    public static final String FOLLOWUP_CUSTOM = "custom";
    public static final int TEN = 10;
    public static final int NINE_NINE_NINE_NINE = 9999;
    public static final String NOT_APPLICABLE = "N/A";
    public static final String YES_CODE = "Y";
    public static final String NO_CODE = "N";
    public static final String YES = "YES";
    public static final String NO = "NO";
    public static final String NA = "NA";
    public static final String TEMPERATURE_UNIT = "°C";
    public static final String TEMPERATURE_SYSTEM = "http://unitsofmeasure.org";
    public static final String TEMPERATURE_CODE = "Cel";
    public static final String NOTES = "Notes";
    public static final String HAS_COUGH = "hasCough";
    public static final String COUGH_LASTED_THAN_2_WEEKS = "coughLastedThanTwoWeeks";
    public static final String WEIGHT_LOSS = "weightLoss";
    public static final String SLEEP_LOCATION = "sleepLocation";
    public static final String RELATION_TO_IC = "relationToIC";
    public static final String OTHER_RELATION_TO_IC = "otherRelationToIC";
    public static final String HAS_PREVIOUSLY_TREATED_TB = "hasPreviouslyTreatedTB";
    public static final String FHIR_HISTORY_ID_REGEX = "/_history";
    public static final String TB = "TB";
    public static final String CONTACT_TRACING = "CONTACT_TRACING";
    public static final String CBS = "CBS";
    public static final Map<String, List<FhirCodeDTO>> CODES = new HashMap<>();
    public static final String CLINIC = "Clinic";
    public static final String LOINC_URL = "http://loinc.org";
    public static final String EMPTY_SPACE = " ";
    public static final String EMPTY_STRING = "";
    public static final String UNDER_SCORE = "_";
    public static final String NUMBER_OF_LIVING_CHILDREN = "numberOfLivingChildren";
    public static final String META_CODE_DETAILS_REDIS_KEY = "metaCodeDetails";
    public static final String PATIENT_LIST = "patientList";
    public static final String TOTAL_COUNT = "totalCount";
    public static final String IDENTIFIER = "identifier";
    public static final String SYMPTOMS = "Symptoms";
    public static final String SYMPTOM = "symptom";
    public static final String COMPLETED_SMALLER_CASE = "completed";
    public static final String PERSONAL = "personal";
    public static final String MEDICAL_REVIEW = "medicalReview";
    public static final String PRESCRIBED_FACILITY_UPDATE = "Prescribed Facility Update";
    public static final String ASSESSMENT = "assessment";
    public static final String DISPENSE = "dispense";
    public static final String REGISTRATION = "registration";
    public static final String FAMILY_MEMBER = "family member";
    public static final String FRIEND = "friend";
    public static final String MALE = "male";
    public static final String FEMALE = "female";
    public static final String NON_BINARY = "non-binary";
    public static final String BREATHING = "BREATHING";
    public static final String NATIONAL_ID = "nationalId";
    public static final String PATIENT_UPDATION_TYPE = "FROM_UPDATE_PATIENT";
    public static final String PATIENT_CREATION_TYPE = "FROM_CREATE_PATIENT";
    public static final String MARITAL_STATUS = "maritalStatus";

    //VITAL OBSERVATION
    public static final String ANC_VISIT_NUMBER = "ancVisitNumber";
    public static final String TB_IMR_STATUS = "tbIMRStatus";
    public static final String TB_PRESUMPTIVE_NO = "tbPresumptiveNo";
    public static final String PNC_VISIT_NUMBER = "pncVisitNumber";
    public static final String CHILDHOOD_VISIT_NUMBER = "childhoodVisitNumber";
    public static final String NEONATE_DEATH_RECORDED_BY_PHU = "isNeonateDeathRecordedByPHU";
    public static final String COMPLIANCE = "compliance";
    public static final String HAS_SYMPTOMS = "hasSymptoms";
    public static final String NCD_SYMPTOMS_MEDICATION = "ncdSymptomsMedication";
    public static final String NCD_REFERRAL_FACILITY_TYPE = "ncdReferralFacilityType";
    public static final String DIAGNOSED_BP = "diagnosedBP";
    public static final String DIAGNOSED_BP_MEDICATION = "diagnosedBPMedication";
    public static final String DIAGNOSED_GLUCOSE = "diagnosedGlucose";
    public static final String DIAGNOSED_GLUCOSE_MEDICATION = "diagnosedGlucoseMedication";
    public static final String CVD_RISK_LEVEL = "cvdRiskLevel";
    public static final String CVD_RISK_SCORE = "cvdRiskScore";
    public static final String EYE_CARE_VITALS = "eyeCareVitals";
    public static final List<String> OBSERVATION_INTEGER_FIELDS = List.of(ANC_VISIT_NUMBER, PNC_VISIT_NUMBER,
            CHILDHOOD_VISIT_NUMBER, NO_OF_NEONATES, PREGNANCY_ANC_MEDICAL_REVIEW, PNC_MOTHER_MEDICAL_REVIEW,
            PNC_CHILD_MEDICAL_REVIEW, GESTATIONAL_AGE, ANC_REG_NUMBER, CVD_RISK_SCORE);
    public static final List<String> OBSERVATION_DATE_FIELDS = List.of(LAST_MENSTRUAL_PERIOD, ESTIMATED_DELIVERY_DATE
            , DATE_OF_DELIVERY, PNC_CREATED_DATE, EMTCT_ENROLL_DATE, HIV_CONFIRMED_DATE, AGE_OF_LAST_CHILD);
    public static final List<String> OBSERVATION_BOOLEAN_FIELDS = List.of(NEONATE_DEATH_RECORDED_BY_PHU,TB_IMR_STATUS,IS_HIV_TESTED_POSITIVE);
    public static final List<String> OBSERVATION_STRING_FIELDS = List.of(NEONATE_PATIENT_ID, NEONATE_OUTCOME,
            PATIENT_TYPE,TB_PRESUMPTIVE_NO, SP_CVD_RISK, WHO_CLINICAL_STAGE, CONFIRM_DIAGNOSIS, GESTATIONAL_IN_WEEKS,
            ART_CODE, HIV_FLOW_TYPE, HIV_POPULATION_TYPE, EMTCT_VISIT_STATUS, MATERNAL_OUTCOME, MARITAL_STATUS, PREGNANCY_BREAST_FEED_STATUS,
            GRAVIDA, PARITY, NUMBER_OF_LIVING_CHILDREN, PREVIOUS_PREGNANCY_COMPLICATIONS, PREGNANT_WOMAN_EXISTING_ILLNESS, PREGNANT_WOMAN_ON_TREATMENT,
            HIGH_RISK_PREGNANT_WOMAN, GAPS_IN_ANC, TYPE_OF_ABORTION, COMPLIANCE, CVD_RISK_LEVEL, HAS_SYMPTOMS,
            NCD_SYMPTOMS_MEDICATION, NCD_REFERRAL_FACILITY_TYPE, DIAGNOSED_BP, DIAGNOSED_BP_MEDICATION, DIAGNOSED_GLUCOSE,
            DIAGNOSED_GLUCOSE_MEDICATION);
    public static final List<String> OPPORTUNISTIC_INFECTION_LIST = List.of(TB_PREVENTIVE_TREATMENT, COTRIMOXAZOLE,
            TB_TREATMENT, CRYPTOCOCCAL_MENINGITIS);
    public static final List<String> ENTRY_POINT_LIST = List.of(HIV_ENTRY_POINT, EMTCT_HIV_ENTRY_POINT);

    public static final int MAX_LIMIT = 99999;
    public static final int MILLISECOND_TO_WEEKS=604800000;


    //Query Params
    public static final String OBSERVATION = "Observation";
    public static final String PERFORMER_PARAM = "performer=RelatedPerson/%s";
    public static final String DATE_PARAM_ASC = "_sort=-date";
    public static final String COUNT_PARAM = "_count=%s";
    public static final String OFFSET_PARAM = "_getpagesoffset=%s";
    public static final String CODE_PARAM = "code=%s";
    public static final String TOTAL_COUNT_PARAM = "_summary=count";
    public static final String IDENTIFIER_PARAM = "identifier=%s";
    public static final String ENCOUNTER_PARAM = "encounter=%s";
    public static final String COMPONENT_CODE_TEXT_PARAM = "component-code:text=%s";

    /**
     * Page size for flat FHIR searches whose full result set is assembled by
     * {@code RestApiUtil#getAllPages}, bounding how much any one response has to carry.
     * <p>
     * Sized from measurement, not intuition. Walking a 1024-record result set on the local stack cost
     * roughly a constant 1.0-1.2 s <em>per request</em> whatever the page size — the cost sits in query
     * setup and {@code _include} resolution, not in the number of rows returned — so total latency
     * tracks the page <em>count</em>:
     * <pre>
     *   _count=25  -> 41 requests, 41.6 s      _count=250 -> 5 requests, 6.0 s
     *   _count=100 -> 11 requests, 11.9 s      _count=500 -> 3 requests, 3.6 s
     * </pre>
     * Small pages therefore buy a tighter bound at a steep and roughly linear latency cost. 500 keeps
     * the walk to a few seconds on the worst patient in the data set while still capping a response at
     * a small fraction of an unbounded fetch. Re-measure before changing it.
     */
    public static final int FHIR_SEARCH_PAGE_SIZE = 500;
    /**
     * Page size for searches carrying {@code _include}/{@code _revinclude}. Lower than
     * {@link #FHIR_SEARCH_PAGE_SIZE} because {@code _count} bounds only the <em>matched</em> resources:
     * a page of N encounters also carries every observation revincluded against them, so what goes on
     * the wire is N x the per-encounter fan-out rather than N. Kept well above the round-trip cliff
     * documented above — a fan-out query paged at 25 tripled the endpoint's response time.
     */
    public static final int FHIR_INCLUDE_SEARCH_PAGE_SIZE = 250;
    /**
     * Safety cap on the number of pages walked by one {@code getAllPages} call. A runaway-loop
     * backstop, not an expected ceiling — reaching it means the server never reported exhaustion, so it
     * is logged and the partial result returned rather than holding the request thread indefinitely.
     */
    public static final int FHIR_MAX_SEARCH_PAGES = 200;

    /** Newest-first ordering by resource id, shared by the searches that page with a bounded _count. */
    public static final String SORT_BY_ID_DESC = "&_sort=-_id";

    public static final String PATIENT_LIST_PARAMS = "Patient?_count=%s&_getpagesoffset=%s&active=true&_sort=-_lastUpdated";
    /**
     * Base for the Patient total-count search used by {@code /patient/list}. Callers append
     * {@link #TOTAL_COUNT_PARAM} so FHIR returns {@code Bundle.total} with no entries, instead of
     * walking {@link #FHIR_SEARCH_PAGE_SIZE} pages of Patient resources just to count them.
     */
    public static final String PATIENT_TOTAL_PARAMS = "Patient?active=true";
    /** Base for the RelatedPerson total-count search; callers append {@link #TOTAL_COUNT_PARAM}. */
    public static final String RELATED_PERSON_TOTAL_PARAMS = "RelatedPerson?active=true";
    public static final String HAS_ACTIVE_MEDICATION_REQUEST = "&_has:MedicationRequest:requester:status=active";
    public static final String ENCOUNTER_TYPE_COUNT = "Encounter?identifier=%s|%s&participant=%s&date=ge%s&date=le%s&_summary=count";
    // Excludes each patient's first-ever NCD medical review (ncd-is-initial-review=false) so the
    // dashboard's medicalReview count reflects follow-up reviews only.
    public static final String NCD_MEDICAL_REVIEW_COUNT = "Encounter?identifier=%s|%s&identifier=%s|false&participant=%s&date=ge%s&date=le%s&_summary=count";
    public static final String PATIENT_IDENTIFIER = "&identifier=%s";
    public static final String PATIENT_STATUS_FILTER_PARAM = "&status=%s";
    public static final String PATIENT_ACTIVE_STATUS = "&active=true";
    public static final String PATIENT_REFERENCE_FILTER_PARAM = "&_id:not=%s";
    public static final String PATIENT_NAME_SEARCH_PARAM = "&subject.name=%s";
    public static final String PATIENT_PHONE_SEARCH_PARAM = "&phone-search:contains=%s";
    public static final String PATIENT_IDENTIFIER_SEARCH_PARAM = "&subject.patient-id-search=%s";
    public static final String PATIENT_VISIT_DATE_FILTER = "&occurrence=ge%s&occurrence=le%s";
    public static final Map<String, String> PATIENT_STATUS_FHIR_FILTER_MAPPING = Map.of(Constants.REFERRED, Constants.ACTIVE,
            Constants.ON_TREATMENT, Constants.ON_HOLD);
    public static final String PATIENT_VISIT_DATE_FILTER_PARAM = "&_has:ServiceRequest:subject:occurrence=%s";
    public static final String RELATED_PERSON_LIST_PARAMS = "RelatedPerson?_count=%s&_getpagesoffset=%s&active=true&_sort=-_lastUpdated";
    public static final String PAGINATE_PARAMS = "_count=%s&_getpagesoffset=%s";
    public static final String LAST_UPDATED_DESC_SORT = "&_sort=-_lastUpdated";
    public static final String FILTER_PARAM = "_filter=";
    public static final String IDENTIFIER_EQ_FILTER = "identifier eq %s|%s";
    public static final String IDENTIFIER_NE_FILTER = "identifier ne %s|%s";
    public static final String OR = "or";
    public static final String AND_STRING = "and";
    public static final String ORGANIZATION_FILTER = "organization eq %s";
    /**
     * Village-scoped pregnancy-vital Observation search used to discover household members.
     * {@code performer.identifier} is a chained search; callers MUST chunk village tokens
     * (wide OR lists are the fetch-synced-data timeout hotspot) and page via {@code _getpagesoffset}
     * / next-link rather than relying on {@code _sort=-performer}, which is expensive on chained
     * searches.
     * <p>
     * Do <b>not</b> add {@code _sort=_id} / {@code _sort=-_pid} here. Local EXPLAIN (ANALYZE) on
     * {@code sl_fhir} showed ORDER BY {@code RES_ID} makes Postgres start from
     * {@code idx_res_resid_updated} and nested-loop into the performer chain — abort-early cost
     * and 15+ minute timeouts.
     * <p>
     * First-sync callers ({@code lastSyncTime == null}) also omit {@code _lastUpdated} here: the
     * chained join is already expensive on an unbounded scan, and a {@code RES_UPDATED} filter
     * keeps the same bad shape (UHIS-2361). Without sort/lastUpdated, LIMIT 100 finishes in ~30s.
     * Incremental callers ({@code lastSyncTime != null}) DO append a single
     * {@link #PREGNANCY_MEMBER_DISCOVERY_SYNC_WINDOW_PARAM} lower bound (UHIS-2736) - omitting it
     * entirely made every incremental sync re-scan the full history, a 65x prod regression. That
     * predicate is safe here specifically because the incremental candidate set is small, unlike
     * the first-sync case this warning is about.
     * </p>
     * <p>
     * Unique member ids are sliced in memory ({@code skip}/{@code limit}); page order is
     * undefined without a sort, but the full unique member set for a completed scan does not
     * change.
     * </p>
     */
    public static final String HOUSEHOLD_MEMBER_WITH_PATIENT_VITALS_LIST_PARAMS = "Observation?performer.identifier=%s&" +
            "identifier=%s&status=%s&_getpagesoffset=%s&_count=%s&_elements=performer";
    public static final String RELATED_PERSON_QUERY = "RelatedPerson?identifier=%s&identifier=%s&active=true&_sort=-_lastUpdated&_count=1&_include=RelatedPerson:patient";
    public static final String MENTAL_HEALTH_OBSERVATION_QUERY = "Observation?identifier=%s&performer=%s&_sort=-_lastUpdated&_count=1&_include=Observation:has-member";
    public static final String GET_RED_RISK_DETAILS = "Observation?identifier=%s&performer=RelatedPerson/%s&_sort=-_lastUpdated";
    public static final String PRESCRIPTION_DISPENSE_ENCOUNTER_LIST_QUERY = "Encounter?_id=%s&subject=Patient/%s&identifier=%s&_sort=-_lastUpdated";
    public static final String INVESTIGATION_ENCOUNTER_LIST_QUERY = "Encounter?_id=%s&subject=Patient/%s&identifier=%s&_sort=-_lastUpdated";
    public static final String PRESCRIPTION_DISPENSE_HISTORY = "MedicationDispense?context=%s&_sort=-_id";
    public static final String PRESCRIPTION_PRESCRIBED_HISTORY = "MedicationRequest?encounter=%s&_sort=-_id";
    public static final String INVESTIGATION_BY_ENCOUNTER = "DiagnosticReport?encounter=%s&_sort=-issued&_include" +
            "=DiagnosticReport:performer";
    public static final String STATUS_NOT_CANCELLED = "&status:not=cancelled";
    public static final String GET_LATEST_MEDICATION_REQUEST_PERFORMER_BY_PATIENT = "MedicationRequest?subject=%s&_sort=-authoredon&_count=1&_include=MedicationRequest:intended-performer";
    public static final String SEARCH_RELATED_PERSON_DETAILS_USING_ENCOUNTER = "Encounter?participant=Participant/%s&_sort=-_lastUpdated&_count=1&_include=Encounter:subject&_include=Encounter:participant&_include=Encounter:location&_revinclude=Observation:encounter&_revinclude=QuestionnaireResponse:encounter";
    public static final String SEARCH_RELATED_PERSON_DETAILS = "RelatedPerson?identifier=%s&_sort=-_lastUpdated&_getpagesoffset=%s&_count=%s&_revinclude=Observation:performer&_count=1&_revinclude=QuestionnaireResponse:source&_revinclude=Patient:link";
    public static final String SUBJECT_IDENTIFIER_NOT_PARAM = "&subject.identifier:not=%s|%s";
    public static final String PATIENT_LIST_PARAMS_TOTAL_COUNT = "Patient?identifier=%s|%s&_count=%s&_has:ServiceRequest:subject:intent=order";

    public static final String SEARCH_VITAL_SIGNS_BY_RELATED_PERSON = "Observation?identifier=%s|%s&performer=RelatedPerson/%s&_sort=-_lastUpdated&_count=1&_include=Observation:derived-from&_include=Observation:subject";
    public static final String SEARCH_VITAL_SIGNS_BY_RELATED_PERSONS = "Observation?identifier=%s|%s&performer=RelatedPerson/%s&_sort=-_lastUpdated&_include=Observation:derived-from";
    public static final String SEARCH_VITAL_SIGNS = "Observation?_id=%s&_include=Observation:derived-from&_include=Observation:subject";
    public static final String SEARCH_RELATED_PERSON_VITAL_SIGNS = "Observation?identifier=%s|%s&performer=RelatedPerson/%s&_sort=-_lastUpdated";
    public static final String SEARCH_RELATED_PERSON = "RelatedPerson?active=true&_id=%s&_sort=-_lastUpdated&_count=1&_revinclude=Patient:link";
    public static final String SEARCH_RELATED_PERSON_BATCH = "RelatedPerson?active=true&_id=%s&_count=%s&_revinclude=Patient:link";
    public static final String SEARCH_RELATED_PERSONS = "RelatedPerson?identifier=%s&_sort=-_lastUpdated&_count=%s&_getpagesoffset=%s";
    public static final String SEARCH_RELATED_PERSON_DETAILS_NAME = "RelatedPerson?name:contains=%s&_sort=-_lastUpdated&_count=%s&_getpagesoffset=%s";
    public static final String SEARCH_RELATED_PERSON_DETAILS_NO = "RelatedPerson?phone-search=%s&_sort=-_lastUpdated&&_count=%s&_getpagesoffset=%s";
    public static final String PATIENT_PARAMS_NAME = "&name:contains=%s";
    public static final String PATIENT_PARAMS_TELECOM = "&phone-search:contains=%s";
    public static final String PATIENT_PARAMS_PATIENT_ID = "&patient-id-search=%s";
    public static final String PATIENT_PARAMS_NATIONAL_ID = "&national-id-search:contains=%s";
    public static final String GET_GROUP_BY_MEMBER_ID_PARAM = "Group?characteristic:text=%s";
    public static final String HOUSEHOLD_LIST_PARAMS = "Group?identifier=%s&_getpagesoffset=%s&_count=%s&_sort=-_lastUpdated";
    /**
     * V2 variant of {@link #HOUSEHOLD_LIST_PARAMS}: no {@code _getpagesoffset} on
     * purpose, so {@link com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil#getAllPagesForCurrentUser}
     * walks every page itself instead of short-circuiting to a single fetch (see its
     * {@code fetchAllPages} javadoc). {@code _id} is a secondary sort key for the same reason as
     * {@link #GET_MEMBERS_BY_NATIONAL_IDS} — without a unique tiebreaker, groups tied on the same
     * {@code _lastUpdated} millisecond can silently drop between pages. Deliberately kept separate
     * from {@link #HOUSEHOLD_LIST_PARAMS} so the /fetch-synced-data aggregate endpoint is unaffected.
     */
    public static final String HOUSEHOLD_LIST_V2_PARAMS = "Group?identifier=%s&_count=%s&_sort=-_lastUpdated,_id";
    public static final String PATIENT_BASIC_DETAILS_PARAMS = "Observation?identifier=%s|%s&code:text=%s&performer=%s" +
            "&status=preliminary";
    public static final String PATIENT_BASIC_DETAILS_FINAL_PARAMS = "Observation?identifier=%s|%s&code:text=%s&performer=%s" +
            "&status=final";
    public static final String PATIENT_BASIC_DETAILS_EPISODE_PARAM = "&identifier=%s|%s";
    public static final String PATIENT_BASIC_DETAILS_PARAMS_USE_PATIENT = "Observation?identifier=%s|%s&code:text=%s&subject=%s" +
            "&status=preliminary";
    public static final String PATIENT_BMI_HISTORY = "Observation?identifier=%s|%s&performer=%s&status=preliminary&_count=10&_sort=-_lastUpdated";
    public static final String UPDATE_ENCOUNTER_PARAMS = "Encounter?identifier=%s|%s&status=in-progress&subject=%s";
    public static final String SERVICE_REQUEST_QUERY = "ServiceRequest?_count=" + FHIR_SEARCH_PAGE_SIZE + "&_sort=-_id&subject=%s";
    public static final String SERVICE_REQUEST_PERFORMER_QUERY = "ServiceRequest?_count=" + FHIR_SEARCH_PAGE_SIZE + "&_sort=-_id&performer=%s";
    public static final String SERVICE_REQUEST_QUERY_PERFORMER = "ServiceRequest?_sort=-_id&performer=%s&priority=urgent";
    public static final String SERVICE_REQUEST_STATUS_NOT_COMPLETE_QUERY = "&status=on-hold,active";
    public static final String SERVICE_REQUEST_STATUS_ENCOUNTER_TYPE_QUERY = "&identifier=%s|%s";
    public static final String IDENTIFIER_QUERY = "&identifier=%s";
    public static final String SERVICE_REQUEST_STATUS_REQUISITION_QUERY = "&requisition=%s|%s";
    /**
     * Optimized SCREENED/REFERRED primary search: ServiceRequest first, RelatedPerson via chained
     * performer filters and {@code _include}. Geography / registration filters apply to the
     * RelatedPerson performer, not to ServiceRequest identifiers.
     */
    public static final String FOLLOW_UP_SERVICE_REQUEST_FIRST_PARAMS =
            "ServiceRequest?_count=%s&_sort=-_lastUpdated&performer:RelatedPerson.active=true"
                    + "&_include=ServiceRequest:performer";
    public static final String PERFORMER_RELATED_PERSON_IDENTIFIER =
            "&performer:RelatedPerson.identifier=%s";
    public static final String PERFORMER_RELATED_PERSON_IDENTIFIER_NOT =
            "&performer:RelatedPerson.identifier:not=%s|%s";
    /**
     * Optimized OVERDUE/MISSED_VISIT/LTF primary search: Appointment first, RelatedPerson via
     * chained actor filters and {@code _include}. Filters to medical-review appointments only
     * (the type the legacy path consumes for {@code nextMedicalReviewDate}).
     */
    public static final String FOLLOW_UP_APPOINTMENT_FIRST_PARAMS =
            "Appointment?_count=%s&_sort=-_lastUpdated&identifier=%s|%s"
                    + "&actor:RelatedPerson.active=true&_include=Appointment:actor";
    public static final String ACTOR_RELATED_PERSON_IDENTIFIER =
            "&actor:RelatedPerson.identifier=%s";
    /**
     * {@code Appointment.start} bound appended to the Appointment-first search: {@code %s} is the
     * prefix ({@code lt}, {@code ge}, {@code le}) and {@code %s} a UTC ISO-8601 instant ({@code ...Z}).
     */
    public static final String FOLLOW_UP_APPOINTMENT_DATE_PARAM = "&date=%s%s";
    public static final String FHIR_DATE_PREFIX_LT = "lt";
    public static final String FHIR_DATE_PREFIX_GE = "ge";
    public static final String FHIR_DATE_PREFIX_LE = "le";
    /**
     * Days added on each side of the dateRange / customDate window in the Appointment {@code date}
     * filter, so timezone rounding never drops a row the Java window check would keep.
     */
    public static final int FOLLOW_UP_APPOINTMENT_DATE_WINDOW_MARGIN_DAYS = 1;
    /**
     * Member Transfer source-member search: active RelatedPerson filtered by union, sub-village (village) and
     * creator role. Each {@code identifier} param is ANDed by FHIR. Walked page by page via getAllPages.
     */
    public static final String MEMBER_TRANSFER_SEARCH_PARAMS =
            "RelatedPerson?active=true&identifier=%s&identifier=%s&identifier=%s&_count=200&_sort=-_lastUpdated";
    /**
     * Paged variant of {@link #MEMBER_TRANSFER_SEARCH_PARAMS}: {@code %s} = union, village and creator-role
     * identifiers, then offset and page size. Optional gender / birthdate filters are appended by the caller.
     */
    public static final String MEMBER_TRANSFER_SEARCH_PAGE_PARAMS =
            "RelatedPerson?active=true&identifier=%s&identifier=%s&identifier=%s&_total=accurate"
                    + "&_getpagesoffset=%s&_count=%s&_sort=-_lastUpdated,_id";
    public static final String MEMBER_TRANSFER_GENDER_PARAM = "&gender=%s";
    public static final String MEMBER_TRANSFER_NAME_PARAM = "&name:contains=%s";
    public static final String MEMBER_TRANSFER_TELECOM_PARAM = "&telecom=%s";
    public static final String MEMBER_TRANSFER_IDENTIFIER_PARAM = "&identifier=%s";
    public static final String MEMBER_TRANSFER_BIRTHDATE_PARAM = "&birthdate=%s%s";
    /** Household heads for a set of household ids ({@code %s} = comma separated {@code household-id|X}). */
    public static final String MEMBER_TRANSFER_HOUSEHOLD_HEAD_PARAMS =
            "RelatedPerson?active=true&identifier=%s&_count=200";
    public static final String HOUSEHOLD_MEMBER_LIST_PARAMS = "RelatedPerson?identifier=%s&_getpagesoffset=%s&_count=%s&_sort=-_lastUpdated";
    /**
     * V2 variant of {@link #HOUSEHOLD_MEMBER_LIST_PARAMS}, same reasoning as
     * {@link #HOUSEHOLD_LIST_V2_PARAMS}: no {@code _getpagesoffset} so
     * {@link com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil#getAllPagesForCurrentUser}
     * walks every page itself, and {@code _id} is a secondary sort key for the same reason as
     * {@link #GET_MEMBERS_BY_NATIONAL_IDS} — without a unique tiebreaker, members tied on the same
     * {@code _lastUpdated} millisecond can silently drop between pages. Deliberately kept separate
     * from {@link #HOUSEHOLD_MEMBER_LIST_PARAMS} so /fetch-synced-data is unaffected.
     */
    public static final String HOUSEHOLD_MEMBER_LIST_V2_PARAMS = "RelatedPerson?identifier=%s&_count=%s&_sort=-_lastUpdated,_id";
    public static final String GET_HOUSEHOLD_MEMBER_PARAMS = "RelatedPerson?identifier=%s|%s&_sort=-_id";
    public static final String GET_HOUSEHOLD_PARAMS = "Group?_id=%s&_count=%s";
    public static final String GET_ENCOUNTER_ID = "Encounter?_id=%s";
    public static final String GET_MEMBER_ID = "RelatedPerson?_id=%s";
    public static final String GET_PATIENT_COVERAGE = "Coverage?beneficiary=Patient/%s";
    public static final String GET_PATIENT_APPOINTMENT = "Appointment?actor=RelatedPerson/%s&identifier=%s|%s&_sort=-_lastUpdated";
    public static final String GET_MEDICAL_REVIEW_APPOINTMENTS_BY_ACTORS = "Appointment?actor=%s&identifier=%s|%s&_sort=-_lastUpdated";
    public static final String GET_APPOINTMENTS_BY_ACTORS = "Appointment?actor=%s&_sort=-_lastUpdated&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    public static final String GET_LATEST_OBSERVATION = "Observation?code:text=%s&performer=%s&_sort=-date&_count=1";
    public static final String GET_LATEST_ENCOUNTER = "Encounter?_sort=-_lastUpdated&identifier=%s|%s&subject=%s&_count=1";
    public static final String GET_LATEST_MEDICAL_REVIEW_VISIT = "Encounter?participant=RelatedPerson/%s&identifier=%s|%s&_sort=-date&_count=1";
    /**
     * Batch fetch Encounters by type ({@code assessment} / {@code ncdmedicalreview}) for RelatedPerson
     * participants (latest first). Used for follow-up riskStatus/cvdRisk and patientType enrichment.
     */
    public static final String GET_ENCOUNTERS_BY_TYPE_AND_PARTICIPANTS =
            "Encounter?participant=%s&identifier=%s|%s&_sort=-date&_count=%s";
    /** Batch fetch ncdmedicalreview Encounters for follow-up patientType enrichment (latest first). */
    public static final String GET_NCD_MEDICAL_REVIEW_ENCOUNTERS_BY_PARTICIPANTS =
            GET_ENCOUNTERS_BY_TYPE_AND_PARTICIPANTS;
    public static final String GET_NCD_MEDICAL_REVIEW_ENCOUNTER_COUNT_FOR_PATIENT =
            "Encounter?participant=RelatedPerson/%s&identifier=%s|%s&_summary=count";
    public static final String GET_LATEST_ANC_MEDICAL_REVIEW_DETAILS = "Encounter?identifier=%s|%s&identifier=%s|%s" +
            "&subject=Patient/%s&_sort=-date&_count=1&_revinclude=Observation:encounter";
    public static final String GET_MEDICAL_DISPENSE_ENCOUNTER_BY_PATIENT = "MedicationDispense?subject=%s" +
            "&_sort=-whenhandedover&_include=MedicationDispense:context&_count=1";
    public static final String GET_PATIENT_BY_ID = "Patient?identifier=%s|%s";
    public static final String GET_PATIENTS_BY_IDENTIFIERS = "Patient?_count=" + FHIR_SEARCH_PAGE_SIZE + PATIENT_IDENTIFIER;
    public static final String GET_PATIENT_BY_IDENTIFIER_COUNT_ONE = "Patient?identifier=%s|%s&_count=1";
    /**
     * {@code :exact} is required for performance (UHIS-3516), not just semantics: a plain string search is a
     * {@code LIKE 'value%'} prefix match, and HAPI's prefix hash covers only the first character - every phone
     * starts with "0", and the non-C DB collation can't range-scan the LIKE - so it reads every phone row in
     * every partition (this query runs on {@code _ALL}) and hits the statement timeout under load.
     * {@code :exact} is an equality lookup on the {@code hash_exact} index instead.
     */
    public static final String GET_RELATED_PERSON_BY_PHONE_COUNT = "RelatedPerson?phone-search:exact=%s&active=true&_count=50";
    public static final String GET_RELATED_PERSON_BY_IDENTIFIER_COUNT = "RelatedPerson?identifier=%s|%s&active=true&_count=50";
    /**
     * {@code _id} is appended as a secondary sort key purely to make {@code _getpagesoffset} paging
     * (see {@code RestApiUtil#getAllPages}) deterministic: many RelatedPersons share the exact same
     * {@code _lastUpdated} (bulk-registration batches commonly tie 10+ resources to the millisecond),
     * and without a unique tiebreaker, re-running the search at a later offset can order a tied group
     * differently than the earlier page did, silently dropping a resource between two pages with no
     * error. Do not remove the {@code _id} sort key without also making paging use a stable cursor.
     */
    public static final String GET_MEMBERS_BY_NATIONAL_IDS =
            "RelatedPerson?identifier=%s&active=true&_sort=-_lastUpdated,_id&_count=%s&_revinclude=Patient:link";
    public static final int NATIONAL_ID_LOOKUP_BATCH_SIZE = 50;
    /**
     * Backstop on how many identifiers {@code getMemberFhirIdsByNationalIds} accepts in one list
     * (checked against {@code nationalIds} and {@code baseEntityIds} independently), so a single
     * request can't fan out into an unbounded number of {@link #NATIONAL_ID_LOOKUP_BATCH_SIZE}-sized
     * chunk searches.
     * <p>
     * <b>Known gap, set deliberately by product decision:</b> the Dev-environment bisection in the
     * performance investigation for this endpoint found that on real data volume, a *single*
     * {@code NATIONAL_ID_LOOKUP_BATCH_SIZE}-sized chunk (one FHIR search, before cross-chunk
     * parallelism even applies) already 504-timed out at ~31-32 identifiers. A cap of 500 does
     * <em>not</em> prevent that failure - any request roughly in the 32-500 range can still hit it on
     * Dev-like data volume, since that failure happens inside one chunk, not across many, and
     * cross-chunk parallelism (see {@code HouseholdServiceImpl#mergeMemberFhirIdsByIdentifierSystem})
     * cannot speed up a single chunk's own FHIR search time. 500 was chosen anyway to keep this
     * endpoint usable for large legitimate batches; it only guards against pathologically large
     * requests (e.g. tens of thousands of ids), not against the timeout risk documented above. Lower
     * this value (25 sits with real margin below the measured ~31-32 ID edge) if closing that gap
     * becomes the priority over batch-size convenience.
     * </p>
     */
    public static final int NATIONAL_ID_LOOKUP_MAX_REQUEST_SIZE = 500;

    // SPICE 1.0 -> UHIS link lookups used by admin-service's SPICE uploads (UHIS-3461).
    public static final String SPICE_LINK_BASE_PATH = "/spice-link";
    public static final String SPICE_LINK_PATIENTS_PATH = "/patients-by-base-entity-id";
    public static final String SPICE_LINK_ORGANIZATIONS_PATH = "/live-organizations";
    public static final String SPICE_LINK_MEMBERS_PATH = "/members-by-id";
    /**
     * Members carrying any of the given {@code base-entity-id}s, with the Patients that link them. {@code _id} sorts the
     * pages deterministically for {@code RestApiUtil#getAllPages} (see {@link #GET_MEMBERS_BY_NATIONAL_IDS}). No
     * {@code active} filter: the SPICE match must see every member that carries the id, so two of them is a multiple match.
     */
    public static final String SPICE_LINK_MEMBERS_BY_BASE_ENTITY_IDS =
            "RelatedPerson?identifier=%s&_sort=_id&_count=%s&_revinclude=Patient:link";
    /**
     * Members with the given logical ids, with the Patients that link them. No {@code active} filter: the caller is told that a
     * member is inactive, so it can say why the member was refused.
     */
    public static final String SPICE_LINK_MEMBERS_BY_IDS = "RelatedPerson?_id=%s&_sort=_id&_count=%s&_revinclude=Patient:link";
    /** Organizations with the given logical ids that the FHIR server still serves (a deleted one is not returned). */
    public static final String SPICE_LINK_LIVE_ORGANIZATIONS = "Organization?_id=%s&_elements=id&_sort=_id&_count=%s";
    /**
     * Identifiers per FHIR search. Below the ~31 ids at which one identifier search was measured to time out on Dev data
     * volume (see {@link #NATIONAL_ID_LOOKUP_MAX_REQUEST_SIZE}).
     */
    public static final int SPICE_LINK_LOOKUP_BATCH_SIZE = 25;
    public static final int SPICE_LINK_LOOKUP_PAGE_SIZE = 200;
    /**
     * Organization ids per {@link #SPICE_LINK_LIVE_ORGANIZATIONS} search. An {@code _id} list is resolved by primary key, not
     * the identifier-token search the {@link #SPICE_LINK_LOOKUP_BATCH_SIZE} limit was measured on, so it takes more; kept
     * below {@link #SPICE_LINK_LOOKUP_PAGE_SIZE} so one page holds the whole answer.
     */
    public static final int SPICE_LINK_ORGANIZATION_BATCH_SIZE = 100;
    /** Member ids per {@link #SPICE_LINK_MEMBERS_BY_IDS} search: an {@code _id} list, like the Organization one. */
    public static final int SPICE_LINK_MEMBER_BATCH_SIZE = 100;
    /** Most identifiers one lookup request may carry; admin-service sends a district in several requests. */
    public static final int SPICE_LINK_LOOKUP_MAX_REQUEST_SIZE = 1000;

    // UHIS -> SimpleApp synchronisation: the FHIR reads and Subscription writes of simple-app-service (UHIS-3461).
    public static final String SIMPLEAPP_SYNC_BASE_PATH = "/simpleapp-sync";
    public static final String SIMPLEAPP_SYNC_CHANGES_PATH = "/changes";
    public static final String SIMPLEAPP_SYNC_RESOURCE_PATH = "/resource";
    public static final String SIMPLEAPP_SYNC_PATIENT_RECORDS_PATH = "/patient-records";
    public static final String SIMPLEAPP_SYNC_REGISTERING_FACILITY_PATH = "/registering-facility";
    public static final String SIMPLEAPP_SYNC_MEMBER_BASE_ENTITY_IDS_PATH = "/member-base-entity-ids";
    public static final String SIMPLEAPP_SYNC_SUBSCRIPTION_PATH = "/subscription";
    /** HAPI's tenant name of the default partition (partition id 0). */
    public static final String SIMPLEAPP_SYNC_DEFAULT_TENANT = "DEFAULT";
    public static final int SIMPLEAPP_SYNC_DEFAULT_PARTITION_ID = 0;
    public static final int SIMPLEAPP_SYNC_PAGE_SIZE = 200;
    public static final int SIMPLEAPP_SYNC_MAX_LIMIT = 1000;
    /**
     * Largest {@code _count} of one change search: a call's limit plus the ids it skips at {@code since}, plus one, so a call
     * is answered by one search (offset paging re-runs the search for every page). Only id and meta are read.
     */
    public static final int SIMPLEAPP_SYNC_CHANGES_MAX_PAGE_SIZE = 2000;
    public static final int SIMPLEAPP_SYNC_PROVENANCE_PAGE_SIZE = 50;
    /**
     * Changes of one type in one partition, oldest first. {@code _id} breaks ties so offset paging is stable; the
     * {@code next} link is not followed because fhir-server rejects HAPI's {@code _getpages} cursor URL (see
     * {@code RestApiUtil#getAllPages}).
     */
    public static final String SIMPLEAPP_SYNC_CHANGES_SEARCH = "%s?_lastUpdated=ge%s%s&_sort=_lastUpdated,_id&_elements=%s&_count=%s";
    public static final String SIMPLEAPP_SYNC_BEFORE_PARAM = "&_lastUpdated=lt%s";
    /** The offset of one page of a change search (see {@code RestApiUtil#getAllPages} for why offsets, not next links). */
    public static final String SIMPLEAPP_SYNC_PAGE_OFFSET = "&_getpagesoffset=";
    public static final String SIMPLEAPP_SYNC_CODE_PARAM = "&code=%s";
    /** Elements a change or record search returns. */
    public static final String SIMPLEAPP_SYNC_ELEMENTS = "id,meta";
    /**
     * Elements when only Conditions that are a current, coded diagnosis count: code and statuses are read and checked here,
     * because fhir-server (HAPI 8.10 with database partition mode) builds invalid SQL for {@code code:missing=false}.
     */
    public static final String SIMPLEAPP_SYNC_CODED_ELEMENTS = "id,meta,code,clinicalStatus,verificationStatus";
    /** {@code Condition.clinicalStatus} codes of a current diagnosis (same set simple-integration-service accepts). */
    public static final java.util.Set<String> SIMPLEAPP_SYNC_CURRENT_CLINICAL_STATUSES = java.util.Set.of(
            Constants.CLINCAL_STATUS_CODE_ACTIVE, "recurrence", "relapse");
    public static final String SIMPLEAPP_SYNC_VERIFICATION_STATUS_SYSTEM = "http://terminology.hl7.org/CodeSystem/condition-ver-status";
    /** {@code Condition.verificationStatus} codes that mean the diagnosis does not hold. */
    public static final java.util.Set<String> SIMPLEAPP_SYNC_NEGATED_VERIFICATION_STATUSES = java.util.Set.of(
            "refuted", "entered-in-error");
    /**
     * {@code Condition.code.text} values that count as a code: UHIS writes a hypertension diagnosis with this text and no
     * coding. Same set as simple-integration-service's {@code CodedConditions}, which converts exactly these texts.
     */
    public static final java.util.Set<String> SIMPLEAPP_SYNC_TEXT_CODED_CONDITIONS = java.util.Set.of(
            Constants.HYPERTENSION_LOWERCASE, Constants.DIABETES_LOWERCASE);
    public static final String SIMPLEAPP_SYNC_BY_ID_SEARCH = "%s?_id=%s";
    public static final String SIMPLEAPP_SYNC_READ = "%s/%s";
    public static final String SIMPLEAPP_SYNC_FIRST_VERSION = "%s/%s/_history/1";
    public static final String SIMPLEAPP_SYNC_PATIENT_RECORDS_SEARCH = "%s?%s=Patient/%s&_elements=%s&_count=%s";
    public static final String SIMPLEAPP_SYNC_PROVENANCE_SEARCH = "Provenance?target=Patient/%s&_sort=_lastUpdated&_count=%s";
    public static final String SIMPLEAPP_SYNC_PATIENT_WITH_MEMBERS_SEARCH = "Patient?_id=%s&_include=Patient:link";
    public static final String SIMPLEAPP_SYNC_SUBSCRIPTION_RESOURCE = "Subscription/%s";
    public static final String SIMPLEAPP_SYNC_ORGANIZATION_PREFIX = "Organization/";
    public static final String SIMPLEAPP_SYNC_CONDITION = "Condition";
    /** The search parameter that links each patient record type to its Patient. */
    public static final java.util.Map<String, String> SIMPLEAPP_SYNC_PATIENT_PARAMS = java.util.Map.of(
            SIMPLEAPP_SYNC_CONDITION, "subject", Constants.FHIR_RESOURCE_MEDICATION_REQUEST, "subject", "Appointment", "actor");
    public static final String SIMPLEAPP_SYNC_FOUND = "FOUND";
    public static final String SIMPLEAPP_SYNC_NOT_FOUND = "NOT_FOUND";
    public static final String SIMPLEAPP_SYNC_DELETED = "DELETED";
    /** A FHIR resource type name, as accepted in a request (it becomes part of a URL). */
    public static final java.util.regex.Pattern SIMPLEAPP_SYNC_TYPE = java.util.regex.Pattern.compile("^[A-Z][A-Za-z]{1,63}$");
    /** A FHIR logical id. */
    public static final java.util.regex.Pattern SIMPLEAPP_SYNC_ID = java.util.regex.Pattern.compile("^[A-Za-z0-9\\-.]{1,64}$");
    /** A code filter, {@code system|code}. */
    public static final java.util.regex.Pattern SIMPLEAPP_SYNC_CODE = java.util.regex.Pattern.compile("^[^|,&\\s]+\\|[^|,&\\s]+$");
    // Who may call the SimpleApp APIs. common-service's AuthenticationFilter lets every mobile and web-bypass role through
    // regardless of api_role_permission, so these paths check the caller themselves.
    public static final String SIMPLEAPP_SYNC_PATHS = SIMPLEAPP_SYNC_BASE_PATH + "/**";
    public static final String SPICE_LINK_PATHS = SPICE_LINK_BASE_PATH + "/**";
    /** Only simple-integration-service's job user may call /simpleapp-sync. */
    public static final int SIMPLEAPP_SYNC_JOB_USER_ONLY = 20417;
    /** Only a SUPER_ADMIN (admin-service forwarding its operator's token) may call /spice-link. */
    public static final int SPICE_LINK_SUPER_ADMIN_ONLY = 20418;
    /** A Subscription other than simple-integration-service's own REST hook. */
    public static final int SIMPLEAPP_SYNC_SUBSCRIPTION_NOT_ALLOWED = 20419;
    /** A resource type the synchronisation does not read. */
    public static final int SIMPLEAPP_SYNC_TYPE_NOT_ALLOWED = 20420;
    /**
     * The types /resource and /changes may read: the synchronised ones, plus Encounter (an Observation's facility is its
     * Encounter's serviceProvider) and Medication (embedded in the MedicationRequest it is referenced by). Neither is sent on
     * its own. Add Organization only if it is made an outbox type (SIMPLEAPP_OUTBOX_ELIGIBLE_RESOURCE_TYPES).
     */
    public static final String SIMPLEAPP_SYNC_PROP_RESOURCE_TYPES =
            "${app.simpleapp-sync.resource-types:Patient,Observation,Condition,Appointment,MedicationRequest,Encounter,Medication}";
    /** The types a Subscription may watch (simple-integration-service's SIMPLEAPP_OUTBOX_ELIGIBLE_RESOURCE_TYPES). */
    public static final String SIMPLEAPP_SYNC_PROP_SUBSCRIPTION_TYPES =
            "${app.simpleapp-sync.subscription-resource-types:Patient,Observation,Condition,Appointment,MedicationRequest}";
    /** simple-integration-service's hook URL (its SIMPLEAPP_HOOK_BASE_URL); blank: no Subscription is written. */
    public static final String SIMPLEAPP_SYNC_PROP_HOOK_BASE_URL = "${app.simpleapp-sync.hook-base-url:}";
    /**
     * simple-integration-service's Subscription: id {@code simpleapp-<partition>-<type>}, criteria {@code <Type>?}, no payload
     * (fhir-server then sends an empty notification: no resource leaves it on the hook).
     */
    public static final String SIMPLEAPP_SYNC_SUBSCRIPTION_ID_PREFIX = "simpleapp-";
    public static final String SIMPLEAPP_SYNC_SUBSCRIPTION_CRITERIA_SUFFIX = "?";
    /** The only header a Subscription may carry: the hook token simple-integration-service checks. */
    public static final String SIMPLEAPP_SYNC_HOOK_TOKEN_HEADER = "X-SimpleApp-Hook-Token";
    public static final String GET_ACTIVE_STATUS_SERVICE_REQUEST = "ServiceRequest?performer=%s&status=%s&_count=0&identifier=%s|%s";
    public static final String GET_PATIENT_BY_PATIENT_REFERENCE = "Patient?_id=%s";
    public static final String GET_LATEST_EMTCT_ENCOUNTER = StringUtil.concatString("Encounter?identifier=",
            FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, VERTICAL_BAR, EMTCT_HIV_MEDICAL_SCREENING, COMMA,
            FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, VERTICAL_BAR, EMTCT_HIV_MEDICAL_REVIEW,
            "&participant=RelatedPerson/%s&_sort=-date&_revinclude=ServiceRequest:encounter&_revinclude=Observation" +
                    ":encounter" +
                    "&_count=1&date=ge%s");
    public static final String GET_PATIENT_BY_MEMBER_ID = "Patient?link=%s";
    public static final String INCLUDE_SUB_RESOURCES = "&_include=ServiceRequest:requester&_include=ServiceRequest:performer&_include=ServiceRequest:encounter&_include=ServiceRequest:subject&_revinclude=Provenance:target";
    public static final String ID_WHERE = "&_id=%s";
    public static final String IDNTIFIER_WHERE = "&identifier=%s|%s";
    public static final String PRIORITY_QUERY_PARAMS = "&priority=%s";
    public static final String IDENTIFIER_NOT = "&identifier:not=%s|%s";
    public static final String REV_INCLUDE_ENCOUNTER_OBSERVATION = "&_revinclude=Observation:encounter&_count=" + FHIR_INCLUDE_SEARCH_PAGE_SIZE + "" +
            "&_include=Encounter:diagnosis&_include=Encounter:subject";
    public static final String GET_LOCATION_PARAMS = "Location?_id=%s&_count=%s";
    public static final String HOUSEHOLD_MEMBER_LIST = "RelatedPerson?_id=%s&_count=%s";
    public static final String DEVICE_LIST = "Device?_id=%s&_count=%s";
    public static final String PRACTIIONER_PARAMS = "Practitioner?_id=%s";
    public static final String ORGANIZATION_PARAMS = "Organization?_id=%s&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    public static final String COVERAGE_BY_PATIENT_PARAMS = "Coverage?patient=%s";
    public static final String PATIENT_VITAL_OBSERVATION_LIST_PARAMS = "Observation?identifier=%s|%s&performer=%s" +
            "&status=preliminary&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    /**
     * Encounter search scoped to a set of RMNCH encounter-type identifier tokens (comma-OR'd
     * {@code system|value} pairs) and a comma-separated {@code participant=RelatedPerson/a,...} list.
     */
    public static final String RMNCH_ENCOUNTER_QUERY_BY_PARTICIPANTS = "Encounter?identifier=%s&participant=%s&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    /**
     * PatientVitalInformation observations scoped to specific encounters (so only RMNCH-encounter vitals
     * are returned, excluding NCD/registration vitals that share the same generic observation-type tag).
     * <p>
     * Deliberately omits {@code status=preliminary}: that token is non-selective (nearly every
     * observation in a district partition is preliminary), and ANDing it with the selective
     * {@code encounter} reference pushed Postgres into a plan that scanned the district-wide status
     * token index instead of driving off the encounter join - a single page took 80-136s on
     * {@code sl_fhir}, long enough to trip the FHIR server's connection-leak detector. The status is
     * filtered client-side instead (see
     * {@code PatientServiceImpl#fetchPatientVitalObservationsForEncounterChunk}); the sibling
     * identifier+encounter search {@link #OBSERVATION_BY_ENCOUNTER_AND_TYPE} runs fast with the same
     * shape, confirming the status token was the plan-killer.
     */
    public static final String PATIENT_VITAL_OBSERVATION_BY_ENCOUNTERS_PARAMS =
            "Observation?identifier=%s|%s&encounter=%s&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    public static final String ANC_ENCOUNTER_QUERY = "Encounter?identifier=%s|%s&participant=%s&_sort=-date&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    public static final String OBSERVATION_BY_ENCOUNTER_AND_TYPE = "Observation?identifier=%s|%s&encounter=%s&_count=%s";
    public static final String PREVIOUS_SERVICE_REQUEST = "ServiceRequest?identifier=%s|%s&priority=urgent" +
            "&requisition=%s|%s&performer=%s";
    public static final String GET_SERVICE_REQUEST_BY_PERFORMER = "ServiceRequest?performer=%s&status=%s&_sort=-_lastUpdated";
    public static final String LAST_SYNC_QUERY_PARAMS = "_lastUpdated=gt%s";
    public static final String CURRENT_SYNC_QUERY_PARAMS = "_lastUpdated=le%s";
    /**
     * Incremental-only lower bound for the pregnancy-vital member-discovery scan
     * ({@code HouseholdServiceImpl#collectMembersWithPatientVitalsForVillageChunk}, UHIS-2736).
     * Uses {@code ge} rather than the {@code gt} of {@link #LAST_SYNC_QUERY_PARAMS} so an
     * Observation updated at exactly {@code lastSyncTime} is not missed; re-fetching that boundary
     * item is harmless since member discovery only collects performer ids into a set.
     */
    public static final String PREGNANCY_MEMBER_DISCOVERY_SYNC_WINDOW_PARAM = "_lastUpdated=ge%s";
    public static final String GET_PRESCRIPTION_BY_PATIENT_AND_ENCOUNTER = "MedicationRequest?subject=%s&_sort" +
            "=authoredon";
    public static final String ACTIVE_PRESCRIPTION_LIST_PARAMS = "MedicationRequest?subject=%s&status=active,completed&_count=" + FHIR_SEARCH_PAGE_SIZE + SORT_BY_ID_DESC;
    public static final String ACTIVE_PRESCRIPTION_LIST_USING_RELATED_PERSON = "MedicationRequest?requester=%s&status=active,completed&_count=" + FHIR_SEARCH_PAGE_SIZE + SORT_BY_ID_DESC;
    public static final String PRESCRIPTION_LIST_PARAMS = "MedicationRequest?subject=%s&status=%s&_count=" + FHIR_SEARCH_PAGE_SIZE + SORT_BY_ID_DESC;
    public static final String INVESTIGATION_LIST_PARAMS = "DiagnosticReport?identifier=%s|&subject=%s&status=%s&_count=" + FHIR_SEARCH_PAGE_SIZE + SORT_BY_ID_DESC;
    public static final String PROJECTION_PARAMS = "_elements=%s";
    public static final String PRESCRIPTION_LIST_PARAMS_WITH_COUNT = "MedicationRequest?subject=%s&status=%s&_count" +
            "=%s&_sort=-authoredon";
    public static final String PRESCRIPTION_LIST_PARAMS_WITHOUT_STATUS = "MedicationRequest?subject=%s&_count=%s&_sort=-authoredon";
    public static final String GET_PRESCRIPTION_PARAMS = "MedicationRequest?_id=%s";
    public static final String CONDITION_QUERY_VERIFICATION_STATUS_WITH_IDENTIFIER = "Condition?subject=Patient/%s" +
            "&verification-status:code=confirmed&identifier=%s&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    public static final String CONDITION_QUERY_VERIFICATION_STATUS = "Condition?subject=Patient/%s" +
            "&verification-status:code=confirmed&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    public static final String PROVISIONAL_DIAGNOSIS_QUERY = "Condition?asserter=RelatedPerson/%s" +
            "&verification-status:text=provisional&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    public static final String DIAGNOSTIC_REPORT_QUERY = "DiagnosticReport?_id=%s";
    public static final String DIAGNOSTIC_REPORT_QUERY_WITH_ENCOUNTER = "DiagnosticReport?encounter=%s&status:not=cancelled";
    public static final String DIAGNOSTIC_REPORT_QUERY_WITH_STATUS = "DiagnosticReport?identifier=%s|&subject=Patient" +
            "/%s&status=%s&_count=" + FHIR_INCLUDE_SEARCH_PAGE_SIZE + "&_include=DiagnosticReport:results-interpreter&_include=DiagnosticReport" +
            ":performer&_include=DiagnosticReport:result&_sort=-issued";
    public static final String OBSERVATION_QUERY_WITH_ID = "Observation?_id=%s";
    public static final String KEY_ENCOUNTER_ID = "encounterId";
    public static final String KEY_CHILD_ENCOUNTER_ID = "childEncounterId";
    public static final String KEY_CHILD_PATIENT_REFERENCE = "childPatientReference";
    public static final String KEY_PATIENT_REFERENCE = "patientReference";
    public static final String KEY_PRESCRIPTIONS = "prescriptions";
    public static final String KEY_PRESCRIPTION_ID = "prescriptionId";
    public static final String KEY_MEDICATION_NAME = "medicationName";
    public static final String CONDITION_CLINCAL_STATUS_SYSTEM = "http://terminology.hl7.org/CodeSystem/condition-clinical";
    public static final String CLINCAL_STATUS_CODE_ACTIVE = "active";
    public static final String CLINCAL_STATUS_DISPLAY_ACTIVE = "Active";
    public static final String CLINCAL_STATUS_CODE_INACTIVE = "inactive";
    public static final String CLINCAL_STATUS_DISPLAY_INACTIVE = "Inactive";
    public static final String TYPE = "type";
    public static final String GET_ENCOUNTER_BY_ID_QUERY = "Encounter?_id=%s";
    public static final String INCLUDE_PATIENT_ORGANIZATION = "&_include=Patient:organization";
    public static final String IMMUNIZATION_REPORT_QUERY = "Immunization?_id=%s";
    public static final String IMMUNIZATION_BY_PATIENT_REFERENCE = "Immunization?patient=Patient/%s&_count=99";
    public static final String GET_IMMUNIZATION_BY_ENCOUNTER_ID = "Immunization?encounter=%s";
    public static final String GET_OBSERVATION_BY_ENCOUNTER_ID = "Observation?encounter=Encounter/%s";
    /**
     * Comma-separated Encounter/{id} values (OR). Used to batch-fetch observations for many encounters in one request.
     */
    public static final String GET_OBSERVATION_BY_ENCOUNTER_REFS = "Observation?encounter=%s&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    /**
     * Comma-separated Encounter/{id} values (OR). Used to batch-fetch Immunization resources for
     * many encounters in one request (assessment-history CHILD_IMMUNIZATION detail enrichment).
     */
    public static final String GET_IMMUNIZATION_BY_ENCOUNTER_REFS = "Immunization?encounter=%s&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    /**
     * Comma-separated identifier tokens (OR) plus comma-separated Encounter/{id} refs.
     * Used to fetch only referral-facility-related observations instead of all encounter observations.
     */
    public static final String GET_REFERRAL_FACILITY_OBSERVATIONS_BY_ENCOUNTER_REFS =
            "Observation?identifier=%s&encounter=%s&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    /**
     * Comma-separated Patient/{id} values (OR). Used to batch-fetch health-history/confirm-diagnosis
     * Conditions for many patients in one request (enrollment entries in member assessment history).
     */
    public static final String GET_CONDITIONS_BY_PATIENT_REFS = "Condition?subject=%s&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    /**
     * Batch-fetch active Diabetes/Hypertension patient-diagnosis-status Conditions
     * (written by confirm-diagnosis/update) for tele-support follow-up filters.
     * subject = comma-separated Patient/{id}; identifier values = Diabetes,Hypertension.
     */
    public static final String GET_ACTIVE_NCD_DIAGNOSIS_CONDITIONS_BY_PATIENT_REFS =
            "Condition?subject=%s&identifier=%s,%s&clinical-status=active&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    /**
     * Batch-fetch latest assessment CVD Observations for tele-support follow-up filters.
     * identifier = bloodPressure / cvdRiskScore / cvdRiskLevel tokens; performer = RelatedPerson refs.
     */
    public static final String GET_CVD_OBSERVATIONS_BY_PERFORMERS =
            "Observation?identifier=%s&performer=%s&_sort=-_lastUpdated&_count=%s";
    /** Max encounter refs per Observation batch GET to avoid oversized query URLs. */
    public static final int REFERRAL_FACILITY_ENCOUNTER_BATCH_SIZE = 25;

    public static final String GET_PRESCRIPTION_VISIT_ENCOUNTER_QUERY = "Encounter?_sort=date&subject=Patient/%s&identifier=%s";
    public static final String GET_PRESCRIPTION_ENCOUNTER_QUERY = "Encounter?_sort=-date&subject=Patient/%s&identifier=%s&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    public static final String GET_INVESTIGATION_ASC_ENCOUNTER_QUERY = "Encounter?_sort=date&subject=Patient/%s&identifier=%s&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    public static final String GET_INVESTIGATION_ENCOUNTER_QUERY = "Encounter?_sort=-date&subject=Patient/%s&identifier=%s&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    public static final String MEDICATION_REQUEST_HISTORY = "MedicationRequest/%s/_history?_count=9999";
    public static final String INVESTIGATION_HISTORY = "DiagnosticReport/%s/_history?_count=9999";
    public static final String FHIR_RESOURCE_ENCOUNTER = "Encounter";
    public static final String FHIR_RESOURCE_PATIENT = "Patient";
    public static final String FHIR_RESOURCE_MEDICATION_REQUEST = "MedicationRequest";
    public static final String FHIR_RESOURCE_MEDICATION_DISPENSE = "MedicationDispense";
    public static final String FETCH_LATEST_OBSERVATION_QUERY = "Observation?code:text=%s&status=%s&performer" +
            "=RelatedPerson/%s&_sort=-date&_count=1";
    public static final String GET_PSYCHOLOGY_NOTES_BY_USER_AND_RELATED_PERSON_ID = "Provenance?agent=Practitioner/%s" +
            "&_include=Provenance:target:Observation&target:Observation.performer=RelatedPerson/%s&target:Observation.identifier=%s";
    public static final String GET_PSYCHOLOGY_BY_IDENTIFIER_TYPE_AND_RELATED_PERSON_ID = "Observation?identifier=%s,%s&performer=%s&_include=Observation:performer&_count=" + FHIR_INCLUDE_SEARCH_PAGE_SIZE + "";
    public static final String GET_OBSERVATION_BY_DERIVED_FROM = "Observation?derived-from=%s";
    public static final String GET_PRACTITIONER_BY_OBSERVATION_ID = "Provenance?target=Observation/%s&_include=Provenance:agent";
    public static final String GET_OBSERVATION_BY_IDENTIFIER = "Observation?status=%s&identifier=%s&subject=%s";
    public static final String CODE_VALUE_PARAM = "value-quantity:missing=false";
    public static final String FHIR_RESOURCE_MEMBER = "RelatedPerson?";
    public static final String NAME_AND_TELECOM_PARAM = "name:contains=%s&name:contains=%s&telecom=%s&active=true";
    public static final String ACTIVE_TRUE = "&active=true";
    public static final String GET_ENCOUNTER_BY_MEMBER_ID = "Encounter?identifier=%s|%s&participant=%s";
    /**
     * PNC_MOTHER encounters for a comma-separated list of RelatedPerson participants, sorted latest-first.
     * {@code _count} is a page-size hint; callers that need every match in a sync window must follow
     * FHIR {@code next} links (the server may also cap below the requested count).
     */
    public static final String PNC_MOTHER_ENCOUNTERS_BY_MEMBERS_QUERY =
            "Encounter?identifier=%s|%s&participant=%s&_sort=-date&_count=%s";
    public static final String ENCOUNTER_BY_VILLAGE_QUERY =
            "Encounter?identifier=%s&_sort=-date&_count=%s&_getpagesoffset=%s&_revinclude=ServiceRequest:encounter&_include=Encounter:participant";
    /**
     * Same as {@link #ENCOUNTER_BY_VILLAGE_QUERY} but without a baked-in {@code _getpagesoffset}, so
     * {@code RestApiUtil.getAllPagesForCurrentUser} can append the offset itself and walk every page
     * (a pre-set offset makes it fetch that single page only).
     */
    public static final String ENCOUNTER_BY_VILLAGE_ALL_PAGES_QUERY =
            "Encounter?identifier=%s&_sort=-date&_count=%s&_revinclude=ServiceRequest:encounter&_include=Encounter:participant";
    /**
     * Date-bound variant of {@link #ENCOUNTER_BY_VILLAGE_QUERY}, used by the SK App Dashboard count
     * API. Encounters are scoped by sub-village (the {@code village-id} identifier tag Encounters
     * carry directly — see {@code FhirAssessmentMapper}), not by the member-level
     * {@code member-shasthya-kormi-id}/{@code member-shasthya-shebika-id} identifiers: those are only
     * sparsely populated (legacy/synced members can predate that tagging), whereas every Encounter's
     * own {@code village-id} tag is reliably present, matching what the mobile app itself relies on
     * when it hydrates its local dashboard via {@code villageIds}.
     */
    public static final String ENCOUNTER_BY_VILLAGE_AND_DATE_QUERY =
            "Encounter?identifier=%s&date=ge%s&date=le%s"
                    + "&_sort=-date&_count=%s&_revinclude=ServiceRequest:encounter&_include=Encounter:participant";
    /**
     * Encounters of one type (e.g. {@code enrollment}) within the given sub-villages and date range, for
     * the PO/FO App Dashboard. No includes/revincludes: only the Encounter's own fields are needed.
     */
    public static final String ENCOUNTER_BY_VILLAGE_TYPE_AND_DATE_QUERY =
            "Encounter?identifier=%s&identifier=%s&date=ge%s&date=le%s&_sort=-date&_count=%s";
    /**
     * Encounters one Practitioner took part in within the date range (server-side practitioner and date
     * filter), for the PO/FO App Dashboard. The ServiceRequest is revincluded so referral status can be
     * derived; no {@code _getpagesoffset} so {@code RestApiUtil.getAllPagesForCurrentUser} can walk every page.
     */
    public static final String ENCOUNTER_BY_PRACTITIONER_AND_DATE_QUERY =
            "Encounter?participant=Practitioner/%s&date=ge%s&date=le%s&_sort=-date&_count=%s"
                    + "&_revinclude=ServiceRequest:encounter";
    /**
     * All-time Encounters of the given type(s) for a batch of members ({@code RelatedPerson/<id>} refs),
     * for the PO/FO App Dashboard's NCD first-contact and linked-to-care checks. No includes: only the
     * Encounter's own fields are needed to order a member's NCD history.
     */
    public static final String ENCOUNTER_BY_MEMBERS_AND_TYPES_QUERY =
            "Encounter?participant=%s&identifier=%s&_sort=-date&_count=%s";
    /**
     * All-time Encounters of the given type(s) whose subject is one of the given member refs.
     * Older pregnant-women profiles name the RelatedPerson as subject and have no RelatedPerson
     * participant, so the participant search alone does not find them.
     */
    public static final String ENCOUNTER_BY_MEMBER_SUBJECTS_AND_TYPES_QUERY =
            "Encounter?subject=%s&identifier=%s&_sort=-date&_count=%s";
    /** Max members per member-history Encounter search for the PO/FO dashboard (bounds URL length). */
    public static final int DASHBOARD_MEMBER_HISTORY_BATCH_SIZE = 50;
    /** Error code (error_messages.properties) returned when a caller requests a PO/FO dashboard they may not see. */
    public static final int DASHBOARD_ACCESS_FORBIDDEN_CODE = 1039;
    /** Max sub-villages per village-scoped Encounter search for the PO/FO dashboard (bounds URL length). */
    public static final int DASHBOARD_VILLAGE_BATCH_SIZE = 50;
    /** Encounters for members (RelatedPerson participant) created by the given Spice user id. */
    public static final String ENCOUNTER_BY_RELATED_PERSON_CREATOR_QUERY =
            "Encounter?participant:RelatedPerson.identifier=%s|%s&_sort=-date&_count=%s&_getpagesoffset=%s&_revinclude=ServiceRequest:encounter&_include=Encounter:participant";
    /**
     * <p>
     * Households (FHIR {@code Group} resources — see {@code FhirMapper.setGroup}) for the given
     * sub-villages, used by the SK App Dashboard count API's {@code householdRegisteredCount}.
     * Mirrors the mobile app's {@code HouseholdDAO.getHouseholdRegisteredCount}, which counts the
     * local {@code Household} table's own {@code created_at}/{@code sub_village_id} — unrelated to
     * any {@code 'enrollment'} Encounter, and with no practitioner scoping.
     * </p>
     * <p>
     * Deliberately does <b>not</b> filter by date server-side: {@code Group} has no native FHIR date
     * search parameter, and the seemingly-purpose-built {@code _has:Provenance:target:recorded}
     * reverse-chain (see the dormant {@code HOUSEHOLD_COUNT} constant this codebase already has, and
     * its {@code PATIENT_COUNT}/etc. siblings — all like it, unused anywhere) was verified against a
     * live HAPI FHIR JPA server to hang indefinitely and log "Apparent connection leak detected" on
     * this {@code Group} resource type, rather than returning quickly the way the equivalent
     * {@code Encounter} {@code date=ge/le} search does. Callers instead fetch by {@code identifier}
     * only and filter by each Group's own {@code created-at} identifier (set alongside {@code
     * village-id} — see {@code FhirMapper.setGroup}) client-side.
     * </p>
     */
    public static final String GROUP_BY_VILLAGE_QUERY =
            "Group?identifier=%s&_sort=_id&_count=%s";
    /** Default page size ({@code _count}) used when walking every page of the SK App Dashboard count queries. */
    public static final int SK_DASHBOARD_COUNT_PAGE_SIZE = 100;
    /**
     * Lower-cased {@code serviceProvided}/encounter-type literals used to classify a
     * {@code SkAssessmentRecord} for the SK App Dashboard count API, mirroring the mobile dashboard
     * SQL's own {@code LOWER(serviceProvided) IN (...)} comparisons (encounter-type identifier values
     * are inconsistently cased across app flows, so every comparison lower-cases first).
     */
    public static final String PWPROFILE_LOWERCASE = "pwprofile";
    public static final String ANC_LOWERCASE = "anc";
    public static final String PREGNANCYOUTCOME_LOWERCASE = "pregnancyoutcome";
    public static final String PNC_MOTHER_LOWERCASE = "pnc_mother";
    /** Compact encounter-type slug the device dashboard also accepts for a mother PNC visit. */
    public static final String PNC_MOTHER_COMPACT_LOWERCASE = "pncmother";
    public static final String CHILDHOOD_VISIT_LOWERCASE = "childhood_visit";
    public static final String FAMILY_PLANNING_LOWERCASE = "family_planning";
    /** Compact encounter-type slug the device dashboard also accepts for family planning. */
    public static final String FAMILY_PLANNING_COMPACT_LOWERCASE = "familyplanning";
    /** Map-key prefix for an NCD row that names no household member, so it cannot join another row. */
    public static final String DASHBOARD_UNLINKED_MEMBER_KEY_PREFIX = "unlinked-encounter:";
    public static final String EYE_CARE_LOWERCASE = "eye_care";
    public static final String CATARACT_LOWERCASE = "cataract";
    public static final String OTHER_SERVICES_LOWERCASE = "other_services";
    public static final String NCD_LOWERCASE = "ncd";
    /** Assessment-status tag (see mobile {@code AssessmentStatus}) checked via substring, matching HIGH_RISK_PW/_EMERGENCY/_NON_EMERGENCY variants. */
    public static final String HIGH_RISK_PW_TAG = "HIGH_RISK_PW";
    public static final String GLASSES_SOLD_TAG = "GLASSES_SOLD";
    public static final String NCD_SERVICE_IN_CATARACT_CAMP_TAG = "NCD_SERVICE_IN_CATARACT_CAMP";
    public static final String REFERRED_FOR_OPERATION_TAG = "REFERRED_FOR_OPERATION";
    public static final int INT_THREE = 3;
    public static final int INT_FOUR = 4;
    /**
     * Calendar days after the delivery day through which a PNC mother visit still counts as within
     * 72 hours (delivery day + 3). Matches the SK report ({@code event_date <= delivery date + 3})
     * and the mHealth app (UHIS-3636).
     */
    public static final int PNC_WITHIN_WINDOW_DAYS = 3;
    public static final int INT_FORTY_FIVE = 45;
    /** Encounters where the household member is a RelatedPerson participant (single member). */
    public static final String ENCOUNTER_BY_MEMBER_PARTICIPANT_QUERY =
            "Encounter?participant=RelatedPerson/%s&_sort=-date&_count=%s&_getpagesoffset=%s&_revinclude=ServiceRequest:encounter&_include=Encounter:participant";
    /** Encounters where any of the household members are RelatedPerson participants (comma-separated refs). */
    public static final String ENCOUNTER_BY_MEMBERS_PARTICIPANT_QUERY =
            "Encounter?participant=%s&_sort=-date&_count=%s&_getpagesoffset=%s&_revinclude=ServiceRequest:encounter&_include=Encounter:participant";
    /** Encounters where the given Practitioner participated (assessor / CHW). */
    public static final String ENCOUNTER_BY_PRACTITIONER_PARTICIPANT_QUERY =
            "Encounter?participant=Practitioner/%s&_sort=-date&_count=%s&_getpagesoffset=%s"
                    + "&_revinclude=ServiceRequest:encounter&_include=Encounter:participant";
    public static final String ENCOUNTER_PARTICIPANT_PRACTITIONER_PARAM = "participant=Practitioner/%s";
    /**
     * Appended to every member-assessment-history Encounter query so the Encounter's service-provider
     * Organization rides along in the same response bundle instead of needing a separate follow-up
     * FHIR call. Deliberately does NOT revinclude Observations: HAPI silently truncates revinclude'd
     * resources when a page pulls in more combined resources than its default include-count allows
     * (worse under load, no error surfaced), which was causing observations to come back null/partial
     * non-deterministically. Observations are instead always fetched via the dedicated, non-revinclude
     * {@code backfillMissingRevincludedObservations} path, which is reliable regardless of load.
     */
    public static final String ASSESSMENT_HISTORY_ENCOUNTER_INCLUDES = "&_include=Encounter:service-provider";
    public static final String PATIENT_HIV_CARE_HISTORY = "Observation?identifier=%s|%s&performer=%s&status=preliminary&_count=10&_sort=-_lastUpdated";
    public static final String PATIENT_CD4_HISTORY = "Observation?identifier=%s&subject=Patient/%s&_sort=-_lastUpdated";


    // condition query
    public static final String PATIENT_STATUS_CONDITION_QUERY = "Condition?subject=Patient/%s&identifier=%s";
    public static final String PATIENT_CONDITION_QUERY = "Condition?subject=Patient/%s";
    public static final String PREGNANCY_CONDITION_QUERY = "Condition?identifier=%s&asserter=RelatedPerson/%s";
    public static final String CONDITION_QUERY = "Condition?subject=Patient/%s&identifier=diagnosis&identifier=%s&clinical-status:code=active&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    public static final String CONDITION_QUERY_FOR_TB = "Condition?subject=Patient/%s&identifier=%s,%s,%s&identifier=%s&clinical-status:code=active&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    public static final String CONDITION_QUERY_WITHOUT_TYPE = "Condition?subject=Patient/%s&identifier=diagnosis" +
            "&clinical-status:code=active&_count=" + FHIR_SEARCH_PAGE_SIZE + "";

    public static final String LATEST_VITAL_OBSERVATION = "Observation?identifier=%s|%s&performer=RelatedPerson/%s&_sort=-_lastUpdated&_count=1";
    public static final String PRESCRIBED = "Prescribed";
    public static final String PRESCRIPTION_DISPENSED = "Dispensed";
    public static final String PRESCRIPTION = "Prescription";
    public static final String INVESTIGATED = "Investigated";
    public static final String EVERYTHING = "$everything";
    public static final String MUAC_UPPER_CASE = "MUAC";

    public static final String RMNCH_VISIT = "RMNCH_VISIT";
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
    public static final String FHIR_RESOURCE_IMMUNIZATION = "Immunization";

    //AUTO close reasons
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
    public static final String LOG_ASSESSMENT_TYPE = ", assessmentType=";
    public static final String LOG_MEMBER_ID = ", memberId=";
    public static final String AUTO_REFERRAL = "AutoReferral";
    public static final String AUTO_CLOSE = "AutoClose";
    public static final String PATIENT_DEAD = "Patient Dead";
    public static final String PNC_VISIT = "PNC Visit";
    public static final List<String> AUTO_CLOSE_REASONS = new ArrayList<>(
            List.of(AUTO_CLOSE_CHILHOOD_REASON, AUTO_CLOSE_PNC_MOTHER_REASON, AUTO_CLOSE_PNC_CHILD_REASON,
                    AUTO_CLOSE_ANC_REASON, AUTO_CLOSE_PNC_REASON, AUTO_CLOSE_LABOUR_REASON, RMNCH_VISIT_COMPLETED, PATIENT_DEAD));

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
    public static final String SERVICE_REQUEST_BY_PATIENT_ID_QUERY = "ServiceRequest?subject=%s&status=active&_sort=-_lastUpdated";
    public static final String SERVICE_REQUEST_COUNT_WORSENED = "ServiceRequest?_has:Provenance:target:agent=%s&patient.identifier=%s&identifier=%s&identifier=%s&_has:Provenance:target:recorded=ge%s&_has:Provenance:target:recorded=le%s&_count=0&_sort=_id";
    public static final String GET_RECOVERED_SERVICE_SERQUEST="ServiceRequest?subject=%s&identifier=%s|%s&identifier=%s|%s&_sort=-_lastUpdated&_count=1";

    public static final String HOUSEHOLD = "Household";
    public static final String HOUSEHOLD_MEMBER = "HouseholdMember";
    public static final String PATIENT = "Patient";
    public static final String WORSENED = "Worsened";
    public static final String PATIENT_STATUS = "PatientStatus";
    public static final String FOLLOW_UP_COND_VISIT = "FOllowUpCondVisit";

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
    public static final String PERFORMANCE_QUERY_RELATED_PERSON = "RelatedPerson?_id=%s&_count=999";
    public static final List<String> SKIP_STATUS_CATEGORY = new ArrayList<>(
            List.of(Constants.RMNCH_VISIT, Constants.CHILD_VISIT));
    public static final String CHILD_VISIT = "CHILD_VISIT";
    public static final String ABOVE_FIVE_YEARS = "AboveFiveYears";
    public static final String NCD = "NCD";
    public static final String MENTAL_HEALTH = "Mental Health";
    public static final String MATERNAL_HEALTH = "Maternal Health";

    public static final String ENROLLED = "ENROLLED";
    public static final String ENROLLMENT = "enrollment";
    public static final String SCREENING_SEARCH_PARAM = "Observation?code:text=%s&performer=%s&_sort=-_lastUpdated";
    public static final String DOOR_TO_DOOR = "Door to door";
    public static final String CAMP = "Camp";

    public static final Map<String, String>  FREQUNCY_TYPE_VALUE_MAP = new HashMap<>();
    public static final String FREQUENCY_BP_CHECK = "BP Check";
    public static final String FREQUENCY_BG_CHECK = "BG Check";
    public static final String FREQUENCY_MEDICAL_REVIEW = "Medical Review";
    public static final String FREQUENCY_HBA1C_CHECK = "HbA1c Check";
    public static final String FREQUENCY_CHO_CHECK = "CHO Check";
    public static final String NOT_ENROLLED = "NOT_ENROLLED";
    public static final String PERIOD = ".";
    public static final String EQUAL_SYMBOL = "=";
    public static final String HYPHEN = "-";
    public static final String RED_RISK = "Red Risk";
    public static final String SP_RISK_LEVEL = "risk-level";
    public static final String SP_BLOOD_GLUCOSE = "blood-glucose";
    public static final String SP_AVERAGE_SYSTOLIC = "average-systolic";
    public static final String SP_NEXT_BP_ASSESSMENT_DATE = "next-bp-assessment-date";
    public static final String SP_NEXT_MEDICAL_REVIEW_DATE = "next-medical-review-date";
    public static final String SP_NATIONAL_ID = "national-id";
    public static final String SP_PATIENT_REGISTERED = "patient-registered";
    public static final String SP_VIRTUAL_ID = "virtual-id";
    public static final String SP_NAME_NATIONAL_ID = "name-national-id-search";
    public static final String SP_NATIONAL_ID_VIRTUAL_ID_PHONE = "national-id-virtual-id-phone-search";
    public static final String SP_NAME_NATIONAL_ID_VIRTUAL_ID_PHONE = "name-national-id-virtual-id-phone-search";
    public static final String SP_PHONE = "phone-search";
    public static final String SP_RELATED_PERSON = "related-person";
    public static final String SP_PATIENT_STATUS = "patient-status";
    public static final String SP_PATIENT_REFERRED = "is-patient-referred";
    public static final String SP_LIST_PATIENT_REGISTRATION = "list-patient-type-registration";
    public static final String SP_ORGANIZATION = "organization";
    public static final String SP_NUTRITION_LIFESTYLE_STATUS = "nutrition-lifestyle-status";
    public static final String SP_REGISTERED_ISSUED = "registered-issued";
    public static final String SP_ACTIVE_AUTHORED_ON = "active-authored-on";
    public static final String FILTER_RED_RISK = "&risk-level=High";
    public static final String FILTER_CVD_RISK_LEVEL = "&_has:Observation:patient:cvd-risk=";
    public static final String FILTER_ASSESSMENT_DATE = "&_has:Appointment:patient:next-bp-assessment-date=";
    public static final String FILTER_MEDICAL_REVIEW_DATE = "&_has:Appointment:patient:next-medical-review-date=";
    public static final String SORT_HIGH_LOW_BG = "&_sort=-blood-glucose,-_lastUpdated";
    public static final String SORT_HIGH_LOW_BP = "&_sort=-average-systolic,-_lastUpdated";
    public static final String SORT_ASSESSMENT_DATE = "&_sort=-next-bp-assessment-date,-_lastUpdated";
    public static final String SORT_MEDICAL_REVIEW_DATE = "&_sort=-next-medical-review-date,-_lastUpdated";
    public static final String SORT_RED_RISK = "&_sort=risk-level,-_lastUpdated";
    public static final String SORT_RED_RISK_PATIENT_LINK = "&_sort=patient.risk-level,-_lastUpdated";
    public static final String INCLUDE_APPOINTMENT_PATIENT = "&_include=Appointment:patient";
    public static final String INCLUDE_OBSERVATION_PATIENT = "&_include=Observation:patient";
    public static final String SP_VALIDITY_PERIOD = "validity-period";
    public static final String ACCURATE = "accurate";
    public static final String CO = "co";
    public static final String NE = "ne";
    public static final String EQ = "eq";
    public static final String COLON = ":";
    public static final String SEARCH_TEXT_FILL_UP = "<<<search-text>>>";
    public static final String ROLE_NUTRITIONIST = "NUTRITIONIST";
    public static final String CLINICIAN_NOTE = "clinicianNote";
    public static final String OTHER_NOTE = "otherNote";
    public static final String NUTRITION_LIFESTYLE = "nutritionLifestyle";
    public static final String LIFESTYLE_ASSESSMENT = "lifestyleAssessment";
    public static final String INVESTIGATION = "investigation";
    public static final String STRING_FORMAT_SPECIFIER = "%s";
    public static final String NOT = "not";
    public static final String INITIAL_REVIEWED = "initialReviewed";

    public static final String CONFIRMED = "confirmed";
    public static final String UNCONFIRMED = "unconfirmed";
    public static final String PROVISIONAL = "provisional";
    public static final String SUBSTANCE_DISORDER = "Substance Disorder";
    public static final String PREGNANCY_TYPE = "Pregnancy";
    public static final String OTHER = "Other";
    public static final String OTHER_LOWER_CASE = "other";
    public static final String HYPERTENSION_DIAGNOSIS_VALUE = "hypertension";
    public static final String DOUBLE_QUOTE = "\"";
    public static final String COUNSELOR = "Counselor";
    public static final String START_DATE = "startDate";
    public static final String END_DATE = "endDate";
    public static final String PATIENT_STATUS_TYPE = "patient-status";
    public static final String PRESCRIPTION_FILLED_DAYS = "prescription-filled-days";
    public static final String NO_SYMPTOMS = "No symptoms";
    public static final String MENTAL_HEALTH_STATUS = "Mental Health Status";
    public static final String OFFLINE_ASSESSMENT = "offline_assessment";
    public static final String OBSERVATION_ID = "ObservationId";
    public static final String FAMILY_PLANNING = "FAMILY_PLANNING";
    public static final String FAMILY_PLANNING_METHODS = "familyPlanningMethods";
    public static final String REFERRAL = "referral";
    public static final String DESIRE_FOR_CHILDREN_IN_FUTURE = "desireForChildrenInFuture";
    public static final String REFERRAL_FACILITY_TYPE = "referralFacilityType";
    public static final String MATCHED_LOGIC_IDS = "matchedLogicIds";
    public static final String IS_FAMILY_DH_DIAGNOSED = "isFamilyDHDiagnosed";
    public static final String IS_ALCOHOLIC = "isAlcoholic";
    public static final String WAIST_CIRCUMFERENCE = "waistCircumference";
    public static final String IS_SMOKER = "isSmoker";
    public static final String DIABETES_LOWERCASE = "diabetes";

    public static final String HAS_CONDITION_SUBJECT_IDENTIFIER = "&subject:Patient._has:Condition:subject:identifier=";
    public static final String HAS_ENCOUNTER_TYPE_IDENTIFIER = "&_has:Encounter:subject:identifier=";

    /**
     * Reverse-chains to the custom {@code active-diagnosis} token SearchParameter on Condition
     * (see `fhir-mapper/.../resources/fhir/searchparams/Condition_Active_Diagnosis_Search_Parameter.json`),
     * whose FHIRPath expression only emits the diagnosis identifier when that same Condition is
     * clinically active. A single clause is self-contained and correct, unlike combining separate
     * {@code identifier}/{@code clinical-status} clauses, which independently check existence and
     * can be satisfied by two different Condition resources on the same patient.
     */
    public static final String HAS_CONDITION_ACTIVE_DIAGNOSIS = "&_has:Condition:subject:active-diagnosis=";

    public static final String SUBJECT_PATIENT_ENROLLMENT_AT = "&subject:Patient.enrollment-at=";
    public static final String PATIENT_ENROLLMENT_AT = "&enrollment-at=";
    /** FHIR date search prefix for "on or after". */
    public static final String FHIR_DATE_GREATER_OR_EQUAL = "ge";
    /** FHIR date search prefix for "on or before". */
    public static final String FHIR_DATE_LESS_OR_EQUAL = "le";

    static {
        FREQUNCY_TYPE_VALUE_MAP.put(FREQUENCY_BP_CHECK, "hypertension");
        FREQUNCY_TYPE_VALUE_MAP.put(FREQUENCY_HBA1C_CHECK, "hba1c");
        FREQUNCY_TYPE_VALUE_MAP.put(FREQUENCY_MEDICAL_REVIEW, "medicalreview");
        FREQUNCY_TYPE_VALUE_MAP.put(FREQUENCY_BG_CHECK, DIABETES_LOWERCASE);
        FREQUNCY_TYPE_VALUE_MAP.put(FREQUENCY_CHO_CHECK, "prenancyanc");


    }

    public static final List<String> FREQUENCIES = List.of(FREQUENCY_BP_CHECK, FREQUENCY_BG_CHECK, FREQUENCY_HBA1C_CHECK, FREQUENCY_MEDICAL_REVIEW, FREQUENCY_CHO_CHECK);
    public static final String BG_PROVISIONAL_FREQUENCY_NAME = "Physician Approval Pending";
    public static final String MEDICAL_REVIEW_FREQUENCY = "Medical Review Frequency";
    public static final String BP_CHECK_FREQUENCY = "Blood Pressure Check Frequency";
    public static final String BG_CHECK_FREQUENCY = "Blood Glucose Check Frequency";
    public static final String HBA1C_CHECK_FREQUENCY = "HbA1c Check Frequency";
    public static final String CHO_CHECK_FREQUENCY = "CHO Check Frequency";

    public static final String EVERY_ONE_WEEK = "Every 1 week";
    public static final String EVERY_TWO_WEEKS = "Every 2 weeks";
    public static final String EVERY_THREE_WEEKS = "Every 3 weeks";
    public static final String EVERY_ONE_MONTH = "Every 1 month";
    public static final String EVERY_TWO_MONTHS = "Every 2 months";
    public static final String EVERY_THREE_MONTHS = "Every 3 months";
    public static final String TREATMENT_PLAN_DEFAULT = "default";

    public static final String PROVISIONAL_DM = "DM";
    public static final String BG_DEFAULT_FREQUENCY = "Every 1 month";
    public static final String HBA1C_DEFAULT_FREQUENCY = "Every 3 months";
    public static final String BG_DEFAULT_FREQUENCY_PERIOD = "mo";
    public static final Integer BG_DEFAULT_FRQUENCY_DURATION = 1;
    public static final String PATIENT_TREATMENT_PLAN_TITLE = "Patient Treatment plan";
    public static final String HOME = "home";
    public static final String MOBILE = "mobile";
    public static final String TEMP = "temp";

    //Patient status
    public static final String KNOWN_PATIENT = "Known Patient";
    public static final String DIABETES = "Diabetes";
    public static final String HYPERTENSION = "Hypertension";
    public static final String HYPERTENSION_LOWERCASE = "hypertension";
    public static final String NCD_SYMPTOM = "ncdSymptom";
    public static final String BOTH_LOWERCASE = "both";
    public static final String PATIENT_STATUS_FIELD = "Hypertension,Diabetes,Substance Disorder,Mental Health Status";

    public static final Map<String, List<Integer>> PREGNANCY_TREATMENT_PLANS = Map.of(EVERY_ONE_WEEK,
            List.of(15, 16, 17, 18, 19, 23, 24, 25, 26, 27, 29, 30, 31, 35, 36, 37, 38, 39, 40),
            EVERY_TWO_WEEKS, List.of(14, 22, 28, 34),
            EVERY_THREE_WEEKS, List.of(13, 21, 33),
            EVERY_ONE_MONTH, List.of(9, 10, 11, 12, 20, 32),
            EVERY_TWO_MONTHS, List.of(5, 6, 7, 8),
            EVERY_THREE_MONTHS, List.of(4));


    public static final String MEDICAL_REVIEW_VISIT_ENCOUNTER_TYPE = "medicalreviewvisit";
    public static final String KEY_ENCOUNTER_REFERENCE = "encounterReference";
    public static final String NCD_MEDICAL_REVIEWED = "medicalReviewed";
    public static final String NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE = "ncdmedicalreview";
    public static final String NCD_PATIENT_STATUS = "ncdPatientStatus";

    public static final String KNOWN_DIABETES_PATIENT = "known";
    public static final String HIGH = "High";
    public static final String LOW = "Low";
    public static final String MODERATE = "Moderate";
    public static final String HIGHER_MODERATE = "Higher Moderate";
    public static final String BOTH_MODERATE = "Both Moderate";
    public static final String BOTH_HIGHER_MODERATE = "Both Higher Moderate";
    public static final String GLUCOSE_MODERATE = "Glucose Moderate";
    public static final String COLOR_CODE_HIGH = "#8B0000";
    public static final String COLOR_CODE_LOW = "#B1CD77";
    public static final String COLOR_CODE_MODERATE = "#E4CC76";
    public static final String COLOR_CODE_HIGHER_MODERATE = "#E4A476";
    public static final Map<String, String> RISK_COLOR_CODE = Map.of(LOW, COLOR_CODE_LOW, MODERATE, COLOR_CODE_MODERATE,
            HIGHER_MODERATE, COLOR_CODE_HIGHER_MODERATE, HIGH, COLOR_CODE_HIGH);

    public static final String GENDER_MALE = "Male";
    public static final String GENDER_FEMALE = "Female";

    public static final String DIABETES_UNCONTROLLED_OR_POORLY_CONTROLLED = "Diabetes: Uncontrolled/Poorly controlled";
    public static final String DIABETES_WELL_CONTROLLED = "Diabetes: Well-controlled";
    public static final String PRE_DIABETES = "Pre-Diabetes";
    public static final String VITAL_SIGNS = "vitalsigns";


    // threshold limits
    public static final int BP_THRESHOLD_SYSTOLIC = 140;
    public static final int BP_THRESHOLD_DIASTOLIC = 90;
    public static final int FBS_MMOL_L = 7;
    public static final int RBS_MMOL_L = 11;
    public static final int FBS_MG_DL = 126;
    public static final int RBS_MG_DL = 198;

    // units & metrics
    public static final String RBS = "rbs";
    public static final String FBS = "fbs";
    public static final String UNIT = "unit";
    public static final String GLUCOSE_UNIT_MG_DL = "mg/dL";
    public static final String GLUCOSE_UNIT_MMOL_L = "mmol/L";

    public static final String PHQ4 = "PHQ4";
    public static final String PHQ9 = "PHQ9";
    public static final String GAD7 = "GAD7";
    public static final String HIV = "hiv";
    public static final String HIV_UPPERCASE = "HIV";

    public static final String VALUE = "value";
    public static final String NAME = "name";
    public static final String DISPLAY_VALUE = "displayValue";
    public static final String SIGNATURE = "signature";
    public static final String ASSESSMENT_TYPE_SCREENING = "screening";
    public static final String ASSESSMENT_TYPE_ASSESSMENT = "assessment";
    public static final String ASSESSMENT_TYPE_MEDICAL_REVIEW = "medicalReview";
    public static final String RISK_LEVEL = "riskLevel";
    public static final String PATIENT_TREATMENT_PLAN = "patienttreatementplan";
    public static final String PSYCHOLOGY = "psychology";
    public static final String PSYCHOLOGY_NOTES = "psychology-notes";
    public static final String PSYCHOLOGY_ASSESSMENT = "psychologyAssessment";
    public static final String IS_PATIENT_REFERRED = "is-patient-referred";

    // request type
    public static final String NON_COMMUNITY ="NON_COMMUNITY";
    public static final String DIAGNOSIS_REPORT_QUERY_WITH_ID = "DiagnosticReport?_id=%s&_include=DiagnosticReport:results-interpreter";
    public static final String ROLE_LAB_TECHNICIAN = "LAB_TECHNICIAN";

    public static final String INVESTIGATION_LIST_BY_NAME = "DiagnosticReport?subject=%s&code:text=%s&status=%s&_include=DiagnosticReport:result&_include=DiagnosticReport:results-interpreter&_include=DiagnosticReport:performer&_sort=-issued";
    public static final String HBA1C="HbA1c";
    public static final String LIPID_PROFILE="Lipid Profile";
    public static final String RENAL_FUNCTION_TEST = "Renal Function Test";
    public static final String DATE_FORMAT_YYYY_MM_DD = "yyyy-MM-dd";
    public static final Map<String,Integer> INVESTIGATION_INTENSIFICATION_CRITERIA = Map.of(Constants.HBA1C, 90, Constants.LIPID_PROFILE, 365, Constants.RENAL_FUNCTION_TEST, 365);
    public static final String INVESTIGATION_COUNT_BY_PATIENT = "DiagnosticReport?status=%s&subject=%s&identifier=%s&_summary=count";
    public static final String LATEST_DIAGNOSTIC_REPORT = "DiagnosticReport?identifier=%s|%s&subject=Patient/%s&status=%s&_sort=-issued&_count=1";


    public static final String TODAY_START_DATE = "todayStartDate";
    public static final String TODAY_END_DATE = "todayEndDate";
    public static final String TOMORROW_START_DATE = "tomorrowStartDate";
    public static final String TOMORROW_END_DATE = "tomorrowEndDate";
    public static final String YESTERDAY_START_DATE = "yesterdayStartDate";
    public static final String YESTERDAY_END_DATE = "yesterdayEndDate";

    public static final String ZONED_UTC_FORMAT = "yyyy-MM-dd'T'HH:mm:ss.SSSxxx";
    public static final String TIMEZONE_UTC = "UTC";
    public static final String BD_TIMEZONE_OFFSET = "+06:00";
    public static final String MEDICAL_REVIEW_START_DATE = "medicalReviewStartDate";
    public static final String MEDICAL_REVIEW_END_DATE = "medicalReviewEndDate";
    public static final String ASSESSMENT_START_DATE = "assessmentStartDate";
    public static final String ASSESSMENT_END_DATE = "assessmentEndDate";
    public static final String LAB_TEST_REFERRED_START_DATE = "labTestReferredStartDate";
    public static final String LAB_TEST_REFERRED_END_DATE = "labTestReferredEndDate";
    public static final String PRESCRIPTION_REFERRED_START_DATE = "prescriptionReferredStartDate";
    public static final String PRESCRIPTION_REFERRED_END_DATE = "prescriptionReferredEndDate";
    public static final String CATEGORY_DM = "DM";
    public static final String PATIENT_STATUS_IDENTIFIER = "patient-status";

    public static final String COUNT_PRESCRIPTION_DAYS_COMPLETED = "prescriptionDaysCompletedCount";
    public static final String COUNT_NON_REVIEWED_TEST = "nonReviewedTestCount";
    public static final String COUNT_NUTRITION_LIFESTYLE_REVIED = "nutritionLifestyleReviewedCount";
    public static final String COUNT_PSYCHOLOGY_REVIEWED = "psychologicalCount";

    public static final String LIFESTYLE_REVIEW_STATUS = "lifeStyleReviewStatus";
    public static final String PSYCHOLOGICAL_REVIEW_STATUS = "psychologicalReviewStatus";
    public static final String FORM_NAME_COUNTRY = "country";
    public static final String UPDATE_VIRTUAL_ID = "update_virtual_id";
    public static final String UPDATE_VIRTUAL_ID_SQL = "SELECT " + UPDATE_VIRTUAL_ID + "(?)";
    public static final int MINUS_ONE = -1;


    // other
    public static final String MT_PATIENTS = "my_patients";
    public static final String RELATED_PERSON_QUERY_BASED_ON_VILLAGE = "RelatedPerson?identifier=%s";
    public static final String LAST_UPDATED_GE_PARAM = "&_lastUpdated=ge%s";
    public static final String LAST_UPDATED_LT_PARAM = "&_lastUpdated=lt%s&_sort=-_lastUpdated&_revinclude=Patient:link";

    //Medical review history
    public static final String GET_LATEST_ENCOUNTER_BY_PERIOD = "Encounter?subject=%s&identifier=%s&identifier=%s&_sort=date&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    public static final String GET_LATEST_ENCOUNTER_BY_IDENTIFIER = "Encounter?subject=%s&identifier=%s&_sort=-date&_count=" + FHIR_SEARCH_PAGE_SIZE + "";
    public static final String GET_ENCOUNTER_BY_PART_OF = "Encounter?part-of=%s&_sort=part-of&status:not=cancelled";
    public static final String NCD_MEDICAL_REVIEW_ENCOUNTER_MATCH_URL = "part-of=%s&identifier=%s|%s&status:not=cancelled";
    public static final String GET_NCD_MEDICAL_REVIEW_ENCOUNTER_BY_VISIT = "Encounter?" + NCD_MEDICAL_REVIEW_ENCOUNTER_MATCH_URL;
    public static final String OBSERVATION_REV_INCLUDE_ENCOUNTER_IDS = GET_ENCOUNTER_ID + "&_revinclude=Observation:encounter&_count=" + FHIR_INCLUDE_SEARCH_PAGE_SIZE + "";
    public static final String REV_INCLUDE_ENCOUNTER_IDS = GET_ENCOUNTER_ID + "&_revinclude=%s:encounter&_revinclude=%s:encounter&_revinclude=%s:encounter&_count=" + FHIR_INCLUDE_SEARCH_PAGE_SIZE + "";
    public static final String USER_PRACTIONER = "Practitioner/";
    public static final String RELATED_PERSON_QUERY_ID = "RelatedPerson?_id=%s";
    public static final String PATIENT_IDS = "patientIds";

    public static final String MEDICAL_REVIEW_APPOINTMENT_TYPE = "medicalreview";
    public static final String QUESTIONNAIRE_RESPONSE_ID = "QuestionnaireResponse?_id=%s&identifier=%s";
    public static final String QUESTIONNAIRE_RESPONSE_BY_MEMBER_ID = "QuestionnaireResponse?source=%s&identifier=%s&_sort=-authored&_count=1";



    public static final String OBSERVATION_BLOOD_PRESSURE = "bloodPressure";
    public static final String OBSERVATION_BLOOD_GLUCOSE = "bloodGlucose";
    public static final String OBSERVATION_WEIGHT = "weight";
    public static final String OBSERVATION_HEIGHT = "height";
    public static final String OBSERVATION_BMI = "bmi";
    public static final String OBSERVATION_RISK_LEVEL = "redRiskDetails";
    public static final String OBSERVATION_SUICIDE_SCREENER = "suicideScreener";
    public static final String OBSERVATION_SUBSTANCE_ABUSE = "substanceAbuse";
    public static final String OBSERVATION_REGULAR_SMOKER = "regularSmoker";
    public static final String OBSERVATION_PREGNANCY = "pregnancy";
    public static final String OBSERVATION_MENTAL_HEALTH = "mentalHealth";
    public static final String OBSERVATION_VITAL_SIGNS = "vitalsigns";
    public static final String OBSERVATION_TEMPERATURE = "temperature";
    public static final String OBSERVATION_PSYCHOLOGY_ASSESSMENT = "psychologyAssessment";
    public static final String OBSERVATION_COMPLIANCE = "compliance";
    public static final String OBSERVATION_PSYCHOLOGY_NOTES = "psychologyNotes";
    public static final String OBSERVATION_NUTRITION_LIFESTYLE = "nutritionLifestyle";
    public static final String OBSERVATION_LIFESTYLE = "lifestyle";
    public static final String OBSERVATION_COMPLAINTS = "complaints";
    public static final String OBSERVATION_CLINICAL_NOTES = "clinicalNotes";
    public static final String OBSERVATION_PHYSICAL_EXAMINATION = "physicalExaminations";
    public static final String OBSERVATION_CURRENT_MEDICATION = "currentMedication";
    public static final String OBSERVATION_PATIENT_SYMPTOM = "patientSymptom";
    public static final String WORD_SPACE_REGEX = "([a-z])([A-Z])";
    public static final String ENCOUNTER_TYPE_MENTAL_HEALTH = "mentalhealth";
    public static final String GESTATIONAL_DIABETES_MELLITUS = "gestationalDiabetesMellitus";
    public static final String PRE_ECLAMPSIA = "preEclampsia";
    public static final String ECLAMPSIA = "eclampsia";
    public static final String LATITUDE = "latitude";
    public static final String LONGITUDE = "longitude";
    public static final String VACCINATED = "Vaccinated";
    public static final String MISSED = "Missed";
    public static final String UPCOMING = "Upcoming";
    public static final String KEY_VACCINATED = "vaccinated";
    public static final String KEY_MISSED_VACCINE = "missedVaccine";
    public static final String KEY_MISSED_REASON = "missedReason";
    public static final String KEY_LAST_SCHEDULED_DATE = "lastScheduledDate";
    public static final String KEY_LAST_SCHEDULED_DATE_REASON = "lastScheduledDateReason";
    public static final String KEY_NEXT_VACCINATION_DURATION = "nextVaccinationDuration";
    public static final String KEY_NEXT_VACCINATION_DOSE = "nextVaccinationDose";
    public static final String KEY_NEXT_VACCINATION_DATE = "nextVaccinationDate";
    public static final String FAMILY_PLANNING_CONSULT = "Family Planning consult";
    public static final String LIVE_BIRTH = "liveBirth";

    // Rx Buddy Treatment Details
    public static final String PATIENT_IDENTIFIER_QUERY =
            "Patient?identifier=%s";
    public static final String PATIENT_PREFIX = "Patient/";
    public static final String RELATED_PERSON = "RelatedPerson/";
    public static final String MEDICATION_REQUEST = "MedicationRequest";
    public static final String CONDITION = "Condition";
    public static final String TREATMENT_START_DATE = "TreatmentStartDate";
    public static final String DIAGNOSIS = "diagnosis";
    public static final String CONDITION_IDENTIFIER_QUERY = "Condition?subject=%s&identifier=%s";
    public static final String CLINICAL_STATUS_CODE = "&clinical-status:code=active";
    public static final String SERVICE_REQUEST_IDENTIFIER = "ServiceRequest?subject=%s&identifier=%s&requisition=%s&status=active,on-hold&_sort=-_id";

    public static final String INVESTIGATION_LIST = "DiagnosticReport?identifier=%s|%s&subject=Patient" +
            "/%s&status=%s&_count=%s&_include=DiagnosticReport:result&_sort=-issued";
    public static final String TB_INVESTIGATION_LIST = "DiagnosticReport?identifier=%s|%s&subject=%s&status=%s&_count=" + FHIR_SEARCH_PAGE_SIZE + SORT_BY_ID_DESC;

    public static final String GENE_XPERT_MTB = "MTB";
    public static final String POSITIVE = "+";
    public static final String TB_INVESTIGATION_STATUS = "tb-investigation-status";
    public static final String TB_CONFIRMED_DATE = "tbConfirmedDate";

    // Family Planning
    public static final String OBSERVATION_FAMILY_PLANNING = "familyPlanning";
    public static final String OCCUPATION = "occupation";
    public static final String CLIENT_TYPE = "clientType";
    public static final String POST_PARTUM = "postPartum";
    public static final String COMBINED_ORAL_CONTRACEPTIVE = "combinedOralContraceptive";
    public static final String PROGESTIN_ONLY_ORALS = "progestinOnlyOrals";
    public static final String MICROLUT_QUANTITY = "microlutQuantity";
    public static final String INJECTABLES = "injectables";
    public static final String IUCD = "iucd";
    public static final String IMPLANTS = "implants";
    public static final String CONDOMS = "condoms";
    public static final String EMERGENCY_CONTRACEPTIVE = "emergencyContraceptive";
    public static final String PERMANENT_METHOD = "permanentMethod";
    public static final String FAMILY_PLANNING_REVIEW = "FAMILY_PLANNING_REVIEW";
    public static final String OTHER_COMBINED_ORAL_CONTRACEPTIVE = "otherCombinedOralContraceptive";
    public static final String OTHER_IMPLANTS = "otherImplants";
    public static final String OTHER_INJECTABLES = "otherInjectables";
    public static final String OTHER_PERMANENT_METHOD = "otherPermanentMethod";
    public static final String OTHER_PROGESTIN_ONLY_ORALS = "otherProgestinOnlyOrals";
    public static final String KEY_CHILD_HAS_CONTACT_TRACING = "CHILD_HAS_CONTACT_TRACING";
    public static final String KEY_CHILD_PATIENT_ID = "CHILD_PATIENT_ID";
    public static final String KEY_CHILD_MEMBER_ID = "CHILD_MEMBER_ID";
    public static final String PATIENT_ANC_VISIT_NUMBER_VITAL_OBSERVATION_LIST_PARAMS = "Observation?identifier=%s|%s&code:text=%s&subject=%s" +
            "&status=preliminary";
    public static final String META_VALUE_PREGNANT = "pregnant";
    public static final String GET_RELATED_PERSONS = "RelatedPerson?active=true&_id=%s&_sort=-_lastUpdated&_count=%s&_revinclude=Patient:link";
    public static final String SIGN = "sign";
    public static final String OBSERVATION_EYE_CARE = "eyeCare";
    public static final String OBSERVATION_CATARACT = "cataract";
    public static final String CATARACT_VITALS = "cataractVitals";
    public static final String REASON = "reason";
    public static final String PSEUDOPHAGIA_POST_CATARACT_SURGERY = "pseudophakiaPostCataractSurgery";
    public static final String NCD_SERVICE_PROVIDED = "ncdServiceProvided";
    public static final String WHO_REFFERED_THIS_PERSON = "whoReferredThisPerson";      
    public static final String PATIENT_REFERRED_FOR_OPERATION = "patientReferredForOperation";
    public static final String OPERATION_NAME = "operationName";
    public static final String IS_BEFORE_DIABETES_DIAGNOSIS = "isBeforeDiabetesDiagnosis";
    public static final String IS_BEFORE_HTN_DIAGNOSIS = "isBeforeHtnDiagnosis";
    public static final String MEDICATION_FREQUENCY_BP = "medicationFrequencyBp";
    public static final String MEDICATION_FREQUENCY_BG = "medicationFrequencyBg";
    public static final String REFER_PLACE = "referPlace";
    public static final String STRING_TRUE = "true";

    /**
     * Vital observation types that must never be updated in place: once one of these Observations
     * already exists for a member (+pregnancy episode), {@code createValueObservation} always creates a
     * new Observation linked to the current encounter instead of overwriting the existing one. Every
     * other vital type keeps the original find-and-overwrite (upsert) behavior.
     */
    public static final List<String> ALWAYS_CREATE_NEW_OBSERVATION_TYPES = List.of(
            ANC_VISIT_NUMBER, PNC_VISIT_NUMBER,
            // ANC
            PREGNANCY_ANC_MEDICAL_REVIEW, WEIGHT, HEIGHT, BMI, BP, LAST_MENSTRUAL_PERIOD, ESTIMATED_DELIVERY_DATE,
            PREGNANCY_TEST, PREVIOUS_PREGNANCY_COMPLICATIONS, PREGNANT_WOMAN_EXISTING_ILLNESS,
            PREGNANT_WOMAN_ON_TREATMENT, HIGH_RISK_PREGNANT_WOMAN, GAPS_IN_ANC,
            // Pregnancy outcome (bridges ANC to PNC)
            DATE_OF_DELIVERY, IS_DELIVERY_AT_HOME, NO_OF_NEONATES, COMPLICATIONS_DURING_DELIVERY, TYPE_OF_ABORTION,
            // PNC
            PNC_MOTHER_MEDICAL_REVIEW, PNC_CHILD_MEDICAL_REVIEW, NEONATE_OUTCOME, NEONATE_DEATH_RECORDED_BY_PHU,
            PNC_CREATED_DATE, NEONATE_PATIENT_ID, GRAVIDA, PARITY, NUMBER_OF_LIVING_CHILDREN);

    // Nurse follow-up list filters
    public static final String CVD_RISK_VERY_LOW = "veryLow";
    public static final String CVD_RISK_LOW = "low";
    public static final String CVD_RISK_MODERATE = "moderate";
    public static final String CVD_RISK_HIGH = "high";
    public static final String CVD_RISK_VERY_HIGH = "veryHigh";
    public static final String DIAGNOSIS_TYPE_HYPERTENSION = "hypertension";
    public static final String DIAGNOSIS_TYPE_DIABETES = "diabetes";
    public static final String DIAGNOSIS_TYPE_BOTH = "both";
    public static final String HIGH_BP_REASON = "HIGH BP";
    public static final String HIGH_BG_REASON = "HIGH BG";
    public static final String BP_REASON_CODE = "BP";
    public static final String BG_REASON_CODE = "BG";
    public static final String REFERRED_SITE_CC = "CC";
    public static final String REFERRED_SITE_UHC = "UHC";
    public static final String COMMUNITY_CLINIC = "Community Clinic";
    public static final String UPAZILA_HEALTH_COMPLEX = "Upazila Health Complex";

    /** BP/glucose-derived risk labels for nurse follow-up (high / low / normal). */
    public static final String RISK_STATUS_INSUFFICIENT = "insufficient";
    public static final String RISK_STATUS_NORMAL = "normal";
    public static final String RISK_STATUS_OTHER = "other";
    public static final String RISK_STATUS_HIGH = CVD_RISK_HIGH;
    public static final String RISK_STATUS_LOW = CVD_RISK_LOW;

    /** Follow-up list patientType filter / response values (normalized). */
    public static final String PATIENT_TYPE_CONTROLLED = "controlled";
    public static final String PATIENT_TYPE_UNCONTROLLED = "uncontrolled";
    public static final String PATIENT_TYPE_RED_RISK = "redRisk";
    /** Values stamped on ncdmedicalreview Encounter via medical-review/create. */
    public static final String PATIENT_STATUS_CONTROLLED = "CONTROLLED";
    public static final String PATIENT_STATUS_UNCONTROLLED = "UN_CONTROLLED";
    public static final String PATIENT_STATUS_UNCONTROLLED_COMPACT = "UNCONTROLLED";

    /** Red Risk crisis last-reading thresholds (SBP ≥ 160 OR DBP ≥ 110 OR glucose ≥ 15). */
    public static final int RED_RISK_SBP_THRESHOLD = 160;
    public static final int RED_RISK_DBP_THRESHOLD = 110;
    public static final int RED_RISK_GLUCOSE_THRESHOLD = 15;
    /** CVD score must be strictly greater than this for the Missed Visit / LTF compound path. */
    public static final double RED_RISK_CVD_SCORE_THRESHOLD = 10;
    /** Minimum months since first/latest medical review for Red Risk compound path. */
    public static final int RED_RISK_MIN_MONTHS_IN_SYSTEM = THREE;
    public static final int RED_RISK_MIN_FOLLOW_UP_VISITS = 1;

    /** Controlled/Uncontrolled patientType thresholds, derived from the latest BP/BG reading by any user. */
    public static final int PATIENT_TYPE_SBP_THRESHOLD = 140;
    public static final int PATIENT_TYPE_DBP_THRESHOLD = 90;
    public static final double PATIENT_TYPE_FBS_THRESHOLD = 7.0;
    public static final double PATIENT_TYPE_RBS_THRESHOLD = 11.1;

    private Constants() {

    }
}
