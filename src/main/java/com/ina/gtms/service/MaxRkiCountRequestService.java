package com.ina.gtms.service;

import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.model.Request;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import com.ina.gtms.constants.ApiConstants;
import com.ina.gtms.entity.*;
import com.ina.gtms.entity.MaxRkiCountRequestDetails;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.ModuleType;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.common.PageDetails;
import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.model.maxrkicountrequest.ApproveOrRejectRequestForRki;
import com.ina.gtms.model.maxrkicountrequest.MaxRkiCountRequestResponse;
import com.ina.gtms.model.maxrkicountrequest.MaxRkiCountUpdateRequest;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.MaxRkiCountRequestRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.utils.GTMSCommonUtils;
import com.ina.gtms.utils.PaginationUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static com.ina.gtms.enums.MaxDeviceCountRequestStatus.*;
import static com.ina.gtms.enums.ModuleType.MERCHANT;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.RKI_REQUESTED_COUNT_NOT_EQUAL_TO_CURRENT_COUNT;
import static com.ina.gtms.utils.GTMSCommonUtils.checkAndValidateIfUserIsMerchant;

@Slf4j
@Service
public class MaxRkiCountRequestService extends CommonValidator<MaxRkiCountUpdateRequest> {

    private final MaxRkiCountRequestRepository maxRkiCountRequestRepository;

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final AuditDetailsRepository auditDetailsRepository;

    public MaxRkiCountRequestService(InaPayMessages inaPayMessages, MaxRkiCountRequestRepository maxRkiCountRequestRepository, MerchantDetailsRepository merchantDetailsRepository, AuditDetailsRepository auditDetailsRepository) {
        super(inaPayMessages);
        this.maxRkiCountRequestRepository = maxRkiCountRequestRepository;
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.auditDetailsRepository = auditDetailsRepository;
    }

    public MaxRkiCountRequestResponse maxRkiCountUpdate(MaxRkiCountUpdateRequest request) {
        evaluate(request.getApiInContext());
        log.info("-->> Inside MaxRkiCountRequestService maxRkiCountUpdate........... ");
        UUID moduleId = UUID.fromString(request.getModuleId());
        String inputRefId = request.getApiInContext().getInputRefId();
        int requestedRkiCount = Integer.parseInt(request.getRequestedRkiMaxCount());

        boolean hasPendingRequest = maxRkiCountRequestRepository
                .findByModuleIdAndMaxRkiCountRequestStatusAndIsDeletedFalse(moduleId, PENDING)
                .isPresent();
        if (hasPendingRequest) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(), RKI_PENDING_REQUEST_ALREADY_EXISTS,
                    messages.get(RKI_PENDING_REQUEST_ALREADY_EXISTS), new Throwable()
            );
        }
        checkAndValidateIfUserIsMerchant(moduleId, request.getApiInContext(), merchantDetailsRepository, messages);

        MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(moduleId, false)
                .orElseThrow(() -> new CommonValidationException(inputRefId,
                        INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

        if(merchantDetails.getMaxRkiCount() == requestedRkiCount){
            throw new CommonValidationException(inputRefId, RKI_REQUESTED_COUNT_NOT_EQUAL_TO_CURRENT_COUNT,
                    messages.get(RKI_REQUESTED_COUNT_NOT_EQUAL_TO_CURRENT_COUNT), new Throwable());
        }

        MaxRkiCountRequestDetails maxRkiCountRequestDetails = prepareMaxRkiCountRequest(request, merchantDetails.getCurrentRkiCount(), merchantDetails.getName());
        MaxRkiCountRequestDetails persistedMaxRkiCountRequestDetails = maxRkiCountRequestRepository.save(maxRkiCountRequestDetails);
        String auditMessage = "MaxRkiCountRequest Created Successfully";
        log.info(auditMessage);
        Changeset changeSet = GTMSCommonUtils.getChangeSet(persistedMaxRkiCountRequestDetails);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, persistedMaxRkiCountRequestDetails.getId(), EventType.MAXRKICOUNTUPDATEREQUEST, EventSubType.CREATE, auditMessage);
        auditDetailsRepository.save(auditDetails);

        log.info("<<-- MaxRkiCountRequestService maxRkiCountUpdate........ ");
        return prepareMaxRkiCountRequestResponse(persistedMaxRkiCountRequestDetails,request.getApiInContext().getInputRefId(),auditMessage);

    }

    private MaxRkiCountRequestDetails prepareMaxRkiCountRequest(MaxRkiCountUpdateRequest request, int currentRkiMaxCount, String moduleName) {
        return MaxRkiCountRequestDetails.builder()
                .moduleId(UUID.fromString(request.getModuleId()))
                .moduleType(request.getModuleType())
                .moduleName(moduleName)
                .currentRkiMaxCount(currentRkiMaxCount)
                .requestedRkiMaxCount(Integer.parseInt(request.getRequestedRkiMaxCount()))
                .maxRkiCountRequestStatus(PENDING)
                .acknowledgement("")
                .createdBy(GTMSCommonUtils.getUserName())
                .updatedBy(GTMSCommonUtils.getUserName())
                .createdTs(Timestamp.from(Instant.now()))
                .updatedTs(Timestamp.from(Instant.now()))
                .isDeleted(Boolean.FALSE)
                .build();
    }



    public MaxRkiCountRequestResponse fetchAllMaxRkiCountRequests(Request request) {
        if (request instanceof PaginationRequest pr) {
            return fetchAllMaxRkiCountRequests(pr);
        }
        PaginationRequest paginationRequest = new PaginationRequest();
        if (request != null) {
            paginationRequest.setApiInContext(request.getApiInContext());
        }
        return fetchAllMaxRkiCountRequests(paginationRequest);
    }

    public MaxRkiCountRequestResponse fetchAllMaxRkiCountRequests(PaginationRequest request) {
        evaluate(request.getApiInContext());
        log.info("-->> Inside MaxRkiCountRequestService fetchAllMaxRkiCountRequests........... ");
        List<MaxRkiCountRequestDetails> sortedMaxRkiCountRequestDetailsList = maxRkiCountRequestRepository
                .findAllByIsDeletedFalse()
                .stream()
                .filter(maxRkiCountRequestDetails -> filterIfUserIsMerchant(request, maxRkiCountRequestDetails))
                .sorted(Comparator.comparing(MaxRkiCountRequestDetails::getUpdatedTs))
                .toList()
                .reversed();
        log.info("<<-- MaxRkiCountRequestService fetchAllMaxRkiCountRequests........ ");
        Pageable pageable = PaginationUtil.getPageable(request);
        Page<MaxRkiCountRequestDetails> pagedList = PaginationUtil.paginateList(sortedMaxRkiCountRequestDetailsList, pageable);
        PageDetails pageDetails = PageDetails.fromPage(pagedList);
        return prepareMaxRkiCountRequestResponse(pagedList.getContent(), request.getApiInContext().getInputRefId(), "All max Rki count request", pageDetails);
    }

    public MaxRkiCountRequestResponse fetchAllPendingMaxRkiCountRequests(Request request) {
        evaluate(request.getApiInContext());
        log.info("-->> Inside MaxRkiCountRequestService fetchAllPendingMaxRkiCountRequests........... ");
        List<MaxRkiCountRequestDetails> sortedMaxRkiCountRequestDetailsList = maxRkiCountRequestRepository
                .findAllByIsDeletedFalse()
                .stream()
                .filter(maxRkiCountRequestDetails -> filterIfUserIsMerchant(request, maxRkiCountRequestDetails))
                .filter(maxRkiCountRequestDetails -> maxRkiCountRequestDetails.getMaxRkiCountRequestStatus().equals(PENDING))
                .sorted(Comparator.comparing(MaxRkiCountRequestDetails::getUpdatedTs))
                .toList()
                .reversed();
        log.info("<<-- MaxRkiCountRequestService fetchAllPendingMaxRkiCountRequests........ ");
        return prepareMaxRkiCountRequestResponse(sortedMaxRkiCountRequestDetailsList,request.getApiInContext().getInputRefId(),"Pending status max Rki count requests");
    }

    private boolean filterIfUserIsMerchant(Request request, MaxRkiCountRequestDetails maxRkiCountRequestDetails) {
        if (!GTMSCommonUtils.getUserRoles().contains(ApiConstants.MERCHANT)) {
            return true;
        }
        ModuleType moduleType = maxRkiCountRequestDetails.getModuleType();
        if (moduleType == null) {
            return false;
        }
        try {
            if (moduleType.equals(MERCHANT)) {
                checkAndValidateIfUserIsMerchant(maxRkiCountRequestDetails.getModuleId(), request.getApiInContext(), merchantDetailsRepository, messages);
                return true;
            }
        } catch (CommonValidationException e) {
            return false;
        } catch (Exception e) {
            log.error("Unexpected error while filtering Rki count requests for ID: {}", maxRkiCountRequestDetails.getModuleId(), e);
            return false;
        }
        return true;
    }

    public MaxRkiCountRequestResponse approveOrRejectMaxRkiCountRequest(ApproveOrRejectRequestForRki request) {
        evaluate(request.getApiInContext());
        log.info("-->> Inside MaxRkiCountRequestService approveOrRejectMaxRkiCountRequest........... ");
        MaxRkiCountRequestDetails maxRkiCountRequestDetails = maxRkiCountRequestRepository.findByIdAndMaxRkiCountRequestStatusAndIsDeletedFalse(UUID.fromString(request.getMaxRkiCountRequestId()), PENDING)
                .orElseThrow(()-> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_MAX_RKI_COUNT_REQUEST_ID, messages.get(INVALID_MAX_RKI_COUNT_REQUEST_ID), new Throwable()));
        MaxRkiCountRequestDetails cloneMaxRkiCountRequestDetails = GTMSCommonUtils.copyProperties(MaxRkiCountRequestDetails.class, maxRkiCountRequestDetails);
        if(GTMSCommonUtils.getUserRoles().contains(ApiConstants.MERCHANT)){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(), ACCESS_DENIED,
                    messages.get(ACCESS_DENIED), new Throwable());
        }
        if(Boolean.parseBoolean(request.getIsApproved())){
            updateMaxRkiCount(request.getApiInContext().getInputRefId(), maxRkiCountRequestDetails);
            maxRkiCountRequestDetails.setMaxRkiCountRequestStatus(APPROVED);
        }else {
            maxRkiCountRequestDetails.setMaxRkiCountRequestStatus(REJECTED);
        }
        maxRkiCountRequestDetails.setAcknowledgement(request.getAcknowledgement());
        maxRkiCountRequestDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        maxRkiCountRequestDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        maxRkiCountRequestRepository.save(maxRkiCountRequestDetails);
        String message = "maxRkiCountRequestDetails Updated Successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneMaxRkiCountRequestDetails, maxRkiCountRequestDetails);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, maxRkiCountRequestDetails.getId(), EventType.MAXRKICOUNTUPDATEREQUEST, EventSubType.UPDATE, message);
        auditDetailsRepository.save(auditDetails);
        log.info("<<-- MaxRkiCountRequestService approveOrRejectMaxRkiCountRequest........ ");
        return prepareMaxRkiCountRequestResponse(null,request.getApiInContext().getInputRefId(),"Success");
    }

    public void updateMaxRkiCount(String inputRefId, MaxRkiCountRequestDetails maxRkiCountRequestDetails) {
        MerchantDetails merchant = merchantDetailsRepository.findByIdAndIsDeleted(maxRkiCountRequestDetails.getModuleId(), false)
                .orElseThrow(() -> new CommonValidationException(inputRefId, INVALID_MERCHANT_ID,
                        messages.get(INVALID_MERCHANT_ID), new Throwable()));
        MerchantDetails cloneMerchantDetails = GTMSCommonUtils.copyProperties(MerchantDetails.class, merchant);
        merchant.setMaxRkiCount(maxRkiCountRequestDetails.getRequestedRkiMaxCount());
        merchant.setCurrentRkiCount(maxRkiCountRequestDetails.getRequestedRkiMaxCount());
        merchant.setUpdatedBy(GTMSCommonUtils.getUserName());
        merchant.setUpdatedTs(Timestamp.from(Instant.now()));

        MerchantDetails persistedMerchant = merchantDetailsRepository.save(merchant);
        String message = "Merchant Max Rki Count Updated Successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneMerchantDetails, persistedMerchant);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, persistedMerchant.getId(), EventType.MERCHANT, EventSubType.UPDATE, message);
        auditDetailsRepository.save(auditDetails);
    }


    private MaxRkiCountRequestResponse prepareMaxRkiCountRequestResponse(Object outputData, String inputRefId, String message) {
        return prepareMaxRkiCountRequestResponse(outputData, inputRefId, message, null);
    }

    private MaxRkiCountRequestResponse prepareMaxRkiCountRequestResponse(Object outputData, String inputRefId, String message, PageDetails pageDetails) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        MaxRkiCountRequestResponse maxRkiCountRequestResponse = new MaxRkiCountRequestResponse();
        maxRkiCountRequestResponse.setApiOutContext(apiOutContext);
        if(outputData != null){
            maxRkiCountRequestResponse.setOutputData(outputData);
        }
        maxRkiCountRequestResponse.setPageDetails(pageDetails);
        return maxRkiCountRequestResponse;
    }

    @Override
    public void evaluate(MaxRkiCountUpdateRequest maxRkiCountUpdateRequest) throws CommonValidationException {
        //
    }
}
