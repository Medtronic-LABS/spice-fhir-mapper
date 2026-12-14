package com.mdtlabs.coreplatform.fhirmapper.spicelink.controller;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpiceOrganizationLookupDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpiceOrganizationLookupRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpicePatientLookupDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpicePatientLookupRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.spicelink.service.SpiceLinkLookupService;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SpiceLinkLookupControllerTest {

    private final SpiceLinkLookupService service = mock(SpiceLinkLookupService.class);
    private final SpiceLinkLookupController controller = new SpiceLinkLookupController(service);

    @Test
    void bothLookupsAreHandedToTheService() {
        SpicePatientLookupRequestDTO patients = new SpicePatientLookupRequestDTO("49", List.of("1"));
        SpicePatientLookupDTO matches = new SpicePatientLookupDTO(Map.of("1", Set.of("5")), Map.of());
        SpiceOrganizationLookupRequestDTO organizations = new SpiceOrganizationLookupRequestDTO(List.of("7"));
        SpiceOrganizationLookupDTO live = new SpiceOrganizationLookupDTO(Set.of("7"));
        when(service.patientsByBaseEntityId(patients)).thenReturn(matches);
        when(service.liveOrganizations(organizations)).thenReturn(live);

        assertSame(matches, controller.patientsByBaseEntityId(patients));
        assertSame(live, controller.liveOrganizations(organizations));
    }
}
