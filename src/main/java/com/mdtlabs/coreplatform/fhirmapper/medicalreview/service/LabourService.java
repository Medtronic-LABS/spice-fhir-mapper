package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.MotherNeonateDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NeonateDTO;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Service interface for handling labor and delivery related operations.
 *
 * @author Nanthinee sugumar created on April 25, 2024
 */
public interface LabourService {

    /**
     * Creates medical reviews for both mother and neonate as part of the labor process.
     *
     * @param requestDTO The DTO containing data about the mother and neonate.
     * @return The DTO representing the result after creating medical reviews.
     */
    MotherNeonateDTO createLabourMotherAndNeonateMedicalReview(@RequestBody MotherNeonateDTO requestDTO);

    NeonateDTO getNeonateDetails(String id);
}
