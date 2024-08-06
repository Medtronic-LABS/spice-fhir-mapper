package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;


/**
 * <p>
 * Common utils for data validation etc.
 * </p>
 *
 * @author JohnKennedy A created on Aug 05, 2024
 */
@Component
public class CommonUtils {

    public static String gestationalAge(Integer age) {
        return switch (age) {
            case 34, 35, 36 -> Constants.LATE_PRETERM;
            case 32, 33 -> Constants.MODERATE_PRETERM;
            case 28, 29, 30, 31 -> Constants.VERY_PRETERM;
            default -> {
                if (age < 28) yield Constants.EXTREMELY_PRETERM;
                if (age >= 37 && age <= 38) yield Constants.EARLY_TERM;
                if (age >= 39 && age <= 40) yield Constants.FULL_TERM;
                if (age == 41) yield Constants.LATE_TERM;
                if (age >= 42) yield Constants.POST_TERM;
                yield null;
            }
        };
    }

    public static String birthWeight(Double kg) {
        Integer grams = (int) (kg * 1000);
        return switch (grams) {
            case Integer g when g < 1000 -> Constants.LBW;
            case Integer g when g < 1500 -> Constants.VLBW;
            case Integer g when g < 2500 -> Constants.ELBW;
            case Integer g when g >= 2500 && g <= 4000 -> Constants.NBW;
            case Integer g when g > 4000 -> Constants.HBW;
            default -> null;
        };
    }
}
