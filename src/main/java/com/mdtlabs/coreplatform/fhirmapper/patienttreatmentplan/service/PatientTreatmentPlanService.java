package com.mdtlabs.coreplatform.fhirmapper.patienttreatmentplan.service;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.TreatmentPlanDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.TreatmentPlanResponseDTO;

/**
 * <p>
 * This interface is a service to perform operation on Patient treatmentplan.
 * </p>
 *
 * @author Karthick M created on Aug 14, 2024
 */
public interface PatientTreatmentPlanService {
    
    /**
	 * This function Creates and updates patients treatment plan details.
	 * 
	 * @param treatmentplan request
	 * @return TreatmentPlanResponseDTO 
	 */
    TreatmentPlanResponseDTO createOrUpdateTreatmentPlan(TreatmentPlanDTO treatmentplan);

    /**
	 * This method is used to get patient treatment plan details.
	 *
	 * @param RequestDTO - request
	 * @return PatientTreatmentPlan - entity
	 */
	TreatmentPlanResponseDTO getPatientTreatmentPlanDetails(RequestDTO request);

    /**
	 * Updates the patient treatment plan data.
	 *
	 * @param patientTreatmentPlan - entity
	 * @return boolean - true or false
	 */
	void updateTreatmentPlanData(TreatmentPlanDTO treatmentPlan);
    
}
