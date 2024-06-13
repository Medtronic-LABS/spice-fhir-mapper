package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.IccmResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewPregnancySummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.GeneralMedicalReviewService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.HistoryService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.IccmMedicalReviewService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.MedicalReviewPregnancyANCService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.MedicalReviewPregnancyPNCService;

/**
 * <p>
 * Service class to perform operation on History
 * </p>
 *
 * @author Ragul Venkatesan
 * @since May 09, 2024
 */
@Service
public class HistoryServiceImpl implements HistoryService {

    @Autowired
    private FhirUtils fhirUtils;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    @Autowired
    private GeneralMedicalReviewService generalMedicalReviewService;

    @Autowired
    private IccmMedicalReviewService iccmMedicalReviewService;

    @Autowired
    private MedicalReviewPregnancyANCService medicalReviewPregnancyANCService;

    @Autowired
    private MedicalReviewPregnancyPNCService medicalReviewPregnancyPNCService;

    @Autowired
    private LabourServiceImpl labourService;

    /**
     * {@inheritDoc}
     */
    public MedicalReviewHistoryDTO getHistory(MedicalReviewRequestDTO requestDTO) {
        MedicalReviewHistoryDTO medicalReviewHistory = new MedicalReviewHistoryDTO();
        if(Objects.isNull(requestDTO.getPatientReference()) && Objects.isNull(requestDTO.getEncounterId())) {
            throw new DataNotFoundException(3001);
        }
        Bundle bundle = getMedicalReviewBundle(requestDTO);
        if (Objects.nonNull(bundle) && !bundle.getEntry().isEmpty()) {
            List<Map<String, Object>> histories = new ArrayList<>();
            setMedicalReviewHistoryId(requestDTO, medicalReviewHistory);
            boolean isFirst = true;
            for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
                if (ResourceType.Encounter.equals(entry.getResource().getResourceType())) {
                    if(Bundle.SearchEntryMode.INCLUDE.equals(entry.getSearch().getMode())) {
                        requestDTO.setChildId(entry.getResource().getIdPart());
                        continue;
                    }
                    Encounter encounter = (Encounter) entry.getResource();
                    if (!isFirst) {
                        histories.add(getHistoryMap(encounter));
                    }
                    if (isFirst) {
                        setMedicalReviewHistoryDetails(medicalReviewHistory, encounter, requestDTO);
                    }
                    isFirst = false;
                } else if(ResourceType.ServiceRequest.equals(entry.getResource().getResourceType())) {
                    ServiceRequest serviceRequest = (ServiceRequest) entry.getResource();
                    medicalReviewHistory.setNextVisitDate(serviceRequest.getOccurrence().dateTimeValue().getValue());
                }
            }
            medicalReviewHistory.setHistory(histories);
        }
        return medicalReviewHistory;
    }

    /**
     * This method is used to get a Bundle of medical reviews based on the provided request.
     * It uses the HAPI FHIR client to perform a search operation on the Encounter resource.
     * The search operation is configured based on the details provided in the request.
     *
     * @param requestDTO The request data transfer object containing the details for the search operation.
     *                   It may contain a patient ID and/or an encounter ID.
     * @return A Bundle of medical reviews. If no matching medical reviews are found, this method returns null.
     */
    private Bundle getMedicalReviewBundle(MedicalReviewRequestDTO requestDTO) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        if (Objects.nonNull(requestDTO.getPatientReference()) && Objects.isNull(requestDTO.getEncounterId())) {
            return client.search()
                    .forResource(Encounter.class)
                    .where(Encounter.PATIENT.hasId(requestDTO.getPatientReference()))
                    .where(Encounter.IDENTIFIER.hasSystemWithAnyCode(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL))
                    .sort()
                    .descending(Encounter.DATE)
                    .returnBundle(Bundle.class)
                    .execute();
        } else if (Objects.nonNull(requestDTO.getEncounterId())) {
            return getEncounterDetails(requestDTO.getEncounterId());
        }
        return null;
    }

    /**
     * Sets the patientId or encounterId in the MedicalReviewHistoryDTO based on the provided request.
     *
     * @param requestDTO           The request data transfer object containing the patientId and/or encounterId.
     * @param medicalReviewHistory The MedicalReviewHistoryDTO where the patientId or encounterId will be set.
     */
    private void setMedicalReviewHistoryId(MedicalReviewRequestDTO requestDTO,
                                           MedicalReviewHistoryDTO medicalReviewHistory) {
        if (Objects.nonNull(requestDTO.getPatientReference()) && Objects.isNull(requestDTO.getEncounterId())) {
            medicalReviewHistory.setPatientReference(requestDTO.getPatientReference());
        } else if (Objects.nonNull(requestDTO.getEncounterId())) {
            medicalReviewHistory.setEncounterId(requestDTO.getEncounterId());
        }
    }

    /**
     * Creates a map containing the date of review, encounter id and type from the provided Encounter.
     *
     * @param encounter The Encounter object from which the details will be extracted.
     * @return A map containing the date of review, encounter id and type.
     */
    private Map<String, Object> getHistoryMap(Encounter encounter) {
        Map<String, Object> history = new HashMap<>();
        history.put(Constants.DATE, encounter.getPeriod().getEnd());
        history.put(Constants.ID, encounter.getIdPart());
        encounter.getIdentifier().forEach(identifier -> {
            if (FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {
                history.put(Constants.TYPE, identifier.getValue());
            }
        });
        return history;
    }

    /**
     * Sets the details in the MedicalReviewHistoryDTO based on the provided Encounter and request.
     *
     * @param medicalReviewHistory The MedicalReviewHistoryDTO where the details will be set.
     * @param encounter            The Encounter object from which the details will be extracted.
     * @param requestDTO           The request data transfer object containing additional details for setting the type.
     */
    private void setMedicalReviewHistoryDetails(MedicalReviewHistoryDTO medicalReviewHistory,
                                                Encounter encounter,
                                                MedicalReviewRequestDTO requestDTO) {
        medicalReviewHistory.setDateOfReview(encounter.getPeriod().getEnd());
        medicalReviewHistory.setPatientReference(fhirUtils.getIdFromReference(encounter.getSubject().getReference()));
        medicalReviewHistory.setEncounterId(encounter.getIdPart());
        encounter.getIdentifier().forEach(identifier -> {
            setMedicalReviewHistoryTypeDetails(medicalReviewHistory, identifier, encounter, requestDTO);
            if (FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem())) {
                medicalReviewHistory.setPatientStatus(identifier.getValue());
            }
        });
    }

    /**
     * Sets the details in the MedicalReviewHistoryDTO based on the provided Encounter and request.
     *
     * @param medicalReviewHistory The MedicalReviewHistoryDTO where the details will be set.
     * @param encounter            The Encounter object from which the details will be extracted.
     * @param requestDTO           The request data transfer object containing additional details for setting the type.
     */
    private void setMedicalReviewHistoryTypeDetails(MedicalReviewHistoryDTO medicalReviewHistory,
                                                    Identifier identifier,
                                                    Encounter encounter,
                                                    MedicalReviewRequestDTO requestDTO) {
        switch (identifier.getValue()) {
            case Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW:
                GeneralMedicalReviewSummaryDetailsDTO generalMedicalReviewSummaryDetailsDTO = generalMedicalReviewService.getGeneralMedicalReviewDetails(
                        encounter.getId(), requestDTO.getPatientReference());
                medicalReviewHistory.setGeneralMedicalReviewSummaryDetails(generalMedicalReviewSummaryDetailsDTO);
                medicalReviewHistory.setType(identifier.getValue());
                break;
            case Constants.ICCM_UNDER_2M:
            case Constants.ICCM_ABOVE_2M_5Y:
                requestDTO.setAssessmentName(identifier.getValue());
                requestDTO.setPatientId(fhirUtils.getIdFromResourceUrl(encounter.getSubject().getReference()));
                requestDTO.setEncounterId(medicalReviewHistory.getEncounterId());
                IccmResponseDTO iccmMedicalReviewDetails = iccmMedicalReviewService.getMedicalReviewDetailsForUnderFive(
                        requestDTO);
                medicalReviewHistory.setIccmSummary(iccmMedicalReviewDetails);
                medicalReviewHistory.setType(identifier.getValue());
                break;
            case Constants.PREGNANCY_ANC_MEDICAL_REVIEW:
                MedicalReviewPregnancySummaryDetailsDTO medicalReviewPregnancySummaryDetailsDTO = medicalReviewPregnancyANCService.getPregnancyMedicalReviewDetails(
                        encounter.getId(), requestDTO.getPatientReference());
                medicalReviewHistory.setPregnancySummaryDetails(medicalReviewPregnancySummaryDetailsDTO);
                medicalReviewHistory.setVisitNumber(String.valueOf(medicalReviewPregnancySummaryDetailsDTO.getVisitNumber()));
                medicalReviewHistory.setType(identifier.getValue());
                break;
            case Constants.PNC_CHILD_MEDICAL_REVIEW:
            case Constants.PNC_MOTHER_MEDICAL_REVIEW:
                setPncMedicalReviewDetails(medicalReviewHistory, identifier, encounter, requestDTO);
                break;
        }
    }

    /**
     * Sets the type details in the MedicalReviewHistoryDTO based on the provided identifier, Encounter and request.
     *
     * @param medicalReviewHistory The MedicalReviewHistoryDTO where the type details will be set.
     * @param identifier           The Identifier object from which the type will be extracted.
     * @param encounter            The Encounter object from which additional details will be extracted.
     * @param requestDTO           The request data transfer object containing additional details for setting the type.
     */
    private void setPncMedicalReviewDetails(MedicalReviewHistoryDTO medicalReviewHistory,
                                            Identifier identifier,
                                            Encounter encounter,
                                            MedicalReviewRequestDTO requestDTO) {
        if (Constants.PNC_CHILD_MEDICAL_REVIEW.equals(identifier.getValue())) {
            requestDTO.setChildId(medicalReviewHistory.getEncounterId());
            requestDTO.setMotherId(fhirUtils.getIdFromReference(encounter.getPartOf().getReference()));
        } else {
            requestDTO.setMotherId(medicalReviewHistory.getEncounterId());
            if(Objects.isNull(requestDTO.getChildId())) {
                requestDTO.setChildId(getChildEncounterByMotherEncounterId(requestDTO.getMotherId()).getIdPart());
            }
        }
        PncMedicalReviewDTO pncMedicalReviewDTO = medicalReviewPregnancyPNCService.getPNCMedicalReviewDetails(requestDTO.getMotherId(),
                requestDTO.getChildId());
        medicalReviewHistory.setPncMedicalReviewDTO(pncMedicalReviewDTO);
        medicalReviewHistory.setType(identifier.getValue());
    }

    /**
     * Retrieves the child Encounter based on the provided mother encounter id.
     *
     * @param motherEncounterId The id of the mother Encounter.
     * @return The child Encounter.
     */
    private Encounter getChildEncounterByMotherEncounterId(String motherEncounterId) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return (Encounter) client.search()
                .forResource(Encounter.class)
                .where(Encounter.PART_OF.hasId(motherEncounterId))
                .returnBundle(Bundle.class)
                .execute()
                .getEntryFirstRep()
                .getResource();
    }

    /**
     * Retrieves the details of an Encounter from the FHIR server based on the provided id.
     *
     * @param id                 The id of the Encounter to retrieve.
     * @return A Bundle containing the details of the Encounter. If no matching Encounter is found, this method returns an empty Bundle.
     */
    private Bundle getEncounterDetails(String id) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search()
                        .forResource(Encounter.class)
                        .where(Encounter.RES_ID.exactly().identifier(id))
                        .revInclude(ServiceRequest.INCLUDE_ENCOUNTER)
                        .revInclude(Encounter.INCLUDE_PART_OF)
                        .returnBundle(Bundle.class).execute();
    }

}
