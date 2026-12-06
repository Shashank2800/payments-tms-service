package com.ina.gtms.controller;

import com.ina.gtms.model.reports.*;
import com.ina.gtms.service.ReportMngService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

import static com.ina.gtms.constants.GTMSCommonTestUtils.prepareGetReportBySerialNumberRequest;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
class ReportMngControllerTest {

    @Mock
    private ReportMngService reportMngService;

    @InjectMocks
    private ReportMngController reportMngController;

    @Test
    void getDeviceConnectionReport() {
        GetDeviceConnectionReportRequest getDeviceConnectionReport = new GetDeviceConnectionReportRequest();
        new GetDeviceConnectionReportRequest();
        when(reportMngService.getDeviceConnectionReport(getDeviceConnectionReport))
                .thenReturn(new ReportResponse());
        ReportResponse connectionReport = reportMngController.getDeviceConnectionReport(getDeviceConnectionReport);
        assertNotNull(connectionReport);
    }

    @Test
    void getReportHeartBeatHistoryList() {
        GetDeviceHeartBeatHistoryReportRequest reportRequest = new GetDeviceHeartBeatHistoryReportRequest();
        when(reportMngService.getReportHeartBeatHistoryList(reportRequest))
                .thenReturn(new ReportResponse());
        ReportResponse reportHeartBeatHistoryList = reportMngController.getReportHeartBeatHistoryList(reportRequest);
        assertNotNull(reportHeartBeatHistoryList);
    }

    @Test
    void testGetHeartBeatHistoryReportBasedOnSerialNumber() {
        GetReportBySerialNumberRequest reportRequest = prepareGetReportBySerialNumberRequest();
        when(reportMngService.getHeartBeatHistoryReportBasedOnSerialNumber(reportRequest))
                .thenReturn(new ReportResponse());
        ReportResponse response = reportMngController.getHeartBeatHistoryReportBasedOnSerialNumber(reportRequest);
        assertNotNull(response);
    }

    @Test
    void getDeviceSearchReport() {
        GetDeviceSearchReportRequest reportRequest = new GetDeviceSearchReportRequest();
        when(reportMngService.getDeviceSearchReport(reportRequest))
                .thenReturn(new ReportResponse());
        ReportResponse deviceSearchReport = reportMngController.getDeviceSearchReport(reportRequest);
        assertNotNull(deviceSearchReport);
    }

    @Test
    void getDeviceOverview() {
        GetDeviceOverviewRequest reportRequest = new GetDeviceOverviewRequest();
        when(reportMngService.getDeviceOverview(reportRequest))
                .thenReturn(new ReportResponse());
        ReportResponse deviceOverview = reportMngController.getDeviceOverview(reportRequest);
        assertNotNull(deviceOverview);
    }

    @Test
    void getDeviceOverviewBySerialNumber() {
        GetDeviceOverviewBySerialNumberRequest reportRequest = new GetDeviceOverviewBySerialNumberRequest();
        when(reportMngService.getDeviceOverviewBySerialNumber(reportRequest))
                .thenReturn(new ReportResponse());
        ReportResponse deviceOverviewBySerialNumber = reportMngController.getDeviceOverviewBySerialNumber(reportRequest);
        assertNotNull(deviceOverviewBySerialNumber);
    }

    @Test
    void getDeviceParametersReport() {
        GetDeviceParameterReportRequest reportRequest = new GetDeviceParameterReportRequest();
        when(reportMngService.getDeviceParametersReport(reportRequest))
                .thenReturn(new ReportResponse());
        ReportResponse deviceParametersReport = reportMngController.getDeviceParametersReport(reportRequest);
        assertNotNull(deviceParametersReport);
    }

    @Test
    void getScheduleParametersReportBySerialNumber() {
        GetReportBySerialNumberRequest reportRequest = prepareGetReportBySerialNumberRequest();
        when(reportMngService.getScheduleParametersReportBySerialNumber(reportRequest))
                .thenReturn(new ReportResponse());
        ReportResponse scheduleParametersReportBySerialNumber = reportMngController.getScheduleParametersReportBySerialNumber(reportRequest);
        assertNotNull(scheduleParametersReportBySerialNumber);
    }

    @Test
    void getSwapReport() {
        GetSwapReportRequest reportRequest = new GetSwapReportRequest();
        when(reportMngService.getSwapReport(reportRequest))
                .thenReturn(new ReportResponse());
        ReportResponse swapReport = reportMngController.getSwapReport(reportRequest);
        assertNotNull(swapReport);
    }

    @Test
    void getAllModelsCountAndNames() {
        GetAllModelsAssociatedToDeviceCountAndNameRequest reportRequest = new GetAllModelsAssociatedToDeviceCountAndNameRequest();
        when(reportMngService.getAllModelsAssociatedToDeviceCountAndNames(reportRequest))
                .thenReturn(new ReportResponse());
        ReportResponse allModelsCountAndNames = reportMngController.getAllModelsAssociatedToDeviceCountAndNames(reportRequest);
        assertNotNull(allModelsCountAndNames);
    }

    @Test
    void getNewlyActivatedDeviceReport() {
        GetNewlyActivatedDeviceReportRequest reportRequest = new GetNewlyActivatedDeviceReportRequest();
        when(reportMngService.getNewlyActivatedDeviceReport(reportRequest))
                .thenReturn(new ReportResponse());
        ReportResponse newlyActivatedDeviceReport = reportMngController.getNewlyActivatedDeviceReport(reportRequest);
        assertNotNull(newlyActivatedDeviceReport);
    }

    @Test
    void getDeviceOnlineReport() {
        GetDeviceOnlineReportRequest reportRequest = new GetDeviceOnlineReportRequest();
        when(reportMngService.getDeviceOnlineReport(reportRequest))
                .thenReturn(new ReportResponse());
        ReportResponse deviceOnlineReport = reportMngController.getDeviceOnlineReport(reportRequest);
        assertNotNull(deviceOnlineReport);
    }

    @Test
    void getSignalStrengthGraph() {
        GetSignalStrengthGraphRequest reportRequest = new GetSignalStrengthGraphRequest();
        when(reportMngService.getSignalStrengthGraph(reportRequest))
                .thenReturn(new ReportResponse());
        ReportResponse signalStrengthGraph = reportMngController.getSignalStrengthGraph(reportRequest);
        assertNotNull(signalStrengthGraph);
    }

    @Test
    void getNetworkTrafficGraph() {
        GetNetworkTraficGraphRequest reportRequest = new GetNetworkTraficGraphRequest();
        when(reportMngService.getNetworkTrafficGraph(reportRequest))
                .thenReturn(new ReportResponse());
        ReportResponse networkTrafficGraph = reportMngController.getNetworkTrafficGraph(reportRequest);
        assertNotNull(networkTrafficGraph);
    }

    @Test
    void getActivityGraph() {
        GetActivityGraphRequest reportRequest = new GetActivityGraphRequest();
        when(reportMngService.getActivityGraph(reportRequest))
                .thenReturn(new ReportResponse());
        ReportResponse activityGraph = reportMngController.getActivityGraph(reportRequest);
        assertNotNull(activityGraph);
    }

    @Test
    void getAllAuditReport() {
        GetDeviceAuditRequest reportRequest = new GetDeviceAuditRequest();
        when(reportMngService.getAllDeviceAuditReport(reportRequest))
                .thenReturn(new ReportResponse());
        ReportResponse allAuditReport = reportMngController.getAllDeviceAuditReport(reportRequest);
        assertNotNull(allAuditReport);
    }

    @Test
    void getDeviceAssociateAuditReport() {
        GetDeviceAssociatedAuditReportRequest reportRequest = new GetDeviceAssociatedAuditReportRequest();
        when(reportMngService.getDeviceAssociateAuditReport(reportRequest))
                .thenReturn(new ReportResponse());
        ReportResponse deviceAssociateAuditReport = reportMngController.getDeviceAssociateAuditReport(reportRequest);
        assertNotNull(deviceAssociateAuditReport);
    }
}