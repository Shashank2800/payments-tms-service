package com.ina.gtms.service;

import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.model.Request;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import com.ina.gtms.constants.ApiConstants;
import com.ina.gtms.entity.*;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.ModuleType;
import com.ina.gtms.enums.StatusType;
import com.ina.gtms.model.acquirertnx.ActualTxnObjectResponse;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.bulkupdates.BulkCommonResponse;
import com.ina.gtms.model.common.PageDetails;
import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.model.device.DeviceTxnRequest;
import com.ina.gtms.model.maxdevicecountrequest.ApproveOrRejectRequest;
import com.ina.gtms.model.maxdevicecountrequest.CheckWhetherDeviceRequestExistRequest;
import com.ina.gtms.model.maxdevicecountrequest.MaxDeviceCountRequestResponse;
import com.ina.gtms.model.maxdevicecountrequest.MaxDeviceCountUpdateRequest;
import com.ina.gtms.model.maxdevicecountrequest.BulkStoreIdsInfo;
import com.ina.gtms.model.maxdevicecountrequest.UpdateStoreMaxDeviceCountRequest;
import com.ina.gtms.model.CommonDeviceListRequest;
import com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.MaxDeviceCountRequestRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.StoreDetailsRepository;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.ScheduledRkiKeysRepository;
import com.ina.gtms.repository.ScheduleConfigFilesRepository;
import com.ina.gtms.repository.SchedulePackageFilesRepository;
import com.ina.gtms.repository.ScheduledParameterDetailsRepository;
import com.ina.gtms.utils.PaginationUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.ina.gtms.utils.GTMSCommonUtils;
import jakarta.transaction.Transactional;
import com.ina.gtms.bulkjob.enums.BulkJobType;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.bulkjob.service.BulkJobService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.concurrent.DelegatingSecurityContextExecutor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;
import java.util.Collections;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.IntConsumer;

import static com.ina.gtms.enums.MaxDeviceCountRequestStatus.*;
import static com.ina.gtms.enums.ModuleType.MERCHANT;
import static com.ina.gtms.enums.ModuleType.STORE;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static com.ina.gtms.utils.GTMSCommonUtils.*;

@Slf4j
@Service
public class MaxDeviceCountRequestService extends CommonValidator<MaxDeviceCountUpdateRequest> {

    private final MaxDeviceCountRequestRepository maxDeviceCountRequestRepository;

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final StoreDetailsRepository storeDetailsRepository;

    private final AuditDetailsRepository auditDetailsRepository;

    private final DeviceDetailsRepository deviceDetailsRepository;

    private final ScheduledParameterDetailsRepository scheduledParameterDetailsRepository;

    private final ScheduleConfigFilesRepository scheduleConfigFilesRepository;

    private final SchedulePackageFilesRepository schedulePackageFilesRepository;

    private final ScheduledRkiKeysRepository scheduledRkiKeysRepository;

    private final DeviceMngServiceHelper deviceMngServiceHelper;

    private final BulkJobService bulkJobService;

    @Qualifier("bulkExecutor")
    private final Executor bulkExecutor;

    @Value("${tnx.device.create}")
    private String tnxDeviceCreateBaseUrl;

    @Autowired
    public MaxDeviceCountRequestService(MaxDeviceCountRequestRepository maxDeviceCountRequestRepository, MerchantDetailsRepository merchantDetailsRepository, StoreDetailsRepository storeDetailsRepository, InaPayMessages inaPayMessages, AuditDetailsRepository auditDetailsRepository, DeviceDetailsRepository deviceDetailsRepository, ScheduledParameterDetailsRepository scheduledParameterDetailsRepository, ScheduleConfigFilesRepository scheduleConfigFilesRepository, SchedulePackageFilesRepository schedulePackageFilesRepository, ScheduledRkiKeysRepository scheduledRkiKeysRepository, DeviceMngServiceHelper deviceMngServiceHelper, BulkJobService bulkJobService, Executor bulkExecutor) {
        super(inaPayMessages);
        this.maxDeviceCountRequestRepository = maxDeviceCountRequestRepository;
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.storeDetailsRepository = storeDetailsRepository;
        this.auditDetailsRepository = auditDetailsRepository;
        this.deviceDetailsRepository = deviceDetailsRepository;
        this.scheduledParameterDetailsRepository = scheduledParameterDetailsRepository;
        this.scheduleConfigFilesRepository = scheduleConfigFilesRepository;
        this.schedulePackageFilesRepository = schedulePackageFilesRepository;
        this.scheduledRkiKeysRepository = scheduledRkiKeysRepository;
        this.deviceMngServiceHelper = deviceMngServiceHelper;
        this.bulkJobService = bulkJobService;
        this.bulkExecutor = bulkExecutor;
    }

    public MaxDeviceCountRequestResponse maxDeviceCountUpdate(MaxDeviceCountUpdateRequest request) {
        evaluate(request.getApiInContext());
        log.info("-->> Inside MaxDeviceCountRequestService maxDeviceCountUpdate........... ");
        int currentDeviceMaxCount = 0;
        UUID moduleId = UUID.fromString(request.getModuleId());
        String inputRefId = request.getApiInContext().getInputRefId();
        int requestedDeviceCount = Integer.parseInt(request.getRequestedDeviceMaxCount());

        boolean hasPendingRequest = maxDeviceCountRequestRepository
                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(moduleId, PENDING)
                .isPresent();
        if (hasPendingRequest) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(), DEVICE_PENDING_REQUEST_ALREADY_EXISTS,
                    messages.get(DEVICE_PENDING_REQUEST_ALREADY_EXISTS), new Throwable()
            );
        }
        String moduleName = "";

        if (request.getModuleType().equals(MERCHANT)) {
            checkAndValidateIfUserIsMerchant(moduleId, request.getApiInContext(), merchantDetailsRepository, messages);

            MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(moduleId, false)
                    .orElseThrow(() -> new CommonValidationException(inputRefId,
                            INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));
            currentDeviceMaxCount = merchantDetails.getMaxDeviceCount();
            moduleName = merchantDetails.getName();
            validateMaxDeviceDecrease(
                    merchantDetails.getMaxDeviceCount(),
                    merchantDetails.getCurrentDeviceCount(),
                    requestedDeviceCount,inputRefId);
        } else if (request.getModuleType().equals(STORE)) {
            StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(moduleId, false)
                    .orElseThrow(() ->
                            new CommonValidationException(request.getApiInContext().getInputRefId(),
                                    INVALID_STORE_ID, messages.get(INVALID_STORE_ID), new Throwable()));

            checkAndValidateIfUserIsMerchant(storeDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
            MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(storeDetails.getMerchantId(), false)
                    .orElseThrow(() -> new CommonValidationException(inputRefId,
                            INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));
            moduleName = storeDetails.getName();
            validateMaxDeviceDecrease(
                    storeDetails.getMaxDeviceCount(),
                    storeDetails.getCurrentDeviceCount(),
                    requestedDeviceCount,inputRefId);
            if (merchantDetails.getCurrentDeviceCount() < requestedDeviceCount - storeDetails.getMaxDeviceCount()){
               throw  new CommonValidationException(inputRefId,
                       REQUESTED_COUNT_NOT_PERMITTED_MERCHANT,messages.get(REQUESTED_COUNT_NOT_PERMITTED_MERCHANT) , new Throwable());
            }
            currentDeviceMaxCount = storeDetails.getMaxDeviceCount();
        }
        MaxDeviceCountRequestDetails maxDeviceCountRequestDetails = prepareMaxDeviceCountRequest(request, currentDeviceMaxCount, moduleName);
        MaxDeviceCountRequestDetails persistedMaxDeviceCountRequestDetails = maxDeviceCountRequestRepository.save(maxDeviceCountRequestDetails);
        String auditMessage = "MaxDeviceCountRequest Created Successfully";
        log.info(auditMessage);
        Changeset changeSet = GTMSCommonUtils.getChangeSet(persistedMaxDeviceCountRequestDetails);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, persistedMaxDeviceCountRequestDetails.getId(), EventType.MAXDEVICECOUNTUPDATEREQUEST, EventSubType.CREATE, auditMessage);
        auditDetailsRepository.save(auditDetails);

        log.info("<<-- MaxDeviceCountRequestService maxDeviceCountUpdate........ ");
        return prepareMaxDeviceCountRequestResponse(persistedMaxDeviceCountRequestDetails,request.getApiInContext().getInputRefId(),auditMessage);

    }

    private void validateMaxDeviceDecrease(
            int currentMax, int currentDevices,
            int requested, String inputRefId) {

        if(currentMax == requested){
            throw new CommonValidationException(
                    inputRefId,
                    REQUESTED_COUNT_NOT_EQUAL_TO_CURRENT_COUNT,
                    messages.get(REQUESTED_COUNT_NOT_EQUAL_TO_CURRENT_COUNT),
                    new Throwable());
        }

        if (requested < currentMax) {
            int availableCount = currentMax - currentDevices;
            if (requested < availableCount) {
                throw new CommonValidationException(
                        inputRefId,
                        REQUESTED_DECREASE_NOT_ALLOWED,
                        messages.get(REQUESTED_DECREASE_NOT_ALLOWED),
                        new Throwable());
            }
        }
    }

    private MaxDeviceCountRequestDetails prepareMaxDeviceCountRequest(MaxDeviceCountUpdateRequest request, int currentDeviceMaxCount, String moduleName) {
        return MaxDeviceCountRequestDetails.builder()
                .moduleId(UUID.fromString(request.getModuleId()))
                .moduleType(request.getModuleType())
                .moduleName(moduleName)
                .currentDeviceMaxCount(currentDeviceMaxCount)
                .requestedDeviceMaxCount(Integer.parseInt(request.getRequestedDeviceMaxCount()))
                .maxDeviceCountRequestStatus(PENDING)
                .acknowledgement("")
                .createdBy(GTMSCommonUtils.getUserName())
                .updatedBy(GTMSCommonUtils.getUserName())
                .createdTs(Timestamp.from(Instant.now()))
                .updatedTs(Timestamp.from(Instant.now()))
                .isDeleted(Boolean.FALSE)
                .build();
    }

    private MaxDeviceCountRequestResponse prepareMaxDeviceCountRequestResponse(Object outputData, String inputRefId, String message) {
        return prepareMaxDeviceCountRequestResponse(outputData, inputRefId, message, null);
    }

    private MaxDeviceCountRequestResponse prepareMaxDeviceCountRequestResponse(Object outputData, String inputRefId, String message, PageDetails pageDetails) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        MaxDeviceCountRequestResponse maxDeviceCountRequestResponse = new MaxDeviceCountRequestResponse();
        maxDeviceCountRequestResponse.setApiOutContext(apiOutContext);
        if(outputData != null){
            maxDeviceCountRequestResponse.setOutputData(outputData);
        }
        maxDeviceCountRequestResponse.setPageDetails(pageDetails);
        return maxDeviceCountRequestResponse;
    }

    public MaxDeviceCountRequestResponse fetchAllMaxDeviceCountRequests(Request request) {
        if (request instanceof PaginationRequest pr) {
            return fetchAllMaxDeviceCountRequests(pr);
        }
        PaginationRequest paginationRequest = new PaginationRequest();
        if (request != null) {
            paginationRequest.setApiInContext(request.getApiInContext());
        }
        return fetchAllMaxDeviceCountRequests(paginationRequest);
    }

    public MaxDeviceCountRequestResponse fetchAllMaxDeviceCountRequests(PaginationRequest request) {
        evaluate(request.getApiInContext());
        log.info("-->> Inside MaxDeviceCountRequestService fetchAllMaxDeviceCountRequests........... ");
        List<MaxDeviceCountRequestDetails> sortedMaxDeviceCountRequestDetailsList = maxDeviceCountRequestRepository
                .findAllByIsDeletedFalse()
                .stream()
                .filter(maxDeviceCountRequestDetails -> filterIfUserIsMerchant(request, maxDeviceCountRequestDetails))
                .sorted(Comparator.comparing(MaxDeviceCountRequestDetails::getUpdatedTs))
                .toList()
                .reversed();
        log.info("<<-- MaxDeviceCountRequestService fetchAllMaxDeviceCountRequests........ ");
        Pageable pageable = PaginationUtil.getPageable(request);
        Page<MaxDeviceCountRequestDetails> pagedList = PaginationUtil.paginateList(sortedMaxDeviceCountRequestDetailsList, pageable);
        PageDetails pageDetails = PageDetails.fromPage(pagedList);
        return prepareMaxDeviceCountRequestResponse(pagedList.getContent(), request.getApiInContext().getInputRefId(), "All max device count request", pageDetails);
    }

    private boolean filterIfUserIsMerchant(Request request, MaxDeviceCountRequestDetails maxDeviceCountRequestDetails) {
        if (!GTMSCommonUtils.getUserRoles().contains(ApiConstants.MERCHANT)) {
            return true;
        }
        ModuleType moduleType = maxDeviceCountRequestDetails.getModuleType();
        if (moduleType == null) {
            return false;
        }
        try {
            if (moduleType.equals(MERCHANT)) {
                checkAndValidateIfUserIsMerchant(maxDeviceCountRequestDetails.getModuleId(), request.getApiInContext(), merchantDetailsRepository, messages);
                return true;
            }
            if (moduleType.equals(STORE)) {
                StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(maxDeviceCountRequestDetails.getModuleId(), false)
                        .orElseThrow(() -> new CommonValidationException(
                                request.getApiInContext().getInputRefId(),
                                INVALID_STORE_ID, messages.get(INVALID_STORE_ID), new Throwable()));
                checkAndValidateIfUserIsMerchant(storeDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
                return true;
            }
        } catch (CommonValidationException e) {
            return false;
        } catch (Exception e) {
            log.error("Unexpected error while filtering device count requests for ID: {}", maxDeviceCountRequestDetails.getModuleId(), e);
            return false;
        }
        return true;
    }

    public MaxDeviceCountRequestResponse fetchAllPendingMaxDeviceCountRequests(Request request) {
        evaluate(request.getApiInContext());
        log.info("-->> Inside MaxDeviceCountRequestService fetchAllPendingMaxDeviceCountRequests........... ");
        List<MaxDeviceCountRequestDetails> sortedMaxDeviceCountRequestDetailsList = maxDeviceCountRequestRepository
                .findAllByIsDeletedFalse()
                .stream()
                .filter(maxDeviceCountRequestDetails -> filterIfUserIsMerchant(request, maxDeviceCountRequestDetails))
                .filter(maxDeviceCountRequestDetails -> maxDeviceCountRequestDetails.getMaxDeviceCountRequestStatus().equals(PENDING))
                .sorted(Comparator.comparing(MaxDeviceCountRequestDetails::getUpdatedTs))
                .toList()
                .reversed();
        log.info("<<-- MaxDeviceCountRequestService fetchAllPendingMaxDeviceCountRequests........ ");
        return prepareMaxDeviceCountRequestResponse(sortedMaxDeviceCountRequestDetailsList,request.getApiInContext().getInputRefId(),"Pending status max device count requests");
    }

    public MaxDeviceCountRequestResponse checkWhetherDeviceRequestExist(CheckWhetherDeviceRequestExistRequest request) {
        evaluate(request.getApiInContext());
        log.info("-->> Inside MaxDeviceCountRequestService checkWhetherDeviceRequestExist()........... ");
        String inputRefId = request.getApiInContext().getInputRefId();
        String idStr = request.getModuleId() != null ? request.getModuleId() : request.getMerchantId();
        if (idStr == null || idStr.isBlank()) {
            throw new CommonValidationException(inputRefId,
                    INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable());
        }
        UUID moduleId = UUID.fromString(idStr);
        ModuleType moduleType = request.getModuleType() != null ? request.getModuleType() : MERCHANT;

        boolean isMaxDeviceRequestExists = false;
        Map<String, Object> outputData = new HashMap<>();

        if (STORE.equals(moduleType)) {
            StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(moduleId, false)
                    .orElseThrow(() -> new CommonValidationException(inputRefId,
                            INVALID_STORE_ID, messages.get(INVALID_STORE_ID), new Throwable()));

            checkAndValidateIfUserIsMerchant(storeDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);

            isMaxDeviceRequestExists = maxDeviceCountRequestRepository
                    .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(moduleId, PENDING)
                    .isPresent();

            log.info("Max device request existence for store {}: {}", moduleId, isMaxDeviceRequestExists);
            outputData.put("isMaxDeviceRequestExists", isMaxDeviceRequestExists);
            outputData.put("storeId", moduleId.toString());
            outputData.put("merchantId", storeDetails.getMerchantId().toString());
            outputData.put("moduleId", moduleId.toString());
            outputData.put("moduleType", STORE.name());
        } else {
            checkAndValidateIfUserIsMerchant(moduleId, request.getApiInContext(), merchantDetailsRepository, messages);
            merchantDetailsRepository.findByIdAndIsDeleted(moduleId, false)
                    .orElseThrow(() -> new CommonValidationException(inputRefId,
                            INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

            isMaxDeviceRequestExists = maxDeviceCountRequestRepository
                    .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(moduleId, PENDING)
                    .isPresent();

            log.info("Max device request existence for merchant {}: {}", moduleId, isMaxDeviceRequestExists);
            outputData.put("isMaxDeviceRequestExists", isMaxDeviceRequestExists);
            outputData.put("merchantId", moduleId.toString());
            outputData.put("moduleId", moduleId.toString());
            outputData.put("moduleType", MERCHANT.name());
        }

        MaxDeviceCountRequestResponse response = prepareMaxDeviceCountRequestResponse(
                outputData,
                inputRefId,
                "Max device request status fetched successfully"
        );
        response.setIsMaxDeviceRequestExists(isMaxDeviceRequestExists);
        log.info("<<-- MaxDeviceCountRequestService checkWhetherDeviceRequestExist()........ ");
        return response;
    }

    @Transactional
    public MaxDeviceCountRequestResponse approveOrRejectMaxDeviceCountRequest(ApproveOrRejectRequest request) {
        evaluate(request.getApiInContext());
        log.info("-->> Inside MaxDeviceCountRequestService approveOrRejectMaxDeviceCountRequest........... ");
        MaxDeviceCountRequestDetails maxDeviceCountRequestDetails = maxDeviceCountRequestRepository.findByIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(UUID.fromString(request.getMaxDeviceCountRequestId()), PENDING)
                .orElseThrow(()-> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_MAX_DEVICE_COUNT_REQUEST_ID, messages.get(INVALID_MAX_DEVICE_COUNT_REQUEST_ID), new Throwable()));
        MaxDeviceCountRequestDetails cloneMaxDeviceCountRequestDetails = GTMSCommonUtils.copyProperties(MaxDeviceCountRequestDetails.class, maxDeviceCountRequestDetails);
        if(Boolean.parseBoolean(request.getIsApproved())){
            updateMaxDeviceCount(request.getApiInContext().getInputRefId(), maxDeviceCountRequestDetails);
            maxDeviceCountRequestDetails.setMaxDeviceCountRequestStatus(APPROVED);
        }else {
            maxDeviceCountRequestDetails.setMaxDeviceCountRequestStatus(REJECTED);
        }
        maxDeviceCountRequestDetails.setAcknowledgement(request.getAcknowledgement());
        maxDeviceCountRequestDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        maxDeviceCountRequestDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        maxDeviceCountRequestRepository.save(maxDeviceCountRequestDetails);
        String message = "maxDeviceCountRequestDetails Updated Successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneMaxDeviceCountRequestDetails, maxDeviceCountRequestDetails);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, maxDeviceCountRequestDetails.getId(), EventType.MAXDEVICECOUNTUPDATEREQUEST, EventSubType.UPDATE, message);
        auditDetailsRepository.save(auditDetails);
        log.info("<<-- MaxDeviceCountRequestService approveOrRejectMaxDeviceCountRequest........ ");
        return prepareMaxDeviceCountRequestResponse(null,request.getApiInContext().getInputRefId(),"Success");
    }

    @Transactional
    public synchronized void updateMaxDeviceCount(String inputRefId, MaxDeviceCountRequestDetails requestDetails) {

        UUID moduleId = requestDetails.getModuleId();
        switch (requestDetails.getModuleType()) {
            case MERCHANT -> {
                if(GTMSCommonUtils.getUserRoles().contains(ApiConstants.MERCHANT)){
                    throw new CommonValidationException(inputRefId, ACCESS_DENIED,
                            messages.get(ACCESS_DENIED), new Throwable());
                }
                MerchantDetails merchant = merchantDetailsRepository
                        .findByIdAndIsDeleted(moduleId, false)
                        .orElseThrow(() -> new CommonValidationException(
                                inputRefId,
                                INVALID_MERCHANT_ID,
                                messages.get(INVALID_MERCHANT_ID),
                                new Throwable()));
                MerchantDetails cloneMerchantDetails = GTMSCommonUtils.copyProperties(MerchantDetails.class, merchant);
                updateDeviceCount(
                        merchant.getMaxDeviceCount(),
                        merchant.getCurrentDeviceCount(),
                        requestDetails.getRequestedDeviceMaxCount(),
                        merchant::setMaxDeviceCount,
                        merchant::setCurrentDeviceCount,
                        inputRefId
                );

                merchant.setUpdatedBy(GTMSCommonUtils.getUserName());
                merchant.setUpdatedTs(Timestamp.from(Instant.now()));

                MerchantDetails persistedMerchant = merchantDetailsRepository.save(merchant);
                String message = "Merchant Max Device Count Updated Successfully";
                Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneMerchantDetails, persistedMerchant);
                AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, persistedMerchant.getId(), EventType.MERCHANT, EventSubType.UPDATE, message);
                auditDetailsRepository.save(auditDetails);
            }
            case STORE -> {
                StoreDetails store = storeDetailsRepository
                        .findByIdAndIsDeleted(moduleId, false)
                        .orElseThrow(() -> new CommonValidationException(
                                inputRefId,
                                INVALID_STORE_ID,
                                messages.get(INVALID_STORE_ID),
                                new Throwable()));
                MerchantDetails merchantDetails = merchantDetailsRepository
                        .findByIdAndIsDeleted(store.getMerchantId(), false)
                        .orElseThrow(() -> new CommonValidationException(inputRefId, INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));


                MerchantDetails cloneMerchantDetails = GTMSCommonUtils.copyProperties(MerchantDetails.class, merchantDetails);
                StoreDetails cloneStoreDetails = GTMSCommonUtils.copyProperties(StoreDetails.class, store);

                int reqDeviceMaxCount = requestDetails.getRequestedDeviceMaxCount();
                int merchantCurDeviceCount = merchantDetails.getCurrentDeviceCount();
                int storeMaxDeviceCount = store.getMaxDeviceCount();
                int storeCurDeviceCount = store.getCurrentDeviceCount();

                if (merchantDetails.getCurrentDeviceCount() < requestDetails.getRequestedDeviceMaxCount() - store.getMaxDeviceCount()){
                    throw  new CommonValidationException(inputRefId,
                            REQUESTED_COUNT_NOT_PERMITTED_MERCHANT,messages.get(REQUESTED_COUNT_NOT_PERMITTED_MERCHANT) , new Throwable());
                }

                updateDeviceCount(
                        storeMaxDeviceCount,
                        storeCurDeviceCount,
                        reqDeviceMaxCount,
                        store::setMaxDeviceCount,
                        store::setCurrentDeviceCount,
                        inputRefId);

                store.setUpdatedBy(GTMSCommonUtils.getUserName());
                store.setUpdatedTs(Timestamp.from(Instant.now()));

                if(storeMaxDeviceCount < reqDeviceMaxCount){
                    merchantDetails.setCurrentDeviceCount(merchantCurDeviceCount - (reqDeviceMaxCount - storeMaxDeviceCount));
                    store.setMaxDeviceCount(reqDeviceMaxCount);
                    store.setCurrentDeviceCount(storeCurDeviceCount + (reqDeviceMaxCount - storeMaxDeviceCount));
                } else if (storeMaxDeviceCount > reqDeviceMaxCount) {
                    merchantDetails.setCurrentDeviceCount(merchantCurDeviceCount + (storeMaxDeviceCount - reqDeviceMaxCount));
                    store.setMaxDeviceCount(reqDeviceMaxCount);
                    store.setCurrentDeviceCount(storeCurDeviceCount - (storeMaxDeviceCount - reqDeviceMaxCount));
                }

                merchantDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
                merchantDetails.setUpdatedTs(Timestamp.from(Instant.now()));

                MerchantDetails persistedMerchant = merchantDetailsRepository.save(merchantDetails);
                String auditMessage = "Merchant Max Device Count Updated Successfully";
                Changeset merchantChangeSet = GTMSCommonUtils.getChangeSet(cloneMerchantDetails, persistedMerchant);
                AuditDetails merchantAuditDetails = GTMSCommonUtils.prepareAuditDetails(merchantChangeSet, persistedMerchant.getId(), EventType.MERCHANT, EventSubType.UPDATE, auditMessage);
                auditDetailsRepository.save(merchantAuditDetails);

                StoreDetails persistedStore = storeDetailsRepository.save(store);
                String message = "Store Max Device Count Updated Successfully";
                Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneStoreDetails, persistedStore);
                AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, persistedStore.getId(), EventType.STORE, EventSubType.UPDATE, message);
                auditDetailsRepository.save(auditDetails);

            }

            default -> throw new IllegalArgumentException(
                    "Unsupported module type: " + requestDetails.getModuleType());
        }
    }

    private void updateDeviceCount(int currentMax,
                                   int currentCount,
                                   int requestedMax,
                                   IntConsumer maxSetter,
                                   IntConsumer currentSetter, String inputRefId) {

        int difference = requestedMax - currentMax;

        if(difference <= 0){
            validateMaxDeviceDecrease(currentMax, currentCount, requestedMax, inputRefId);
        }

        maxSetter.accept(requestedMax);
        currentSetter.accept(currentCount + difference);
    }

    public BulkJobStatusResponse processBulkDeleteDevicesToReduceMaxDeviceCount(CommonDeviceListRequest request) {
        evaluate(request.getApiInContext());
        int total = (request.getSerialNumbersInfo() != null) ? request.getSerialNumbersInfo().size() : 0;
        BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.DELETE_DEVICE_TO_REDUCE_MAX_DEVICE_COUNT, total);
        CompletableFuture.runAsync(
                () -> bulkDeviceDeletion(bulkJobStatus.getJobId(), request),
                new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext())
        );
        return bulkJobService.prepareBulkJobStatusResponse(bulkJobStatus, request.getApiInContext().getInputRefId(), "bulk delete devices to reduce max device count job created.");
    }

    @SuppressWarnings({"java:S3776", "java:S6541"})
    public void bulkDeviceDeletion(String jobId, CommonDeviceListRequest request) {
        log.info("--> MaxDeviceCountRequestService bulkDeleteDevicesWorker() for jobId: {}", jobId);
        List<SerialNumbersInfo> successList = new ArrayList<>();
        List<SerialNumbersInfo> failedList = new ArrayList<>();

        try {
            List<SerialNumbersInfo> validatedInfoList = validateSerialNumbersInfo(request.getSerialNumbersInfo());

            List<SerialNumbersInfo> preFailedList = validatedInfoList.stream()
                    .filter(info -> StringUtils.isNotBlank(info.getFailedReason()))
                    .toList();
            if (!preFailedList.isEmpty()) {
                failedList.addAll(preFailedList);
                bulkJobService.markFailed(jobId, preFailedList.size());
            }

            List<SerialNumbersInfo> eligibleList = validatedInfoList.stream()
                    .filter(info -> StringUtils.isBlank(info.getFailedReason()))
                    .toList();

            performBulkDeviceDeletion(jobId, request, eligibleList, failedList, successList);
        } catch (Exception e) {
            log.error("Unexpected error in bulkDeleteDevicesWorker for jobId {}: {}", jobId, e.getMessage(), e);
        } finally {
            log.info("<-- MaxDeviceCountRequestService bulkDeleteDevicesWorker() finished for jobId: {}, success: {}, failed: {}",
                    jobId, successList.size(), failedList.size());
            BulkCommonResponse bulkCommonResponse = new BulkCommonResponse();
            bulkCommonResponse.setCreated(successList);
            bulkCommonResponse.setFailed(failedList);
            bulkJobService.markCompleted(jobId, bulkCommonResponse);
        }
    }

    @SuppressWarnings({"java:S3776", "java:S135"})
    private void performBulkDeviceDeletion(String jobId, CommonDeviceListRequest request, List<SerialNumbersInfo> eligibleList, List<SerialNumbersInfo> failedList, List<SerialNumbersInfo> successList) {
        int batchSize = 25;
        for (int start = 0; start < eligibleList.size(); start += batchSize) {
            int end = Math.min(start + batchSize, eligibleList.size());
            List<SerialNumbersInfo> batch = eligibleList.subList(start, end);

            List<SerialNumbersInfo> batchSuccess = new ArrayList<>();
            List<SerialNumbersInfo> batchFailed = new ArrayList<>();

            for (SerialNumbersInfo info : batch) {
                try {
                    DeviceDetails deviceDetails = deviceDetailsRepository
                            .findBySerialNumberAndIsDeleted(info.getSerialNumber(), false);
                    if (deviceDetails == null) {
                        info.setFailedReason(messages.get(INVALID_DEVICE));
                        batchFailed.add(info);
                        continue;
                    }
                    if (deviceDetails.getStatus().equals(StatusType.BLOCK)) {
                        info.setFailedReason(messages.get(DEVICE_BLOCKED));
                        batchFailed.add(info);
                        continue;
                    }
                    String failedReason = deleteDeviceInTxnService(deviceDetails, request);
                    if (failedReason != null) {
                        info.setFailedReason(failedReason);
                        batchFailed.add(info);
                    } else {
                        deleteDevice(deviceDetails);
                        batchSuccess.add(info);
                    }
                } catch (Exception ex) {
                    log.error("Error processing device {} in bulkDeleteDevicesWorker: {}", info.getSerialNumber(), ex.getMessage(), ex);
                    info.setFailedReason("Processing error: " + ex.getMessage());
                    batchFailed.add(info);
                }
            }

            if (!batchFailed.isEmpty()) {
                failedList.addAll(batchFailed);
                bulkJobService.markFailed(jobId, batchFailed.size());
            }
            if (!batchSuccess.isEmpty()) {
                successList.addAll(batchSuccess);
                bulkJobService.markSuccess(jobId, batchSuccess.size());
            }
        }
    }

    private String deleteDeviceInTxnService(DeviceDetails deviceDetails, CommonDeviceListRequest request) {
        MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(deviceDetails.getMerchantId(), false).orElse(null);

        DeviceTxnRequest actualTxnDevice = deviceMngServiceHelper.prepareTxnDevice(deviceDetails.getSerialNumber(), deviceDetails.getTerminalId(), request.getApiInContext());
        assert merchantDetails != null;
        actualTxnDevice.setMId(merchantDetails.getMerchantGivenId());
        actualTxnDevice.setStatus("D");
        log.info("Call TXN api to delete device...!");

        try {
            ActualTxnObjectResponse dts = deviceMngServiceHelper.callApiToSendDeviceTxnRequest(actualTxnDevice, tnxDeviceCreateBaseUrl, "deviceDelete");
            if(null != dts && !dts.getApiOutContext().getCode().equalsIgnoreCase(AppErrorConstants.SUCCESS_CODE)) {
                return messages.get(INA_TXN_SERVICE_IS_NOT_REACHABLE);
            }
        } catch (Exception exception){
            return exception.getMessage();
        }
        return null;
    }

    public void deleteDevice(DeviceDetails deviceDetails) {

        DeviceDetails persistedDeviceDetails = GTMSCommonUtils.copyProperties(DeviceDetails.class, deviceDetails);
        deviceDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        deviceDetails.setIsDeleted(true);
        deviceDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        Changeset changeSet = GTMSCommonUtils.getChangeSet(persistedDeviceDetails, deviceDetails);
        deviceDetailsRepository.save(deviceDetails);

        String message = "successfully deleted the Device serial number : " + deviceDetails.getSerialNumber();
        log.info(message);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, deviceDetails.getId(),EventType.DEVICE, EventSubType.DELETE, message);
        auditDetailsRepository.save(auditDetails);
        log.info("Delete device audit info updated successfully....!");

        StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(deviceDetails.getStoreId(), false).orElse(null);
        if(storeDetails != null){
            StoreDetails cloneStoreDetails = GTMSCommonUtils.copyProperties(StoreDetails.class, storeDetails);
            storeDetails.setCurrentDeviceCount(storeDetails.getCurrentDeviceCount() + 1);
            StoreDetails updateStoreDetails = storeDetailsRepository.save(storeDetails);
            Changeset storeChangeSet = GTMSCommonUtils.getChangeSet(cloneStoreDetails, updateStoreDetails);
            AuditDetails storeAuditDetails = GTMSCommonUtils.prepareAuditDetails(storeChangeSet, storeDetails.getId(), EventType.STORE, EventSubType.UPDATE, "Updated Current device count. ");
            auditDetailsRepository.save(storeAuditDetails);
        }
        checkAndDeleteIfAnyScheduledDetailsFound(deviceDetails);
    }

    private void checkAndDeleteIfAnyScheduledDetailsFound(DeviceDetails deviceDetails) {
        ScheduledParameterDetails scheduledParameterDetails= scheduledParameterDetailsRepository
                .findBySerialNumberAndIsDeleted(deviceDetails.getSerialNumber(),Boolean.FALSE)
                .orElse(Collections.emptyList())
                .stream().findFirst().orElse(null);
        ScheduleConfigFiles scheduleConfigFiles = scheduleConfigFilesRepository
                .findBySerialNumberAndIsDeleted(deviceDetails.getSerialNumber(),Boolean.FALSE)
                .orElse(Collections.emptyList())
                .stream().findFirst().orElse(null);
        List<SchedulePackageFiles> schedulePackageFilesList = schedulePackageFilesRepository
                .findBySerialNumberAndIsDeleted(deviceDetails.getSerialNumber(),Boolean.FALSE)
                .orElse(Collections.emptyList())
                .stream().toList();
        ScheduleRkiKeys scheduleRkiKeys = scheduledRkiKeysRepository
                .findBySerialNumberAndIsDeleted(deviceDetails.getSerialNumber(),Boolean.FALSE)
                .orElse(Collections.emptyList())
                .stream().findFirst().orElse(null);
        List<AuditDetails> auditDetailsList = new ArrayList<>();
        if (scheduledParameterDetails != null) {
            deleteScheduledParameterDetails(scheduledParameterDetails, auditDetailsList);
            log.info("scheduledParameterDetails id deleted for serial Number : {}", deviceDetails.getSerialNumber());
        }
        if (scheduleConfigFiles != null) {
            deleteScheduleConfigFiles(scheduleConfigFiles, auditDetailsList);
            log.info("scheduleConfigFiles id deleted for serial Number : {}", deviceDetails.getSerialNumber());
        }
        if (!schedulePackageFilesList.isEmpty()) {
            deleteSchedulePackageFilesList(schedulePackageFilesList, auditDetailsList);
            log.info("schedulePackageFilesList id deleted for serial Number : {}", deviceDetails.getSerialNumber());
        }
        if (scheduleRkiKeys != null) {
            deleteScheduleRkiKeys(scheduleRkiKeys, auditDetailsList);
            log.info("scheduleRkiKeys id deleted for serial Number : {}", deviceDetails.getSerialNumber());
        }
        auditDetailsRepository.saveAll(auditDetailsList);
    }

    private void deleteScheduledParameterDetails(ScheduledParameterDetails scheduledParameterDetails, List<AuditDetails> auditDetailsList) {
        ScheduledParameterDetails cloneScheduleParameters = GTMSCommonUtils.copyProperties(ScheduledParameterDetails.class, scheduledParameterDetails);
        scheduledParameterDetails.setIsDeleted(Boolean.TRUE);
        scheduledParameterDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        scheduledParameterDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        scheduledParameterDetailsRepository.save(scheduledParameterDetails);
        String auditMessage = "ScheduledParameter Deleted Successfully";
        log.info(auditMessage);
        Changeset changeset = GTMSCommonUtils.getChangeSet(cloneScheduleParameters, scheduledParameterDetails);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeset, scheduledParameterDetails.getId(),
                EventType.SCHEDULE, EventSubType.DELETE, auditMessage);
        auditDetailsList.add(auditDetails);
    }

    private void deleteScheduleConfigFiles(ScheduleConfigFiles scheduleConfigFiles, List<AuditDetails> auditDetailsList) {
        ScheduleConfigFiles cloneScheduleConfigFiles = GTMSCommonUtils.copyProperties(ScheduleConfigFiles.class, scheduleConfigFiles);
        scheduleConfigFiles.setIsDeleted(Boolean.TRUE);
        scheduleConfigFiles.setUpdatedBy(GTMSCommonUtils.getUserName());
        scheduleConfigFiles.setUpdatedTs(Timestamp.from(Instant.now()));
        scheduleConfigFilesRepository.save(scheduleConfigFiles);
        String auditMessage = "Schedule configFiles deleted successfully";
        log.info(auditMessage);
        Changeset changeset = GTMSCommonUtils.getChangeSet(cloneScheduleConfigFiles, scheduleConfigFiles);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeset, scheduleConfigFiles.getId(),
                EventType.SCHEDULECONFIGFILES, EventSubType.DELETE, auditMessage);
        auditDetailsList.add(auditDetails);
    }

    private void deleteSchedulePackageFilesList(List<SchedulePackageFiles> schedulePackageFilesList, List<AuditDetails> auditDetailsList) {
        List<AuditDetails> auditDetailsListOfSPF = schedulePackageFilesList
                .stream()
                .map(schedulePackageFiles -> {
                    SchedulePackageFiles cloneSchedulePackageFiles = GTMSCommonUtils.copyProperties(SchedulePackageFiles.class, schedulePackageFiles);
                    schedulePackageFiles.setIsDeleted(Boolean.TRUE);
                    schedulePackageFiles.setUpdatedBy(GTMSCommonUtils.getUserName());
                    schedulePackageFiles.setUpdatedTs(Timestamp.from(Instant.now()));
                    String auditMessage = "Schedule packageFiles deleted successfully";
                    log.info(auditMessage);
                    Changeset changeset = GTMSCommonUtils.getChangeSet(cloneSchedulePackageFiles, schedulePackageFiles);
                    return GTMSCommonUtils.prepareAuditDetails(changeset, schedulePackageFiles.getId(),
                            EventType.SCHEDULEPACKAGEFILES, EventSubType.DELETE, auditMessage);
                }).toList();
        schedulePackageFilesRepository.saveAll(schedulePackageFilesList);
        auditDetailsList.addAll(auditDetailsListOfSPF);
    }

    private void deleteScheduleRkiKeys(ScheduleRkiKeys scheduledRkiDetails, List<AuditDetails> auditDetailsList) {
        ScheduleRkiKeys cloneScheduleRki = GTMSCommonUtils.copyProperties(ScheduleRkiKeys.class, scheduledRkiDetails);
        scheduledRkiDetails.setIsDeleted(Boolean.TRUE);
        scheduledRkiDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        scheduledRkiDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        scheduledRkiKeysRepository.save(scheduledRkiDetails);
        String auditMessage = "ScheduledRki Deleted Successfully";
        log.info(auditMessage);
        Changeset changeset = GTMSCommonUtils.getChangeSet(cloneScheduleRki, scheduledRkiDetails);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeset, scheduledRkiDetails.getId(),
                EventType.SCHEDULERKIKEYS, EventSubType.DELETE, auditMessage);
        auditDetailsList.add(auditDetails);
    }

    public BulkJobStatusResponse processBulkUpdateStoresToReduceMaxDeviceCount(UpdateStoreMaxDeviceCountRequest request) {
        evaluate(request.getApiInContext());
        int total = (request.getBulkStoreIdsInfoList() != null) ? request.getBulkStoreIdsInfoList().size() : 0;
        BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.UPDATE_STORE_TO_REDUCE_MAX_DEVICE_COUNT, total);
        CompletableFuture.runAsync(
                () -> bulkStoreUpdate(bulkJobStatus.getJobId(), request),
                new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext())
        );
        return bulkJobService.prepareBulkJobStatusResponse(bulkJobStatus, request.getApiInContext().getInputRefId(), "bulk update stores to reduce max device count job created.");
    }

    @SuppressWarnings({"java:S3776", "java:S6541"})
    public void bulkStoreUpdate(String jobId, UpdateStoreMaxDeviceCountRequest request) {
        log.info("--> MaxDeviceCountRequestService bulkStoreUpdate() for jobId: {}", jobId);
        List<BulkStoreIdsInfo> successList = new ArrayList<>();
        List<BulkStoreIdsInfo> failedList = new ArrayList<>();

        try {
            List<BulkStoreIdsInfo> validatedInfoList = validateBulkStoreIdsInfoList(request.getBulkStoreIdsInfoList());

            List<BulkStoreIdsInfo> preFailedList = validatedInfoList.stream()
                    .filter(info -> StringUtils.isNotBlank(info.getFailedReason()))
                    .toList();
            if (!preFailedList.isEmpty()) {
                failedList.addAll(preFailedList);
                bulkJobService.markFailed(jobId, preFailedList.size());
            }

            List<BulkStoreIdsInfo> eligibleList = validatedInfoList.stream()
                    .filter(info -> StringUtils.isBlank(info.getFailedReason()))
                    .toList();

            performBulkStoreUpdate(jobId, request, eligibleList, failedList, successList);
        } catch (Exception e) {
            log.error("Unexpected error in bulkStoreUpdate for jobId {}: {}", jobId, e.getMessage(), e);
        } finally {
            log.info("<-- MaxDeviceCountRequestService bulkStoreUpdate() finished for jobId: {}, success: {}, failed: {}",
                    jobId, successList.size(), failedList.size());
            BulkCommonResponse bulkCommonResponse = new BulkCommonResponse();
            bulkCommonResponse.setCreated(successList);
            bulkCommonResponse.setFailed(failedList);
            bulkJobService.markCompleted(jobId, bulkCommonResponse);
        }
    }

    @SuppressWarnings({"java:S3776", "java:S135"})
    private void performBulkStoreUpdate(String jobId, UpdateStoreMaxDeviceCountRequest request, List<BulkStoreIdsInfo> eligibleList, List<BulkStoreIdsInfo> failedList, List<BulkStoreIdsInfo> successList) {
        int batchSize = 25;
        for (int start = 0; start < eligibleList.size(); start += batchSize) {
            int end = Math.min(start + batchSize, eligibleList.size());
            List<BulkStoreIdsInfo> batch = eligibleList.subList(start, end);

            List<BulkStoreIdsInfo> batchSuccess = new ArrayList<>();
            List<BulkStoreIdsInfo> batchFailed = new ArrayList<>();

            for (BulkStoreIdsInfo info : batch) {
                try {
                    MaxDeviceCountRequestDetails requestDetails = MaxDeviceCountRequestDetails.builder()
                            .moduleType(STORE)
                            .moduleId(UUID.fromString(info.getId()))
                            .requestedDeviceMaxCount(
                                    Integer.parseInt(info.getRequestedDeviceMaxCount()))
                            .build();
                    updateMaxDeviceCount(request.getApiInContext().getInputRefId(), requestDetails);
                    batchSuccess.add(info);
                } catch (Exception exception) {
                    info.setFailedReason(exception.getMessage());
                    batchFailed.add(info);
                    log.error("Failed to update max device count for store {}: {}", info.getId(), exception.getMessage());
                }
            }

            if (!batchSuccess.isEmpty()) {
                successList.addAll(batchSuccess);
                bulkJobService.markSuccess(jobId, batchSuccess.size());
            }

            if (!batchFailed.isEmpty()) {
                failedList.addAll(batchFailed);
                bulkJobService.markFailed(jobId, batchFailed.size());
            }
        }
    }

    private List<BulkStoreIdsInfo> validateBulkStoreIdsInfoList(List<BulkStoreIdsInfo> bulkStoreIdsInfoList) {
        if (bulkStoreIdsInfoList == null) {
            return Collections.emptyList();
        }
        Set<String> seen = new HashSet<>();
        List<BulkStoreIdsInfo> filterBulkStoreIdsInfo = bulkStoreIdsInfoList
                .stream()
                .map(info -> {
                    info.setFailedReason("");
                    if (!seen.add(info.getId())) {
                        info.setFailedReason(info.getFailedReason() + "Duplicate id in the given list ");
                    }
                    return info;
                }).toList();
        GTMSCommonUtils.applyConstraintValidations(bulkStoreIdsInfoList, BulkStoreIdsInfo::setFailedReason);
        return filterBulkStoreIdsInfo;
    }

    @Override
    public void evaluate(MaxDeviceCountUpdateRequest maxDeviceCountUpdateRequest) throws CommonValidationException {
        // Intentionally left blank: request validation is performed in dedicated service methods.
    }
}
