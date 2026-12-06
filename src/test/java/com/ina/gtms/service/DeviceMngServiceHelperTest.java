package com.ina.gtms.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ina.common.connector.ClientService;
import com.ina.common.connector.HttpConnectionManager;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.constants.GTMSCommonTestUtils;
import com.ina.gtms.model.acquirertnx.ActualTxnAcquirerRequest;
import com.ina.gtms.model.acquirertnx.ActualTxnObjectResponse;
import com.ina.gtms.model.bulkupdates.bulkdevice.BulkDeviceInfo;
import com.ina.gtms.model.bulkupdates.bulktxnacquirer.BulkTxnAcquirerInfo;
import com.ina.gtms.model.device.DeviceInfo;
import com.ina.gtms.model.device.DeviceSwapRequest;
import com.ina.gtms.model.device.DeviceTxnRequest;
import com.ina.gtms.model.authdevice.PosLoginResponse;
import com.ina.gtms.model.authdevice.UserLoginRequest;
import com.ina.gtms.utils.GTMSCommonUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;

import java.util.HashMap;
import java.util.Map;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getDeviceInfo;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.MockitoAnnotations.openMocks;
import static org.springframework.test.util.AssertionErrors.assertEquals;

@ExtendWith(MockitoExtension.class)
class DeviceMngServiceHelperTest {

    @Mock
    private HttpConnectionManager connectionManager;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private InaPayMessages inaPayMessages;

    @Mock
    private ClientService clientService;

    @InjectMocks
    private DeviceMngServiceHelper deviceMngServiceHelper;

    @BeforeEach
    void setUp() {
        openMocks(this);
        deviceMngServiceHelper = Mockito.spy(new DeviceMngServiceHelper(inaPayMessages, connectionManager, objectMapper));
    }

    @Test
    void testCallApiToSendDeviceTxnRequestReturnsResponseSuccessfully() {
        DeviceTxnRequest request = new DeviceTxnRequest();
        request.setApiInContext(getApiInContext());
        String baseUrl = "http://example.com";
        String callingFrom = "createDevice";
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        deviceMngServiceHelper = Mockito.spy(new DeviceMngServiceHelper(inaPayMessages, connectionManager, objectMapper));

        Map<String, Object> mockResponse = new HashMap<>();
        mockResponse.put("apiOutContext", new HashMap<>());
        ActualTxnObjectResponse expectedResponse = new ActualTxnObjectResponse();

        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(any(DeviceTxnRequest.class), eq(Object.class))).thenReturn(mockResponse);
        })) {
            when(objectMapper.convertValue(mockResponse,Map.class)).thenReturn(mockResponse);
            when(objectMapper.convertValue(mockResponse, ActualTxnObjectResponse.class)).thenReturn(expectedResponse);

            Mockito.when(objectMapper.convertValue(mockResponse, ActualTxnObjectResponse.class)).thenReturn(expectedResponse);

            HttpConnectionManager mockConnectionManager = mock(HttpConnectionManager.class);
            clientService = new ClientService<>(mockConnectionManager, "http://example.com", "POST", "application/json", new HashMap<>());

            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");

                ActualTxnObjectResponse actualResponse = deviceMngServiceHelper.callApiToSendDeviceTxnRequest(
                        request, baseUrl, callingFrom);
                assertNotNull(actualResponse);
                Assertions.assertEquals(expectedResponse, actualResponse);
            }
        }
    }

    @Test
    void testCallApiToSendDeviceTxnRequestReturnsFailedResponse() {
        DeviceTxnRequest request = new DeviceTxnRequest();
        String baseUrl = "http://example.com";
        String callingFrom = "createDevice";
        request.setApiInContext(getApiInContext());
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        deviceMngServiceHelper = Mockito.spy(new DeviceMngServiceHelper(inaPayMessages, connectionManager, objectMapper));

        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(request, Object.class)).thenThrow(
                    new CommonValidationException(request.getApiInContext().getInputRefId(),
                            INA_TXN_SERVICE_IS_NOT_REACHABLE, INA_TXN_SERVICE_IS_NOT_REACHABLE, new Throwable()));
        })) {
            HttpConnectionManager mockConnectionManager = mock(HttpConnectionManager.class);
            clientService = new ClientService<>(mockConnectionManager, "http://example.com", "POST", "application/json", new HashMap<>());

            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");

                CommonValidationException exception = Assertions.assertThrows(
                        CommonValidationException.class,
                        () -> deviceMngServiceHelper.callApiToSendDeviceTxnRequest(request, baseUrl, callingFrom));

                assertNotNull(exception);
                assertEquals(INA_TXN_SERVICE_IS_NOT_REACHABLE, exception.getCode(), "TMS-7026");
            }
        }
    }

    @Test
    void testCallApiToSendDeviceTxnRequestReturnsWhenBulkCreation() {
        DeviceTxnRequest request = new DeviceTxnRequest();
        String baseUrl = "http://example.com";
        String callingFrom = "bulk";
        request.setApiInContext(getApiInContext());
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode(HttpStatus.BAD_REQUEST.name());
        apiOutContext.setStatus(HttpStatus.BAD_REQUEST.name());

        Map<String, Object> mockResponse = new HashMap<>();
        mockResponse.put("apiOutContext", new HashMap<>());

        ActualTxnObjectResponse expectedResponse = new ActualTxnObjectResponse();
        expectedResponse.setApiOutContext(apiOutContext);
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        deviceMngServiceHelper = Mockito.spy(new DeviceMngServiceHelper(inaPayMessages, connectionManager, objectMapper));

        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(request, Object.class)).thenThrow(
                    new HttpClientErrorException(HttpStatus.RESET_CONTENT));
        })) {
            HttpConnectionManager mockConnectionManager = mock(HttpConnectionManager.class);
            clientService = new ClientService<>(mockConnectionManager, "http://example.com", "POST", "application/json", new HashMap<>());

            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");

                ActualTxnObjectResponse actualResponse = deviceMngServiceHelper.callApiToSendDeviceTxnRequest(
                        request, baseUrl, callingFrom);
                assertNotNull(actualResponse);
                Assertions.assertEquals(expectedResponse.getApiOutContext().getCode(), actualResponse.getApiOutContext().getCode());
            }
        }
    }

    @Test
    void testCallApiToSendDeviceTxnRequestThrowsDuplicateDevice() {
        DeviceTxnRequest request = new DeviceTxnRequest();
        String baseUrl = "http://example.com";
        String callingFrom = "createDevice";
        request.setApiInContext(getApiInContext());
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        deviceMngServiceHelper = Mockito.spy(new DeviceMngServiceHelper(inaPayMessages, connectionManager, objectMapper));
        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(request, Object.class)).thenThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST, "bad request 1113"));
        })) {
            HttpConnectionManager mockConnectionManager = mock(HttpConnectionManager.class);
            clientService = new ClientService<>(mockConnectionManager, "http://example.com", "POST", "application/json", new HashMap<>());

            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");

                CommonValidationException exception = Assertions.assertThrows(
                        CommonValidationException.class,
                        () -> deviceMngServiceHelper.callApiToSendDeviceTxnRequest(request, baseUrl, callingFrom));

                assertNotNull(exception);
                assertEquals(DUPLICATE_DEVICE, exception.getCode(), "TMS-5012");
            }
        }
    }

    @Test
    void testCallApiToSendDeviceTxnRequestReturnsHttpServerErrorException() {
        DeviceTxnRequest request = new DeviceTxnRequest();
        String baseUrl = "http://example.com";
        String callingFrom = "createDevice";
        request.setApiInContext(getApiInContext());
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        HttpServerErrorException.InternalServerError httpServerErrorException = mock(HttpServerErrorException.InternalServerError.class);

        deviceMngServiceHelper = Mockito.spy(new DeviceMngServiceHelper(inaPayMessages, connectionManager, objectMapper));
        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(request, Object.class)).thenThrow(httpServerErrorException);
        })) {
            HttpConnectionManager mockConnectionManager = mock(HttpConnectionManager.class);
            clientService = new ClientService<>(mockConnectionManager, "http://example.com", "POST", "application/json", new HashMap<>());

            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");

                CommonValidationException exception = Assertions.assertThrows(
                        CommonValidationException.class,
                        () -> deviceMngServiceHelper.callApiToSendDeviceTxnRequest(request, baseUrl, callingFrom));

                assertNotNull(exception);
                assertEquals(INA_TXN_SERVICE_IS_NOT_REACHABLE, exception.getCode(), "TMS-7026");
            }
        }
    }

    @Test
    void testCallApiToSendDeviceTxnRequestReturnsHttpClientErrorException() {
        DeviceTxnRequest request = new DeviceTxnRequest();
        String baseUrl = "http://example.com";
        String callingFrom = "createDevice";
        request.setApiInContext(getApiInContext());
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        deviceMngServiceHelper = Mockito.spy(new DeviceMngServiceHelper(inaPayMessages, connectionManager, objectMapper));
        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(request, Object.class)).thenThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST, "bad request"));
        })) {
            HttpConnectionManager mockConnectionManager = mock(HttpConnectionManager.class);
            clientService = new ClientService<>(mockConnectionManager, "http://example.com", "POST", "application/json", new HashMap<>());

            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");

                CommonValidationException exception = Assertions.assertThrows(
                        CommonValidationException.class,
                        () -> deviceMngServiceHelper.callApiToSendDeviceTxnRequest(request, baseUrl, callingFrom));

                assertNotNull(exception);
                assertEquals(INA_TXN_SERVICE_IS_NOT_REACHABLE, exception.getCode(), "TMS-7026");
            }
        }
    }

    @Test
    void testValidateTxnDeviceThrowsSerialIdRelatedException() {
        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        deviceTxnRequest.setApiInContext(GTMSCommonTestUtils.getApiInContext());
        deviceTxnRequest.setSerialId(String.valueOf("12345678900009876543333333456781234"));
        CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class,
                () -> deviceMngServiceHelper.validateTxnDevice(deviceTxnRequest)
        );
        assertEquals(INA_TXN_TOO_LONG_SERIAL_NUMBER, thrown.getCode(), "TMS-7029");
    }

    @Test
    void testValidateTxnDeviceThrowsTidIdRelatedException() {
        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        deviceTxnRequest.setApiInContext(GTMSCommonTestUtils.getApiInContext());
        deviceTxnRequest.setSerialId(String.valueOf("1234567890"));
        deviceTxnRequest.setTId(String.valueOf("12345678900009876543333333456781234"));
        CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class,
                () -> deviceMngServiceHelper.validateTxnDevice(deviceTxnRequest)
        );
        assertEquals(INA_TXN_TOO_LONG_TERMINAL_ID, thrown.getCode(), "TMS-7030");
    }

    @Test
    void testCallApiToSendAcquirerRequestReturnsSuccess() {
        ActualTxnAcquirerRequest request = new ActualTxnAcquirerRequest();
        String baseUrl = "http://example.com";
        String callingFrom = "bulk";
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        deviceMngServiceHelper = Mockito.spy(new DeviceMngServiceHelper(inaPayMessages, connectionManager, objectMapper));

        Map<String, Object> mockResponse = new HashMap<>();
        mockResponse.put("apiOutContext", new HashMap<>());
        ActualTxnObjectResponse expectedResponse = new ActualTxnObjectResponse();

        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(any(ActualTxnAcquirerRequest.class), eq(Object.class))).thenReturn(mockResponse);
        })) {
            when(objectMapper.convertValue(mockResponse,Map.class)).thenReturn(mockResponse);
            when(objectMapper.convertValue(mockResponse, ActualTxnObjectResponse.class)).thenReturn(expectedResponse);

            Mockito.when(objectMapper.convertValue(mockResponse, ActualTxnObjectResponse.class)).thenReturn(expectedResponse);

            HttpConnectionManager mockConnectionManager = mock(HttpConnectionManager.class);
            clientService = new ClientService<>(mockConnectionManager, "http://example.com", "POST", "application/json", new HashMap<>());

            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");

                ActualTxnObjectResponse actualResponse = deviceMngServiceHelper.callApiToSendAcquirerRequest(
                        request, baseUrl, callingFrom);
                assertNotNull(actualResponse);
                Assertions.assertEquals(expectedResponse, actualResponse);
            }
        }
    }

    @Test
    void testCallApiToSendAcquirerRequestThrowsExceptionWhileBulkCreation() {
        ActualTxnAcquirerRequest request = new ActualTxnAcquirerRequest();
        request.setApiInContext(getApiInContext());
        String baseUrl = "http://example.com";
        String callingFrom = "bulk";
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        deviceMngServiceHelper = Mockito.spy(new DeviceMngServiceHelper(inaPayMessages, connectionManager, objectMapper));

        Map<String, Object> mockResponse = new HashMap<>();
        mockResponse.put("apiOutContext", new HashMap<>());
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode(String.valueOf(HttpStatus.BAD_REQUEST.value()));
        ActualTxnObjectResponse expectedResponse = new ActualTxnObjectResponse();
        expectedResponse.setApiOutContext(apiOutContext);

        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(any(ActualTxnAcquirerRequest.class), eq(Object.class))).thenThrow(mock(HttpClientErrorException.class));
        })) {
            HttpConnectionManager mockConnectionManager = mock(HttpConnectionManager.class);
            clientService = new ClientService<>(mockConnectionManager, "http://example.com", "POST", "application/json", new HashMap<>());

            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
                BulkTxnAcquirerInfo bulkTxnAcquirerInfo = new BulkTxnAcquirerInfo();
                bulkTxnAcquirerInfo.setFailedReason("test");
                when(GTMSCommonUtils.copyProperties(any(), any())).thenReturn(bulkTxnAcquirerInfo);
                ActualTxnObjectResponse actualResponse = deviceMngServiceHelper.callApiToSendAcquirerRequest(
                        request, baseUrl, callingFrom);
                assertNotNull(actualResponse);
                Assertions.assertEquals(expectedResponse.getApiOutContext().getCode(), actualResponse.getApiOutContext().getCode());
            }
        }
    }

    @Test
    void testCallApiToSendAcquirerRequestThrowsDuplicateDevice() {
        ActualTxnAcquirerRequest request = new ActualTxnAcquirerRequest();
        String baseUrl = "http://example.com";
        String callingFrom = "createDevice";
        request.setApiInContext(getApiInContext());
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        deviceMngServiceHelper = Mockito.spy(new DeviceMngServiceHelper(inaPayMessages, connectionManager, objectMapper));
        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(request, Object.class)).thenThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST, "bad request 1113"));
        })) {
            HttpConnectionManager mockConnectionManager = mock(HttpConnectionManager.class);
            clientService = new ClientService<>(mockConnectionManager, "http://example.com", "POST", "application/json", new HashMap<>());

            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");

                CommonValidationException exception = Assertions.assertThrows(
                        CommonValidationException.class,
                        () -> deviceMngServiceHelper.callApiToSendAcquirerRequest(request, baseUrl, callingFrom));

                assertNotNull(exception);
                assertEquals(DUPLICATE_ACQUIRER_NAME_OR_GIVEN_ID, exception.getCode(), "TMS-7006");
            }
        }
    }

    @Test
    void testCallApiToSendAcquirerRequestReturnsFailedResponse() {
        ActualTxnAcquirerRequest request = new ActualTxnAcquirerRequest();
        String baseUrl = "http://example.com";
        String callingFrom = "createDevice";
        request.setApiInContext(getApiInContext());
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        deviceMngServiceHelper = Mockito.spy(new DeviceMngServiceHelper(inaPayMessages, connectionManager, objectMapper));

        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(request, Object.class)).thenThrow(
                    new CommonValidationException(request.getApiInContext().getInputRefId(),
                            INA_TXN_SERVICE_IS_NOT_REACHABLE, INA_TXN_SERVICE_IS_NOT_REACHABLE, new Throwable()));
        })) {
            HttpConnectionManager mockConnectionManager = mock(HttpConnectionManager.class);
            clientService = new ClientService<>(mockConnectionManager, "http://example.com", "POST", "application/json", new HashMap<>());

            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");

                CommonValidationException exception = Assertions.assertThrows(
                        CommonValidationException.class,
                        () -> deviceMngServiceHelper.callApiToSendAcquirerRequest(request, baseUrl, callingFrom));

                assertNotNull(exception);
                assertEquals(INA_TXN_SERVICE_IS_NOT_REACHABLE, exception.getCode(), "TMS-7026");
            }
        }
    }

    @Test
    void testCallApiToSendAcquirerRequestThrowsExceptionWhenTxnServiceNotReachable() {
        ActualTxnAcquirerRequest request = new ActualTxnAcquirerRequest();
        String baseUrl = "http://example.com";
        String callingFrom = "createDevice";
        request.setApiInContext(getApiInContext());
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        deviceMngServiceHelper = Mockito.spy(new DeviceMngServiceHelper(inaPayMessages, connectionManager, objectMapper));
        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(request, Object.class)).thenThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST, "bad request"));
        })) {
            HttpConnectionManager mockConnectionManager = mock(HttpConnectionManager.class);
            clientService = new ClientService<>(mockConnectionManager, "http://example.com", "POST", "application/json", new HashMap<>());

            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");

                CommonValidationException exception = Assertions.assertThrows(
                        CommonValidationException.class,
                        () -> deviceMngServiceHelper.callApiToSendAcquirerRequest(request, baseUrl, callingFrom));

                assertNotNull(exception);
                assertEquals(INA_TXN_SERVICE_IS_NOT_REACHABLE, exception.getCode(), "TMS-7026");
            }
        }
    }

    @Test
    void testPrepareAcquirerTxnDeviceBulkUpload(){
        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(GTMSCommonUtils::getUserName).thenReturn("test-user");
            mockedStatic.when(()->GTMSCommonUtils.copyProperties(any(),any())).thenReturn(mock(ActualTxnAcquirerRequest.class));
            BulkDeviceInfo bulkDeviceInfo = getBulkDeviceInfoForSuccessScenario();
            ActualTxnAcquirerRequest acquirerRequest = deviceMngServiceHelper.prepareAcquirerTxnDeviceBulkUpload(bulkDeviceInfo);
            Assertions.assertNotNull(acquirerRequest);
        }
    }

    @Test
    void testPrepareTxnDevice(){
        DeviceInfo deviceInfo = getDeviceInfo();
        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(GTMSCommonUtils::getUserName).thenReturn("test-user");
            DeviceTxnRequest deviceTxnRequest = deviceMngServiceHelper.prepareTxnDevice(deviceInfo.getSerialNumber(), deviceInfo.getTerminalId(), getApiInContext());
            assertNotNull(deviceTxnRequest);
        }
    }

    @Test
    void testPrepareTxnDeviceWhenSwapDevice(){
        DeviceSwapRequest request = getDeviceSwapRequest();
        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(GTMSCommonUtils::getUserName).thenReturn("test-user");
            DeviceTxnRequest deviceTxnRequest = deviceMngServiceHelper.prepareTxnDevice(request);
            assertNotNull(deviceTxnRequest);
        }
    }

    @Test
    void testCallApiToFetchTokenSuccess() {
        UserLoginRequest request = new UserLoginRequest();
        request.setApiInContext(getApiInContext());
        Map<String, Object> mockMap = new HashMap<>();
        PosLoginResponse expectedResponse = new PosLoginResponse();

        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(any(), any())).thenReturn(mockMap);
        })) {
            when(objectMapper.convertValue(mockMap, Map.class)).thenReturn(mockMap);
            when(objectMapper.convertValue(mockMap, PosLoginResponse.class)).thenReturn(expectedResponse);

            PosLoginResponse actual = deviceMngServiceHelper.callApiToFetchToken(request, "http://localhost:8080");
            assertNotNull(actual);
            Assertions.assertEquals(expectedResponse, actual);
        }
    }

    @Test
    void testCallApiToFetchTokenThrowsException() {
        UserLoginRequest request = new UserLoginRequest();
        request.setApiInContext(getApiInContext());

        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(any(), any())).thenThrow(new HttpClientErrorException(HttpStatus.SERVICE_UNAVAILABLE, "Unavailable"));
        })) {
            when(inaPayMessages.get(INA_KEY_AUTH_SERVICE_IS_NOT_REACHABLE)).thenReturn("Key auth unreachable");
            CommonValidationException ex = Assertions.assertThrows(CommonValidationException.class,
                    () -> deviceMngServiceHelper.callApiToFetchToken(request, "http://localhost:8080"));
            Assertions.assertEquals(INA_KEY_AUTH_SERVICE_IS_NOT_REACHABLE, ex.getCode());
        }
    }

    @Test
    void testCallApiToSendAcquirerRequestDuplicate1113() {
        ActualTxnAcquirerRequest request = new ActualTxnAcquirerRequest();
        request.setApiInContext(getApiInContext());

        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(any(), any())).thenThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST, "1113 duplicate"));
        })) {
            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("token");
                when(inaPayMessages.get(DUPLICATE_ACQUIRER_NAME_OR_GIVEN_ID)).thenReturn("Duplicate acquirer");
                CommonValidationException ex = Assertions.assertThrows(CommonValidationException.class,
                        () -> deviceMngServiceHelper.callApiToSendAcquirerRequest(request, "http://localhost:8080", "single"));
                Assertions.assertEquals(DUPLICATE_ACQUIRER_NAME_OR_GIVEN_ID, ex.getCode());
            }
        }
    }

    @Test
    void testValidateTxnDeviceTooLongSerialNumber() {
        DeviceTxnRequest request = new DeviceTxnRequest();
        request.setApiInContext(getApiInContext());
        request.setSerialId("1234567890123456789012345678901234");
        request.setTId("12345");
        when(inaPayMessages.get(INA_TXN_TOO_LONG_SERIAL_NUMBER)).thenReturn("Too long serial number");
        CommonValidationException ex = Assertions.assertThrows(CommonValidationException.class,
                () -> deviceMngServiceHelper.validateTxnDevice(request));
        Assertions.assertEquals(INA_TXN_TOO_LONG_SERIAL_NUMBER, ex.getCode());
    }

    @Test
    void testValidateTxnDeviceTooLongTerminalId() {
        DeviceTxnRequest request = new DeviceTxnRequest();
        request.setApiInContext(getApiInContext());
        request.setSerialId("12345");
        request.setTId("123456789012345678");
        when(inaPayMessages.get(INA_TXN_TOO_LONG_TERMINAL_ID)).thenReturn("Too long terminal id");
        CommonValidationException ex = Assertions.assertThrows(CommonValidationException.class,
                () -> deviceMngServiceHelper.validateTxnDevice(request));
        Assertions.assertEquals(INA_TXN_TOO_LONG_TERMINAL_ID, ex.getCode());
    }
}