package com.mdtlabs.coreplatform.fhirmapper.user.service;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;

/**
 * <p>
 * Interface that contains methods which are related to Mobile Users
 * </p>
 *
 * @author Ragul Venkatesan
 * @since Mar 04, 2024
 */
public interface UserService {

    /**
     * Creates a new user in a FHIR server based on the provided
     * UserRequestDTO data.
     *
     * @param userRequestDTO The `createUser` method takes a `UserRequestDTO` object as a parameter. This object
     *                       contains information about a user that needs to be created in a system. The method then processes
     *                       this information to create a new user record in the system using FHIR (Fast Healthcare
     *                       Interoperability Resources)
     * @return `UserRequestDTO` object after creating a new user in the
     * system based on the information provided in the `UserRequestDTO` parameter.
     */
    UserRequestDTO createUser(UserRequestDTO userRequestDTO);

    /**
     * Creates a new health facility organization in a FHIR server based
     * on the provided data.
     *
     * @param healthFacilityRequestDTO The `createOrganization` method takes a `HealthFacilityRequestDTO`
     *                                 object as a parameter. This object contains information about a health facility, such as its name,
     *                                 address, phone number, district, country, postal code, and a list of users associated with the
     *                                 facility.
     * @return `HealthFacilityRequestDTO`
     */
    HealthFacilityRequestDTO createOrganization(HealthFacilityRequestDTO healthFacilityRequestDTO);
}
