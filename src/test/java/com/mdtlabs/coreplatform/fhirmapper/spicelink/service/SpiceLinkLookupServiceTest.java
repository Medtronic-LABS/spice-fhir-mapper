package com.mdtlabs.coreplatform.fhirmapper.spicelink.service;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.spicelink.service.impl.SpiceLinkLookupServiceImpl;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.mock;

class SpiceLinkLookupServiceTest {

    @Test
    void theImplementationIsTheService() {
        assertInstanceOf(SpiceLinkLookupService.class, new SpiceLinkLookupServiceImpl(mock(RestApiUtil.class), 0));
    }
}
