package com.mdtlabs.coreplatform.fhirmapper.registeration.controller;

import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.registration.service.RegistrationService;
import com.mdtlabs.coreplatform.fhirmapper.registration.controller.*;;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class RegistrationControllerTest {

    @InjectMocks
    private RegistrationController registrationController;

    @Mock
    private RegistrationService registrationService;

    @Test
    void testRegisterPatientAndMember() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        EnrollmentResponseDTO response = new EnrollmentResponseDTO();

        when(registrationService.registerPatientAndMember(request)).thenReturn(response);
        
        EnrollmentResponseDTO actualResponse = registrationController.registerPatientAndMember(request);
        assertNotNull(actualResponse);
    }
    
}
