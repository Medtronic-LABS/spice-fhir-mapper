package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import org.hl7.fhir.r4.model.RelatedPerson;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;

class RelatedPersonIdentifiersTest {

    @Test
    void applyDemographicIdentifiersFromEnrollment_setsNationalIdAndGeoIdentifiers() {
        RelatedPerson relatedPerson = new RelatedPerson();
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.getBioData().setIdentityType("national-id");
        request.getBioData().setIdentityValue("1234567890");
        request.setPatientUniqueId("PAT-001");
        request.setQrCode("QR-001");

        RelatedPersonIdentifiers.applyDemographicIdentifiersFromEnrollment(relatedPerson.getIdentifier(), request);

        Assertions.assertTrue(relatedPerson.getIdentifier().stream()
                .anyMatch(id -> FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL.equals(id.getSystem())
                        && "national-id".equals(id.getValue())));
        Assertions.assertTrue(relatedPerson.getIdentifier().stream()
                .anyMatch(id -> FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID.equals(id.getSystem())
                        && "1234567890".equals(id.getValue())));
        Assertions.assertTrue(relatedPerson.getIdentifier().stream()
                .anyMatch(id -> FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL.equals(id.getSystem())
                        && "PAT-001".equals(id.getValue())));
        Assertions.assertTrue(relatedPerson.getIdentifier().stream()
                .anyMatch(id -> FhirIdentifierConstants.PATIENT_QR_CODE_SYSTEM_URL.equals(id.getSystem())
                        && "QR-001".equals(id.getValue())));
    }

    @Test
    void applyDemographicIdentifiersFromMember_setsSharedIdentifiers() {
        RelatedPerson relatedPerson = new RelatedPerson();
        HouseholdMemberDTO member = TestDataProvider.getHouseHoldMember();
        member.setIdType("national-id");
        member.setNationalId("9999999999");
        member.setPatientId("PAT-002");
        member.setQrCode("QR-002");
        member.setVillageId(10L);
        member.setSubVillageId(20L);

        RelatedPersonIdentifiers.applyDemographicIdentifiersFromMember(relatedPerson, member);

        Assertions.assertTrue(relatedPerson.getIdentifier().stream()
                .anyMatch(id -> FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID.equals(id.getSystem())
                        && "9999999999".equals(id.getValue())));
        Assertions.assertTrue(relatedPerson.getIdentifier().stream()
                .anyMatch(id -> FhirIdentifierConstants.UNION_SYSTEM_URL.equals(id.getSystem())
                        && "10".equals(id.getValue())));
        Assertions.assertTrue(relatedPerson.getIdentifier().stream()
                .anyMatch(id -> FhirIdentifierConstants.VILLAGE_SYSTEM_URL.equals(id.getSystem())
                        && "20".equals(id.getValue())));
    }

    @Test
    void addIfAbsent_doesNotOverwriteExistingIdentifier() {
        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_RISK_LEVEL_URL).setValue("HIGH");

        RelatedPersonIdentifiers.addIfAbsent(relatedPerson.getIdentifier(),
                FhirIdentifierConstants.PATIENT_RISK_LEVEL_URL, "LOW");

        Assertions.assertEquals(1, relatedPerson.getIdentifier().size());
        Assertions.assertEquals("HIGH", relatedPerson.getIdentifier().getFirst().getValue());
    }

    @Test
    void applyCreatorIfAbsent_doesNotOverwriteExistingCreatorIdentifiers() {
        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.addIdentifier()
                .setSystem(FhirIdentifierConstants.MEMBER_CREATED_BY_SPICE_USER_ID_SYSTEM_URL)
                .setValue("100");
        relatedPerson.addIdentifier()
                .setSystem(FhirIdentifierConstants.MEMBER_CREATED_BY_ROLE_NAME_SYSTEM_URL)
                .setValue("Nurse");

        RelatedPersonIdentifiers.applyCreatorIfAbsent(relatedPerson, 999L, "Doctor");

        Assertions.assertEquals(2, relatedPerson.getIdentifier().size());
        Assertions.assertTrue(relatedPerson.getIdentifier().stream()
                .anyMatch(id -> FhirIdentifierConstants.MEMBER_CREATED_BY_SPICE_USER_ID_SYSTEM_URL.equals(id.getSystem())
                        && "100".equals(id.getValue())));
        Assertions.assertTrue(relatedPerson.getIdentifier().stream()
                .anyMatch(id -> FhirIdentifierConstants.MEMBER_CREATED_BY_ROLE_NAME_SYSTEM_URL.equals(id.getSystem())
                        && "Nurse".equals(id.getValue())));
    }
}
