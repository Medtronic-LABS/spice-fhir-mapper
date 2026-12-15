package com.mdtlabs.coreplatform.fhirmapper.simpleappsync.service;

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

/**
 * <p>
 * The FHIR reads and Subscription writes of simple-app-service's UHIS to SimpleApp synchronisation (UHIS-3461), so that
 * service never reads fhir-server's database or calls fhir-server itself. fhir-mapper owns the partition (tenant), the
 * identifier systems and the search cache control.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
public interface SimpleAppSyncService {

    /**
     * The current versions of one resource type in one partition written at or after {@code since}, oldest first.
     *
     * @param request the partition, type, time window, code filters and limit
     * @return at most {@code limit} changes, and whether more are left
     */
    SimpleAppChangesDTO changes(SimpleAppChangesRequestDTO request);

    /**
     * The current version of one resource: FOUND, NOT_FOUND or DELETED.
     *
     * @param request the partition (or none), type and id
     * @return the status, version, times and the resource JSON
     */
    SimpleAppResourceDTO resource(SimpleAppResourceRequestDTO request);

    /**
     * A patient's Conditions, MedicationRequests and Appointments.
     *
     * @param request the partition, patient and types
     * @return the records, sorted by type then id
     */
    SimpleAppPatientRecordsDTO patientRecords(SimpleAppPatientRecordsRequestDTO request);

    /**
     * The Organization of the patient's earliest Provenance.
     *
     * @param request the partition and patient
     * @return the Organization id, or none
     */
    SimpleAppRegisteringFacilityDTO registeringFacility(SimpleAppPatientRequestDTO request);

    /**
     * The {@code base-entity-id} values of the patient's members.
     *
     * @param request the partition and patient
     * @return the values
     */
    SimpleAppMemberBaseEntityIdsDTO memberBaseEntityIds(SimpleAppPatientRequestDTO request);

    /**
     * Writes (creates or replaces) a REST-hook Subscription in one partition.
     *
     * @param request the partition, id and channel
     * @return written
     */
    SimpleAppSubscriptionDTO subscription(SimpleAppSubscriptionRequestDTO request);
}
