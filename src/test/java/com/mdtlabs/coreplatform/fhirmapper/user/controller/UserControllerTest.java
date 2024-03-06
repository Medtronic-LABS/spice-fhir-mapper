package com.mdtlabs.coreplatform.fhirmapper.user.controller;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.user.service.UserService;

/**
 * <p>
 * UserControllerTest class used to test all possible positive
 * and negative cases for all methods and conditions used in UserController class.
 * </p>
 *
 * @author Ragul Venkatesan
 * @since Mar 11, 2024
 */

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserControllerTest {

    @Mock
    UserService userService;

    @InjectMocks
    UserController userController;

    @Test
    void createUser() {
        UserRequestDTO userRequestDTO = TestDataProvider.getUserRequestDTO();
        when(userService.createUser(userRequestDTO)).thenReturn(userRequestDTO);
        UserRequestDTO response = userController.createUser(userRequestDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(response.getUsername(), userRequestDTO.getUsername());
    }

    @Test
    void createOrganization() {
        HealthFacilityRequestDTO healthFacilityRequestDTO = TestDataProvider.getHealthFacilityRequestDTO();
        when(userService.createOrganization(healthFacilityRequestDTO)).thenReturn(healthFacilityRequestDTO);
        HealthFacilityRequestDTO response = userController.createOrganization(healthFacilityRequestDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(response.getName(), healthFacilityRequestDTO.getName());
    }
}