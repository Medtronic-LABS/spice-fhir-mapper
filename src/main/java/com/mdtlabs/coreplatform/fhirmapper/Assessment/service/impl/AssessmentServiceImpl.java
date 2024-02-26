package com.mdtlabs.coreplatform.fhirmapper.Assessment.service.impl;

import java.util.List;
import java.util.Objects;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Quantity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.fhirmapper.Assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ICCMDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;

/**
 * <p>
 * This class is a service class to perform operation on Assessment
 * operations.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Feb 05, 2024
 */
@Service
public class AssessmentServiceImpl implements AssessmentService {

    @Autowired
    FhirAssessmentMapper fhirAssessmentMapper;

    @Autowired
    FhirUtils fhirUtils;

    @Autowired
    RestApiUtil restApiUtil;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    @Override
    public ResponseEntity<FhirResponseDTO> createAssessment(AssessmentDTO assessmentDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String uuid = fhirUtils.getUniqueId();

        //Create Patient
        String patientReference = Constants.FHIR_RESOURCE_PATIENT + Constants.BACK_SLASH + assessmentDTO.getPatient().getId();
        if (Objects.isNull(assessmentDTO.getPatient().getId()) && assessmentDTO.isReferred()) {
            patientReference = createPatient(assessmentDTO.getPatient(), bundle);
        }

        //Create Encounter
        assessmentDTO.setId(Constants.FHIR_RESOURCE_ENCOUNTER + Constants.BACK_SLASH + Constants.FHIR_BASE_URL + uuid);
        Encounter encounter = fhirAssessmentMapper.setEncounter(new Encounter(), assessmentDTO, assessmentDTO.getAssessmentType());
        fhirUtils.setBundle(assessmentDTO.getId(), Constants.FHIR_BASE_URL + uuid, Bundle.HTTPVerb.POST, encounter, bundle);
        assessmentDTO.getPatient().setFhirUrl(patientReference);

        if (assessmentDTO.isIccmAssessment()) {
            createIccmAssessment(assessmentDTO, bundle);
        }
        return restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
    }

    /**
     * Create ICCM assessment for a patient
     *
     * @param assessmentDTO assessment Object
     * @param bundle        Bundle Object
     */
    public void createIccmAssessment(AssessmentDTO assessmentDTO, Bundle bundle) {

        ICCMDTO iccmdto = assessmentDTO.getIccm();

        //createObservation for generalDangerSigns
        createObservation(assessmentDTO, Constants.VOMITING, iccmdto.getIsVomiting(), Constants.GENERAL_DANGER_SIGNS, bundle);
        createObservation(assessmentDTO, Constants.BREASTFEED, iccmdto.getIsBreastfeed(), Constants.GENERAL_DANGER_SIGNS, bundle);
        createObservation(assessmentDTO, Constants.UNUSUAL_SLEEPY, iccmdto.getIsUnusualSleepy(), Constants.GENERAL_DANGER_SIGNS, bundle);
        createObservation(assessmentDTO, Constants.CONVULSION, iccmdto.getIsConvulsionPastFewDays(), Constants.GENERAL_DANGER_SIGNS, bundle);

        //createObservation for NutritionalStatus
        createObservation(assessmentDTO, Constants.OEDEMA_OF_BOTH_FEET, iccmdto.getHasOedemaOfBothFeet(),
                Constants.NUTRITIONAL_STATUS, bundle);
        createObservation(assessmentDTO, Constants.MUAC_CODE, Constants.NUTRITIONAL_STATUS, iccmdto.getMuacCode(), bundle);

        if (Boolean.TRUE.equals(iccmdto.getHasDiarrhoea())) {
            createDiarrhoea(assessmentDTO, bundle);
        }

        if (Boolean.TRUE.equals(iccmdto.getHasFever())) {
            createFever(assessmentDTO, bundle);
        }

        if (Boolean.TRUE.equals(iccmdto.getHasCough())) {
            createCough(assessmentDTO, bundle);
        }
    }

    /**
     * Create New patient in FHIR
     *
     * @param patientDTO patientDTO Details
     * @param bundle Bundle Object
     * @return String Patient Reference
     */
    public String createPatient(PatientDTO patientDTO, Bundle bundle) {
        String uuid = fhirUtils.getUniqueId();
        String fullUrl = Constants.FHIR_BASE_URL + uuid;
        String url = Constants.FHIR_RESOURCE_PATIENT + Constants.BACK_SLASH + Constants.FHIR_BASE_URL + uuid;
        Patient patient = fhirAssessmentMapper.setPatient(new Patient(), patientDTO);
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, patient, bundle);
        return url;
    }

    /**
     * Create Observation for yes or no questions
     *
     * @param assessmentDTO  Assessment Details
     * @param name QuestionName
     * @param value answer value
     * @param idenetifier observation unique value
     * @param bundle  Bundle Object
     */
    public void createObservation(AssessmentDTO assessmentDTO, String name, boolean value, String idenetifier, Bundle bundle) {
        String uuid = fhirUtils.getUniqueId();
        String fullUrl = Constants.FHIR_BASE_URL + uuid;
        String url = Constants.FHIR_RESOURCE_ORSERVATION + Constants.BACK_SLASH + Constants.FHIR_BASE_URL + uuid;
        Observation observation = fhirAssessmentMapper.setObservation(assessmentDTO.getId(), null, List.of(name), value, idenetifier, null);
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle);
    }

    /**
     * Create Observation for String answer questions
     *
     * @param assessmentDTO  Assessment Details
     * @param name QuestionName
     * @param idenetifier unique value
     * @param valueString answer value
     * @param bundle    Bundle Object with observation
     */
    public void createObservation(AssessmentDTO assessmentDTO, String name, String idenetifier, String valueString, Bundle bundle) {
        String uuid = fhirUtils.getUniqueId();
        String fullUrl = Constants.FHIR_BASE_URL + uuid;
        String url = Constants.FHIR_RESOURCE_ORSERVATION + Constants.BACK_SLASH + Constants.FHIR_BASE_URL + uuid;
        Observation observation = fhirAssessmentMapper.setObservation(assessmentDTO.getId(),null, List.of(name),
                Boolean.TRUE, idenetifier, valueString);
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle);
    }

    /**
     * Create Observation For Diarrhoea
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    public void createDiarrhoea(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmdto = assessmentDTO.getIccm();

        createObservation(assessmentDTO, Constants.BLOODY_DIARRHOEA, iccmdto.getDiarrhoea().getIsDiarrhoea(), Constants.DIARRHOEA, bundle);
        createObservation(assessmentDTO, Constants.ZINC, Constants.DIARRHOEA, iccmdto.getDiarrhoea().getZincDispensedStatus(), bundle);
        createObservation(assessmentDTO, Constants.ORS, Constants.DIARRHOEA, iccmdto.getDiarrhoea().getOrsDispensedStatus(), bundle);

        //No of days set in Quantity
        String uuid = fhirUtils.getUniqueId();
        Observation daysObservation = fhirAssessmentMapper.setObservation(assessmentDTO.getId(), null, List.of(Constants.NO_OF_DAYS_OF_DIARRHOEA), true, Constants.DIARRHOEA, null);
        fhirAssessmentMapper.setQuantityToObservation(daysObservation, null, iccmdto.getDiarrhoea().getNumberOfDaysDiarrhoea());
        fhirUtils.setBundle(Constants.FHIR_RESOURCE_ORSERVATION + Constants.BACK_SLASH
                + uuid, Constants.FHIR_BASE_URL + uuid,  Bundle.HTTPVerb.POST, daysObservation, bundle);

        //Add signs
        String uuidSigns = fhirUtils.getUniqueId();
        Observation signsObservation = fhirAssessmentMapper.setObservation(assessmentDTO.getId(), null, iccmdto.getDiarrhoea().getSings(), true, Constants.DIARRHOEA, Constants.SIGNS);
        fhirUtils.setBundle(Constants.FHIR_RESOURCE_ORSERVATION + Constants.BACK_SLASH
                + uuidSigns, Constants.FHIR_BASE_URL + uuidSigns, Bundle.HTTPVerb.POST, signsObservation, bundle);
    }

    /**
     * Create Observation For Fever
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    public void createFever(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmdto = assessmentDTO.getIccm();
        //No fo days set in Quantity
        String uuidDays = fhirUtils.getUniqueId();
        Observation daysObservation = fhirAssessmentMapper.setObservation(assessmentDTO.getId(), null, List.of(Constants.NO_OF_DAYS_OF_FEVER), true, Constants.FEVER, null);
        fhirAssessmentMapper.setQuantityToObservation(daysObservation, null, iccmdto.getFever().getNoOfDaysOfFever());
        fhirUtils.setBundle( Constants.FHIR_RESOURCE_ORSERVATION + Constants.BACK_SLASH
                + Constants.FHIR_BASE_URL + uuidDays,Constants.FHIR_BASE_URL + uuidDays, Bundle.HTTPVerb.POST, daysObservation, bundle);

        createObservation(assessmentDTO, Constants.RDT_TEST, Constants.FEVER, iccmdto.getFever().getRdtTest(), bundle);
        createObservation(assessmentDTO, Constants.ACT, Constants.FEVER, iccmdto.getFever().getAct(), bundle);

        String uuidTemp = fhirUtils.getUniqueId();
        Quantity quantityMap = new Quantity();
        quantityMap.setValue(iccmdto.getFever().getTemperature());
        quantityMap.setSystem(Constants.TEMPERATURE_SYSTEM);
        quantityMap.setUnit(Constants.TEMPERATURE_UNIT);
        quantityMap.setCode(Constants.TEMPERATURE_CODE);
        Observation tempObservation = fhirAssessmentMapper.setObservation(assessmentDTO.getId(), null, List.of(Constants.TEMPERATURE), true, Constants.FEVER, null);
        fhirAssessmentMapper.setQuantityToObservation(tempObservation, quantityMap, null);
        fhirUtils.setBundle( Constants.FHIR_RESOURCE_ORSERVATION + Constants.BACK_SLASH
                + Constants.FHIR_BASE_URL + uuidTemp, Constants.FHIR_BASE_URL + uuidTemp, Bundle.HTTPVerb.POST, daysObservation, bundle);
    }

    /**
     * Create Observation For Cough
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    public void createCough(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmdto = assessmentDTO.getIccm();

        //No fo days set in Quantity
        String uuidDays = fhirUtils.getUniqueId();
        Observation daysObservation = fhirAssessmentMapper.setObservation(assessmentDTO.getId(), null, List.of(Constants.NO_OF_DAYS_OF_COUGH), true, Constants.COUGH, null);
        fhirAssessmentMapper.setQuantityToObservation(daysObservation, null, iccmdto.getCough().getNoOfDaysOfCough());
        fhirUtils.setBundle(Constants.FHIR_RESOURCE_ORSERVATION + Constants.BACK_SLASH
                + Constants.FHIR_BASE_URL + uuidDays, Constants.FHIR_BASE_URL + uuidDays,  Bundle.HTTPVerb.POST, daysObservation, bundle);

        createObservation(assessmentDTO, Constants.AMOXICILLIN, Constants.COUGH, iccmdto.getCough().getAmoxicillin(), bundle);
        createObservation(assessmentDTO, Constants.CHEST_DRAWING, iccmdto.getCough().getChestInDrawing(), Constants.COUGH, bundle);

        String uuidMinute = fhirUtils.getUniqueId();
        Observation minuteObservation = fhirAssessmentMapper.setObservation(assessmentDTO.getId(), null, List.of(Constants.BREATH_PER_MINUTE), true, Constants.COUGH, null);
        fhirAssessmentMapper.setQuantityToObservation(minuteObservation, null, iccmdto.getCough().getBreathPerMinute());
        fhirUtils.setBundle(Constants.FHIR_RESOURCE_ORSERVATION + Constants.BACK_SLASH
                + Constants.FHIR_BASE_URL + uuidMinute, Constants.FHIR_BASE_URL + uuidMinute, Bundle.HTTPVerb.POST, daysObservation, bundle);
    }
    
    /**
	 * <p>
	 * To create observation for the yes or no questions.
	 * </p>
	 *
	 * @param assessmentDTO
	 * @param bundle
	 * @param name
	 * @param value
	 * @param patientRef
	 * @param encounterRef
	 */
	private void createObservationForQuestions(AssessmentDTO assessmentDTO, Bundle bundle, String name, boolean value,
			String patientRef, String encounterRef) {
		String uuid = fhirUtils.getUniqueId();
		String fullUrl = Constants.FHIR_BASE_URL + uuid.toString();
		String url = Constants.FHIR_RESOURCE_ORSERVATION + Constants.BACK_SLASH + uuid;
		Observation observation = fhirAssessmentMapper.setObservation(encounterRef, patientRef, List.of(name), value, null,
				null);
		fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle);
	}

	@Override
	public ResponseEntity<FhirResponseDTO> createTB(AssessmentDTO assessmentDTO) {
		Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
		String uuid = fhirUtils.getUniqueId();
		String patientReference = "";
		if (Objects.isNull(assessmentDTO.getPatient().getId())) {
			patientReference = createPatient(assessmentDTO.getPatient(), bundle);
		} else {
			patientReference = Constants.FHIR_RESOURCE_PATIENT + Constants.BACK_SLASH
					+ assessmentDTO.getPatient().getId();
		}
		assessmentDTO.getPatient().setFhirUrl(patientReference);
		Encounter encounter = fhirAssessmentMapper.setEncounter(new Encounter(), assessmentDTO, assessmentDTO.getAssessmentType());
		String encounterReference = Constants.FHIR_RESOURCE_ENCOUNTER + Constants.BACK_SLASH + Constants.FHIR_BASE_URL
				+ uuid;
		fhirUtils.setBundle(encounterReference, (Constants.FHIR_BASE_URL + uuid), Bundle.HTTPVerb.POST,
				encounter, bundle);

		createObservationForQuestions(assessmentDTO, bundle, Constants.HAS_COUGH, assessmentDTO.getTb().isHasCough(),
				patientReference, encounterReference);
		createObservationForQuestions(assessmentDTO, bundle, Constants.COUGH_LASTED_THAN_2_WEEKS,
				assessmentDTO.getTb().isCoughLastedThan2Weeks(), patientReference, encounterReference);
		createObservationForQuestions(assessmentDTO, bundle, Constants.DRENCHING_SWEATS,
				assessmentDTO.getTb().isDrenchingSweats(), patientReference, encounterReference);
		createObservationForQuestions(assessmentDTO, bundle, Constants.HAS_FEVER, assessmentDTO.getTb().isHasFever(),
				patientReference, encounterReference);
		createObservationForQuestions(assessmentDTO, bundle, Constants.WEIGHT_LOSS,
				assessmentDTO.getTb().isWeightLoss(), patientReference, encounterReference);
		ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
				restApiUtil.constructRequestEntity(bundle));
		return responseEntity;
	}
}
