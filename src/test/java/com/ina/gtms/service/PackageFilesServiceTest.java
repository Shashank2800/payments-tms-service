package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.Request;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.aws.service.AmazonS3Service;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.PackageFiles;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.common.GetRequest;
import com.ina.gtms.model.packagefiles.*;
import com.ina.gtms.model.schedulepackagefiles.FilesInfo;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.PackageFilesRepository;
import com.ina.gtms.repository.SchedulePackageFilesRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PackageFilesServiceTest {

    @Mock
    private PackageFilesRepository packageFilesRepository;

    @Mock
    private MerchantDetailsRepository merchantDetailsRepository;

    @Mock
    private AuditDetailsRepository auditDetailsRepository;

    @Mock
    private SchedulePackageFilesRepository schedulePackageFilesRepository;

    @Mock
    private InaPayMessages messages;

    @Mock
    private AmazonS3Service amazonS3Service;

    @InjectMocks
    private PackageFilesService packageFilesService;

    List<MultipartFile> listOfFiles = getListOfFiles();

    @Test
    void testAddPackageFilesSuccess() {
        PackageFilesCreateRequest packageFilesCreateRequest = getPackageFilesCreateRequest();
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(mock(MerchantDetails.class)));
        when(packageFilesRepository.save(any())).thenReturn(getPackageFiles());
        packageFilesService.evaluate(packageFilesCreateRequest);
        PackageFilesResponse response = packageFilesService.addPackageFiles(packageFilesCreateRequest, listOfFiles);
        assertNotNull(response);
        verify(packageFilesRepository).save(any(PackageFiles.class));
        verify(auditDetailsRepository).save(any(AuditDetails.class));
    }

    @Test
    void testAddPackageFilesWithInvalidMerchantId() {
        PackageFilesCreateRequest packageFilesCreateRequest = getPackageFilesCreateRequest();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> packageFilesService.addPackageFiles(packageFilesCreateRequest, listOfFiles));
        assertNotNull(exception);
        assertEquals(INVALID_MERCHANT_ID, exception.getCode());
    }

    @Test
    void testAddPackageFilesWithAlreadyExist() {
        PackageFilesCreateRequest packageFilesCreateRequest = getPackageFilesCreateRequest();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(mock(MerchantDetails.class)));
        when(packageFilesRepository.findByMerchantIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(List.of(getPackageFiles())));
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> packageFilesService.addPackageFiles(packageFilesCreateRequest, listOfFiles));
        assertNotNull(exception);
        assertEquals(PACKAGE_FILES_ALREADY_EXISTS, exception.getCode());
    }

    @Test
    void testFetchPackageFilesByIdSuccess() {
        GetRequest getRequest = new GetRequest();
        getRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        getRequest.setApiInContext(getApiInContext());
        when(packageFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(mock(PackageFiles.class)));
        PackageFilesResponse response = packageFilesService.fetchPackageFilesById(getRequest);
        assertNotNull(response);
        assertEquals(getRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchPackageFilesByIdWithInvalidId() {
        GetRequest getRequest = new GetRequest();
        getRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        getRequest.setApiInContext(getApiInContext());
        when(packageFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> packageFilesService.fetchPackageFilesById(getRequest));
        assertNotNull(exception);
        assertEquals(INVALID_PACKAGE_ID, exception.getCode());
    }

    @Test
    void testUpdatePackageFilesSuccess() {
        PackageFilesUpdateRequest packageFilesUpdateRequest = getPackageFilesUpdateRequest();
        prepareMockJwt();
        PackageFiles packageFiles = new PackageFiles();
        packageFiles.setListOfFilesData(List.of("{\"fileName\":\"test-name\",\"sha256\":\"test-hash\",\"fileUrl\":\"url1\"}"));
        when(packageFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(packageFiles));
        when(packageFilesRepository.save(any())).thenReturn(getPackageFiles());
        PackageFilesResponse response = packageFilesService.updatePackageFiles(packageFilesUpdateRequest, listOfFiles);
        assertNotNull(response);
        verify(packageFilesRepository).save(any(PackageFiles.class));
        verify(auditDetailsRepository).save(any(AuditDetails.class));
    }

    @Test
    void testUpdatePackageFilesWithInvalidId() {
        PackageFilesUpdateRequest packageFilesUpdateRequest = getPackageFilesUpdateRequest();
        PackageFiles packageFiles = new PackageFiles();
        packageFiles.setListOfFilesData(List.of("{\"sha256\":\"test-hash\",\"fileUrl\":\"url1\"}"));
        when(packageFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> packageFilesService.updatePackageFiles(packageFilesUpdateRequest, listOfFiles));
        assertNotNull(exception);
        assertEquals(INVALID_PACKAGE_ID, exception.getCode());
    }

    @Test
    void testUpdatePackageFilesWithNoChangeInPackageInfo() {
        PackageFilesUpdateRequest packageFilesUpdateRequest = getPackageFilesUpdateRequest();
        PackageFiles packageFiles = new PackageFiles();
        packageFiles.setListOfFilesData(List.of("{\"sha256\":\"test-hash\",\"fileUrl\":\"image.png\"}", "{\"sha256\":\"test-hash\",\"fileUrl\":\"video.mp4\"}"));
        when(packageFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(packageFiles));
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> packageFilesService.updatePackageFiles(packageFilesUpdateRequest, listOfFiles));
        assertNotNull(exception);
        assertEquals(NO_CHANGE_IN_LIST_OF_FILES, exception.getCode());
    }

    @Test
    void testDeletePackageFilesSuccess() {
        CommonDeleteRequest packageFilesDeleteRequest = getCommonDeleteRequest();
        prepareMockJwt();
        when(packageFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(getPackageFiles()));
        when(schedulePackageFilesRepository.findByMerchantIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(List.of()));
        PackageFilesResponse response = packageFilesService.deletePackageFiles(packageFilesDeleteRequest);
        assertNotNull(response);
        verify(packageFilesRepository).save(any(PackageFiles.class));
        assertTrue(response.getApiOutContext().getMessage().contains("deleted"));
    }

    @Test
    void testDeletePackageFilesWithInvalidId() {
        CommonDeleteRequest packageFilesDeleteRequest = getCommonDeleteRequest();
        when(packageFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> packageFilesService.deletePackageFiles(packageFilesDeleteRequest));
        assertNotNull(exception);
        assertEquals(INVALID_PACKAGE_ID, exception.getCode());
    }

    @Test
    void testFetchAllPackageFiles() {
        Request request = new Request();
        request.setApiInContext(getApiInContext());
        when(packageFilesRepository.findAllByIsDeletedFalse()).thenReturn(List.of(getPackageFiles()));
        PackageFilesResponse response = packageFilesService.fetchAllPackageFiles(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchPackageFilesByMerchantIdSuccess() {
        GetRequest getRequest = new GetRequest();
        getRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        getRequest.setApiInContext(getApiInContext());
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(mock(MerchantDetails.class)));
        when(packageFilesRepository.findByMerchantIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(List.of(getPackageFiles())));
        PackageFilesResponse response = packageFilesService.fetchPackageFilesByMerchantId(getRequest);
        assertNotNull(response);
        assertEquals(getRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchPackageFilesByMerchantIdWithInvalidMerchantId() {
        GetRequest getRequest = new GetRequest();
        getRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        getRequest.setApiInContext(getApiInContext());
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> packageFilesService.fetchPackageFilesByMerchantId(getRequest));
        assertNotNull(exception);
        assertEquals(INVALID_MERCHANT_ID, exception.getCode());
    }

    @Test
    void testFetchPackageFilesByMerchantIdNotFound() {
        GetRequest getRequest = new GetRequest();
        getRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        getRequest.setApiInContext(getApiInContext());
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(mock(MerchantDetails.class)));
        when(packageFilesRepository.findByMerchantIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> packageFilesService.fetchPackageFilesByMerchantId(getRequest));
        assertNotNull(exception);
        assertEquals(MERCHANT_ASSOCIATED_PACKAGE_FILES_NOT_FOUND, exception.getCode());
    }

    @Test
    void testDeleteIndividualPackageFiles() {
        PackageFilesIndividualDeleteRequest request = getPackageFilesIndividualDeleteRequest();
        prepareMockJwt();
        when(packageFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(getPackageFiles()));
        when(schedulePackageFilesRepository.findByMerchantIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.of(getSchedulePackageFilesList()));
        PackageFilesResponse response = packageFilesService.deleteIndividualPackageFiles(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testPackageFilesUpdateDupDeleteBlockedAndIndividualDeleteSuccess() {
        lenient().when(messages.get(any())).thenReturn("msg");
        prepareMockJwt();

        // 1. updatePackageFiles duplicate file name sets failedReason in FilesInfo (lines 218-219)
        PackageFiles pkg = getPackageFiles();
        pkg.setListOfFilesData(List.of(
                "{\"fileId\":\"f1\",\"fileName\":\"file1.txt\",\"fileUrl\":\"https://s3/f1\",\"fileSizeInMB\":1.0}",
                "{\"fileId\":\"f2\",\"fileName\":\"file2.txt\",\"fileUrl\":\"https://s3/f2\",\"fileSizeInMB\":1.0}"
        ));
        when(packageFilesRepository.findByIdAndIsDeletedFalse(pkg.getId())).thenReturn(Optional.of(pkg));
        when(packageFilesRepository.save(any())).thenReturn(pkg);
        MultipartFile dupFile = new org.springframework.mock.web.MockMultipartFile("file", "file1.txt", "text/plain", new byte[]{1});
        PackageFilesUpdateRequest updReq = getPackageFilesUpdateRequest();
        com.ina.common.model.GTMSCommonRequest cr = new com.ina.common.model.GTMSCommonRequest();
        cr.setId(pkg.getId());
        updReq.setGtmsCommonRequest(cr);
        assertNotNull(packageFilesService.updatePackageFiles(updReq, List.of(dupFile)));

        // 2. deletePackageFiles blocked when linked to SchedulePackageFiles (lines 245-251)
        CommonDeleteRequest delReq = new CommonDeleteRequest();
        delReq.setApiInContext(getApiInContext());
        delReq.setEventType(com.ina.gtms.enums.EventType.PACKAGE);
        delReq.setEventSubType(com.ina.gtms.enums.EventSubType.DELETE);
        delReq.setGtmsCommonRequest(cr);
        com.ina.gtms.entity.SchedulePackageFiles spf = getSchedulePackageFiles();
        spf.setFileType(pkg.getFileType());
        spf.setListOfFilesData(List.of("{\"fileId\":\"f1\",\"fileName\":\"file1.txt\",\"fileUrl\":\"https://s3/f1\",\"fileSizeInMB\":1.0}"));
        when(schedulePackageFilesRepository.findByMerchantIdAndIsDeleted(pkg.getMerchantId(), false))
                .thenReturn(Optional.of(List.of(spf)));
        PackageFilesResponse blockedResp = packageFilesService.deletePackageFiles(delReq);
        assertEquals(PACKAGE_FILES_CANNOT_BE_DELETED, blockedResp.getApiOutContext().getCode());

        // 3. deleteIndividualPackageFiles: not found -> INVALID_PACKAGE_ID (line 337)
        PackageFilesIndividualDeleteRequest indReq = getPackageFilesIndividualDeleteRequest();
        UUID missingId = UUID.randomUUID();
        indReq.setPackageFilesId(missingId.toString());
        when(packageFilesRepository.findByIdAndIsDeletedFalse(missingId)).thenReturn(Optional.empty());
        assertEquals(INVALID_PACKAGE_ID, assertThrows(CommonValidationException.class,
                () -> packageFilesService.deleteIndividualPackageFiles(indReq)).getCode());

        // 4. deleteIndividualPackageFiles: unlink f1 (linked to spf -> failed), delete f2 (eligible & removed), leave none vs remaining
        indReq.setPackageFilesId(pkg.getId().toString());
        FilesInfo linkedInfo = new FilesInfo();
        linkedInfo.setFileId("f1");
        FilesInfo freeInfo = new FilesInfo();
        freeInfo.setFileId("f2");
        indReq.setFilesInfoList(List.of(linkedInfo, freeInfo));
        PackageFilesResponse partialResp = packageFilesService.deleteIndividualPackageFiles(indReq);
        assertNotNull(partialResp);
        verify(amazonS3Service).deleteFiles(anyString(), eq(List.of("https://s3/f2")));

        // Removing the last remaining file marks PackageFiles deleted (lines 370-375)
        pkg.setListOfFilesData(List.of("{\"fileId\":\"f2\",\"fileName\":\"file2.txt\",\"fileUrl\":\"https://s3/f2\",\"fileSizeInMB\":1.0}"));
        when(schedulePackageFilesRepository.findByMerchantIdAndIsDeleted(pkg.getMerchantId(), false))
                .thenReturn(Optional.empty());
        indReq.setFilesInfoList(List.of(freeInfo));
        assertNotNull(packageFilesService.deleteIndividualPackageFiles(indReq));
        assertTrue(pkg.getIsDeleted());
    }

}
