package com.mdtlabs.coreplatform.fhirmapper.Assessment.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.IQuery;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Practitioner;
import org.hl7.fhir.r4.model.Provenance;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.hl7.fhir.r4.model.Observation.ObservationComponentComponent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.MetaCodeDetails;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.Assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.fhirmapper.common.CodeDetailsConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AncDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirCodeDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ICCMDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncChildDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncMotherDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncNeonatalDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralTicketDTO;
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
        assessmentDTO.setCodes(fhirUtils.getCodeDetails());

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
            if (null != assessmentDTO.getAssessmentDetails().getIccm().getType() && Constants.OTHER_SYMPTOMS.equals(assessmentDTO.getAssessmentDetails().getIccm().getType())) {
                createOtherSymptoms(assessmentDTO, bundle);
            } else {
                createIccmAssessment(assessmentDTO, bundle);
            }
        }
        if (!Objects.isNull(assessmentDTO.getAnc())) {
            createANCObservation(assessmentDTO, bundle);
        }
        
        if (!Objects.isNull(assessmentDTO.getPncMother())) {
            createPNCMotherObservation(assessmentDTO, bundle);
        }
        if (!Objects.isNull(assessmentDTO.getPncNeonatal())) {
            createPNCNeonatalObservation(assessmentDTO, bundle);
        }
        if (!Objects.isNull(assessmentDTO.getPncChild())) {
            createPNCChildObservation(assessmentDTO, bundle);
        }
        
        createReferralTicket(assessmentDTO, bundle);
        return restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
    }

    /**
     * Create Observation For Other symptoms
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    private void createOtherSymptoms(AssessmentDTO assessmentDTO, Bundle bundle) {
        if (Boolean.TRUE.equals(assessmentDTO.getAssessmentDetails().getIccm().getFever().getHasFever())) {
            createFever(assessmentDTO, bundle);
        }
        //createObservation for otherSymptoms
        ICCMDTO iccmDto = assessmentDTO.getAssessmentDetails().getIccm();
        Map<String, List<MetaCodeDetails>> codes = fhirUtils.getFhirCodes();
        if (!Objects.isNull(iccmDto.getSymptoms())) {
            createSymptomsObservation(iccmDto.getSymptoms(), bundle, assessmentDTO.getProvenance(),
                    assessmentDTO.getId(), codes);
        }
    }

    /**
     * Create Observation for Symptoms list
     *
     * @param symptoms List of symptoms
     * @param bundle Bundle Object
     * @param provenance created user Details
     * @param encounterReference encounter Reference
     * @param codes Codes list
     */
    private void createSymptomsObservation(List<String> symptoms, Bundle bundle, ProvenanceDTO provenance, String encounterReference, Map<String, List<MetaCodeDetails>> codes) {
            String uuidSymptom = fhirUtils.getUniqueId();
            Observation observation = new Observation();
            observation.addIdentifier().setSystem(Constants.FHIR_OBSERVATION_ID_CODE).setValue(Constants.SYMPTOMS);
            observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
            observation.setEncounter(new Reference(encounterReference));

            symptoms.forEach(symptom -> fhirAssessmentMapper.createObservationComponent(Boolean.TRUE, symptom, observation.getComponent(), codes));

            String urlSymptom = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.BACK_SLASH,
                    Constants.FHIR_BASE_URL, uuidSymptom);
            fhirUtils.setBundle(urlSymptom, StringUtil.concatString(Constants.FHIR_BASE_URL, uuidSymptom),
                    Bundle.HTTPVerb.POST,
                    observation,
                    bundle,
                    provenance);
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
            serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.ACTIVE);
            serviceRequest.setIntent(ServiceRequest.ServiceRequestIntent.ORDER);
            serviceRequest.addIdentifier().setSystem(Constants.EXAMPLE_SYSTEM_URL).setValue(assessmentDTO.getPatientStatus());
            serviceRequest.setSubject(new Reference(assessmentDTO.getPatientReference()));
            serviceRequest.setAuthoredOn(assessmentDTO.getEndTime());
            serviceRequest.setPatientInstruction(assessmentDTO.getReferredReasons());

            // Add referred organization
            serviceRequest.addPerformer(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_ORGANIZATION,
                    Constants.BACK_SLASH, assessmentDTO.getReferredSiteId())));
            //Add current organization
            serviceRequest.setRequester(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_ORGANIZATION,
                    Constants.BACK_SLASH, assessmentDTO.getProvenance().getOrganizationId())));
            serviceRequest.addPerformer(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_PRACTITIONER,
                    Constants.BACK_SLASH, assessmentDTO.getProvenance().getUserId())));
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
                Constants.ICCM_SUMMARY_DETAILS, null, assessmentDTO.getCodes());
        //set Summary Details
        fhirAssessmentMapper.createObservationComponent(iccmDto.getIccmOtherDetails().getIsAbleToGoClinic(),
                Constants.IS_ABLE_TO_GO_CLINIC, observationSummary.getComponent(), assessmentDTO.getCodes());
        fhirAssessmentMapper.createObservationComponent(iccmDto.getIccmOtherDetails().getNotes(),
                Constants.NOTES, observationSummary.getComponent(), assessmentDTO.getCodes());
        fhirAssessmentMapper.createObservationComponent(iccmDto.getIccmOtherDetails().getReferredSite(),
                Constants.NEAREST_PHU_REFERRED_TO, observationSummary.getComponent(), assessmentDTO.getCodes());
        fhirAssessmentMapper.createObservationComponent(iccmDto.getIccmOtherDetails().getNextVisitDate(),
                Constants.NEXT_VISIT_DATE, observationSummary.getComponent(), assessmentDTO.getCodes());
        String summaryUrl = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.BACK_SLASH,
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
            String url = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.BACK_SLASH, Constants.FHIR_BASE_URL, uuid);
            Observation observation = fhirAssessmentMapper.setObservation(assessmentDTO, name, identifier, assessmentDTO.getCodes());
            fhirAssessmentMapper.setValuesToObservation(observation, null, value, null);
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
            String url = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.BACK_SLASH, Constants.FHIR_BASE_URL, uuid);
            Observation observation = fhirAssessmentMapper.setObservation(assessmentDTO, name, identifier, assessmentDTO.getCodes());
            fhirAssessmentMapper.setValuesToObservation(observation, valueString, null, null);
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
        String uuidDiarrhoea = fhirUtils.getUniqueId();
        String fullUrlDiarrhoea = StringUtil.concatString(Constants.FHIR_BASE_URL, uuidDiarrhoea);
        String urlDiarrhoea = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION,
                Constants.BACK_SLASH, Constants.FHIR_BASE_URL, uuidDiarrhoea);
        Observation observationDiarrhoea = fhirAssessmentMapper.setObservation(assessmentDTO,
                Constants.DIARRHOEA, Constants.DIARRHOEA, assessmentDTO.getCodes());

        fhirAssessmentMapper.createObservationComponent(iccmDto.getDiarrhoea().getIsBloodyDiarrhoea(),
                Constants.BLOODY_DIARRHOEA, observationDiarrhoea.getComponent(), assessmentDTO.getCodes());
        fhirAssessmentMapper.setQuantityToObservation(observationDiarrhoea, new Quantity(iccmDto.getDiarrhoea().getNumberOfDaysDiarrhoea()),
                Constants.NO_OF_DAYS_OF_DIARRHOEA, assessmentDTO.getCodes());
        observationDiarrhoea.addBasedOn(new Reference(createMedicationRequest(bundle, Constants.ZINC, assessmentDTO)));
        observationDiarrhoea.addBasedOn(new Reference(createMedicationRequest(bundle, Constants.ORS, assessmentDTO)));

        if (!Objects.isNull(iccmDto.getDiarrhoea().getSigns())) {
            String signReference = createSignsObservation(iccmDto.getDiarrhoea().getSigns(), bundle, assessmentDTO.getProvenance(),
                    assessmentDTO.getId(), assessmentDTO.getCodes());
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
                                          String encounterReference, Map<String, List<MetaCodeDetails>> codes) {
        String uuidSign = fhirUtils.getUniqueId();
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(Constants.FHIR_OBSERVATION_ID_CODE).setValue(Constants.SIGNS);
        observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
        observation.setEncounter(new Reference(encounterReference));

        signs.forEach(sign -> {
            fhirAssessmentMapper.createObservationComponent(Boolean.TRUE, sign, observation.getComponent(), codes);
        });

        String urlSign = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.BACK_SLASH,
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

        MedicationRequest medicationRequest = fhirAssessmentMapper.setMedicationRequest(assessmentDTO, name, assessmentDTO.getCodes().get(name));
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
                Constants.FEVER, assessmentDTO.getCodes());
        createDiagnosticReport(bundle, Constants.RDT_TEST, assessmentDTO, iccmDto.getFever().getRdtTest(),
                StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.BACK_SLASH, Constants.FHIR_BASE_URL, uuid));
        fhirAssessmentMapper.setQuantityToObservation(observationFever, new Quantity(iccmDto.getFever().getNoOfDaysOfFever()),
                Constants.NO_OF_DAYS_OF_FEVER, assessmentDTO.getCodes());
        observationFever.addBasedOn(new Reference(createMedicationRequest(bundle, Constants.ACT, assessmentDTO)));
        quantityMap.setValue(iccmDto.getFever().getTemperature());
        quantityMap.setSystem(Constants.TEMPERATURE_SYSTEM);
        quantityMap.setUnit(Constants.TEMPERATURE_UNIT);
        quantityMap.setCode(Constants.TEMPERATURE_CODE);
        fhirAssessmentMapper.setQuantityToObservation(observationFever, quantityMap, Constants.TEMPERATURE, assessmentDTO.getCodes());
        String feverUrl = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.BACK_SLASH,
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
        Observation observationCough = fhirAssessmentMapper.setObservation(assessmentDTO, Constants.COUGH, Constants.COUGH, assessmentDTO.getCodes());
        fhirAssessmentMapper.setQuantityToObservation(observationCough, new Quantity(iccmDto.getCough().getNoOfDaysOfCough()),
                Constants.NO_OF_DAYS_OF_COUGH, assessmentDTO.getCodes());
        fhirAssessmentMapper.setQuantityToObservation(observationCough, new Quantity(iccmDto.getCough().getBreathPerMinute()),
                Constants.BREATH_PER_MINUTE, assessmentDTO.getCodes());
        observationCough.addBasedOn(new Reference(createMedicationRequest(bundle, Constants.AMOXICILLIN, assessmentDTO)));
        fhirAssessmentMapper.createObservationComponent(iccmDto.getCough().getChestInDrawing(), Constants.CHEST_DRAWING,
                observationCough.getComponent(), assessmentDTO.getCodes());
        String coughUrl = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.BACK_SLASH,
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


    /**
     * Adds a observation to the bundle.
     * 
     * @param observation
     * @param bundle
     * @param provenanceDTO
     * @return String
     */
    private String addObservationToBundle(Observation observation, Bundle bundle, ProvenanceDTO provenanceDTO) {
        String uuid = fhirUtils.getUniqueId();
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        String url = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.BACK_SLASH, Constants.FHIR_BASE_URL, uuid);
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle, provenanceDTO);
        return url;
    }

    /**
     * Creates a observation for RMNCH.
     * 
     * @param observationName
     * @param coding
     * @return Observation
     */
    private Observation createObservationForRMNCH(String observationName, List<MetaCodeDetails> coding) {
        Observation observation = new Observation();
        
        observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
        observation.addIdentifier().setSystem(Constants.FHIR_OBSERVATION_ID_CODE).setValue(observationName);
        CodeableConcept codeableConcept = fhirAssessmentMapper.setCodes(coding);
        codeableConcept.setText(observationName);
        observation.setCode(codeableConcept);
        return observation;
    }

    /**
     * Adds a patient referance to observation
     * 
     * @param assessment
     * @param observation
     */
    private void addPatientReference(AssessmentDTO assessment, Observation observation) {
        if (assessment.isReferred()) {
            observation.setSubject(new Reference(assessment.getPatientReference()));
        }
        observation.addPerformer(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_RELATED_PERSON,
                Constants.BACK_SLASH, assessment.getMemberId())));
    }

    /**
     * Creates a ANC observation.
     * 
     * @param assessment
     * @param bundle
     */
    private void createANCObservation(AssessmentDTO assessment, Bundle bundle) {
        AncDTO anc = assessment.getAnc();
        Observation ancObservation = createObservationForRMNCH(CodeDetailsConstants.ANC, assessment.getCodes().get(CodeDetailsConstants.ANC));
        addPatientReference(assessment, ancObservation);
        ancObservation.setEncounter(new Reference(assessment.getId()));
        ancObservation.setComponent(createComponentsForAnc(anc, assessment.getCodes()));
        String refUrl = addObservationToBundle(ancObservation, bundle, assessment.getProvenance());

        if (!Objects.isNull(anc.getDangerSigns()) && !anc.getDangerSigns().isEmpty()) {
            Observation signs = createObservationForRMNCH(CodeDetailsConstants.ANC, assessment.getCodes().get(CodeDetailsConstants.ANC));
            signs.addBasedOn(new Reference(refUrl));
            createDangerSigns(anc.getDangerSigns(), assessment.getId(), assessment.getCodes(), signs);
            addObservationToBundle(signs, bundle, assessment.getProvenance());
        }
    }

    /**
     * Creates a list of components to observation for ANC.
     * 
     * @param anc
     * @param codes
     * @return List<ObservationComponentComponent>
     */
    private List<ObservationComponentComponent> createComponentsForAnc(AncDTO anc, Map<String, List<MetaCodeDetails>> codes) {
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(anc.getLastMenstrualPeriod(), CodeDetailsConstants.LAST_MENSTRUAL_PERIOD, componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(anc.getIsMalePartnerPresent(), CodeDetailsConstants.IS_MALE_PARTNER_PRESENT , componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(anc.getSleepsUnderBednet(), CodeDetailsConstants.SLEEPS_UNDER_BEDNET , componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(anc.getEatsMoreThanBefore(), CodeDetailsConstants.EATS_MORE_THAN_BEFORE , componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(anc.getTakesIronFloatTables(), CodeDetailsConstants.TAKES_IRON_FLOAT_TABLES , componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(anc.getTakesFanciderTables(), CodeDetailsConstants.TAKES_FANCIDER_TABLES , componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(anc.getPriorityPregnancy(), CodeDetailsConstants.PRIORITY_PREGNANCY , componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(anc.getMiscarriage(), CodeDetailsConstants.MISCARRIAGE , componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(anc.getPlaceOfDelivery(), CodeDetailsConstants.PLACE_OF_DELIVERY , componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(anc.getEats4GroupIronVitARichFoods(), CodeDetailsConstants.EATS_4GROUP_IRON_VITA_RICH_FOODS , componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(anc.getGestationalAge(), CodeDetailsConstants.GESTATIONAL_AGE , componentComponents, codes);
        return componentComponents;
    }

    /**
     * Creates Danger signs.
     * 
     * @param dangerSigns
     * @param encounterRef
     * @param codes
     * @param observation
     * @return Observation
     */
    private Observation createDangerSigns(List<String> dangerSigns, String encounterRef, Map<String, List<MetaCodeDetails>> codes, Observation observation) {
        observation.setEncounter(new Reference(encounterRef));
        for (String sign : dangerSigns) {
            observation.getComponent().add(fhirAssessmentMapper.createObservationComponent(sign, codes));
        }
        return observation;
    }

    /**
     * Creates a ANC observation.
     * 
     * @param assessment
     * @param bundle
     */
    private void createPNCMotherObservation(AssessmentDTO assessment, Bundle bundle) {
        PncMotherDTO pnc = assessment.getPncMother();
        Observation pncObservation = createObservationForRMNCH(CodeDetailsConstants.PNC_MOTHER, assessment.getCodes().get(CodeDetailsConstants.PNC));
        addPatientReference(assessment, pncObservation);

        pncObservation.setComponent(createComponentsForPncMother(pnc, assessment.getCodes()));
        String refUrl = addObservationToBundle(pncObservation, bundle, assessment.getProvenance());
        if (!Objects.isNull(pnc.getDangerSigns()) && !pnc.getDangerSigns().isEmpty()) {
            Observation signs = createObservationForRMNCH(CodeDetailsConstants.PNC_MOTHER, assessment.getCodes().get(CodeDetailsConstants.PNC));
            createDangerSigns(pnc.getDangerSigns(), assessment.getId(), assessment.getCodes(), signs);
            signs.addBasedOn(new Reference(refUrl));
            addObservationToBundle(signs, bundle, assessment.getProvenance());

        }
    }

    /**
     * Creates a ANC observation.
     * 
     * @param assessment
     * @param bundle
     */
    private void createPNCNeonatalObservation(AssessmentDTO assessment, Bundle bundle) {
        PncNeonatalDTO pnc = assessment.getPncNeonatal();
        Observation pncObservation = createObservationForRMNCH(CodeDetailsConstants.PNC_NEONATAL, assessment.getCodes().get(CodeDetailsConstants.PNC));
        addPatientReference(assessment, pncObservation);

        pncObservation.setComponent(createComponentsForPncNeonatal(pnc, assessment.getCodes()));
        String refUrl = addObservationToBundle(pncObservation, bundle, assessment.getProvenance());
        if (!Objects.isNull(pnc.getDangerSigns()) && !pnc.getDangerSigns().isEmpty()) {
            Observation signs = createObservationForRMNCH(CodeDetailsConstants.PNC_NEONATAL, assessment.getCodes().get(CodeDetailsConstants.PNC));
            createDangerSigns(pnc.getDangerSigns(), assessment.getId(), assessment.getCodes(), signs);
            signs.addBasedOn(new Reference(refUrl));
            addObservationToBundle(signs, bundle, assessment.getProvenance());
        }
    }

    /**
     * Creates a PNC child observation.
     * 
     * @param assessment
     * @param bundle
     */
    private void createPNCChildObservation(AssessmentDTO assessment, Bundle bundle) {
        PncChildDTO pnc = assessment.getPncChild();
        Observation pncObservation = createObservationForRMNCH(CodeDetailsConstants.PNC_CHILD, assessment.getCodes().get(CodeDetailsConstants.PNC));
        addPatientReference(assessment, pncObservation);

        pncObservation.setComponent(createComponentsForPncChild(pnc, assessment.getCodes()));
        String refUrl = addObservationToBundle(pncObservation, bundle, assessment.getProvenance());
        if (!Objects.isNull(pnc.getDangerSigns()) && !pnc.getDangerSigns().isEmpty()) {
            Observation signs = createObservationForRMNCH(CodeDetailsConstants.PNC_CHILD, assessment.getCodes().get(CodeDetailsConstants.PNC));
            createDangerSigns(pnc.getDangerSigns(), assessment.getId(), assessment.getCodes(), signs);
            signs.addBasedOn(new Reference(refUrl));
            addObservationToBundle(signs, bundle, assessment.getProvenance());
        }
    }

    /**
     * Creates a list of components to observation for PNC Mother.
     * 
     * @param pnc Anc Details
     * @param codes code Details
     * @return List<ObservationComponentComponent>
     */
    private List<ObservationComponentComponent> createComponentsForPncMother(PncMotherDTO pnc, Map<String, List<MetaCodeDetails>> codes) {
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(pnc.getChlorhexidine(), CodeDetailsConstants.CHLORHEXIDINE , componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getFatherPresent(), CodeDetailsConstants.FATHER_PRESENT , componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getExclusivelyBreastfeeding(), CodeDetailsConstants.EXCLUSIVELY_BREASTFEEDING , componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getSleepsUnderBednet(), CodeDetailsConstants.SLEEPS_UNDER_BEDNET , componentComponents, codes);
        return componentComponents;
    }

    /**
     * Creates a list of components to observation for PNC Neonatal.
     * 
     * @param pnc
     * @param codes
     * @return List<ObservationComponentComponent>
     */
    private List<ObservationComponentComponent> createComponentsForPncNeonatal(PncNeonatalDTO pnc, Map<String, List<MetaCodeDetails>> codes) {
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(pnc.getDeathOfNewborn(), CodeDetailsConstants.DEATH_OF_NEW_BORN , componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getLowBirthWeight(), CodeDetailsConstants.LOW_BIRTH_WEIGHT , componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getNewbornReferredToSBCU(), CodeDetailsConstants.NEWBORN_REFERRED_TO_SBCU , componentComponents, codes);
        return componentComponents;
    }

    /**
     * Creates a list of components to observation for PNC Child.
     * 
     * @param pnc
     * @param codes
     * @return List<ObservationComponentComponent>
     */
    private List<ObservationComponentComponent> createComponentsForPncChild(PncChildDTO pnc, Map<String, List<MetaCodeDetails>> codes) {
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(pnc.getExclusivelyBreastfeeding(), CodeDetailsConstants.EXCLUSIVELY_BREASTFEEDING , componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getFatherPresent(), CodeDetailsConstants.FATHER_PRESENT, componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getMUAC(), CodeDetailsConstants.MUAC , componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getDeathOfBaby(), CodeDetailsConstants.DEATH_OF_BABY, componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getFedFrom4FoodGroups(), CodeDetailsConstants.FED_FROM_4FOOD_GROUPS , componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getMotherOrPartnerUsingFamilyPlanning(), CodeDetailsConstants.MOTHER_OR_PARTNER_USING_FAMILY_PLANNING, componentComponents, codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getTakingMinimumMealsPerDay(), CodeDetailsConstants.TAKING_MINIMUM_MEALS_PER_DAY, componentComponents, codes);
        return componentComponents;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ReferralTicketDTO> getReferralTicketes(String patientId, String serviceRequestId) {
        List<ReferralTicketDTO> referralTicketDTOS = new ArrayList<>();
        Bundle bundle = getServiceRequestByPatientId(patientId, serviceRequestId);
        Map<String, Resource> resourceMap = new HashMap<>();
        List<Map<String, Object>> referredDates = new ArrayList<>();

        if (bundle.getEntry().isEmpty()) {
            throw new Validation(1008);
        }
        //Create Resource Map
        bundle.getEntry().forEach(entry -> {
            String resourceType = String.valueOf(entry.getResource().getResourceType());
            resourceMap.put(StringUtil.concatString(resourceType, Constants.BACK_SLASH,
                    fhirUtils.getIdFromReference(StringUtil.concatString(Constants.BACK_SLASH,
                            resourceType, Constants.FHIR_PATIENT_ID_REGEX), entry.getResource().getId())), entry.getResource());
        });

        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            ReferralTicketDTO referralTicketDTO = new ReferralTicketDTO();

            if (Constants.FHIR_RESOURCE_SERVICE_REQUEST.equals(String.valueOf(entry.getResource().getResourceType()))) {
                ServiceRequest serviceRequest = (ServiceRequest) entry.getResource();
                String id = fhirUtils.getIdFromReference(StringUtil.concatString(Constants.BACK_SLASH,
                        Constants.FHIR_RESOURCE_SERVICE_REQUEST, Constants.FHIR_PATIENT_ID_REGEX), serviceRequest.getId());
                Map<String, Object> referredDate = new HashMap<>();
                referredDate.put(Constants.ID, id);
                referredDate.put(Constants.DATE, serviceRequest.getAuthoredOn());
                referredDates.add(referredDate);

                if (referralTicketDTOS.isEmpty()) {
                    referralTicketDTO.setId(id);
                    referralTicketDTO.setReferredReason(serviceRequest.getPatientInstruction());
                    referralTicketDTO.setReferreddate(serviceRequest.getAuthoredOn());
                    referralTicketDTO.setPatientStatus(serviceRequest.getIdentifier().getFirst().getValue());
                    //set Referred Site Name
                    Organization organization = (Organization) resourceMap.get(serviceRequest.getRequester().getReference());
                    referralTicketDTO.setReferredTo(organization.getName());
                    serviceRequest.getPerformer().forEach(resource -> {
                        if (Constants.FHIR_RESOURCE_PRACTITIONER.equals(String.valueOf(resourceMap.get(
                                resource.getReference()).getResourceType()))) {
                            Practitioner practitioner = (Practitioner) resourceMap.get(resource.getReference());
                            referralTicketDTO.setReferredBy(practitioner.getName().getFirst().getFamily());
                            practitioner.getTelecom().forEach(teleCom -> {
                                if (Constants.PHONE_FHIR.equals(String.valueOf(teleCom.getSystem()))) {
                                    referralTicketDTO.setPhoneNumber(teleCom.getValue());
                                }
                            });
                        }
                    });
                    referralTicketDTOS.add(referralTicketDTO);
                }
            }
        }

        if (!Objects.isNull(referralTicketDTOS.getFirst())) {
            referralTicketDTOS.getFirst().setReferredDates(referredDates);
        }
        return referralTicketDTOS;
    }

    /**
     * Return ServiceRequest Based on patientId and req Id
     * @param patientFhirId patient FHIR id
     * @param serviceRequestId Service request Id
     * @return Bundle Object
     */
    public Bundle getServiceRequestByPatientId(String patientFhirId, String serviceRequestId) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        IQuery<?> query = client.search().forResource(ServiceRequest.class)
                .include(ServiceRequest.INCLUDE_PERFORMER)
                .include(ServiceRequest.INCLUDE_ENCOUNTER)
                .include(ServiceRequest.INCLUDE_SUBJECT)
                .revInclude(Provenance.INCLUDE_TARGET)
                .sort().descending(ServiceRequest.RES_ID)
                .where(ServiceRequest.SUBJECT.hasId(StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT,
                        Constants.BACK_SLASH, patientFhirId)))
                .where(ServiceRequest.STATUS.exactly().identifier(Constants.ACTIVE));
        if (!Objects.isNull(serviceRequestId)) {
            query = query.where(ServiceRequest.RES_ID.exactly().identifier(StringUtil.concatString(Constants.FHIR_RESOURCE_SERVICE_REQUEST,
                    Constants.BACK_SLASH, serviceRequestId)));
        }

        return query.returnBundle(Bundle.class).execute();
    }

}
