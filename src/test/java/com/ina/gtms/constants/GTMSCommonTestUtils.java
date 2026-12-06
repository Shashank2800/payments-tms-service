package com.ina.gtms.constants;

import com.ina.common.enums.NextCommandDetails;
import com.ina.common.model.ApiInContext;
import com.ina.common.model.ApiOutContext;
import com.ina.common.model.GTMSCommonRequest;
import com.ina.gtms.entity.*;
import com.ina.gtms.enums.*;
import com.ina.gtms.keyauth.model.UserCreationResult;
import com.ina.gtms.keyauth.model.UserDataRequest;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.CommonDeviceListRequest;
import com.ina.gtms.model.acquirertnx.AcquirerTnXInfo;
import com.ina.gtms.model.acquirertnx.AcquirerTnxRequest;
import com.ina.gtms.model.acquirertnx.AcquirerTnxResponse;
import com.ina.gtms.model.acquirertnx.ActualTxnAcquirerRequest;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.audit.KeyBeforeAfter;
import com.ina.gtms.model.authdevice.PosLoginResponse;
import com.ina.gtms.model.authdevice.SetupAuthDeviceRequest;
import com.ina.gtms.model.authdevice.TokenMetaData;
import com.ina.gtms.bulkjob.enums.BulkJobType;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.bulkjob.model.GetBulkJobStatusRequest;
import com.ina.gtms.model.bulkupdates.bulkdevice.BulkDeviceBlockRequest;
import com.ina.gtms.model.bulkupdates.bulkdevice.BulkDeviceInfo;
import com.ina.gtms.model.bulkupdates.bulkdevice.BulkDeviceRequest;
import com.ina.gtms.model.bulkupdates.bulkdevice.BulkDeviceResponse;
import com.ina.gtms.model.bulkupdates.bulkmerchant.BulkMerchantInfo;
import com.ina.gtms.model.bulkupdates.bulkmerchant.BulkMerchantRequest;
import com.ina.gtms.model.bulkupdates.bulktxnacquirer.BulkTxnAcquirerInfo;
import com.ina.gtms.model.bulkupdates.bulktxnacquirer.BulkTxnAcquirerRequest;
import com.ina.gtms.model.bulkupdates.bulktxnacquirer.BulkTxnAcquirerResponse;
import com.ina.gtms.model.configfiles.*;
import com.ina.gtms.model.device.*;
import com.ina.gtms.model.heartbeat.HeartBeatResponse;
import com.ina.gtms.model.maxdevicecountrequest.ApproveOrRejectRequest;
import com.ina.gtms.model.maxdevicecountrequest.CheckWhetherDeviceRequestExistRequest;
import com.ina.gtms.model.maxdevicecountrequest.MaxDeviceCountRequestResponse;
import com.ina.gtms.model.maxdevicecountrequest.MaxDeviceCountUpdateRequest;
import com.ina.gtms.model.maxdevicecountrequest.UpdateStoreMaxDeviceCountRequest;
import com.ina.gtms.model.maxdevicecountrequest.BulkStoreIdsInfo;
import com.ina.gtms.model.maxrkicountrequest.ApproveOrRejectRequestForRki;
import com.ina.gtms.model.maxrkicountrequest.MaxRkiCountRequestResponse;
import com.ina.gtms.model.maxrkicountrequest.MaxRkiCountUpdateRequest;
import com.ina.gtms.model.packagefiles.*;
import com.ina.gtms.model.merchant.MerchantCreateRequest;
import com.ina.gtms.model.merchant.MerchantInfo;
import com.ina.gtms.model.merchant.MerchantUpdateRequest;
import com.ina.gtms.model.merchant.UpdateMerchantStatusRequest;
import com.ina.gtms.model.merchant.PushUpdateToAllMerchantsRequest;
import com.ina.gtms.model.model.ModelRequest;
import com.ina.gtms.model.parameter.ParameterInfo;
import com.ina.gtms.model.parameter.ParameterRequest;
import com.ina.gtms.model.poslogs.PosLogsCreateRequest;
import com.ina.gtms.model.poslogs.PosLogsGetBySerialNumberRequest;
import com.ina.gtms.model.poslogs.PosLogsResponse;
import com.ina.gtms.model.reports.GetReportBySerialNumberRequest;
import com.ina.gtms.model.reports.ReportInfo;
import com.ina.gtms.model.reports.ReportRequest;
import com.ina.gtms.model.schedule.DeleteScheduledParameterRequest;
import com.ina.gtms.model.schedule.ScheduledParameterInfo;
import com.ina.gtms.model.schedule.ScheduledParameterRequest;
import com.ina.gtms.model.schedule.BulkScheduleParameterInfo;
import com.ina.gtms.model.schedule.BulkIdsInfo;
import com.ina.gtms.model.schedule.GetBySerialNumberRequest;
import com.ina.gtms.model.scheduleconfigfiles.*;
import com.ina.gtms.model.CommonScheduleAckRequest;
import com.ina.gtms.model.scheduledeviceactions.*;
import com.ina.gtms.model.schedulepackagefiles.*;
import com.ina.gtms.model.schedulerki.*;
import com.ina.gtms.model.weblogo.WebLogoAddRequest;
import com.ina.gtms.model.weblogo.WebLogoResponse;
import com.ina.gtms.utils.GTMSCommonUtils;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static com.ina.gtms.enums.RKIActionType.INJECT;
import static org.mockito.Mockito.*;

public class GTMSCommonTestUtils {

    public static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm");

    public static ApiInContext getApiInContext() {
        ApiInContext apiInContext = new ApiInContext();
        apiInContext.setTimeStamp("TestTimeStamp");
        apiInContext.setInputRefId("TestRefId");
        return apiInContext;
    }


    public static ApiOutContext getApiOutContext() {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setTimeStamp("TestTimeStamp");
        apiOutContext.setCode("0000");
        apiOutContext.setMessage("TestMessage");
        apiOutContext.setStatus("TestStatus");
        apiOutContext.setNextCommandDetails(NextCommandDetails.ACTIVE);
        apiOutContext.setAddMessage("TestAddMessage");
        apiOutContext.setOutputRefId("TestRefId");
        return apiOutContext;
    }

    public static GTMSCommonRequest getGtmsCommonRequest() {
        GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
        gtmsCommonRequest.setId(UUID.randomUUID());
        return gtmsCommonRequest;
    }

    public static DeviceResponse getDeviceResponse(Object request) {
        DeviceResponse deviceResponse = new DeviceResponse();
        deviceResponse.setOutputData(request);
        deviceResponse.setApiOutContext(getApiOutContext());
        return deviceResponse;
    }

    public static DeviceInfo getDeviceInfo() {
        return DeviceInfo
                .builder()
                .modelId(String.valueOf(UUID.randomUUID()))
                .acquirerIds(List.of(String.valueOf(UUID.randomUUID())))
                .serialNumber("serial-number")
                .merchantName("Test-merchant-Name")
                .storeId(String.valueOf(UUID.randomUUID()))
                .status(StatusType.ACTIVE)
                .modelName("Test-model-name")
                .storeName("Test-store-name")
                .terminalId("terminal-id")
                .merchantId("ac1f2eba-97bf-131a-8197-d4b6f0bb031f")
                .build();
    }

    public static PosLoginResponse getPosLoginResponse() {
        return PosLoginResponse.builder()
                .tokenMetaData(TokenMetaData.builder()
                        .accessToken("exampleAccessToken")
                        .refreshToken("exampleRefreshToken")
                        .build())
                .sessionKeyId("test-key-id")
                .build();
    }

    public static SetupAuthDeviceRequest getSetupAuthDeviceRequest() {
        SetupAuthDeviceRequest setupAuthDeviceRequest = new SetupAuthDeviceRequest();
        setupAuthDeviceRequest.setSerialNumber("serial-num");
        setupAuthDeviceRequest.setApiInContext(getApiInContext());
        return setupAuthDeviceRequest;
    }

    public static List<BulkDeviceInfo> getBulkDeviceInfo() {
        return List.of(
                BulkDeviceInfo
                        .builder()
                        .terminalId("12345678")
                        .modelId(UUID.randomUUID())
                        .ppName("test-payment-processor")
                        .ppBaseUrl("http:ppurl.com")
                        .ppMwRequesterId("1234567")
                        .acquirerId(UUID.randomUUID())
                        .serviceDataProtocol("protocol")
                        .serviceAuthEnabled(true)
                        .serviceAuthType("type")
                        .ppId("28")
                        .pinTransRequired(1)
                        .connectivityType("type")
                        .merchantName("Test-merchant-Name")
                        .serialNumber("9876545678")
                        .storeId(UUID.randomUUID())
                        .modelName("Test-model-name")
                        .modelOem("Test-oem")
                        .storeName("Test-store-name")
                        .merchantId(UUID.randomUUID())
                        .merchantGivenId("123451234512345")
                        .merchantPhone("9876543210")
                        .merchantEmail("test@gmail.com")
                        .macCheckRequired(12)
                        .dataEncRequired(1)
                        .pinTransRequired(3)
                        .merchantMaxRkiCount("10")
                        .failedReason("")
                        .rowNo("1")
                        .merchantMaxDeviceCount("10")
                        .storeMaxDeviceCount("5")
                        .build(),
                BulkDeviceInfo
                        .builder()
                        .modelId(UUID.randomUUID())
                        .acquirerId(UUID.randomUUID())
                        .serialNumber("Test-serial-number")
                        .merchantName("Test-merchant-Name")
                        .storeId(UUID.randomUUID())
                        .modelName("Test-model-name")
                        .storeName("Test-store-name")
                        .terminalId("Test-terminal-id")
                        .merchantId(UUID.randomUUID())
                        .merchantEmail("test@gmail.com")
                        .merchantGivenId("12345")
                        .macCheckRequired(12)
                        .dataEncRequired(1)
                        .pinTransRequired(3)
                        .failedReason("")
                        .merchantMaxDeviceCount("10")
                        .storeMaxDeviceCount("5")
                        .build()
        );
    }

    public static List<BulkDeviceInfo> getBulkDeviceInfoListForSuccessScenario() {
        return List.of(
                BulkDeviceInfo
                        .builder()
                        .modelId(UUID.randomUUID())
                        .acquirerId(UUID.randomUUID())
                        .serialNumber("Test-serial-number")
                        .merchantName("Test-merchant-Name")
                        .storeId(UUID.randomUUID())
                        .modelName("Test-model-name")
                        .storeName("Test-store-name")
                        .terminalId("Test-terminal-id")
                        .modelOem("Test-oem")
                        .merchantId(UUID.randomUUID())
                        .merchantPhone("1234567890")
                        .merchantGivenId("123497127")
                        .macCheckRequired(12)
                        .dataEncRequired(1)
                        .pinTransRequired(3)
                        .failedReason("")
                        .build()
        );
    }

    public static BulkDeviceInfo getBulkDeviceInfoForSuccessScenario() {
        return
                BulkDeviceInfo
                        .builder()
                        .modelId(UUID.randomUUID())
                        .acquirerId(UUID.randomUUID())
                        .ppId("28")
                        .serialNumber("Test-serial-number")
                        .merchantName("Test-merchant-Name")
                        .storeId(UUID.randomUUID())
                        .modelName("Test-model-name")
                        .storeName("Test-store-name")
                        .terminalId("Test-terminal-id")
                        .modelOem("Test-oem")
                        .merchantId(UUID.randomUUID())
                        .merchantPhone("1234567890")
                        .merchantGivenId("123497127")
                        .macCheckRequired(12)
                        .dataEncRequired(1)
                        .pinTransRequired(3)
                        .merchantMaxDeviceCount("10")
                        .storeMaxDeviceCount("5")
                        .merchantMaxRkiCount("10")
                        .failedReason("")
                        .build();
    }

    public static List<UserDataRequest> getUserDataRequestList() {
        UserDataRequest userDataRequest = UserDataRequest.builder()
                .rowNo("1")
                .lastName("name")
                .firstName("name")
                .email("test-email")
                .userId("c0a8012e-9ff5-1b18-819f-f5736c230002")
                .username("test-name")
                .mid("c0a8012e-9ff5-1b18-819f-f5736c230032")
                .userType("test-user")
                .failedReason("reason")
                .build();
        return List.of(userDataRequest);
    }

    public static BulkDeviceResponse getBulkDeviceResponse(Object request) {
        BulkDeviceResponse bulkDeviceResponse = new BulkDeviceResponse();
        bulkDeviceResponse.setBulkDeviceDetailsResponse(request);
        bulkDeviceResponse.setApiOutContext(getApiOutContext());
        return bulkDeviceResponse;
    }

    public static DeviceRequest createDeviceRequest() {
        DeviceRequest deviceRequest = new DeviceRequest();
        deviceRequest.setDeviceInfo(getDeviceInfo());
        deviceRequest.setApiInContext(getApiInContext());
        deviceRequest.setEventType(EventType.DEVICE);
        deviceRequest.setEventSubType(EventSubType.CREATE);
        return deviceRequest;
    }

    public static DeviceUpdateRequest getDeviceUpdateRequest(){
        DeviceUpdateRequest deviceUpdateRequest = new DeviceUpdateRequest();
        deviceUpdateRequest.setDeviceInfo(getDeviceInfo());
        deviceUpdateRequest.setApiInContext(getApiInContext());
        deviceUpdateRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        deviceUpdateRequest.setEventType(EventType.DEVICE);
        deviceUpdateRequest.setEventSubType(EventSubType.CREATE);
        return deviceUpdateRequest;
    }

    public static DeviceSwapRequest getDeviceSwapRequest(){
        DeviceSwapRequest deviceSwapRequest = new DeviceSwapRequest();
        deviceSwapRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        deviceSwapRequest.setSerialNumber("1234678");
        deviceSwapRequest.setTerminalId("12423");
        deviceSwapRequest.setApiInContext(getApiInContext());
        deviceSwapRequest.setEventType(EventType.DEVICE);
        deviceSwapRequest.setEventSubType(EventSubType.SWAP);
        return deviceSwapRequest;
    }

    public static DeviceDetails getDeviceDetails() {
        DeviceDetails deviceDetails = new DeviceDetails();
        deviceDetails.setId(UUID.randomUUID());
        deviceDetails.setTerminalId("12423");
        deviceDetails.setAcquirerIds(List.of(UUID.randomUUID(), UUID.randomUUID()));
        deviceDetails.setModelName("TestModelName");
        deviceDetails.setStoreName("TestStoreName");
        deviceDetails.setMerchantName("TestMerchantName");
        deviceDetails.setMerchantId(UUID.randomUUID());
        deviceDetails.setStatus(StatusType.ACTIVE);
        deviceDetails.setStoreId(UUID.randomUUID());
        deviceDetails.setModelId(UUID.randomUUID());
        deviceDetails.setIsDeleted(Boolean.FALSE);
        deviceDetails.setSerialNumber("test-serial-number");
        deviceDetails.setCreatedTs(Timestamp.from(Instant.now()));
        deviceDetails.setFcmAccessToken("test_fcm_token");
        return deviceDetails;
    }

    public static CommonDeleteRequest getCommonDeleteRequest(){
        CommonDeleteRequest commonDeleteRequest = new CommonDeleteRequest();
        commonDeleteRequest.setApiInContext(getApiInContext());
        commonDeleteRequest.setEventType(EventType.DEVICE);
        commonDeleteRequest.setEventSubType(EventSubType.DELETE);
        commonDeleteRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        return commonDeleteRequest;
    }

    public static BulkDeviceRequest getBulkDeviceRequest() {
        BulkDeviceRequest bulkDeviceRequest = new BulkDeviceRequest();
        bulkDeviceRequest.setBulkDeviceInfoList(getBulkDeviceInfo());
        bulkDeviceRequest.setApiInContext(getApiInContext());
        return bulkDeviceRequest;
    }

    public static void prepareMockJwt() {
        Jwt mockJwt = mock(Jwt.class, withSettings().stubOnly());
        lenient().when(mockJwt.getClaims()).thenReturn(Map.of(
                "sid", "12345",
                "preferred_username", "test-user",
                "email", "test@example.com",
                "role", "admin",
                "principal", "test-principal"
        ));
        Authentication mockAuth = mock(Authentication.class, withSettings().stubOnly());
        lenient().when(mockAuth.getPrincipal()).thenReturn(mockJwt);
        SecurityContext mockSecurityContext = mock(SecurityContext.class, withSettings().stubOnly());
        lenient().when(mockSecurityContext.getAuthentication()).thenReturn(mockAuth);
        SecurityContextHolder.setContext(mockSecurityContext);
    }

    public static void prepareMockJwtForRoleBasedAccess() {
        ReflectionTestUtils.setField(GTMSCommonUtils.class, "clientReference", "test-client");
        Jwt mockJwt = mock(Jwt.class, withSettings().stubOnly());
        lenient().when(mockJwt.getClaims()).thenReturn(Map.of(
                "sid", "12345",
                "preferred_username", "test-user",
                "email", "test@example.com",
                "role", "admin",
                "principal", "test-principal"
        ));

        Authentication mockAuth = mock(Authentication.class, withSettings().stubOnly());
        lenient().when(mockAuth.getPrincipal()).thenReturn(mockJwt);

        SecurityContext mockSecurityContext = mock(SecurityContext.class, withSettings().stubOnly());
        lenient().when(mockSecurityContext.getAuthentication()).thenReturn(mockAuth);

        SecurityContextHolder.setContext(mockSecurityContext);
    }

    public static void prepareMockJwtForMerchant(UUID merchantId) {
        ReflectionTestUtils.setField(GTMSCommonUtils.class, "clientReference", "test-client");
        Jwt mockJwt = mock(Jwt.class, withSettings().stubOnly());
        Map<String, Object> claims = new HashMap<>();
        claims.put("sid", "12345");
        claims.put("preferred_username", "test-merchant-name");
        claims.put("mid", merchantId.toString());
        claims.put("email", "merchant@example.com");
        Map<String, Object> resourceAccess = Map.of("test-client", Map.of("roles", List.of("MERCHANT")));
        claims.put("resource_access", resourceAccess);
        lenient().when(mockJwt.getClaims()).thenReturn(claims);
        lenient().when(mockJwt.getClaimAsMap("resource_access")).thenReturn(resourceAccess);

        Authentication mockAuth = mock(Authentication.class, withSettings().stubOnly());
        lenient().when(mockAuth.getPrincipal()).thenReturn(mockJwt);

        SecurityContext mockSecurityContext = mock(SecurityContext.class, withSettings().stubOnly());
        lenient().when(mockSecurityContext.getAuthentication()).thenReturn(mockAuth);

        SecurityContextHolder.setContext(mockSecurityContext);
    }

    public static BulkDeviceBlockRequest getBulkDeviceBlockRequest(){
        BulkDeviceBlockRequest bulkDeviceBlockRequest = new BulkDeviceBlockRequest(getSerialNumbersInfos(), "true");
        bulkDeviceBlockRequest.setApiInContext(getApiInContext());
        return bulkDeviceBlockRequest;
    }

    public static PushFcmAccessTokenRequest getPushFcmAccessTokenRequest() {
        PushFcmAccessTokenRequest request = new PushFcmAccessTokenRequest();
        request.setApiInContext(getApiInContext());
        request.setFcmAccessToken("test-fcm-access-token");
        request.setSerialNumber("test-serial-number");
        return request;
    }

    public static CommonDeviceListRequest getCommonDeviceListRequest(){
        CommonDeviceListRequest request = CommonDeviceListRequest.builder()
                .serialNumbersInfo(getSerialNumbersInfos())
                .eventType(EventType.DEVICE)
                .eventSubType(EventSubType.DELETE)
                .build();
        request.setApiInContext(getApiInContext());
        return request;
    }

    // acquirer

    public static AcquirerTnxResponse getAcquirerResponse(Object request) {
        AcquirerTnxResponse acquirerTnxResponse = new AcquirerTnxResponse();
        acquirerTnxResponse.setOutputData(request);
        acquirerTnxResponse.setApiOutContext(getApiOutContext());
        return acquirerTnxResponse;
    }

    public static BulkTxnAcquirerRequest getBulkAcquirerRequest() {
        BulkTxnAcquirerInfo bulkTxnAcquirerInfo = BulkTxnAcquirerInfo.builder()
                .ppName("Test PP Name")
                .ppBaseUrl("http://example.com")
                .ppId("12345")
                .ppMwRequesterId("Requester123")
                .serviceDataProtocol("HTTP")
                .serviceAuthType("OAuth")
                .serviceAuthEnabled(true)
                .connectivityType("WiFi")
                .pinTransRequired(1)
                .dataEncRequired(1)
                .macCheckRequired(1)
                .address("123 Test Street")
                .city("Test City")
                .state("Test State")
                .country("Test Country")
                .pinCode("123456")
                .rowNo("1")
                .failedReason("No failure")
                .build();

        BulkTxnAcquirerInfo bulkTxnAcquirerInfo1 = BulkTxnAcquirerInfo.builder()
                .ppName("Test PP Name 1")
                .ppBaseUrl("http://example.com")
                .ppId("123")
                .ppMwRequesterId("Requester123")
                .serviceDataProtocol("HTTP")
                .serviceAuthType("OAuth")
                .serviceAuthEnabled(true)
                .connectivityType("WiFi")
                .pinTransRequired(1)
                .dataEncRequired(1)
                .macCheckRequired(1)
                .address("123 Test Street")
                .city("Test City")
                .state("Test State")
                .country("Test Country")
                .pinCode("123456")
                .rowNo("1")
                .failedReason("No failure")
                .build();
        BulkTxnAcquirerRequest bulkTxnAcquirerRequest = new BulkTxnAcquirerRequest();
        bulkTxnAcquirerRequest.setApiInContext(getApiInContext());
        bulkTxnAcquirerRequest.setBulkTxnAcquirerInfos(List.of(bulkTxnAcquirerInfo, bulkTxnAcquirerInfo1));
        return bulkTxnAcquirerRequest;
    }

    public static AcquirerTnxRequest getAcquirerTxnRequest() {
        AcquirerTnxRequest acquirerTxnRequest = new AcquirerTnxRequest();
        acquirerTxnRequest.setApiInContext(getApiInContext());
        acquirerTxnRequest.setAcquirerTnXInfo(getAcquirerTnXInfo());
        acquirerTxnRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        return acquirerTxnRequest;
    }

    public static ActualTxnAcquirerRequest getActualTxnAcquirerRequest(){
        return ActualTxnAcquirerRequest
                .builder()
                .pinTransRequired(123)
                .ppMwRequesterId("ppMw")
                .updatedBy("me")
                .ppName("pp")
                .build();
    }

    public static AcquirerTnXInfo getAcquirerTnXInfo() {
        return AcquirerTnXInfo
                .builder()
                .ppName("Test Name")
                .ppId("123456")
                .ppBaseUrl("http://example.com")
                .serviceDataProtocol("HTTP")
                .serviceAuthType("OAuth")
                .connectivityType("WiFi")
                .pinTransRequired(1)
                .dataEncRequired(1)
                .macCheckRequired(1)
                .build();
    }

    public static BulkTxnAcquirerResponse getBulkAcquirerResponse(Object request) {
        BulkTxnAcquirerResponse acquirerTnxResponse = new BulkTxnAcquirerResponse();
        acquirerTnxResponse.setBulkTxnAcquirerResponseData(request);
        acquirerTnxResponse.setApiOutContext(getApiOutContext());
        return acquirerTnxResponse;
    }

    public static AcquirerTnxDetails getAcquirerTnxDetails(){
        AcquirerTnxDetails acquirerTnxDetails = new AcquirerTnxDetails();
        acquirerTnxDetails.setPpName("Ppname");
        acquirerTnxDetails.setStatus("A");
        acquirerTnxDetails.setId(UUID.randomUUID());
        return acquirerTnxDetails;
    }

    // heartbeat
    public static HeartBeatResponse getHeartBeatResponse(Object request) {
        HeartBeatResponse heartBeatResponse = new HeartBeatResponse();
        heartBeatResponse.setResponseData(request);
        heartBeatResponse.setApiOutContext(getApiOutContext());
        return heartBeatResponse;
    }

    public static HeartBeatDetails getHeartBeatDetails() {
        HeartBeatDetails heartBeatDetails = new HeartBeatDetails();
        heartBeatDetails.setId(UUID.randomUUID());
        heartBeatDetails.setSerialNumber("12345");
        heartBeatDetails.setDeviceStatus(StatusType.ACTIVE);
        heartBeatDetails.setIsDeleted(false);
        heartBeatDetails.setCreatedTs(Timestamp.from(Instant.now()));
        heartBeatDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        heartBeatDetails.setCreatedBy("TestUser");
        heartBeatDetails.setUpdatedBy("TestUser");
        heartBeatDetails.setBatteryStatus(100);
        heartBeatDetails.setLatitude("TestLatitude");
        heartBeatDetails.setLongitude("TestLongitude");
        heartBeatDetails.setTapCount(10L);
        heartBeatDetails.setOsVersion("TestOSVersion");
        heartBeatDetails.setInsertCount(5L);
        heartBeatDetails.setSwipeCount(3L);
        heartBeatDetails.setSimCardSerialNumber("TestSimCardSerialNumber");
        heartBeatDetails.setSimCardNetworkOperator("TestSimCardNetworkOperator");
        return heartBeatDetails;
    }

    // Scheduled Parameter

    public static List<ScheduledParameterDetails> getScheduledParameterDetailsList(ScheduleStatus scheduleStatus)
    {
        ScheduledParameterDetails scheduledParameterDetails = new ScheduledParameterDetails();
        scheduledParameterDetails.setIsDeleted(false);
        scheduledParameterDetails.setParameterInfo("akmskm");
        scheduledParameterDetails.setStatus(scheduleStatus);
        scheduledParameterDetails.setValidFrom(String.valueOf(LocalDateTime.now().minusDays(2).format(FORMATTER)));
        scheduledParameterDetails.setValidUpTo(String.valueOf(LocalDateTime.now().minusDays(1).format(FORMATTER)));
        ScheduledParameterDetails parameterDetails = new ScheduledParameterDetails();
        parameterDetails.setIsDeleted(false);
        parameterDetails.setParameterInfo("akmskm");
        parameterDetails.setStatus(scheduleStatus);
        parameterDetails.setValidFrom(String.valueOf(LocalDateTime.now().minusDays(1).format(FORMATTER)));
        parameterDetails.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)));
        List<ScheduledParameterDetails> scheduledParameterDetailsList = new ArrayList<>();
        scheduledParameterDetailsList.add(scheduledParameterDetails);
        scheduledParameterDetailsList.add(parameterDetails);
        return scheduledParameterDetailsList;
    }

    public static ScheduledParameterRequest getScheduledParameterRequest(){
        ScheduledParameterRequest scheduledParameterRequest = new ScheduledParameterRequest();
        scheduledParameterRequest.setValidFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)));
        scheduledParameterRequest.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)));
        scheduledParameterRequest.setParameterInfo("info");
        scheduledParameterRequest.setStatus(ScheduleStatus.ACTIVE);
        scheduledParameterRequest.setApiInContext(getApiInContext());
        scheduledParameterRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        scheduledParameterRequest.setEventSubType(EventSubType.UPDATE);
        return scheduledParameterRequest;
    }

    public static ScheduledParameterInfo createScheduledParameterInfo() {
        ScheduledParameterInfo scheduledParameterInfo = new ScheduledParameterInfo();
        scheduledParameterInfo.setMerchantId("ac1f2eba-97bf-131a-8197-d4b6f0bb031f");
        scheduledParameterInfo.setValidFrom(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)));
        scheduledParameterInfo.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(3).format(FORMATTER)));
        scheduledParameterInfo.setStoreId(String.valueOf(UUID.randomUUID()));
        scheduledParameterInfo.setTaskType("taskType");
        scheduledParameterInfo.setBulkScheduleParameterInfo(getBulkScheduleParameterInfo());
        scheduledParameterInfo.setStatus(ScheduleStatus.CREATED);
        return scheduledParameterInfo;
    }

    private static List<BulkScheduleParameterInfo> getBulkScheduleParameterInfo() {
        return List.of(
                new BulkScheduleParameterInfo("123456", "info", "test-reason"),
                new BulkScheduleParameterInfo("123456", "info", "test-reason")
        );
    }

    public static List<SerialNumbersInfo> getSerialNumbersInfos() {
        return List.of(
                new SerialNumbersInfo("123456", "test-reason"),
                new SerialNumbersInfo("126987", "test-reason2")
        );
    }

    public static List<BulkIdsInfo> getBulkIdsInfo(){
        return List.of(
                new BulkIdsInfo("c0a80166-9a52-173f-819a-52d433d68889", ""),
                new BulkIdsInfo("c0a80166-9a52-173f-819a-52d433d68888", "")
        );
    }

    public static DeleteScheduledParameterRequest getDeleteScheduledParameterRequest(){
        DeleteScheduledParameterRequest deleteScheduledParameterRequest = new DeleteScheduledParameterRequest();
        deleteScheduledParameterRequest.setApiInContext(getApiInContext());
        deleteScheduledParameterRequest.setScheduledParameterIds(getBulkIdsInfo());
        deleteScheduledParameterRequest.setEventType(EventType.SCHEDULE);
        deleteScheduledParameterRequest.setEventSubType(EventSubType.DELETE);
        return deleteScheduledParameterRequest;
    }

    public static GetBySerialNumberRequest getGetBySerialNumberRequest(){
        GetBySerialNumberRequest request = new GetBySerialNumberRequest("test-serial-number");
        request.setApiInContext(getApiInContext());
        return request;
    }

    // Model
    public static ModelRequest getModelRequest(){
        ModelRequest modelRequest = new ModelRequest();
        modelRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        modelRequest.setApiInContext(getApiInContext());
        modelRequest.setDescription("description");
        modelRequest.setName("name");
        modelRequest.setEventType(EventType.MODEL);
        modelRequest.setEventSubType(EventSubType.UPDATE);
        return modelRequest;
    }

    public static ModelDetails getModelDetails(){
        ModelDetails modelDetails = new ModelDetails();
        modelDetails.setId(UUID.randomUUID());
        modelDetails.setName("Test-model-name");
        modelDetails.setOem("oem");
        modelDetails.setDescription("description");
        return modelDetails;
    }

    // Merchant
    public static MerchantCreateRequest getMerchantCreateRequest() {
        MerchantCreateRequest merchantCreateRequest = new MerchantCreateRequest();
        merchantCreateRequest.setMerchantInfo(getMerchantInfo());
        merchantCreateRequest.setApiInContext(getApiInContext());
        merchantCreateRequest.setEventType(EventType.MERCHANT);
        merchantCreateRequest.setEventSubType(EventSubType.CREATE);
        return merchantCreateRequest;
    }

    public static MerchantUpdateRequest getMerchantUpdateRequest() {
        MerchantUpdateRequest merchantUpdateRequest = new MerchantUpdateRequest();
        merchantUpdateRequest.setApiInContext(getApiInContext());
        merchantUpdateRequest.setEventType(EventType.MERCHANT);
        merchantUpdateRequest.setEventSubType(EventSubType.CREATE);
        merchantUpdateRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        return merchantUpdateRequest;
    }

    public static MerchantDetails getMerchantDetails(){
        return MerchantDetails
                .builder()
                .id(UUID.randomUUID())
                .name("test-merchant-name")
                .merchantGivenId("123321")
                .status(StatusType.ACTIVE)
                .maxDeviceCount(10)
                .currentDeviceCount(10)
                .maxRkiCount(10)
                .currentRkiCount(10)
                .createdBy("testing Person")
                .createdTs(Timestamp.from(Instant.now()))
                .updatedBy("testing person")
                .updatedTs(Timestamp.from(Instant.now()))
                .isDeleted(Boolean.FALSE)
                .build();
    }

    private static MerchantInfo getMerchantInfo() {
        return MerchantInfo
                .builder()
                .name("Test Merchant Info")
                .contactName("Test Contact Name")
                .merchantStatus(StatusType.ACTIVE)
                .phone("89898989898")
                .merchantGivenId("123451234512345")
                .email("test@test.com")
                .maxDeviceCount("10")
                .maxRkiCount("10")
                .isOtpRequired("false")
                .build();
    }

    public static BulkMerchantRequest getBulkMerchantRequest() {
        BulkMerchantRequest bulkMerchantRequest = new BulkMerchantRequest();
        bulkMerchantRequest.setApiInContext(getApiInContext());
        bulkMerchantRequest.setBulkMerchantInfoList(getBulkMerchantInfo());
        return bulkMerchantRequest;
    }

    public static List<BulkMerchantInfo> getBulkMerchantInfo() {
        return List
                .of(BulkMerchantInfo
                                .builder()
                                .name("Merchant")
                                .contactName("Test Contact Name")
                                .phone("89898989898")
                                .merchantGivenId("123451234512345")
                                .email("test@test.com")
                                .failedReason("")
                                .rowNo("1")
                                .maxDeviceCount("10")
                                .maxRkiCount("10")
                                .isOtpRequired("true")
                                .build(),
                        BulkMerchantInfo
                                .builder()
                                .name("Test-Merchant-Info")
                                .contactName("Test Contact Name")
                                .phone("89898989898")
                                .merchantGivenId("123451234512346")
                                .email("test@test.com")
                                .maxDeviceCount("10")
                                .maxRkiCount("10")
                                .isOtpRequired("false")
                                .failedReason("")
                                .rowNo("2")
                                .build());
    }

    public static UpdateMerchantStatusRequest getUpdateMerchantStatusRequest(){
        return UpdateMerchantStatusRequest
                .builder()
                .gtmsCommonRequest(getGtmsCommonRequest())
                .isActive("true")
                .build();
    }

    public static PushUpdateToAllMerchantsRequest getPushUpdateToAllMerchantsRequest(){
        return PushUpdateToAllMerchantsRequest
                .builder()
                .subject("test-subject")
                .body("test-body")
                .validFromDate(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)))
                .validUpToDate(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)))
                .build();
    }

    // Store

    public static StoreDetails getStoreDetails(){
        return StoreDetails.builder()
                .id(UUID.randomUUID())
                .name("Test-store-name")
                .merchantId(UUID.fromString("ac1f2eba-97bf-131a-8197-d4b6f0bb031f"))
                .maxDeviceCount(10)
                .currentDeviceCount(5)
                .isDeleted(false)
                .build();
    }

    //    parameters service
    public static ParameterRequest getParameterRequest() {
        ParameterRequest parameterRequest = new ParameterRequest();
        parameterRequest.setParameterInformation("info");
        parameterRequest.setApiInContext(getApiInContext());
        parameterRequest.setEventType(EventType.PARAMETER);
        parameterRequest.setEventSubType(EventSubType.UPDATE);
        parameterRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        return parameterRequest;
    }

    public static ParameterInfo getParameterInfo() {
        return ParameterInfo
                .builder()
                .parameterInformation("Test Parameter Info")
                .merchantId(String.valueOf(UUID.randomUUID()))
                .build();
    }

    //configFiles
    public static ConfigFilesResponse getConfigFilesResponse(Object outputData){
        ConfigFilesResponse response = new ConfigFilesResponse();
        response.setOutputData(outputData);
        response.setApiOutContext(getApiOutContext());
        return response;
    }

    public static ConfigFiles getConfigFiles(){
        return ConfigFiles
                .builder()
                .id(getGtmsCommonRequest().getId())
                .configInfo("information")
                .merchantId(UUID.randomUUID())
                .createdBy("testing Person")
                .createdTs(Timestamp.from(Instant.now()))
                .updatedBy("testing person")
                .updatedTs(Timestamp.from(Instant.now()))
                .isDeleted(Boolean.FALSE)
                .build();
    }

    public static ConfigFilesUpdateRequest getConfigFilesUpdateRequest(){
        ConfigFilesUpdateRequest configFilesUpdateRequest = new ConfigFilesUpdateRequest();
        configFilesUpdateRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        configFilesUpdateRequest.setApiInContext(getApiInContext());
        configFilesUpdateRequest.setConfigInfo("information");
        configFilesUpdateRequest.setEventType(EventType.CONFIGFILES);
        configFilesUpdateRequest.setEventSubType(EventSubType.UPDATE);
        return configFilesUpdateRequest;
    }

    public static ConfigFilesCreateRequest getConfigFilesCreateRequest(){
        ConfigFilesCreateRequest configFilesCreateRequest = new ConfigFilesCreateRequest();
        configFilesCreateRequest.setApiInContext(getApiInContext());
        configFilesCreateRequest.setConfigFilesInfo(ConfigFilesInfo
                .builder()
                .merchantId(String.valueOf(UUID.randomUUID()))
                .configInfo("information")
                .build());
        configFilesCreateRequest.setEventType(EventType.CONFIGFILES);
        configFilesCreateRequest.setEventSubType(EventSubType.CREATE);
        return configFilesCreateRequest;
    }

    // schedule config files

    public static ScheduleConfigFilesCreateRequest getScheduleConfigFilesCreateRequest(){
        ScheduleConfigFilesCreateRequest request = new ScheduleConfigFilesCreateRequest();
        request.setApiInContext(getApiInContext());
        request.setScheduleConfigFilesInfo(ScheduleConfigFilesInfo
                .builder()
                .merchantId("ac1f2eba-97bf-131a-8197-d4b6f0bb031f")
                .storeId(String.valueOf(UUID.randomUUID()))
                .serialNumbersInfo(getSerialNumbersInfos())
                .validFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)))
                .validUpTo(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)))
                .status(ScheduleConfigFilesStatus.CREATED)
                .build());
        request.setEventType(EventType.SCHEDULECONFIGFILES);
        request.setEventSubType(EventSubType.CREATE);
        return request;
    }

    public static ScheduleConfigFilesResponse getScheduleConfigFilesResponse(Object outputData){
        ScheduleConfigFilesResponse response = new ScheduleConfigFilesResponse();
        response.setApiOutContext(getApiOutContext());
        response.setOutputData(outputData);
        return response;
    }

    public static ScheduleConfigFiles getScheduleConfigFiles(){
        UUID id = UUID.randomUUID();
        return ScheduleConfigFiles
                .builder()
                .id(UUID.randomUUID())
                .merchantId(id)
                .storeId(id)
                .serialNumber("12345678")
                .scheduleConfigInfo("info")
                .validFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)))
                .validUpTo(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)))
                .status(ScheduleConfigFilesStatus.CREATED)
                .isDeleted(Boolean.FALSE)
                .createdBy("testing Person")
                .createdTs(Timestamp.from(Instant.now()))
                .updatedBy("testing person")
                .updatedTs(Timestamp.from(Instant.now()))
                .build();
    }

    public static List<ScheduleConfigFiles> getScheduleConfigFilesList(){

        ScheduleConfigFiles scheduleConfigFiles1 = getScheduleConfigFiles();
        scheduleConfigFiles1.setStatus(ScheduleConfigFilesStatus.ACTIVE);
        scheduleConfigFiles1.setValidFrom(String.valueOf(LocalDateTime.now().minusDays(2).format(FORMATTER)));
        scheduleConfigFiles1.setValidUpTo(String.valueOf(LocalDateTime.now().minusDays(1).format(FORMATTER)));

        ScheduleConfigFiles scheduleConfigFiles2 = getScheduleConfigFiles();
        scheduleConfigFiles2.setStatus(ScheduleConfigFilesStatus.CREATED);
        scheduleConfigFiles2.setValidFrom(String.valueOf(LocalDateTime.now().minusDays(1).format(FORMATTER)));
        scheduleConfigFiles2.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)));

        return List.of(scheduleConfigFiles1, scheduleConfigFiles2);
    }


    public static ScheduleConfigFilesUpdateRequest getScheduleConfigFilesUpdateRequest(){
        ScheduleConfigFilesUpdateRequest request = new ScheduleConfigFilesUpdateRequest();
        request.setApiInContext(getApiInContext());
        request.setGtmsCommonRequest(getGtmsCommonRequest());
        request.setScheduleConfigInfo("information");
        request.setValidFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)));
        request.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)));
        request.setStatus(ScheduleConfigFilesStatus.CREATED);
        request.setEventType(EventType.SCHEDULECONFIGFILES);
        request.setEventSubType(EventSubType.UPDATE);
        return request;
    }

    public static ScheduleConfigFilesDeleteRequest getScheduleConfigFilesDeleteRequest(){
        ScheduleConfigFilesDeleteRequest request = new ScheduleConfigFilesDeleteRequest();
        request.setApiInContext(getApiInContext());
        request.setScheduleConfigFilesIds(getBulkIdsInfo());
        request.setEventType(EventType.SCHEDULECONFIGFILES);
        request.setEventSubType(EventSubType.DELETE);
        return request;
    }

    // pos logs
    public static PosLogsCreateRequest getPosLogsCreateRequest(){
        PosLogsCreateRequest request = PosLogsCreateRequest
                .builder()
                .serialNumber("123456")
                .tid("12423")
                .mid("123321")
                .logInformation("test_log_information")
                .build();
        request.setApiInContext(getApiInContext());
        return request;
    }

    public static PosLogs getPosLogs(){
        return PosLogs
                .builder()
                .id(UUID.randomUUID())
                .serialNumber("123456")
                .tid("987651")
                .mid("234512")
                .logInformation("test_log_information")
                .isDeleted(Boolean.FALSE)
                .createdBy("testing Person")
                .createdTs(Timestamp.from(Instant.now()))
                .updatedBy("testing person")
                .updatedTs(Timestamp.from(Instant.now()))
                .build();
    }

    public static PosLogsResponse getPosLogsResponse(Object output){
        PosLogsResponse response = new PosLogsResponse();
        response.setApiOutContext(getApiOutContext());
        response.setOutputData(output);
        return response;
    }

    public static PosLogsGetBySerialNumberRequest getPosLogsGetBySerialNumberRequest(){
        PosLogsGetBySerialNumberRequest request = new PosLogsGetBySerialNumberRequest("123456");
        request.setApiInContext(getApiInContext());
        return request;
    }

    // reports

    public static ReportRequest getReportRequest() {
        ReportRequest reportRequest = new ReportRequest();
        reportRequest.setApiInContext(getApiInContext());
        reportRequest.setReportInfo(ReportInfo
                .builder()
                .validFrom("2025-03-01-00-00")
                .validUpTo("2100-03-01-00-00")
                .serialNumber("12123123131")
                .build()
        );
        reportRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        return reportRequest;
    }

    public static Changeset getChangeset() {
        Set<KeyBeforeAfter> keyBeforeAfter = Set.of(
                KeyBeforeAfter
                        .builder()
                        .key("serialNumber")
                        .after("test-after")
                        .before("test-before")
                        .build(),
                KeyBeforeAfter
                        .builder()
                        .key("updatedTs")
                        .after("test-after1")
                        .before("test-before1")
                        .build(),
                KeyBeforeAfter
                        .builder()
                        .key("modelName")
                        .after("test-after1")
                        .before("test-before1")
                        .build(),
                KeyBeforeAfter
                        .builder()
                        .key("storeName")
                        .after("test-after1")
                        .before("test-before1")
                        .build(),
                KeyBeforeAfter
                        .builder()
                        .key("merchantName")
                        .after("test-after1")
                        .before("test-before1")
                        .build()
        );
        return new Changeset(
                Set.of(),
                Set.of(),
                keyBeforeAfter
        );
    }

    public static GetReportBySerialNumberRequest prepareGetReportBySerialNumberRequest(){
        GetReportBySerialNumberRequest request = new GetReportBySerialNumberRequest();
        request.setApiInContext(getApiInContext());
        request.setSerialNumber("12123123131");
        return request;
    }

    //packageFiles
    public static PackageFilesResponse getPackageFilesResponse(Object outputData){
        PackageFilesResponse response = new PackageFilesResponse();
        response.setOutputData(outputData);
        response.setApiOutContext(getApiOutContext());
        return response;
    }

    public static PackageFiles getPackageFiles(){
        return PackageFiles
                .builder()
                .id(getGtmsCommonRequest().getId())
                .fileType(FileType.BANNER_AD)
                .listOfFilesData(List.of("{\"fileId\":\"ac5f2eba-97bf-171a-8197-d4b6f0bb031f\",\"sha256\":\"test-hash\",\"fileUrl\":\"url1\"}"))
                .filesDataList(List.of())
                .merchantId(UUID.randomUUID())
                .createdBy("testing Person")
                .createdTs(Timestamp.from(Instant.now()))
                .updatedBy("testing person")
                .updatedTs(Timestamp.from(Instant.now()))
                .isDeleted(Boolean.FALSE)
                .build();
    }

    public static PackageFilesUpdateRequest getPackageFilesUpdateRequest(){
        PackageFilesUpdateRequest packageFilesUpdateRequest = new PackageFilesUpdateRequest();
        packageFilesUpdateRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        packageFilesUpdateRequest.setApiInContext(getApiInContext());
        packageFilesUpdateRequest.setEventType(EventType.PACKAGEFILES);
        packageFilesUpdateRequest.setEventSubType(EventSubType.UPDATE);
        return packageFilesUpdateRequest;
    }

    public static PackageFilesIndividualDeleteRequest getPackageFilesIndividualDeleteRequest(){
        PackageFilesIndividualDeleteRequest request = new PackageFilesIndividualDeleteRequest();
        request.setApiInContext(getApiInContext());
        request.setPackageFilesId("ac1f2eba-89ab-131a-8197-d4b6f0bb031f");
        request.setFilesInfoList(List.of(getFilesInfo()));
        return request;
    }

    private static FilesInfo getFilesInfo() {
        FilesInfo filesInfo = new FilesInfo();
        filesInfo.setFileId("ac1f2eba-89gb-213s-8197-d4b6f0bb031f");
        filesInfo.setFileName("test-file-name");
        return filesInfo;
    }

    public static PackageFilesCreateRequest getPackageFilesCreateRequest(){
        PackageFilesCreateRequest packageFilesCreateRequest = new PackageFilesCreateRequest();
        packageFilesCreateRequest.setApiInContext(getApiInContext());
        packageFilesCreateRequest.setPackageFilesInfo(PackageFilesInfo
                .builder()
                .merchantId(String.valueOf(UUID.randomUUID()))
                .fileType(FileType.BANNER_AD)
                .build());
        packageFilesCreateRequest.setEventType(EventType.PACKAGEFILES);
        packageFilesCreateRequest.setEventSubType(EventSubType.CREATE);
        return packageFilesCreateRequest;
    }

    // schedule package files

    public static SchedulePackageFilesCreateRequest getSchedulePackageFilesCreateRequest(){
        SchedulePackageFilesCreateRequest request = new SchedulePackageFilesCreateRequest();
        request.setApiInContext(getApiInContext());
        request.setSchedulePackageFilesInfo(SchedulePackageFilesInfo
                .builder()
                .merchantId("ac1f2eba-97bf-131a-8197-d4b6f0bb031f")
                .storeId(String.valueOf(UUID.randomUUID()))
                .serialNumbersInfo(getSerialNumbersInfos())
                .fileType(FileType.BANNER_AD)
                .installationType(InstallationType.MANUAL)
                .listOfFilesId(List.of("ac5f2eba-97bf-171a-8197-d4b6f0bb031f"))
                .validFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)))
                .validUpTo(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)))
                .status(SchedulePackageFilesStatus.CREATED)
                .build());
        request.setEventType(EventType.SCHEDULEPACKAGEFILES);
        request.setEventSubType(EventSubType.CREATE);
        return request;
    }

    public static SchedulePackageFilesResponse getSchedulePackageFilesResponse(Object outputData){
        SchedulePackageFilesResponse response = new SchedulePackageFilesResponse();
        response.setApiOutContext(getApiOutContext());
        response.setOutputData(outputData);
        return response;
    }

    public static SchedulePackageFiles getSchedulePackageFiles(){
        UUID id = UUID.randomUUID();
        return SchedulePackageFiles
                .builder()
                .id(UUID.fromString("ac1f2eba-97bf-131a-8197-d4b9f0bb031f"))
                .merchantId(id)
                .storeId(id)
                .serialNumber("12345678")
                .fileType(FileType.BANNER_AD)
                .installationType(InstallationType.MANUAL)
                .listOfFilesData(List.of("{\"fileId\":\"ac5f2eba-97bf-171a-8197-d4b6f0bb031f\",\"sha256\":\"test-hash\",\"fileUrl\":\"url1\"}"))
                .filesDataList(List.of())
                .validFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)))
                .validUpTo(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)))
                .status(SchedulePackageFilesStatus.CREATED)
                .isDeleted(Boolean.FALSE)
                .createdBy("testing Person")
                .createdTs(Timestamp.from(Instant.now()))
                .updatedBy("testing person")
                .updatedTs(Timestamp.from(Instant.now()))
                .build();
    }

    public static List<SchedulePackageFiles> getSchedulePackageFilesList(){

        SchedulePackageFiles schedulePackageFiles1 = getSchedulePackageFiles();
        schedulePackageFiles1.setStatus(SchedulePackageFilesStatus.ACTIVE);
        schedulePackageFiles1.setValidFrom(String.valueOf(LocalDateTime.now().minusDays(2).format(FORMATTER)));
        schedulePackageFiles1.setValidUpTo(String.valueOf(LocalDateTime.now().minusDays(1).format(FORMATTER)));

        SchedulePackageFiles schedulePackageFiles2 = getSchedulePackageFiles();
        schedulePackageFiles2.setStatus(SchedulePackageFilesStatus.CREATED);
        schedulePackageFiles2.setValidFrom(String.valueOf(LocalDateTime.now().minusDays(1).format(FORMATTER)));
        schedulePackageFiles2.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)));

        return List.of(schedulePackageFiles1, schedulePackageFiles2);
    }


    public static SchedulePackageFilesUpdateRequest getSchedulePackageFilesUpdateRequest(){
        SchedulePackageFilesUpdateRequest request = new SchedulePackageFilesUpdateRequest();
        request.setFileType(FileType.BANNER_AD);
        request.setApiInContext(getApiInContext());
        request.setGtmsCommonRequest(getGtmsCommonRequest());
        request.setValidFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)));
        request.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)));
        request.setInstallationType(InstallationType.NONE);
        request.setListOfFilesId(List.of("ac5f2eba-97bf-171a-8197-d4b6f0bb031f"));
        request.setStatus(SchedulePackageFilesStatus.CREATED);
        request.setEventType(EventType.SCHEDULEPACKAGEFILES);
        request.setEventSubType(EventSubType.UPDATE);
        return request;
    }

    public static SchedulePackageFilesDeleteRequest getSchedulePackageFilesDeleteRequest(){
        SchedulePackageFilesDeleteRequest request = new SchedulePackageFilesDeleteRequest();
        request.setApiInContext(getApiInContext());
        request.setSchedulePackageFilesIds(getBulkIdsInfo());
        request.setEventType(EventType.SCHEDULEPACKAGEFILES);
        request.setEventSubType(EventSubType.DELETE);
        return request;
    }

    public static List<MultipartFile> getListOfFiles(){
        List<MultipartFile> listOfFiles = new ArrayList<>();
        listOfFiles.add( new MockMultipartFile("file1", "image.png", "image/png", "file-content".getBytes()));
        listOfFiles.add( new MockMultipartFile("file2", "video.mp4", "video/mp4", "file-content".getBytes()));
        return listOfFiles;
    }

    // Web logo

    public static WebLogoAddRequest getWebLogoAddRequest(){
        WebLogoAddRequest request = WebLogoAddRequest
                .builder()
                .headerBackground("test-header-background-colour")
                .headerTextColour("test-header-text-colour")
                .footerBackground("test-footer-background-colour")
                .footerTextColour("test-footer-text-colour")
                .build();
        request.setApiInContext(getApiInContext());
        return request;
    }

    public static WebLogoResponse getWebLogoResponse(Object outputData){
        WebLogoResponse response = new WebLogoResponse();
        response.setOutputData(outputData);
        response.setApiOutContext(getApiOutContext());
        return response;
    }

    public static WebLogoDetails getWebLogoDetails(){
        return WebLogoDetails
                .builder()
                .id(UUID.randomUUID())
                .headerBackground("test-header-background-colour")
                .headerTextColour("test-header-text-colour")
                .footerBackground("test-footer-background-colour")
                .footerTextColour("test-footer-text-colour")
                .isDeleted(Boolean.FALSE)
                .createdBy("testing Person")
                .createdTs(Timestamp.from(Instant.now()))
                .updatedBy("testing person")
                .updatedTs(Timestamp.from(Instant.now()))
                .build();
    }

    public static ScheduleRkiKeys getScheduleRkiKeys(){
        return ScheduleRkiKeys.builder()
                .id(UUID.randomUUID())
                .merchantId(UUID.fromString("ac1f2eba-97bf-131a-8197-d4b9f0bb041f"))
                .storeId(UUID.fromString("ac1f2eba-97bf-131a-8197-d4b9f0bb031f"))
                .serialNumber("9876523456")
                .rkiActionType(RKIActionType.ROTATE)
                .status(ScheduleStatus.ACTIVE)
                .validFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)))
                .validUpTo(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)))
                .isDeleted(Boolean.FALSE)
                .createdBy("testing Person")
                .createdTs(Timestamp.from(Instant.now()))
                .updatedBy("testing person")
                .updatedTs(Timestamp.from(Instant.now()))
                .build();
    }

    public static CreateScheduledRkiRequest getCreateScheduledRkiRequest() {
        CreateScheduledRkiRequest request = CreateScheduledRkiRequest.builder()
                .scheduledRKIInfo(getScheduledRKIInfo())
                .eventType(EventType.SCHEDULERKIKEYS)
                .eventSubType(EventSubType.CREATE)
                .build();
        request.setApiInContext(getApiInContext());
        return request;
    }

    public static ScheduledRKIInfo getScheduledRKIInfo() {
        return ScheduledRKIInfo.builder()
                .merchantId("ac1f2eba-97bf-131a-8197-d4b6f0bb031f")
                .storeId("ac1f2eba-97bf-131a-8197-d4b9f0bb031f")
                .serialNumbersInfo(getSerialNumbersInfos())
                .rkiActionType(RKIActionType.ROTATE)
                .status(ScheduleStatus.ACTIVE)
                .validFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)))
                .validUpTo(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)))
                .build();
    }

    public static ScheduleRkiResponse getScheduleRkiResponse(Object outputData){
        ScheduleRkiResponse response = new ScheduleRkiResponse();
        response.setOutputData(outputData);
        response.setApiOutContext(getApiOutContext());
        return response;
    }

    public static UpdateScheduledRkiRequest getUpdateScheduledRkiRequest(){
        UpdateScheduledRkiRequest request = UpdateScheduledRkiRequest.builder()
                .gtmsCommonRequest(getGtmsCommonRequest())
                .rkiActionType(RKIActionType.ROTATE)
                .status(ScheduleStatus.ACTIVE)
                .validFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)))
                .validUpTo(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)))
                .eventType(EventType.SCHEDULERKIKEYS)
                .eventSubType(EventSubType.UPDATE)
                .build();
        request.setApiInContext(getApiInContext());
        return  request;
    }

    public static DeleteScheduledRkiRequest getDeleteScheduledRkiRequest(){
        DeleteScheduledRkiRequest request = new DeleteScheduledRkiRequest();
        request.setApiInContext(getApiInContext());
        request.setScheduledRkiIds(getBulkIdsInfo());
        request.setEventType(EventType.SCHEDULERKIKEYS);
        request.setEventSubType(EventSubType.DELETE);
        return request;
    }

    public static GetScheduledRKIRequest getGetScheduledRKIRequest(){
        GetScheduledRKIRequest request = new GetScheduledRKIRequest();
        request.setApiInContext(getApiInContext());
        request.setGtmsCommonRequest(getGtmsCommonRequest());
        return request;
    }

    public static GetMerchantAssociatedScheduledRKIRequest getGetMerchantAssociatedScheduledRKIRequest(){
        GetMerchantAssociatedScheduledRKIRequest request = new GetMerchantAssociatedScheduledRKIRequest();
        request.setGtmsCommonRequest(getGtmsCommonRequest());
        request.setApiInContext(getApiInContext());
        return request;
    }

    public static GetStoreAssociatedScheduledRKIRequest getGetStoreAssociatedScheduledRKIRequest(){
        GetStoreAssociatedScheduledRKIRequest request = new GetStoreAssociatedScheduledRKIRequest();
        request.setGtmsCommonRequest(getGtmsCommonRequest());
        request.setApiInContext(getApiInContext());
        return request;
    }

    public static RkiScheduleAckRequest getRkiScheduleAckRequest(){
        RkiScheduleAckRequest request = new RkiScheduleAckRequest();
        request.setSerialNumber("123456");
        request.setRkiActionType(INJECT);
        request.setStatus(ScheduleStatus.COMPLETED);
        request.setRkiAcknowledgement("message");
        request.setEventType(EventType.SCHEDULERKIKEYS);
        request.setEventSubType(EventSubType.UPDATE);
        request.setApiInContext(getApiInContext());
        request.setIsManual("true");
        return request;
    }

    public static List<ScheduleRkiKeys> getScheduleRkiKeysList(){

        ScheduleRkiKeys scheduleRkiKeys1 = getScheduleRkiKeys();
        scheduleRkiKeys1.setStatus(ScheduleStatus.ACTIVE);
        scheduleRkiKeys1.setValidFrom(String.valueOf(LocalDateTime.now().minusDays(2).format(FORMATTER)));
        scheduleRkiKeys1.setValidUpTo(String.valueOf(LocalDateTime.now().minusDays(1).format(FORMATTER)));

        ScheduleRkiKeys scheduleRkiKeys2 = getScheduleRkiKeys();
        scheduleRkiKeys2.setStatus(ScheduleStatus.CREATED);
        scheduleRkiKeys2.setValidFrom(String.valueOf(LocalDateTime.now().minusDays(1).format(FORMATTER)));
        scheduleRkiKeys2.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)));

        return List.of(scheduleRkiKeys1, scheduleRkiKeys2);
    }

    public static RkiKeysActionStatus getRkiKeysActionStatus(){
        return RkiKeysActionStatus.builder()
                .id(UUID.fromString("ac1f2eba-97bf-131a-8197-d4b9f0bb031f"))
                .serialNumber("12345678")
                .status(ScheduleStatus.COMPLETED)
                .rkiActionType(INJECT)
                .rkiAcknowledgement("message")
                .isDeleted(Boolean.FALSE)
                .createdBy("testing Person")
                .createdTs(Timestamp.from(Instant.now()))
                .updatedBy("testing person")
                .updatedTs(Timestamp.from(Instant.now()))
                .build();
    }

    public static MaxDeviceCountUpdateRequest getMaxDeviceCountUpdateRequest(){
        MaxDeviceCountUpdateRequest request = MaxDeviceCountUpdateRequest.builder()
                .moduleId("ac1f2eba-97bf-131a-8197-d4b9f0bb031f")
                .moduleType(ModuleType.MERCHANT)
                .requestedDeviceMaxCount("20")
                .build();
        request.setApiInContext(getApiInContext());
        return request;
    }

    public static CheckWhetherDeviceRequestExistRequest getCheckWhetherDeviceRequestExistRequest(){
        CheckWhetherDeviceRequestExistRequest request = CheckWhetherDeviceRequestExistRequest.builder()
                .moduleId("ac1f2eba-97bf-131a-8197-d4b9f0bb031f")
                .moduleType(ModuleType.MERCHANT)
                .build();
        request.setApiInContext(getApiInContext());
        return request;
    }

    public static CheckWhetherDeviceRequestExistRequest getCheckWhetherStoreDeviceRequestExistRequest(){
        CheckWhetherDeviceRequestExistRequest request = CheckWhetherDeviceRequestExistRequest.builder()
                .moduleId("ac1f2eba-97bf-131a-8197-d4b9f0bb031f")
                .moduleType(ModuleType.STORE)
                .build();
        request.setApiInContext(getApiInContext());
        return request;
    }

    public static MaxDeviceCountRequestResponse getMaxDeviceCountRequestResponse(Object outputData){
        MaxDeviceCountRequestResponse response = new MaxDeviceCountRequestResponse();
        response.setOutputData(outputData);
        response.setApiOutContext(getApiOutContext());
        return response;
    }

    public static UpdateStoreMaxDeviceCountRequest getUpdateStoreMaxDeviceCountRequest(){
        UpdateStoreMaxDeviceCountRequest request = UpdateStoreMaxDeviceCountRequest.builder()
                .bulkStoreIdsInfoList(getBulkStoreIdsInfoList())
                .eventSubType(EventSubType.UPDATE)
                .eventType(EventType.STORE)
                .build();
        request.setApiInContext(getApiInContext());
        return request;
    }

    private static List<BulkStoreIdsInfo> getBulkStoreIdsInfoList() {
        return List.of(BulkStoreIdsInfo.builder().id("ac1f2eba-97bf-131a-8197-d4b9f0bb831f").requestedDeviceMaxCount("8").build());
    }

    public static MaxDeviceCountRequestDetails getMaxDeviceCountRequestDetails(){
        return MaxDeviceCountRequestDetails.builder()
                .id(UUID.fromString("ac1f2eba-97bf-131a-8197-d4b9f0bb032f"))
                .moduleId(UUID.fromString("ac1f2eba-97bf-131a-8197-d4b9f0bb041f"))
                .moduleType(ModuleType.MERCHANT)
                .moduleName("name")
                .maxDeviceCountRequestStatus(MaxDeviceCountRequestStatus.PENDING)
                .currentDeviceMaxCount(10)
                .requestedDeviceMaxCount(12)
                .acknowledgement("test-message")
                .isDeleted(Boolean.FALSE)
                .createdBy("testing Person")
                .createdTs(Timestamp.from(Instant.now()))
                .updatedBy("testing person")
                .updatedTs(Timestamp.from(Instant.now()))
                .build();
    }

    public static ApproveOrRejectRequest getApproveOrRejectRequest(){
        ApproveOrRejectRequest request = ApproveOrRejectRequest.builder()
                .maxDeviceCountRequestId("ac1f2eba-97bf-131a-8197-d4b9f0bb941f")
                .isApproved("true")
                .acknowledgement("test-ack")
                .build();
        request.setApiInContext(getApiInContext());
        return request;
    }

    public static UserCreationResult getUserCreationResult(){
        return UserCreationResult.builder()
                .successfulUsers(getUserDataRequestList())
                .failedUsers(getUserDataRequestList())
                .build();
    }

    public static MaxRkiCountUpdateRequest getMaxRkiCountUpdateRequest(){
        MaxRkiCountUpdateRequest request = MaxRkiCountUpdateRequest.builder()
                .moduleId("ac1f2eba-97bf-131a-8197-d4b9f0bb031f")
                .moduleType(ModuleType.MERCHANT)
                .requestedRkiMaxCount("20")
                .build();
        request.setApiInContext(getApiInContext());
        return request;
    }

    public static MaxRkiCountRequestResponse getMaxRkiCountRequestResponse(Object outputData){
        MaxRkiCountRequestResponse response = new MaxRkiCountRequestResponse();
        response.setOutputData(outputData);
        response.setApiOutContext(getApiOutContext());
        return response;
    }

    public static MaxRkiCountRequestDetails getMaxRkiCountRequestDetails(){
        return MaxRkiCountRequestDetails.builder()
                .id(UUID.fromString("ac1f2eba-97bf-131a-8197-d4b9f0bb032f"))
                .moduleId(UUID.fromString("ac1f2eba-97bf-131a-8197-d4b9f0bb041f"))
                .moduleType(ModuleType.MERCHANT)
                .moduleName("name")
                .maxRkiCountRequestStatus(MaxDeviceCountRequestStatus.PENDING)
                .currentRkiMaxCount(10)
                .requestedRkiMaxCount(20)
                .acknowledgement("test-message")
                .isDeleted(Boolean.FALSE)
                .createdBy("testing Person")
                .createdTs(Timestamp.from(Instant.now()))
                .updatedBy("testing person")
                .updatedTs(Timestamp.from(Instant.now()))
                .build();
    }

    public static ApproveOrRejectRequestForRki getApproveOrRejectRequestForRki(){
        ApproveOrRejectRequestForRki request = ApproveOrRejectRequestForRki.builder()
                .maxRkiCountRequestId("ac1f2eba-97bf-131a-8197-d4b9f0bb941f")
                .isApproved("true")
                .acknowledgement("test-ack")
                .build();
        request.setApiInContext(getApiInContext());
        return request;
    }

    public static BulkJobStatus getBulkJobStatus() {
        return BulkJobStatus.builder()
                .jobId(UUID.randomUUID().toString())
                .bulkJobType(BulkJobType.DEVICE)
                .status("IN_PROGRESS")
                .total(10)
                .processed(5)
                .success(4)
                .failed(1)
                .percentage(50.0)
                .createdBy("test-user")
                .createdTs(Timestamp.from(Instant.now()))
                .build();
    }

    public static GetBulkJobStatusRequest getBulkJobStatusRequest() {
        GetBulkJobStatusRequest request = new GetBulkJobStatusRequest();
        request.setJobId(UUID.randomUUID().toString());
        request.setApiInContext(getApiInContext());
        return request;
    }

    public static BulkJobStatusResponse getBulkJobStatusResponse(BulkJobStatus bulkJobStatus) {
        BulkJobStatusResponse response = new BulkJobStatusResponse();
        response.setBulkJobStatus(bulkJobStatus);
        response.setApiOutContext(getApiOutContext());
        return response;
    }

    public static ScheduleDeviceActions getScheduleDeviceActions(){
        return ScheduleDeviceActions.builder()
                .id(UUID.randomUUID())
                .merchantId(UUID.fromString("ac1f2eba-97bf-131a-8197-d4b9f0bb041f"))
                .storeId(UUID.fromString("ac1f2eba-97bf-131a-8197-d4b9f0bb031f"))
                .serialNumber("9876523456")
                .deviceAction(DeviceAction.REBOOT)
                .status(ScheduleStatus.ACTIVE)
                .validFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)))
                .validUpTo(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)))
                .isDeleted(Boolean.FALSE)
                .createdBy("testing Person")
                .createdTs(Timestamp.from(Instant.now()))
                .updatedBy("testing person")
                .updatedTs(Timestamp.from(Instant.now()))
                .build();
    }

    public static ScheduleDeviceActionsCreateRequest getScheduleDeviceActionsCreateRequest() {
        ScheduleDeviceActionsCreateRequest request = ScheduleDeviceActionsCreateRequest.builder()
                .scheduledDeviceActionsInfo(getScheduledDeviceActionsInfo())
                .eventType(EventType.SCHEDULEDEVICEACTIONS)
                .eventSubType(EventSubType.CREATE)
                .build();
        request.setApiInContext(getApiInContext());
        return request;
    }

    public static ScheduledDeviceActionsInfo getScheduledDeviceActionsInfo() {
        return ScheduledDeviceActionsInfo.builder()
                .merchantId("ac1f2eba-97bf-131a-8197-d4b6f0bb031f")
                .storeId("ac1f2eba-97bf-131a-8197-d4b9f0bb031f")
                .serialNumbersInfo(getSerialNumbersInfos())
                .deviceAction(DeviceAction.REBOOT)
                .status(ScheduleStatus.ACTIVE)
                .validFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)))
                .validUpTo(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)))
                .build();
    }

    public static ScheduleDeviceActionsResponse getScheduleDeviceActionsResponse(Object outputData){
        ScheduleDeviceActionsResponse response = new ScheduleDeviceActionsResponse();
        response.setOutputData(outputData);
        response.setApiOutContext(getApiOutContext());
        return response;
    }

    public static ScheduleDeviceActionsUpdateRequest getScheduleDeviceActionsUpdateRequest(){
        ScheduleDeviceActionsUpdateRequest request = ScheduleDeviceActionsUpdateRequest.builder()
                .gtmsCommonRequest(getGtmsCommonRequest())
                .deviceAction(DeviceAction.REBOOT)
                .status(ScheduleStatus.ACTIVE)
                .validFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)))
                .validUpTo(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)))
                .eventType(EventType.SCHEDULEDEVICEACTIONS)
                .eventSubType(EventSubType.UPDATE)
                .build();
        request.setApiInContext(getApiInContext());
        return request;
    }

    public static ScheduleDeviceActionsDeleteRequest getScheduleDeviceActionsDeleteRequest(){
        ScheduleDeviceActionsDeleteRequest request = new ScheduleDeviceActionsDeleteRequest();
        request.setApiInContext(getApiInContext());
        request.setScheduledDeviceActionsIds(getBulkIdsInfo());
        request.setEventType(EventType.SCHEDULEDEVICEACTIONS);
        request.setEventSubType(EventSubType.DELETE);
        return request;
    }

    public static ScheduleDeviceActionsGetRequest getScheduleDeviceActionsGetRequest(){
        ScheduleDeviceActionsGetRequest request = new ScheduleDeviceActionsGetRequest();
        request.setApiInContext(getApiInContext());
        request.setGtmsCommonRequest(getGtmsCommonRequest());
        return request;
    }

    public static CommonScheduleAckRequest getCommonScheduleAckRequest(){
        CommonScheduleAckRequest request = new CommonScheduleAckRequest();
        request.setSerialNumber("123456");
        request.setEventType(EventType.SCHEDULEDEVICEACTIONS);
        request.setEventSubType(EventSubType.UPDATE);
        request.setApiInContext(getApiInContext());
        return request;
    }

    public static List<ScheduleDeviceActions> getScheduleDeviceActionsList(){
        ScheduleDeviceActions item1 = getScheduleDeviceActions();
        item1.setStatus(ScheduleStatus.ACTIVE);
        item1.setValidFrom(String.valueOf(LocalDateTime.now().minusDays(2).format(FORMATTER)));
        item1.setValidUpTo(String.valueOf(LocalDateTime.now().minusDays(1).format(FORMATTER)));

        ScheduleDeviceActions item2 = getScheduleDeviceActions();
        item2.setStatus(ScheduleStatus.CREATED);
        item2.setValidFrom(String.valueOf(LocalDateTime.now().minusDays(1).format(FORMATTER)));
        item2.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)));

        return List.of(item1, item2);
    }

}


