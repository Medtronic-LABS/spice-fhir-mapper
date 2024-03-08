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
import org.hl7.fhir.r4.model.ServiceRequest;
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
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ICCMDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.household.service.HouseholdService;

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

    @Autowired
    HouseholdService householdService;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    @Override
    public ResponseEntity<FhirResponseDTO> createAssessment(AssessmentDTO assessmentDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String uuid = fhirUtils.getUniqueId();

        //Create Patient
        if (assessmentDTO.isReferred() && (Objects.isNull(assessmentDTO.getPatientReference())
                || Objects.isNull(assessmentDTO.getMemberId()))) {
            HouseholdMemberDTO member = householdService.getHouseholdMemberByPatientId(assessmentDTO.getPatientId());
            assessmentDTO.setMemberId(member.getId());
            assessmentDTO.setPatientReference(createPatient(member, bundle, assessmentDTO.getProvenance()));
        }

        //Create Encounter
        assessmentDTO.setId(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER, Constants.BACK_SLASH,
                Constants.FHIR_BASE_URL, uuid));
        Encounter encounter = fhirAssessmentMapper.setEncounter(new Encounter(), assessmentDTO,
                assessmentDTO.getAssessmentType());
        fhirUtils.setBundle(assessmentDTO.getId(), StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                Bundle.HTTPVerb.POST,
                encounter, bundle, assessmentDTO.getProvenance());
        if (Constants.ICCM.equals(assessmentDTO.getAssessmentType())) {
            createIccmAssessment(assessmentDTO, bundle);
        }
        createReferralTicket(assessmentDTO, bundle);
        return restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
    }

    /**
     * Create Service Request for the Referred Patient
     *
     * @param assessmentDTO Assessment Details
     * @param bundle FHIR bundle Object
     */
    private void createReferralTicket(AssessmentDTO assessmentDTO, Bundle bundle) {
        if (assessmentDTO.isReferred()) {
            String uuidServiceRequest = fhirUtils.getUniqueId();
            ServiceRequest serviceRequest = new ServiceRequest();
            serviceRequest.addIdentifier().setSystem(Constants.EXAMPLE_SYSTEM_URL).setValue(assessmentDTO.getReferredReasons());
            serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.ACTIVE);
            serviceRequest.setIntent(ServiceRequest.ServiceRequestIntent.ORDER);
            serviceRequest.setSubject(new Reference(assessmentDTO.getPatientReference()));
            serviceRequest.setAuthoredOn(assessmentDTO.getEndTime());
            // Add referred organization
            serviceRequest.addPerformer(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_ORGANIZATION,
                    Constants.BACK_SLASH, assessmentDTO.getReferredSiteId())));
            //Add current organization
            serviceRequest.setRequester(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_ORGANIZATION,
                    Constants.BACK_SLASH, assessmentDTO.getProvenance().getOrganizationId())));
            serviceRequest.setEncounter(new Reference(assessmentDTO.getId()));
            fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_SERVICE_REQUEST, Constants.BACK_SLASH, Constants.FHIR_BASE_URL, uuidServiceRequest),
                    StringUtil.concatString(Constants.FHIR_BASE_URL, uuidServiceRequest),
                    Bundle.HTTPVerb.POST, serviceRequest, bundle, assessmentDTO.getProvenance());
        }
    }

    /**
     * Create ICCM assessment for a patient
     *
     * @param assessmentDTO assessment Object
     * @param bundle        Bundle Object
     */
    public void createIccmAssessment(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmDto = assessmentDTO.getAssessmentDetails().getIccm();
        String uuid = fhirUtils.getUniqueId();
        Observation observationSummary = fhirAssessmentMapper.setObservation(assessmentDTO,
                Constants.ICCM_SUMMARY_DETAILS, null, Constants.ICCM_SUMMARY_DETAILS, null);
        //set Summary Details
        fhirAssessmentMapper.createObservationComponent(iccmDto.getIccmOtherDetails().getIsAbleToGoClinic(),
                Constants.IS_ABLE_TO_GO_CLINIC, observationSummary.getComponent(), Map.of());
        fhirAssessmentMapper.createObservationComponent(iccmDto.getIccmOtherDetails().getNotes(),
                Constants.NOTES, observationSummary.getComponent(), Map.of());
        fhirAssessmentMapper.createObservationComponent(iccmDto.getIccmOtherDetails().getReferredSite(),
                Constants.NEAREST_PHU_REFERRED_TO, observationSummary.getComponent(), Map.of());
        fhirAssessmentMapper.createObservationComponent(iccmDto.getIccmOtherDetails().getNextVisitDate(),
                Constants.NEXT_VISIT_DATE, observationSummary.getComponent(), Map.of());
        String summaryUrl = StringUtil.concatString(Constants.FHIR_RESOURCE_ORSERVATION, Constants.BACK_SLASH,
                Constants.FHIR_BASE_URL, uuid);
        String fullSummaryUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        fhirUtils.setBundle(summaryUrl, fullSummaryUrl, Bundle.HTTPVerb.POST, observationSummary, bundle, assessmentDTO.getProvenance());

        if (!Objects.isNull(iccmDto.getIccmOtherDetails().getReferredSiteId())) {
            // Set Referred Nearest PHU referred To
            assessmentDTO.setReferredSiteId(iccmDto.getIccmOtherDetails().getReferredSiteId());
        }
        createGeneralSignAndNutritionalStatus(assessmentDTO, bundle);

        if (Boolean.TRUE.equals(iccmDto.getDiarrhoea().getHasDiarrhoea())) {
            createDiarrhoea(assessmentDTO, bundle);
        }

        if (Boolean.TRUE.equals(iccmDto.getFever().getHasFever())) {
            createFever(assessmentDTO, bundle);
        }

        if (Boolean.TRUE.equals(iccmDto.getCough().getHasCough())) {
            createCough(assessmentDTO, bundle);
        }
    }

    /**
     * create GeneralSigns and nutritional status for Patient
     * @param assessmentDTO Assessment Details
     * @param bundle FHIR bundle object
     */
    private void createGeneralSignAndNutritionalStatus(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmDto = assessmentDTO.getAssessmentDetails().getIccm();

        //createObservation for generalDangerSigns
        createObservation(assessmentDTO, Constants.VOMITING, iccmDto.getGeneralDangerSigns().getIsVomiting(),
                Constants.GENERAL_DANGER_SIGNS, bundle);
        createObservation(assessmentDTO, Constants.BREASTFEED, iccmDto.getGeneralDangerSigns().getIsBreastfeed(),
                Constants.GENERAL_DANGER_SIGNS, bundle);
        createObservation(assessmentDTO, Constants.UNUSUAL_SLEEPY, iccmDto.getGeneralDangerSigns().getIsUnusualSleepy(),
                Constants.GENERAL_DANGER_SIGNS, bundle);
        createObservation(assessmentDTO, Constants.CONVULSION, iccmDto.getGeneralDangerSigns().getIsConvulsionPastFewDays(),
                Constants.GENERAL_DANGER_SIGNS, bundle);

        //createObservation for NutritionalStatus
        createObservation(assessmentDTO, Constants.OEDEMA_OF_BOTH_FEET, iccmDto.getNutritionalStatusDetails().getHasOedemaOfBothFeet(),
                Constants.NUTRITIONAL_STATUS, bundle);
        createObservation(assessmentDTO, Constants.MUAC_CODE, Constants.NUTRITIONAL_STATUS,
                iccmDto.getNutritionalStatusDetails().getMuacCode(),
                bundle);
    }

    /**
     * Create New patient in FHIR
     *
     * @param householdMemberDTO householdMemberDTO Details
     * @param bundle Bundle Object
     * @return String Patient Reference
     */
    public String createPatient(HouseholdMemberDTO householdMemberDTO, Bundle bundle, ProvenanceDTO provenance) {
        validatePatient(householdMemberDTO);
        String url = StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT, Constants.BACK_SLASH);
        if (!Objects.isNull(householdMemberDTO.getPatientReference())) {
            url = StringUtil.concatString(url, householdMemberDTO.getPatientReference());
        } else {
            String uuid = fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            url = StringUtil.concatString(url, Constants.FHIR_BASE_URL, uuid);
            Patient patient = fhirAssessmentMapper.setPatient(new Patient(), householdMemberDTO, provenance.getUserId());
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, patient, bundle, provenance);
        }
        return url;
    }

    /**
     * Get Patient and validate and set FHIRId.
     *
     * @param householdMemberDTO patient Details
     */
    private void validatePatient(HouseholdMemberDTO householdMemberDTO) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        Bundle bundle =  client.search().forResource(Patient.class)
                .where(Patient.IDENTIFIER.exactly().systemAndValues(Constants.FHIR_PATIENT_ID_CODE, householdMemberDTO.getPatientId()))
                .returnBundle(Bundle.class).execute();
        if (!bundle.getEntry().isEmpty()) {
            bundle.getEntry().forEach(entry -> {
                Patient patient = (Patient) entry.getResource();
                householdMemberDTO.setPatientReference(fhirUtils.getIdFromReference(
                        StringUtil.concatString(Constants.BACK_SLASH, Constants.FHIR_RESOURCE_PATIENT,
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
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle, assessmentDTO.getProvenance());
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
                    null, identifier, valueString);
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle, assessmentDTO.getProvenance());
        }
    }

    /**
     * Create Observation For Diarrhoea
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    public void createDiarrhoea(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmDto = assessmentDTO.getAssessmentDetails().getIccm();
        Map<String, FhirCodeDTO> codes = new HashMap<>();
        String uuidDiarrhoea = fhirUtils.getUniqueId();
        String fullUrlDiarrhoea = StringUtil.concatString(Constants.FHIR_BASE_URL, uuidDiarrhoea);
        String urlDiarrhoea = StringUtil.concatString(Constants.FHIR_RESOURCE_ORSERVATION,
                Constants.BACK_SLASH, Constants.FHIR_BASE_URL, uuidDiarrhoea);
        Observation observationDiarrhoea = fhirAssessmentMapper.setObservation(assessmentDTO,
                Constants.DIARRHOEA, Boolean.TRUE,Constants.DIARRHOEA, null);

        fhirAssessmentMapper.createObservationComponent(iccmDto.getDiarrhoea().getIsBloodyDiarrhoea(),
                Constants.BLOODY_DIARRHOEA, observationDiarrhoea.getComponent(), codes);
        fhirAssessmentMapper.setQuantityToObservation(observationDiarrhoea, new Quantity(iccmDto.getDiarrhoea().getNumberOfDaysDiarrhoea()),
                Constants.NO_OF_DAYS_OF_DIARRHOEA, List.of());
        observationDiarrhoea.addBasedOn(new Reference(createMedicationRequest(bundle, Constants.ZINC, assessmentDTO)));
        observationDiarrhoea.addBasedOn(new Reference(createMedicationRequest(bundle, Constants.ORS, assessmentDTO)));

        if (!Objects.isNull(iccmDto.getDiarrhoea().getSigns())) {
            String signReference = createSignsObservation(iccmDto.getDiarrhoea().getSigns(), bundle, assessmentDTO.getProvenance(),
                    assessmentDTO.getId(), codes);
            observationDiarrhoea.addHasMember(new Reference(signReference));
        }
        fhirUtils.setBundle(urlDiarrhoea, fullUrlDiarrhoea, Bundle.HTTPVerb.POST, observationDiarrhoea, bundle,
                assessmentDTO.getProvenance());
    }

    /**
     * Create Observation for Symptoms list
     *
     * @param signs List of symptoms
     * @param bundle Bundle Object
     * @param provenance created user Details
     * @param encounterReference encounter Reference
     * @param codes Codes list
     * @return Observation Reference
     */
    private String createSignsObservation(List<String> signs, Bundle bundle, ProvenanceDTO provenance,
                                          String encounterReference, Map codes) {
        String uuidSign = fhirUtils.getUniqueId();
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(Constants.FHIR_OBSERVATION_ID_CODE).setValue(Constants.SIGNS);
        observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
        observation.setEncounter(new Reference(encounterReference));

        signs.forEach(sign -> {
            fhirAssessmentMapper.createObservationComponent(Boolean.TRUE, sign, observation.getComponent(), codes);
        });

        String urlSign = StringUtil.concatString(Constants.FHIR_RESOURCE_ORSERVATION, Constants.BACK_SLASH,
                Constants.FHIR_BASE_URL, uuidSign);
        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL, uuidSign),
                Bundle.HTTPVerb.POST,
                observation,
                bundle,
                provenance);
        return urlSign;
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
                assessmentDTO.getProvenance());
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
                assessmentDTO.getProvenance());
    }


    /**
     * Create Observation For Fever
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    public void createFever(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmDto = assessmentDTO.getAssessmentDetails().getIccm();
        String uuid = fhirUtils.getUniqueId();
        Quantity quantityMap = new Quantity();
        Map<String, FhirCodeDTO> codes = new HashMap<>();
        Observation observationFever = fhirAssessmentMapper.setObservation(assessmentDTO, Constants.FEVER,
                Boolean.TRUE, Constants.FEVER, null);
        createDiagnosticReport(bundle, Constants.RDT_TEST, assessmentDTO, iccmDto.getFever().getRdtTest(),
                StringUtil.concatString(Constants.FHIR_RESOURCE_ORSERVATION, Constants.BACK_SLASH, Constants.FHIR_BASE_URL, uuid));
        fhirAssessmentMapper.setQuantityToObservation(observationFever, new Quantity(iccmDto.getFever().getNoOfDaysOfFever()),
                Constants.NO_OF_DAYS_OF_FEVER, List.of());
        observationFever.addBasedOn(new Reference(createMedicationRequest(bundle, Constants.ACT, assessmentDTO)));
        quantityMap.setValue(iccmDto.getFever().getTemperature());
        quantityMap.setSystem(Constants.TEMPERATURE_SYSTEM);
        quantityMap.setUnit(Constants.TEMPERATURE_UNIT);
        quantityMap.setCode(Constants.TEMPERATURE_CODE);
        fhirAssessmentMapper.setQuantityToObservation(observationFever, quantityMap, Constants.TEMPERATURE, List.of());
        String feverUrl = StringUtil.concatString(Constants.FHIR_RESOURCE_ORSERVATION, Constants.BACK_SLASH,
                Constants.FHIR_BASE_URL, uuid);
        String fullFeverUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);

        fhirUtils.setBundle(feverUrl, fullFeverUrl, Bundle.HTTPVerb.POST, observationFever, bundle,
                assessmentDTO.getProvenance());
    }


    /**
     * Create Observation For Cough
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    public void createCough(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmDto = assessmentDTO.getAssessmentDetails().getIccm();
        String uuid = fhirUtils.getUniqueId();
        Map<String, FhirCodeDTO> codes = new HashMap<>();
        Observation observationCough = fhirAssessmentMapper.setObservation(assessmentDTO, Constants.COUGH,
                null, Constants.COUGH, null);
        fhirAssessmentMapper.setQuantityToObservation(observationCough, new Quantity(iccmDto.getCough().getNoOfDaysOfCough()),
                Constants.NO_OF_DAYS_OF_COUGH, List.of());
        fhirAssessmentMapper.setQuantityToObservation(observationCough, new Quantity(iccmDto.getCough().getBreathPerMinute()),
                Constants.BREATH_PER_MINUTE, List.of());
        observationCough.addBasedOn(new Reference(createMedicationRequest(bundle, Constants.AMOXICILLIN, assessmentDTO)));
        fhirAssessmentMapper.createObservationComponent(iccmDto.getCough().getChestInDrawing(), Constants.CHEST_DRAWING,
                observationCough.getComponent(), Map.of());
        String coughUrl = StringUtil.concatString(Constants.FHIR_RESOURCE_ORSERVATION, Constants.BACK_SLASH,
                Constants.FHIR_BASE_URL, uuid);
        String fullCoughUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);

        fhirUtils.setBundle(coughUrl, fullCoughUrl, Bundle.HTTPVerb.POST, observationCough, bundle, assessmentDTO.getProvenance());
    }

    /**
     * {@inheritDoc}
     */
	@Override
    public ResponseEntity<FhirResponseDTO> createTB(AssessmentDTO assessmentDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String uuid = fhirUtils.getUniqueId();
        String patientReference = "";

        Encounter encounter = fhirAssessmentMapper.setEncounter(new Encounter(), assessmentDTO, assessmentDTO.getAssessmentType());
        String encounterReference = StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER, Constants.BACK_SLASH,
                Constants.FHIR_BASE_URL, uuid);
        fhirUtils.setBundle(encounterReference, StringUtil.concatString(Constants.FHIR_BASE_URL, uuid), Bundle.HTTPVerb.POST,
                encounter, bundle, assessmentDTO.getProvenance());
        createObservation(assessmentDTO, Constants.HAS_COUGH, assessmentDTO.getAssessmentDetails().getTb().isHasCough(),
                assessmentDTO.getAssessmentType(),
                bundle);
        createObservation(assessmentDTO, Constants.COUGH_LASTED_THAN_2_WEEKS, assessmentDTO.getAssessmentDetails().getTb().isCoughLastedThan2Weeks(),
                assessmentDTO.getAssessmentType(), bundle);
        createObservation(assessmentDTO, Constants.HAS_FEVER, assessmentDTO.getAssessmentDetails().getTb().isHasFever(),
                assessmentDTO.getAssessmentType(),
                bundle);
        createObservation(assessmentDTO, Constants.WEIGHT_LOSS, assessmentDTO.getAssessmentDetails().getTb().isWeightLoss(),
                assessmentDTO.getAssessmentType(),
                bundle);
        return restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
    }

}
