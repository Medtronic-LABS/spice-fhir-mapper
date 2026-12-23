package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import org.hl7.fhir.r4.model.BooleanType;
import org.hl7.fhir.r4.model.DecimalType;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.IntegerType;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.hl7.fhir.r4.model.StringType;
import org.hl7.fhir.r4.model.Type;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;

class FhirAttributesTest {

    private static final FhirAttribute VILLAGE = FhirAttribute.VILLAGE_NAME;
    private static final FhirAttribute COUNT = FhirAttribute.DISABILITY_PERSONS_COUNT;

    @AfterEach
    void resetFlag() {
        FhirAttributes.setPhase1Enabled(false);
        FhirAttributes.setPhase2Enabled(false);
    }

    private static RelatedPerson memberWithIdentifier(FhirAttribute attribute, String value) {
        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL).setValue("P-1");
        relatedPerson.addIdentifier().setSystem(attribute.getLegacySystem()).setValue(value);
        return relatedPerson;
    }

    private static long identifierCount(RelatedPerson relatedPerson, FhirAttribute attribute) {
        return relatedPerson.getIdentifier().stream()
                .filter(identifier -> attribute.getLegacySystem().equals(identifier.getSystem())).count();
    }

    private static long extensionCount(org.hl7.fhir.r4.model.DomainResource resource, FhirAttribute attribute) {
        return resource.getExtension().stream()
                .filter(extension -> attribute.getExtensionUrl().equals(extension.getUrl())).count();
    }

    @Nested
    class Reads {

        @Test
        void identifierOnly_returnsIdentifierValue() {
            Assertions.assertEquals("KAMALABARI",
                    FhirAttributes.getString(memberWithIdentifier(VILLAGE, "KAMALABARI"), VILLAGE));
        }

        @Test
        void extensionOnly_returnsExtensionValue() {
            RelatedPerson relatedPerson = new RelatedPerson();
            relatedPerson.addExtension(new Extension(VILLAGE.getExtensionUrl(), new StringType("BHELAGURI")));
            Assertions.assertEquals("BHELAGURI", FhirAttributes.getString(relatedPerson, VILLAGE));
        }

        @Test
        void bothPresent_extensionWins() {
            RelatedPerson relatedPerson = memberWithIdentifier(VILLAGE, "OLD");
            relatedPerson.addExtension(new Extension(VILLAGE.getExtensionUrl(), new StringType("NEW")));
            Assertions.assertEquals("NEW", FhirAttributes.getString(relatedPerson, VILLAGE));
        }

        @Test
        void neither_returnsNull() {
            Assertions.assertNull(FhirAttributes.getString(new RelatedPerson(), VILLAGE));
            Assertions.assertNull(FhirAttributes.getString(null, VILLAGE));
        }

        @Test
        void numbers_parseFromBothShapes_andMalformedIsNull() {
            Group group = new Group();
            group.addIdentifier().setSystem(COUNT.getLegacySystem()).setValue("3");
            Assertions.assertEquals(3, FhirAttributes.getInteger(group, COUNT));

            Group converted = new Group();
            converted.addExtension(new Extension(COUNT.getExtensionUrl(), new IntegerType(5)));
            Assertions.assertEquals(5, FhirAttributes.getInteger(converted, COUNT));

            Group malformed = new Group();
            malformed.addIdentifier().setSystem(COUNT.getLegacySystem()).setValue("abc");
            Assertions.assertNull(FhirAttributes.getInteger(malformed, COUNT));

            RelatedPerson member = memberWithIdentifier(FhirAttribute.UPDATED_AT, "1757183400000");
            Assertions.assertEquals(1757183400000L, FhirAttributes.getLong(member, FhirAttribute.UPDATED_AT));
            Assertions.assertNull(FhirAttributes.getLong(memberWithIdentifier(FhirAttribute.UPDATED_AT, ""),
                    FhirAttribute.UPDATED_AT));
        }

        @Test
        void unsupportedResourceType_throws() {
            Encounter encounter = new Encounter();
            Assertions.assertThrows(IllegalArgumentException.class, () -> FhirAttributes.getString(encounter, VILLAGE));
        }
    }

    @Nested
    class WritesWithPhaseOff {

        @Test
        void keepOnNull_upsertsIdentifierExactlyLikeLegacy() {
            RelatedPerson relatedPerson = memberWithIdentifier(VILLAGE, "OLD");
            FhirAttributes.setOrAddKeepOnNull(relatedPerson, VILLAGE, "NEW");
            Assertions.assertEquals("NEW", relatedPerson.getIdentifier().get(1).getValue());

            FhirAttributes.setOrAddKeepOnNull(relatedPerson, VILLAGE, null);
            Assertions.assertEquals("NEW", relatedPerson.getIdentifier().get(1).getValue());

            RelatedPerson fresh = new RelatedPerson();
            FhirAttributes.setOrAddKeepOnNull(fresh, VILLAGE, "  ");
            Assertions.assertTrue(fresh.getIdentifier().isEmpty());
            Assertions.assertTrue(fresh.getExtension().isEmpty());
        }

        @Test
        void clearOnNull_blanksExistingIdentifier_andSkipsBlankAdd() {
            Group group = new Group();
            group.addIdentifier().setSystem(COUNT.getLegacySystem()).setValue("2");
            FhirAttributes.setOrAddClearOnNull(group, COUNT, null);
            // legacy setOrAddGroupIdentifier set "", which HAPI stores as a null value
            Assertions.assertEquals(1, group.getIdentifier().size());
            Assertions.assertNull(group.getIdentifierFirstRep().getValue());

            Group fresh = new Group();
            FhirAttributes.setOrAddClearOnNull(fresh, COUNT, null);
            Assertions.assertTrue(fresh.getIdentifier().isEmpty());
            FhirAttributes.setOrAddClearOnNull(fresh, COUNT, "4");
            Assertions.assertEquals("4", fresh.getIdentifierFirstRep().getValue());
            Assertions.assertTrue(fresh.getExtension().isEmpty());
        }

        @Test
        void add_appendsIdentifierLikeLegacy() {
            Observation observation = new Observation();
            FhirAttributes.add(observation, FhirAttribute.OBSERVATION_ENCOUNTER_TYPE, "assessment");
            Assertions.assertEquals(FhirIdentifierConstants.TYPE_SYSTEM_URL, observation.getIdentifierFirstRep().getSystem());
            Assertions.assertEquals("assessment", observation.getIdentifierFirstRep().getValue());
            Assertions.assertTrue(observation.getExtension().isEmpty());
        }

        @Test
        void alreadyConvertedResource_keepsWritingExtension_forSafeRollback() {
            RelatedPerson relatedPerson = new RelatedPerson();
            relatedPerson.addExtension(new Extension(VILLAGE.getExtensionUrl(), new StringType("OLD")));
            FhirAttributes.setOrAddKeepOnNull(relatedPerson, VILLAGE, "NEW");
            Assertions.assertEquals("NEW", FhirAttributes.getString(relatedPerson, VILLAGE));
            Assertions.assertEquals(0, identifierCount(relatedPerson, VILLAGE));
        }

        @Test
        void migrate_isNoOp() {
            RelatedPerson relatedPerson = memberWithIdentifier(VILLAGE, "KAMALABARI");
            FhirAttributes.migrate(relatedPerson, VILLAGE);
            Assertions.assertEquals(1, identifierCount(relatedPerson, VILLAGE));
            Assertions.assertTrue(relatedPerson.getExtension().isEmpty());
        }
    }

    @Nested
    class WritesWithPhaseOn {

        @Test
        void setOrAdd_writesExtension_removesLegacy_keepsOtherIdentifiers() {
            FhirAttributes.setPhase1Enabled(true);
            RelatedPerson relatedPerson = memberWithIdentifier(VILLAGE, "OLD");
            FhirAttributes.setOrAddKeepOnNull(relatedPerson, VILLAGE, "NEW");

            Assertions.assertEquals(0, identifierCount(relatedPerson, VILLAGE));
            Assertions.assertEquals(1, extensionCount(relatedPerson, VILLAGE));
            Assertions.assertEquals("NEW", FhirAttributes.getString(relatedPerson, VILLAGE));
            Assertions.assertEquals(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL,
                    relatedPerson.getIdentifierFirstRep().getSystem());
        }

        @Test
        void blankOrClearingNull_removesValue() {
            FhirAttributes.setPhase1Enabled(true);
            Group group = new Group();
            FhirAttributes.setOrAddClearOnNull(group, COUNT, "2");
            Assertions.assertInstanceOf(IntegerType.class, group.getExtension().getFirst().getValue());
            FhirAttributes.setOrAddClearOnNull(group, COUNT, null);
            Assertions.assertTrue(group.getExtension().isEmpty());
            Assertions.assertNull(FhirAttributes.getInteger(group, COUNT));
        }

        @Test
        void add_upsertsSingleExtension() {
            FhirAttributes.setPhase1Enabled(true);
            ServiceRequest serviceRequest = new ServiceRequest();
            FhirAttributes.add(serviceRequest, FhirAttribute.CLOSED_REASON, "first");
            FhirAttributes.add(serviceRequest, FhirAttribute.CLOSED_REASON, "second");
            Assertions.assertEquals(1, extensionCount(serviceRequest, FhirAttribute.CLOSED_REASON));
            Assertions.assertEquals("second", FhirAttributes.getString(serviceRequest, FhirAttribute.CLOSED_REASON));
            Assertions.assertTrue(serviceRequest.getIdentifier().isEmpty());
        }

        @Test
        void migrate_convertsIdentifierToExtension() {
            FhirAttributes.setPhase1Enabled(true);
            RelatedPerson relatedPerson = memberWithIdentifier(VILLAGE, "KAMALABARI");
            relatedPerson.addIdentifier().setSystem(FhirAttribute.UPDATED_AT.getLegacySystem()).setValue("1757183400000");

            FhirAttributes.migrate(relatedPerson, VILLAGE, FhirAttribute.UPDATED_AT);

            Assertions.assertEquals(1, relatedPerson.getIdentifier().size());
            Assertions.assertEquals("KAMALABARI", FhirAttributes.getString(relatedPerson, VILLAGE));
            Assertions.assertEquals(1757183400000L, FhirAttributes.getLong(relatedPerson, FhirAttribute.UPDATED_AT));
            Assertions.assertInstanceOf(StringType.class, relatedPerson.getExtension().get(1).getValue());
        }

        @Test
        void migrate_dropsDuplicateIdentifier_whenExtensionAlreadyExists() {
            FhirAttributes.setPhase1Enabled(true);
            RelatedPerson relatedPerson = memberWithIdentifier(FhirAttribute.MARITAL_STATUS, "married");
            relatedPerson.addExtension(new Extension(FhirAttribute.MARITAL_STATUS.getExtensionUrl(), new StringType("married")));

            FhirAttributes.migrate(relatedPerson, FhirAttribute.MARITAL_STATUS);

            Assertions.assertEquals(0, identifierCount(relatedPerson, FhirAttribute.MARITAL_STATUS));
            Assertions.assertEquals(1, extensionCount(relatedPerson, FhirAttribute.MARITAL_STATUS));
        }

        @Test
        void migrate_nonNumericCount_keptAsString() {
            FhirAttributes.setPhase1Enabled(true);
            Group group = new Group();
            group.addIdentifier().setSystem(COUNT.getLegacySystem()).setValue("n/a");
            FhirAttributes.migrate(group, COUNT);
            Assertions.assertInstanceOf(StringType.class, group.getExtension().getFirst().getValue());
            Assertions.assertNull(FhirAttributes.getInteger(group, COUNT));
        }

        @Test
        void isWriteEnabled_followsFlag() {
            Assertions.assertFalse(FhirAttributes.isWriteEnabled(VILLAGE));
            FhirAttributes.setPhase1Enabled(true);
            Assertions.assertTrue(FhirAttributes.isWriteEnabled(VILLAGE));
        }
    }

    @Nested
    class Phase2 {

        private Group legacyGroup(FhirAttribute attribute, String value) {
            Group group = new Group();
            group.addIdentifier().setSystem(attribute.getLegacySystem()).setValue(value);
            return group;
        }

        private Type convert(FhirAttribute attribute, String value) {
            Group group = legacyGroup(attribute, value);
            FhirAttributes.setPhase2Enabled(true);
            FhirAttributes.migrate(group, attribute);
            Assertions.assertTrue(group.getIdentifier().isEmpty());
            Assertions.assertEquals(attribute.getExtensionUrl(), group.getExtension().getFirst().getUrl());
            return group.getExtension().getFirst().getValue();
        }

        @Test
        void phaseFlagsAreIndependent() {
            FhirAttributes.setPhase1Enabled(true);
            Assertions.assertFalse(FhirAttributes.isWriteEnabled(FhirAttribute.MONTHLY_INCOME));
            FhirAttributes.setPhase1Enabled(false);
            FhirAttributes.setPhase2Enabled(true);
            Assertions.assertTrue(FhirAttributes.isWriteEnabled(FhirAttribute.MONTHLY_INCOME));
            Assertions.assertFalse(FhirAttributes.isWriteEnabled(VILLAGE));
        }

        @Test
        void timestampsStayStrings() {
            Assertions.assertEquals("1796888898016",
                    Assertions.assertInstanceOf(StringType.class,
                            convert(FhirAttribute.CREATED_AT, "1796888898016")).getValue());
            Assertions.assertInstanceOf(StringType.class, convert(FhirAttribute.MODIFIED_TIME, "1796888898016"));
        }

        @Test
        void decimalKeepsItsScale() {
            DecimalType income = Assertions.assertInstanceOf(DecimalType.class,
                    convert(FhirAttribute.MONTHLY_INCOME, "8000.0"));
            Assertions.assertEquals("8000.0", income.getValueAsString());
        }

        @Test
        void booleanBecomesValueBoolean() {
            Assertions.assertTrue(Assertions.assertInstanceOf(BooleanType.class,
                    convert(FhirAttribute.IS_HOUSEHOLD_HEAD, "true")).booleanValue());
            Assertions.assertFalse(Assertions.assertInstanceOf(BooleanType.class,
                    convert(FhirAttribute.IS_HOUSEHOLD_HEAD, "FALSE")).booleanValue());
        }

        @Test
        void unparsableValuesAreKeptAsStrings() {
            Assertions.assertInstanceOf(StringType.class, convert(FhirAttribute.MONTHLY_INCOME, "about 5000"));
            Assertions.assertInstanceOf(StringType.class, convert(FhirAttribute.IS_HOUSEHOLD_HEAD, "yes"));
        }

        @Test
        void isPresent_coversBothShapes_andValueLessIdentifier() {
            Assertions.assertFalse(FhirAttributes.isPresent(new Group(), FhirAttribute.HOUSEHOLD_TYPE));
            Assertions.assertTrue(FhirAttributes.isPresent(
                    legacyGroup(FhirAttribute.HOUSEHOLD_TYPE, null), FhirAttribute.HOUSEHOLD_TYPE));
            Group converted = new Group();
            converted.addExtension(
                    new Extension(FhirAttribute.HOUSEHOLD_TYPE.getExtensionUrl(), new StringType("BRACVO")));
            Assertions.assertTrue(FhirAttributes.isPresent(converted, FhirAttribute.HOUSEHOLD_TYPE));
        }
    }
}
