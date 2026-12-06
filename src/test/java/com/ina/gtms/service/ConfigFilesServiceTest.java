package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.Request;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.ConfigFiles;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.common.GetRequest;
import com.ina.gtms.model.configfiles.*;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.ConfigFilesRepository;
import com.ina.gtms.repository.ScheduleConfigFilesRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConfigFilesServiceTest {

    @Mock
    private ConfigFilesRepository configFilesRepository;

    @Mock
    private MerchantDetailsRepository merchantDetailsRepository;

    @Mock
    private AuditDetailsRepository auditDetailsRepository;

    @Mock
    private ScheduleConfigFilesRepository scheduleConfigFilesRepository;

    @Mock
    private InaPayMessages messages;

    @InjectMocks
    private ConfigFilesService configFilesService;

    @Test
    void testAddConfigFilesSuccess(){
        ConfigFilesCreateRequest configFilesCreateRequest = getConfigFilesCreateRequest();
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.of(mock(MerchantDetails.class)));
        when(configFilesRepository.existsByMerchantIdAndIsDeleted(any(),anyBoolean())).thenReturn(Boolean.FALSE);
        when(configFilesRepository.save(any())).thenReturn(getConfigFiles());
        configFilesService.evaluate(configFilesCreateRequest);
        ConfigFilesResponse response = configFilesService.addConfigFiles(configFilesCreateRequest);
        assertNotNull(response);
        verify(configFilesRepository).save(any(ConfigFiles.class));
        verify(auditDetailsRepository).save(any(AuditDetails.class));
    }

    @Test
    void testAddConfigFilesWithInvalidMerchantId(){
        ConfigFilesCreateRequest configFilesCreateRequest = getConfigFilesCreateRequest();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> configFilesService.addConfigFiles(configFilesCreateRequest));
        assertNotNull(exception);
        assertEquals(INVALID_MERCHANT_ID,exception.getCode());
    }

    @Test
    void testAddConfigFilesWithAlreadyExist(){
        ConfigFilesCreateRequest configFilesCreateRequest = getConfigFilesCreateRequest();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.of(mock(MerchantDetails.class)));
        when(configFilesRepository.existsByMerchantIdAndIsDeleted(any(),anyBoolean())).thenReturn(Boolean.TRUE);
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> configFilesService.addConfigFiles(configFilesCreateRequest));
        assertNotNull(exception);
        assertEquals(CONFIG_FILES_ALREADY_EXISTS,exception.getCode());
    }

    @Test
    void testFetchConfigFilesByIdSuccess(){
        GetRequest getRequest = new GetRequest();
        getRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        getRequest.setApiInContext(getApiInContext());
        prepareMockJwtForRoleBasedAccess();
        when(configFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(mock(ConfigFiles.class)));
        ConfigFilesResponse response = configFilesService.fetchConfigFilesById(getRequest);
        assertNotNull(response);
        assertEquals(getRequest.getApiInContext().getInputRefId(),response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchConfigFilesByIdWithInvalidId(){
        GetRequest getRequest = new GetRequest();
        getRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        getRequest.setApiInContext(getApiInContext());
        when(configFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                ()-> configFilesService.fetchConfigFilesById(getRequest));
        assertNotNull(exception);
        assertEquals(INVALID_CONFIG_ID, exception.getCode());
    }

    @Test
    void testUpdateConfigFilesSuccess(){
        ConfigFilesUpdateRequest configFilesUpdateRequest = getConfigFilesUpdateRequest();
        prepareMockJwt();
        ConfigFiles configFiles = new ConfigFiles();
        configFiles.setConfigInfo("info");
        when(configFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(configFiles));
        when(configFilesRepository.save(any())).thenReturn(getConfigFiles());
        ConfigFilesResponse response = configFilesService.updateConfigFiles(configFilesUpdateRequest);
        assertNotNull(response);
        verify(configFilesRepository).save(any(ConfigFiles.class));
        verify(auditDetailsRepository).save(any(AuditDetails.class));
    }

    @Test
    void testUpdateConfigFilesWithInvalidId(){
        ConfigFilesUpdateRequest configFilesUpdateRequest = getConfigFilesUpdateRequest();
        ConfigFiles configFiles = new ConfigFiles();
        configFiles.setConfigInfo("information");
        when(configFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                ()-> configFilesService.updateConfigFiles(configFilesUpdateRequest));
        assertNotNull(exception);
        assertEquals(INVALID_CONFIG_ID, exception.getCode());
    }

    @Test
    void testUpdateConfigFilesWithNoChangeInConfigInfo(){
        ConfigFilesUpdateRequest configFilesUpdateRequest = getConfigFilesUpdateRequest();
        ConfigFiles configFiles = new ConfigFiles();
        configFiles.setConfigInfo("information");
        when(configFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(configFiles));
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                ()-> configFilesService.updateConfigFiles(configFilesUpdateRequest));
        assertNotNull(exception);
        assertEquals(NO_CHANGE_IN_CONFIG_INFO, exception.getCode());
    }

    @Test
    void testDeleteConfigFilesSuccess(){
        CommonDeleteRequest configFilesDeleteRequest = getCommonDeleteRequest();
        prepareMockJwt();
        when(configFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(getConfigFiles()));
        when(scheduleConfigFilesRepository.existsByMerchantIdAndIsDeleted(any(), anyBoolean())).thenReturn(false);
        ConfigFilesResponse response = configFilesService.deleteConfigFiles(configFilesDeleteRequest);
        assertNotNull(response);
        verify(configFilesRepository).save(any(ConfigFiles.class));
        assertTrue(response.getApiOutContext().getMessage().contains("deleted"));
    }

    @Test
    void testDeleteConfigFilesWithInvalidId(){
        CommonDeleteRequest configFilesDeleteRequest = getCommonDeleteRequest();
        when(configFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                ()-> configFilesService.deleteConfigFiles(configFilesDeleteRequest));
        assertNotNull(exception);
        assertEquals(INVALID_CONFIG_ID, exception.getCode());
    }

    @Test
    void testFetchAllConfigFiles(){
        Request request = new Request();
        request.setApiInContext(getApiInContext());
        when(configFilesRepository.findAllByIsDeletedFalse()).thenReturn(List.of(getConfigFiles()));
        ConfigFilesResponse response = configFilesService.fetchAllConfigFiles(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchConfigFilesByMerchantIdSuccess(){
        GetRequest getRequest = new GetRequest();
        getRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        getRequest.setApiInContext(getApiInContext());
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(mock(MerchantDetails.class)));
        when(configFilesRepository.findByMerchantIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.of(List.of(getConfigFiles())));
        ConfigFilesResponse response = configFilesService.fetchConfigFilesByMerchantId(getRequest);
        assertNotNull(response);
        assertEquals(getRequest.getApiInContext().getInputRefId(),response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchConfigFilesByMerchantIdWithInvalidMerchantId() {
        GetRequest getRequest = new GetRequest();
        getRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        getRequest.setApiInContext(getApiInContext());
        prepareMockJwtForRoleBasedAccess();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> configFilesService.fetchConfigFilesByMerchantId(getRequest));
        assertNotNull(exception);
        assertEquals(INVALID_MERCHANT_ID, exception.getCode());
    }

    @Test
    void testFetchConfigFilesByMerchantIdNotFound() {
        GetRequest getRequest = new GetRequest();
        getRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        getRequest.setApiInContext(getApiInContext());
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(mock(MerchantDetails.class)));
        when(configFilesRepository.findByMerchantIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> configFilesService.fetchConfigFilesByMerchantId(getRequest));
        assertNotNull(exception);
        assertEquals(MERCHANT_ASSOCIATED_CONFIG_FILES_NOT_FOUND, exception.getCode());
    }

}
