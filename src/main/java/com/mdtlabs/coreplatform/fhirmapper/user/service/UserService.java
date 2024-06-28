package com.mdtlabs.coreplatform.fhirmapper.user.service;

import java.util.List;

import org.hl7.fhir.r4.model.Practitioner;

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
     * Update a Practitioner object in a FHIR server.
     * It retrieves the Practitioner object by its ID, maps the details from a UserRequestDTO object to the Practitioner object,
     * and sends a PUT request to the FHIR server to update the Practitioner.
     *
     * @param userRequestDTO The UserRequestDTO object containing the details to be updated.
     * @return The UserRequestDTO object after the update.
     */
    UserRequestDTO updateUser(UserRequestDTO userRequestDTO);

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

    /**
     * Update an Organization object in a FHIR server.
     * It retrieves the Organization object by its ID, maps the details from a HealthFacilityRequestDTO object to the Organization object,
     * and sends a PUT request to the FHIR server to update the Organization.
     *
     * @param healthFacilityRequestDTO The HealthFacilityRequestDTO object containing the details to be updated.
     * @return The HealthFacilityRequestDTO object after the update.
     */
    HealthFacilityRequestDTO updateOrganization(HealthFacilityRequestDTO healthFacilityRequestDTO);

    /**
     * Deactivate a user in the FHIR server.
     *
     * @param userId The ID of the user to be deactivated.
     */
    void deleteUser(String userId);

    /**
     * Deactivate an organization in the FHIR server.
     *
     * @param organizationId The ID of the organization to be deactivated.
     */
    void deleteOrganization(String organizationId);

    /**
     * Deactivate a list user in the FHIR server.
     * 
     * @param userIds
     */
    void deleteUsers(List<String> userIds);

    /**
     * get user by userId
     *
     * @param userId
     */
    Practitioner getUserById(String userId);
}
