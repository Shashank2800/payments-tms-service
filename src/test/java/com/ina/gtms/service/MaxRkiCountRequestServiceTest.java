package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.Request;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.MaxRkiCountRequestDetails;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.model.maxrkicountrequest.ApproveOrRejectRequestForRki;
import com.ina.gtms.model.maxrkicountrequest.MaxRkiCountRequestResponse;
import com.ina.gtms.model.maxrkicountrequest.MaxRkiCountUpdateRequest;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.MaxRkiCountRequestRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MaxRkiCountRequestServiceTest {

    @Mock
    MaxRkiCountRequestRepository maxRkiCountRequestRepository;

    @Mock
    MerchantDetailsRepository merchantDetailsRepository;

    @Mock
    AuditDetailsRepository auditDetailsRepository;

    @Mock
    InaPayMessages messages;

    @InjectMocks
    @Spy
    MaxRkiCountRequestService maxRkiCountRequestService;

    @Test
    void testMaxRkiCountUpdate() {
        MaxRkiCountUpdateRequest request = getMaxRkiCountUpdateRequest();
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getMerchantDetails()));
        when(maxRkiCountRequestRepository
                .findByModuleIdAndMaxRkiCountRequestStatusAndIsDeletedFalse(any(), any())).thenReturn(Optional.empty());
        when(maxRkiCountRequestRepository.save(any())).thenReturn(getMaxRkiCountRequestDetails());
        MaxRkiCountRequestResponse response = maxRkiCountRequestService.maxRkiCountUpdate(request);
        assertNotNull(response);
        verify(maxRkiCountRequestRepository).save(any(MaxRkiCountRequestDetails.class));
        verify(auditDetailsRepository).save(any(AuditDetails.class));
    }

    @Test
    void testMaxRkiCountUpdateThrowsPendingRequestAlreadyExists() {
        MaxRkiCountUpdateRequest request = getMaxRkiCountUpdateRequest();
        when(maxRkiCountRequestRepository
                .findByModuleIdAndMaxRkiCountRequestStatusAndIsDeletedFalse(any(), any())).thenReturn(Optional.of(getMaxRkiCountRequestDetails()));
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> maxRkiCountRequestService.maxRkiCountUpdate(request));
        assertNotNull(exception);
        assertEquals(RKI_PENDING_REQUEST_ALREADY_EXISTS, exception.getCode());
    }

    @Test
    void testMaxRkiCountUpdateThrowsMerchantNotExists() {
        MaxRkiCountUpdateRequest request = getMaxRkiCountUpdateRequest();
        when(maxRkiCountRequestRepository
                .findByModuleIdAndMaxRkiCountRequestStatusAndIsDeletedFalse(any(), any())).thenReturn(Optional.empty());
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> maxRkiCountRequestService.maxRkiCountUpdate(request));
        assertNotNull(exception);
        assertEquals(INVALID_MERCHANT_ID, exception.getCode());
    }

    @Test
    void testMaxRkiCountUpdateThrowsRequestCountNotEqualsToExistingCount() {
        MaxRkiCountUpdateRequest request = getMaxRkiCountUpdateRequest();
        request.setRequestedRkiMaxCount("10");
        when(maxRkiCountRequestRepository
                .findByModuleIdAndMaxRkiCountRequestStatusAndIsDeletedFalse(any(), any())).thenReturn(Optional.empty());
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getMerchantDetails()));
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> maxRkiCountRequestService.maxRkiCountUpdate(request));
        assertNotNull(exception);
        assertEquals(RKI_REQUESTED_COUNT_NOT_EQUAL_TO_CURRENT_COUNT, exception.getCode());
    }

    @Test
    void testFetchAllMaxRkiCountRequests() {
        Request request = new Request();
        request.setApiInContext(getApiInContext());
        when(maxRkiCountRequestRepository.findAllByIsDeletedFalse()).thenReturn(List.of(getMaxRkiCountRequestDetails()));
        MaxRkiCountRequestResponse response = maxRkiCountRequestService.fetchAllMaxRkiCountRequests(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        assertNotNull(response.getPageDetails());
    }

    @Test
    void testFetchAllMaxRkiCountRequestsWithPagination() {
        PaginationRequest request = new PaginationRequest();
        request.setApiInContext(getApiInContext());
        request.setPageNumber(0);
        request.setPageSize(5);
        when(maxRkiCountRequestRepository.findAllByIsDeletedFalse()).thenReturn(List.of(getMaxRkiCountRequestDetails()));
        MaxRkiCountRequestResponse response = maxRkiCountRequestService.fetchAllMaxRkiCountRequests(request);
        assertNotNull(response);
        assertNotNull(response.getPageDetails());
        assertEquals(1, response.getPageDetails().getTotalElements());
    }

    @Test
    void testFetchAllPendingMaxRkiCountRequests() {
        Request request = new Request();
        request.setApiInContext(getApiInContext());
        when(maxRkiCountRequestRepository.findAllByIsDeletedFalse()).thenReturn(List.of(getMaxRkiCountRequestDetails()));
        MaxRkiCountRequestResponse response = maxRkiCountRequestService.fetchAllPendingMaxRkiCountRequests(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testApproveOrRejectMaxRkiCountRequestApproved() {
        ApproveOrRejectRequestForRki request = getApproveOrRejectRequestForRki();
        when(maxRkiCountRequestRepository
                .findByIdAndMaxRkiCountRequestStatusAndIsDeletedFalse(any(), any())).thenReturn(Optional.of(getMaxRkiCountRequestDetails()));
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(merchantDetailsRepository.save(any())).thenReturn(getMerchantDetails());
        MaxRkiCountRequestResponse response = maxRkiCountRequestService.approveOrRejectMaxRkiCountRequest(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        verify(merchantDetailsRepository).save(any(MerchantDetails.class));
    }

    @Test
    void testApproveOrRejectMaxRkiCountRequestRejected() {
        ApproveOrRejectRequestForRki request = getApproveOrRejectRequestForRki();
        request.setIsApproved("false");
        when(maxRkiCountRequestRepository
                .findByIdAndMaxRkiCountRequestStatusAndIsDeletedFalse(any(), any())).thenReturn(Optional.of(getMaxRkiCountRequestDetails()));
        prepareMockJwt();
        MaxRkiCountRequestResponse response = maxRkiCountRequestService.approveOrRejectMaxRkiCountRequest(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testApproveOrRejectMaxRkiCountRequestThrowsInvalidId() {
        ApproveOrRejectRequestForRki request = getApproveOrRejectRequestForRki();
        when(maxRkiCountRequestRepository
                .findByIdAndMaxRkiCountRequestStatusAndIsDeletedFalse(any(), any())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> maxRkiCountRequestService.approveOrRejectMaxRkiCountRequest(request));
        assertNotNull(exception);
        assertEquals(INVALID_MAX_RKI_COUNT_REQUEST_ID, exception.getCode());
    }

    @Test
    void testMerchantFilteringApprovalAndEdgeCases() {
        lenient().when(messages.get(any())).thenReturn("msg");
        java.util.UUID merchId = java.util.UUID.randomUUID();
        java.sql.Timestamp now = java.sql.Timestamp.from(java.time.Instant.now());

        PaginationRequest pgReq = new PaginationRequest();
        pgReq.setApiInContext(getApiInContext());
        pgReq.setPageNumber(0);
        pgReq.setPageSize(10);

        MaxRkiCountRequestDetails nullMod = getMaxRkiCountRequestDetails();
        nullMod.setModuleType(null);
        nullMod.setUpdatedTs(now);

        MaxRkiCountRequestDetails merchMatch = getMaxRkiCountRequestDetails();
        merchMatch.setModuleType(com.ina.gtms.enums.ModuleType.MERCHANT);
        merchMatch.setModuleId(merchId);
        merchMatch.setUpdatedTs(now);

        MaxRkiCountRequestDetails merchMismatch = getMaxRkiCountRequestDetails();
        merchMismatch.setModuleType(com.ina.gtms.enums.ModuleType.MERCHANT);
        merchMismatch.setModuleId(java.util.UUID.randomUUID());
        merchMismatch.setUpdatedTs(now);

        MaxRkiCountRequestDetails merchErr = getMaxRkiCountRequestDetails();
        merchErr.setModuleType(com.ina.gtms.enums.ModuleType.MERCHANT);
        merchErr.setModuleId(merchId);
        merchErr.setUpdatedTs(now);

        MaxRkiCountRequestDetails storeMod = getMaxRkiCountRequestDetails();
        storeMod.setModuleType(com.ina.gtms.enums.ModuleType.STORE);
        storeMod.setUpdatedTs(now);

        when(maxRkiCountRequestRepository.findAllByIsDeletedFalse())
                .thenReturn(List.of(nullMod, merchMatch, merchMismatch, merchErr, storeMod));

        MerchantDetails merch = getMerchantDetails();
        merch.setId(merchId);
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchId, false))
                .thenReturn(Optional.of(merch))
                .thenThrow(new RuntimeException("boom"));

        try {
            prepareMockJwtForMerchant(merchId);
            // Request instanceOf PaginationRequest branch (line 120) + merchant filtering branches
            MaxRkiCountRequestResponse res = maxRkiCountRequestService.fetchAllMaxRkiCountRequests((Request) pgReq);
            assertEquals(2, ((List<?>) res.getOutputData()).size());

            // MERCHANT role denied on approveOrRejectMaxRkiCountRequest
            ApproveOrRejectRequestForRki appReq = getApproveOrRejectRequestForRki();
            when(maxRkiCountRequestRepository.findByIdAndMaxRkiCountRequestStatusAndIsDeletedFalse(any(), any()))
                    .thenReturn(Optional.of(merchMatch));
            CommonValidationException denied = assertThrows(CommonValidationException.class,
                    () -> maxRkiCountRequestService.approveOrRejectMaxRkiCountRequest(appReq));
            assertEquals(ACCESS_DENIED, denied.getCode());
        } finally {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }

        // updateMaxRkiCount merchant not found + evaluate no-op
        org.mockito.Mockito.doReturn(Optional.empty()).when(merchantDetailsRepository)
                .findByIdAndIsDeleted(merchMatch.getModuleId(), false);
        CommonValidationException invMerch = assertThrows(CommonValidationException.class,
                () -> maxRkiCountRequestService.updateMaxRkiCount("ref", merchMatch));
        assertEquals(INVALID_MERCHANT_ID, invMerch.getCode());
        maxRkiCountRequestService.evaluate((MaxRkiCountUpdateRequest) null);
    }

}
