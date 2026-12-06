package com.ina.gtms.controller;

import com.ina.gtms.model.reports.*;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.service.ReportMngService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ina.gtms.constants.ApiConstants.API_ROOT_TMS_REPORTS;
import static com.ina.gtms.constants.ApiConstants.DEVICE_CONNECTION_REPORT;
import static com.ina.gtms.constants.ApiConstants.DEVICE_HEART_BEAT_REPORT;
import static com.ina.gtms.constants.ApiConstants.DEVICE_SEARCH_REPORT;
import static com.ina.gtms.constants.ApiConstants.DEVICE_OVERVIEW_REPORT;
import static com.ina.gtms.constants.ApiConstants.DEVICE_OVERVIEW_REPORT_BY_SERIAL_NUMBER;
import static com.ina.gtms.constants.ApiConstants.DEVICE_PARAMETER_STATUS_REPORT;
import static com.ina.gtms.constants.ApiConstants.DEVICE_PARAMETER_STATUS_REPORT_BY_SERIAL_NUMBER;
import static com.ina.gtms.constants.ApiConstants.DEVICE_SWAP_REPORT;
import static com.ina.gtms.constants.ApiConstants.MODEL_NAMES_AND_COUNTS_REPORT;
import static com.ina.gtms.constants.ApiConstants.NEWLY_ACTIVATED_DEVICE_REPORTS;
import static com.ina.gtms.constants.ApiConstants.DEVICE_ONLINE_REPORT;
import static com.ina.gtms.constants.ApiConstants.DEVICE_SIGNAL_STRENGTH_REPORT;
import static com.ina.gtms.constants.ApiConstants.DEVICE_TRAFFIC_GRAPH_REPORT;
import static com.ina.gtms.constants.ApiConstants.DEVICE_ACTIVITY_GRAPH_REPORT;
import static com.ina.gtms.constants.ApiConstants.GET_ALL_DEVICE_AUDIT_REPORT;
import static com.ina.gtms.constants.ApiConstants.GET_DEVICE_ASSOCIATED_AUDIT_REPORT;
import static com.ina.gtms.constants.ApiConstants.DEVICE_HEART_BEAT_REPORT_BY_SERIAL_NUMBER;

@RestController
@RequestMapping(value = {API_ROOT_TMS_REPORTS+"/"})
public class ReportMngController {

    private final ReportMngService reportMngService;

    @Autowired
    public ReportMngController(ReportMngService reportMngService) {
        this.reportMngService = reportMngService;
    }

    @PostMapping(DEVICE_CONNECTION_REPORT)
    @Permission("DEVICE_CONNECTION_REPORT:READ")
    public ReportResponse getDeviceConnectionReport(@RequestBody @Valid GetDeviceConnectionReportRequest request) {
        return reportMngService.getDeviceConnectionReport(request);
    }

    @PostMapping(DEVICE_HEART_BEAT_REPORT)
    @Permission("DEVICE_HEART_BEAT_HISTORY:READ")
    public ReportResponse getReportHeartBeatHistoryList(@RequestBody @Valid GetDeviceHeartBeatHistoryReportRequest request) {
        return reportMngService.getReportHeartBeatHistoryList(request);
    }

    @PostMapping(DEVICE_HEART_BEAT_REPORT_BY_SERIAL_NUMBER)
    @Permission("DEVICE_HEART_BEAT_HISTORY:READ")
    public ReportResponse getHeartBeatHistoryReportBasedOnSerialNumber(@RequestBody @Valid GetReportBySerialNumberRequest request) {
        return reportMngService.getHeartBeatHistoryReportBasedOnSerialNumber(request);
    }

    @PostMapping(DEVICE_SEARCH_REPORT)
    @Permission("DEVICE_SEARCH_REPORT:READ")
    public ReportResponse getDeviceSearchReport(@RequestBody @Valid GetDeviceSearchReportRequest request) {
        return reportMngService.getDeviceSearchReport(request);
    }

    @PostMapping(DEVICE_OVERVIEW_REPORT)
    @Permission("DEVICE_SEARCH_REPORT:READ")
    public ReportResponse getDeviceOverview(@RequestBody GetDeviceOverviewRequest request) {
        return reportMngService.getDeviceOverview(request);
    }

    @PostMapping(DEVICE_OVERVIEW_REPORT_BY_SERIAL_NUMBER)
    @Permission("DEVICE_SEARCH_REPORT:READ")
    public ReportResponse getDeviceOverviewBySerialNumber(@RequestBody @Valid GetDeviceOverviewBySerialNumberRequest request) {
        return reportMngService.getDeviceOverviewBySerialNumber(request);
    }

    @PostMapping(DEVICE_PARAMETER_STATUS_REPORT)
    @Permission("PARAMETERS_STATUS:READ")
    public ReportResponse getDeviceParametersReport(@RequestBody @Valid GetDeviceParameterReportRequest request) {
        return reportMngService.getDeviceParametersReport(request);
    }

    @PostMapping(DEVICE_PARAMETER_STATUS_REPORT_BY_SERIAL_NUMBER)
    @Permission("PARAMETERS_STATUS:READ")
    public ReportResponse getScheduleParametersReportBySerialNumber(@RequestBody @Valid GetReportBySerialNumberRequest request) {
        return reportMngService.getScheduleParametersReportBySerialNumber(request);
    }

    @PostMapping(DEVICE_SWAP_REPORT)
    @Permission("SWAP_DEVICE_STATUS:READ")
    public ReportResponse getSwapReport(@RequestBody @Valid GetSwapReportRequest request) {
        return reportMngService.getSwapReport(request);
    }

    @PostMapping(MODEL_NAMES_AND_COUNTS_REPORT)
    @Permission("DEVICE_SEARCH_REPORT:READ")
    public ReportResponse getAllModelsAssociatedToDeviceCountAndNames(@RequestBody @Valid GetAllModelsAssociatedToDeviceCountAndNameRequest request) {
        return reportMngService.getAllModelsAssociatedToDeviceCountAndNames(request);
    }

    @PostMapping(NEWLY_ACTIVATED_DEVICE_REPORTS)
    @Permission("DEVICE_CONNECTION_REPORT:READ")
    public ReportResponse getNewlyActivatedDeviceReport(@RequestBody GetNewlyActivatedDeviceReportRequest request) {
        return reportMngService.getNewlyActivatedDeviceReport(request);
    }

    @PostMapping(DEVICE_ONLINE_REPORT)
    @Permission("DEVICE_CONNECTION_REPORT:READ")
    public ReportResponse getDeviceOnlineReport(@RequestBody GetDeviceOnlineReportRequest request) {
        return reportMngService.getDeviceOnlineReport(request);
    }

    @PostMapping(DEVICE_SIGNAL_STRENGTH_REPORT)
    @Permission("DEVICE_CONNECTION_REPORT:READ")
    public ReportResponse getSignalStrengthGraph(@RequestBody @Valid GetSignalStrengthGraphRequest request) {
        return reportMngService.getSignalStrengthGraph(request);
    }

    @PostMapping(DEVICE_TRAFFIC_GRAPH_REPORT)
    @Permission("DEVICE_CONNECTION_REPORT:READ")
    public ReportResponse getNetworkTrafficGraph(@RequestBody @Valid GetNetworkTraficGraphRequest request) {
        return reportMngService.getNetworkTrafficGraph(request);
    }

    @PostMapping(DEVICE_ACTIVITY_GRAPH_REPORT)
    @Permission("DEVICE_CONNECTION_REPORT:READ")
    public ReportResponse getActivityGraph(@RequestBody @Valid GetActivityGraphRequest request) {
        return reportMngService.getActivityGraph(request);
    }

    @PostMapping(GET_ALL_DEVICE_AUDIT_REPORT)
    @Permission("SYSTEM_AUDIT_REPORT:READ")
    public ReportResponse getAllDeviceAuditReport(@RequestBody @Valid GetDeviceAuditRequest request) {
        return reportMngService.getAllDeviceAuditReport(request);
    }

    @PostMapping(GET_DEVICE_ASSOCIATED_AUDIT_REPORT)
    @Permission("SYSTEM_AUDIT_REPORT:READ")
    public ReportResponse getDeviceAssociateAuditReport(@RequestBody @Valid GetDeviceAssociatedAuditReportRequest request) {
        return reportMngService.getDeviceAssociateAuditReport(request);
    }

}
