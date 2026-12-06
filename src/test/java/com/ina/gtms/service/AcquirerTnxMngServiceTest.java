package com.ina.gtms.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ina.common.connector.ClientService;
import com.ina.common.connector.HttpConnectionManager;
import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.bulkjob.service.BulkJobService;
import com.ina.gtms.entity.AcquirerTnxDetails;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.model.acquirertnx.*;
import com.ina.gtms.model.bulkupdates.bulktxnacquirer.BulkTxnAcquirerInfo;
import com.ina.gtms.model.bulkupdates.bulktxnacquirer.BulkTxnAcquirerRequest;
import com.ina.gtms.repository.AcquirerTnxDetailsRepository;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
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
import org.springframework.web.client.RestTemplate;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.Executor;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.*;

import static org.mockito.Mockito.*;
import static org.springframework.test.util.AssertionErrors.assertEquals;

@ExtendWith(MockitoExtension.class)
class AcquirerTnxMngServiceTest {

    @Mock
    private AcquirerTnxDetailsRepository acquirerTnxDetailsRepository;

    @Mock
    private AuditDetailsRepository auditDetailsRepository;

    @Mock
    private HttpConnectionManager connectionManager;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private DeviceDetailsRepository deviceDetailsRepository;

    @Mock
    private MerchantDetailsRepository merchantDetailsRepository;

    @Mock
    private InaPayMessages messages;

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private ClientService clientService;

    @Mock
    private BulkJobService bulkJobService;

    @Mock
    private Executor bulkExecutor;

    @InjectMocks
    private AcquirerTnxMngService acquirerTnxMngService;

    @BeforeEach
    void setUp() {
        prepareMockJwt();
        MockitoAnnotations.openMocks(this);
        acquirerTnxMngService = Mockito.spy(new AcquirerTnxMngService(
                messages, acquirerTnxDetailsRepository, auditDetailsRepository, connectionManager, objectMapper, deviceDetailsRepository, merchantDetailsRepository, bulkJobService, bulkExecutor
        ));
    }


    @Test
    void createAcquirerThrowsDuplicateAcquirerName() {
        AcquirerTnxCreateRequest acquirerTxnRequest = new AcquirerTnxCreateRequest();
        acquirerTxnRequest.setApiInContext(getApiInContext());
        acquirerTxnRequest.setAcquirerTnXInfo(getAcquirerTnXInfo());
        when(acquirerTnxDetailsRepository
                .existsByPpNameAndStatus(ArgumentMatchers.anyString(), ArgumentMatchers.eq("A")))
                .thenReturn(true);
        CommonValidationException duplicateDeviceException = Assertions.assertThrows(
                CommonValidationException.class,
                () -> acquirerTnxMngService.createAcquirer(acquirerTxnRequest)
        );
        assertEquals(DUPLICATE_ACQUIRER_NAME, duplicateDeviceException.getCode(), DUPLICATE_ACQUIRER_NAME);
    }

    @Test
    void createAcquirerThrowsDuplicatePpId() {
        AcquirerTnxCreateRequest acquirerTxnRequest = new AcquirerTnxCreateRequest();
        acquirerTxnRequest.setApiInContext(getApiInContext());
        acquirerTxnRequest.setAcquirerTnXInfo(getAcquirerTnXInfo());
        when(acquirerTnxDetailsRepository
                .existsByPpIdAndStatus(ArgumentMatchers.anyInt(), ArgumentMatchers.eq("A")))
                .thenReturn(true);
        CommonValidationException duplicateDeviceException = Assertions.assertThrows(
                CommonValidationException.class,
                () -> acquirerTnxMngService.createAcquirer(acquirerTxnRequest)
        );
        assertEquals(DUPLICATE_ACQUIRER_ID, duplicateDeviceException.getCode(), DUPLICATE_ACQUIRER_ID);
    }


    @Test
    void createAcquirerSuccessfullyStoresDetails() {
        AcquirerTnxCreateRequest acquirerTxnRequest = new AcquirerTnxCreateRequest();
        acquirerTxnRequest.setApiInContext(getApiInContext());
        acquirerTxnRequest.setAcquirerTnXInfo(getAcquirerTnXInfo());
        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode("201");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);
        prepareMockJwt();
        when(acquirerTnxDetailsRepository
                .existsByPpNameAndStatus(anyString(), ArgumentMatchers.eq("A")))
                .thenReturn(false);
        when(acquirerTnxDetailsRepository
                .existsByPpIdAndStatus(anyInt(), eq("A")))
                .thenReturn(false);
        when(acquirerTnxDetailsRepository.save(any(AcquirerTnxDetails.class)))
                .thenReturn(new AcquirerTnxDetails());
        doReturn(actualTxnObjectResponse).when(acquirerTnxMngService).callApiToSendAcquirerRequest(
                any(ActualTxnAcquirerRequest.class),
                isNull(),
                any(HttpConnectionManager.class),
                any(ObjectMapper.class),
                eq("createAcquirer")
        );

        AcquirerTnxResponse response = acquirerTnxMngService.createAcquirer(acquirerTxnRequest);
        assertNotNull(response);
        verify(acquirerTnxDetailsRepository).save(any(AcquirerTnxDetails.class));
        verify(auditDetailsRepository).save(ArgumentMatchers.any(AuditDetails.class));
    }

    @Test
    void createAcquirerThrowsExceptionWhenTxnServiceNotReachable() {
        AcquirerTnxCreateRequest acquirerTxnRequest = new AcquirerTnxCreateRequest();
        acquirerTxnRequest.setApiInContext(getApiInContext());
        acquirerTxnRequest.setAcquirerTnXInfo(getAcquirerTnXInfo());
        prepareMockJwt();
        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode("500");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);

        when(acquirerTnxDetailsRepository
                .existsByPpNameAndStatus(anyString(), ArgumentMatchers.eq("A")))
                .thenReturn(false);
        when(acquirerTnxDetailsRepository
                .existsByPpIdAndStatus(anyInt(), eq("A")))
                .thenReturn(false);

        doReturn(actualTxnObjectResponse).when(acquirerTnxMngService).callApiToSendAcquirerRequest(
                any(ActualTxnAcquirerRequest.class),
                isNull(),
                any(HttpConnectionManager.class),
                any(ObjectMapper.class),
                eq("createAcquirer")
        );

        CommonValidationException exception = Assertions.assertThrows(
                CommonValidationException.class,
                () -> acquirerTnxMngService.createAcquirer(acquirerTxnRequest)
        );
        assertEquals(INA_TXN_SERVICE_IS_NOT_REACHABLE, exception.getCode(), "TMS-7026");
    }

    @Test
    void getAcquirerWithDeletedStatus() {
        AcquirerTnxGetRequest acquirerTxnRequest = new AcquirerTnxGetRequest();
        acquirerTxnRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        acquirerTxnRequest.setApiInContext(getApiInContext());
        AcquirerTnxDetails acquirerTnxDetails = new AcquirerTnxDetails();
        acquirerTnxDetails.setStatus("D");
        when(acquirerTnxDetailsRepository
                .findById(any()))
                .thenReturn(Optional.of(acquirerTnxDetails));
        CommonValidationException exception = Assertions.assertThrows(
                CommonValidationException.class,
                () -> acquirerTnxMngService.getAcquirer(acquirerTxnRequest)
        );
        assertEquals(INVALID_ACQUIRER_ID, exception.getCode(), "TMS-7007");
    }

    @Test
    void getAcquirerWithInvalidAcquirer() {
        AcquirerTnxGetRequest acquirerTxnRequest = new AcquirerTnxGetRequest();
        acquirerTxnRequest.setApiInContext(getApiInContext());
        acquirerTxnRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        when(acquirerTnxDetailsRepository
                .findById(any()))
                .thenReturn(Optional.empty());
        CommonValidationException exception = Assertions.assertThrows(
                CommonValidationException.class,
                () -> acquirerTnxMngService.getAcquirer(acquirerTxnRequest)
        );
        assertEquals(INVALID_ACQUIRER_ID, exception.getCode(), "TMS-7007");
    }

    @Test
    void getAcquirerWithSuccess() {
        AcquirerTnxGetRequest acquirerTxnRequest = new AcquirerTnxGetRequest();
        acquirerTxnRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        acquirerTxnRequest.setApiInContext(getApiInContext());
        AcquirerTnxDetails acquirerTnxDetails = new AcquirerTnxDetails();
        acquirerTnxDetails.setStatus("A");
        when(acquirerTnxDetailsRepository
                .findById(any()))
                .thenReturn(Optional.of(acquirerTnxDetails));
        AcquirerTnxResponse response = acquirerTnxMngService.getAcquirer(acquirerTxnRequest);
        assertNotNull(response);
    }

    @Test
    void deleteAcquirerWithInvalidAcquirer() {
        AcquirerTnxDeleteRequest acquirerTxnRequest = new AcquirerTnxDeleteRequest();
        acquirerTxnRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        acquirerTxnRequest.setApiInContext(getApiInContext());
        when(acquirerTnxDetailsRepository
                .findById(any()))
                .thenReturn(Optional.empty());
        CommonValidationException exception = Assertions.assertThrows(
                CommonValidationException.class,
                () -> acquirerTnxMngService.deleteAcquirer(acquirerTxnRequest)
        );
        assertEquals(INVALID_ACQUIRER_ID, exception.getCode(), "TMS-7007");
    }

    @Test
    void deleteAcquirerWithDeletedStatus() {
        AcquirerTnxDeleteRequest acquirerTxnRequest = new AcquirerTnxDeleteRequest();
        acquirerTxnRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        acquirerTxnRequest.setApiInContext(getApiInContext());
        AcquirerTnxDetails acquirerTnxDetails = new AcquirerTnxDetails();
        acquirerTnxDetails.setStatus("D");
        when(acquirerTnxDetailsRepository
                .findById(any()))
                .thenReturn(Optional.of(acquirerTnxDetails));
        CommonValidationException exception = Assertions.assertThrows(
                CommonValidationException.class,
                () -> acquirerTnxMngService.deleteAcquirer(acquirerTxnRequest)
        );
        assertEquals(INVALID_ACQUIRER_ID, exception.getCode(), "TMS-7007");
    }

    @Test
    void deleteAcquirerThrowsExceptionWhenTxnServiceNotReachable() {
        AcquirerTnxDeleteRequest acquirerTxnRequest = new AcquirerTnxDeleteRequest();
        acquirerTxnRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        acquirerTxnRequest.setApiInContext(getApiInContext());
        prepareMockJwt();
        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode("500");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);

        AcquirerTnxDetails acquirerTnxDetails = new AcquirerTnxDetails();
        acquirerTnxDetails.setStatus("A");
        when(acquirerTnxDetailsRepository
                .findById(any()))
                .thenReturn(Optional.of(acquirerTnxDetails));

        doReturn(actualTxnObjectResponse).when(acquirerTnxMngService).callApiToSendAcquirerRequest(
                any(ActualTxnAcquirerRequest.class),
                isNull(),
                any(HttpConnectionManager.class),
                any(ObjectMapper.class),
                eq("deleteAcquirer")
        );

        CommonValidationException exception = Assertions.assertThrows(
                CommonValidationException.class,
                () -> acquirerTnxMngService.deleteAcquirer(acquirerTxnRequest)
        );
        assertEquals(INA_TXN_SERVICE_IS_NOT_REACHABLE, exception.getCode(), "TMS-7026");
    }

    @Test
    void deleteAcquirerWithSuccess() {
        AcquirerTnxDeleteRequest acquirerTxnRequest = new AcquirerTnxDeleteRequest();
        acquirerTxnRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        acquirerTxnRequest.setApiInContext(getApiInContext());
        prepareMockJwt();
        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode("201");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);

        AcquirerTnxDetails acquirerTnxDetails = new AcquirerTnxDetails();
        acquirerTnxDetails.setStatus("A");
        acquirerTnxDetails.setId(UUID.randomUUID());
        when(acquirerTnxDetailsRepository
                .findById(any()))
                .thenReturn(Optional.of(acquirerTnxDetails));

        doReturn(actualTxnObjectResponse).when(acquirerTnxMngService).callApiToSendAcquirerRequest(
                any(ActualTxnAcquirerRequest.class),
                isNull(),
                eq(connectionManager),
                eq(objectMapper),
                eq("deleteAcquirer")
        );
        when(acquirerTnxDetailsRepository.save(any(AcquirerTnxDetails.class))).thenReturn(acquirerTnxDetails);
        AcquirerTnxResponse response = acquirerTnxMngService.deleteAcquirer(acquirerTxnRequest);
        assertNotNull(response);
        verify(acquirerTnxDetailsRepository).save(any(AcquirerTnxDetails.class));
        verify(auditDetailsRepository).save(ArgumentMatchers.any(AuditDetails.class));
    }

    @Test
    void updateAcquirerWithDeletedStatus() {
        AcquirerTnxRequest acquirerTxnRequest = getAcquirerTxnRequest();
        AcquirerTnxDetails acquirerTnxDetails = new AcquirerTnxDetails();
        acquirerTnxDetails.setStatus("D");
        when(acquirerTnxDetailsRepository
                .findById(any()))
                .thenReturn(Optional.of(acquirerTnxDetails));
        CommonValidationException exception = Assertions.assertThrows(
                CommonValidationException.class,
                () -> acquirerTnxMngService.updateAcquirer(acquirerTxnRequest)
        );
        assertEquals(INVALID_ACQUIRER_ID, exception.getCode(), "TMS-7007");
    }

    @Test
    void updateAcquirerWithInvalidAcquirer() {
        AcquirerTnxRequest acquirerTxnRequest = getAcquirerTxnRequest();
        when(acquirerTnxDetailsRepository
                .findById(any()))
                .thenReturn(Optional.empty());
        CommonValidationException exception = Assertions.assertThrows(
                CommonValidationException.class,
                () -> acquirerTnxMngService.updateAcquirer(acquirerTxnRequest)
        );
        assertEquals(INVALID_ACQUIRER_ID, exception.getCode(), "TMS-7007");
    }

    @Test
    void updateAcquirerThrowsExceptionWhenTxnServiceNotReachable() {
        AcquirerTnxRequest acquirerTxnRequest = getAcquirerTxnRequest();
        prepareMockJwt();
        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode("500");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);

        AcquirerTnxDetails acquirerTnxDetails = new AcquirerTnxDetails();
        acquirerTnxDetails.setStatus("A");
        acquirerTnxDetails.setPpName("Test Name");
        acquirerTnxDetails.setPpId(123456);
        when(acquirerTnxDetailsRepository
                .findById(any()))
                .thenReturn(Optional.of(acquirerTnxDetails));

        doReturn(actualTxnObjectResponse).when(acquirerTnxMngService).callApiToSendAcquirerRequest(
                any(ActualTxnAcquirerRequest.class),
                isNull(),
                any(HttpConnectionManager.class),
                any(ObjectMapper.class),
                eq("updateAcquirer")
        );

        CommonValidationException exception = Assertions.assertThrows(
                CommonValidationException.class,
                () -> acquirerTnxMngService.updateAcquirer(acquirerTxnRequest)
        );
        assertEquals(INA_TXN_SERVICE_IS_NOT_REACHABLE, exception.getCode(), "TMS-7026");
    }

    @Test
    void updateAcquirerWithSuccess() {
        AcquirerTnxRequest acquirerTxnRequest = getAcquirerTxnRequest();
        prepareMockJwt();
        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode("201");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);

        AcquirerTnxDetails acquirerTnxDetails = new AcquirerTnxDetails();
        acquirerTnxDetails.setStatus("A");
        acquirerTnxDetails.setId(UUID.randomUUID());
        acquirerTnxDetails.setPpName("Test Name");
        acquirerTnxDetails.setPpId(123456);
        when(acquirerTnxDetailsRepository
                .findById(any()))
                .thenReturn(Optional.of(acquirerTnxDetails));

        doReturn(actualTxnObjectResponse).when(acquirerTnxMngService).callApiToSendAcquirerRequest(
                any(ActualTxnAcquirerRequest.class),
                isNull(),
                eq(connectionManager),
                eq(objectMapper),
                eq("updateAcquirer")
        );
        when(acquirerTnxDetailsRepository.save(any(AcquirerTnxDetails.class))).thenReturn(acquirerTnxDetails);
        AcquirerTnxResponse response = acquirerTnxMngService.updateAcquirer(acquirerTxnRequest);
        assertNotNull(response);
        verify(acquirerTnxDetailsRepository).save(any(AcquirerTnxDetails.class));
        verify(auditDetailsRepository).save(ArgumentMatchers.any(AuditDetails.class));
    }

    @Test
    void getAllAcquirersWithSuccess() {
        AcquirerTnxDetails ad1 = new AcquirerTnxDetails();
        ad1.setId(UUID.randomUUID());
        ad1.setStatus("A");
        ad1.setUpdatedDate(Timestamp.from(Instant.now()));

        AcquirerTnxDetails ad2 = new AcquirerTnxDetails();
        ad2.setId(UUID.randomUUID());
        ad2.setStatus("A");
        ad2.setUpdatedDate(Timestamp.from(Instant.now()));
        AcquirerTnxGetAllRequest acquirerTxnRequest = new AcquirerTnxGetAllRequest();
        acquirerTxnRequest.setApiInContext(getApiInContext());
        when(acquirerTnxDetailsRepository
                .findAll())
                .thenReturn(List.of(ad1, ad2));
        AcquirerTnxResponse response = acquirerTnxMngService.getAllAcquirers(acquirerTxnRequest);
        assertNotNull(response);
    }


    @Test
    void getDevicesAssociatedAcquirerWithInvalidDevice() {
        AcquirerTnxDetails ad1 = new AcquirerTnxDetails();
        ad1.setId(UUID.randomUUID());
        ad1.setStatus("A");
        ad1.setUpdatedDate(Timestamp.from(Instant.now()));
        GetDeviceAssociatedAcquirerTxns acquirerTxnRequest = new GetDeviceAssociatedAcquirerTxns();
        acquirerTxnRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        acquirerTxnRequest.setApiInContext(getApiInContext());
        when(deviceDetailsRepository
                .findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.empty());
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                () -> acquirerTnxMngService.getDevicesAssociatedAcquirer(acquirerTxnRequest));
        assertEquals(INVALID_DEVICE, exception.getCode(),"TMS-5013");
    }

    @Test
    void getDevicesAssociatedAcquirerWithSuccess() {
        GetDeviceAssociatedAcquirerTxns acquirerTxnRequest = new GetDeviceAssociatedAcquirerTxns();
        acquirerTxnRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        acquirerTxnRequest.setApiInContext(getApiInContext());
        AcquirerTnxDetails ad1 = new AcquirerTnxDetails();
        ad1.setId(UUID.randomUUID());
        ad1.setStatus("A");
        ad1.setUpdatedDate(Timestamp.from(Instant.now()));

        when(deviceDetailsRepository
                .findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getDeviceDetails()));
        when(acquirerTnxDetailsRepository.findByIdAndStatus(any(), anyString()))
                .thenReturn(Optional.of(ad1));
        AcquirerTnxResponse response = acquirerTnxMngService.getDevicesAssociatedAcquirer(acquirerTxnRequest);
        assertNotNull(response);
    }

    @Test
    void callApiToSendAcquirerRequestReturnsResponseSuccessfullyToCreateAcquirer() {
        ActualTxnAcquirerRequest request = getActualTxnAcquirerRequest();
        String baseUrl = "http://example.com";
        String callingFrom = "createAcquirer";
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        acquirerTnxMngService = Mockito.spy(new AcquirerTnxMngService(
                messages, acquirerTnxDetailsRepository, auditDetailsRepository, connectionManager, objectMapper, deviceDetailsRepository, merchantDetailsRepository
        ));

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

                ActualTxnObjectResponse actualResponse = acquirerTnxMngService.callApiToSendAcquirerRequest(
                        request, baseUrl, connectionManager, objectMapper, callingFrom);
                assertNotNull(actualResponse);
                Assertions.assertEquals(expectedResponse, actualResponse);
            }
        }
    }

    @Test
    void callApiToSendAcquirerRequestReturnsResponseSuccessfullyToDeleteAcquirer() {
        ActualTxnAcquirerRequest request = getActualTxnAcquirerRequest();
        String baseUrl = "http://example.com";
        String callingFrom = "deleteAcquirer";
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        acquirerTnxMngService = Mockito.spy(new AcquirerTnxMngService(
                messages, acquirerTnxDetailsRepository, auditDetailsRepository, connectionManager, objectMapper, deviceDetailsRepository, merchantDetailsRepository
        ));

        Map<String, Object> mockResponse = new HashMap<>();
        mockResponse.put("apiOutContext", new HashMap<>());
        ActualTxnObjectResponse expectedResponse = new ActualTxnObjectResponse();

        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(any(ActualTxnAcquirerDeleteRequest.class), eq(Object.class))).thenReturn(mockResponse);
        })) {
            when(objectMapper.convertValue(mockResponse,Map.class)).thenReturn(mockResponse);
            when(objectMapper.convertValue(mockResponse, ActualTxnObjectResponse.class)).thenReturn(expectedResponse);

            Mockito.when(objectMapper.convertValue(mockResponse, ActualTxnObjectResponse.class)).thenReturn(expectedResponse);

            HttpConnectionManager mockConnectionManager = mock(HttpConnectionManager.class);
            clientService = new ClientService<>(mockConnectionManager, "http://example.com", "POST", "application/json", new HashMap<>());

            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");

                ActualTxnObjectResponse actualResponse = acquirerTnxMngService.callApiToSendAcquirerRequest(
                        request, baseUrl, connectionManager, objectMapper, callingFrom);
                assertNotNull(actualResponse);
                Assertions.assertEquals(expectedResponse, actualResponse);
            }
        }
    }

    @Test
    void testPrepareTxnDeleteRequest(){
        ActualTxnAcquirerRequest acquirerRequest = mock(ActualTxnAcquirerRequest.class);
        String ppName = "TestPPName";
        when(acquirerRequest.getPpName()).thenReturn(ppName);

        ActualTxnAcquirerDeleteRequest result = acquirerTnxMngService.prepareTxnDeleteRequest(acquirerRequest);

        assertNotNull(result);
        assertNotNull(result.getApiInContext());
        assertNotNull(result.getDeviceMetadata());
        Assertions.assertEquals(ppName, result.getPpName());
        Assertions.assertEquals("198284289374172", result.getApiInContext().getInputRefId());
        Assertions.assertEquals("1493428y428y4", result.getDeviceMetadata().getDeviceId());
    }

    @Test
    void callApiToSendAcquirerRequestReturnsFailedResponse() {
        ActualTxnAcquirerRequest request = new ActualTxnAcquirerRequest();
        request.setApiInContext(getApiInContext());
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        acquirerTnxMngService = Mockito.spy(new AcquirerTnxMngService(
                messages, acquirerTnxDetailsRepository, auditDetailsRepository, connectionManager, objectMapper, deviceDetailsRepository, merchantDetailsRepository
        ));

        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(request, Map.class)).thenThrow(
                    new CommonValidationException(request.getApiInContext().getInputRefId(),
                            INA_TXN_SERVICE_IS_NOT_REACHABLE, INA_TXN_SERVICE_IS_NOT_REACHABLE, new Throwable()));
        })) {
            HttpConnectionManager mockConnectionManager = mock(HttpConnectionManager.class);
            clientService = new ClientService<>(mockConnectionManager, "http://example.com", "POST", "application/json", new HashMap<>());

            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");

                CommonValidationException exception = Assertions.assertThrows(
                        CommonValidationException.class,
                        () -> clientService.process(request, Map.class));
                Assertions.assertEquals(INA_TXN_SERVICE_IS_NOT_REACHABLE, exception.getCode());
            }
        }
    }

    @Test
    void handleHttpClientErrorExceptionInBulkScenario() {
        ActualTxnAcquirerRequest request = new ActualTxnAcquirerRequest();
        request.setApiInContext(getApiInContext());
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        acquirerTnxMngService = Mockito.spy(new AcquirerTnxMngService(
                messages, acquirerTnxDetailsRepository, auditDetailsRepository, connectionManager, objectMapper, deviceDetailsRepository, merchantDetailsRepository
        ));

        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(request, Object.class)).thenThrow(
                    new HttpClientErrorException(HttpStatus.BAD_REQUEST, "{\"message\":\"Specific error occurred\"}")
            );
        })) {
            HttpConnectionManager mockConnectionManager = mock(HttpConnectionManager.class);
            clientService = new ClientService<>(mockConnectionManager, "http://example.com", "POST", "application/json", new HashMap<>());

            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
                BulkTxnAcquirerInfo bulkTxnAcquirerInfo1 = new BulkTxnAcquirerInfo();
                bulkTxnAcquirerInfo1.setFailedReason("test");
                when(GTMSCommonUtils.copyProperties(any(), any()))
                        .thenReturn(bulkTxnAcquirerInfo1);
                String callingFrom = "bulk";
                when(messages.get(AppErrorConstants.SUCCESS_CODE)).thenReturn("Success");
                ActualTxnObjectResponse response = acquirerTnxMngService.callApiToSendAcquirerRequest(
                        request, "http://example.com", connectionManager, objectMapper, callingFrom);
                assertNotNull(response);
                assertNotNull(response.getOutputData());
            }
        }
    }

    @Test
    void testCallApiToSendAcquirerRequestThrowsDuplicateAcquirerException() {
        ActualTxnAcquirerRequest request = new ActualTxnAcquirerRequest();
        request.setApiInContext(getApiInContext());
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        acquirerTnxMngService = Mockito.spy(new AcquirerTnxMngService(
                messages, acquirerTnxDetailsRepository, auditDetailsRepository, connectionManager, objectMapper, deviceDetailsRepository, merchantDetailsRepository
        ));

        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(request, Object.class)).thenThrow(
                    new HttpClientErrorException(HttpStatus.BAD_REQUEST, "{\"message\":\"Specific error occurred 1113\"}")
            );
        })) {
            HttpConnectionManager mockConnectionManager = mock(HttpConnectionManager.class);
            clientService = new ClientService<>(mockConnectionManager, "http://example.com", "POST", "application/json", new HashMap<>());

            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
                String callingFrom = "createAcquirer";

                CommonValidationException exception = Assertions.assertThrows(
                        CommonValidationException.class,
                        () -> acquirerTnxMngService.callApiToSendAcquirerRequest(
                                request, "http://example.com", connectionManager, objectMapper, callingFrom));

                assertNotNull(exception);
                assertEquals(DUPLICATE_ACQUIRER_NAME_OR_GIVEN_ID, exception.getCode(), "TMS-7006");
            }
        }
    }

    @Test
    void testCallApiToSendAcquirerRequestThrowsInvalidAcquirerIdForTXNException() {
        ActualTxnAcquirerRequest request = new ActualTxnAcquirerRequest();
        request.setApiInContext(getApiInContext());
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        acquirerTnxMngService = Mockito.spy(new AcquirerTnxMngService(
                messages, acquirerTnxDetailsRepository, auditDetailsRepository, connectionManager, objectMapper, deviceDetailsRepository, merchantDetailsRepository
        ));

        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(request, Object.class)).thenThrow(
                    new HttpClientErrorException(HttpStatus.BAD_REQUEST, "{\"message\":\"Specific error occurred 1001\"}")
            );
        })) {
            HttpConnectionManager mockConnectionManager = mock(HttpConnectionManager.class);
            clientService = new ClientService<>(mockConnectionManager, "http://example.com", "POST", "application/json", new HashMap<>());

            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
                String callingFrom = "createAcquirer";

                CommonValidationException exception = Assertions.assertThrows(
                        CommonValidationException.class,
                        () -> acquirerTnxMngService.callApiToSendAcquirerRequest(
                                request, "http://example.com", connectionManager, objectMapper, callingFrom));

                assertNotNull(exception);
                assertEquals(INA_TXN_INVALID_VALID_ACQUIRER_ID, exception.getCode(), "TMS-7031");
            }
        }
    }

    @Test
    void testCallApiToSendAcquirerRequestThrowsTXNServiceNotReachableException() {
        ActualTxnAcquirerRequest request = new ActualTxnAcquirerRequest();
        request.setApiInContext(getApiInContext());
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        acquirerTnxMngService = Mockito.spy(new AcquirerTnxMngService(
                messages, acquirerTnxDetailsRepository, auditDetailsRepository, connectionManager, objectMapper, deviceDetailsRepository, merchantDetailsRepository
        ));

        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(request, Object.class)).thenThrow(
                    new HttpClientErrorException(HttpStatus.BAD_REQUEST, INA_TXN_SERVICE_IS_NOT_REACHABLE)
            );
        })) {
            HttpConnectionManager mockConnectionManager = mock(HttpConnectionManager.class);
            clientService = new ClientService<>(mockConnectionManager, "http://example.com", "POST", "application/json", new HashMap<>());

            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
                String callingFrom = "createAcquirer";

                CommonValidationException exception = Assertions.assertThrows(
                        CommonValidationException.class,
                        () -> acquirerTnxMngService.callApiToSendAcquirerRequest(
                                request, "http://example.com", connectionManager, objectMapper, callingFrom));

                assertNotNull(exception);
                assertEquals(INA_TXN_SERVICE_IS_NOT_REACHABLE, exception.getCode(), "400 "+"TMS-7026");
            }
        }
    }

    @Test
    void bulkAcquirerCreationHandlesDuplicateAcquirers() {
        BulkTxnAcquirerRequest acquirerBulkPayload = getBulkAcquirerRequest();
        acquirerBulkPayload
                .getBulkTxnAcquirerInfos()
                .forEach(bulkTxnAcquirerInfo -> {
                    bulkTxnAcquirerInfo.setPpName("Duplicate Acquirer");
                    bulkTxnAcquirerInfo.setPpId("11");
                });

        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode(String.valueOf(HttpStatus.BAD_REQUEST.value()));
        actualTxnObjectResponse.setApiOutContext(apiOutContext);
        actualTxnObjectResponse.setOutputData(Collections.singletonList(new BulkTxnAcquirerInfo()));
        prepareMockJwt();
        when(acquirerTnxDetailsRepository.saveAll(anyList())).thenReturn(Collections.singletonList(new AcquirerTnxDetails()));
        doReturn(actualTxnObjectResponse).when(acquirerTnxMngService).callApiToSendAcquirerRequest(
                any(ActualTxnAcquirerRequest.class),
                isNull(),
                any(HttpConnectionManager.class),
                any(ObjectMapper.class),
                anyString()
        );

        String jobId = "test-dup-job-id";
        acquirerTnxMngService.bulkAcquirerCreation(jobId, acquirerBulkPayload);
        verify(bulkJobService).markCompleted(anyString(), any());
    }

    @Test
    void processBulkAcquirerCreationCreatesJobSuccessfully() {
        BulkTxnAcquirerRequest request = getBulkAcquirerRequest();
        BulkJobStatus mockStatus = BulkJobStatus.builder()
                .jobId("test-acq-job-id")
                .total(request.getBulkTxnAcquirerInfos().size())
                .status("IN_PROGRESS")
                .build();
        when(bulkJobService.createJob(any(), anyInt())).thenReturn(mockStatus);
        when(bulkJobService.prepareBulkJobStatusResponse(any(), any(), any())).thenReturn(new BulkJobStatusResponse());

        BulkJobStatusResponse response = acquirerTnxMngService.processBulkAcquirerCreation(request);
        assertNotNull(response);
        verify(bulkJobService).createJob(any(), anyInt());
    }

    @Test
    void bulkAcquirerCreationProcessesUniqueAcquirersSuccessfully() {
        BulkTxnAcquirerRequest bulkAcquirerRequest = getBulkAcquirerRequest();
        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode("201");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);
        prepareMockJwt();
        when(acquirerTnxDetailsRepository.saveAll(anyList())).thenReturn(Collections.singletonList(new AcquirerTnxDetails()));
        doReturn(actualTxnObjectResponse).when(acquirerTnxMngService).callApiToSendAcquirerRequest(
                any(ActualTxnAcquirerRequest.class),
                isNull(),
                any(HttpConnectionManager.class),
                any(ObjectMapper.class),
                anyString()
        );
        when(acquirerTnxDetailsRepository.existsByPpNameAndStatus(anyString(), anyString())).thenReturn(false);
        when(acquirerTnxDetailsRepository.existsByPpIdAndStatus(anyInt(), anyString())).thenReturn(false);

        String jobId = "test-acq-job-id";
        acquirerTnxMngService.bulkAcquirerCreation(jobId, bulkAcquirerRequest);
        verify(bulkJobService).markCompleted(anyString(), any());
    }

    @Test
    void testCallApiToSendAcquirerRequestBulkHttpClientErrorWithPattern() {
        ActualTxnAcquirerRequest request = new ActualTxnAcquirerRequest();
        request.setApiInContext(getApiInContext());
        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(any(), any(Class.class))).thenThrow(
                    new HttpClientErrorException(HttpStatus.BAD_REQUEST, "{\"message\":\"Specific error occurred\"}")
            );
        })) {
            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
                mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any())).thenReturn(new BulkTxnAcquirerInfo());
                mockedStatic.when(GTMSCommonUtils::getTimesAndZone).thenReturn("2026-09-25T12:00:00");

                ActualTxnObjectResponse response = acquirerTnxMngService.callApiToSendAcquirerRequest(
                        request, "http://example.com", connectionManager, objectMapper, "bulk");
                assertNotNull(response);
                org.junit.jupiter.api.Assertions.assertEquals("400", response.getApiOutContext().getCode());
            }
        }
    }

    @Test
    void testCallApiToSendAcquirerRequestBulkHttpClientErrorWithoutPattern() {
        ActualTxnAcquirerRequest request = new ActualTxnAcquirerRequest();
        request.setApiInContext(getApiInContext());
        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(any(), any(Class.class))).thenThrow(
                    new HttpClientErrorException(HttpStatus.BAD_REQUEST, "plain error without json")
            );
        })) {
            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
                mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any())).thenReturn(new BulkTxnAcquirerInfo());
                mockedStatic.when(GTMSCommonUtils::getTimesAndZone).thenReturn("2026-09-25T12:00:00");

                ActualTxnObjectResponse response = acquirerTnxMngService.callApiToSendAcquirerRequest(
                        request, "http://example.com", connectionManager, objectMapper, "bulk");
                assertNotNull(response);
                org.junit.jupiter.api.Assertions.assertEquals("400", response.getApiOutContext().getCode());
            }
        }
    }

    @Test
    void testCallApiToSendAcquirerRequestBulkGeneralException() {
        ActualTxnAcquirerRequest request = new ActualTxnAcquirerRequest();
        request.setApiInContext(getApiInContext());
        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(any(), any(Class.class))).thenThrow(
                    new RuntimeException("Connection timed out")
            );
        })) {
            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
                mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any())).thenReturn(new BulkTxnAcquirerInfo());
                mockedStatic.when(GTMSCommonUtils::getTimesAndZone).thenReturn("2026-09-25T12:00:00");

                ActualTxnObjectResponse response = acquirerTnxMngService.callApiToSendAcquirerRequest(
                        request, "http://example.com", connectionManager, objectMapper, "bulk");
                assertNotNull(response);
                org.junit.jupiter.api.Assertions.assertEquals("500", response.getApiOutContext().getCode());
            }
        }
    }

    @Test
    void testCallApiToSendAcquirerRequestDeleteAcquirerSuccess() {
        ActualTxnAcquirerRequest request = new ActualTxnAcquirerRequest();
        request.setApiInContext(getApiInContext());
        request.setPpName("test-pp");
        try (MockedConstruction<ClientService> mocked = mockConstruction(ClientService.class, (mock, context) -> {
            when(mock.process(any(), any(Class.class))).thenReturn(Map.of("code", "201"));
        })) {
            try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
                mockedStatic.when(GTMSCommonUtils::getTimesAndZone).thenReturn("2026-09-25T12:00:00");
                ActualTxnObjectResponse expectedResponse = new ActualTxnObjectResponse();
                when(objectMapper.convertValue(any(), any(Class.class))).thenAnswer(inv -> {
                    Class<?> target = inv.getArgument(1);
                    if (target == Map.class) {
                        return Map.of("code", "201");
                    }
                    return expectedResponse;
                });

                ActualTxnObjectResponse response = acquirerTnxMngService.callApiToSendAcquirerRequest(
                        request, "http://example.com", connectionManager, objectMapper, "deleteAcquirer");
                assertNotNull(response);
            }
        }
    }

    @Test
    void testGetDevicesAssociatedAcquirerDeviceNotFound() {
        GetDeviceAssociatedAcquirerTxns request = new GetDeviceAssociatedAcquirerTxns();
        request.setApiInContext(getApiInContext());
        com.ina.common.model.GTMSCommonRequest commonReq = new com.ina.common.model.GTMSCommonRequest();
        UUID deviceId = UUID.randomUUID();
        commonReq.setId(deviceId);
        request.setGtmsCommonRequest(commonReq);

        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
        Assertions.assertThrows(CommonValidationException.class, () -> acquirerTnxMngService.getDevicesAssociatedAcquirer(request));
    }

    @Test
    void testGetDevicesAssociatedAcquirerWithAcquirers() {
        prepareMockJwt();
        GetDeviceAssociatedAcquirerTxns request = new GetDeviceAssociatedAcquirerTxns();
        request.setApiInContext(getApiInContext());
        com.ina.common.model.GTMSCommonRequest commonReq = new com.ina.common.model.GTMSCommonRequest();
        UUID deviceId = UUID.randomUUID();
        commonReq.setId(deviceId);
        request.setGtmsCommonRequest(commonReq);

        DeviceDetails deviceDetails = getDeviceDetails();
        UUID acqId = UUID.randomUUID();
        deviceDetails.setAcquirerIds(List.of(acqId));
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(deviceDetails));

        AcquirerTnxDetails acquirerDetails = new AcquirerTnxDetails();
        acquirerDetails.setId(acqId);
        acquirerDetails.setStatus("A");
        acquirerDetails.setUpdatedDate(Timestamp.from(Instant.now()));
        when(acquirerTnxDetailsRepository.findByIdAndStatus(any(), anyString())).thenReturn(Optional.of(acquirerDetails));

        AcquirerTnxResponse response = acquirerTnxMngService.getDevicesAssociatedAcquirer(request);
        assertNotNull(response);
    }

    @Test
    void testGetDevicesAssociatedAcquirerEmptyAcquirerIds() {
        prepareMockJwt();
        GetDeviceAssociatedAcquirerTxns request = new GetDeviceAssociatedAcquirerTxns();
        request.setApiInContext(getApiInContext());
        com.ina.common.model.GTMSCommonRequest commonReq = new com.ina.common.model.GTMSCommonRequest();
        UUID deviceId = UUID.randomUUID();
        commonReq.setId(deviceId);
        request.setGtmsCommonRequest(commonReq);

        DeviceDetails deviceDetails = getDeviceDetails();
        deviceDetails.setAcquirerIds(null);
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(deviceDetails));

        AcquirerTnxResponse response = acquirerTnxMngService.getDevicesAssociatedAcquirer(request);
        assertNotNull(response);
    }

    private BulkTxnAcquirerInfo createValidBulkInfo(String rowNo, String ppName, int ppId) {
        BulkTxnAcquirerInfo valid = getBulkAcquirerRequest().getBulkTxnAcquirerInfos().getFirst();
        BulkTxnAcquirerInfo copy = GTMSCommonUtils.copyProperties(BulkTxnAcquirerInfo.class, valid);
        copy.setRowNo(rowNo);
        copy.setPpName(ppName);
        copy.setPpId(""+ppId);
        copy.setFailedReason("");
        return copy;
    }

    @Test
    void testBulkAcquirerCreationWithDuplicatesAndTxnFailureAndBatchException() {
        prepareMockJwt();
        BulkTxnAcquirerRequest request = new BulkTxnAcquirerRequest();
        request.setApiInContext(getApiInContext());

        BulkTxnAcquirerInfo info1 = createValidBulkInfo("1", "Acq1", 101);
        BulkTxnAcquirerInfo info2Duplicate = createValidBulkInfo("1", "Acq1", 101);
        BulkTxnAcquirerInfo info3DbError = createValidBulkInfo("3", "Acq3", 103);
        BulkTxnAcquirerInfo info4TxnFail = createValidBulkInfo("4", "Acq4", 104);
        BulkTxnAcquirerInfo info5TxnEx = createValidBulkInfo("5", "Acq5", 105);

        request.setBulkTxnAcquirerInfos(new ArrayList<>(List.of(info1, info2Duplicate, info3DbError, info4TxnFail, info5TxnEx)));

        when(acquirerTnxDetailsRepository.existsByPpNameAndStatus(argThat("Acq3"::equals), anyString()))
                .thenThrow(new RuntimeException("DB down"));
        when(acquirerTnxDetailsRepository.existsByPpNameAndStatus(argThat(name -> !"Acq3".equals(name)), anyString()))
                .thenReturn(false);
        when(acquirerTnxDetailsRepository.existsByPpIdAndStatus(anyInt(), anyString())).thenReturn(false);

        // txn call for info1: success 201
        ActualTxnObjectResponse successRes = new ActualTxnObjectResponse();
        ApiOutContext successOut = new ApiOutContext();
        successOut.setCode("201");
        successRes.setApiOutContext(successOut);

        // txn call for info4: fail 400
        ActualTxnObjectResponse failRes = new ActualTxnObjectResponse();
        ApiOutContext failOut = new ApiOutContext();
        failOut.setCode("400");
        failRes.setApiOutContext(failOut);
        failRes.setOutputData(createValidBulkInfo("4", "Acq4", 104));

        doReturn(successRes).when(acquirerTnxMngService).callApiToSendAcquirerRequest(
                argThat(r -> r != null && "Acq1".equals(r.getPpName())),
                isNull(), any(), any(), anyString()
        );
        doReturn(failRes).when(acquirerTnxMngService).callApiToSendAcquirerRequest(
                argThat(r -> r != null && "Acq4".equals(r.getPpName())),
                isNull(), any(), any(), anyString()
        );
        doThrow(new RuntimeException("TXN connection reset")).when(acquirerTnxMngService).callApiToSendAcquirerRequest(
                argThat(r -> r != null && "Acq5".equals(r.getPpName())),
                isNull(), any(), any(), anyString()
        );

        when(acquirerTnxDetailsRepository.saveAll(anyList())).thenReturn(List.of(new AcquirerTnxDetails()));

        String jobId = "test-job-errors";
        acquirerTnxMngService.bulkAcquirerCreation(jobId, request);
        verify(bulkJobService).markCompleted(anyString(), any());
    }

    @Test
    void testBulkAcquirerCreationBatchException() {
        prepareMockJwt();
        BulkTxnAcquirerRequest request = new BulkTxnAcquirerRequest();
        request.setApiInContext(getApiInContext());

        BulkTxnAcquirerInfo info1 = createValidBulkInfo("1", "Acq1", 101);

        request.setBulkTxnAcquirerInfos(new ArrayList<>(List.of(info1)));

        when(acquirerTnxDetailsRepository.existsByPpNameAndStatus(anyString(), anyString())).thenReturn(false);
        when(acquirerTnxDetailsRepository.existsByPpIdAndStatus(anyInt(), anyString())).thenReturn(false);

        ActualTxnObjectResponse successRes = new ActualTxnObjectResponse();
        ApiOutContext successOut = new ApiOutContext();
        successOut.setCode("201");
        successRes.setApiOutContext(successOut);

        doReturn(successRes).when(acquirerTnxMngService).callApiToSendAcquirerRequest(
                any(), isNull(), any(), any(), anyString()
        );

        when(acquirerTnxDetailsRepository.saveAll(anyList())).thenThrow(new RuntimeException("Batch insert failure"));

        String jobId = "test-job-batch-ex";
        acquirerTnxMngService.bulkAcquirerCreation(jobId, request);
        verify(bulkJobService).markCompleted(anyString(), any());
    }

    @Test
    void testDeleteAssociatedDeviceMerchantEligibilityUpdateValidationAndBulkEdges() {
        lenient().when(messages.get(any())).thenReturn("msg");

        // 1. deleteAcquirer when device references acquirerId -> ACQUIRER_CANNOT_BE_DELETED
        UUID acqId = UUID.randomUUID();
        AcquirerTnxDetails acq = getAcquirerTnxDetails();
        acq.setId(acqId);
        acq.setStatus("A");
        acq.setEnteredBy("other-user");
        acq.setPpName("AcqName");
        acq.setPpId(101);
        when(acquirerTnxDetailsRepository.findById(acqId)).thenReturn(Optional.of(acq));

        DeviceDetails devWithNull = new DeviceDetails();
        devWithNull.setSerialNumber("SN-0");
        devWithNull.setAcquirerIds(null);
        DeviceDetails devWithAcq = new DeviceDetails();
        devWithAcq.setSerialNumber("SN-1");
        devWithAcq.setAcquirerIds(List.of(acqId));
        when(deviceDetailsRepository.findAllByIsDeletedFalse()).thenReturn(List.of(devWithNull, devWithAcq));

        AcquirerTnxDeleteRequest delReq = new AcquirerTnxDeleteRequest();
        delReq.setApiInContext(getApiInContext());
        delReq.setGtmsCommonRequest(new com.ina.common.model.GTMSCommonRequest());
        delReq.getGtmsCommonRequest().setId(acqId);
        CommonValidationException delEx = Assertions.assertThrows(CommonValidationException.class,
                () -> acquirerTnxMngService.deleteAcquirer(delReq));
        Assertions.assertEquals(ACQUIRER_CANNOT_BE_DELETED, delEx.getCode());

        // 2. MERCHANT role ineligible vs eligible + validateUpdateAcquirerRequest mismatches
        try {
            prepareMockJwtForMerchant(UUID.randomUUID());
            CommonValidationException inelig = Assertions.assertThrows(CommonValidationException.class,
                    () -> acquirerTnxMngService.deleteAcquirer(delReq));
            Assertions.assertEquals(MERCHANT_NOT_ELIGIBLE_FOR_ACQUIRER, inelig.getCode());

            acq.setEnteredBy(GTMSCommonUtils.getUserName());
            AcquirerTnxRequest updReq = new AcquirerTnxRequest();
            updReq.setApiInContext(getApiInContext());
            updReq.setGtmsCommonRequest(delReq.getGtmsCommonRequest());
            AcquirerTnXInfo updInfo = AcquirerTnXInfo.builder().ppName("Different").ppId("101").build();
            updReq.setAcquirerTnXInfo(updInfo);
            CommonValidationException ppNameEx = Assertions.assertThrows(CommonValidationException.class,
                    () -> acquirerTnxMngService.updateAcquirer(updReq));
            Assertions.assertEquals(PP_NAME_NOT_MATCH, ppNameEx.getCode());

            updInfo.setPpName("AcqName");
            updInfo.setPpId("999");
            CommonValidationException ppIdEx = Assertions.assertThrows(CommonValidationException.class,
                    () -> acquirerTnxMngService.updateAcquirer(updReq));
            Assertions.assertEquals(PP_ID_NOT_MATCH, ppIdEx.getCode());
        } finally {
            SecurityContextHolder.clearContext();
        }

        // 3. processBulkAcquirerCreation + DB existsByPpName / existsByPpId + audit saveAll catch + outer catch
        prepareMockJwt();
        BulkTxnAcquirerRequest bulkReq = new BulkTxnAcquirerRequest();
        bulkReq.setApiInContext(getApiInContext());
        BulkTxnAcquirerInfo dupName = createValidBulkInfo("1", "ExistingName", 201);
        BulkTxnAcquirerInfo dupPpId = createValidBulkInfo("2", "FreshName", 202);
        BulkTxnAcquirerInfo okInfo = createValidBulkInfo("3", "OkAcq", 203);
        bulkReq.setBulkTxnAcquirerInfos(List.of(dupName, dupPpId, okInfo));

        when(bulkJobService.createJob(any(), anyInt())).thenReturn(BulkJobStatus.builder().jobId("job-acq-1").build());
        when(bulkJobService.prepareBulkJobStatusResponse(any(), any(), any())).thenReturn(new BulkJobStatusResponse());
        doAnswer(inv -> { ((Runnable) inv.getArgument(0)).run(); return null; }).when(bulkExecutor).execute(any());
        when(acquirerTnxDetailsRepository.existsByPpNameAndStatus("ExistingName", "A")).thenReturn(true);
        when(acquirerTnxDetailsRepository.existsByPpNameAndStatus("FreshName", "A")).thenReturn(false);
        when(acquirerTnxDetailsRepository.existsByPpNameAndStatus("OkAcq", "A")).thenReturn(false);
        when(acquirerTnxDetailsRepository.existsByPpIdAndStatus(202, "A")).thenReturn(true);
        when(acquirerTnxDetailsRepository.existsByPpIdAndStatus(203, "A")).thenReturn(false);

        ActualTxnObjectResponse okTxn = new ActualTxnObjectResponse();
        ApiOutContext okOut = new ApiOutContext();
        okOut.setCode("201");
        okTxn.setApiOutContext(okOut);
        doReturn(okTxn).when(acquirerTnxMngService).callApiToSendAcquirerRequest(any(), any(), any(), any(), anyString());
        when(acquirerTnxDetailsRepository.saveAll(anyList())).thenReturn(List.of(acq));
        doThrow(new RuntimeException("audit err")).when(auditDetailsRepository).saveAll(anyList());

        assertNotNull(acquirerTnxMngService.processBulkAcquirerCreation(bulkReq));

        BulkTxnAcquirerRequest nullBulk = new BulkTxnAcquirerRequest();
        nullBulk.setApiInContext(getApiInContext());
        acquirerTnxMngService.bulkAcquirerCreation("job-acq-null", nullBulk);
        verify(bulkJobService).markCompleted(eq("job-acq-null"), any());
    }
}

