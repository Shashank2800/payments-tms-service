package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.entity.ParameterDetails;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.parameter.*;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.ParameterDetailsRepository;
import com.ina.gtms.repository.ScheduledParameterDetailsRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getGtmsCommonRequest;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.util.AssertionErrors.assertEquals;

@ExtendWith(MockitoExtension.class)
class ParameterMngServiceTest {

    @Mock
    private ParameterDetailsRepository parameterDetailsRepository;

    @Mock
    private AuditDetailsRepository auditDetailsRepository;

    @Mock
    private MerchantDetailsRepository merchantDetailsRepository;

    @Mock
    private ScheduledParameterDetailsRepository scheduledParameterDetailsRepository;

    @Mock
    private InaPayMessages messages;

    @InjectMocks
    private ParameterMngService parameterMngService;

    @Test
    void parameterCreateWithSuccess() {
        ParameterCreateRequest parameterRequest = new ParameterCreateRequest();
        parameterRequest.setApiInContext(getApiInContext());
        parameterRequest.setParameterInfo(getParameterInfo());
        parameterRequest.setEventType(EventType.PARAMETER);
        parameterRequest.setEventSubType(EventSubType.CREATE);
        MerchantDetails merchantDetails = new MerchantDetails();
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean()))
                .thenReturn(Optional.of(merchantDetails));

        when(parameterDetailsRepository.existsByMerchantIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Boolean.FALSE);
        ParameterDetails parameterDetails = new ParameterDetails();
        parameterDetails.setId(UUID.randomUUID());

        when(parameterDetailsRepository.save(any()))
                .thenReturn(parameterDetails);
        ParameterResponse merchantResponse = parameterMngService.parameterCreate(parameterRequest);
        assertNotNull(merchantResponse);
        verify(parameterDetailsRepository).save(any(ParameterDetails.class));
        verify(auditDetailsRepository).save(any(AuditDetails.class));
    }

    @Test
    void parameterCreateWithInvalidParameter() {
        ParameterCreateRequest parameterRequest = new ParameterCreateRequest();
        parameterRequest.setApiInContext(getApiInContext());
        parameterRequest.setParameterInfo(getParameterInfo());
        parameterRequest.setEventType(EventType.PARAMETER);
        parameterRequest.setEventSubType(EventSubType.CREATE);
        MerchantDetails merchantDetails = new MerchantDetails();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean()))
                .thenReturn(Optional.of(merchantDetails));
        when(parameterDetailsRepository.existsByMerchantIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Boolean.TRUE);
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                () -> parameterMngService.parameterCreate(parameterRequest));
        assertEquals(TMS_DUPLICATE_PARAMETER_INFO, exception.getCode(),"TMS-7020");
    }

    @Test
    void parameterCreateWithInvalidMerchantId() {
        ParameterCreateRequest parameterRequest = new ParameterCreateRequest();
        parameterRequest.setApiInContext(getApiInContext());
        parameterRequest.setParameterInfo(getParameterInfo());
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                () -> parameterMngService.parameterCreate(parameterRequest));
        assertEquals(INVALID_MERCHANT_ID, exception.getCode(),"TMS-7009");
    }

    @Test
    void getParameterWithInvalidParameterInformation() {
        ParameterGetRequest parameterRequest = new ParameterGetRequest();
        parameterRequest.setApiInContext(getApiInContext());
        parameterRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        when(parameterDetailsRepository.findByIdAndIsDeletedFalse(any()))
                .thenReturn(Optional.empty());
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                () -> parameterMngService.getParameter(parameterRequest));
        assertEquals(INVALID_PARAMETER_ID, exception.getCode(),"TMS-7021");
    }

    @Test
    void getParameterWithSuccess() {
        ParameterGetRequest parameterRequest = new ParameterGetRequest();
        parameterRequest.setApiInContext(getApiInContext());
        parameterRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        when(parameterDetailsRepository.findByIdAndIsDeletedFalse(any()))
                .thenReturn(Optional.of(new ParameterDetails()));
        ParameterResponse merchantResponse = parameterMngService.getParameter(parameterRequest);
        assertNotNull(merchantResponse);
    }

    @Test
    void updateParameterWithSuccess() {
        ParameterRequest parameterRequest = getParameterRequest();
        prepareMockJwt();
        ParameterDetails parameterDetails = new ParameterDetails();
        parameterDetails.setId(UUID.randomUUID());
        parameterDetails.setMerchantId(UUID.randomUUID());
        parameterDetails.setParameterInformation("testInfo");
        when(parameterDetailsRepository.findByIdAndIsDeletedFalse(any()))
                .thenReturn(Optional.of(parameterDetails));
        when(parameterDetailsRepository.save(any()))
                .thenReturn(parameterDetails);
        ParameterResponse merchantResponse = parameterMngService.updateParameter(parameterRequest);
        assertNotNull(merchantResponse);
        verify(parameterDetailsRepository).save(any(ParameterDetails.class));
        verify(auditDetailsRepository).save(any(AuditDetails.class));
    }

    @Test
    void updateParameterWithDuplicateParameterInfo() {
        ParameterRequest parameterRequest = getParameterRequest();
        ParameterDetails parameterDetails = new ParameterDetails();
        parameterDetails.setId(parameterRequest.getGtmsCommonRequest().getId());
        parameterDetails.setParameterInformation("info");
        when(parameterDetailsRepository.findByIdAndIsDeletedFalse(any()))
                .thenReturn(Optional.of(parameterDetails));
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                () -> parameterMngService.updateParameter(parameterRequest));
        assertEquals(NO_CHANGE_IN_PARAMETER_INFO, exception.getCode(),"TMS-7032");
    }

    @Test
    void updateParameterWithInvalidParameterInformation() {
        ParameterRequest parameterRequest = getParameterRequest();
        when(parameterDetailsRepository.findByIdAndIsDeletedFalse(any()))
                .thenReturn(Optional.empty());
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                () -> parameterMngService.updateParameter(parameterRequest));
        assertEquals(INVALID_PARAMETER_ID, exception.getCode(),"TMS-7021");
    }

    @Test
    void deleteParameter() {
        CommonDeleteRequest parameterRequest = getCommonDeleteRequest();
        prepareMockJwt();
        ParameterDetails parameterDetails = new ParameterDetails();
        parameterDetails.setId(UUID.randomUUID());
        parameterDetails.setMerchantId(UUID.randomUUID());
        when(parameterDetailsRepository.findByIdAndIsDeletedFalse(any()))
                .thenReturn(Optional.of(parameterDetails));
        when(scheduledParameterDetailsRepository.existsByMerchantIdAndIsDeleted(any(), anyBoolean())).thenReturn(false);
        when(parameterDetailsRepository.save(any()))
                .thenReturn(parameterDetails);
        ParameterResponse merchantResponse = parameterMngService.deleteParameter(parameterRequest);
        assertNotNull(merchantResponse);
        verify(parameterDetailsRepository).save(any(ParameterDetails.class));
        verify(auditDetailsRepository).save(any(AuditDetails.class));
    }

    @Test
    void deleteParameterWithInvalidParameterInformation() {
        CommonDeleteRequest parameterRequest = getCommonDeleteRequest();
        when(parameterDetailsRepository.findByIdAndIsDeletedFalse(any()))
                .thenReturn(Optional.empty());
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                () -> parameterMngService.deleteParameter(parameterRequest));
        assertEquals(INVALID_PARAMETER_ID, exception.getCode(),"TMS-7021");
    }

    @Test
    void getAllParametersWithSucess() {
        ParameterGetAllRequest parameterRequest = new ParameterGetAllRequest();
        parameterRequest.setApiInContext(getApiInContext());
        ParameterDetails parameterDetails = new ParameterDetails();
        parameterDetails.setUpdatedTs(Timestamp.from(Instant.now()));

        ParameterDetails parameterDetails1 = new ParameterDetails();
        parameterDetails1.setUpdatedTs(Timestamp.from(Instant.now()));

        when(parameterDetailsRepository.findAllByIsDeletedFalse())
                .thenReturn(Optional.of(List.of(parameterDetails1, parameterDetails)));
        ParameterResponse merchantResponse = parameterMngService.getAllParameters(parameterRequest);
        assertNotNull(merchantResponse);
    }

    @Test
    void getAllParametersWithSuccessWhenEmptyParametersList() {
        ParameterGetAllRequest parameterRequest = new ParameterGetAllRequest();
        parameterRequest.setApiInContext(getApiInContext());
        when(parameterDetailsRepository.findAllByIsDeletedFalse())
                .thenReturn(Optional.of(Collections.emptyList()));
        ParameterResponse merchantResponse = parameterMngService.getAllParameters(parameterRequest);
        assertNotNull(merchantResponse);
    }

    @Test
    void getParametersByMerchant() {
        ParameterGetMerchantAssociatedParameterRequest parameterRequest = new ParameterGetMerchantAssociatedParameterRequest();
        parameterRequest.setApiInContext(getApiInContext());
        parameterRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        ParameterDetails parameterDetails = new ParameterDetails();
        parameterDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        parameterDetails.setIsDeleted(false);

        ParameterDetails parameterDetails1 = new ParameterDetails();
        parameterDetails1.setUpdatedTs(Timestamp.from(Instant.now()));
        parameterDetails1.setIsDeleted(false);

        when(merchantDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean()))
                .thenReturn(Optional.of(mock(MerchantDetails.class)));
        when(parameterDetailsRepository.findByMerchantId(any()))
                .thenReturn(Optional.of(List.of(parameterDetails1, parameterDetails)));
        ParameterResponse merchantResponse = parameterMngService.getParametersByMerchant(parameterRequest);
        assertNotNull(merchantResponse);
    }

    @Test
    void getParametersByMerchantWithInvalidId() {
        ParameterGetMerchantAssociatedParameterRequest parameterRequest = new ParameterGetMerchantAssociatedParameterRequest();
        parameterRequest.setApiInContext(getApiInContext());
        parameterRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                () -> parameterMngService.getParametersByMerchant(parameterRequest));
        assertEquals(INVALID_MERCHANT_ID, exception.getCode(),"TMS-7009");
    }

    @Test
    void getParametersByMerchantThrowsNotFound() {
        ParameterGetMerchantAssociatedParameterRequest parameterRequest = new ParameterGetMerchantAssociatedParameterRequest();
        parameterRequest.setApiInContext(getApiInContext());
        parameterRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean()))
                .thenReturn(Optional.of(mock(MerchantDetails.class)));
        when(parameterDetailsRepository.findByMerchantId(any()))
                .thenReturn(Optional.of(List.of()));
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                () -> parameterMngService.getParametersByMerchant(parameterRequest));
        assertEquals(MERCHANT_ASSOCIATED_PARAMETERS_NOT_FOUND, exception.getCode(),"TMS-7056");
    }

}