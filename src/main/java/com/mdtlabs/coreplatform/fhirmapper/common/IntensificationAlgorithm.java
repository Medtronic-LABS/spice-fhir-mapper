package com.mdtlabs.coreplatform.fhirmapper.common;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.labtest.service.InvestigationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <p>
 *     This class used to calculate the intensification lab test based on the criteria.
 * <p/>
 *
 */
@Service
public class IntensificationAlgorithm {

    @Value("${app.labTestIntensificationList}")
    private String labTestIntensificationList;

    private final InvestigationService investigationService;

    public IntensificationAlgorithm(InvestigationService investigationService) {
        this.investigationService = investigationService;
    }


    /**
     * <p>
     * Get lab test details by request data.
     * </p>
     *
     * @param requestData - Contains request dto
     * @return {@link Map } - Contains the list of patient intensification lab test details.
     */
    public Map<String, List<LabTestDTO>> getIntensificationDetails(RequestDTO requestData) {
        if (Objects.isNull(requestData.getPatientReference())) {
            throw new DataNotAcceptableException(1009);
        }
        Map<String, List<LabTestDTO>> intensificationResult = new HashMap<>();
        List<String> labTestNames = Arrays.asList(labTestIntensificationList.split(Constants.COMMA));
        List<LabTestDTO> patientInvestigations = investigationService.getInvestigationByNames(requestData, labTestNames);
        validateAndRemoveInvestigations(patientInvestigations, Constants.HBA1C);
        validateAndRemoveInvestigations(patientInvestigations, Constants.LIPID_PROFILE);
        validateAndRemoveInvestigations(patientInvestigations, Constants.RENAL_FUNCTION_TEST);
        patientInvestigations.forEach(patientInvestigation -> validateIntensificationCriteria(patientInvestigation,
                intensificationResult));
        return intensificationResult;
    }

    /**
     * Validate the data by checking lab test date and return 3 records
     * @param patientLabTest - Contains the patient lab test information.
     * @param intensificationResult - Contains the list of intensification lab test details.
     */
    private void validateIntensificationCriteria(LabTestDTO patientLabTest, Map<String, List<LabTestDTO>> intensificationResult) {
        SimpleDateFormat formatter = new SimpleDateFormat(Constants.DATE_FORMAT_YYYY_MM_DD);
        String labTestName = patientLabTest.getTestName();
        try {
            Integer dateDiff = DateUtil.getCalendarDiff(formatter.parse(formatter.format(patientLabTest.getRecommendedOn())), formatter.parse(formatter.format(new Date()))) + 1;
            if (Objects.isNull(intensificationResult.get(labTestName))) {
                if (dateDiff >= Constants.INVESTIGATION_INTENSIFICATION_CRITERIA.get(labTestName)) {
                    intensificationResult.put(labTestName, new ArrayList<>(Arrays.asList(patientLabTest)));
                }
            } else if (intensificationResult.get(labTestName).size() < Constants.THREE) {
                intensificationResult.get(labTestName).add(patientLabTest);
            }
        } catch (ParseException e) {
            Logger.logError(e);
        }
    }

    /**
     * Remove the labTests if criteria does not match
     * @param patientInvestigations - Contains LabTests
     * @param labTestName - Name to check the criteria
     */
    private void validateAndRemoveInvestigations(List<LabTestDTO> patientInvestigations, String labTestName) {
        SimpleDateFormat formatter = new SimpleDateFormat(Constants.DATE_FORMAT_YYYY_MM_DD);
        long labTestCount = patientInvestigations.stream()
                .filter(patientInvestigation -> patientInvestigation.getTestName().equals(labTestName))
                .filter(patientInvestigation -> {
                    try {
                        return DateUtil.getCalendarDiff(formatter.parse(formatter.format(patientInvestigation.getRecommendedOn())),
                                formatter.parse(formatter.format(new Date()))) + 1 < Constants.INVESTIGATION_INTENSIFICATION_CRITERIA.get(labTestName);
                    } catch (ParseException e) {
                        Logger.logError(e);
                    }
                    return false;
                })
                .count();
        if(labTestCount > 0) {
            patientInvestigations.removeIf(patientInvestigation -> patientInvestigation.getTestName().equals(labTestName));
        }
    }


}
