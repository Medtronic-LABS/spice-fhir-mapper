package com.mdtlabs.coreplatform.fhirmapper.screening.controller;

import java.util.List;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.slf4j.LoggerFactory;

import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DashboardDetails;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DashboardDetailsRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PractitionerDashboardCountDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLog;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.screening.service.ScreeningService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScreeningControllerTest {

    @Mock
    ScreeningService screeningService;

    @InjectMocks
    ScreeningController screeningController;

    /**
     * Creates new Screening  Unit Test case
     */
    @Test
    void processScreeningLogTest() throws Exception {
        ScreeningLogRequestDTO screeningLogRequestDTO = TestDataProvider.getScreeningRequest();
        BioDataDTO response = new BioDataDTO();
        when(screeningService.processScreeningLog(screeningLogRequestDTO)).thenReturn(response);
        BioDataDTO responseValue = screeningController.processScreeningLog(screeningLogRequestDTO);
        Assertions.assertNotNull(responseValue);
    }

    @Test
    void processScreeningLog_logsReferencesNotPersonalData() throws Exception {
        ScreeningLogRequestDTO screeningLogRequestDTO = TestDataProvider.getScreeningRequest();
        BioDataDTO response = new BioDataDTO();
        response.setFirstName("Rahima");
        response.setLastName("Begum");
        response.setPhoneNumber("01712345678");
        response.setNationalId("1990123456789");
        response.setIdentityValue("1990123456789");
        response.setLandmark("Near Narayanganj market");
        response.setMemberReference("883640");
        response.setPatientReference("883641");
        when(screeningService.processScreeningLog(screeningLogRequestDTO)).thenReturn(response);

        List<ILoggingEvent> logs = processScreeningLogCapturingInfoLogs(screeningLogRequestDTO);

        Assertions.assertTrue(logs.stream().anyMatch(event -> event.getFormattedMessage()
                .contains("memberReference=883640 patientReference=883641")));
        for (ILoggingEvent event : logs) {
            for (String personalData : List.of("Rahima", "Begum", "01712345678", "1990123456789", "Narayanganj")) {
                Assertions.assertFalse(event.getFormattedMessage().contains(personalData));
            }
        }
    }

    @Test
    void processScreeningLog_nullReferences_logsNullWithoutFailing() throws Exception {
        ScreeningLogRequestDTO screeningLogRequestDTO = TestDataProvider.getScreeningRequest();
        when(screeningService.processScreeningLog(screeningLogRequestDTO)).thenReturn(new BioDataDTO());

        List<ILoggingEvent> logs = processScreeningLogCapturingInfoLogs(screeningLogRequestDTO);

        Assertions.assertTrue(logs.stream().anyMatch(event -> event.getFormattedMessage()
                .contains("memberReference=null patientReference=null")));
    }

    /**
     * Calls processScreeningLog with the shared common-service "Logger" at INFO and returns what it logged.
     */
    private List<ILoggingEvent> processScreeningLogCapturingInfoLogs(ScreeningLogRequestDTO request)
            throws Exception {
        Logger logger = (Logger) LoggerFactory.getLogger(Constants.LOGGER);
        Level previousLevel = logger.getLevel();
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        logger.setLevel(Level.INFO);
        try {
            Assertions.assertNotNull(screeningController.processScreeningLog(request));
        } finally {
            logger.detachAppender(appender);
            logger.setLevel(previousLevel);
        }
        return appender.list;
    }


    /**
     * Get screening log Unit Test case
     */
    @Test
    void getScreeningLog() throws Exception {
        ScreeningLogRequestDTO screeningLogRequestDTO = TestDataProvider.getScreeningRequest();
        when(screeningService.getScreeningLog(screeningLogRequestDTO)).thenReturn(new ScreeningLog());
        ScreeningLog responseValue = screeningController.getScreeningLog(screeningLogRequestDTO);
        Assertions.assertNotNull(responseValue);
    }

    @Test
    void getPatientCountDetails() {
        //given
        DashboardDetailsRequestDTO dashboardDetailsRequestDTO = new DashboardDetailsRequestDTO();

        //when
        when(screeningService.getPatientCountOfUsers(dashboardDetailsRequestDTO)).thenReturn(new DashboardDetails());

        //then
        DashboardDetails response = screeningController.getPatientCountDetails(dashboardDetailsRequestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getPatientCountDetailsReturnsTheEncounterAndDiagnosisCounts() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        DashboardDetails details = new DashboardDetails();
        details.setRegistered(12);
        details.setMedicalReview(4);
        details.setHypertensionOnly(3);
        details.setDiabetesOnly(2);
        details.setHypertensionAndDiabetes(2);
        when(screeningService.getPatientCountOfUsers(request)).thenReturn(details);

        DashboardDetails response = screeningController.getPatientCountDetails(request);

        Assertions.assertEquals(12, response.getRegistered());
        Assertions.assertEquals(4, response.getMedicalReview());
        Assertions.assertEquals(3, response.getHypertensionOnly());
        Assertions.assertEquals(2, response.getDiabetesOnly());
        Assertions.assertEquals(2, response.getHypertensionAndDiabetes());
    }

    @Test
    void getPoDashboardCount() {
        //given
        DashboardDetailsRequestDTO dashboardDetailsRequestDTO = new DashboardDetailsRequestDTO();
        dashboardDetailsRequestDTO.setPoId("po1");

        //when
        when(screeningService.getPoDashboardCount(dashboardDetailsRequestDTO)).thenReturn(new PractitionerDashboardCountDTO());

        //then
        PractitionerDashboardCountDTO response = screeningController.getPoDashboardCount(dashboardDetailsRequestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getFoDashboardCount() {
        //given
        DashboardDetailsRequestDTO dashboardDetailsRequestDTO = new DashboardDetailsRequestDTO();
        dashboardDetailsRequestDTO.setFoId("fo1");

        //when
        when(screeningService.getFoDashboardCount(dashboardDetailsRequestDTO)).thenReturn(new PractitionerDashboardCountDTO());

        //then
        PractitionerDashboardCountDTO response = screeningController.getFoDashboardCount(dashboardDetailsRequestDTO);
        Assertions.assertNotNull(response);
    }
}
