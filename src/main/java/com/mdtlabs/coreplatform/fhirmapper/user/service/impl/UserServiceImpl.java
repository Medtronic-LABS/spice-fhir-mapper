package com.mdtlabs.coreplatform.fhirmapper.user.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.hl7.fhir.r4.model.Address;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Practitioner;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.user.service.UserService;

/**
 * <p>
 * A Class that implements methods for creating users and organizations in a FHIR
 * server.
 * </p>
 *
 * @author Ragul Venkatesan
 * @since Mar 04, 2024
 */
@Service
public class UserServiceImpl implements UserService {

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    @Autowired
    private FhirUtils fhirUtils;

    @Autowired
    private RestApiUtil restApiUtil;

    /**
     * {@inheritDoc}
     */
    public UserRequestDTO createUser(UserRequestDTO userDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String uuid = fhirUtils.getUniqueId();

        Practitioner practitioner = new Practitioner();
        practitioner.addIdentifier().setSystem(FhirIdentifierConstants.USER_SYSTEM_URL);
        practitioner.setActive(Boolean.TRUE);

        HumanName name = new HumanName();
        name.addGiven(userDTO.getFirstName());
        name.setFamily(userDTO.getLastName());
        name.setText(userDTO.getFirstName().concat(Constants.EMPTY_SPACE).concat(userDTO.getLastName()));
        practitioner.addName(name);

        if (null != userDTO.getGender()) {
            if(userDTO.getGender().equalsIgnoreCase(Constants.MALE)) {
                practitioner.setGender(Enumerations.AdministrativeGender.MALE);
            } else if (userDTO.getGender().equalsIgnoreCase(Constants.FEMALE)) {
                practitioner.setGender(Enumerations.AdministrativeGender.FEMALE);
            } else if (userDTO.getGender().equalsIgnoreCase(Constants.NON_BINARY)) {
                practitioner.setGender(Enumerations.AdministrativeGender.OTHER);
            }
        }

        ContactPoint phone = new ContactPoint();
        phone.setSystem(ContactPoint.ContactPointSystem.PHONE);
        phone.setValue(userDTO.getPhoneNumber());
        practitioner.addTelecom(phone);

        ContactPoint email = new ContactPoint();
        email.setSystem(ContactPoint.ContactPointSystem.EMAIL);
        email.setValue(userDTO.getUsername());
        practitioner.addTelecom(email);

        String fullUrl = Constants.FHIR_BASE_URL.concat(uuid);
        String url =
                Constants.FHIR_RESOURCE_PRACTITIONER.concat(Constants.FORWARD_SLASH)
                        .concat(Constants.FHIR_BASE_URL)
                        .concat(uuid);
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, practitioner, bundle);
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));

        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        userDTO.setFhirId(response.get(Constants.FHIR_RESOURCE_PRACTITIONER).get(Constants.ZERO));

        return userDTO;
    }

    /**
     * {@inheritDoc}
     */
    public HealthFacilityRequestDTO createOrganization(HealthFacilityRequestDTO healthFacilityRequestDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String uuid = fhirUtils.getUniqueId();

        Organization organization = new Organization();
        organization.addIdentifier().setSystem(FhirIdentifierConstants.ORGANIZATION_SYSTEM_URL);
        organization.setActive(Boolean.TRUE);
        organization.addType().addCoding().setCode(Constants.CLINIC).setSystem(Constants.LOINC_URL);
        organization.setName(healthFacilityRequestDTO.getName());
        organization.addTelecom()
                .setValue(healthFacilityRequestDTO.getPhuFocalPersonNumber())
                .setSystem(ContactPoint.ContactPointSystem.PHONE);
        organization.addAddress()
                .setDistrict(healthFacilityRequestDTO.getDistrict().getName())
                .setCountry(healthFacilityRequestDTO.getCountry().getName())
                .setPostalCode(healthFacilityRequestDTO.getPostalCode())
                .setUse(Address.AddressUse.WORK)
                .setType(Address.AddressType.BOTH)
                .setText(healthFacilityRequestDTO.getAddress());

        String fullUrl = Constants.FHIR_BASE_URL.concat(uuid);
        String url =
                Constants.FHIR_RESOURCE_ORGANIZATION.concat(Constants.FORWARD_SLASH)
                        .concat(Constants.FHIR_BASE_URL)
                        .concat(uuid);
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, organization, bundle);
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));

        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        healthFacilityRequestDTO.setFhirId(response.get(Constants.FHIR_RESOURCE_ORGANIZATION).get(Constants.ZERO));

        List<UserRequestDTO> userRequestDTOList = new ArrayList<>();
        for (UserRequestDTO userRequestDTO : healthFacilityRequestDTO.getUsers()) {
            userRequestDTOList.add(createUser(userRequestDTO));
        }
        healthFacilityRequestDTO.setUsers(userRequestDTOList);
        return healthFacilityRequestDTO;
    }
}
