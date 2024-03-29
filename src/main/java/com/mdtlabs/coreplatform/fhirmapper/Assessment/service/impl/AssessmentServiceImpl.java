package com.mdtlabs.coreplatform.fhirmapper.Assessment.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.IQuery;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.MedicationDispense;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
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
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Autowired
    private FhirUtils fhirUtils;

    @Autowired
    private RestApiUtil restApiUtil;

    @Autowired
    private HouseholdService householdService;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    @Override
    public AssessmentDTO createAssessment(AssessmentDTO assessmentDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String uuid = fhirUtils.getUniqueId();
        assessmentDTO.setCodes(fhirUtils.getCodeDetails());

        //Create Patient
        if (assessmentDTO.isReferred() && (Objects.isNull(assessmentDTO.getPatientReference()) || Objects.isNull(
                assessmentDTO.getMemberId()))) {
            HouseholdMemberDTO member = householdService.getHouseholdMemberByPatientId(assessmentDTO.getPatientId());
            assessmentDTO.setMemberId(member.getId());
            assessmentDTO.setPatientReference(createPatient(member, bundle, assessmentDTO.getProvenance()));
        }

        //Create Encounter
        assessmentDTO.setId(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER,
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                uuid));
        Encounter encounter = fhirAssessmentMapper.setEncounter(new Encounter(),
                assessmentDTO.getEncounter(),
                assessmentDTO.getAssessmentType());
        updatePreviousEncounters(assessmentDTO, bundle);
        fhirUtils.setBundle(assessmentDTO.getId(),
                StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                Bundle.HTTPVerb.POST,
                encounter,
                bundle,
                assessmentDTO.getProvenance());

        if (Constants.ICCM.equals(assessmentDTO.getAssessmentType())) {
            if (null != assessmentDTO.getAssessmentDetails().getIccm().getType() && Constants.OTHER_SYMPTOMS.equals(assessmentDTO.getAssessmentDetails().getIccm().getType())) {
                createOtherSymptoms(assessmentDTO, bundle);
            } else {
                createIccmAssessment(assessmentDTO, bundle);
                createSummary(assessmentDTO, bundle);
            }
        }
        if (Constants.ANC.equals(assessmentDTO.getAssessmentType())
                && !Objects.isNull(assessmentDTO.getAssessmentDetails().getAnc())) {
            createANCObservation(assessmentDTO, bundle);
            createSummary(assessmentDTO, bundle);
        }
        if (Constants.PNC.equals(assessmentDTO.getAssessmentType())) {
            if (!Objects.isNull(assessmentDTO.getAssessmentDetails().getPncMother())) {
                createPNCMotherObservation(assessmentDTO, bundle);
            }
            if (!Objects.isNull(assessmentDTO.getAssessmentDetails().getPncNeonatal())) {
                createPNCNeonatalObservation(assessmentDTO, bundle);
            }
            createSummary(assessmentDTO, bundle);
        }
        if (Constants.CHILDHOOD_VISIT.equals(assessmentDTO.getAssessmentType())
                && !Objects.isNull(assessmentDTO.getAssessmentDetails().getPncChild())) {
            createPNCChildObservation(assessmentDTO, bundle);
            createSummary(assessmentDTO, bundle);
        }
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
     * update Previous encounter details
     *
     * @param assessmentDTO Assessment Details
     * @param bundle Bundle Object
     */
    private void updatePreviousEncounters(AssessmentDTO assessmentDTO, Bundle bundle) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        Bundle bundleEncounter = client.search().forResource(Encounter.class)
               // .sort().descending(Encounter.RES_ID)
                .where(Encounter.IDENTIFIER.exactly().systemAndValues(Constants.FHIR_ENCOUNTER_TYPE, assessmentDTO.getAssessmentType()))
                .returnBundle(Bundle.class).execute();
        bundleEncounter.getEntry().forEach(entry -> {
            Encounter encounter = (Encounter) entry.getResource();
            //set status History
            Encounter.StatusHistoryComponent statusHistoryComponent = new Encounter.StatusHistoryComponent();
            statusHistoryComponent.setStatus(Encounter.EncounterStatus.FINISHED);
            encounter.setStatusHistory(List.of(statusHistoryComponent));
            String id = fhirUtils.getIdFromHistoryUrl(encounter.getId());
            String url = StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER,
                    Constants.FORWARD_SLASH, id);
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, id);
            fhirUtils.setBundle(url,
                    fullUrl,
                    Bundle.HTTPVerb.PUT,
                    encounter,
                    bundle,
                    assessmentDTO.getProvenance());
        });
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
     * @param symptoms           List of symptoms
     * @param bundle             Bundle Object
     * @param provenance         created user Details
     * @param encounterReference encounter Reference
     * @param codes              Codes list
     */
    private void createSymptomsObservation(List<String> symptoms,
                                           Bundle bundle,
                                           ProvenanceDTO provenance,
                                           String encounterReference,
                                           Map<String, List<MetaCodeDetails>> codes) {
        String uuidSymptom = fhirUtils.getUniqueId();
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(Constants.FHIR_OBSERVATION_ID_CODE).setValue(Constants.SYMPTOMS);
        observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
        observation.setEncounter(new Reference(encounterReference));

        symptoms.forEach(symptom -> fhirAssessmentMapper.createObservationComponent(Boolean.TRUE,
                symptom,
                observation.getComponent(),
                codes));

        String urlSymptom = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.FORWARD_SLASH,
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
     * @param bundle        FHIR bundle Object
     */
    private void createReferralTicket(AssessmentDTO assessmentDTO, Bundle bundle) {
        String uuidServiceRequest = fhirUtils.getUniqueId();
        ServiceRequest serviceRequest = new ServiceRequest();
        serviceRequest.addIdentifier()
                .setSystem(Constants.EXAMPLE_SYSTEM_URL)
                .setValue(assessmentDTO.getPatientStatus());
        serviceRequest.setSubject(new Reference(assessmentDTO.getPatientReference()));
        serviceRequest.setAuthoredOn(assessmentDTO.getProvenance().getCreatedDataTime());
        serviceRequest.setPatientInstruction(assessmentDTO.getReferredReasons());
        serviceRequest.addPerformer(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_PRACTITIONER,
                Constants.FORWARD_SLASH, assessmentDTO.getProvenance().getUserId())));
        serviceRequest.setEncounter(new Reference(assessmentDTO.getId()));
        serviceRequest.setOccurrence(new DateTimeType(assessmentDTO.getSummary().getNextVisitDate()));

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
            createFever(assessmentDTO, bundle);
        }

        if (Boolean.TRUE.equals(iccmDto.getCough().getHasCough())) {
            createCough(assessmentDTO, bundle);
        }
    }

    /**
     * Create Summary with fields such as  Notes, isAbleToGoClinic etc., for Assessment
     *
     * @param assessmentDTO AssessmentDTO object
     * @param bundle        Bundle object
     */
    private void createSummary(AssessmentDTO assessmentDTO, Bundle bundle) {
        String uuid = fhirUtils.getUniqueId();
        Observation observationSummary = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.SUMMARY, null, assessmentDTO.getCodes());
        fhirAssessmentMapper.createObservationComponent(assessmentDTO.getSummary().getNotes(),
                Constants.NOTES, observationSummary.getComponent(), Map.of());
        //set Summary Details
        fhirAssessmentMapper.createObservationComponent(assessmentDTO.getSummary().getIsAbleToGoClinic(),
                Constants.IS_ABLE_TO_GO_CLINIC, observationSummary.getComponent(), Map.of());
        fhirAssessmentMapper.createObservationComponent(assessmentDTO.getSummary().getReferredSite(),
                Constants.NEAREST_PHU_REFERRED_TO, observationSummary.getComponent(), Map.of());
        fhirAssessmentMapper.createObservationComponent(assessmentDTO.getSummary().getNextVisitDate(),
                Constants.NEXT_VISIT_DATE, observationSummary.getComponent(), Map.of());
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
        createObservation(assessmentDTO, Constants.VOMITING, iccmDto.getGeneralDangerSigns().getIsVomiting(),
                Constants.GENERAL_DANGER_SIGNS, bundle);
        createObservation(assessmentDTO, Constants.BREASTFEED, iccmDto.getGeneralDangerSigns().getIsBreastfeed(),
                Constants.GENERAL_DANGER_SIGNS, bundle);
        createObservation(assessmentDTO, Constants.UNUSUAL_SLEEPY, iccmDto.getGeneralDangerSigns().getIsUnusualSleepy(),
                Constants.GENERAL_DANGER_SIGNS, bundle);
        createObservation(assessmentDTO,
                Constants.CONVULSION,
                iccmDto.getGeneralDangerSigns().getIsConvulsionPastFewDays(),
                Constants.GENERAL_DANGER_SIGNS,
                bundle);

        //createObservation for NutritionalStatus
        createObservation(assessmentDTO,
                Constants.OEDEMA_OF_BOTH_FEET,
                iccmDto.getNutritionalStatusDetails().getHasOedemaOfBothFeet(),
                Constants.NUTRITIONAL_STATUS,
                bundle);
        createObservation(assessmentDTO, Constants.MUAC_CODE, Constants.NUTRITIONAL_STATUS,
                iccmDto.getNutritionalStatusDetails().getMuacCode(),
                bundle);
    }

    /**
     * Create New patient in FHIR
     *
     * @param householdMemberDTO householdMemberDTO Details
     * @param bundle             Bundle Object
     * @return String Patient Reference
     */
    public String createPatient(HouseholdMemberDTO householdMemberDTO, Bundle bundle, ProvenanceDTO provenance) {
        validatePatient(householdMemberDTO);
        String url = StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT, Constants.FORWARD_SLASH);
        if (!Objects.isNull(householdMemberDTO.getPatientReference())) {
            url = StringUtil.concatString(url, householdMemberDTO.getPatientReference());
        } else {
            String uuid = fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            url = StringUtil.concatString(url, Constants.FHIR_BASE_URL, uuid);
            Patient patient = fhirAssessmentMapper.setPatient(new Patient(),
                    householdMemberDTO,
                    provenance.getUserId());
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
        Bundle bundle = client.search().forResource(Patient.class)
                .where(Patient.IDENTIFIER.exactly()
                        .systemAndValues(Constants.FHIR_PATIENT_ID_CODE, householdMemberDTO.getPatientId()))
                .returnBundle(Bundle.class).execute();
        if (!bundle.getEntry().isEmpty()) {
            bundle.getEntry().forEach(entry -> {
                Patient patient = (Patient) entry.getResource();
                householdMemberDTO.setPatientReference(fhirUtils.getIdFromHistoryUrl(patient.getId()));
            });
        }
    }

    /**
     * Create Observation for yes or no questions
     *
     * @param assessmentDTO Assessment Details
     * @param name          QuestionName
     * @param value         answer value
     * @param identifier    observation unique value
     * @param bundle        Bundle Object
     */
    public void createObservation(AssessmentDTO assessmentDTO,
                                  String name,
                                  Boolean value,
                                  String identifier,
                                  Bundle bundle) {
        if (!Objects.isNull(value)) {
            String uuid = fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            String url = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION,
                    Constants.FORWARD_SLASH,
                    Constants.FHIR_BASE_URL,
                    uuid);
            Observation observation = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                    name,
                    identifier,
                    assessmentDTO.getCodes());
            fhirAssessmentMapper.setValuesToObservation(observation, null, value, null);
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle, assessmentDTO.getProvenance());
        }
    }

    /**
     * Create Observation for String answer questions
     *
     * @param assessmentDTO Assessment Details
     * @param name          QuestionName
     * @param identifier    unique value
     * @param valueString   answer value
     * @param bundle        Bundle Object with observation
     */
    private void createObservation(AssessmentDTO assessmentDTO,
                                   String name,
                                   String identifier,
                                   String valueString,
                                   Bundle bundle) {
        if (!Objects.isNull(valueString)) {
            String uuid = fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            String url = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION,
                    Constants.FORWARD_SLASH,
                    Constants.FHIR_BASE_URL,
                    uuid);
            Observation observation = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                    name,
                    identifier,
                    assessmentDTO.getCodes());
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
                Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuidDiarrhoea);

        Observation observationDiarrhoea = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.DIARRHOEA, Constants.DIARRHOEA, assessmentDTO.getCodes());

        fhirAssessmentMapper.createObservationComponent(iccmDto.getDiarrhoea().getIsBloodyDiarrhoea(),
                Constants.BLOODY_DIARRHOEA, observationDiarrhoea.getComponent(), assessmentDTO.getCodes());
        fhirAssessmentMapper.setQuantityToObservation(observationDiarrhoea,
                new Quantity(iccmDto.getDiarrhoea().getNumberOfDaysDiarrhoea()),
                Constants.NO_OF_DAYS_OF_DIARRHOEA,
                assessmentDTO.getCodes());
        String orsStatus = iccmDto.getDiarrhoea()
                .getOrsDispensedStatus()
                .equalsIgnoreCase(Constants.DISPENSED) ? Constants.COMPLETED : Constants.UNKNOWN;
        String zincStatus = iccmDto.getDiarrhoea()
                .getZincDispensedStatus()
                .equalsIgnoreCase(Constants.DISPENSED) ? Constants.COMPLETED : Constants.UNKNOWN;
        observationDiarrhoea.addPartOf(new Reference(createMedicationDispense(bundle, Constants.ZINC, assessmentDTO,
                zincStatus)));
        observationDiarrhoea.addPartOf(new Reference(createMedicationDispense(bundle, Constants.ORS, assessmentDTO,
                orsStatus)));

        if (!Objects.isNull(iccmDto.getDiarrhoea().getDiarrhoeaSigns())) {
            String signReference = createSignsObservation(iccmDto.getDiarrhoea().getDiarrhoeaSigns(),
                    bundle,
                    assessmentDTO.getProvenance(),
                    assessmentDTO.getId(),
                    assessmentDTO.getCodes());
            observationDiarrhoea.addHasMember(new Reference(signReference));
        }
        fhirUtils.setBundle(urlDiarrhoea, fullUrlDiarrhoea, Bundle.HTTPVerb.POST, observationDiarrhoea, bundle,
                assessmentDTO.getProvenance());
    }

    /**
     * Create Observation for Symptoms list
     *
     * @param signs              List of symptoms
     * @param bundle             Bundle Object
     * @param provenance         created user Details
     * @param encounterReference encounter Reference
     * @param codes              Codes list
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

        String urlSign = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.FORWARD_SLASH,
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
        MedicationDispense medicationDispense = fhirAssessmentMapper.setMedicationDispense(assessmentDTO, name,
                List.of(), status);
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
     * @param bundle        Bundle Object
     */
    public void createFever(AssessmentDTO assessmentDTO, Bundle bundle) {
        ICCMDTO iccmDto = assessmentDTO.getAssessmentDetails().getIccm();
        String uuid = fhirUtils.getUniqueId();
        Quantity quantityMap = new Quantity();
        Map<String, FhirCodeDTO> codes = new HashMap<>();
        Observation observationFever = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.FEVER,
                Constants.FEVER, assessmentDTO.getCodes());
        createDiagnosticReport(bundle, Constants.RDT_TEST, assessmentDTO, iccmDto.getFever().getRdtTest(),
                StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION,
                        Constants.FORWARD_SLASH,
                        Constants.FHIR_BASE_URL,
                        uuid));
        fhirAssessmentMapper.setQuantityToObservation(observationFever,
                new Quantity(iccmDto.getFever().getNoOfDaysOfFever()),
                Constants.NO_OF_DAYS_OF_FEVER,
                assessmentDTO.getCodes());
        String actStatus = iccmDto.getFever().getAct().equalsIgnoreCase(Constants.DISPENSED) ?
                Constants.COMPLETED : Constants.UNKNOWN;
        observationFever.addPartOf(new Reference(createMedicationDispense(bundle,
                Constants.ACT,
                assessmentDTO,
                actStatus)));
        quantityMap.setValue(iccmDto.getFever().getTemperature());
        quantityMap.setSystem(Constants.TEMPERATURE_SYSTEM);
        quantityMap.setUnit(Constants.TEMPERATURE_UNIT);
        quantityMap.setCode(Constants.TEMPERATURE_CODE);
        fhirAssessmentMapper.setQuantityToObservation(observationFever,
                quantityMap,
                Constants.TEMPERATURE,
                assessmentDTO.getCodes());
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
        Map<String, FhirCodeDTO> codes = new HashMap<>();
        Observation observationCough = fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.COUGH,
                Constants.COUGH,
                assessmentDTO.getCodes());
        fhirAssessmentMapper.setQuantityToObservation(observationCough,
                new Quantity(iccmDto.getCough().getNoOfDaysOfCough()),
                Constants.NO_OF_DAYS_OF_COUGH,
                assessmentDTO.getCodes());
        fhirAssessmentMapper.setQuantityToObservation(observationCough,
                new Quantity(iccmDto.getCough().getBreathPerMinute()),
                Constants.BREATH_PER_MINUTE,
                assessmentDTO.getCodes());
        String amoxicillinStatus = iccmDto.getCough()
                .getAmoxicillin()
                .equalsIgnoreCase(Constants.DISPENSED) ? Constants.COMPLETED : Constants.UNKNOWN;
        observationCough.addPartOf(new Reference(createMedicationDispense(bundle, Constants.AMOXICILLIN,
                assessmentDTO, amoxicillinStatus)));
        fhirAssessmentMapper.createObservationComponent(iccmDto.getCough().getChestInDrawing(), Constants.CHEST_DRAWING,
                observationCough.getComponent(), assessmentDTO.getCodes());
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
        createObservation(assessmentDTO, Constants.HAS_COUGH, assessmentDTO.getAssessmentDetails().getTb().isHasCough(),
                assessmentDTO.getAssessmentType(),
                bundle);
        createObservation(assessmentDTO,
                Constants.COUGH_LASTED_THAN_2_WEEKS,
                assessmentDTO.getAssessmentDetails().getTb().isCoughLastedThan2Weeks(),
                assessmentDTO.getAssessmentType(),
                bundle);
        createObservation(assessmentDTO, Constants.HAS_FEVER, assessmentDTO.getAssessmentDetails().getTb().isHasFever(),
                assessmentDTO.getAssessmentType(),
                bundle);
        createObservation(assessmentDTO,
                Constants.WEIGHT_LOSS,
                assessmentDTO.getAssessmentDetails().getTb().isWeightLoss(),
                assessmentDTO.getAssessmentType(),
                bundle);
        return restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
    }


    /**
     * Adds  observation to the bundle.
     *
     * @param observation
     * @param bundle
     * @param provenanceDTO
     * @return String
     */
    private String addObservationToBundle(Observation observation, Bundle bundle, ProvenanceDTO provenanceDTO) {
        String uuid = fhirUtils.getUniqueId();
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        String url = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION,
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                uuid);
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle, provenanceDTO);
        return url;
    }

    /**
     * Creates a ANC observation.
     *
     * @param assessment
     * @param bundle
     */
    private void createANCObservation(AssessmentDTO assessment, Bundle bundle) {
        AncDTO anc = assessment.getAssessmentDetails().getAnc();
        Observation ancObservation = fhirAssessmentMapper.setObservation(assessment.getEncounter(),
                CodeDetailsConstants.ANC, CodeDetailsConstants.ANC, assessment.getCodes());
        ancObservation.setComponent(createComponentsForAnc(anc, assessment.getCodes()));
        String refUrl = addObservationToBundle(ancObservation, bundle, assessment.getProvenance());
        String fancidarTabletStatus = anc.getTakesFancidarTablets() ? Constants.COMPLETED : Constants.UNKNOWN;
        ancObservation.addPartOf(new Reference(createMedicationDispense(bundle,
                CodeDetailsConstants.TAKES_FANCIDAR_TABLETS,
                assessment,
                fancidarTabletStatus)));
        if (!Objects.isNull(anc.getDangerSigns()) && !anc.getDangerSigns().isEmpty()) {
            Observation signs = fhirAssessmentMapper.setObservation(assessment.getEncounter(),
                    CodeDetailsConstants.ANC, CodeDetailsConstants.ANC, assessment.getCodes());;
            signs.addHasMember(new Reference(refUrl));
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
    private List<ObservationComponentComponent> createComponentsForAnc(AncDTO anc,
                                                                       Map<String, List<MetaCodeDetails>> codes) {
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(anc.getLastMenstrualPeriod(),
                CodeDetailsConstants.LAST_MENSTRUAL_PERIOD,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(anc.getIsMalePartnerPresent(),
                CodeDetailsConstants.IS_MALE_PARTNER_PRESENT,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(anc.getSleepsUnderBedNet(),
                CodeDetailsConstants.SLEEPS_UNDER_BED_NET,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(anc.getEatsMoreThanBefore(),
                CodeDetailsConstants.EATS_MORE_THAN_BEFORE,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(anc.getTakesIronFloatTablets(),
                CodeDetailsConstants.TAKES_IRON_FLOAT_TABLETS,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(anc.getPriorityPregnancy(),
                CodeDetailsConstants.PRIORITY_PREGNANCY,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(anc.getMiscarriage(),
                CodeDetailsConstants.MISCARRIAGE,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(anc.getPlaceOfDelivery(),
                CodeDetailsConstants.PLACE_OF_DELIVERY,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(anc.getEats4GroupIronVitARichFoods(),
                CodeDetailsConstants.EATS_4GROUP_IRON_VITA_RICH_FOODS,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(anc.getGestationalAge(),
                CodeDetailsConstants.GESTATIONAL_AGE,
                componentComponents,
                codes);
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
    private Observation createDangerSigns(List<String> dangerSigns,
                                          String encounterRef,
                                          Map<String, List<MetaCodeDetails>> codes,
                                          Observation observation) {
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
        PncMotherDTO pnc = assessment.getAssessmentDetails().getPncMother();
        Observation pncObservation = fhirAssessmentMapper.setObservation(assessment.getEncounter(),
                CodeDetailsConstants.PNC, CodeDetailsConstants.PNC, assessment.getCodes());
        pncObservation.setComponent(createComponentsForPncMother(pnc, assessment.getCodes()));
        String refUrl = addObservationToBundle(pncObservation, bundle, assessment.getProvenance());
        if (!Objects.isNull(pnc.getDangerSigns()) && !pnc.getDangerSigns().isEmpty()) {
            Observation signs = fhirAssessmentMapper.setObservation(assessment.getEncounter(),
                    CodeDetailsConstants.PNC, CodeDetailsConstants.PNC, assessment.getCodes());
            createDangerSigns(pnc.getDangerSigns(), assessment.getId(), assessment.getCodes(), signs);
            signs.addHasMember(new Reference(refUrl));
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
        PncNeonatalDTO pnc = assessment.getAssessmentDetails().getPncNeonatal();
        Observation pncObservation = fhirAssessmentMapper.setObservation(assessment.getEncounter(),
                CodeDetailsConstants.PNC_NEONATAL, CodeDetailsConstants.PNC_NEONATAL, assessment.getCodes());
        pncObservation.setComponent(createComponentsForPncNeonatal(pnc, assessment.getCodes()));
        String refUrl = addObservationToBundle(pncObservation, bundle, assessment.getProvenance());
        if (!Objects.isNull(pnc.getDangerSigns()) && !pnc.getDangerSigns().isEmpty()) {
            Observation signs = fhirAssessmentMapper.setObservation(assessment.getEncounter(),
                    CodeDetailsConstants.PNC_NEONATAL, CodeDetailsConstants.PNC_NEONATAL, assessment.getCodes());
            createDangerSigns(pnc.getDangerSigns(), assessment.getId(), assessment.getCodes(), signs);
            signs.addHasMember(new Reference(refUrl));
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
        PncChildDTO pnc = assessment.getAssessmentDetails().getPncChild();
        Observation pncObservation = fhirAssessmentMapper.setObservation(assessment.getEncounter(),
                CodeDetailsConstants.PNC_CHILD, CodeDetailsConstants.PNC_CHILD, assessment.getCodes());
        pncObservation.setComponent(createComponentsForPncChild(pnc, assessment.getCodes()));
        String refUrl = addObservationToBundle(pncObservation, bundle, assessment.getProvenance());
        if (!Objects.isNull(pnc.getDangerSigns()) && !pnc.getDangerSigns().isEmpty()) {
            Observation signs = fhirAssessmentMapper.setObservation(assessment.getEncounter(),
                    CodeDetailsConstants.PNC_CHILD, CodeDetailsConstants.PNC_CHILD, assessment.getCodes());
            createDangerSigns(pnc.getDangerSigns(), assessment.getId(), assessment.getCodes(), signs);
            signs.addHasMember(new Reference(refUrl));
            addObservationToBundle(signs, bundle, assessment.getProvenance());
        }
    }

    /**
     * Creates a list of components to observation for PNC Mother.
     *
     * @param pnc   Anc Details
     * @param codes code Details
     * @return List<ObservationComponentComponent>
     */
    private List<ObservationComponentComponent> createComponentsForPncMother(PncMotherDTO pnc,
                                                                             Map<String, List<MetaCodeDetails>> codes) {
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(pnc.getChlorhexidine(),
                CodeDetailsConstants.CHLORHEXIDINE,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getFatherPresent(),
                CodeDetailsConstants.FATHER_PRESENT,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getExclusivelyBreastfeeding(),
                CodeDetailsConstants.EXCLUSIVELY_BREASTFEEDING,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getSleepsUnderBedNet(),
                CodeDetailsConstants.SLEEPS_UNDER_BED_NET,
                componentComponents,
                codes);
        return componentComponents;
    }

    /**
     * Creates a list of components to observation for PNC Neonatal.
     *
     * @param pnc
     * @param codes
     * @return List<ObservationComponentComponent>
     */
    private List<ObservationComponentComponent> createComponentsForPncNeonatal(PncNeonatalDTO pnc,
                                                                               Map<String, List<MetaCodeDetails>> codes) {
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(pnc.getDeathOfNewborn(),
                CodeDetailsConstants.DEATH_OF_NEW_BORN,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getLowBirthWeight(),
                CodeDetailsConstants.LOW_BIRTH_WEIGHT,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getNewbornReferredToSBCU(),
                CodeDetailsConstants.NEWBORN_REFERRED_TO_SBCU,
                componentComponents,
                codes);
        return componentComponents;
    }

    /**
     * Creates a list of components to observation for PNC Child.
     *
     * @param pnc
     * @param codes
     * @return List<ObservationComponentComponent>
     */
    private List<ObservationComponentComponent> createComponentsForPncChild(PncChildDTO pnc,
                                                                            Map<String, List<MetaCodeDetails>> codes) {
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(pnc.getExclusivelyBreastfeeding(),
                CodeDetailsConstants.EXCLUSIVELY_BREASTFEEDING,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getFatherPresent(),
                CodeDetailsConstants.FATHER_PRESENT,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getMuac(), CodeDetailsConstants.MUAC, componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getDeathOfBaby(),
                CodeDetailsConstants.DEATH_OF_BABY,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getFedFrom4FoodGroups(),
                CodeDetailsConstants.FED_FROM_4FOOD_GROUPS,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getMotherOrPartnerUsingFamilyPlanning(),
                CodeDetailsConstants.MOTHER_OR_PARTNER_USING_FAMILY_PLANNING,
                componentComponents,
                codes);
        fhirAssessmentMapper.createObservationComponent(pnc.getTakingMinimumMealsPerDay(),
                CodeDetailsConstants.TAKING_MINIMUM_MEALS_PER_DAY,
                componentComponents,
                codes);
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
