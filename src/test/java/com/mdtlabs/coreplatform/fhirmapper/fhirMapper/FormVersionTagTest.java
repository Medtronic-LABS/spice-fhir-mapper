package com.mdtlabs.coreplatform.fhirmapper.fhirMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.Resource;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FormVersionRefDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;

/** UHIS-3826 (WB1-B8): a record's Encounter keeps the form versions it was captured on, as meta tags. */
class FormVersionTagTest {

    private static FormVersionRefDTO ref(String formType, Long definitionId, Integer version) {
        FormVersionRefDTO ref = new FormVersionRefDTO();
        ref.setFormType(formType);
        ref.setDefinitionId(definitionId);
        ref.setVersion(version);
        return ref;
    }

    private static EncounterDetailsDTO details(FormVersionRefDTO... refs) {
        EncounterDetailsDTO details = new EncounterDetailsDTO();
        details.setFormVersions(refs.length == 0 ? null : new ArrayList<>(Arrays.asList(refs)));
        return details;
    }

    private static List<Coding> tags(Encounter encounter) {
        return encounter.getMeta().getTag().stream()
                .filter(t -> FhirIdentifierConstants.FORM_VERSION_SYSTEM_URL.equals(t.getSystem())).toList();
    }

    @Test
    void eachFormVersionBecomesATagOnTheEncounter() {
        Encounter encounter = new Encounter();

        FhirAssessmentMapper.addFormVersionTags(encounter, details(ref("anc", 41L, 3), ref("rmnch_anc_summary", 42L, 1)));

        List<Coding> tags = tags(encounter);
        assertEquals(2, tags.size());
        assertEquals("anc", tags.get(0).getCode());
        assertEquals("3", tags.get(0).getVersion());
        assertEquals("definition 41", tags.get(0).getDisplay());
        assertEquals("rmnch_anc_summary", tags.get(1).getCode());
        assertTrue(FhirIdentifierConstants.FORM_VERSION_SYSTEM_URL.endsWith("form-version"));
    }

    @Test
    void aRecordWithoutVersionsIsSavedAsBefore() {
        Encounter encounter = new Encounter();

        FhirAssessmentMapper.addFormVersionTags(encounter, details());
        FhirAssessmentMapper.addFormVersionTags(encounter, new EncounterDetailsDTO());
        FhirAssessmentMapper.addFormVersionTags(encounter, null);

        assertTrue(encounter.getMeta().getTag().isEmpty());
    }

    @Test
    void incompleteEntriesAreSkippedAndADefinitionIdIsOptional() {
        Encounter encounter = new Encounter();

        FhirAssessmentMapper.addFormVersionTags(encounter, details(null, ref(null, 1L, 2), ref(" ", 1L, 2),
                ref("anc", 1L, null), ref("anc", 1L, 0), ref("pncMother", null, 2)));

        List<Coding> tags = tags(encounter);
        assertEquals(1, tags.size());
        assertEquals("pncMother", tags.get(0).getCode());
        assertNull(tags.get(0).getDisplay());
    }

    @Test
    void theVersionARecordWasCapturedOnIsNeverReplacedByALaterUpdate() {
        Encounter encounter = new Encounter();
        FhirAssessmentMapper.addFormVersionTags(encounter, details(ref("anc", 41L, 3)));

        // the same visit updated later, after version 4 was published
        FhirAssessmentMapper.addFormVersionTags(encounter, details(ref("anc", 50L, 4)));

        assertEquals(1, tags(encounter).size());
        assertEquals("3", tags(encounter).get(0).getVersion());
    }

    @Test
    void setEncounterTagsTheVisitAndChangesNothingElseWhenThereAreNoVersions() {
        FhirAssessmentMapper mapper = new FhirAssessmentMapper();
        EncounterDetailsDTO tagged = details(ref("anc", 41L, 3));
        EncounterDetailsDTO plain = details();
        for (EncounterDetailsDTO d : List.of(tagged, plain)) {
            com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO provenance = new com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO();
            provenance.setOrganizationId("5");
            provenance.setUserId("7");
            d.setProvenance(provenance);
        }
        Encounter withVersions = mapper.setEncounter(new Encounter(), tagged, "ANC", true);
        Encounter without = mapper.setEncounter(new Encounter(), plain, "ANC", true);

        assertEquals(1, tags(withVersions).size());
        assertTrue(without.getMeta().getTag().isEmpty());
        assertEquals(without.getIdentifier().size(), withVersions.getIdentifier().size(), "only the tag is added");
    }

    @Test
    void thePhonesJsonIsReadAndOldJsonWithoutTheFieldStillWorks() throws Exception {
        ObjectMapper json = JsonMapper.builder().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false).build();
        EncounterDetailsDTO sent = json.readValue(
                "{\"formVersions\":[{\"formType\":\"anc\",\"definitionId\":41,\"version\":3}]}", EncounterDetailsDTO.class);
        EncounterDetailsDTO old = json.readValue("{\"householdId\":\"h1\"}", EncounterDetailsDTO.class);

        assertEquals(3, sent.getFormVersions().get(0).getVersion());
        assertNull(old.getFormVersions());
    }

    private static HouseholdMemberDTO member() {
        HouseholdMemberDTO member = TestDataProvider.getHouseHoldMember();
        member.setLatitude(23.8);
        member.setLongitude(90.4);
        return member;
    }

    private static HouseholdDTO household() {
        HouseholdDTO household = TestDataProvider.getHouseholdData();
        household.setLatitude(23.8);
        household.setLongitude(90.4);
        return household;
    }

    private static List<Coding> formTags(Resource resource) {
        return resource.getMeta().getTag().stream()
                .filter(t -> FhirIdentifierConstants.FORM_VERSION_SYSTEM_URL.equals(t.getSystem())).toList();
    }

    @Test
    void aHouseholdRegistrationTagsItsGroupAndAMemberRegistrationItsRelatedPerson() {
        FhirMapper mapper = new FhirMapper();
        HouseholdDTO household = household();
        household.setFormVersions(List.of(ref("household_registration", 70L, 3)));
        HouseholdMemberDTO member = member();
        member.setFormVersions(List.of(ref("household_member_registration", 80L, 4)));

        Group group = mapper.setGroup(household, new Group());
        RelatedPerson person = mapper.setRelatedPerson(member, new RelatedPerson());

        assertEquals("household_registration", formTags(group).get(0).getCode());
        assertEquals("3", formTags(group).get(0).getVersion());
        assertEquals("definition 70", formTags(group).get(0).getDisplay());
        assertEquals("household_member_registration", formTags(person).get(0).getCode());
        assertEquals("4", formTags(person).get(0).getVersion());
    }

    @Test
    void anEditedRegistrationKeepsTheVersionItWasFirstCapturedOn() {
        FhirMapper mapper = new FhirMapper();
        HouseholdMemberDTO first = member();
        first.setFormVersions(List.of(ref("household_member_registration", 80L, 4)));
        RelatedPerson person = mapper.setRelatedPerson(first, new RelatedPerson());
        HouseholdMemberDTO edit = member();
        edit.setFormVersions(List.of(ref("household_member_registration", 81L, 5)));

        mapper.setRelatedPerson(edit, person);

        assertEquals(1, formTags(person).size());
        assertEquals("4", formTags(person).get(0).getVersion());
    }

    @Test
    void aRegistrationFromAnOlderAppGetsNoTag() {
        FhirMapper mapper = new FhirMapper();
        HouseholdDTO household = household();
        household.setFormVersions(null);

        assertTrue(formTags(mapper.setGroup(household, new Group())).isEmpty());
        HouseholdMemberDTO member = member();
        member.setFormVersions(null);
        assertTrue(formTags(mapper.setRelatedPerson(member, new RelatedPerson())).isEmpty());
    }
}
