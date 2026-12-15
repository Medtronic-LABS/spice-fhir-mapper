package com.mdtlabs.coreplatform.fhirmapper.simpleappsync.service;

import ca.uhn.fhir.context.FhirContext;
import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.simpleappsync.service.impl.SimpleAppSyncPolicy;
import com.mdtlabs.coreplatform.fhirmapper.simpleappsync.service.impl.SimpleAppSyncServiceImpl;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.mock;

class SimpleAppSyncServiceTest {

    @Test
    void theImplementationIsTheService() {
        assertInstanceOf(SimpleAppSyncService.class, new SimpleAppSyncServiceImpl(mock(RestApiUtil.class), FhirContext.forR4(),
                mock(SimpleAppSyncPolicy.class)));
    }
}
