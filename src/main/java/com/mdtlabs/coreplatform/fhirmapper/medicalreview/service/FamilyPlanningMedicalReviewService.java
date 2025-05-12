package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service;

import java.util.Map;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.FamilyPlanningContraceptiveDTO;

/**
 * Interface for family planning service operations.
 * <p>
 * Defines the contract for services handling family planning operations. It includes creating and retrieving family planning records,
 * </p>
 *
 * @author Ragul Venkatesan
 * Created on May 12, 2025.
 */
public interface FamilyPlanningMedicalReviewService {

    /**
     * Creates family planning medical Review
     *
     * @param familyPlanningContraceptiveDTO - contains family planning details
     * @return        - Returns family planning details.
     */
    Map<String, String> createFamilyPlanningMedicalReview(FamilyPlanningContraceptiveDTO familyPlanningContraceptiveDTO);

    /**
     * Retrieve family planning details
     *
     * @param familyPlanningContraceptiveDTO - Request params to fetch data.
     * @return        - Returns family planning details.
     */
    FamilyPlanningContraceptiveDTO getFamilyPlanningDetails(FamilyPlanningContraceptiveDTO familyPlanningContraceptiveDTO);

}
