package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiInContext;
import com.ina.common.model.GTMSCommonRequest;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.entity.StoreDetails;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.store.*;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.StoreDetailsRepository;
import com.ina.gtms.repository.MaxDeviceCountRequestRepository;
import com.ina.gtms.utils.GTMSCommonUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.util.AssertionErrors.*;

@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
class StoreMngServiceTest {

    @InjectMocks
    StoreMngService storeMngService;

    @Mock
    StoreDetailsRepository storeDetailsRepository;

    @Mock
    MerchantDetailsRepository merchantDetailsRepository;

    @Mock
    private InaPayMessages messages;

    @Mock
    SecurityContext securityContext;

    @Mock
    Authentication authentication;

    @Mock
    AuditDetailsRepository auditDetailsRepository;

    @Mock
    DeviceDetailsRepository deviceDetailsRepository;

    @Mock
    MaxDeviceCountRequestRepository maxDeviceCountRequestRepository;

    @Mock
    Jwt jwt;

    @Test
    void testCreateStoreExceptionWIthDuplicateStoreName() {
        CreateStoreRequest storeRequest = new CreateStoreRequest();
        storeRequest.setApiInContext(createApiInContext());
        storeRequest.setStoreInfo(createStoreInfo());
        storeRequest.setEventType(EventType.ACQUIRER);

        Mockito.when(storeDetailsRepository.existsByMerchantIdAndNameAndIsDeleted(any(), any(), any()))
                .thenReturn(Boolean.TRUE);
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(),eq(false)))
                .thenReturn(Optional.of(mock(MerchantDetails.class)));

        when(messages.get(any())).thenReturn(DUPLICATE_STORE_NAME);

        CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class,
                () -> storeMngService.createStore(storeRequest)
        );
        assertEquals(DUPLICATE_STORE_NAME, thrown.getCode(), DUPLICATE_STORE_NAME);
    }

    @Test
    void testCreateStore() {
        prepareMockJwt();
        CreateStoreRequest storeRequest = new CreateStoreRequest();
        storeRequest.setApiInContext(createApiInContext());
        storeRequest.setStoreInfo(createStoreInfo());
        storeRequest.setEventType(EventType.ACQUIRER);
        StoreInfo storeInfo = createStoreInfo();
        StoreDetails persistedStore = createStoreDetails(storeInfo);
        persistedStore.setId(UUID.randomUUID());
        persistedStore.setMaxDeviceCount(10);
        persistedStore.setCurrentDeviceCount(5);
        doReturn(persistedStore).when(storeDetailsRepository).save(any(StoreDetails.class));
        when(storeDetailsRepository.existsByMerchantIdAndNameAndIsDeleted(any(), any(), any()))
                .thenReturn(Boolean.FALSE);
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.ofNullable(getMerchantDetails()));
        when(auditDetailsRepository.save(any())).thenReturn(AuditDetails.builder().changeset(Changeset.builder().build()).build());
        StoreResponse storeResponse = storeMngService.createStore(storeRequest);
        assertNotNull(storeResponse.getApiOutContext().getMessage(), storeResponse);
    }

    @Test
    void testCreateStoreThrowsMerchantNotFound() {
        CreateStoreRequest storeRequest = new CreateStoreRequest();
        storeRequest.setApiInContext(createApiInContext());
        storeRequest.setStoreInfo(createStoreInfo());
        storeRequest.setEventType(EventType.ACQUIRER);

        CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class,
                () -> storeMngService.createStore(storeRequest)
        );
        assertEquals(INVALID_MERCHANT_ID, thrown.getCode(), INVALID_MERCHANT_ID);
    }

    @Test
    void testGetStoreDetailsByIdInvalidStoreId() {

        when(storeDetailsRepository.findByIdAndIsDeleted(any(), any(Boolean.class)))
                .thenReturn(Optional.empty());
        GetStoreRequest storeRequest = new GetStoreRequest();
        storeRequest.setGtmsCommonRequest(createGtmsCommonRequest());
        storeRequest.setApiInContext(getApiInContext());
        CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class,
                () -> storeMngService.getStoreDetailsById(storeRequest)
        );
        assertEquals(INVALID_STORE_ID, thrown.getCode(), INVALID_STORE_ID);
    }

    @Test
    void testGetStoreDetailsById() {
        StoreInfo storeInfo = createStoreInfo();
        StoreDetails persistedStore = createStoreDetails(storeInfo);
        persistedStore.setId(UUID.randomUUID());
        GetStoreRequest storeRequest = new GetStoreRequest();
        storeRequest.setGtmsCommonRequest(createGtmsCommonRequest());
        storeRequest.setApiInContext(getApiInContext());
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), any(Boolean.class)))
                .thenReturn(Optional.of(persistedStore));
        StoreResponse storeResponse = storeMngService.getStoreDetailsById(storeRequest);
        assertNotNull(storeResponse.getApiOutContext().getMessage(), storeResponse);
    }

    @Test
    void testUpdateStoreInvalidStoreId() {
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), any(Boolean.class)))
                .thenReturn(Optional.empty());
        StoreRequest storeRequest = createStoreRequest();
        CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class,
                () -> storeMngService.updateStore(storeRequest)
        );
        assertEquals(INVALID_STORE_ID, thrown.getCode(), INVALID_STORE_ID);
    }

    @Test
    void testUpdateStore() {
        prepareMockJwt();
        StoreInfo storeInfo = createStoreInfo();
        StoreDetails persistedStore = createStoreDetails(storeInfo);
        persistedStore.setId(UUID.randomUUID());
        doReturn(persistedStore).when(storeDetailsRepository).save(any(StoreDetails.class));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), any(Boolean.class)))
                .thenReturn(Optional.of(persistedStore));
        StoreResponse storeResponse = storeMngService.updateStore(createStoreRequest());
        assertNotNull(storeResponse.getApiOutContext().getMessage(), storeResponse);
    }

    @Test
    void testDeleteStoreInvalidStoreId() {
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), any(Boolean.class)))
                .thenReturn(Optional.empty());
        CommonDeleteRequest storeRequest = getCommonDeleteRequest();
        CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class,
                () -> storeMngService.deleteStore(storeRequest)
        );
        assertEquals(INVALID_STORE_ID, thrown.getCode(), INVALID_STORE_ID);
    }

    @Test
    void testDeleteStore() {
        prepareMockJwt();
        StoreInfo storeInfo = createStoreInfo();
        CommonDeleteRequest storeRequest = getCommonDeleteRequest();
        StoreDetails persistedStore = createStoreDetails(storeInfo);
        persistedStore.setId(UUID.randomUUID());
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), any(Boolean.class)))
                .thenReturn(Optional.of(persistedStore));
        when(maxDeviceCountRequestRepository
                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(),any())).thenReturn(Optional.empty());
        DeviceDetails deviceDetails = new DeviceDetails();
        deviceDetails.setIsDeleted(Boolean.FALSE);
        when(deviceDetailsRepository.findAllByStoreId(any())).thenReturn(Optional.empty());
        doReturn(persistedStore).when(storeDetailsRepository).save(any(StoreDetails.class));
        when(auditDetailsRepository.save(any())).thenReturn(AuditDetails.builder().changeset(Changeset.builder().build()).build());
        StoreResponse storeResponse = storeMngService.deleteStore(storeRequest);
        assertNotNull(storeResponse.getApiOutContext().getMessage(), storeResponse);
    }

    @Test
    void testDeleteStoreDeviceCannotDeleted() {
        StoreInfo storeInfo = createStoreInfo();
        StoreDetails persistedStore = createStoreDetails(storeInfo);
        persistedStore.setId(UUID.randomUUID());
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), any(Boolean.class)))
                .thenReturn(Optional.of(persistedStore));
        DeviceDetails deviceDetails = new DeviceDetails();
        deviceDetails.setIsDeleted(Boolean.FALSE);
        when(deviceDetailsRepository.findAllByStoreId(any())).thenReturn(Optional.of(List.of(deviceDetails)));
        when(maxDeviceCountRequestRepository
                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(),any())).thenReturn(Optional.empty());
        CommonDeleteRequest storeRequest = getCommonDeleteRequest();
        CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class,
                () -> storeMngService.deleteStore(storeRequest)
        );
        assertEquals(STORE_DEVICE_CAN_NOT_DELETED, thrown.getCode(), STORE_DEVICE_CAN_NOT_DELETED);
    }

    @Test
    void testGetAllStores() {
        StoreInfo storeInfo = createStoreInfo();
        StoreDetails persistedStore = createStoreDetails(storeInfo);
        persistedStore.setId(UUID.randomUUID());
        GetAllStoreRequest setAllStoreRequest = new GetAllStoreRequest();
        setAllStoreRequest.setApiInContext(getApiInContext());
        when(storeDetailsRepository.findAllByIsDeletedFalse()).thenReturn(List.of(persistedStore));
        StoreResponse storeResponse = storeMngService.getAllStores(setAllStoreRequest);
        assertNotNull(storeResponse.getApiOutContext().getMessage(), storeResponse);
    }

    @Test
    void testMerchantAssociatedStores() {
        GetMerchantAssociatedStoreRequest storeInfo = new GetMerchantAssociatedStoreRequest();
        storeInfo.setGtmsCommonRequest(getGtmsCommonRequest());
        storeInfo.setApiInContext(getApiInContext());
        StoreDetails persistedStore = createStoreDetails(new StoreInfo());
        persistedStore.setIsDeleted(Boolean.FALSE);
        persistedStore.setId(UUID.randomUUID());

        when(merchantDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.of(mock(MerchantDetails.class)));
        when(storeDetailsRepository.findByMerchantId(any())).thenReturn(Optional.of(List.of(persistedStore)));
        StoreResponse storeResponse = storeMngService.getAllMerchantAssociatedStores(storeInfo);
        assertNotNull(storeResponse.getApiOutContext().getMessage(), storeResponse);

    }

    @Test
    void testInvalidMerchantIdAssociatedStores() {
        StoreInfo storeInfo = createStoreInfo();
        StoreDetails persistedStore = createStoreDetails(storeInfo);
        persistedStore.setIsDeleted(Boolean.TRUE);
        persistedStore.setId(UUID.randomUUID());

        when(merchantDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.empty());
        GetMerchantAssociatedStoreRequest storeRequest = new GetMerchantAssociatedStoreRequest();
        storeRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        storeRequest.setApiInContext(getApiInContext());
        CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class,
                () -> storeMngService.getAllMerchantAssociatedStores(storeRequest)
        );
        assertEquals(INVALID_MERCHANT_ID, thrown.getCode(), INVALID_MERCHANT_ID);
    }

    StoreDetails createStoreDetails(StoreInfo storeInfo) {
        StoreDetails persistedStore = GTMSCommonUtils.copyProperties(StoreDetails.class, storeInfo);
        persistedStore.setId(UUID.randomUUID());
        if (storeInfo.getHeartBeatTimeInterval() != null) {
            persistedStore.setHeartBeatTimeInterval(Integer.parseInt(storeInfo.getHeartBeatTimeInterval()));
        }
        return persistedStore;
    }

    ApiInContext createApiInContext() {
        ApiInContext apiInContext = new ApiInContext();
        apiInContext.setInputRefId("123456");
        apiInContext.setTimeStamp("2023-10-01T10:00:00");
        return apiInContext;
    }

    StoreInfo createStoreInfo() {
        StoreInfo storeInfo = new StoreInfo();
        storeInfo.setArea("Hyderabad");
        storeInfo.setLocality("telangana");
        storeInfo.setName("Zyro");
        storeInfo.setMerchantId(String.valueOf(UUID.randomUUID()));
        storeInfo.setState("telangana");
        storeInfo.setContactEmail("abc@gmail.com");
        storeInfo.setContactPhone("000000");
        storeInfo.setHeartBeatTimeInterval("1");
        storeInfo.setMerchantName("zyro");
        storeInfo.setMaxDeviceCount("10");
        return storeInfo;
    }

    GTMSCommonRequest createGtmsCommonRequest() {
        GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
        gtmsCommonRequest.setId(UUID.randomUUID());
        return gtmsCommonRequest;
    }

    StoreRequest createStoreRequest() {
        StoreRequest storeRequest = new StoreRequest();
        storeRequest.setApiInContext(createApiInContext());
        storeRequest.setEventType(EventType.ACQUIRER);
        storeRequest.setHeartBeatTimeInterval("10");
        storeRequest.setGtmsCommonRequest(createGtmsCommonRequest());
        return storeRequest;
    }

    void mockSecurity() {
        SecurityContextHolder.setContext(securityContext);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(jwt);
        when(jwt.getClaims()).thenReturn(Map.of("sid", "12345678"));
    }

    @Test
    void testStoreLimitPendingDeleteMerchantCleanupAndAssociatedEmpty() {
        lenient().when(messages.get(any())).thenReturn("msg");

        // 1. createStore exceeds currentDeviceCount -> CommonFileUploadException
        CreateStoreRequest createReq = new CreateStoreRequest();
        createReq.setApiInContext(createApiInContext());
        StoreInfo limitInfo = createStoreInfo();
        limitInfo.setMaxDeviceCount("20");
        createReq.setStoreInfo(limitInfo);
        MerchantDetails limitedMerch = getMerchantDetails();
        limitedMerch.setCurrentDeviceCount(5);
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), eq(false))).thenReturn(Optional.of(limitedMerch));
        when(storeDetailsRepository.existsByMerchantIdAndNameAndIsDeleted(any(), any(), any())).thenReturn(false);
        Assertions.assertThrows(com.ina.gtms.exception.CommonFileUploadException.class,
                () -> storeMngService.createStore(createReq));

        // 2. deleteStore with pending maxDeviceCount request -> STORE_HAS_PENDING_REQUEST
        UUID storeId = UUID.randomUUID();
        UUID merchId = UUID.randomUUID();
        CommonDeleteRequest delReq = new CommonDeleteRequest();
        delReq.setApiInContext(createApiInContext());
        delReq.setEventType(EventType.STORE);
        delReq.setEventSubType(com.ina.gtms.enums.EventSubType.DELETE);
        GTMSCommonRequest cr = new GTMSCommonRequest();
        cr.setId(storeId);
        delReq.setGtmsCommonRequest(cr);

        StoreDetails store = createStoreDetails(createStoreInfo());
        store.setId(storeId);
        store.setMerchantId(merchId);
        store.setMaxDeviceCount(3);
        store.setIsDeleted(false);
        store.setUpdatedTs(new java.sql.Timestamp(System.currentTimeMillis()));

        prepareMockJwt();
        when(storeDetailsRepository.findByIdAndIsDeleted(storeId, false)).thenReturn(Optional.of(store));
        when(maxDeviceCountRequestRepository.findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(
                storeId, com.ina.gtms.enums.MaxDeviceCountRequestStatus.PENDING))
                .thenReturn(Optional.of(new com.ina.gtms.entity.MaxDeviceCountRequestDetails()));
        CommonValidationException pendingEx = Assertions.assertThrows(CommonValidationException.class,
                () -> storeMngService.deleteStore(delReq));
        Assertions.assertEquals(STORE_HAS_PENDING_REQUEST, pendingEx.getCode());

        // 3. deleteStore succeeds with deleted device & restores merchant currentDeviceCount
        when(maxDeviceCountRequestRepository.findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(
                storeId, com.ina.gtms.enums.MaxDeviceCountRequestStatus.PENDING))
                .thenReturn(Optional.empty());
        DeviceDetails deletedDev = new DeviceDetails();
        deletedDev.setIsDeleted(true);
        when(deviceDetailsRepository.findAllByStoreId(storeId)).thenReturn(Optional.of(List.of(deletedDev)));
        MerchantDetails mRestore = getMerchantDetails();
        mRestore.setId(merchId);
        mRestore.setCurrentDeviceCount(5);
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchId, false)).thenReturn(Optional.of(mRestore));
        when(merchantDetailsRepository.save(any())).thenReturn(mRestore);
        Assertions.assertNotNull(storeMngService.deleteStore(delReq));
        Assertions.assertEquals(8, mRestore.getCurrentDeviceCount());

        // 4. getAllStores as MERCHANT (filters matching vs non-matching) & empty associated stores
        StoreDetails otherStore = createStoreDetails(createStoreInfo());
        otherStore.setId(UUID.randomUUID());
        otherStore.setMerchantId(UUID.randomUUID());
        otherStore.setUpdatedTs(new java.sql.Timestamp(System.currentTimeMillis()));
        try {
            prepareMockJwtForMerchant(merchId);
            when(storeDetailsRepository.findAllByIsDeletedFalse()).thenReturn(List.of(store, otherStore));
            GetAllStoreRequest allStoreReq = new GetAllStoreRequest();
            allStoreReq.setApiInContext(createApiInContext());
            StoreResponse allRes = storeMngService.getAllStores(allStoreReq);
            Assertions.assertEquals(1, ((List<?>) allRes.getOutputData()).size());

            StoreDetails deletedStore = createStoreDetails(createStoreInfo());
            deletedStore.setIsDeleted(true);
            when(storeDetailsRepository.findByMerchantId(merchId)).thenReturn(Optional.of(List.of(deletedStore)));
            GetMerchantAssociatedStoreRequest assocReq = new GetMerchantAssociatedStoreRequest();
            assocReq.setApiInContext(createApiInContext());
            GTMSCommonRequest assocCr = new GTMSCommonRequest();
            assocCr.setId(merchId);
            assocReq.setGtmsCommonRequest(assocCr);
            CommonValidationException emptyEx = Assertions.assertThrows(CommonValidationException.class,
                    () -> storeMngService.getAllMerchantAssociatedStores(assocReq));
            Assertions.assertEquals(MERCHANT_ASSOCIATED_STORES_NOT_FOUND, emptyEx.getCode());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

}

