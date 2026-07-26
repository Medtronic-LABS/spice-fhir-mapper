package com.mdtlabs.coreplatform.fhirmapper.immunisation.service;

import java.util.List;
import java.util.Map;

import org.hl7.fhir.r4.model.Bundle;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.ChildVaccinationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ImmunisationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ImmunisationRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ImmunisationSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;

/**
 * Interface for Immunisation Service operations.
 * <p>
 * This interface defines the contract for services handling operations related to Immunisation Service.
 * It includes methods for creating, list, create summary for Immunisation Service,
 * and fetching lists and sequences of Immunisation.
 * </p>
 *
 * @author Premkalyan Sekar
 * @since Created on Feb 14, 2025.
 */
public interface ImmunisationService {

    /**
     * <p>
     *     Create or Update the patient Immunisation resource and its details.
     * </p>
     *
     * @param requestDTO - RequestDTO holds param data to create immunisation.
     * @return SuccessResponse containing the retrieved {@link Map<String, String>}.
     */
    Map<String, String> createOrUpdateImmunisation(ImmunisationRequestDTO requestDTO);

    /**
     * <p>
     *     Retrieves the list of Immunisation details with respect to patient details.
     * </p>
     *
     * @param requestDTO - RequestDTO holds param data to fetch immunisation details.
     * @return SuccessResponse containing the retrieved {@link ImmunisationDTO}.
     */
    List<ImmunisationDTO> getImmunisation(RequestDTO requestDTO);

    /**
     * <p>
     *     Get the immunisation summary details.
     * </p>
     *
     * @param requestDTO - RequestDTO holds param data to get immunisation summary details.
     * @return SuccessResponse containing the retrieved {@link ImmunisationSummaryDTO}.
     */
    ImmunisationSummaryDTO getImmunisationSummary(RequestDTO requestDTO);

    /**
     * <p>
     *     Method used to Create the immunisation summary details.
     * </p>
     *
     * @param request  - RequestDTO holds param data to create immunisation summary details.
     * @return SuccessResponse containing the retrieved {@link ImmunisationSummaryDTO}.
     */
    Map<String, String> createImmunisationSummary(ImmunisationSummaryDTO request);

    /**
     * <p>
     *     Method used to get the Immunisation history by the encounter id
     * </p>
     *
     * @param encounterId - Encounter ID
     * @return            - Returns the history details for the immunisation
     */
    ImmunisationSummaryDTO getImmunisationHistory(String encounterId);

    /**
     * <p>
     *     Builds a single Immunization resource for a vaccine dose and adds it to the given transaction
     *     bundle as a POST entry, tracking it into the vaccinated/missed dose lists used by the summary
     *     Observation. Unlike the EPI-schedule create path, this does not stamp age-group/scheduled-date
     *     extensions since those are not known outside the EPI-schedule module.
     * </p>
     *
     * @param bundle          - Transaction bundle to add the Immunization entry to
     * @param provenanceDTO   - Provenance for the bundle entry
     * @param encounterId     - Encounter ID the Immunization references
     * @param patientId       - Patient reference the Immunization references
     * @param vaccination     - Vaccine name/status/date/reason for this dose
     * @param vaccinatedDose  - Accumulator list of vaccinated vaccine names
     * @param missedDose      - Accumulator list of missed vaccine names
     */
    void addImmunizationEntry(Bundle bundle, ProvenanceDTO provenanceDTO, String encounterId, String patientId,
            ChildVaccinationDTO vaccination, List<String> vaccinatedDose, List<String> missedDose);

    /**
     * <p>
     *     Adds the immunization summary Observation (vaccinated/missed vaccine lists) to the given
     *     transaction bundle, tied to the given encounter. Used outside the EPI-schedule module, where
     *     there is no last-scheduled-date to record.
     * </p>
     *
     * @param bundle              - Transaction bundle to add the summary Observation to
     * @param encounterId         - Encounter ID
     * @param patientId           - Patient ID
     * @param encounterDetailsDTO - Encounter details (memberId, provenance)
     * @param vaccinatedDose      - List of vaccinated dose names
     * @param missedDose          - List of missed dose names
     */
    void addImmunizationSummaryObservation(Bundle bundle, String encounterId, String patientId,
            EncounterDetailsDTO encounterDetailsDTO, List<String> vaccinatedDose, List<String> missedDose);
}
