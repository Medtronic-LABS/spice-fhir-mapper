package com.mdtlabs.coreplatform.fhirmapper.glucoselog.service;


import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientGlucoseLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;

/**
 * This is an interface to perform any actions in glucose log related entities.
 *
 * @since Sep 05, 2024
 * @author Tamilmani
 */
public interface GlucoseLogService {

	/**
	 * Gets patient glucose log dto with symptoms.
	 *
	 * @param requestData - request dto
	 * @return PatientGlucoseLogDto - patient glucose log dto
	 */
	PatientGlucoseLogDTO getPatientGlucoseLogsWithSymptoms(RequestDTO requestData);
}
