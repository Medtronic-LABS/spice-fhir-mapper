package com.mdtlabs.coreplatform.fhirmapper.Assessment.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.IQuery;
import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.MedicationDispense;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Observation.ObservationComponentComponent;
import org.hl7.fhir.r4.model.Provenance;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.Assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.fhirmapper.common.CodeDetailsConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AncDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FeverDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ICCMDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.OtherSymptomsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncChildDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncMotherDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncNeonatalDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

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
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Autowired
    private FhirUtils fhirUtils;

    @Autowired
    private RestApiUtil restApiUtil;

    @Autowired
    private PatientService patientService;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    @Override
    public AssessmentDTO createAssessment(AssessmentDTO assessmentDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        //Create Patient
        if (assessmentDTO.isReferred() && (Objects.isNull(assessmentDTO.getPatientReference()) || Objects.isNull(
                assessmentDTO.getMemberId()))) {
            Map<String, String> patientRefDetails = patientService.createPatient(assessmentDTO.getPatientId(), bundle, assessmentDTO.getProvenance());
            assessmentDTO.setMemberId(patientRefDetails.get(Constants.MEMBER_ID));
            assessmentDTO.setPatientReference(patientRefDetails.get(Constants.FHIR_RESOURCE_PATIENT));
        }

        assessmentDTO.setId(fhirAssessmentMapper.createEncounter(assessmentDTO.getEncounter(),
                bundle, assessmentDTO.getAssessmentType()));
        createAssessment(assessmentDTO, bundle);
        createReferralTicket(assessmentDTO, bundle);
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        assessmentDTO.setId(response.get(Constants.FHIR_RESOURCE_ENCOUNTER).get(Constants.ZERO));
        return assessmentDTO;
    }

    /**
     * Create Assessment in FHIR Encounter
     * @param assessmentDTO Assessment Details
     * @param bundle Bundle Object
     */
    private void createAssessment(AssessmentDTO assessmentDTO, Bundle bundle) {
        switch (assessmentDTO.getAssessmentType()) {
            case Constants.ICCM:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getIccm())) {
                    createIccmAssessment(assessmentDTO, bundle);
                    createSummary(assessmentDTO, bundle);
                }
                break;
            case Constants.OTHER_SYMPTOMS:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getOtherSymptoms())) {
                    createOtherSymptoms(assessmentDTO, bundle);
                    createSummary(assessmentDTO, bundle);
                }
                break;
            case Constants.ANC:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getAnc())) {
                    createANCObservation(assessmentDTO, bundle);
                    createSummary(assessmentDTO, bundle);
                }
                break;
            case Constants.PNC:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getPncMother())) {
                    createPNCMotherObservation(assessmentDTO, bundle);
                }
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getPncNeonatal())) {
                    createPNCNeonatalObservation(assessmentDTO, bundle);
                }
                createSummary(assessmentDTO, bundle);
                break;
            case Constants.CHILDHOOD_VISIT:
                if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getPncChild())) {
                    createPNCChildObservation(assessmentDTO, bundle);
                    createSummary(assessmentDTO, bundle);
                }
                break;
        }
    }

    /**
     * Create Observation For Other symptoms
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        Bundle Object
     */
    private void createOtherSymptoms(AssessmentDTO assessmentDTO, Bundle bundle) {
        OtherSymptomsDTO otherSymptomsDTO = assessmentDTO.getAssessmentDetails().getOtherSymptoms();
        if (Boolean.TRUE.equals(otherSymptomsDTO.getFever().getHasFever())) {
            createFever(assessmentDTO, otherSymptomsDTO.getFever(), bundle);
        }
        //createObservation for otherSymptoms
        if (!Objects.isNull(otherSymptomsDTO.getSignsAndSymptoms())) {
            Observation observation = fhirAssessmentMapper.createSignsObservation(otherSymptomsDTO.getSignsAndSymptoms().getSymptoms(),
                    assessmentDTO.getPatientReference(), assessmentDTO.getId(), Constants.SIGNS,
                    otherSymptomsDTO.getSignsAndSymptoms().getOtherConcerningSymptoms());
            if (!Objects.isNull(observation)) {
                fhirAssessmentMapper.addObservationToBundle(observation, bundle, assessmentDTO.getProvenance());
            }
        }
    }

    /**
     * Create Service Request for the Referred Patient
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        FHIR bundle Object
     */
    private void createReferralTicket(AssessmentDTO assessmentDTO, Bundle bundle) {
        String uuidServiceRequest = fhirUtils.getUniqueId();
        ServiceRequest serviceRequest = new ServiceRequest();
        serviceRequest.addIdentifier()
                .setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(assessmentDTO.getPatientStatus());
        serviceRequest.setSubject(new Reference(assessmentDTO.getPatientReference()));
        serviceRequest.setAuthoredOn(assessmentDTO.getProvenance().getCreatedDataTime());
        serviceRequest.setPatientInstruction(assessmentDTO.getReferredReasons());
        serviceRequest.addPerformer(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_PRACTITIONER,
                Constants.FORWARD_SLASH, assessmentDTO.getProvenance().getUserId())));
        serviceRequest.setEncounter(new Reference(assessmentDTO.getId()));
        serviceRequest.setOccurrence(new DateTimeType(assessmentDTO.getSummary().getNextVisitDate()));
        serviceRequest.setNote(
                List.of(new Annotation().setText(assessmentDTO.getSummary().getNotes())));
        if (assessmentDTO.isReferred()) {
            serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.ACTIVE);
            serviceRequest.setIntent(ServiceRequest.ServiceRequestIntent.ORDER);
            // Add referred organization
            serviceRequest.addPerformer(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_ORGANIZATION,
                    Constants.FORWARD_SLASH, assessmentDTO.getSummary().getReferredSiteId())));
            //Add current organization
            serviceRequest.setRequester(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_ORGANIZATION,
                    Constants.FORWARD_SLASH, assessmentDTO.getProvenance().getOrganizationId())));
        } else {
            serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.UNKNOWN);
            serviceRequest.setIntent(ServiceRequest.ServiceRequestIntent.OPTION);
        }

        fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_SERVICE_REQUEST,
                        Constants.FORWARD_SLASH,
                        Constants.FHIR_BASE_URL,
                        uuidServiceRequest),
                StringUtil.concatString(Constants.FHIR_BASE_URL, uuidServiceRequest),
                Bundle.HTTPVerb.POST, serviceRequest, bundle, assessmentDTO.getProvenance());
    }

    /**
     * Create ICCM assessment for a patient
     *
     * @param assessmentDTO assessment Object
     * @param bundle        Bundle Object
     */
    public void createIccmAssessment(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmDto = assessmentDTO.getAssessmentDetails().getIccm();
        createGeneralSignAndNutritionalStatus(assessmentDTO, bundle);
        if (Boolean.TRUE.equals(iccmDto.getDiarrhoea().getHasDiarrhoea())) {
            createDiarrhoea(assessmentDTO, bundle);
        }

        if (Boolean.TRUE.equals(iccmDto.getFever().getHasFever())) {
            createFever(assessmentDTO, iccmDto.getFever(), bundle);
        }

        if (Boolean.TRUE.equals(iccmDto.getCough().getHasCough())) {
            createCough(assessmentDTO, bundle);
        }
    }

    /**
     * Create Summary with fields such as  Notes, isTakenToClinic etc., for Assessment
     *
     * @param assessmentDTO AssessmentDTO object
     * @param bundle        Bundle object
     */
    private void createSummary(AssessmentDTO assessmentDTO, Bundle bundle) {
        String uuid = fhirUtils.getUniqueId();
        Observation observationSummary = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.SUMMARY, null);
        fhirAssessmentMapper.createObservationComponent(assessmentDTO.getSummary().getNotes(),
                Constants.NOTES, observationSummary.getComponent());
        //set Summary Details
        fhirAssessmentMapper.createObservationComponent(assessmentDTO.getSummary().getIsTakenToClinic(),
                Constants.IS_TAKEN_TO_CLINIC, observationSummary.getComponent());
        fhirAssessmentMapper.createObservationComponent(assessmentDTO.getSummary().getReferredSite(),
                Constants.NEAREST_PHU_REFERRED_TO, observationSummary.getComponent());
        fhirAssessmentMapper.createObservationComponent(assessmentDTO.getSummary().getNextVisitDate(),
                Constants.NEXT_VISIT_DATE, observationSummary.getComponent());
        String summaryUrl = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, uuid);
        String fullSummaryUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        fhirUtils.setBundle(summaryUrl,
                fullSummaryUrl,
                Bundle.HTTPVerb.POST,
                observationSummary,
                bundle,
                assessmentDTO.getProvenance());

    }

    /**
     * create GeneralSigns and nutritional status for Patient
     *
     * @param assessmentDTO Assessment Details
     * @param bundle        FHIR bundle object
     */
    private void createGeneralSignAndNutritionalStatus(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmDto = assessmentDTO.getAssessmentDetails().getIccm();

        //createObservation for generalDangerSigns
        fhirAssessmentMapper.createObservation(assessmentDTO.getEncounter(),
                Constants.VOMITING, iccmDto.getGeneralDangerSigns().getIsVomiting(),
                Constants.GENERAL_DANGER_SIGNS, bundle);
        fhirAssessmentMapper.createObservation(assessmentDTO.getEncounter(),
                Constants.BREASTFEED, iccmDto.getGeneralDangerSigns().getIsBreastfeed(),
                Constants.GENERAL_DANGER_SIGNS, bundle);
        fhirAssessmentMapper.createObservation(assessmentDTO.getEncounter(),
                Constants.UNUSUAL_SLEEPY, iccmDto.getGeneralDangerSigns().getIsUnusualSleepy(),
                Constants.GENERAL_DANGER_SIGNS, bundle);
        fhirAssessmentMapper.createObservation(assessmentDTO.getEncounter(),
                Constants.CONVULSION,
                iccmDto.getGeneralDangerSigns().getIsConvulsionPastFewDays(),
                Constants.GENERAL_DANGER_SIGNS,
                bundle);

        //createObservation for NutritionalStatus
        fhirAssessmentMapper.createObservation(assessmentDTO.getEncounter(),
                Constants.OEDEMA_OF_BOTH_FEET,
                iccmDto.getNutritionalStatusDetails().getHasOedemaOfBothFeet(),
                Constants.NUTRITIONAL_STATUS,
                bundle);
        fhirAssessmentMapper.createObservation(assessmentDTO.getEncounter(),
                Constants.MUAC_CODE, Constants.NUTRITIONAL_STATUS,
                iccmDto.getNutritionalStatusDetails().getMuacCode(),
                bundle);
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
                Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuidDiarrhoea);

        Observation observationDiarrhoea = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.DIARRHOEA, Constants.DIARRHOEA);

        fhirAssessmentMapper.createObservationComponent(iccmDto.getDiarrhoea().getIsBloodyDiarrhoea(),
                Constants.BLOODY_DIARRHOEA, observationDiarrhoea.getComponent());
        if (Objects.nonNull(iccmDto.getDiarrhoea().getNumberOfDaysDiarrhoea())) {
            fhirAssessmentMapper.setQuantityToObservation(observationDiarrhoea,
                    new Quantity(iccmDto.getDiarrhoea().getNumberOfDaysDiarrhoea()),
                    Constants.NO_OF_DAYS_OF_DIARRHOEA
            );
        }
        if (Objects.nonNull(iccmDto.getDiarrhoea().getOrsDispensedStatus())) {
            String orsStatus = iccmDto.getDiarrhoea()
                    .getOrsDispensedStatus()
                    .equalsIgnoreCase(Constants.DISPENSED) ? Constants.COMPLETED : Constants.UNKNOWN;
            observationDiarrhoea.addPartOf(new Reference(createMedicationDispense(bundle, Constants.ORS, assessmentDTO,
                    orsStatus)));
        }
        if (Objects.nonNull(iccmDto.getDiarrhoea().getZincDispensedStatus())) {
            String zincStatus = iccmDto.getDiarrhoea()
                    .getZincDispensedStatus()
                    .equalsIgnoreCase(Constants.DISPENSED) ? Constants.COMPLETED : Constants.UNKNOWN;
            observationDiarrhoea.addPartOf(new Reference(createMedicationDispense(bundle, Constants.ZINC, assessmentDTO,
                    zincStatus)));
        }
        if (!Objects.isNull(iccmDto.getDiarrhoea().getDiarrhoeaSigns())) {
            Observation observation = fhirAssessmentMapper.createSignsObservation(iccmDto.getDiarrhoea().getDiarrhoeaSigns(),
                    assessmentDTO.getPatientReference(), assessmentDTO.getId(), Constants.SIGNS,
                    iccmDto.getDiarrhoea().getOtherSigns());
            if (!Objects.isNull(observation)) {
                String signReference = fhirAssessmentMapper.addObservationToBundle(observation, bundle,
                        assessmentDTO.getProvenance());
                observationDiarrhoea.addHasMember(new Reference(signReference));
            }
        }
        fhirUtils.setBundle(urlDiarrhoea, fullUrlDiarrhoea, Bundle.HTTPVerb.POST, observationDiarrhoea, bundle,
                assessmentDTO.getProvenance());
    }

    /**
     * Create Medication Request for the patient
     *
     * @param bundle        Bundle Object
     * @param name          Medication Name
     * @param assessmentDTO Assessment Details
     * @return String medicationRequest reference
     */
    private String createMedicationRequest(Bundle bundle, String name, AssessmentDTO assessmentDTO, String status) {
        String uuidMedication = fhirUtils.getUniqueId();

        MedicationRequest medicationRequest = fhirAssessmentMapper.setMedicationRequest(assessmentDTO, name,
                List.of(), status);
        String medicationUrl = StringUtil.concatString(Constants.FHIR_RESOURCE_MEDICATION_REQUEST,
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                uuidMedication);
        String fullMedicationUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuidMedication);
        fhirUtils.setBundle(medicationUrl, fullMedicationUrl, Bundle.HTTPVerb.POST, medicationRequest, bundle,
                assessmentDTO.getProvenance());
        return medicationUrl;
    }

    /**
     * Create Medication Dispense for the patient
     *
     * @param bundle        Bundle Object
     * @param name          Medication Name
     * @param assessmentDTO Assessment Details
     * @return String medicationDispense reference
     */
    private String createMedicationDispense(Bundle bundle, String name, AssessmentDTO assessmentDTO, String status) {
        String uuidMedication = fhirUtils.getUniqueId();
        MedicationDispense medicationDispense = fhirAssessmentMapper.setMedicationDispense(assessmentDTO, name, status);
        String medicationUrl = StringUtil.concatString(Constants.FHIR_RESOURCE_MEDICATION_DISPENSE,
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, uuidMedication);
        String fullMedicationUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuidMedication);
        fhirUtils.setBundle(medicationUrl, fullMedicationUrl, Bundle.HTTPVerb.POST, medicationDispense, bundle,
                assessmentDTO.getProvenance());
        return medicationUrl;
    }

    /**
     * create DiagnosticReport for patient
     *
     * @param bundle        Bundle Object
     * @param name          Diagnosis Name
     * @param assessmentDTO AssessmentDetails
     * @param result        Diagnosis Result
     * @param reference     Observation Reference
     */
    private void createDiagnosticReport(Bundle bundle,
                                        String name,
                                        AssessmentDTO assessmentDTO,
                                        String result,
                                        String reference) {
        String uuid = fhirUtils.getUniqueId();
        DiagnosticReport diagnosticReport = fhirAssessmentMapper.mapDiagnosticReport(name,
                assessmentDTO,
                result,
                reference);
        String diagnosticReportUrl = StringUtil.concatString(Constants.FHIR_RESOURCE_DIAGNOSTIC_REPORT,
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                uuid);
        String fullDiagnosticReportUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        fhirUtils.setBundle(diagnosticReportUrl,
                fullDiagnosticReportUrl,
                Bundle.HTTPVerb.POST,
                diagnosticReport,
                bundle,
                assessmentDTO.getProvenance());
    }


    /**
     * Create Observation For Fever
     *
     * @param assessmentDTO Assessment Details
     * @param feverDTO      Fever Details
     * @param bundle        Bundle Object
     */
    public void createFever(AssessmentDTO assessmentDTO, FeverDTO feverDTO, Bundle bundle) {
        String uuid = fhirUtils.getUniqueId();
        Observation observationFever = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.FEVER,
                Constants.FEVER);
        createDiagnosticReport(bundle, Constants.RDT_TEST, assessmentDTO, feverDTO.getRdtTest(),
                StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION,
                        Constants.FORWARD_SLASH,
                        Constants.FHIR_BASE_URL,
                        uuid));
        if (Objects.nonNull(feverDTO.getNoOfDaysOfFever())) {
            fhirAssessmentMapper.setQuantityToObservation(observationFever,
                    new Quantity(feverDTO.getNoOfDaysOfFever()),
                    Constants.NO_OF_DAYS_OF_FEVER
            );
        }
        if (Objects.nonNull(feverDTO.getAct())) {
            String actStatus = feverDTO.getAct().equalsIgnoreCase(Constants.DISPENSED) ?
                    Constants.COMPLETED : Constants.UNKNOWN;
            observationFever.addPartOf(new Reference(createMedicationDispense(bundle,
                    Constants.ACT,
                    assessmentDTO,
                    actStatus)));
        }
        if (Objects.nonNull(feverDTO.getTemperature())) {
            Quantity quantityMap = new Quantity();
            quantityMap.setValue(feverDTO.getTemperature());
            quantityMap.setSystem(Constants.TEMPERATURE_SYSTEM);
            quantityMap.setUnit(Constants.TEMPERATURE_UNIT);
            quantityMap.setCode(Constants.TEMPERATURE_CODE);
            fhirAssessmentMapper.setQuantityToObservation(observationFever,
                    quantityMap,
                    Constants.TEMPERATURE
            );
        }
        String feverUrl = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.FORWARD_SLASH,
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
        Observation observationCough = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.COUGH,
                Constants.COUGH);
        if (Objects.nonNull(iccmDto.getCough().getNoOfDaysOfCough())) {
            fhirAssessmentMapper.setQuantityToObservation(observationCough,
                    new Quantity(iccmDto.getCough().getNoOfDaysOfCough()),
                    Constants.NO_OF_DAYS_OF_COUGH
            );
        }
        if (Objects.nonNull(iccmDto.getCough().getBreathPerMinute())) {
            fhirAssessmentMapper.setQuantityToObservation(observationCough,
                    new Quantity(iccmDto.getCough().getBreathPerMinute()),
                    Constants.BREATH_PER_MINUTE
            );
        }
        if (Objects.nonNull(iccmDto.getCough().getAmoxicillin())) {
            String amoxicillinStatus = iccmDto.getCough()
                    .getAmoxicillin()
                    .equalsIgnoreCase(Constants.DISPENSED) ? Constants.COMPLETED : Constants.UNKNOWN;
            observationCough.addPartOf(new Reference(createMedicationDispense(bundle, Constants.AMOXICILLIN,
                    assessmentDTO, amoxicillinStatus)));
        }
        fhirAssessmentMapper.createObservationComponent(iccmDto.getCough().getChestInDrawing(), Constants.CHEST_DRAWING,
                observationCough.getComponent());
        String coughUrl = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, uuid);
        String fullCoughUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);

        fhirUtils.setBundle(coughUrl,
                fullCoughUrl,
                Bundle.HTTPVerb.POST,
                observationCough,
                bundle,
                assessmentDTO.getProvenance());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ResponseEntity<FhirResponseDTO> createTB(AssessmentDTO assessmentDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String uuid = fhirUtils.getUniqueId();
        String patientReference = "";

        Encounter encounter = fhirAssessmentMapper.setEncounter(new Encounter(),
                assessmentDTO.getEncounter(),
                assessmentDTO.getAssessmentType());
        String encounterReference = StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER, Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, uuid);
        fhirUtils.setBundle(encounterReference,
                StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                Bundle.HTTPVerb.POST,
                encounter,
                bundle,
                assessmentDTO.getProvenance());
        fhirAssessmentMapper.createObservation(assessmentDTO.getEncounter(), Constants.HAS_COUGH, assessmentDTO.getAssessmentDetails().getTb().isHasCough(),
                assessmentDTO.getAssessmentType(),
                bundle);
        fhirAssessmentMapper.createObservation(assessmentDTO.getEncounter(),
                Constants.COUGH_LASTED_THAN_2_WEEKS,
                assessmentDTO.getAssessmentDetails().getTb().isCoughLastedThan2Weeks(),
                assessmentDTO.getAssessmentType(),
                bundle);
        fhirAssessmentMapper.createObservation(assessmentDTO.getEncounter(), Constants.HAS_FEVER, assessmentDTO.getAssessmentDetails().getTb().isHasFever(),
                assessmentDTO.getAssessmentType(),
                bundle);
        fhirAssessmentMapper.createObservation(assessmentDTO.getEncounter(),
                Constants.WEIGHT_LOSS,
                assessmentDTO.getAssessmentDetails().getTb().isWeightLoss(),
                assessmentDTO.getAssessmentType(),
                bundle);
        return restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
    }

    /**
     * Creates ANC observation.
     *
     * @param assessment assessment Details
     * @param bundle Bundle Object
     */
    private void createANCObservation(AssessmentDTO assessment, Bundle bundle) {
        AncDTO anc = assessment.getAssessmentDetails().getAnc();
        Observation ancObservation = fhirAssessmentMapper.setObservation(assessment.getEncounter(),
                CodeDetailsConstants.ANC, CodeDetailsConstants.ANC);
        ancObservation.setComponent(createComponentsForAnc(anc));
        String refUrl = fhirAssessmentMapper.addObservationToBundle(ancObservation, bundle, assessment.getProvenance());
        String fancidarTabletStatus = anc.getTakesFancidarTablets() ? Constants.COMPLETED : Constants.UNKNOWN;
        ancObservation.addPartOf(new Reference(createMedicationDispense(bundle,
                CodeDetailsConstants.TAKES_FANCIDAR_TABLETS,
                assessment,
                fancidarTabletStatus)));
        if (!Objects.isNull(anc.getAncSigns()) && !anc.getAncSigns().isEmpty()) {
            Observation observation =
                    fhirAssessmentMapper.createSignsObservation(anc.getAncSigns(),
                    assessment.getPatientReference(), assessment.getId(), Constants.SIGNS,
                    anc.getOtherSigns());
            if (!Objects.isNull(observation)) {
                String signReference = fhirAssessmentMapper.addObservationToBundle(observation, bundle,
                        assessment.getProvenance());
                ancObservation.addHasMember(new Reference(signReference));
            }
        }
    }

    /**
     * Creates a list of components to observation for ANC.
     *
     * @param anc Anc Details
     * @return List<ObservationComponentComponent>
     */
    private List<ObservationComponentComponent> createComponentsForAnc(AncDTO anc) {
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(anc.getLastMenstrualPeriod(),
                CodeDetailsConstants.LAST_MENSTRUAL_PERIOD,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(anc.getIsMalePartnerPresent(),
                CodeDetailsConstants.IS_MALE_PARTNER_PRESENT,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(anc.getSleepsUnderBedNet(),
                CodeDetailsConstants.SLEEPS_UNDER_BED_NET,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(anc.getEatsMoreThanBefore(),
                CodeDetailsConstants.EATS_MORE_THAN_BEFORE,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(anc.getTakesIronFloatTablets(),
                CodeDetailsConstants.TAKES_IRON_FLOAT_TABLETS,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(anc.getPriorityPregnancy(),
                CodeDetailsConstants.PRIORITY_PREGNANCY,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(anc.getMiscarriage(),
                CodeDetailsConstants.MISCARRIAGE,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(anc.getPlaceOfDelivery(),
                CodeDetailsConstants.PLACE_OF_DELIVERY,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(anc.getEats4GroupIronVitARichFoods(),
                CodeDetailsConstants.EATS_4GROUP_IRON_VITA_RICH_FOODS,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(anc.getGestationalAge(),
                CodeDetailsConstants.GESTATIONAL_AGE,
                componentComponents);
        return componentComponents;
    }

    /**
     * Creates Danger signs.
     *
     * @param dangerSigns sign name
     * @param encounterRef ref
     * @param observation Observation Object
     * @return Observation
     */
    private Observation createDangerSigns(List<String> dangerSigns,
                                          String encounterRef,
                                          Observation observation) {
        observation.setEncounter(new Reference(encounterRef));
        for (String sign : dangerSigns) {
            observation.getComponent().add(fhirAssessmentMapper.createObservationComponent(sign));
        }
        return observation;
    }

    /**
     * Creates ANC observation.
     *
     * @param assessment Assessment Details
     * @param bundle Bundle Object
     */
    private void createPNCMotherObservation(AssessmentDTO assessment, Bundle bundle) {
        PncMotherDTO pnc = assessment.getAssessmentDetails().getPncMother();
        Observation pncObservation = fhirAssessmentMapper.setObservation(assessment.getEncounter(),
                CodeDetailsConstants.PNC, CodeDetailsConstants.PNC);
        pncObservation.setComponent(createComponentsForPncMother(pnc));
        String refUrl = fhirAssessmentMapper.addObservationToBundle(pncObservation, bundle, assessment.getProvenance());
        if (!Objects.isNull(pnc.getPncMotherSigns()) && !pnc.getPncMotherSigns().isEmpty()) {
            Observation observation =
                    fhirAssessmentMapper.createSignsObservation(pnc.getPncMotherSigns(),
                            assessment.getPatientReference(), assessment.getId(), Constants.SIGNS,
                            pnc.getOtherSigns());
            if (!Objects.isNull(observation)) {
                String signReference = fhirAssessmentMapper.addObservationToBundle(observation, bundle,
                        assessment.getProvenance());
                pncObservation.addHasMember(new Reference(signReference));
            }
        }

    }

    /**
     * Creates a ANC observation.
     *
     * @param assessment Assessment Details
     * @param bundle Bundle Object
     */
    private void createPNCNeonatalObservation(AssessmentDTO assessment, Bundle bundle) {
        PncNeonatalDTO pnc = assessment.getAssessmentDetails().getPncNeonatal();
        Observation pncObservation = fhirAssessmentMapper.setObservation(assessment.getEncounter(),
                CodeDetailsConstants.PNC_NEONATAL, CodeDetailsConstants.PNC_NEONATAL);
        pncObservation.setComponent(createComponentsForPncNeonatal(pnc));
        String refUrl = fhirAssessmentMapper.addObservationToBundle(pncObservation, bundle, assessment.getProvenance());
        if (!Objects.isNull(pnc.getPncNeonatalSigns()) && !pnc.getPncNeonatalSigns().isEmpty()) {
            Observation observation =
                    fhirAssessmentMapper.createSignsObservation(pnc.getPncNeonatalSigns(),
                            assessment.getPatientReference(), assessment.getId(), Constants.SIGNS,
                            pnc.getOtherSigns());
            if (!Objects.isNull(observation)) {
                String signReference = fhirAssessmentMapper.addObservationToBundle(observation, bundle,
                        assessment.getProvenance());
                pncObservation.addHasMember(new Reference(signReference));
            }
        }
    }

    /**
     * Creates a PNC child observation.
     *
     * @param assessment
     * @param bundle
     */
    private void createPNCChildObservation(AssessmentDTO assessment, Bundle bundle) {
        PncChildDTO pnc = assessment.getAssessmentDetails().getPncChild();
        Observation pncObservation = fhirAssessmentMapper.setObservation(assessment.getEncounter(),
                CodeDetailsConstants.PNC_CHILD, CodeDetailsConstants.PNC_CHILD);
        pncObservation.setComponent(createComponentsForPncChild(pnc));
        String refUrl = fhirAssessmentMapper.addObservationToBundle(pncObservation, bundle, assessment.getProvenance());
        if (!Objects.isNull(pnc.getPncChildSigns()) && !pnc.getPncChildSigns().isEmpty()) {
            Observation observation =
                    fhirAssessmentMapper.createSignsObservation(pnc.getPncChildSigns(),
                            assessment.getPatientReference(), assessment.getId(), Constants.SIGNS,
                            pnc.getOtherSigns());
            if (!Objects.isNull(observation)) {
                String signReference = fhirAssessmentMapper.addObservationToBundle(observation, bundle,
                        assessment.getProvenance());
                pncObservation.addHasMember(new Reference(signReference));
            }
        }
    }

    /**
     * Creates a list of components to observation for PNC Mother.
     *
     * @param pnc   Anc Details
     * @return List<ObservationComponentComponent>
     */
    private List<ObservationComponentComponent> createComponentsForPncMother(PncMotherDTO pnc) {
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(pnc.getDateOfDelivery(),
                CodeDetailsConstants.DATE_OF_DELIVERY,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getNoOfNeonates(),
                CodeDetailsConstants.NO_OF_NEONATES,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getChlorhexidine(),
                CodeDetailsConstants.CHLORHEXIDINE,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getFatherPresent(),
                CodeDetailsConstants.FATHER_PRESENT,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getExclusivelyBreastfeeding(),
                CodeDetailsConstants.EXCLUSIVELY_BREASTFEEDING,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getSleepsUnderBedNet(),
                CodeDetailsConstants.SLEEPS_UNDER_BED_NET,
                componentComponents);
        return componentComponents;
    }

    /**
     * Creates a list of components to observation for PNC Neonatal.
     *
     * @param pnc PNC Details
     * @return List<ObservationComponentComponent>
     */
    private List<ObservationComponentComponent> createComponentsForPncNeonatal(PncNeonatalDTO pnc) {
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(pnc.getDeathOfNewborn(),
                CodeDetailsConstants.DEATH_OF_NEW_BORN,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getLowBirthWeight(),
                CodeDetailsConstants.LOW_BIRTH_WEIGHT,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getNewbornReferredToSBCU(),
                CodeDetailsConstants.NEWBORN_REFERRED_TO_SBCU,
                componentComponents);
        return componentComponents;
    }

    /**
     * Creates a list of components to observation for PNC Child.
     *
     * @param pnc PNC Details
     * @return List<ObservationComponentComponent>
     */
    private List<ObservationComponentComponent> createComponentsForPncChild(PncChildDTO pnc) {
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(pnc.getExclusivelyBreastfeeding(),
                CodeDetailsConstants.EXCLUSIVELY_BREASTFEEDING,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getFatherPresent(),
                CodeDetailsConstants.FATHER_PRESENT,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getMuac(), CodeDetailsConstants.MUAC, componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getDeathOfBaby(),
                CodeDetailsConstants.DEATH_OF_BABY,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getFedFrom4FoodGroups(),
                CodeDetailsConstants.FED_FROM_4FOOD_GROUPS,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getMotherOrPartnerUsingFamilyPlanning(),
                CodeDetailsConstants.MOTHER_OR_PARTNER_USING_FAMILY_PLANNING,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getTakingMinimumMealsPerDay(),
                CodeDetailsConstants.TAKING_MINIMUM_MEALS_PER_DAY,
                componentComponents);
        fhirAssessmentMapper.createObservationComponent(pnc.getSleepsUnderBedNet(),
                CodeDetailsConstants.SLEEPS_UNDER_BED_NET,
                componentComponents);
        return componentComponents;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ReferralTicketDTO> getReferralTicketes(String patientId, String serviceRequestId) {
        List<ReferralTicketDTO> referralTicketDTOS = new ArrayList<>();
        Bundle bundle = getServiceRequestByPatientId(patientId, serviceRequestId, Boolean.TRUE);
        Map<String, Resource> resourceMap = new HashMap<>();
        List<Map<String, Object>> referredDates = new ArrayList<>();

        if (bundle.getEntry().isEmpty()) {
            throw new Validation(1008);
        }
        //Create Resource Map
        bundle.getEntry().forEach(entry -> {
            String resourceType = String.valueOf(entry.getResource().getResourceType());
            resourceMap.put(StringUtil.concatString(resourceType, Constants.FORWARD_SLASH,
                            fhirUtils.getIdFromHistoryUrl(entry.getResource().getId())),
                    entry.getResource());
        });

        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            ReferralTicketDTO referralTicketDTO = new ReferralTicketDTO();

            if (Constants.FHIR_RESOURCE_SERVICE_REQUEST.equals(String.valueOf(entry.getResource().getResourceType()))) {
                ServiceRequest serviceRequest = (ServiceRequest) entry.getResource();
                String id = fhirUtils.getIdFromHistoryUrl(serviceRequest.getId());
                Map<String, Object> referredDate = new HashMap<>();
                referredDate.put(Constants.ID, id);
                referredDate.put(Constants.DATE, serviceRequest.getAuthoredOn());
                referredDates.add(referredDate);

                if (referralTicketDTOS.isEmpty()) {
                    referralTicketDTO = fhirAssessmentMapper.setReferralTicket(serviceRequest, referralTicketDTO, resourceMap);
                    referralTicketDTOS.add(referralTicketDTO);
                }
            }
        }

        if (!referralTicketDTOS.isEmpty()) {
            referralTicketDTOS.getFirst().setReferredDates(referredDates);
        }
        return referralTicketDTOS;
    }

    /**
     * Return ServiceRequest Based on patientId and req Id
     *
     * @param patientFhirId    patient FHIR id
     * @param serviceRequestId Service request Id
     * @return Bundle Object
     */
    private Bundle getServiceRequestByPatientId(String patientFhirId, String serviceRequestId, Boolean includeResources) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        IQuery<?> query = client.search().forResource(ServiceRequest.class)
                .sort().descending(ServiceRequest.RES_ID)
                .where(ServiceRequest.SUBJECT.hasId(StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT,
                        Constants.FORWARD_SLASH, patientFhirId)))
                .where(ServiceRequest.STATUS.exactly().identifier(Constants.ACTIVE));

        if (Boolean.TRUE.equals(includeResources)) {
            query = query.include(ServiceRequest.INCLUDE_PERFORMER)
                    .include(ServiceRequest.INCLUDE_ENCOUNTER).include(ServiceRequest.INCLUDE_SUBJECT)
                    .revInclude(Provenance.INCLUDE_TARGET);
        }

        if (!Objects.isNull(patientFhirId)) {
            query = query.where(ServiceRequest.SUBJECT.hasId(
                    StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT, Constants.FORWARD_SLASH, patientFhirId)));
        }

        if (!Objects.isNull(serviceRequestId)) {
            query = query.where(ServiceRequest.RES_ID.exactly().identifier(
                    StringUtil.concatString(Constants.FHIR_RESOURCE_SERVICE_REQUEST, Constants.FORWARD_SLASH, serviceRequestId)));
        }

        return query.returnBundle(Bundle.class).execute();
    }

}
