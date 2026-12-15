package com.mdtlabs.coreplatform.fhirmapper.simpleappsync.controller;

import java.util.List;

import org.junit.jupiter.api.Test;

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

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SimpleAppSyncControllerTest {

    private final SimpleAppSyncService service = mock(SimpleAppSyncService.class);
    private final SimpleAppSyncController controller = new SimpleAppSyncController(service);

    @Test
    void everyEndpointIsHandedToTheService() {
        SimpleAppChangesRequestDTO changesRequest = new SimpleAppChangesRequestDTO();
        SimpleAppChangesDTO changes = new SimpleAppChangesDTO(List.of(), false);
        SimpleAppResourceRequestDTO resourceRequest = new SimpleAppResourceRequestDTO();
        SimpleAppResourceDTO resource = new SimpleAppResourceDTO();
        SimpleAppPatientRecordsRequestDTO recordsRequest = new SimpleAppPatientRecordsRequestDTO();
        SimpleAppPatientRecordsDTO records = new SimpleAppPatientRecordsDTO(List.of());
        SimpleAppPatientRequestDTO patient = new SimpleAppPatientRequestDTO(49, "600");
        SimpleAppRegisteringFacilityDTO facility = new SimpleAppRegisteringFacilityDTO("861606");
        SimpleAppMemberBaseEntityIdsDTO markers = new SimpleAppMemberBaseEntityIdsDTO(List.of("43846"));
        SimpleAppSubscriptionRequestDTO subscriptionRequest = new SimpleAppSubscriptionRequestDTO();
        SimpleAppSubscriptionDTO written = new SimpleAppSubscriptionDTO(true);
        when(service.changes(changesRequest)).thenReturn(changes);
        when(service.resource(resourceRequest)).thenReturn(resource);
        when(service.patientRecords(recordsRequest)).thenReturn(records);
        when(service.registeringFacility(patient)).thenReturn(facility);
        when(service.memberBaseEntityIds(patient)).thenReturn(markers);
        when(service.subscription(subscriptionRequest)).thenReturn(written);

        assertSame(changes, controller.changes(changesRequest));
        assertSame(resource, controller.resource(resourceRequest));
        assertSame(records, controller.patientRecords(recordsRequest));
        assertSame(facility, controller.registeringFacility(patient));
        assertSame(markers, controller.memberBaseEntityIds(patient));
        assertSame(written, controller.subscription(subscriptionRequest));
    }
}
