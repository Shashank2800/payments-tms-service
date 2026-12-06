package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiInContext;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.entity.*;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.ScheduleStatus;
import com.ina.gtms.enums.StatusType;
import com.ina.gtms.model.reports.*;
import com.ina.gtms.repository.*;
import com.ina.gtms.utils.CommonOverview;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.powermock.api.mockito.PowerMockito;
import org.powermock.core.classloader.annotations.PrepareForTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.DEVICE_BLOCKED;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_DEVICE;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.util.AssertionErrors.assertEquals;

@PrepareForTest(ReportMngService.class)
@ExtendWith(SpringExtension.class)
class ReportMngServiceTest {

    @Mock
    private DeviceDetailsRepository deviceDetailsRepository;

    @Mock
    private StoreDetailsRepository storeDetailsRepository;

    @Mock
    private MerchantDetailsRepository merchantDetailsRepository;

    @Mock
    private ModelDetailsRepository modelDetailsRepository;

    @Mock
    private HeartBeatDetailsRepository heartBeatDetailsRepository;

    @Mock
    private ScheduledParameterDetailsRepository scheduledParameterDetailsRepository;

    @Mock
    private AuditDetailsRepository auditDetailsRepository;

    @Mock
    private InaPayMessages messages;

    @InjectMocks
    private ReportMngService reportMngService;

    @BeforeEach
    void setUp(){
        prepareMockJwt();
    }

    @Test
    void getReportHeartBeatHistoryList() {
        GetDeviceHeartBeatHistoryReportRequest reportRequest = new GetDeviceHeartBeatHistoryReportRequest();
        reportRequest.setApiInContext(getApiInContext());
        when(deviceDetailsRepository.findAll())
                .thenReturn(List.of(getDeviceDetails()));
        Page<HeartBeatDetails> heartBeatDetailsPage = mock(Page.class);
        when(heartBeatDetailsPage.getContent()).thenReturn(List.of(getHeartBeatDetails()));
        when(heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(anyString(), any(Pageable.class)))
                .thenReturn(heartBeatDetailsPage);
        ReportResponse reportHeartBeatHistoryList = reportMngService.getReportHeartBeatHistoryList(reportRequest);
        assertNotNull(reportHeartBeatHistoryList);
    }

    @Test
    void getReportHeartBeatHistoryWhenDeviceListEmpty() {
        GetDeviceHeartBeatHistoryReportRequest reportRequest = new GetDeviceHeartBeatHistoryReportRequest();
        reportRequest.setApiInContext(getApiInContext());
        when(deviceDetailsRepository.findAll())
                .thenReturn(Collections.emptyList());

        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getDeviceDetails()));

        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of((MerchantDetails
                        .builder()
                        .id(UUID.randomUUID())
                        .name("Merchant")
                        .build()
                )));

        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of((StoreDetails
                        .builder()
                        .id(UUID.randomUUID())
                        .name("store name")
                        .build()
                )));
        ModelDetails modelDetails = new ModelDetails();
        modelDetails.setId(UUID.randomUUID());
        modelDetails.setName("model name");

        when(modelDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of((modelDetails)));
        ReportResponse reportHeartBeatHistoryList = reportMngService.getReportHeartBeatHistoryList(reportRequest);
        assertNotNull(reportHeartBeatHistoryList);
    }

    @Test
    void testGetHeartBeatHistoryReportBasedOnSerialNumber(){
        GetReportBySerialNumberRequest getReportBySerialNumberRequest = prepareGetReportBySerialNumberRequest();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(),anyBoolean())).thenReturn(getDeviceDetails());
        Page<HeartBeatDetails> heartBeatDetailsPage = mock(Page.class);
        when(heartBeatDetailsPage.getContent()).thenReturn(List.of(getHeartBeatDetails()));
        when(heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(anyString(), any(Pageable.class)))
                .thenReturn(heartBeatDetailsPage);
        ReportResponse heartBeatReportResponse = reportMngService.getHeartBeatHistoryReportBasedOnSerialNumber(getReportBySerialNumberRequest);
        assertNotNull(heartBeatReportResponse);
    }

    @Test
    void testGetHeartBeatHistoryReportBasedOnSerialNumberThrowsInvalidDevice() {
        GetReportBySerialNumberRequest getReportBySerialNumberRequest = prepareGetReportBySerialNumberRequest();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean())).thenReturn(null);
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> reportMngService.getHeartBeatHistoryReportBasedOnSerialNumber(getReportBySerialNumberRequest)
        );
        assertEquals(INVALID_DEVICE, exception.getCode(),"TMS-5013");
    }

    @Test
    void testGetDeviceConnectionReport() {

        GetDeviceConnectionReportRequest request = new GetDeviceConnectionReportRequest();
        request.setApiInContext(getApiInContext());
        DeviceDetails device1 = getDeviceDetails();

        MerchantDetails merchantDetails = new MerchantDetails();
        merchantDetails.setName("Merchant A");

        StoreDetails storeDetails = new StoreDetails();
        storeDetails.setName("Store A");
        storeDetails.setHeartBeatTimeInterval(30);

        HeartBeatDetails heartBeatDetails = new HeartBeatDetails();
        heartBeatDetails.setSerialNumber("12345");
        heartBeatDetails.setCreatedTs(Timestamp.valueOf("2023-10-01 10:00:00"));

        Page heartBeatDetailsPage = mock(Page.class);
        when(heartBeatDetailsPage.getContent()).thenReturn(List.of(heartBeatDetails));
        when(heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(anyString(), any(Pageable.class)))
                .thenReturn(heartBeatDetailsPage);

        when(deviceDetailsRepository.findAll()).thenReturn(List.of(device1));
        when(merchantDetailsRepository.findByIdAndIsDeleted(device1.getMerchantId(), false))
                .thenReturn(Optional.of(merchantDetails));
        when(storeDetailsRepository.findByIdAndIsDeleted(device1.getStoreId(), false))
                .thenReturn(Optional.of(storeDetails));

        ReportResponse response = reportMngService.getDeviceConnectionReport(request);

        assertNotNull(response);
        assertNotNull(response.getOutputData());
        List<DeviceConnectionReportInfo> connectionReportInfos = (List<DeviceConnectionReportInfo>) response.getOutputData();
        assertNotNull(connectionReportInfos);
    }

    @Test
    void getDeviceSearchReportReturnsValidResponse() {
        GetDeviceSearchReportRequest reportRequest = new GetDeviceSearchReportRequest();
        reportRequest.setApiInContext(getApiInContext());
        when(deviceDetailsRepository.findAll())
                .thenReturn(List.of(getDeviceDetails()));

        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(MerchantDetails.builder().id(UUID.randomUUID()).name("Merchant").build()));

        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(StoreDetails.builder().id(UUID.randomUUID()).name("Store").heartBeatTimeInterval(30).build()));

        HeartBeatDetails heartBeatDetails = new HeartBeatDetails();
        heartBeatDetails.setSerialNumber("12345");
        heartBeatDetails.setCreatedTs(new Timestamp(System.currentTimeMillis()));
        heartBeatDetails.setCreatedTs(Timestamp.from(Instant.now()));
        Page<HeartBeatDetails> heartBeatDetailsPage = mock(Page.class);
        when(heartBeatDetailsPage.getContent()).thenReturn(List.of(heartBeatDetails));
        when(heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(anyString(), any(Pageable.class)))
                .thenReturn(heartBeatDetailsPage);
        ReportResponse response = reportMngService.getDeviceSearchReport(reportRequest);
        assertNotNull(response);
        assertNotNull(response.getOutputData());
    }

    @Test
    void testPrepareOverview() throws Exception {

        DeviceDetails deviceDetails = getDeviceDetails();

        HeartBeatDetails heartBeatDetails = getHeartBeatDetails();

        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(any(), any(), any()))
                .thenReturn(Optional.of(List.of(heartBeatDetails)));

        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(deviceDetails);

        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(StoreDetails.builder().heartBeatTimeInterval(30).build()));

        ReportMngService spyService = PowerMockito.spy(reportMngService);

        Method prepareOverviewMethod = ReportMngService.class.getDeclaredMethod("prepareOverview", DeviceDetails.class, Timestamp.class, Timestamp.class);
        prepareOverviewMethod.setAccessible(true);

        DeviceOverviewInfo result = (DeviceOverviewInfo) prepareOverviewMethod.invoke(spyService, deviceDetails, Timestamp.from(Instant.now().minusSeconds(3600)), Timestamp.from(Instant.now()));

        assertNotNull(result);
        assertNotNull(result.getSerialNumber());
    }

    @Test
    void testPrepareOverviewDeviceOffLine() throws Exception {

        DeviceDetails deviceDetails = getDeviceDetails();

        HeartBeatDetails heartBeatDetails = getHeartBeatDetails();
        heartBeatDetails.setCreatedTs(Timestamp.from(Instant.now().minusSeconds(2* 24 *3600)));

        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(any(), any(), any()))
                .thenReturn(Optional.of(List.of(heartBeatDetails)));

        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(deviceDetails);

        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(StoreDetails.builder().heartBeatTimeInterval(30).build()));

        ReportMngService spyService = PowerMockito.spy(reportMngService);

        Method prepareOverviewMethod = ReportMngService.class.getDeclaredMethod("prepareOverview", DeviceDetails.class, Timestamp.class, Timestamp.class);
        prepareOverviewMethod.setAccessible(true);

        DeviceOverviewInfo result = (DeviceOverviewInfo) prepareOverviewMethod.invoke(spyService, deviceDetails, Timestamp.from(Instant.now().minusSeconds(3600)), Timestamp.from(Instant.now()));

        assertNotNull(result);
        assertNotNull(result.getSerialNumber());
    }

    @Test
    void testGetDeviceOverviewBySerialNumber() {

        GetDeviceOverviewBySerialNumberRequest request = new GetDeviceOverviewBySerialNumberRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo
                .builder()
                .validFrom("2025-03-01-00-00")
                .validUpTo("2100-03-01-00-00")
                .serialNumber("12123123131")
                .build()
        );
        DeviceDetails deviceDetails = getDeviceDetails();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(deviceDetails);
        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(any(), any(), any()))
                .thenReturn(Optional.empty());
        ReportResponse response = reportMngService.getDeviceOverviewBySerialNumber(request);
        assertNotNull(response);
        assertNotNull(response.getOutputData());
    }

    @Test
    void testGetDeviceOverviewBySerialNumberBasedOnLastMonth() {
        ReflectionTestUtils.setField(reportMngService, "heartBeatInterval", 10);
        GetDeviceOverviewBySerialNumberRequest request = new GetDeviceOverviewBySerialNumberRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo
                .builder()
                .serialNumber("12123123131")
                        .sortBy("last_month")
                .build()
        );
        DeviceDetails deviceDetails = getDeviceDetails();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(deviceDetails);
        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(any(), any(), any()))
                .thenReturn(Optional.of(List.of(getHeartBeatDetails())));

        ReportResponse response = reportMngService.getDeviceOverviewBySerialNumber(request);
        assertNotNull(response);
        assertNotNull(response.getOutputData());
    }

    @Test
    void testGetDeviceOverviewBySerialNumberBasedOnLastYear() {
        ReflectionTestUtils.setField(reportMngService, "heartBeatInterval", 10);
        GetDeviceOverviewBySerialNumberRequest request = new GetDeviceOverviewBySerialNumberRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo
                .builder()
                .serialNumber("12123123131")
                .sortBy("last_year")
                .build()
        );
        DeviceDetails deviceDetails = getDeviceDetails();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(deviceDetails);
        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(any(), any(), any()))
                .thenReturn(Optional.of(List.of(getHeartBeatDetails())));
        ReportResponse response = reportMngService.getDeviceOverviewBySerialNumber(request);
        assertNotNull(response);
        assertNotNull(response.getOutputData());
    }

    @Test
    void testGetDeviceOverviewBySerialNumberWithInvalidDevice() {

        GetDeviceOverviewBySerialNumberRequest request = new GetDeviceOverviewBySerialNumberRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo
                .builder()
                .validFrom("2025-03-01-00-00")
                .validUpTo("2100-03-01-00-00")
                .serialNumber("12123123131")
                .build()
        );
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(null);
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> reportMngService.getDeviceOverviewBySerialNumber(request)
        );
        assertEquals(INVALID_DEVICE, exception.getCode(),"TMS-5013");
    }

    @Test
    void testGetSignalStrengthGraph() {
        GetSignalStrengthGraphRequest request = new GetSignalStrengthGraphRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo
                .builder()
                .validFrom("2025-03-01-00-00")
                .validUpTo("2100-03-01-00-00")
                .serialNumber("12123123131")
                .build()
        );
        HeartBeatDetails heartBeatDetails = getHeartBeatDetails();
        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(any(), any(), any()))
                .thenReturn(Optional.of(List.of(heartBeatDetails)));
        ReportResponse response = reportMngService.getSignalStrengthGraph(request);
        assertNotNull(response);
        assertNotNull(response.getOutputData());
        Map<String, Double> signalGraph = (Map<String, Double>) response.getOutputData();
        assertNotNull(signalGraph);
    }

    @Test
    void testGetSignalStrengthGraphBasedOnLastMonth() {
        GetSignalStrengthGraphRequest request = new GetSignalStrengthGraphRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo
                .builder()
                .serialNumber("12123123131")
                .sortBy("last_month")
                .build()
        );
        HeartBeatDetails heartBeatDetails = getHeartBeatDetails();
        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(any(), any(), any()))
                .thenReturn(Optional.of(List.of(heartBeatDetails)));
        ReportResponse response = reportMngService.getSignalStrengthGraph(request);
        assertNotNull(response);
        assertNotNull(response.getOutputData());
        Map<String, Double> signalGraph = (Map<String, Double>) response.getOutputData();
        assertNotNull(signalGraph);
    }

    @Test
    void testGetSignalStrengthGraphBasedOnLastYear() {
        GetSignalStrengthGraphRequest request = new GetSignalStrengthGraphRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo
                .builder()
                .serialNumber("12123123131")
                .sortBy("last_year")
                .build()
        );
        HeartBeatDetails heartBeatDetails = getHeartBeatDetails();
        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(any(), any(), any()))
                .thenReturn(Optional.of(List.of(heartBeatDetails)));
        ReportResponse response = reportMngService.getSignalStrengthGraph(request);
        assertNotNull(response);
        assertNotNull(response.getOutputData());
        Map<String, Double> signalGraph = (Map<String, Double>) response.getOutputData();
        assertNotNull(signalGraph);
    }

    @Test
    void testGetNetworkTrafficGraph() {
        GetNetworkTraficGraphRequest request = new GetNetworkTraficGraphRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo
                .builder()
                .validFrom("2025-03-01-00-00")
                .validUpTo("2100-03-01-00-00")
                .serialNumber("12123123131")
                .build()
        );
        HeartBeatDetails heartBeatDetails = getHeartBeatDetails();
        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(any(), any(), any()))
                .thenReturn(Optional.of(List.of(heartBeatDetails)));
        ReportResponse response = reportMngService.getNetworkTrafficGraph(request);
        assertNotNull(response);
        assertNotNull(response.getOutputData());
        Map<String, Double> trafficGraph = (Map<String, Double>) response.getOutputData();
        assertNotNull(trafficGraph);
    }

    @Test
    void testGetNetworkTrafficGraphOnLastDay() {
        GetNetworkTraficGraphRequest request = new GetNetworkTraficGraphRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo
                .builder()
                .serialNumber("12123123131")
                .sortBy("last_day")
                .build()
        );
        HeartBeatDetails heartBeatDetails = getHeartBeatDetails();
        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(any(), any(), any()))
                .thenReturn(Optional.of(List.of(heartBeatDetails)));
        ReportResponse response = reportMngService.getNetworkTrafficGraph(request);
        assertNotNull(response);
        assertNotNull(response.getOutputData());
        Map<String, Double> trafficGraph = (Map<String, Double>) response.getOutputData();
        assertNotNull(trafficGraph);
    }

    @Test
    void testGetNetworkTrafficGraphOnLastWeek() {
        GetNetworkTraficGraphRequest request = new GetNetworkTraficGraphRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo
                .builder()
                .serialNumber("12123123131")
                .sortBy("last_week")
                .build()
        );
        HeartBeatDetails heartBeatDetails = getHeartBeatDetails();
        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(any(), any(), any()))
                .thenReturn(Optional.of(List.of(heartBeatDetails)));
        ReportResponse response = reportMngService.getNetworkTrafficGraph(request);
        assertNotNull(response);
        assertNotNull(response.getOutputData());
        Map<String, Double> trafficGraph = (Map<String, Double>) response.getOutputData();
        assertNotNull(trafficGraph);
    }

    @Test
    void testGetActivityGraph() {

        GetActivityGraphRequest request = new GetActivityGraphRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo
                .builder()
                .validFrom("2025-03-01-00-00")
                .validUpTo("2100-03-01-00-00")
                .serialNumber("12123123131")
                .build()
        );
        HeartBeatDetails heartBeatDetails = getHeartBeatDetails();
        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(any(), any(), any()))
                .thenReturn(Optional.of(List.of(heartBeatDetails)));
        ReportResponse response = reportMngService.getActivityGraph(request);
        assertNotNull(response);
        assertNotNull(response.getOutputData());
        Map<String, Long> activityGraph = (Map<String, Long>) response.getOutputData();
        assertNotNull(activityGraph);
    }

    @Test
    void testGetDeviceParametersReportWithScheduleReportIsNull() {

        GetDeviceParameterReportRequest request = new GetDeviceParameterReportRequest();
        request.setApiInContext(getApiInContext());
        ScheduledParameterDetails scheduledParameterDetails = new ScheduledParameterDetails();
        scheduledParameterDetails.setSerialNumber("12345");
        scheduledParameterDetails.setStatus(ScheduleStatus.ACTIVE);
        scheduledParameterDetails.setValidFrom("2025-03-01-00-00");
        scheduledParameterDetails.setValidUpTo("2100-03-01-00-00");
        scheduledParameterDetails.setIsDeleted(false);

        ModelDetails modelDetails = new ModelDetails();
        modelDetails.setName("model name");
        modelDetails.setId(UUID.randomUUID());

        when(deviceDetailsRepository.findAll()).thenReturn(List.of(getDeviceDetails()));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), eq(false)))
                .thenReturn(Optional.of(MerchantDetails.builder().name("Merchant").build()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), eq(false)))
                .thenReturn(Optional.of(StoreDetails.builder().name("Store").build()));
        when(modelDetailsRepository.findByIdAndIsDeleted(any(), eq(false)))
                .thenReturn(Optional.of(modelDetails));
        when(scheduledParameterDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), eq(false)))
                .thenReturn(Optional.of(List.of(scheduledParameterDetails)));

        ReportResponse response = reportMngService.getDeviceParametersReport(request);

        assertNotNull(response);
        assertNotNull(response.getOutputData());
        List<ScheduleParameterReport> reports = (List<ScheduleParameterReport>) response.getOutputData();
        assertNotNull(reports);
    }

    @Test
    void testGetDeviceParametersReport() {

        GetDeviceParameterReportRequest request = new GetDeviceParameterReportRequest();
        request.setApiInContext(getApiInContext());
        ModelDetails modelDetails = new ModelDetails();
        modelDetails.setName("model name");
        modelDetails.setId(UUID.randomUUID());

        when(deviceDetailsRepository.findAll()).thenReturn(List.of(getDeviceDetails()));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(MerchantDetails.builder().name("Merchant").build()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(StoreDetails.builder().name("Store").build()));
        when(modelDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(modelDetails));
        when(scheduledParameterDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(Optional.of(Collections.emptyList()));

        ReportResponse response = reportMngService.getDeviceParametersReport(request);

        assertNotNull(response);
        assertNotNull(response.getOutputData());
        List<ScheduleParameterReport> reports = (List<ScheduleParameterReport>) response.getOutputData();
        assertNotNull(reports);
    }


    @Test
    void testGetScheduleParametersReportBySerialNumber() {
        GetReportBySerialNumberRequest request = prepareGetReportBySerialNumberRequest();
        DeviceDetails deviceDetails = getDeviceDetails();
        ScheduledParameterDetails scheduledParameterDetails = new ScheduledParameterDetails();
        scheduledParameterDetails.setSerialNumber("12345");
        scheduledParameterDetails.setStatus(ScheduleStatus.ACTIVE);
        scheduledParameterDetails.setValidFrom("2025-03-01-00-00");
        scheduledParameterDetails.setValidUpTo("2100-03-01-00-00");
        scheduledParameterDetails.setIsDeleted(false);
        scheduledParameterDetails.setUpdatedTs(Timestamp.from(Instant.now()));

        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(deviceDetails);
        when(scheduledParameterDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(Optional.of(List.of(scheduledParameterDetails)));

        ReportResponse response = reportMngService.getScheduleParametersReportBySerialNumber(request);

        assertNotNull(response);
        assertNotNull(response.getOutputData());
        List<ScheduledParameterDetails> outputData = (List<ScheduledParameterDetails>) response.getOutputData();
        assertNotNull(outputData);
        assertNotNull(outputData.getFirst().getSerialNumber());
    }

    @Test
    void testGetScheduleParametersReportBySerialNumberWithInvalidDevice() {
        GetReportBySerialNumberRequest request = prepareGetReportBySerialNumberRequest();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(null);

        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> reportMngService.getScheduleParametersReportBySerialNumber(request)
        );
        assertEquals(INVALID_DEVICE, exception.getCode(),"TMS-5013");
    }

    @Test
    void testGetScheduleParametersReportBySerialNumberWithDeviceBlocked() {
        GetReportBySerialNumberRequest request = prepareGetReportBySerialNumberRequest();
        DeviceDetails deviceDetails = getDeviceDetails();
        deviceDetails.setStatus(StatusType.BLOCK);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(deviceDetails);

        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> reportMngService.getScheduleParametersReportBySerialNumber(request)
        );
        assertEquals(DEVICE_BLOCKED, exception.getCode(),"TMS-5062");
    }

    @Test
    void getDeviceOverviewWhenLatestHeartBeatIsNull() {
        GetDeviceOverviewRequest reportRequest = new GetDeviceOverviewRequest();
        reportRequest.setApiInContext(getApiInContext());
        reportRequest.setReportInfo(ReportInfo
                .builder()
                .validFrom("2025-03-01-00-00")
                .validUpTo("2100-03-01-00-00")
                .serialNumber("12123123131")
                .build()
        );
        when(deviceDetailsRepository.findAll())
                .thenReturn(List.of(getDeviceDetails()));

        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(MerchantDetails.builder().id(UUID.randomUUID()).name("Merchant").build()));

        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(StoreDetails.builder().id(UUID.randomUUID()).name("Store").heartBeatTimeInterval(30).build()));

        HeartBeatDetails heartBeatDetails = new HeartBeatDetails();
        heartBeatDetails.setSerialNumber("12345");
        heartBeatDetails.setCreatedTs(new Timestamp(System.currentTimeMillis()));
        heartBeatDetails.setCreatedTs(Timestamp.from(Instant.now()));

        PageImpl<HeartBeatDetails> heartBeatDetailsPage = new PageImpl<>(List.of(heartBeatDetails));
        when(heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(anyString(), any(Pageable.class)))
                .thenReturn(heartBeatDetailsPage);

        ReportResponse response = reportMngService.getDeviceOverview(reportRequest);

        assertNotNull(response);
    }

    @Test
    void getDeviceOverviewWhenLatestHeartBeatIsNotNull() {
        GetDeviceOverviewRequest reportRequest = new GetDeviceOverviewRequest();
        reportRequest.setApiInContext(getApiInContext());
        reportRequest.setReportInfo(ReportInfo
                .builder()
                .validFrom("2025-03-01-00-00")
                .validUpTo("2100-03-01-00-00")
                .serialNumber("12123123131")
                .build()
        );
        when(deviceDetailsRepository.findAll())
                .thenReturn(List.of(getDeviceDetails()));

        HeartBeatDetails heartBeatDetails = getHeartBeatDetails();
        heartBeatDetails.setCreatedTs(Timestamp.from(Instant.now().minus(java.time.Duration.ofMinutes(20))));

        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(getDeviceDetails());
        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(anyString(), any(Timestamp.class), any(Timestamp.class)))
                .thenReturn(Optional.of(List.of(heartBeatDetails)));

        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getDeviceDetails()));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(MerchantDetails.builder().id(UUID.randomUUID()).name("Merchant").build()));

        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(StoreDetails.builder().id(UUID.randomUUID()).name("Store").heartBeatTimeInterval(30).build()));
        PageImpl<HeartBeatDetails> heartBeatDetailsPage = new PageImpl<>(List.of(heartBeatDetails));
        when(heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(anyString(), any(Pageable.class)))
                .thenReturn(heartBeatDetailsPage);

        ReportResponse response = reportMngService.getDeviceOverview(reportRequest);

        assertNotNull(response);
    }

    @Test
    void testGetSwapReport() {
        GetSwapReportRequest request = new GetSwapReportRequest();
        request.setApiInContext(getApiInContext());
        DeviceDetails deviceDetails = getDeviceDetails();

        AuditDetails auditDetails1 = AuditDetails
                        .builder()
                        .auditGivenId(deviceDetails.getId())
                        .eventSubType(EventSubType.SWAP)
                        .changeset(getChangeset())
                        .createdBy("me")
                        .id(UUID.randomUUID())
                        .build();
        AuditDetails auditDetails2 = AuditDetails
                        .builder()
                        .auditGivenId(deviceDetails.getId())
                        .eventSubType(EventSubType.UPDATE)
                        .changeset(getChangeset())
                        .createdBy("me")
                        .id(UUID.randomUUID())
                        .build();

        when(deviceDetailsRepository.findAll()).thenReturn(List.of(deviceDetails));
        when(auditDetailsRepository.findByAuditGivenIdAndEventSubType(deviceDetails.getId(), EventSubType.SWAP))
                .thenReturn(Optional.of(List.of(auditDetails1)));
        when(auditDetailsRepository.findByAuditGivenIdAndEventSubType(deviceDetails.getId(), EventSubType.UPDATE))
                .thenReturn(Optional.of(List.of(auditDetails2)));

        ReportResponse response = reportMngService.getSwapReport(request);

        assertNotNull(response);
        assertNotNull(response.getOutputData());
        List<DeviceSwipeReportInfo> swipeReportInfos = (List<DeviceSwipeReportInfo>) response.getOutputData();
        assertNotNull(swipeReportInfos);
    }

    @Test
    void getDeviceOverviewWhenEmptyDeviceList() {
        GetDeviceOverviewRequest reportRequest = new GetDeviceOverviewRequest();
        reportRequest.setApiInContext(getApiInContext());
        reportRequest.setReportInfo(ReportInfo
                .builder()
                .validFrom("2025-03-01-00-00")
                .validUpTo("2100-03-01-00-00")
                .serialNumber("12123123131")
                .build()
        );
        when(deviceDetailsRepository.findAll())
                .thenReturn(Collections.emptyList());
        ReportResponse response = reportMngService.getDeviceOverview(reportRequest);
        assertNotNull(response);
    }


    @Test
    void testGetAllModelsCountAndNames() {
        GetAllModelsAssociatedToDeviceCountAndNameRequest request = new GetAllModelsAssociatedToDeviceCountAndNameRequest();
        request.setApiInContext(getApiInContext());
        when(deviceDetailsRepository.findAll()).thenReturn(List.of(getDeviceDetails(), getDeviceDetails(), getDeviceDetails()));
        ReportResponse response = reportMngService.getAllModelsAssociatedToDeviceCountAndNames(request);
        assertNotNull(response);
        assertNotNull(response.getOutputData());
        List<CommonOverview> modelsCountAndNames = (List<CommonOverview>) response.getOutputData();
        assertNotNull(modelsCountAndNames);
    }

    @Test
    void testGetAllModelsCountAndNamesWithEmptyList() {
        GetAllModelsAssociatedToDeviceCountAndNameRequest request = new GetAllModelsAssociatedToDeviceCountAndNameRequest();
        request.setApiInContext(getApiInContext());
        when(deviceDetailsRepository.findAll()).thenReturn(Collections.emptyList());
        ReportResponse response = reportMngService.getAllModelsAssociatedToDeviceCountAndNames(request);
        assertNotNull(response);
        assertNotNull(response.getOutputData());
        List<CommonOverview> modelsCountAndNames = (List<CommonOverview>) response.getOutputData();
        assertNotNull(modelsCountAndNames);
    }

    @Test
    void testGetNewlyActivatedDeviceReport() {

        GetNewlyActivatedDeviceReportRequest request = new GetNewlyActivatedDeviceReportRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo
                .builder()
                .validFrom("2025-03-01-00-00")
                .validUpTo("2100-03-01-00-00")
                .serialNumber("12123123131")
                .build()
        );
        DeviceDetails device1 = getDeviceDetails();
        DeviceDetails device2 = getDeviceDetails();
        device2.setId(UUID.randomUUID());
        device2.setCreatedTs(Timestamp.from(Instant.parse("2023-10-01T12:00:00Z")));
        device2.setIsDeleted(false);
        device2.setStatus(StatusType.ACTIVE);

        when(deviceDetailsRepository.getNewlyActivatedDevices(any(Timestamp.class), any(Timestamp.class)))
                .thenReturn(Optional.of(List.of(device1, device2)));

        ReportResponse response = reportMngService.getNewlyActivatedDeviceReport(request);

        assertNotNull(response);
        assertNotNull(response.getOutputData());
        Map<String, Long> newlyActivatedDevices = (Map<String, Long>) response.getOutputData();
        assertNotNull(newlyActivatedDevices);
    }

    @Test
    void testGetDeviceOnlineReport() {

        GetDeviceOnlineReportRequest request = new GetDeviceOnlineReportRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo
                .builder()
                .validFrom("2025-03-01-00-00")
                .validUpTo("2100-03-01-00-00")
                .serialNumber("12123123131")
                .build()
        );
        HeartBeatDetails heartBeat1 = new HeartBeatDetails();
        heartBeat1.setSerialNumber("12345");
        heartBeat1.setCreatedTs(Timestamp.from(Instant.parse("2023-10-01T10:00:00Z")));

        HeartBeatDetails heartBeat2 = new HeartBeatDetails();
        heartBeat2.setSerialNumber("67890");
        heartBeat2.setCreatedTs(Timestamp.from(Instant.parse("2023-10-01T12:00:00Z")));

        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecords(
                any(Timestamp.class), any(Timestamp.class)))
                .thenReturn(Optional.of(List.of(heartBeat1, heartBeat2)));

        ReportResponse response = reportMngService.getDeviceOnlineReport(request);

        assertNotNull(response);
        assertNotNull(response.getOutputData());
        Map<String, Long> deviceOnlineReport = (Map<String, Long>) response.getOutputData();
        assertNotNull(deviceOnlineReport);
    }

    @Test
    void testGetAllAuditReport() {

        GetDeviceAuditRequest request = new GetDeviceAuditRequest();
        request.setApiInContext(getApiInContext());
        AuditDetails auditDetails = new AuditDetails();
        auditDetails.setAuditGivenId(UUID.randomUUID());
        auditDetails.setEventType(EventType.DEVICE);
        DeviceDetails deviceDetails = getDeviceDetails();
        deviceDetails.setId(auditDetails.getAuditGivenId());
        deviceDetails.setIsDeleted(false);
        when(auditDetailsRepository.findAll()).thenReturn(List.of(auditDetails));
        when(deviceDetailsRepository.findByIdAndIsDeleted(auditDetails.getAuditGivenId(), false))
                .thenReturn(Optional.of(deviceDetails));
        ReportResponse response = reportMngService.getAllDeviceAuditReport(request);
        assertNotNull(response);
        assertNotNull(response.getOutputData());
        Map<String, HeartBeatDetails> allDeviceAuditReport = (Map<String,HeartBeatDetails>) response.getOutputData();
        assertNotNull(allDeviceAuditReport);
    }

    @Test
    void testGetAllAuditReportWithEmptyList() {

        GetDeviceAuditRequest request = new GetDeviceAuditRequest();
        request.setApiInContext(getApiInContext());
        AuditDetails auditDetails = new AuditDetails();
        auditDetails.setAuditGivenId(UUID.randomUUID());
        auditDetails.setEventType(EventType.DEVICE);
        DeviceDetails deviceDetails = getDeviceDetails();
        deviceDetails.setId(auditDetails.getAuditGivenId());
        deviceDetails.setIsDeleted(false);
        when(auditDetailsRepository.findAll()).thenReturn(Collections.emptyList());
        when(deviceDetailsRepository.findByIdAndIsDeleted(auditDetails.getAuditGivenId(), false))
                .thenReturn(Optional.of(deviceDetails));
        ReportResponse response = reportMngService.getAllDeviceAuditReport(request);
        assertNotNull(response);
        assertNotNull(response.getOutputData());
        Map<String, HeartBeatDetails> allDeviceAuditReport = (Map<String,HeartBeatDetails>) response.getOutputData();
        assertNotNull(allDeviceAuditReport);
    }

    @Test
    void testGetDeviceAssociateAuditReport() {

        UUID deviceId = UUID.randomUUID();
        GetDeviceAssociatedAuditReportRequest request = new GetDeviceAssociatedAuditReportRequest();
        request.setApiInContext(getApiInContext());
        request.setGtmsCommonRequest(getGtmsCommonRequest());
        DeviceDetails deviceDetails = getDeviceDetails();

        AuditDetails auditDetails = new AuditDetails();
        auditDetails.setAuditGivenId(deviceId);
        auditDetails.setEventType(EventType.DEVICE);
        auditDetails.setAuditMessage("Device audit message");
        auditDetails.setCreatedTs(Timestamp.valueOf("2023-10-01 10:00:00"));

        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(deviceDetails));
        when(auditDetailsRepository.findByAuditGivenId(any()))
                .thenReturn(Optional.of(List.of(auditDetails)));

        ReportResponse response = reportMngService.getDeviceAssociateAuditReport(request);

        assertNotNull(response);
        assertNotNull(response.getOutputData());
        List<AuditReportResponse> deviceAuditReport = (List<AuditReportResponse>) response.getOutputData();
        assertNotNull(deviceAuditReport);
    }

    @Test
    void getDeviceAssociateAuditReportWithInvalidDevice() {
        GetDeviceAssociatedAuditReportRequest request = new GetDeviceAssociatedAuditReportRequest();
        request.setApiInContext(getApiInContext());
        request.setGtmsCommonRequest(getGtmsCommonRequest());
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> reportMngService.getDeviceAssociateAuditReport(request)
        );
        assertEquals(INVALID_DEVICE, exception.getCode(),"TMS-5013");
    }

    @Test
    void testValidateDatesWithSameDates() throws NoSuchMethodException {
        Method prepareValidateDates = ReportMngService.class.getDeclaredMethod("validateDates",ReportInfo.class, ApiInContext.class);
        prepareValidateDates.setAccessible(true);
        ReportInfo reportInfo = new ReportInfo();
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm");
        reportInfo.setValidFrom(String.valueOf(LocalDateTime.now().format(dateTimeFormatter)));
        reportInfo.setValidUpTo(String.valueOf(LocalDateTime.now().format(dateTimeFormatter)));
        InvocationTargetException exception = assertThrows(InvocationTargetException.class,
                        ()-> prepareValidateDates
                                .invoke(reportMngService,reportInfo,getApiInContext()));
        Assertions.assertNotNull(exception);
    }

    @Test
    void testValidateDatesWithDifferentDates() throws NoSuchMethodException {
        Method prepareValidateDates = ReportMngService.class.getDeclaredMethod("validateDates",ReportInfo.class, ApiInContext.class);
        prepareValidateDates.setAccessible(true);
        ReportInfo reportInfo = new ReportInfo();
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm");
        reportInfo.setValidFrom(String.valueOf(LocalDateTime.now().plusDays(2).format(dateTimeFormatter)));
        reportInfo.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(dateTimeFormatter)));
        InvocationTargetException exception = assertThrows(InvocationTargetException.class,
                ()-> prepareValidateDates
                        .invoke(reportMngService,reportInfo,getApiInContext()));
        Assertions.assertNotNull(exception);
    }

    @Test
    void testGetReportHeartBeatHistoryListAsMerchant() {
        GetDeviceHeartBeatHistoryReportRequest request = new GetDeviceHeartBeatHistoryReportRequest();
        request.setApiInContext(getApiInContext());
        UUID merchantId = UUID.randomUUID();
        prepareMockJwtForMerchant(merchantId);
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(getMerchantDetails()));
        when(deviceDetailsRepository.findAllByMerchantId(merchantId)).thenReturn(Optional.of(List.of(getDeviceDetails())));
        when(heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(any(), any())).thenReturn(new PageImpl<>(List.of(getHeartBeatDetails())));

        ReportResponse response = reportMngService.getReportHeartBeatHistoryList(request);
        assertNotNull(response);
    }

    @Test
    void testGetDeviceConnectionReportAsMerchant() {
        GetDeviceConnectionReportRequest request = new GetDeviceConnectionReportRequest();
        request.setApiInContext(getApiInContext());
        UUID merchantId = UUID.randomUUID();
        prepareMockJwtForMerchant(merchantId);
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(getMerchantDetails()));
        when(deviceDetailsRepository.findAllByMerchantId(merchantId)).thenReturn(Optional.of(List.of(getDeviceDetails())));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));

        ReportResponse response = reportMngService.getDeviceConnectionReport(request);
        assertNotNull(response);
    }

    @Test
    void testGetDeviceOnlineReportAsMerchant() {
        GetDeviceOnlineReportRequest request = new GetDeviceOnlineReportRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo.builder()
                .serialNumber("test-serial-number")
                .validFrom("2025-01-01-00-00")
                .validUpTo("2025-01-02-00-00")
                .sortBy("asc")
                .build());
        UUID merchantId = UUID.randomUUID();
        prepareMockJwtForMerchant(merchantId);
        MerchantDetails merchantDetails = getMerchantDetails();
        merchantDetails.setId(merchantId);
        DeviceDetails deviceDetails = getDeviceDetails();
        deviceDetails.setMerchantId(merchantId);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted("test-serial-number", false)).thenReturn(deviceDetails);
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(merchantDetails));
        HeartBeatDetails hb = getHeartBeatDetails();
        hb.setCreatedTs(Timestamp.valueOf("2025-01-01 10:00:00"));
        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecords(any(), any())).thenReturn(Optional.of(List.of(hb)));

        ReportResponse response = reportMngService.getDeviceOnlineReport(request);
        assertNotNull(response);
    }

    @Test
    void testGetDeviceOnlineReportAsMerchantDeviceNull() {
        GetDeviceOnlineReportRequest request = new GetDeviceOnlineReportRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo.builder()
                .serialNumber("test-serial-number")
                .validFrom("2025-01-01-00-00")
                .validUpTo("2025-01-02-00-00")
                .build());
        UUID merchantId = UUID.randomUUID();
        prepareMockJwtForMerchant(merchantId);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted("test-serial-number", false)).thenReturn(null);

        assertThrows(CommonValidationException.class, () -> reportMngService.getDeviceOnlineReport(request));
    }

    @Test
    void testGetActivityGraphAsMerchant() {
        GetActivityGraphRequest request = new GetActivityGraphRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo.builder()
                .serialNumber("test-serial-number")
                .validFrom("2025-01-01-00-00")
                .validUpTo("2025-01-02-00-00")
                .build());
        UUID merchantId = UUID.randomUUID();
        prepareMockJwtForMerchant(merchantId);
        MerchantDetails merchantDetails = getMerchantDetails();
        merchantDetails.setId(merchantId);
        DeviceDetails deviceDetails = getDeviceDetails();
        deviceDetails.setMerchantId(merchantId);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted("test-serial-number", false)).thenReturn(deviceDetails);
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(merchantDetails));
        HeartBeatDetails hb = getHeartBeatDetails();
        hb.setCreatedTs(Timestamp.valueOf("2025-01-01 10:00:00"));
        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(any(), any(), any())).thenReturn(Optional.of(List.of(hb)));

        ReportResponse response = reportMngService.getActivityGraph(request);
        assertNotNull(response);
    }

    @Test
    void testGetSignalStrengthGraphAsMerchant() {
        GetSignalStrengthGraphRequest request = new GetSignalStrengthGraphRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo.builder()
                .serialNumber("test-serial-number")
                .validFrom("2025-01-01-00-00")
                .validUpTo("2025-01-02-00-00")
                .build());
        UUID merchantId = UUID.randomUUID();
        prepareMockJwtForMerchant(merchantId);
        MerchantDetails merchantDetails = getMerchantDetails();
        merchantDetails.setId(merchantId);
        DeviceDetails deviceDetails = getDeviceDetails();
        deviceDetails.setMerchantId(merchantId);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted("test-serial-number", false)).thenReturn(deviceDetails);
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(merchantDetails));
        HeartBeatDetails hb = getHeartBeatDetails();
        hb.setCreatedTs(Timestamp.valueOf("2025-01-01 10:00:00"));
        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(any(), any(), any())).thenReturn(Optional.of(List.of(hb)));

        ReportResponse response = reportMngService.getSignalStrengthGraph(request);
        assertNotNull(response);
    }

    @Test
    void testGetNetworkTrafficGraphAsMerchant() {
        GetNetworkTraficGraphRequest request = new GetNetworkTraficGraphRequest();
        request.setApiInContext(getApiInContext());
        request.setReportInfo(ReportInfo.builder()
                .serialNumber("test-serial-number")
                .validFrom("2025-01-01-00-00")
                .validUpTo("2025-01-02-00-00")
                .build());
        UUID merchantId = UUID.randomUUID();
        prepareMockJwtForMerchant(merchantId);
        MerchantDetails merchantDetails = getMerchantDetails();
        merchantDetails.setId(merchantId);
        DeviceDetails deviceDetails = getDeviceDetails();
        deviceDetails.setMerchantId(merchantId);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted("test-serial-number", false)).thenReturn(deviceDetails);
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(merchantDetails));
        HeartBeatDetails hb = getHeartBeatDetails();
        hb.setCreatedTs(Timestamp.valueOf("2025-01-01 10:00:00"));
        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(any(), any(), any())).thenReturn(Optional.of(List.of(hb)));

        ReportResponse response = reportMngService.getNetworkTrafficGraph(request);
        assertNotNull(response);
    }

    @Test
    void testGetDeviceConnectionReportWithStringPagination() {
        GetDeviceConnectionReportRequest request = new GetDeviceConnectionReportRequest();
        request.setApiInContext(getApiInContext());
        request.setPageNumber("0");
        request.setPageSize("1");

        DeviceDetails d1 = getDeviceDetails();
        d1.setSerialNumber("SN1");
        DeviceDetails d2 = getDeviceDetails();
        d2.setSerialNumber("SN2");

        when(deviceDetailsRepository.findAll()).thenReturn(List.of(d1, d2));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), eq(false)))
                .thenReturn(Optional.of(MerchantDetails.builder().name("Merchant").build()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), eq(false)))
                .thenReturn(Optional.of(StoreDetails.builder().name("Store").heartBeatTimeInterval(30).build()));

        HeartBeatDetails hb = new HeartBeatDetails();
        hb.setSerialNumber("SN1");
        hb.setCreatedTs(Timestamp.from(Instant.now()));
        Page<HeartBeatDetails> hbPage = mock(Page.class);
        when(hbPage.getContent()).thenReturn(List.of(hb));
        when(heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(anyString(), any(Pageable.class)))
                .thenReturn(hbPage);

        ReportResponse response = reportMngService.getDeviceConnectionReport(request);
        assertNotNull(response);
        assertNotNull(response.getPageDetails());
        Assertions.assertEquals(0, response.getPageDetails().getPageNumber());
        Assertions.assertEquals(1, response.getPageDetails().getPageSize());
        Assertions.assertEquals(2L, response.getPageDetails().getTotalElements());

        List<DeviceConnectionReportInfo> list = (List<DeviceConnectionReportInfo>) response.getOutputData();
        Assertions.assertEquals(1, list.size());
    }

    @Test
    void testGetDeviceConnectionReportWithPagination() {
        GetDeviceConnectionReportRequest request = new GetDeviceConnectionReportRequest();
        request.setApiInContext(getApiInContext());
        request.setPageNumber(0);
        request.setPageSize(1);

        DeviceDetails d1 = getDeviceDetails();
        d1.setSerialNumber("SN1");
        DeviceDetails d2 = getDeviceDetails();
        d2.setSerialNumber("SN2");

        when(deviceDetailsRepository.findAll()).thenReturn(List.of(d1, d2));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), eq(false)))
                .thenReturn(Optional.of(MerchantDetails.builder().name("Merchant").build()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), eq(false)))
                .thenReturn(Optional.of(StoreDetails.builder().name("Store").heartBeatTimeInterval(30).build()));

        HeartBeatDetails hb = new HeartBeatDetails();
        hb.setSerialNumber("SN1");
        hb.setCreatedTs(Timestamp.from(Instant.now()));
        Page<HeartBeatDetails> hbPage = mock(Page.class);
        when(hbPage.getContent()).thenReturn(List.of(hb));
        when(heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(anyString(), any(Pageable.class)))
                .thenReturn(hbPage);

        ReportResponse response = reportMngService.getDeviceConnectionReport(request);
        assertNotNull(response);
        assertNotNull(response.getPageDetails());
        Assertions.assertEquals(0, response.getPageDetails().getPageNumber());
        Assertions.assertEquals(1, response.getPageDetails().getPageSize());
        Assertions.assertEquals(2L, response.getPageDetails().getTotalElements());
        Assertions.assertEquals(2, response.getPageDetails().getTotalPages());
        Assertions.assertTrue(response.getPageDetails().isFirst());
        Assertions.assertFalse(response.getPageDetails().isLast());
        Assertions.assertTrue(response.getPageDetails().isHasNext());

        List<DeviceConnectionReportInfo> list = (List<DeviceConnectionReportInfo>) response.getOutputData();
        Assertions.assertEquals(1, list.size());
    }

    @Test
    void testGetDeviceSearchReportWithPagination() {
        GetDeviceSearchReportRequest request = new GetDeviceSearchReportRequest();
        request.setApiInContext(getApiInContext());
        request.setPageNumber(0);
        request.setPageSize(1);

        DeviceDetails d1 = getDeviceDetails();
        d1.setSerialNumber("SN1");
        DeviceDetails d2 = getDeviceDetails();
        d2.setSerialNumber("SN2");

        when(deviceDetailsRepository.findAll()).thenReturn(List.of(d1, d2));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), eq(false)))
                .thenReturn(Optional.of(MerchantDetails.builder().name("Merchant").build()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), eq(false)))
                .thenReturn(Optional.of(StoreDetails.builder().name("Store").heartBeatTimeInterval(30).build()));

        HeartBeatDetails hb = new HeartBeatDetails();
        hb.setSerialNumber("SN2");
        hb.setCreatedTs(Timestamp.from(Instant.now()));
        hb.setUpdatedTs(Timestamp.from(Instant.now()));
        Page<HeartBeatDetails> hbPage = mock(Page.class);
        when(hbPage.getContent()).thenReturn(List.of(hb));
        when(heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(anyString(), any(Pageable.class)))
                .thenReturn(hbPage);

        ReportResponse response = reportMngService.getDeviceSearchReport(request);
        assertNotNull(response);
        assertNotNull(response.getPageDetails());
        Assertions.assertEquals(0, response.getPageDetails().getPageNumber());
        Assertions.assertEquals(1, response.getPageDetails().getPageSize());
        Assertions.assertEquals(2L, response.getPageDetails().getTotalElements());
        Assertions.assertEquals(2, response.getPageDetails().getTotalPages());

        List<DeviceSearchReportInfo> list = (List<DeviceSearchReportInfo>) response.getOutputData();
        Assertions.assertEquals(1, list.size());
    }

    @Test
    void testGetDeviceOverviewWithPagination() {
        GetDeviceOverviewRequest request = new GetDeviceOverviewRequest();
        request.setApiInContext(getApiInContext());
        request.setPageNumber(0);
        request.setPageSize(5);
        request.setReportInfo(ReportInfo.builder()
                .validFrom("2025-01-01-00-00")
                .validUpTo("2025-01-02-00-00")
                .serialNumber("SN1")
                .build());

        when(deviceDetailsRepository.findAll()).thenReturn(Collections.emptyList());
        ReportResponse response = reportMngService.getDeviceOverview(request);
        assertNotNull(response);
        assertNotNull(response.getPageDetails());
        Assertions.assertEquals(0, response.getPageDetails().getPageNumber());
        Assertions.assertEquals(5, response.getPageDetails().getPageSize());
        Assertions.assertEquals(0L, response.getPageDetails().getTotalElements());
    }

    @Test
    void testGetScheduleParametersReportBySerialNumberWithPagination() {
        GetReportBySerialNumberRequest request = prepareGetReportBySerialNumberRequest();
        request.setPageNumber(1);
        request.setPageSize(1);

        DeviceDetails deviceDetails = getDeviceDetails();
        ScheduledParameterDetails sp1 = new ScheduledParameterDetails();
        sp1.setSerialNumber("12345");
        sp1.setStatus(ScheduleStatus.ACTIVE);
        sp1.setIsDeleted(false);
        sp1.setUpdatedTs(Timestamp.from(Instant.now().minusSeconds(100)));

        ScheduledParameterDetails sp2 = new ScheduledParameterDetails();
        sp2.setSerialNumber("12345");
        sp2.setStatus(ScheduleStatus.ACTIVE);
        sp2.setIsDeleted(false);
        sp2.setUpdatedTs(Timestamp.from(Instant.now()));

        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(deviceDetails);
        when(scheduledParameterDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(Optional.of(List.of(sp1, sp2)));

        ReportResponse response = reportMngService.getScheduleParametersReportBySerialNumber(request);
        assertNotNull(response);
        assertNotNull(response.getPageDetails());
        Assertions.assertEquals(1, response.getPageDetails().getPageNumber());
        Assertions.assertEquals(1, response.getPageDetails().getPageSize());
        Assertions.assertEquals(2L, response.getPageDetails().getTotalElements());
        Assertions.assertEquals(2, response.getPageDetails().getTotalPages());
        Assertions.assertTrue(response.getPageDetails().isLast());

        List<ScheduledParameterDetails> list = (List<ScheduledParameterDetails>) response.getOutputData();
        Assertions.assertEquals(1, list.size());
    }

    @Test
    void testGetAllModelsCountAndNamesWithPagination() {
        GetAllModelsAssociatedToDeviceCountAndNameRequest request = new GetAllModelsAssociatedToDeviceCountAndNameRequest();
        request.setApiInContext(getApiInContext());
        request.setPageNumber(0);
        request.setPageSize(1);

        DeviceDetails d1 = getDeviceDetails();
        d1.setModelName("ModelA");
        DeviceDetails d2 = getDeviceDetails();
        d2.setModelName("ModelB");

        when(deviceDetailsRepository.findAll()).thenReturn(List.of(d1, d2));
        ReportResponse response = reportMngService.getAllModelsAssociatedToDeviceCountAndNames(request);
        assertNotNull(response);
        assertNotNull(response.getPageDetails());
        Assertions.assertEquals(0, response.getPageDetails().getPageNumber());
        Assertions.assertEquals(1, response.getPageDetails().getPageSize());
        Assertions.assertEquals(2L, response.getPageDetails().getTotalElements());
        Assertions.assertEquals(2, response.getPageDetails().getTotalPages());

        List<CommonOverview> list = (List<CommonOverview>) response.getOutputData();
        Assertions.assertEquals(1, list.size());
    }

    @Test
    void testGetDeviceAssociateAuditReportWithPagination() {
        GetDeviceAssociatedAuditReportRequest request = new GetDeviceAssociatedAuditReportRequest();
        request.setApiInContext(getApiInContext());
        request.setPageNumber(0);
        request.setPageSize(1);
        com.ina.common.model.GTMSCommonRequest commonReq = new com.ina.common.model.GTMSCommonRequest();
        UUID deviceId = UUID.randomUUID();
        commonReq.setId(deviceId);
        request.setGtmsCommonRequest(commonReq);

        DeviceDetails deviceDetails = getDeviceDetails();
        deviceDetails.setId(deviceId);
        when(deviceDetailsRepository.findByIdAndIsDeleted(deviceId, false)).thenReturn(Optional.of(deviceDetails));

        AuditDetails a1 = new AuditDetails();
        a1.setEventType(EventType.DEVICE);
        a1.setAuditMessage("msg1");
        a1.setCreatedTs(Timestamp.from(Instant.now()));

        AuditDetails a2 = new AuditDetails();
        a2.setEventType(EventType.DEVICE);
        a2.setAuditMessage("msg2");
        a2.setCreatedTs(Timestamp.from(Instant.now()));

        when(auditDetailsRepository.findByAuditGivenId(deviceId)).thenReturn(Optional.of(List.of(a1, a2)));

        ReportResponse response = reportMngService.getDeviceAssociateAuditReport(request);
        assertNotNull(response);
        assertNotNull(response.getPageDetails());
        Assertions.assertEquals(0, response.getPageDetails().getPageNumber());
        Assertions.assertEquals(1, response.getPageDetails().getPageSize());
        Assertions.assertEquals(2L, response.getPageDetails().getTotalElements());

        List<AuditReportResponse> list = (List<AuditReportResponse>) response.getOutputData();
        Assertions.assertEquals(1, list.size());
    }

    @Test
    void testMerchantAndRemainingReportEdgeBranches() {
        lenient().when(messages.get(any())).thenReturn("msg");
        UUID merchId = UUID.randomUUID();
        MerchantDetails merchant = getMerchantDetails();
        merchant.setId(merchId);

        // 1. validateDates invalid sortBy -> throws REPORT_INVALID_SORT_BY_VALUE
        ReportInfo badSort = ReportInfo.builder().sortBy("UNKNOWN_RANGE").build();
        Assertions.assertThrows(CommonValidationException.class,
                () -> reportMngService.validateDates(badSort, getApiInContext()));

        // 2. prepareOverview fallback to findRecentHeartBeatBySerialNumber (line 357)
        DeviceDetails dev = getDeviceDetails();
        dev.setId(UUID.randomUUID());
        dev.setIsDeleted(false);
        dev.setMerchantId(merchId);
        HeartBeatDetails oldHb = getHeartBeatDetails();
        oldHb.setCreatedTs(Timestamp.from(Instant.now().minusSeconds(7200)));
        oldHb.setUpdatedTs(Timestamp.from(Instant.now().minusSeconds(7200)));
        when(heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(any(), any(), any()))
                .thenReturn(Optional.empty());
        when(heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(dev.getSerialNumber()))
                .thenReturn(Optional.of(List.of(oldHb)));
        StoreDetails hbStore = getStoreDetails();
        hbStore.setHeartBeatTimeInterval(30);
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), eq(false))).thenReturn(Optional.of(hbStore));
        org.springframework.test.util.ReflectionTestUtils.setField(reportMngService, "heartBeatInterval", 30);
        DeviceOverviewInfo fallbackOv = reportMngService.prepareOverview(dev, Timestamp.from(Instant.now().minusSeconds(60)), Timestamp.from(Instant.now()));
        Assertions.assertEquals(com.ina.gtms.enums.TerminalOnlineStatus.OFFLINE, fallbackOv.getOnlineStatus());

        // 3. MERCHANT role paths + swap terminalId key + duplicate deviceId merge + offline connection report
        try {
            prepareMockJwtForMerchant(merchId);
            when(merchantDetailsRepository.findByIdAndIsDeleted(merchId, false)).thenReturn(Optional.of(merchant));

            // getReportHeartBeatHistoryList duplicate device id merge branch (line 115)
            DeviceDetails dupDev = getDeviceDetails();
            dupDev.setId(dev.getId());
            when(deviceDetailsRepository.findAllByMerchantId(merchId)).thenReturn(Optional.of(List.of(dev, dupDev)));
            when(heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(anyString(), any()))
                    .thenReturn(new PageImpl<>(List.of(oldHb)));
            GetDeviceHeartBeatHistoryReportRequest hbReq = new GetDeviceHeartBeatHistoryReportRequest();
            hbReq.setApiInContext(getApiInContext());
            assertNotNull(reportMngService.getReportHeartBeatHistoryList(hbReq));

            // getDeviceConnectionReport OFFLINE branch (line 256)
            GetDeviceConnectionReportRequest connReq = new GetDeviceConnectionReportRequest();
            connReq.setApiInContext(getApiInContext());
            assertNotNull(reportMngService.getDeviceConnectionReport(connReq));

            // getDeviceOverview with merchant role & sortBy (lines 273, 298)
            GetDeviceOverviewRequest ovReq = new GetDeviceOverviewRequest();
            ovReq.setApiInContext(getApiInContext());
            ovReq.setReportInfo(ReportInfo.builder().validFrom("2025-01-01-00-00").validUpTo("2025-01-02-00-00").sortBy("asc").build());
            assertNotNull(reportMngService.getDeviceOverview(ovReq));

            // getSignalStrengthGraph as MERCHANT when device null -> INVALID_DEVICE (525-526)
            GetSignalStrengthGraphRequest sigReq = new GetSignalStrengthGraphRequest();
            sigReq.setApiInContext(getApiInContext());
            sigReq.setReportInfo(ReportInfo.builder().serialNumber("missing-sn").validFrom("2025-01-01-00-00").validUpTo("2025-01-02-00-00").build());
            when(deviceDetailsRepository.findBySerialNumberAndIsDeleted("missing-sn", false)).thenReturn(null);
            Assertions.assertThrows(CommonValidationException.class,
                    () -> reportMngService.getSignalStrengthGraph(sigReq));

            // getSwapReport as MERCHANT with terminalId KeyBeforeAfter (lines 833, 869-870)
            com.ina.gtms.model.audit.KeyBeforeAfter kba = new com.ina.gtms.model.audit.KeyBeforeAfter();
            kba.setKey("terminalId");
            kba.setBefore("T1");
            kba.setAfter("T2");
            com.ina.gtms.model.audit.Changeset cs = com.ina.gtms.model.audit.Changeset.builder()
                    .changed(Set.of(kba))
                    .build();
            AuditDetails swapAudit = new AuditDetails();
            swapAudit.setAuditGivenId(dev.getId());
            swapAudit.setChangeset(cs);
            when(auditDetailsRepository.findByAuditGivenIdAndEventSubType(dev.getId(), EventSubType.SWAP))
                    .thenReturn(Optional.of(List.of(swapAudit)));
            GetSwapReportRequest swapReq = new GetSwapReportRequest();
            swapReq.setApiInContext(getApiInContext());
            assertNotNull(reportMngService.getSwapReport(swapReq));

            // getAllModelsAssociatedToDeviceCountAndNames as MERCHANT (line 884)
            GetAllModelsAssociatedToDeviceCountAndNameRequest modReq = new GetAllModelsAssociatedToDeviceCountAndNameRequest();
            modReq.setApiInContext(getApiInContext());
            assertNotNull(reportMngService.getAllModelsAssociatedToDeviceCountAndNames(modReq));

            // getAllDeviceAuditReport as MERCHANT (lines 989, 1001-1002)
            AuditDetails devAudit = new AuditDetails();
            devAudit.setEventType(EventType.DEVICE);
            devAudit.setAuditGivenId(dev.getId());
            devAudit.setAuditMessage("created");
            devAudit.setCreatedTs(Timestamp.from(Instant.now()));
            when(auditDetailsRepository.findByEventType(EventType.DEVICE)).thenReturn(Optional.of(List.of(devAudit)));
            GetDeviceAuditRequest devAuditReq = new GetDeviceAuditRequest();
            devAuditReq.setApiInContext(getApiInContext());
            assertNotNull(reportMngService.getAllDeviceAuditReport(devAuditReq));

            // getNetworkTrafficGraph / getActivityGraph as MERCHANT missing device -> INVALID_DEVICE + getDeviceParametersReport as MERCHANT + evaluate(null)
            GetNetworkTraficGraphRequest trReq = new GetNetworkTraficGraphRequest();
            trReq.setApiInContext(getApiInContext());
            trReq.setReportInfo(sigReq.getReportInfo());
            Assertions.assertThrows(CommonValidationException.class, () -> reportMngService.getNetworkTrafficGraph(trReq));

            GetActivityGraphRequest actReq = new GetActivityGraphRequest();
            actReq.setApiInContext(getApiInContext());
            actReq.setReportInfo(sigReq.getReportInfo());
            Assertions.assertThrows(CommonValidationException.class, () -> reportMngService.getActivityGraph(actReq));

            GetDeviceParameterReportRequest prmReq = new GetDeviceParameterReportRequest();
            prmReq.setApiInContext(getApiInContext());
            assertNotNull(reportMngService.getDeviceParametersReport(prmReq));
            reportMngService.evaluate((ReportRequest) null);
        } finally {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
    }
}
