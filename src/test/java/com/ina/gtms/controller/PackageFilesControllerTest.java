package com.ina.gtms.controller;

import com.ina.common.model.Request;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.packagefiles.PackageFilesUpdateRequest;
import com.ina.gtms.model.packagefiles.PackageFilesInfo;
import com.ina.gtms.model.packagefiles.PackageFilesResponse;
import com.ina.gtms.model.packagefiles.PackageFilesCreateRequest;
import com.ina.gtms.model.packagefiles.PackageFilesIndividualDeleteRequest;
import com.ina.gtms.model.common.GetRequest;
import com.ina.gtms.service.PackageFilesService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getPackageFilesResponse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PackageFilesControllerTest {

    @Mock
    private PackageFilesService packageFilesService;

    @InjectMocks
    private PackageFilesController packageFilesController;

    List<MultipartFile> listOfFiles = getListOfFiles();

    @Test
    void testAddPackageFiles(){
        PackageFilesCreateRequest packageFilesCreateRequest = new PackageFilesCreateRequest();
        packageFilesCreateRequest.setApiInContext(getApiInContext());
        packageFilesCreateRequest.setPackageFilesInfo(PackageFilesInfo.builder().merchantId(String.valueOf(UUID.randomUUID())).build());
        when(packageFilesService.addPackageFiles(any(), any())).thenReturn(getPackageFilesResponse("null"));
        PackageFilesResponse response = packageFilesController.addPackageFiles(packageFilesCreateRequest, listOfFiles);
        assertNotNull(response);
        assertEquals(packageFilesCreateRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchPackageFilesById(){
        GetRequest getRequest = new GetRequest();
        getRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        getRequest.setApiInContext(getApiInContext());
        when(packageFilesService.fetchPackageFilesById(getRequest)).thenReturn(getPackageFilesResponse(getPackageFiles()));
        PackageFilesResponse response = packageFilesController.fetchPackageFilesById(getRequest);
        assertNotNull(response);
        assertNotNull(getRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testUpdatePackageFiles(){
        PackageFilesUpdateRequest packageFilesUpdateRequest = getPackageFilesUpdateRequest();
        when(packageFilesService.updatePackageFiles(any(), anyList())).thenReturn(getPackageFilesResponse(getPackageFiles()));
        PackageFilesResponse response = packageFilesController.updatePackageFiles(packageFilesUpdateRequest, listOfFiles);
        assertNotNull(response);
        assertNotNull(packageFilesUpdateRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testDeletePackageFiles(){
        CommonDeleteRequest packageFilesDeleteRequest = getCommonDeleteRequest();
        when(packageFilesService.deletePackageFiles(packageFilesDeleteRequest)).thenReturn(getPackageFilesResponse(""));
        PackageFilesResponse response = packageFilesController.deletePackageFiles(packageFilesDeleteRequest);
        assertNotNull(response);
        assertNotNull(packageFilesDeleteRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchAllPackageFiles(){
        Request request = new Request();
        request.setApiInContext(getApiInContext());
        when(packageFilesService.fetchAllPackageFiles(request)).thenReturn(getPackageFilesResponse(""));
        PackageFilesResponse response = packageFilesController.fetchAllPackageFiles(request);
        assertNotNull(response);
        assertNotNull(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchPackageFilesByMerchantId(){
        GetRequest getRequest = new GetRequest();
        getRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        getRequest.setApiInContext(getApiInContext());
        when(packageFilesService.fetchPackageFilesByMerchantId(getRequest)).thenReturn(getPackageFilesResponse(getPackageFiles()));
        PackageFilesResponse response = packageFilesController.fetchPackageFilesByMerchantId(getRequest);
        assertNotNull(response);
        assertNotNull(getRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testDeleteIndividualPackageFiles(){
        PackageFilesIndividualDeleteRequest request = getPackageFilesIndividualDeleteRequest();
        when(packageFilesService.deleteIndividualPackageFiles(any())).thenReturn(getPackageFilesResponse(""));
        PackageFilesResponse response = packageFilesController.deleteIndividualPackageFiles(request);
        assertNotNull(response);
        assertNotNull(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

}
