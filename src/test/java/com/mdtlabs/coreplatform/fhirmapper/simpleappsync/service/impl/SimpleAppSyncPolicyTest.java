package com.mdtlabs.coreplatform.fhirmapper.simpleappsync.service.impl;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The types the synchronisation reads and the only Subscription it writes. */
class SimpleAppSyncPolicyTest {

    private static final String HOOKS = "http://simpleappservice:8095/fhir-hooks";
    /** No payload: fhir-server sends an empty notification. */
    private static final String PAYLOAD = null;
    private static final List<String> TOKEN = List.of("X-SimpleApp-Hook-Token: s3cret");

    private final SimpleAppSyncPolicy policy = new SimpleAppSyncPolicy(" Patient, Encounter ,Medication,Condition",
            "Patient,Condition", HOOKS);

    private int refusal(int partition, String id, String criteria, String endpoint, String payload, List<String> headers) {
        return assertThrows(BadRequestException.class,
                () -> policy.requireOwnSubscription(partition, id, criteria, endpoint, payload, headers)).getCode();
    }

    @Test
    void onlyTheConfiguredTypesAreRead() {
        assertEquals("Encounter", policy.requireReadableType("Encounter"));
        assertEquals("Medication", policy.requireReadableType("Medication"));
        for (String type : Arrays.asList("Organization", "Practitioner", "QuestionnaireResponse", "Subscription", "patient", null)) {
            assertEquals(Constants.SIMPLEAPP_SYNC_TYPE_NOT_ALLOWED,
                    assertThrows(BadRequestException.class, () -> policy.requireReadableType(type)).getCode());
        }
    }

    @Test
    void simpleAppsOwnHook_isAllowed_withOrWithoutTheTokenHeader_andWithoutAPayload() {
        assertDoesNotThrow(() -> policy.requireOwnSubscription(49, "simpleapp-49-condition", "Condition?", HOOKS + "/49/Condition", PAYLOAD, TOKEN));
        assertDoesNotThrow(() -> policy.requireOwnSubscription(0, "simpleapp-0-patient", "Patient?", HOOKS + "/0/Patient", PAYLOAD, null));
        assertDoesNotThrow(() -> policy.requireOwnSubscription(0, "simpleapp-0-patient", "Patient?", HOOKS + "/0/Patient", PAYLOAD,
                List.of("x-simpleapp-hook-token:abc", " ")));
        assertDoesNotThrow(() -> policy.requireOwnSubscription(0, "simpleapp-0-patient", "Patient?", HOOKS + "/0/Patient", " ", TOKEN));
    }

    private static final int NOT_ALLOWED = Constants.SIMPLEAPP_SYNC_SUBSCRIPTION_NOT_ALLOWED;

    @Test
    void anEndpointOtherThanTheHookOfThePartitionAndType_isRefused() {
        assertEquals(NOT_ALLOWED, refusal(49, "simpleapp-49-condition", "Condition?", "https://attacker.example/49", PAYLOAD, TOKEN));
        assertEquals(NOT_ALLOWED, refusal(49, "simpleapp-49-condition", "Condition?", HOOKS + "/49/../x", PAYLOAD, TOKEN));
        assertEquals(NOT_ALLOWED, refusal(49, "simpleapp-49-condition", "Condition?", HOOKS + "/50/Condition", PAYLOAD, TOKEN));
        assertEquals(NOT_ALLOWED, refusal(49, "simpleapp-49-condition", "Condition?", HOOKS + "/49/Patient", PAYLOAD, TOKEN));
        assertEquals(NOT_ALLOWED, refusal(49, "simpleapp-49-condition", "Condition?", HOOKS + "/49", PAYLOAD, TOKEN));
    }

    @Test
    void anotherType_aFilteredCriteria_orAnotherId_isRefused() {
        assertEquals(NOT_ALLOWED, refusal(49, "simpleapp-49-observation", "Observation?", HOOKS + "/49/Observation", PAYLOAD, TOKEN));
        assertEquals(NOT_ALLOWED, refusal(49, "simpleapp-49-condition", "Condition?subject=Patient/1", HOOKS + "/49/Condition", PAYLOAD, TOKEN));
        assertEquals(NOT_ALLOWED, refusal(49, "simpleapp-49-condition", "Condition", HOOKS + "/49/Condition", PAYLOAD, TOKEN));
        assertEquals(NOT_ALLOWED, refusal(49, "simpleapp-49-condition", null, HOOKS + "/49/Condition", PAYLOAD, TOKEN));
        assertEquals(NOT_ALLOWED, refusal(49, "my-subscription", "Condition?", HOOKS + "/49/Condition", PAYLOAD, TOKEN));
    }

    @Test
    void anyPayload_isRefused_soNoResourceTravelsOnTheHook() {
        assertEquals(NOT_ALLOWED, refusal(49, "simpleapp-49-condition", "Condition?", HOOKS + "/49/Condition", "application/fhir+json", TOKEN));
        assertEquals(NOT_ALLOWED, refusal(49, "simpleapp-49-condition", "Condition?", HOOKS + "/49/Condition", "application/fhir+xml", TOKEN));
    }

    @Test
    void anyHeaderButOneNonBlankHookToken_isRefused() {
        assertEquals(NOT_ALLOWED, refusal(49, "simpleapp-49-condition", "Condition?", HOOKS + "/49/Condition", PAYLOAD,
                List.of("Authorization: Bearer x")));
        assertEquals(NOT_ALLOWED, refusal(49, "simpleapp-49-condition", "Condition?", HOOKS + "/49/Condition", PAYLOAD,
                List.of("X-SimpleApp-Hook-Token: a", "X-SimpleApp-Hook-Token: b")));
        assertEquals(NOT_ALLOWED, refusal(49, "simpleapp-49-condition", "Condition?", HOOKS + "/49/Condition", PAYLOAD,
                List.of("X-SimpleApp-Hook-Token:  ")));
    }

    @Test
    void withoutAHookUrl_everySubscriptionIsRefused() {
        SimpleAppSyncPolicy unconfigured = new SimpleAppSyncPolicy("Patient", "Patient", "  ");

        assertThrows(BadRequestException.class,
                () -> unconfigured.requireOwnSubscription(0, "simpleapp-0-patient", "Patient?", "/0/Patient", PAYLOAD, TOKEN));
    }

    @Test
    void aConfiguredNameThatIsNotAFhirType_isAStartupError() {
        assertThrows(IllegalStateException.class, () -> SimpleAppSyncPolicy.parseTypes("Patient,Condition?x=1"));
        assertEquals(2, SimpleAppSyncPolicy.parseTypes("Patient,,Patient, Condition").size());
        assertEquals(0, SimpleAppSyncPolicy.parseTypes(null).size());
    }
}
