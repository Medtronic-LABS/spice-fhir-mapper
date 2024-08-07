package com.mdtlabs.coreplatform.fhirmapper.common.constants;

import java.util.Map;

/**
 * <p>
 *   This meta code constants class contains keys to
 *   get meta code details from database
 * </p>
 *
 * @author Gokul
 * @version 1.0
 * @since 2024-08-12
 */
public class MetaCodeConstants {
    public static final String LAST_MEAL_TIME_KEY = "timeOfLastMeal";
    public static final String DIASTOLIC_BLOOD_PRESSURE = "Diastolic Blood Pressure";
    public static final String SYSTOLIC_BLOOD_PRESSURE = "Systolic Blood Pressure";
    public static final String DIASTOLIC_BLOOD_PRESSURE_KEY = "diastolicBloodPressure";
    public static final String SYSTOLIC_BLOOD_PRESSURE_KEY = "systolicBloodPressure";
    public static final String AVERAGE_DIASTOLIC_BLOOD_PRESSURE = "Average Diastolic Blood Pressure";
    public static final String AVERAGE_SYSTOLIC_BLOOD_PRESSURE = "Average Systolic Blood Pressure";
    public static final String SUICIDAL_SCREENER = "Suicide Screener";
    public static final String SUBSTANCE_ABUSE = "Substance Abuse";
    public static final String SUICIDAL_SCREENER_KEY = "suicideScreener";
    public static final String SUBSTANCE_ABUSE_KEY = "substanceAbuse";
    public static final String PULSE = "Pulse";
    public static final String PULSE_KEY = "pulse";
    public static final String BLOOD_GLUCOSE = "bloodGlucose";

    //Diabetes symptoms
    public static final String FREQUENT_URINATION = "Frequent urination";
    public static final String EXCESSIVE_THIRST = "Excessive thirst";
    public static final String SIGNIFICANT_HUNGER = "Significant hunger";
    public static final String SLOW_HEALING_OR_INFECTED_FOOT_WOUND = "Slow healing or infected foot wound";
    public static final String FOOT_NUMBNESS_TINGLING_AND_OR_PAIN = "Foot numbness, tingling, and/ or pain";
    public static final String SIGNIFICANT_FATIGUE_OR_WEAKNESS = "Significant fatigue or weakness";
    public static final String UNPLANNED_WEIGHT_LOSS = "Unplanned weight loss";
    public static final String NO_SYMPTOMS = "No symptoms";
    public static final String OTHER = "Other";

    //Diabetes symptom keys
    public static final String FREQUENT_URINATION_KEY = "frequentUrination";
    public static final String EXCESSIVE_THIRST_KEY = "excessiveThirst";
    public static final String SIGNIFICANT_HUNGER_KEY = "significantHunger";
    public static final String SLOW_HEALING_OR_INFECTED_FOOT_WOUND_KEY = "slowHealingOrInfectedFootWound";
    public static final String FOOT_NUMBNESS_TINGLING_AND_OR_PAIN_KEY = "footNumbnessTinglingAndOrPain";
    public static final String SIGNIFICANT_FATIGUE_OR_WEAKNESS_KEY = "significantFatigueOrWeakness";
    public static final String UNPLANNED_WEIGHT_LOSS_KEY = "unplannedWeightLoss";
    public static final String NO_SYMPTOMS_KEY = "noSymptoms";
    public static final String OTHER_KEY = "other";


    // mental health
    public static final String FEELING_NERVOUS_ANXIOUS_OR_ON_EDGE = "Feeling nervous, anxious or on edge?";
    public static final String NOT_BEING_ABLE_TO_STOP_OR_CONTROL_WORRYING = "Not being able to stop or control worrying?";
    public static final String LITTLE_INTEREST_OR_PLEASURE_IN_DOING_THINGS = "Little interest or pleasure in doing things?";
    public static final String FEELING_DOWN_DEPRESSED_OR_HOPELESS = "Feeling down, depressed or hopeless?";

    public static final Map<String, String> MENTAL_QUESTION_CODE_MAP = Map.of(
            FEELING_NERVOUS_ANXIOUS_OR_ON_EDGE, "48694002",
            NOT_BEING_ABLE_TO_STOP_OR_CONTROL_WORRYING, "79015004",
            LITTLE_INTEREST_OR_PLEASURE_IN_DOING_THINGS, "28669007",
            FEELING_DOWN_DEPRESSED_OR_HOPELESS, "35489007"
    );

    public static final String HAVE_YOU_BEEN_DIAGNOSED_WITH_HIGH_BLOOD_PRESSURE_BEFORE =
            "haveYouBeenDiagnosedWithHighBloodPressureOrHypertensionBefore";

    public static final String HAVE_YOU_BEEN_DIAGNOSED_WITH_HIGH_BLOOD_SUGAR_BEFORE_KEY =
            "Have you been diagnosed with High Blood Sugar or Diabetes before?";

    public static final String HEIGHT_KEY = "height";
    public static final String WEIGHT_KEY = "weight";
    public static final String REGULAR_SMOKER_KEY = "areYouaRegularSmokerOrHaveYouBeenaRegularSmokerInThePast12Months";
    public static final String BMI_KEY = "bmi";

}
