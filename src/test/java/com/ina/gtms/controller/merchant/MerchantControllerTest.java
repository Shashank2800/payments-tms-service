package com.ina.gtms.controller.merchant;

import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.bulkupdates.bulkmerchant.BulkMerchantRequest;
import com.ina.gtms.model.merchant.*;
import com.ina.gtms.service.MerchantService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
class MerchantControllerTest {

    @Mock
    private MerchantService merchantService;

    @InjectMocks
    private MerchantController merchantController;

    @Test
    void create() {
        MerchantCreateRequest merchantRequest = new MerchantCreateRequest();
        merchantRequest.setApiInContext(getApiInContext());
        merchantRequest.setMerchantInfo(new MerchantInfo());
        when(merchantService.addMerchant(merchantRequest))
                .thenReturn(new MerchantResponse());
        MerchantResponse merchantResponse = merchantController.create(merchantRequest);
        assertNotNull(merchantResponse);
    }

    @Test
    void delete() {
        CommonDeleteRequest merchantRequest = getCommonDeleteRequest();
        when(merchantService.delete(merchantRequest))
                .thenReturn(new MerchantResponse());
        MerchantResponse delete = merchantController.delete(merchantRequest);
        assertNotNull(delete);
    }

    @Test
    void getMerchant() {
        MerchantGetRequest merchantGetRequest = new MerchantGetRequest();
        merchantGetRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        merchantGetRequest.setApiInContext(getApiInContext());
        when(merchantService.getMerchant(merchantGetRequest))
                .thenReturn(new MerchantResponse());
        MerchantResponse getMerchantRes = merchantController.getMerchant(merchantGetRequest);
        assertNotNull(getMerchantRes);
    }

    @Test
    void update() {
        MerchantUpdateRequest merchantUpdateRequest = getMerchantUpdateRequest();
        when(merchantService.updateMerchant(merchantUpdateRequest))
                .thenReturn(new MerchantResponse());
        MerchantResponse updateMerchantResponse = merchantController.update(merchantUpdateRequest);
        assertNotNull(updateMerchantResponse);
    }

    @Test
    void getAllMerchants() {
        MerchantGetAllRequest merchantRequest = new MerchantGetAllRequest();
        merchantRequest.setApiInContext(getApiInContext());
        when(merchantService.getAllMerchants(merchantRequest))
                .thenReturn(new MerchantResponse());
        MerchantResponse getAllMerchants = merchantController.getAllMerchants(merchantRequest);
        assertNotNull(getAllMerchants);
    }

    @Test
    void testGetAllMerchantWithStores() {
        GetAllMerchantWithStoresRequest request = new GetAllMerchantWithStoresRequest();
        request.setApiInContext(getApiInContext());
        when(merchantService.getAllMerchantWithStores(request))
                .thenReturn(new MerchantResponse());
        MerchantResponse response = merchantController.getAllMerchantWithStores(request);
        assertNotNull(response);
    }

    @Test
    void bulkMerchantCreation() {
        BulkMerchantRequest bulkMerchantRequest = new BulkMerchantRequest();
        when(merchantService.processBulkMerchantCreation(bulkMerchantRequest))
                .thenReturn(new BulkJobStatusResponse());
        BulkJobStatusResponse bulkRes = merchantController.bulkMerchantCreation(bulkMerchantRequest);
        assertNotNull(bulkRes);
    }

    @Test
    void testUpdateMerchantStatusActiveOrInActive(){
        UpdateMerchantStatusRequest request = getUpdateMerchantStatusRequest();
        when(merchantService.updateMerchantStatusActiveOrInActive(any())).thenReturn(new MerchantResponse());
        MerchantResponse merchantResponse = merchantController.updateMerchantStatusActiveOrInActive(request);
        assertNotNull(merchantResponse);
    }

    @Test
    void testPushUpdateToAllMerchants(){
        PushUpdateToAllMerchantsRequest request = getPushUpdateToAllMerchantsRequest();
        when(merchantService.pushUpdateToAllMerchants(any())).thenReturn(new MerchantResponse());
        MerchantResponse merchantResponse = merchantController.pushUpdateToAllMerchants(request);
        assertNotNull(merchantResponse);
    }

}