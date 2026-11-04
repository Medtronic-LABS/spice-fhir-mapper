package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class DiagnosisDashboardCountTest {

    @Test
    void exclusiveCountsRoundTrip() {
        DiagnosisDashboardCount counts = new DiagnosisDashboardCount();
        counts.setHypertensionOnly(3);
        counts.setDiabetesOnly(2);
        counts.setHypertensionAndDiabetes(2);

        Assertions.assertEquals(3, counts.getHypertensionOnly());
        Assertions.assertEquals(2, counts.getDiabetesOnly());
        Assertions.assertEquals(2, counts.getHypertensionAndDiabetes());
    }
}
