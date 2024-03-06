package com.mdtlabs.coreplatform.fhirmapper.user.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.user.service.UserService;

/**
 * <p>
 * A class that create users and  organizations.
 * </p>
 *
 * @author Ragul Venkatesan
 * @since Mar 04, 2024
 */
@RestController
@Validated
public class UserController {

    @Autowired
    private UserService userService;

    /**
     * Creates a new user based on the provided UserRequestDTO object.
     *
     * @param userRequestDTO The `userRequestDTO` parameter is of type `UserRequestDTO` and it represents
     *                       the data that is sent in the request body when creating a new user. The `@RequestBody` annotation
     *                       indicates that the `userRequestDTO` object will be automatically populated from the request body
     *                       JSON data.
     * @return `UserRequestDTO`
     */
    @PostMapping("/user/create")
    public UserRequestDTO createUser(@RequestBody UserRequestDTO userRequestDTO) {
        return userService.createUser(userRequestDTO);
    }

    /**
     * Creates a new organization using the provided HealthFacilityRequestDTO object.
     *
     * @param healthFacilityRequestDTO The `healthFacilityRequestDTO` parameter is of type
     *                                 `HealthFacilityRequestDTO`, which is a data transfer object used to transfer data related to
     *                                 creating a health facility organization. In this case, it is being passed as a request body in a
     *                                 POST request to create a new organization. The
     * @return `HealthFacilityRequestDTO`
     */
    @PostMapping("/organization/create")
    public HealthFacilityRequestDTO createOrganization(@RequestBody HealthFacilityRequestDTO healthFacilityRequestDTO) {
        return userService.createOrganization(healthFacilityRequestDTO);
    }
}
