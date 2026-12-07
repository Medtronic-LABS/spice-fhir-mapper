package com.mdtlabs.coreplatform.fhirmapper.patient.service;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.springframework.http.ResponseEntity;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ConfirmDiagnosisDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiagnosisDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiagnosisDTO.DiseaseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FollowUpListDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentHistoryItemDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.TreatmentDetailsDTO;

public interface PatientService {

    /**
     * To get patient details
     *
     * @param patientRequestDTO A PatientDTO objects.
     * @return The method is returning a PatientRequestDTO object.
     */
    Map<String, Object> getPatientList(PatientRequestDTO patientRequestDTO);

    /**
     * To search patient details
     *
     * @param patientRequestDTO A PatientRequestDTO objects.
     * @return The method is returning a List of PatientDTO object.
     */
    Map<String, Object> searchPatient(PatientRequestDTO patientRequestDTO);

    /**
     * To get patient details
     *
     * @param requestDTO A PatientDTO objects.
     * @return The method is returning a PatientDTO object.
     */
    PatientDetailsDTO getPatientDetails(RequestDTO requestDTO);

    /**
     * Get Summary patient status Details
     *
     * @param patient      patient Object
     * @param patientStatus patient status map
     * @return patient status list
     */
    List<Map<String, String>> getSummaryStatus(Patient patient, Map<String, Boolean> patientStatus);

    /**
     * Update Patient Status by PatientId
     *
     * @param requestDTO patient id and Details
     * @return FHIR response object
     */
    public ResponseEntity<FhirResponseDTO> updateStatusOfServiceRequest(RequestDTO requestDTO);

    /**
     * Create new Patient FHIR
     *
     * @param patientId member Details
     * @param bundle    Bundle Object
     * @return Patient reference
     */
    public Map<String, String> createPatient(String patientId, Bundle bundle, ProvenanceDTO provenanceDTO);

    /**
     * Update Patient FHIR
     *
     * @param enrollmentRequestDto EnrollmentRequestDTO
     * @return EnrollmentResponseDTO object.
     */
    public EnrollmentResponseDTO updatePatient(EnrollmentRequestDTO enrollmentRequestDto);

    /**
     * Get Patient Referral Ticket by PatientId
     *
     * @param patientId        patient Id
     * @param serviceRequestId service Request Id
     * @param type             type of the Ticket
     * @return List of Tickets
     */
    public List<ReferralTicketDTO> getReferralTicketes(String patientId, String memberId, String serviceRequestId,
            String type,
            String assessmentType);

    /**
     * Create Patient Referral Ticket by PatientId
     *
     * @param referralTicketDTO patient Id
     * @return List of Tickets
     */
    public ReferralDetailsDTO createReferralTicket(ReferralDetailsDTO referralTicketDTO, Bundle bundle,
            boolean createRecord, boolean updatePrevious, Boolean isPregnant);

    /**
     * Create Patient Referral Ticket by PatientId
     *
     * @param referralTicketDTO patient Id
     * @return List of Tickets
     */
    public ReferralDetailsDTO createReferralTicketForMedicalReview(ReferralDetailsDTO referralTicketDTO, Bundle bundle,
            boolean createRecord, boolean updatePrevious);

    /**
     * Creates patient diagnosis.
     *
     * @param diagnosis
     */
    void createDiagnosis(DiagnosisDTO diagnosis);

    /**
     * Gets a patient diagnosis.
     *
     * @param request
     * @return
     */
    List<DiseaseDTO> getPatientDiagnosis(RequestDTO request, Boolean isMedicalReviewSummary,
            boolean includeAllCategories);

    /**
     * Get patient pregnancy information by villages
     *
     * @param request - RequestDTO Entity
     * @return PregnancyInfo list
     */
    List<PregnancyInfo> getPregnancyInfoByVillages(RequestDTO request);

    /**
     * Retrieves the latest pregnancy details based on the provided request data.
     *
     * @param request an object containing the request data needed to fetch pregnancy details
     * @return a DTO containing the latest pregnancy details, or null if no details are found
     */
    PregnancyDetailsDTO getLatestPregnancyDetails(RequestDTO request);

    /**
     * Retrieves diagnosis details for a patient.
     * <p>
     * This method accepts a {@link RequestDTO} identifying the patient and returns
     * detailed information
     * about the patient's diagnosis.
     * </p>
     *
     * @param request The {@link RequestDTO} identifying the patient.
     * @return A {@link ConfirmDiagnosisDTO} containing detailed diagnosis
     *         information.
     */
    ConfirmDiagnosisDTO getPatientDiagnosisDetails(RequestDTO request, boolean isFromDetails);

    /**
     * Set patient reference in encounter details
     *
     * @param encounterDetails Encounter details DTO
     * @param bundle           Bundle object
     */
    void setPatientReferenceInEncounterDetails(EncounterDetailsDTO encounterDetails, Bundle bundle);

    /**
     * Create or update medical review encounter for patient
     *
     * @param encounterId
     * @param encounterDetailsDTO
     * @param encounterType
     * @param partOfEncounter
     * @param bundle
     * @return Encounter reference
     */
    String createOrUpdateMedicalReviewEncounter(String encounterId, EncounterDetailsDTO encounterDetailsDTO,
            String encounterType, String partOfEncounter, Bundle bundle);

    /**
     * Update referral ticket by member id
     *
     * @param request - RequestDTO Entity
     */
    void updateReferralTicketByMemberId(RequestDTO request, Bundle bundle);

    /**
     * Fetches a Patient resource from the FHIR server using the patient's ID.
     *
     * @param patientId The ID of the patient to be fetched.
     * @return The Patient resource fetched from the FHIR server.
     */
    Patient getPatientById(String patientId);

    /**
     * Creates a Patient resource in a FHIR Bundle by using patient id.
     *
     * @param request The RequestDTO object containing the Patient data.
     * @return The ID of the created Patient resource.
     */
    String createPatientByPatientId(RequestDTO request);

    /**
     * Delete the patient based on patient fhir id.
     *
     * @param request The RequestDTO object containing the Patient id and provenance
     *                data.
     * @return The ID of the created Patient resource.
     */
    void deletePatientByPatientId(RequestDTO request);

    /**
     * Updates the patient status of a Patient resource in a FHIR Bundle.
     * If the Patient resource is not found in the Bundle, it fetches the Patient
     * from the FHIR server using the patient's ID.
     * It also updates the pregnancy status of a RelatedPerson resource associated
     * with the patient.
     *
     * @param bundle          The FHIR Bundle in which the Patient resource's
     *                        pregnancy status is to be updated.
     * @param pregnancyStatus The new pregnancy status to be set.
     * @param provenanceDTO   The Provenance data to be associated with the update
     *                        operation.
     * @param patientId       The ID of the patient whose pregnancy status is to be
     *                        updated.
     */
    void updatePatientStatus(Bundle bundle, Boolean pregnancyStatus, ProvenanceDTO provenanceDTO,
            String patientId, Boolean isActive, String deceasedReason);

    /**
     * Get Patient details by Patient FHIR id
     *
     * @param id patientId value
     * @return Bundle Object
     */
    public Bundle getPatientDetailsByPatientReference(String id, Boolean showActive);

    /**
     * Get Patient details by business patient-id identifier value.
     *
     * @param id patient-id identifier value
     * @return Bundle Object
     */
    Bundle getPatientDetailsByPatientId(String id);

    /**
     * Get Patient pregnancy status by Patient FHIR id
     *
     * @param requestDTO Request DTO
     * @return String
     */
    String getPregnancyStatus(RequestDTO requestDTO);

    /**
     * Get Patient Pregnancy Details grouped by pregnancy episode.
     *
     * @param memberIds list of member IDs
     * @return Map of memberId to list of PregnancyInfo (one per pregnancy episode)
     */
    Map<String, List<PregnancyInfo>> getPregnancyInfoFromPatientVitals(List<String> memberIds);

    /**
     * Get primary (most recent) pregnancy info per member for backward compatibility.
     *
     * @param memberIds list of member IDs
     * @return Map of memberId to single PregnancyInfo
     */
    Map<String, PregnancyInfo> getPrimaryPregnancyInfoFromPatientVitals(List<String> memberIds);

    /**
     * Get patient vitals information from member
     *
     * @param request - request data
     * @return Pregnancy Info map
     */
    PregnancyInfo getPatientVitals(RequestDTO request);

    /**
     * Close previous PNC details
     *
     * @param requestDTO Assessment Details
     * @param bundle     Bundle object
     */
    void closePncDetails(Bundle bundle, RequestDTO requestDTO);

    /**
     * Close previous PNC Neonate details
     *
     * @param requestDTO Assessment Details
     * @param bundle     Bundle object
     */
    void closePncNeonateDetails(Bundle bundle, RequestDTO requestDTO);

    /**
     * Close previous ANC details
     *
     * @param requestDTO Assessment Details
     * @param bundle     Bundle object
     */
    void closeAncDetails(Bundle bundle, RequestDTO requestDTO);

    /**
     * Close previous childhood details
     *
     * @param requestDTO Assessment Details
     * @param bundle     Bundle object
     */
    void closeChildhoodDetails(Bundle bundle, RequestDTO requestDTO);

    /**
     * Close All referral tickets
     *
     * @param bundle         Bundle Object
     * @param memberId       MemberId
     * @param encounterId    EncounterId
     * @param provenance     provenanceDetails
     * @param assessmentType assessmentType
     */
    void handlePatientDeath(String assessmentType, Bundle bundle, String memberId, String encounterId,
            ProvenanceDTO provenance);

    /**
     * Get patient details by national id
     *
     * @param request - PatientDetailsRequestDTO Entity
     * @return PatientDetailsResponseDTO entity contains patient details
     */
    PatientDetailsDTO searchPatientDetails(RequestDTO request);

    /**
     * Get patient details by village ids
     *
     * @param requestDTO - RequestDTO Entity
     * @return List of PatientDetailsDTO entity contains patient details
     */
    List<PatientDetailsDTO> getPatientDetailsByVillageIds(RequestDTO requestDTO);

    /**
     * Get patient details using search text and if the type is enrollment returns
     * not-enrolled patients
     *
     * @param request - SearchPatientsRequestDTO Entity
     * @return SearchPatientsResponseDTO entity contains searched patients details
     */
    Map<String, Object> searchPatients(PatientRequestDTO request);

    /**
     * Create pregnancy details to the patient.
     *
     * @param pregnancyDetailsDTO {@link PregnancyDetailsDTO} containing pregnancy
     *                            details.
     * @return PatientPregnancyDetails Entity.
     */
    PregnancyDetailsDTO createPregnancyDetails(PregnancyDetailsDTO pregnancyDetailsDTO);

    /**
     * Retrieves a list of patients based on the provided request parameters.
     *
     * @param request the data transfer object containing the request parameters
     * @return a map containing the list of patients and a reference patient ID
     */
    Map<String, Object> listPatients(PatientRequestDTO request);

    /**
     * Retrieves a map of patients based on the provided patient fhir ids.
     *
     * @param patientRequestDTO .
     * @return map of patients.
     */
    Map<String, PatientDetailsDTO> listNcdPatients(PatientRequestDTO patientRequestDTO);

    /**
     * Fetch the patient pregnancy details
     *
     * @param requestData {@link RequestDTO} to fetch the patient pregnancy details
     * @return {@link PregnancyDetailsDTO} object
     */
    PregnancyDetailsDTO getPregnancyDetails(RequestDTO requestData);

    /**
     * <p>
     * This method is used to update pregnancy ANC risk status to the patient.
     * </p>
     *
     * @param pregnancyDetailsDTO - pregnancy details
     * @return Boolean - boolean
     */
    Boolean updatePregnancyANCRisk(PregnancyDetailsDTO pregnancyDetailsDTO);

    /**
     * <p>
     * This function is to update referred site in patient.
     * </p>
     *
     * @param requestDTO {@link ScreeningLogRequestDTO} It contains the necessary
     *                   information to
     *                   update referred site.
     */
    void updateReferredSite(ScreeningLogRequestDTO requestDTO);

    /**
     * Create patient by member reference
     *
     * @param memberReference - member reference
     * @param provenanceDTO   - provenance details
     * @param bundle          - bundle object
     *
     * @return Patient - patient object
     */
    Patient createPatientByMemberReference(String memberReference, ProvenanceDTO provenanceDTO, Bundle bundle);

    /**
     * update patient as deceased and close followup and referral tickets.
     *
     * @param householdMemberDTO - RequestDTO Entity
     */
    void updatePatientDeceased(HouseholdMemberDTO householdMemberDTO);

    /**
     * <p>
     * Method used to get the treatment details of patient.
     * </p>
     *
     * @param request - Request params to fetch data.
     * @return - Returns List of treatment details.
     */
    List<TreatmentDetailsDTO> getTreatmentDetails(RequestDTO request);

    /**
     * Update TB Confirm status in patient
     *
     * @param bundle
     * @param tbValue
     */
    void setTbConfirmPatient(Bundle bundle, String tbValue, String patientReference, ProvenanceDTO provenanceDTO);

    /**
     * Check TB patient confirmed or not
     *
     * @param patientReference
     * @return String
     */
    String checkTbPatient(String patientReference);

    /**
     * Same as {@link #checkTbPatient(String)}, but scoped to {@code districtCode} - for callers
     * whose own ambient user context has no resolvable district (e.g. the offline-sync JOB_USER
     * account), but who already resolved one from the write's own provenance.
     *
     * @param patientReference
     * @param districtCode the FHIR partition to scope the read to
     * @return String
     */
    String checkTbPatient(String patientReference, String districtCode);

    /**
     * Confirm TB investigation link
     *
     * @param patientReference
     * @return Map<String, String>
     */
    Map<String, String> checkTbPatientForSummary(String patientReference);

    /**
     * Create BMI value for patient
     *
     * @param observationDTO
     * @param bundle
     */
    void createBMIObservation(ObservationDTO observationDTO, Bundle bundle);

    /**
     * Update TB patient vitals
     *
     * @param memberId
     * @param provenanceDTO
     * @param bundle
     * @param patientReference
     */
    void updatePatientTbVitals(String memberId, ProvenanceDTO provenanceDTO, Bundle bundle, String patientReference);

    /**
     * Update Patient Tb status
     *
     * @param followUpDTO
     */
    void updatePatientTbStatus(FollowUpDTO followUpDTO);

    /**
     * Updates the contact tracing status for a specific member in the provided FHIR Bundle.
     * <p>
     * This method searches within the given {@code bundle} for resources related to tuberculosis (TB) contact tracing
     * associated with the specified {@code memberId}. It modifies or adds relevant FHIR resources (such as Observations or
     * Task statuses) to reflect the new {@code status}.
     *
     * @param memberId       the unique identifier of the member whose TB contact tracing status is being updated
     * @param provenanceDTO  the provenance data capturing who made the change and when
     * @param bundle         the FHIR Bundle containing the member’s existing data and resources to be updated
     * @param status         the new contact tracing status to be applied (e.g., "completed", "pending", "not-traced")
     * @return               the updated FHIR Bundle reflecting the new TB contact tracing status
     */
    Bundle updateTBContactTracingStatus(String memberId, ProvenanceDTO provenanceDTO, Bundle bundle, String status);

    /**
     * Enables contact tracing for a specific household member and updates the FHIR Bundle accordingly.
     * <p>
     * This method activates or flags contact tracing for the given {@code memberId} and {@code householdId}
     * by creating or modifying relevant FHIR resources (e.g., Flag, Observation, Task) in the provided {@code bundle}.
     *
     * @param householdId    the ID of the household to which the member belongs
     * @param memberId       the ID of the member for whom contact tracing is to be enabled
     * @param bundle         the FHIR Bundle containing existing resources to be updated or extended
     * @param provenanceDTO  provenance information used to record who enabled tracing and when
     * @return               the updated FHIR Bundle with resources reflecting that contact tracing is now enabled
     */
    Bundle enableContactTracing(String householdId, String memberId, Bundle bundle, ProvenanceDTO provenanceDTO);

    /**
     * Validates whether a patient exists for the given identifier system and value.
     *
     * @param identifierSystem identifier system URL/key
     * @param identifierValue identifier value
     * @return true if a patient exists, otherwise false
     */
    Boolean validateIdentifier(String identifierSystem, String identifierValue);

    /**
     * Validate duplicate patient nudge by national ID. Returns another member with the same national ID,
     * preferring an enrolled member over referred ones.
     *
     * @param bioData request bio data
     * @param memberId id of the member being registered, excluded from the result; null for a new member
     * @return {@link PatientDetailsDTO} if duplicate exists, otherwise null
     */
    PatientDetailsDTO validateDuplicateNudge(BioDataDTO bioData, String memberId);

    /**
     * Gets member assessment history for all members in the given villages, or for a single member when memberId is set.
     *
     * @param request request containing memberId or villageIds, optional lastSyncTime, currentSyncTime, skip, limit
     * @return flat list of assessment history items tagged with householdMemberId
     */
    List<AssessmentHistoryItemDTO> getMemberAssessmentHistory(RequestDTO request);

    /**
     * Converts an Encounter search bundle (Encounters plus their revincluded ServiceRequests) into
     * assessment-history items using the same member resolution, custom-status, practitioner and
     * referral logic as {@link #getMemberAssessmentHistory}, but <b>without</b> any of its per-page
     * enrichment (observations/conditions, facility names, next-follow-up dates, immunizations), and
     * without issuing any FHIR call. For callers that build their own Encounter query and only need
     * the base item fields (e.g. the PO/FO App Dashboard counts).
     *
     * @param bundle Encounter search bundle, may be null or empty
     * @return items with member, practitioner, visit date, service type, custom status and referral status set
     */
    List<AssessmentHistoryItemDTO> buildLightweightAssessmentHistory(Bundle bundle);

    /**
     * Gets pregnancy information for a single household member (all episodes).
     *
     * @param request request containing memberId
     * @return list of PregnancyInfo for the member
     */
    List<PregnancyInfo> getPregnancyInfoByMember(RequestDTO request);

    /**
     * Get Related Person details by member id
     *
     * @param id member Id value
     * @return {@link RelatedPerson} Object
     */
    RelatedPerson getRelatedPersonByMemberId(String id);

    /**
     * Get Patient Details or Related Person details by id
     *
     * @param request It contains ID value of the patient or related person
     * @return {@link PatientDTO} Object
     */
    PatientDTO getPatientOrRelatedPersonById(RequestDTO request);

    /**
     * Fetches RelatedPerson resources from FHIR for the given union ids.
     *
     * @param patientRequestDTO request containing unionId list, skip, and limit
     * @return paginated household members mapped from RelatedPerson; {@code totalCount} is
     *         {@code skip + rows returned}, plus one when another page exists (not the full total)
     */
    ResponseListDTO<FollowUpListDTO> getFollowUpListByUnionIds(PatientRequestDTO patientRequestDTO);

    /**
     * Returns every "Prescribed Facility Update" (down-referral) timestamp recorded for a member,
     * i.e. each {@code authoredOn} of a {@link org.hl7.fhir.r4.model.ServiceRequest} created via
     * medical-review/update-prescribed-facility for the given member.
     *
     * @param memberId RelatedPerson FHIR id of the member
     * @return authoredOn dates of matching ServiceRequests, unsorted
     */
    List<Date> getPrescribedFacilityUpdateDates(String memberId);
}
