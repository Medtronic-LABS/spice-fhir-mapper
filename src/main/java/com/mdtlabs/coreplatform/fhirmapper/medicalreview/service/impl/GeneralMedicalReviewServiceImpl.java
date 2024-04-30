package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.impl;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.IQuery;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.ClinicalImpression;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Money;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.PaymentNotice;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncChildMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncMotherMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.GeneralMedicalReviewService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

/**
 * <p>
 * This class is a service class to perform operation on GeneralMedicalReview
 * operations.
 * </p>
 *
 * @author Nandhakumar Karthikeyan created on Mar 20, 2024
 */
@Service
public class GeneralMedicalReviewServiceImpl implements GeneralMedicalReviewService {

    @Autowired
    FhirAssessmentMapper fhirAssessmentMapper;

    @Autowired
    FhirUtils fhirUtils;

    @Autowired
    RestApiUtil restApiUtil;

    @Autowired
    PatientService patientService;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;


    /**
     * {@inheritDoc}
     */
    @Override
    public GeneralMedicalReviewDTO createGeneralMedicalReview(GeneralMedicalReviewDTO generalMedicalReviewDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        //Create Patient
        if (Objects.isNull(generalMedicalReviewDTO.getPatientReference()) || Objects.isNull(generalMedicalReviewDTO.getMemberId())) {
            Map<String, String> patientRefDetails = patientService.createPatient(generalMedicalReviewDTO.getPatientId(),
                    bundle, generalMedicalReviewDTO.getProvenance());
            generalMedicalReviewDTO.setMemberId(patientRefDetails.get(Constants.MEMBER_ID));
            generalMedicalReviewDTO.setPatientReference(patientRefDetails.get(Constants.FHIR_RESOURCE_PATIENT));
        } else {
            generalMedicalReviewDTO.setPatientReference(StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT,
                    Constants.FORWARD_SLASH,
                    generalMedicalReviewDTO.getPatientReference()));
        }
        String uuid = fhirUtils.getUniqueId();
        Encounter encounter = fhirAssessmentMapper.setEncounter(new Encounter(),
                generalMedicalReviewDTO.getEncounter(), Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW);

        generalMedicalReviewDTO.setId(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER,
                Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL,
                uuid));

        fhirUtils.setBundle(generalMedicalReviewDTO.getId(),
                StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                Bundle.HTTPVerb.POST,
                encounter,
                bundle,
                generalMedicalReviewDTO.getProvenance());

        String urlSign = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION, Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL);
        Observation observation = fhirAssessmentMapper.setObservation(generalMedicalReviewDTO.getEncounter(),
                Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW,  Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW);

        Observation presentingComplains = fhirAssessmentMapper.createSignsObservation(generalMedicalReviewDTO.getPresentingComplaints(), generalMedicalReviewDTO.getEncounter().getPatientReference(),
                generalMedicalReviewDTO.getId(), Constants.PRESENTING_COMPLAINTS, generalMedicalReviewDTO.getPresentingComplaintsNotes());
        if (!Objects.isNull(presentingComplains)) {
            String presentingComplainsRef = fhirAssessmentMapper.addObservationToBundle(presentingComplains, bundle,
                    generalMedicalReviewDTO.getProvenance());
            observation.addHasMember(new Reference(presentingComplainsRef));
        }

        Observation systemicExamination =  fhirAssessmentMapper.createSignsObservation(generalMedicalReviewDTO.getSystemicExaminations(),
                generalMedicalReviewDTO.getEncounter().getPatientReference(),
                generalMedicalReviewDTO.getId(), Constants.SYSTEMIC_EXAMINATIONS, generalMedicalReviewDTO.getSystemicExaminationsNotes());
        if (!Objects.isNull(systemicExamination)) {
            String systemicExaminationRef = fhirAssessmentMapper.addObservationToBundle(systemicExamination, bundle,
                    generalMedicalReviewDTO.getProvenance());
            observation.addHasMember(new Reference(systemicExaminationRef));
        }

        fhirAssessmentMapper.createObservationComponent(generalMedicalReviewDTO.getClinicalNotes(),
                Constants.CLINICAL_NOTES, observation.getComponent());
        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL),
                Bundle.HTTPVerb.POST,
                observation,
                bundle,
                generalMedicalReviewDTO.getProvenance());
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        response.get(Constants.FHIR_RESOURCE_ENCOUNTER);
        generalMedicalReviewDTO.setId(!Objects.isNull(response.get(Constants.FHIR_RESOURCE_ENCOUNTER))
                && !response.get(Constants.FHIR_RESOURCE_ENCOUNTER).isEmpty()
                ? response.get(Constants.FHIR_RESOURCE_ENCOUNTER).getFirst()
                : null);
        generalMedicalReviewDTO.setPatientReference(fhirUtils.getIdFromResourceUrl(generalMedicalReviewDTO.getPatientReference()));
        return generalMedicalReviewDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public GeneralMedicalReviewSummaryDetailsDTO getGeneralMedicalReviewDetails(String id) {
        Bundle bundle = getEncounterDetails(id, Boolean.TRUE);
        GeneralMedicalReviewSummaryDetailsDTO generalMedicalReviewDTO = new GeneralMedicalReviewSummaryDetailsDTO();
        generalMedicalReviewDTO.setId(id);
        bundle.getEntry().forEach(entry -> {
            String resourceType = String.valueOf(entry.getResource().getResourceType());
            if (Constants.FHIR_RESOURCE_ENCOUNTER.equals(resourceType)) {
                Encounter encounter = (Encounter) entry.getResource();
                encounter.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem())) {
                        generalMedicalReviewDTO.setPatientStatus(identifier.getValue());
                    }
                });
            }
            if (Constants.FHIR_RESOURCE_OBSERVATION.equals(resourceType)) {
                Observation observation = (Observation) entry.getResource();
                observation.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {

                        if (Constants.PRESENTING_COMPLAINTS.equals(identifier.getValue())) {
                            generalMedicalReviewDTO.setPresentingComplaints(
                                    getSignsFromObservation(observation, Map.of()));
                            generalMedicalReviewDTO.setPresentingComplaintsNotes(
                                    !(observation.getNote().isEmpty()) ? observation.getNote().getFirst().getText() :
                                            null);
                        }

                        if (Constants.SYSTEMIC_EXAMINATIONS.equals(identifier.getValue())) {
                            generalMedicalReviewDTO.setSystemicExaminations(
                                    getSignsFromObservation(observation, Map.of()));
                            generalMedicalReviewDTO.setSystemicExaminationsNotes(
                                    !(observation.getNote().isEmpty()) ? observation.getNote().getFirst().getText() :
                                            null);
                        }

                        if (Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW.equals(identifier.getValue())) {
                            observation.getComponent().forEach(component -> {
                                if (Constants.CLINICAL_NOTES.equals(component.getCode().getText())) {
                                    generalMedicalReviewDTO.setClinicalNotes(component.getValueCodeableConcept().getText());
                                }
                            });
                        }
                    }
                });

            }
        });
        return generalMedicalReviewDTO;
    }

    /**
     * Get Signs from Observation
     * @param observation Observation Object
     * @param mappingValues Fields
     * @return List of signs
     */
    private List<String> getSignsFromObservation(Observation observation, Map<String, String> mappingValues) {
        return observation.getComponent()
                .stream()
                .map(component -> component.getCode().getText())
                .collect(Collectors.toList());
    }

    /**
     * Get Encounter using EncounterId
     * @param id id
     * @return Bundle Object
     */
    private Bundle getEncounterDetails(String id, boolean includeObservation) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        IQuery<?> query =
                client.search().forResource(Encounter.class).where(Encounter.RES_ID.exactly().identifier(id));
        if (includeObservation) {
            query = query.revInclude(Observation.INCLUDE_ENCOUNTER);
        }
        return query.returnBundle(Bundle.class).execute();
    }

    /**
     * Save summary Details
     * @param summaryDTO summary Details
     * @return Summary Object
     */
    public GeneralMedicalReviewSummaryDTO saveSummaryDetails(GeneralMedicalReviewSummaryDTO summaryDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        //setMedical Supplies
        if (!Objects.isNull(summaryDTO.getMedicalSupplies())) {
            Observation observation = fhirAssessmentMapper.createSignsObservation(summaryDTO.getMedicalSupplies(),
                    StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT, Constants.FORWARD_SLASH,
                            summaryDTO.getPatientReference()),
                    StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER, Constants.FORWARD_SLASH,
                            summaryDTO.getId()), Constants.MEDICAL_SUPPLIES, null);
            fhirAssessmentMapper.addObservationToBundle(observation, bundle, summaryDTO.getProvenance());
        }
        //set Payment Notice
        createPaymentNotice(summaryDTO, summaryDTO.getId(), bundle);

        if (!Objects.isNull(summaryDTO.getPatientStatus())) {
            updateEncounterStatusDetails(summaryDTO.getId(), summaryDTO.getProvenance(),
                    summaryDTO.getPatientStatus(), bundle);
            //update Existing Ticket Status
            RequestDTO requestDTO = new RequestDTO();
            requestDTO.setPatientStatus(summaryDTO.getPatientStatus());
            requestDTO.setPatientId(summaryDTO.getPatientReference());
            requestDTO.setType(Constants.MEDICAL_REVIEW);
            requestDTO.setAssessmentType(summaryDTO.getAssessmentType());
            requestDTO.setProvenance(summaryDTO.getProvenance());
            patientService.updateStatusOfServiceRequest(requestDTO);
        }

        if (!Objects.isNull(summaryDTO.getNextVisitDate())) {
            ReferralDetailsDTO referralDetailsDTO = new ReferralDetailsDTO();
            referralDetailsDTO.setPatientStatus(summaryDTO.getPatientStatus());
            referralDetailsDTO.setProvenance(summaryDTO.getProvenance());
            referralDetailsDTO.setPatient(summaryDTO.getPatientReference());
            referralDetailsDTO.setReferred(Boolean.FALSE);
            referralDetailsDTO.setNextVisitDate(summaryDTO.getNextVisitDate());
            referralDetailsDTO.setType(Constants.MEDICAL_REVIEW);
            //update Existing Ticket Status
            patientService.createReferralTicket(referralDetailsDTO);
        }

        restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        return summaryDTO;
    }

    /**
     * update Encounter status based
     *
     * @param id            EncounterId
     * @param provenanceDTO Providence Details
     * @param status        patient Status
     */
    private void updateEncounterStatusDetails(String id, ProvenanceDTO provenanceDTO, String status,
                                              Bundle updateBundle) {
        Bundle bundle = getEncounterDetails(id, Boolean.FALSE);
        bundle.getEntry().forEach(entry -> {
            if (Constants.FHIR_RESOURCE_ENCOUNTER.equals(entry.getResource().getResourceType().toString())) {
                Encounter encounter = (Encounter) entry.getResource();
                encounter.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL).setValue(status);
                String url = StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER, Constants.FORWARD_SLASH, id);
                String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, id);
                fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.PUT, encounter, updateBundle, provenanceDTO);
            }
        });
    }

    /**
     * Create Payment Notice For the cost
     * @param summaryDTO Summary Details
     * @param observationRef reference
     * @param bundle Bundle Object
     */
    private void createPaymentNotice(GeneralMedicalReviewSummaryDTO summaryDTO, String observationRef, Bundle bundle) {
        if (!Objects.isNull(summaryDTO.getCost())) {
            //set Payment Notice
            String uuid = fhirUtils.getUniqueId();
            String id = StringUtil.concatString(Constants.FHIR_RESOURCE_PAYMENT_NOTICE,
                    Constants.FORWARD_SLASH,
                    Constants.FHIR_BASE_URL,
                    uuid);
            PaymentNotice paymentNotice = new PaymentNotice();
            paymentNotice.setCreated(new Date());
            paymentNotice.setAmount(new Money().setValue(Constants.ZERO));
            paymentNotice.setStatus(PaymentNotice.PaymentNoticeStatus.ACTIVE);
            paymentNotice.setPaymentStatus(new CodeableConcept().setText(summaryDTO.getCost()));
            paymentNotice.setRequest(new Reference(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER,
                    Constants.FORWARD_SLASH,
                    observationRef)));
            fhirUtils.setBundle(id,
                    StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                    Bundle.HTTPVerb.POST,
                    paymentNotice,
                    bundle,
                    summaryDTO.getProvenance());
        }
    }

}
