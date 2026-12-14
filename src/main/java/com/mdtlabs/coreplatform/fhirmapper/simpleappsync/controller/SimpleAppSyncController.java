package com.mdtlabs.coreplatform.fhirmapper.simpleappsync.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppChangesDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppChangesRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppMemberBaseEntityIdsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppPatientRecordsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppPatientRecordsRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppPatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppRegisteringFacilityDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppResourceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppResourceRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppSubscriptionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppSubscriptionRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.simpleappsync.service.SimpleAppSyncService;

/**
 * <p>
 * Internal API of simple-app-service's UHIS to SimpleApp synchronisation (UHIS-3461): its FHIR reads and its Subscription
 * writes, so it never reads fhir-server's database or calls fhir-server directly. Called as the job user.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@RestController
@RequestMapping(Constants.SIMPLEAPP_SYNC_BASE_PATH)
public class SimpleAppSyncController {

    private final SimpleAppSyncService simpleAppSyncService;

    public SimpleAppSyncController(SimpleAppSyncService simpleAppSyncService) {
        this.simpleAppSyncService = simpleAppSyncService;
    }

    /**
     * The current versions of one resource type in one partition written since a time, oldest first.
     *
     * @param request the partition, type, window, filters and limit
     * @return the changes and whether more are left
     */
    @PostMapping(Constants.SIMPLEAPP_SYNC_CHANGES_PATH)
    public SimpleAppChangesDTO changes(@RequestBody SimpleAppChangesRequestDTO request) {
        return simpleAppSyncService.changes(request);
    }

    /**
     * The current version of one resource.
     *
     * @param request the partition (or none), type and id
     * @return FOUND with the resource, NOT_FOUND or DELETED
     */
    @PostMapping(Constants.SIMPLEAPP_SYNC_RESOURCE_PATH)
    public SimpleAppResourceDTO resource(@RequestBody SimpleAppResourceRequestDTO request) {
        return simpleAppSyncService.resource(request);
    }

    /**
     * A patient's Conditions, MedicationRequests and Appointments.
     *
     * @param request the partition, patient and types
     * @return the records
     */
    @PostMapping(Constants.SIMPLEAPP_SYNC_PATIENT_RECORDS_PATH)
    public SimpleAppPatientRecordsDTO patientRecords(@RequestBody SimpleAppPatientRecordsRequestDTO request) {
        return simpleAppSyncService.patientRecords(request);
    }

    /**
     * The Organization of the patient's earliest Provenance.
     *
     * @param request the partition and patient
     * @return the Organization id, or none
     */
    @PostMapping(Constants.SIMPLEAPP_SYNC_REGISTERING_FACILITY_PATH)
    public SimpleAppRegisteringFacilityDTO registeringFacility(@RequestBody SimpleAppPatientRequestDTO request) {
        return simpleAppSyncService.registeringFacility(request);
    }

    /**
     * The {@code base-entity-id} values of the patient's members.
     *
     * @param request the partition and patient
     * @return the values
     */
    @PostMapping(Constants.SIMPLEAPP_SYNC_MEMBER_BASE_ENTITY_IDS_PATH)
    public SimpleAppMemberBaseEntityIdsDTO memberBaseEntityIds(@RequestBody SimpleAppPatientRequestDTO request) {
        return simpleAppSyncService.memberBaseEntityIds(request);
    }

    /**
     * Writes a REST-hook Subscription in one partition.
     *
     * @param request the partition, id and channel
     * @return written
     */
    @PutMapping(Constants.SIMPLEAPP_SYNC_SUBSCRIPTION_PATH)
    public SimpleAppSubscriptionDTO subscription(@RequestBody SimpleAppSubscriptionRequestDTO request) {
        return simpleAppSyncService.subscription(request);
    }
}
