package com.ina.gtms.controller;

import com.ina.common.model.GTMSCommonRequest;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.store.*;
import com.ina.gtms.service.StoreMngService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

import static com.ina.gtms.constants.GTMSCommonTestUtils.getApiInContext;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getGtmsCommonRequest;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getCommonDeleteRequest;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
class StoreMngControllerTest {

    @InjectMocks
    private StoreMngController storeMngController;

    @Mock
    private StoreMngService storeMngService;

    @Test
    void createStore() {
        CreateStoreRequest storeRequest = new CreateStoreRequest();
        storeRequest.setApiInContext(getApiInContext());
        storeRequest.setStoreInfo(new StoreInfo());
        storeRequest.setEventType(EventType.ACQUIRER);
        storeRequest.setEventSubType(EventSubType.CREATE);
        when(storeMngService.createStore(storeRequest))
                .thenReturn(new StoreResponse());
        StoreResponse storeResponse = storeMngController.createStore(storeRequest);
        assertNotNull(storeResponse);
    }

    @Test
    void getStoreDetailsById() {
        GetStoreRequest storeRequest = new GetStoreRequest();
        storeRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        when(storeMngService.getStoreDetailsById(storeRequest))
                .thenReturn(new StoreResponse());
        StoreResponse storeResponse = storeMngController.getStoreDetailsById(storeRequest);
        assertNotNull(storeResponse);
    }

    @Test
    void updateStore() {
        StoreRequest storeRequest = createStoreRequest();
        when(storeMngService.updateStore(storeRequest))
                .thenReturn(new StoreResponse());
        StoreResponse storeResponse = storeMngController.updateStore(storeRequest);
        assertNotNull(storeResponse);
    }

    @Test
    void deleteStore() {
        CommonDeleteRequest storeRequest = getCommonDeleteRequest();

        when(storeMngService.deleteStore(storeRequest))
                .thenReturn(new StoreResponse());
        StoreResponse storeResponse = storeMngController.deleteStore(storeRequest);
        assertNotNull(storeResponse);
    }

    @Test
    void getAllStores() {
        GetAllStoreRequest storeRequest = new GetAllStoreRequest();
        storeRequest.setApiInContext(getApiInContext());
        when(storeMngService.getAllStores(storeRequest))
                .thenReturn(new StoreResponse());
        StoreResponse storeResponse = storeMngController.getAllStores(storeRequest);
        assertNotNull(storeResponse);
    }

    @Test
    void getAllMerchantAssociatedStores() {
        GetMerchantAssociatedStoreRequest storeRequest = new GetMerchantAssociatedStoreRequest();
        storeRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        when(storeMngService.getAllMerchantAssociatedStores(storeRequest))
                .thenReturn(new StoreResponse());
        StoreResponse storeResponse = storeMngController.getAllMerchantAssociatedStores(storeRequest);
        assertNotNull(storeResponse);
    }

    StoreRequest createStoreRequest() {
        StoreRequest storeRequest = new StoreRequest();
        storeRequest.setApiInContext(getApiInContext());
        storeRequest.setEventType(EventType.ACQUIRER);
        storeRequest.setGtmsCommonRequest(new GTMSCommonRequest());
        return storeRequest;
    }
}