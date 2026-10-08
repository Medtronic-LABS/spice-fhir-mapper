package com.mdtlabs.coreplatform.fhirmapper.household.service;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.hl7.fhir.r4.model.RelatedPerson;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MemberFhirLookupDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;

/**
 * <p>
 * This class is a service class to perform operation on Household
 * operations.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Feb 05, 2024
 */
public interface HouseholdService {

    /**
     * The function creates a household using a list of household DTOs and returns a ResponseEntity with a
     * string.
     *
     * @param householdDTO A list of HouseholdDTO objects.
     * @return The method is returning a ResponseEntity object with a generic type of String.
     */
    HouseholdDTO createHousehold(HouseholdDTO householdDTO);

    /**
     * The function updates a household using a list of household DTOs and returns a ResponseEntity with a
     * string.
     *
     * @param householdDTO A list of HouseholdDTO objects.
     * @return The method is returning a ResponseEntity object with a generic type of String.
     */
    HouseholdDTO updateHousehold(HouseholdDTO householdDTO);

    /**
     * To get household details
     *
     * @param householdDTO A HouseholdDTO objects.
     * @return The method is returning a HouseholdDTO object.
     */
    HouseholdDTO getHousehold(String householdDTO);

    /**
     * To get household member details
     *
     * @param patientId a household member PatientId.
     * @return The method is returning a HouseholdMemberDto object.
     */
    HouseholdMemberDTO getHouseholdMemberByPatientId(String patientId);

    /**
     * To get household member details
     *
     * @param id a household member PatientId.
     * @return The method is returning a HouseholdMemberDto object.
     */
    HouseholdMemberDTO getHouseholdMemberById(String id);

    /**
     * To create household member
     *
     * @param householdMemberDTO A HouseholdDTO Member.
     * @return The method is returning a HouseholdMemberDTO object.
     */
    HouseholdMemberDTO createHouseholdMember(HouseholdMemberDTO householdMemberDTO);

    /**
     * To create household member, optionally skipping the dateOfBirth-required check
     * (UHIS-2102: labour/PNC neonate creation doesn't yet have a confirmed source for DOB).
     *
     * @param householdMemberDTO A HouseholdDTO Member.
     * @param skipDateOfBirthValidation when true, allows creation with no dateOfBirth.
     * @return The method is returning a HouseholdMemberDTO object.
     */
    HouseholdMemberDTO createHouseholdMember(HouseholdMemberDTO householdMemberDTO, boolean skipDateOfBirthValidation);

    /**
     * To create household member
     *
     * @param householdMemberDTO A HouseholdDTO Member.
     * @return The method is returning a HouseholdMemberDTO object.
     */
    HouseholdMemberDTO updateHouseholdMember(HouseholdMemberDTO householdMemberDTO);

    /**
     * Retrieve household list.
     *
     * @param request - RequestDTO Entity
     * @return HouseholdDTO List
     */
    List<HouseholdDTO> getHouseholdList(RequestDTO request);

    /**
     * V2 variant of {@link #getHouseholdList}: fetches the complete village result
     * set in one call (no cross-service page loop needed) and skips the Device sub-bundle fetch
     * (unused — see {@link com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper#mapHousehold(com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO, org.hl7.fhir.r4.model.Device)}).
     * Used only by the {@code /offline-sync/households} endpoint; {@link #getHouseholdList} is
     * unaffected and still backs {@code /fetch-synced-data}.
     *
     * @param request - RequestDTO Entity
     * @return HouseholdDTO List
     */
    List<HouseholdDTO> getHouseholdListV2(RequestDTO request);

    /**
     * Retrieve household member list.
     *
     * @param request - RequestDTO Entity
     * @return HouseholdMemberDTO List
     */
    List<HouseholdMemberDTO> getHouseholdMemberList(RequestDTO request);

    /**
     * V2 variant of {@link #getHouseholdMemberList}: fetches the complete result set
     * in one call (no cross-service page loop needed). Used only by the
     * {@code /offline-sync/members} endpoint; {@link #getHouseholdMemberList} is unaffected and
     * still backs {@code /fetch-synced-data}.
     *
     * @param request - RequestDTO Entity
     * @return HouseholdMemberDTO List
     */
    List<HouseholdMemberDTO> getHouseholdMemberListV2(RequestDTO request);

    /**
     * get Household Details ny PatientId
     *
     * @param patientId patient Id
     * @param includes  List of include resources
     * @return Household Object
     */
    HouseholdDTO getHouseholdByMemberPatientId(String patientId, List<String> includes);

    /**
     * Get Household member by villages that has patient vitals
     *
     * Unique member ids are discovered once per village + sync-window and reused for later
     * skip/limit pages in that window.
     *
     * @param villages        - List of villages
     * @param lastSyncTime    - Last Sync time
     * @param currentSyncTime - Current Sync time
     * @param projections     - List of elements to project
     * @param skip            - skip
     * @param limit           - limit
     * @return - List of member Ids
     */
    List<String> getHouseholdMemberByVillagesWithPatientVitals(List<String> villages, Date lastSyncTime,
                                                               Date currentSyncTime, List<String> projections, int skip, int limit);

    /**
     * Retrieves a RelatedPerson resource from the FHIR server using the patient's ID.
     * It uses the FHIR client to search for the RelatedPerson resource where the identifier matches the provided patient ID.
     *
     * @param patientId The ID of the patient for whom the RelatedPerson resource is to be fetched.
     * @return The RelatedPerson resource fetched from the FHIR server.
     */
    RelatedPerson getRelatedPersonByPatientId(String patientId);

    /**
     * Same as {@link #getRelatedPersonByPatientId(String)}, but scoped to {@code districtCode} -
     * for callers whose own ambient user context has no resolvable district (e.g. the offline-sync
     * JOB_USER account), but who already resolved one from the write's own provenance.
     *
     * @param patientId The ID of the patient for whom the RelatedPerson resource is to be fetched.
     * @param districtCode the FHIR partition to scope the read to
     * @return The RelatedPerson resource fetched from the FHIR server.
     */
    RelatedPerson getRelatedPersonByPatientId(String patientId, String districtCode);

    /**
     * Get Household by Id
     *
     * @param id - Household Id
     * @return - HouseholdDTO
     */
    HouseholdDTO getHouseholdById(String id);

    /**
     * Get RelatedPerson count by Household id
     *
     * @param householdId - Household id
     * @return - RelatedPerson count
     */
    int getRelatedPersonCountByHouseholdId(String householdId);

    /**
     * Update Household member signature
     *
     * @param request - RequestDTO Entity
     * @return HouseholdMemberDTO
     */
    HouseholdMemberDTO updateSignature(RequestDTO request);

    /**
     * Retrieves a household members by their IDs.
     * <p>
     * Given a household member IDs, this method retrieves the corresponding household member object.
     * It utilizes the {@link HouseholdService} to fetch the household member data from the database.
     * </p>
     *
     * @param memberIds The IDs of the household member to retrieve.
     * @return The list of HouseholdMemberDTO object corresponding to the given ID.
     */
    List<HouseholdMemberDTO> getHouseHoldByMemberIds(List<String> memberIds);

    /**
     * This method used to get the members of household.
     * 
     * @param requestDTO A RequestDTO object
     * @return List<PatientDTO> list of PatientDTO Object is being returned.
     */
    List<PatientDTO> getMemberIdByHousehold(RequestDTO requestDTO);

    /**
     * Get Related Person by id
     *
     * @param id - Related Person id
     * @return - Related Person Object
     */
    RelatedPerson getRelatedPersonById(String id);

    /**
     * Same as {@link #getRelatedPersonById(String)}, but scoped to {@code districtCode} - for
     * callers whose own ambient user context has no resolvable district (e.g. the offline-sync
     * JOB_USER account), but who already resolved one from the write's own provenance.
     *
     * @param id - Related Person id
     * @param districtCode - the FHIR partition to scope the read to
     * @return - Related Person Object
     */
    RelatedPerson getRelatedPersonById(String id, String districtCode);

    /**
     * Resolves RelatedPerson and optional Patient FHIR ids for the given national ids and/or base entity ids.
     *
     * @param request request containing nationalIds and/or baseEntityIds
     * @return map of lookup key (nationalId or baseEntityId) to memberId/patientId; only matched ids are returned
     */
    Map<String, MemberFhirLookupDTO> getMemberFhirIdsByNationalIds(RequestDTO request);
}
