package com.mdtlabs.coreplatform.fhirmapper.Assessment.service.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.Assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirCodeDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ICCMDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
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
        String patientReference = StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT, Constants.BACK_SLASH,
                assessmentDTO.getPatient().getId());
        if (Objects.isNull(assessmentDTO.getPatient().getId()) && assessmentDTO.isReferred()) {
            patientReference = createPatient(assessmentDTO.getPatient(), bundle, assessmentDTO.getProvenanceDTO());
        }
        assessmentDTO.getPatient().setFhirUrl(patientReference);

        //Create Encounter
        assessmentDTO.setId(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER, Constants.BACK_SLASH,
                Constants.FHIR_BASE_URL, uuid));
        Encounter encounter = fhirAssessmentMapper.setEncounter(new Encounter(), assessmentDTO, assessmentDTO.getAssessmentType());
        fhirUtils.setBundle(assessmentDTO.getId(), StringUtil.concatString(Constants.FHIR_BASE_URL, uuid), Bundle.HTTPVerb.POST,
                encounter, bundle, assessmentDTO.getProvenanceDTO());
        if (Constants.ICCM.equals(assessmentDTO.getAssessmentType())) {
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
        createObservation(assessmentDTO, Constants.OEDEMA_OF_BOTH_FEET, iccmdto.getHasOedemaOfBothFeet(), Constants.NUTRITIONAL_STATUS, bundle);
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
    public String createPatient(PatientDTO patientDTO, Bundle bundle, ProvenanceDTO provenanceDTO) {
        validatePatient(patientDTO);
        String url = StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT, Constants.BACK_SLASH);
        if (!Objects.isNull(patientDTO.getId())) {
            url = StringUtil.concatString(url, patientDTO.getId());
        } else {
            String uuid = fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            url = StringUtil.concatString(url, Constants.FHIR_BASE_URL, uuid);
            Patient patient = fhirAssessmentMapper.setPatient(new Patient(), patientDTO);
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, patient, bundle, provenanceDTO);
        }
        return url;
    }

    /**
     * Get Patient and validate and set FHIRId.
     *
     * @param patientDTO patient Details
     */
    private void validatePatient(PatientDTO patientDTO) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        Bundle bundle =  client.search().forResource(Patient.class)
                .where(Patient.IDENTIFIER.exactly().systemAndValues(Constants.FHIR_PATIENT_ID_CODE, patientDTO.getPatientId()))
                .returnBundle(Bundle.class).execute();
        if (!bundle.getEntry().isEmpty()) {
            bundle.getEntry().forEach(entry -> {
                Patient patient = (Patient) entry.getResource();
                patientDTO.setId(fhirUtils.getIdFromReference(StringUtil.concatString(Constants.BACK_SLASH, Constants.FHIR_RESOURCE_PATIENT,
                                Constants.FHIR_PATIENT_ID_REGEX), patient.getId()));
            });
        }
    }

    /**
     * Create Observation for yes or no questions
     *
     * @param assessmentDTO  Assessment Details
     * @param name QuestionName
     * @param value answer value
     * @param identifier observation unique value
     * @param bundle  Bundle Object
     */
    public void createObservation(AssessmentDTO assessmentDTO, String name, Boolean value, String identifier, Bundle bundle) {
        if (!Objects.isNull(value)) {
            String uuid = fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            String url = StringUtil.concatString(Constants.FHIR_RESOURCE_ORSERVATION, Constants.BACK_SLASH, Constants.FHIR_BASE_URL, uuid);
            Observation observation = fhirAssessmentMapper.setObservation(assessmentDTO, name, value, identifier, null);
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle, assessmentDTO.getProvenanceDTO());
        }
    }

    /**
     * Create Observation for String answer questions
     *
     * @param assessmentDTO  Assessment Details
     * @param name QuestionName
     * @param identifier unique value
     * @param valueString answer value
     * @param bundle    Bundle Object with observation
     */
    private void createObservation(AssessmentDTO assessmentDTO, String name, String identifier, String valueString, Bundle bundle) {
        if (!Objects.isNull(valueString)) {
            String uuid = fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            String url = StringUtil.concatString(Constants.FHIR_RESOURCE_ORSERVATION, Constants.BACK_SLASH, Constants.FHIR_BASE_URL, uuid);
            Observation observation = fhirAssessmentMapper.setObservation(assessmentDTO, name,
                    Boolean.TRUE, identifier, valueString);
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle, assessmentDTO.getProvenanceDTO());
        }
    }

    /**
     * Create Observation For Diarrhoea
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    public void createDiarrhoea(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmdto = assessmentDTO.getIccm();
        Map<String, FhirCodeDTO> codes = new HashMap<>();
        String uuidDiarrhoea = fhirUtils.getUniqueId();
        String fullUrlDiarrhoea = StringUtil.concatString(Constants.FHIR_BASE_URL, uuidDiarrhoea);
        String urlDiarrhoea = StringUtil.concatString(Constants.FHIR_RESOURCE_ORSERVATION,
                Constants.BACK_SLASH, Constants.FHIR_BASE_URL, uuidDiarrhoea);
        Observation observationDiarrhoea = new Observation();
        observationDiarrhoea.addIdentifier().setSystem(Constants.FHIR_OBSERVATION_ID_CODE).setValue(Constants.DIARRHOEA);
        observationDiarrhoea.setStatus(Observation.ObservationStatus.PRELIMINARY);

        if (assessmentDTO.isReferred()) {
            observationDiarrhoea.setSubject(new Reference(assessmentDTO.getPatient().getFhirUrl()));
        } else {
            observationDiarrhoea.addPerformer(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_RELEATEDPERSON,
                    Constants.BACK_SLASH, assessmentDTO.getPatient().getMemberId())));
        }

        observationDiarrhoea.setEncounter(new Reference(assessmentDTO.getId()));
        fhirAssessmentMapper.createObservationComponent(iccmdto.getDiarrhoea().getIsDiarrhoea(),
                Constants.BLOODY_DIARRHOEA, observationDiarrhoea.getComponent(), codes);
        fhirAssessmentMapper.setQuantityToObservation(observationDiarrhoea, new Quantity(iccmdto.getDiarrhoea().getNumberOfDaysDiarrhoea()),
                Constants.NO_OF_DAYS_OF_DIARRHOEA, List.of());
        observationDiarrhoea.addBasedOn(new Reference(createMedicationRequest(bundle, Constants.ZINC, assessmentDTO)));
        observationDiarrhoea.addBasedOn(new Reference(createMedicationRequest(bundle, Constants.ORS, assessmentDTO)));

        if (!Objects.isNull(iccmdto.getDiarrhoea().getSigns())) {
            String uuidSign = fhirUtils.getUniqueId();
            Observation observation = new Observation();
            observation.addIdentifier().setSystem(Constants.FHIR_OBSERVATION_ID_CODE).setValue(Constants.SIGNS);
            observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
            observation.setEncounter(new Reference(assessmentDTO.getId()));

            iccmdto.getDiarrhoea().getSigns().forEach(sign -> {
                fhirAssessmentMapper.createObservationComponent(Boolean.TRUE, sign, observation.getComponent(), codes);
            });
            fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_ORSERVATION, Constants.BACK_SLASH,
                            Constants.FHIR_BASE_URL, uuidSign),
                    StringUtil.concatString(Constants.FHIR_BASE_URL, uuidSign),
                    Bundle.HTTPVerb.POST,
                    observation,
                    bundle,
                    assessmentDTO.getProvenanceDTO());
            observationDiarrhoea.addBasedOn(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_ORSERVATION,
                    Constants.BACK_SLASH, Constants.FHIR_BASE_URL, uuidSign)));
        }
        fhirUtils.setBundle(urlDiarrhoea, fullUrlDiarrhoea, Bundle.HTTPVerb.POST, observationDiarrhoea, bundle,
                assessmentDTO.getProvenanceDTO());
    }


    /**
     * Create Medication Request for the patient
     *
     * @param bundle Bundle Object
     * @param name Medication Name
     * @param assessmentDTO Assessment Details
     * @return String medicationRequest reference
     */
    private String createMedicationRequest(Bundle bundle, String name, AssessmentDTO assessmentDTO) {
        String uuidMedication = fhirUtils.getUniqueId();
        MedicationRequest medicationRequest = fhirAssessmentMapper.setMedicationRequest(assessmentDTO, name, List.of());
        String medicationUrl = StringUtil.concatString(Constants.FHIR_RESOURCE_MEDICATION_REQUEST, Constants.BACK_SLASH,
                Constants.FHIR_BASE_URL, uuidMedication);
        String fullMedicationUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuidMedication);
        fhirUtils.setBundle(medicationUrl, fullMedicationUrl, Bundle.HTTPVerb.POST, medicationRequest, bundle,
                assessmentDTO.getProvenanceDTO());
        return medicationUrl;
    }


    /**
     * create DiagnosticReport for patient
     *
     * @param bundle Bundle Object
     * @param name Diagnosis Name
     * @param assessmentDTO AssessmentDetails
     * @param result Diagnosis Result
     * @param reference Observation Reference
     */
    private void createDiagnosticReport(Bundle bundle, String name, AssessmentDTO assessmentDTO, String result, String reference) {
        String uuid = fhirUtils.getUniqueId();
        DiagnosticReport diagnosticReport = fhirAssessmentMapper.mapDiagnosticReport(name, assessmentDTO, result, reference);
        String diagnosticReportUrl = StringUtil.concatString(Constants.FHIR_RESOURCE_DIAGNOSTIC_REPORT, Constants.BACK_SLASH,
                Constants.FHIR_BASE_URL, uuid);
        String fullDiagnosticReportUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        fhirUtils.setBundle(diagnosticReportUrl, fullDiagnosticReportUrl, Bundle.HTTPVerb.POST, diagnosticReport, bundle,
                assessmentDTO.getProvenanceDTO());
    }


    /**
     * Create Observation For Fever
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    public void createFever(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmdto = assessmentDTO.getIccm();
        String uuid = fhirUtils.getUniqueId();

        Observation observationFever = new Observation();
        observationFever.addIdentifier().setSystem(Constants.FHIR_OBSERVATION_ID_CODE).setValue(Constants.FEVER);
        observationFever.setStatus(Observation.ObservationStatus.PRELIMINARY);
        observationFever.setEncounter(new Reference(assessmentDTO.getId()));

        if (assessmentDTO.isReferred()) {
            observationFever.setSubject(new Reference(assessmentDTO.getPatient().getFhirUrl()));
        } else {
            observationFever.addPerformer(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_RELEATEDPERSON,
                    Constants.BACK_SLASH, assessmentDTO.getPatient().getMemberId())));
        }

        createDiagnosticReport(bundle, Constants.RDT_TEST, assessmentDTO, iccmdto.getFever().getRdtTest(),
                StringUtil.concatString(Constants.FHIR_RESOURCE_ORSERVATION, Constants.BACK_SLASH, Constants.FHIR_BASE_URL, uuid));

        fhirAssessmentMapper.setQuantityToObservation(observationFever, new Quantity(iccmdto.getFever().getNoOfDaysOfFever()),
                Constants.NO_OF_DAYS_OF_FEVER, List.of());
        observationFever.addBasedOn(new Reference(createMedicationRequest(bundle, Constants.ACT, assessmentDTO)));

        Quantity quantityMap = new Quantity();
        quantityMap.setValue(iccmdto.getFever().getTemperature());
        quantityMap.setSystem(Constants.TEMPERATURE_SYSTEM);
        quantityMap.setUnit(Constants.TEMPERATURE_UNIT);
        quantityMap.setCode(Constants.TEMPERATURE_CODE);
        fhirAssessmentMapper.setQuantityToObservation(observationFever, quantityMap, Constants.TEMPERATURE, List.of());

        String feverUrl = StringUtil.concatString(Constants.FHIR_RESOURCE_ORSERVATION, Constants.BACK_SLASH,
                Constants.FHIR_BASE_URL, uuid);
        String fullFeverUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);

        fhirUtils.setBundle(feverUrl, fullFeverUrl, Bundle.HTTPVerb.POST, observationFever, bundle,
                assessmentDTO.getProvenanceDTO());
    }


    /**
     * Create Observation For Cough
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    public void createCough(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmdto = assessmentDTO.getIccm();
        String uuid = fhirUtils.getUniqueId();

        Observation observationCough = new Observation();
        observationCough.addIdentifier().setSystem(Constants.FHIR_OBSERVATION_ID_CODE).setValue(Constants.FEVER);
        observationCough.setStatus(Observation.ObservationStatus.PRELIMINARY);
        observationCough.setEncounter(new Reference(assessmentDTO.getId()));

        if (assessmentDTO.isReferred()) {
            observationCough.setSubject(new Reference(assessmentDTO.getPatient().getFhirUrl()));
        } else {
            observationCough.addPerformer(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_RELEATEDPERSON,
                    Constants.BACK_SLASH, assessmentDTO.getPatient().getMemberId())));
        }

        fhirAssessmentMapper.setQuantityToObservation(observationCough, new Quantity(iccmdto.getCough().getNoOfDaysOfCough()),
                Constants.NO_OF_DAYS_OF_COUGH, List.of());
        fhirAssessmentMapper.setQuantityToObservation(observationCough, new Quantity(iccmdto.getCough().getBreathPerMinute()),
                Constants.BREATH_PER_MINUTE, List.of());
        observationCough.addBasedOn(new Reference(createMedicationRequest(bundle, Constants.AMOXICILLIN, assessmentDTO)));
        fhirAssessmentMapper.createObservationComponent(iccmdto.getCough().getChestInDrawing(), Constants.CHEST_DRAWING,
                observationCough.getComponent(), Map.of());

        String coughUrl = StringUtil.concatString(Constants.FHIR_RESOURCE_ORSERVATION, Constants.BACK_SLASH,
                Constants.FHIR_BASE_URL, uuid);
        String fullCoughUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);

        fhirUtils.setBundle(coughUrl, fullCoughUrl, Bundle.HTTPVerb.POST, observationCough, bundle, assessmentDTO.getProvenanceDTO());
    }

    /**
     * {@inheritDoc}
     */
	@Override
    public ResponseEntity<FhirResponseDTO> createTB(AssessmentDTO assessmentDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String uuid = fhirUtils.getUniqueId();
        String patientReference = "";

        if (Objects.isNull(assessmentDTO.getPatient().getId())) {
            patientReference = createPatient(assessmentDTO.getPatient(), bundle, assessmentDTO.getProvenanceDTO());
        } else {
            patientReference = StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT, Constants.BACK_SLASH,
                    assessmentDTO.getPatient().getId());
        }

        assessmentDTO.getPatient().setFhirUrl(patientReference);
        Encounter encounter = fhirAssessmentMapper.setEncounter(new Encounter(), assessmentDTO, assessmentDTO.getAssessmentType());
        String encounterReference = StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER, Constants.BACK_SLASH,
                Constants.FHIR_BASE_URL, uuid);
        fhirUtils.setBundle(encounterReference, StringUtil.concatString(Constants.FHIR_BASE_URL, uuid), Bundle.HTTPVerb.POST,
                encounter, bundle, assessmentDTO.getProvenanceDTO());
        createObservation(assessmentDTO, Constants.HAS_COUGH, assessmentDTO.getTb().isHasCough(), assessmentDTO.getAssessmentType(),
                bundle);
        createObservation(assessmentDTO, Constants.COUGH_LASTED_THAN_2_WEEKS, assessmentDTO.getTb().isCoughLastedThan2Weeks(),
                assessmentDTO.getAssessmentType(), bundle);
        createObservation(assessmentDTO, Constants.HAS_FEVER, assessmentDTO.getTb().isHasFever(), assessmentDTO.getAssessmentType(),
                bundle);
        createObservation(assessmentDTO, Constants.WEIGHT_LOSS, assessmentDTO.getTb().isWeightLoss(), assessmentDTO.getAssessmentType(),
                bundle);
        return restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
    }

}
