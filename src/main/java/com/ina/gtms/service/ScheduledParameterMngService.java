package com.ina.gtms.service;

import com.ina.common.constants.AppErrorConstants;
import com.ina.common.enums.NextCommandDetails;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.ScheduledParameterDetails;
import com.ina.gtms.entity.StoreDetails;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.enums.ScheduleStatus;
import com.ina.gtms.enums.ScheduledFiles;
import com.ina.gtms.enums.StatusType;
import com.ina.gtms.model.CommonScheduleAckRequest;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.bulkupdates.BulkCommonResponse;
import com.ina.gtms.model.schedule.*;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.ScheduledParameterDetailsRepository;
import com.ina.gtms.repository.StoreDetailsRepository;
import com.ina.gtms.utils.GTMSCommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.ArrayList;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.HashSet;

import static com.ina.gtms.enums.EventSubType.RE_SCHEDULE;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_DEVICE;
import static com.ina.gtms.utils.FcmSenderUtil.pushNotificationToPos;
import static com.ina.gtms.utils.GTMSCommonUtils.validateBulkIdsInfo;
import static com.ina.gtms.utils.GTMSCommonUtils.validateDates;
import static com.ina.gtms.utils.GTMSCommonUtils.fetchMerchantDetailsIfUserIsMerchant;
import static com.ina.gtms.utils.GTMSCommonUtils.checkAndValidateIfUserIsMerchant;
import com.ina.gtms.bulkjob.enums.BulkJobType;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.service.BulkJobService;
import com.ina.gtms.model.common.PageDetails;
import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.utils.FcmSenderUtil;
import com.ina.gtms.utils.PaginationUtil;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.concurrent.DelegatingSecurityContextExecutor;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import static java.util.Objects.isNull;

@Slf4j
@Service
public class ScheduledParameterMngService extends CommonValidator<ScheduledParameterRequest> {

    private final ScheduledParameterDetailsRepository scheduledParameterDetailsRepository;

    private final AuditDetailsRepository auditDetailsRepository;

    private final StoreDetailsRepository storeDetailsRepository;

    private final DeviceDetailsRepository deviceDetailsRepository;

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final BulkJobService bulkJobService;

    private final Executor bulkExecutor;

    public static final int BULK_JOB_THRESHOLD = 25;

    @Autowired
    protected ScheduledParameterMngService(InaPayMessages messages,
            ScheduledParameterDetailsRepository scheduledParameterDetailsRepository,
            AuditDetailsRepository auditDetailsRepository,
            StoreDetailsRepository storeDetailsRepository,
            DeviceDetailsRepository deviceDetailsRepository,
            MerchantDetailsRepository merchantDetailsRepository,
            BulkJobService bulkJobService,
            @Qualifier("bulkExecutor") Executor bulkExecutor) {
        super(messages);
        this.scheduledParameterDetailsRepository = scheduledParameterDetailsRepository;
        this.auditDetailsRepository = auditDetailsRepository;
        this.storeDetailsRepository = storeDetailsRepository;
        this.deviceDetailsRepository = deviceDetailsRepository;
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.bulkJobService = bulkJobService;
        this.bulkExecutor = bulkExecutor;
    }

    public ScheduledParameterResponse createScheduleParameter(CreateScheduledParameterRequest request) {
        evaluate(request.getApiInContext());
        log.info("-->Inside ScheduledParameterMngService createSchedule()");
        ScheduledParameterInfo sInfo = request.getScheduledParameterInfo();
        validateDates(sInfo.getStatus().name(), sInfo.getValidFrom(), sInfo.getValidUpTo(), request.getApiInContext(),
                messages);

        UUID merchantId = UUID.fromString(sInfo.getMerchantId());
        UUID storeId = UUID.fromString(sInfo.getStoreId());
        checkAndValidateIfUserIsMerchant(merchantId, request.getApiInContext(), merchantDetailsRepository, messages);
        merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

        StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(storeId, false)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_STORE_ID, messages.get(INVALID_STORE_ID), new Throwable()));

        if (!storeDetails.getMerchantId().equals(merchantId)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT,
                    messages.get(STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT), new Throwable());
        }

        int total = (sInfo.getBulkScheduleParameterInfo() != null) ? sInfo.getBulkScheduleParameterInfo().size() : 0;
        if (total > BULK_JOB_THRESHOLD) {
            BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.SCHEDULE_PARAMETER, total);
            CompletableFuture.runAsync(
                    () -> bulkScheduleParameterCreation(bulkJobStatus.getJobId(), request),
                    new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext()));
            return getScheduledParameterResponse(request, bulkJobStatus);
        }

        List<ScheduledParameterDetails> persistedInfoList = new ArrayList<>();
        List<BulkScheduleParameterInfo> failedReasonExistedList = new ArrayList<>();
        List<BulkScheduleParameterInfo> bulkScheduleParameterInfo = validateBulkScheduleParameterInfo(
                sInfo.getBulkScheduleParameterInfo());
        processScheduleParameterBatch(bulkScheduleParameterInfo, sInfo, merchantId, storeId, request, persistedInfoList,
                failedReasonExistedList);

        BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(persistedInfoList, failedReasonExistedList);
        log.info("<-- Inside ScheduledParameterMngService createSchedule()");
        return prepareScheduleParameterResponse(bulkCommonResponse, request.getApiInContext().getInputRefId(),
                "schedule parameters Uploaded Successfully");
    }

    private static ScheduledParameterResponse getScheduledParameterResponse(CreateScheduledParameterRequest request,
            BulkJobStatus bulkJobStatus) {
        ScheduledParameterResponse response = new ScheduledParameterResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage("bulk schedule parameter job created.");
        apiOutContext.setOutputRefId(request.getApiInContext().getInputRefId());
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());
        response.setApiOutContext(apiOutContext);
        response.setBulkJobStatus(bulkJobStatus);
        return response;
    }

    public void bulkScheduleParameterCreation(String jobId, CreateScheduledParameterRequest request) {
        log.info("--> ScheduledParameterMngService bulkScheduleParameterCreation() for jobId: {}", jobId);
        List<ScheduledParameterDetails> createdList = new ArrayList<>();
        List<BulkScheduleParameterInfo> failedList = new ArrayList<>();
        try {
            ScheduledParameterInfo sInfo = request.getScheduledParameterInfo();
            UUID merchantId = UUID.fromString(sInfo.getMerchantId());
            UUID storeId = UUID.fromString(sInfo.getStoreId());
            List<BulkScheduleParameterInfo> bulkScheduleParameterInfo = validateBulkScheduleParameterInfo(
                    sInfo.getBulkScheduleParameterInfo());

            int batchSize = BULK_JOB_THRESHOLD;
            for (int start = 0; start < bulkScheduleParameterInfo.size(); start += batchSize) {
                int end = Math.min(start + batchSize, bulkScheduleParameterInfo.size());
                List<BulkScheduleParameterInfo> batch = bulkScheduleParameterInfo.subList(start, end);

                List<ScheduledParameterDetails> batchCreated = new ArrayList<>();
                List<BulkScheduleParameterInfo> batchFailed = new ArrayList<>();

                processScheduleParameterBatch(batch, sInfo, merchantId, storeId, request, batchCreated, batchFailed);

                if (!batchFailed.isEmpty()) {
                    failedList.addAll(batchFailed);
                    bulkJobService.markFailed(jobId, batchFailed.size());
                }
                if (!batchCreated.isEmpty()) {
                    createdList.addAll(batchCreated);
                    bulkJobService.markSuccess(jobId, batchCreated.size());
                }
            }
        } catch (Exception e) {
            log.error("Unexpected error in bulkScheduleParameterCreation for jobId {}: {}", jobId, e.getMessage(), e);
        } finally {
            log.info(
                    "<-- ScheduledParameterMngService bulkScheduleParameterCreation() finished for jobId: {}, success: {}, failed: {}",
                    jobId, createdList.size(), failedList.size());
            BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(createdList, failedList);
            bulkJobService.markCompleted(jobId, bulkCommonResponse);
        }
    }

    private void processScheduleParameterBatch(List<BulkScheduleParameterInfo> batch,
            ScheduledParameterInfo sInfo,
            UUID merchantId,
            UUID storeId,
            CreateScheduledParameterRequest request,
            List<ScheduledParameterDetails> createdList,
            List<BulkScheduleParameterInfo> failedList) {
        if (batch == null || batch.isEmpty()) {
            return;
        }

        List<BulkScheduleParameterInfo> pendingValidation = new ArrayList<>();
        for (BulkScheduleParameterInfo info : batch) {
            if (StringUtils.isNotBlank(info.getFailedReason())) {
                info.setParameterInfo(null);
                failedList.add(info);
            } else {
                pendingValidation.add(info);
            }
        }

        if (pendingValidation.isEmpty()) {
            return;
        }

        List<String> serialNumbers = pendingValidation.stream()
                .map(BulkScheduleParameterInfo::getSerialNumber)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();

        List<DeviceDetails> deviceDetailsList = deviceDetailsRepository
                .findAllBySerialNumberInAndIsDeleted(serialNumbers, false);
        Map<String, DeviceDetails> deviceMap = new HashMap<>();
        if (deviceDetailsList != null) {
            for (DeviceDetails d : deviceDetailsList) {
                if (d != null && d.getSerialNumber() != null) {
                    deviceMap.put(d.getSerialNumber(), d);
                }
            }
        }
        for (String sn : serialNumbers) {
            if (!deviceMap.containsKey(sn)) {
                DeviceDetails single = deviceDetailsRepository.findBySerialNumberAndIsDeleted(sn, false);
                if (single != null) {
                    deviceMap.put(sn, single);
                }
            }
        }

        List<ScheduledParameterDetails> existingList = scheduledParameterDetailsRepository
                .findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(merchantId, storeId, serialNumbers);
        Set<String> existingScheduledSerials = new HashSet<>();
        if (existingList != null && !existingList.isEmpty()) {
            for (ScheduledParameterDetails p : existingList) {
                if (p != null && p.getSerialNumber() != null) {
                    existingScheduledSerials.add(p.getSerialNumber());
                }
            }
        } else {
            for (String sn : serialNumbers) {
                List<ScheduledParameterDetails> paramsList = scheduledParameterDetailsRepository
                        .findAllByMerchantIdAndSerialNumber(merchantId, sn)
                        .orElse(Collections.emptyList())
                        .stream()
                        .filter(p -> !Boolean.TRUE.equals(p.getIsDeleted()) && storeId.equals(p.getStoreId()))
                        .toList();
                for (ScheduledParameterDetails p : paramsList) {
                    if (p != null && p.getSerialNumber() != null) {
                        existingScheduledSerials.add(p.getSerialNumber());
                    } else {
                        existingScheduledSerials.add(sn);
                    }
                }
            }
        }

        List<BulkScheduleParameterInfo> eligibleToSave = new ArrayList<>();
        for (BulkScheduleParameterInfo info : pendingValidation) {
            DeviceDetails device = deviceMap.get(info.getSerialNumber());
            if (device == null) {
                info.setFailedReason(messages.get(INVALID_DEVICE));
                info.setParameterInfo(null);
                failedList.add(info);
            } else if (StatusType.BLOCK.equals(device.getStatus())) {
                info.setFailedReason(messages.get(DEVICE_BLOCKED));
                info.setParameterInfo(null);
                failedList.add(info);
            } else if (existingScheduledSerials.contains(info.getSerialNumber())) {
                info.setFailedReason(messages.get(DUPLICATE_SCHEDULE_PARAMETER_INFO));
                info.setParameterInfo(null);
                failedList.add(info);
            } else {
                eligibleToSave.add(info);
            }
        }

        if (eligibleToSave.isEmpty()) {
            return;
        }

        List<ScheduledParameterDetails> scheduledParameterDetailsList = eligibleToSave.stream()
                .map(serialNumberInfo -> prepareScheduleParameterDetails(serialNumberInfo, sInfo))
                .toList();

        List<ScheduledParameterDetails> persistedInfoList = scheduledParameterDetailsRepository
                .saveAll(scheduledParameterDetailsList);

        if (ScheduleStatus.ACTIVE.equals(sInfo.getStatus())) {
            List<String> fcmTokens = persistedInfoList.stream()
                    .map(p -> deviceMap.get(p.getSerialNumber()))
                    .filter(d -> d != null && StringUtils.isNotBlank(d.getFcmAccessToken()))
                    .map(DeviceDetails::getFcmAccessToken)
                    .toList();
            if (!fcmTokens.isEmpty()) {
                FcmSenderUtil.pushNotificationToPosAsync(fcmTokens, ScheduledFiles.PARAMETERS.name());
            }
        }

        List<AuditDetails> auditDetailsList = persistedInfoList.stream()
                .map(scheduledParameterDetails -> prepareAuditDetails(scheduledParameterDetails, request))
                .toList();
        auditDetailsRepository.saveAll(auditDetailsList);

        createdList.addAll(persistedInfoList);
    }

    private AuditDetails prepareAuditDetails(ScheduledParameterDetails scheduledParameterDetails,
            CreateScheduledParameterRequest request) {
        String auditMessage = "schedule parameter Created Successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(scheduledParameterDetails);
        return GTMSCommonUtils.prepareAuditDetails(changeSet, scheduledParameterDetails.getId(), request.getEventType(),
                request.getEventSubType(), auditMessage);
    }

    private ScheduledParameterDetails prepareScheduleParameterDetails(
            BulkScheduleParameterInfo bulkScheduleParameterInfo, ScheduledParameterInfo sInfo) {
        ScheduledParameterDetails details = GTMSCommonUtils.copyProperties(ScheduledParameterDetails.class, sInfo);
        details.setSerialNumber(bulkScheduleParameterInfo.getSerialNumber());
        details.setMerchantId(UUID.fromString(sInfo.getMerchantId()));
        details.setStoreId(UUID.fromString(sInfo.getStoreId()));
        details.setStatus(sInfo.getStatus());
        details.setParameterInfo(bulkScheduleParameterInfo.getParameterInfo());
        details.setIsDeleted(Boolean.FALSE);
        details.setCreatedTs(Timestamp.from(Instant.now()));
        details.setUpdatedTs(Timestamp.from(Instant.now()));
        details.setCreatedBy(GTMSCommonUtils.getUserName());
        details.setUpdatedBy(GTMSCommonUtils.getUserName());
        return details;
    }

    public List<BulkScheduleParameterInfo> validateBulkScheduleParameterInfo(
            List<BulkScheduleParameterInfo> bulkScheduleParameterInfo) {
        Set<String> seen = new HashSet<>();
        List<BulkScheduleParameterInfo> filterBulkScheduleParameterInfo = bulkScheduleParameterInfo
                .stream()
                .map(info -> {
                    info.setFailedReason("");

                    if (!seen.add(info.getSerialNumber())) {
                        info.setFailedReason(info.getFailedReason() + "Duplicate serial number in the given list ");
                    }
                    return info;
                }).toList();
        GTMSCommonUtils.applyConstraintValidations(filterBulkScheduleParameterInfo, BulkScheduleParameterInfo::setFailedReason);
        return filterBulkScheduleParameterInfo;
    }

    private ScheduledParameterResponse prepareScheduleParameterResponse(Object persistedInfo, String inputRefId,
            String message) {
        return prepareScheduleParameterResponse(persistedInfo, inputRefId, message, null);
    }

    private ScheduledParameterResponse prepareScheduleParameterResponse(Object persistedInfo, String inputRefId,
            String message, PageDetails pageDetails) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        ScheduledParameterResponse scheduledParameterResponse = new ScheduledParameterResponse();
        scheduledParameterResponse.setApiOutContext(apiOutContext);
        scheduledParameterResponse.setOutputData(persistedInfo);
        scheduledParameterResponse.setPageDetails(pageDetails);
        return scheduledParameterResponse;
    }

    public ScheduledParameterResponse updateScheduleParameter(ScheduledParameterRequest request) {
        evaluate(request);
        log.info("--> Inside ScheduledParameterMngService updateSchedule()");
        UUID scheduleParameterId = request.getGtmsCommonRequest().getId();

        ScheduledParameterDetails scheduledParameterDetails = scheduledParameterDetailsRepository
                .findByIdAndIsDeletedFalse(scheduleParameterId)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_SCHEDULE_PARAMETER_ID, messages.get(INVALID_SCHEDULE_PARAMETER_ID), new Throwable()));

        checkAndValidateIfUserIsMerchant(scheduledParameterDetails.getMerchantId(), request.getApiInContext(),
                merchantDetailsRepository, messages);
        ScheduledParameterDetails cloneScheduleParameters = GTMSCommonUtils
                .copyProperties(ScheduledParameterDetails.class, scheduledParameterDetails);

        validateDates(request.getStatus().name(), request.getValidFrom(), request.getValidUpTo(),
                request.getApiInContext(), messages);

        String input = GTMSCommonUtils.getChecksum(scheduledParameterDetails.getParameterInfo());
        String output = GTMSCommonUtils.getChecksum(request.getParameterInfo());

        log.info("<-- Inside ScheduledParameterMngService updateSchedule()");

        if (!input.equals(output)) {
            scheduledParameterDetails.setParameterInfo(request.getParameterInfo());
            scheduledParameterDetails.setStatus(request.getStatus());
        } else if (!request.getEventSubType().equals(RE_SCHEDULE)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    NO_CHANGE_IN_PARAMETER_INFO, messages.get(NO_CHANGE_IN_PARAMETER_INFO), new Throwable());
        }

        scheduledParameterDetails.setValidFrom(request.getValidFrom());
        scheduledParameterDetails.setValidUpTo(request.getValidUpTo());

        scheduledParameterDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        scheduledParameterDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        ScheduledParameterDetails parameterDetails = scheduledParameterDetailsRepository
                .save(scheduledParameterDetails);
        if (request.getStatus().equals(ScheduleStatus.ACTIVE)) {
            DeviceDetails deviceDetails = deviceDetailsRepository
                    .findBySerialNumberAndIsDeleted(parameterDetails.getSerialNumber(), false);
            if (deviceDetails.getFcmAccessToken() != null) {
                pushNotificationToPos(deviceDetails.getFcmAccessToken(), ScheduledFiles.PARAMETERS.name());
            }
        }
        String auditMessage = "ScheduledParameterRequest Updated Successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneScheduleParameters, scheduledParameterDetails);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, scheduledParameterDetails.getId(),
                request.getEventType(), request.getEventSubType(), auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("<-- Inside ScheduledParameterMngService updateSchedule()");
        return prepareScheduleParameterResponse(parameterDetails, request.getApiInContext().getInputRefId(),
                auditMessage);
    }

    public ScheduledParameterResponse deleteScheduleParameter(DeleteScheduledParameterRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ScheduledParameterMngService deleteScheduleParameter()");
        int total = (request.getScheduledParameterIds() != null) ? request.getScheduledParameterIds().size() : 0;
        if (total > BULK_JOB_THRESHOLD) {
            BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.SCHEDULE_PARAMETER, total);
            CompletableFuture.runAsync(
                    () -> bulkScheduleParameterDeletion(bulkJobStatus.getJobId(), request),
                    new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext()));
            return getScheduledParameterResponse("bulk schedule parameter delete job created.",
                    request.getApiInContext() != null ? request.getApiInContext().getInputRefId() : "", bulkJobStatus);
        }
        List<BulkIdsInfo> scheduledParameterIds = validateBulkIdsInfo(request.getScheduledParameterIds());
        List<BulkIdsInfo> successList = new ArrayList<>();
        List<BulkIdsInfo> failedList = new ArrayList<>();
        processDeleteScheduleParameterBatch(scheduledParameterIds, request, successList, failedList);
        BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(
                successList.stream()
                        .map(info -> {
                            info.setFailedReason(null);
                            return info;
                        })
                        .toList(),
                failedList);
        return prepareScheduleParameterResponse(bulkCommonResponse, request.getApiInContext().getInputRefId(),
                "ScheduledParameter Deleted Successfully");
    }

    private static ScheduledParameterResponse getScheduledParameterResponse(String message, String inputRefId,
            BulkJobStatus bulkJobStatus) {
        ScheduledParameterResponse response = new ScheduledParameterResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());
        response.setApiOutContext(apiOutContext);
        response.setBulkJobStatus(bulkJobStatus);
        return response;
    }

    public void bulkScheduleParameterDeletion(String jobId, DeleteScheduledParameterRequest request) {
        log.info("--> ScheduledParameterMngService bulkScheduleParameterDeletion() for jobId: {}", jobId);
        List<BulkIdsInfo> allSuccessList = new ArrayList<>();
        List<BulkIdsInfo> allFailedList = new ArrayList<>();
        try {
            List<BulkIdsInfo> scheduledParameterIds = validateBulkIdsInfo(request.getScheduledParameterIds());
            int batchSize = BULK_JOB_THRESHOLD;
            for (int start = 0; start < scheduledParameterIds.size(); start += batchSize) {
                int end = Math.min(start + batchSize, scheduledParameterIds.size());
                List<BulkIdsInfo> batch = scheduledParameterIds.subList(start, end);

                List<BulkIdsInfo> batchSuccess = new ArrayList<>();
                List<BulkIdsInfo> batchFailed = new ArrayList<>();
                processDeleteScheduleParameterBatch(batch, request, batchSuccess, batchFailed);

                allSuccessList.addAll(batchSuccess);
                allFailedList.addAll(batchFailed);

                if (!batchFailed.isEmpty()) {
                    bulkJobService.markFailed(jobId, batchFailed.size());
                }
                if (!batchSuccess.isEmpty()) {
                    bulkJobService.markSuccess(jobId, batchSuccess.size());
                }
            }
        } catch (Exception e) {
            log.error("Unexpected error in bulkScheduleParameterDeletion for jobId {}: ", jobId, e);
        } finally {
            log.info(
                    "<-- ScheduledParameterMngService bulkScheduleParameterDeletion() finished for jobId: {}, success: {}, failed: {}",
                    jobId, allSuccessList.size(), allFailedList.size());
            BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(
                    allSuccessList.stream().map(info -> {
                        info.setFailedReason(null);
                        return info;
                    }).toList(),
                    allFailedList);
            bulkJobService.markCompleted(jobId, bulkCommonResponse);
        }
    }

    private void processDeleteScheduleParameterBatch(List<BulkIdsInfo> batch,
            DeleteScheduledParameterRequest request,
            List<BulkIdsInfo> batchSuccessList,
            List<BulkIdsInfo> batchFailedList) {
        List<ScheduledParameterDetails> detailsToDelete = new ArrayList<>();
        for (BulkIdsInfo info : batch) {
            if (StringUtils.isNotBlank(info.getFailedReason())) {
                batchFailedList.add(info);
                continue;
            }
            if (info.getId() == null || info.getId().trim().isEmpty()) {
                info.setFailedReason(messages.get(INVALID_SCHEDULE_PARAMETER_ID));
                batchFailedList.add(info);
                continue;
            }
            ScheduledParameterDetails scheduledParameterDetails;
            try {
                scheduledParameterDetails = scheduledParameterDetailsRepository
                        .findByIdAndIsDeletedFalse(UUID.fromString(info.getId()))
                        .orElse(null);
            } catch (Exception e) {
                info.setFailedReason(messages.get(INVALID_SCHEDULE_PARAMETER_ID));
                batchFailedList.add(info);
                continue;
            }
            if (scheduledParameterDetails == null) {
                info.setFailedReason(messages.get(INVALID_SCHEDULE_PARAMETER_ID));
                batchFailedList.add(info);
            } else {
                try {
                    checkAndValidateIfUserIsMerchant(scheduledParameterDetails.getMerchantId(),
                            request.getApiInContext(), merchantDetailsRepository, messages);
                    detailsToDelete.add(scheduledParameterDetails);
                    batchSuccessList.add(info);
                } catch (Exception exception) {
                    info.setFailedReason(exception.getMessage());
                    batchFailedList.add(info);
                }
            }
        }
        if (!detailsToDelete.isEmpty()) {
            List<AuditDetails> auditDetailsList = detailsToDelete.stream().map(details -> {
                ScheduledParameterDetails clone = GTMSCommonUtils.copyProperties(ScheduledParameterDetails.class,
                        details);
                details.setIsDeleted(Boolean.TRUE);
                details.setUpdatedBy(GTMSCommonUtils.getUserName());
                details.setUpdatedTs(Timestamp.from(Instant.now()));
                String auditMessage = "ScheduledParameter Deleted Successfully";
                Changeset changeset = GTMSCommonUtils.getChangeSet(clone, details);
                return GTMSCommonUtils.prepareAuditDetails(changeset, details.getId(),
                        request.getEventType(), request.getEventSubType(), auditMessage);
            }).toList();
            scheduledParameterDetailsRepository.saveAll(detailsToDelete);
            auditDetailsRepository.saveAll(auditDetailsList);
        }
    }

    public ScheduledParameterResponse selectScheduleParameter(GetScheduledParameterRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ScheduledParameterMngService getScheduleParameter()");
        UUID scheduleParameterId = request.getGtmsCommonRequest().getId();
        ScheduledParameterDetails scheduledParameterDetails = scheduledParameterDetailsRepository
                .findById(scheduleParameterId)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_SCHEDULE_PARAMETER_ID, messages.get(INVALID_SCHEDULE_PARAMETER_ID), new Throwable()));

        if (Boolean.TRUE.equals(scheduledParameterDetails.getIsDeleted()))
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_SCHEDULE_PARAMETER_ID, messages.get(INVALID_SCHEDULE_PARAMETER_ID), new Throwable());

        checkAndValidateIfUserIsMerchant(scheduledParameterDetails.getMerchantId(), request.getApiInContext(),
                merchantDetailsRepository, messages);
        log.info("<-- Inside ScheduledParameterMngService getScheduleParameter()");

        return prepareScheduleParameterResponse(scheduledParameterDetails, request.getApiInContext().getInputRefId(),
                messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    public ScheduledParameterResponse getAllStoreRelatedParameters(
            GetStoreAssociatedScheduledParameterRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ScheduledParameterMngService getAllStoreRelatedParameters()");
        UUID storeId = request.getGtmsCommonRequest().getId();

        StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(storeId, Boolean.FALSE)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_STORE_ID, messages.get(INVALID_STORE_ID), new Throwable()));

        checkAndValidateIfUserIsMerchant(storeDetails.getMerchantId(), request.getApiInContext(),
                merchantDetailsRepository, messages);
        Pageable pageable = PaginationUtil.getPageable(request);
        Page<ScheduledParameterDetails> page = scheduledParameterDetailsRepository
                .findAllByStoreIdAndIsDeletedFalse(storeId, pageable);
        List<ScheduledParameterDetails> storeAssociatedParameters;
        PageDetails pageDetails;

        if (page != null && page.hasContent()) {
            storeAssociatedParameters = page.getContent();
            pageDetails = PageDetails.fromPage(page);
        } else if (page != null && page.getTotalElements() > 0) {
            storeAssociatedParameters = Collections.emptyList();
            pageDetails = PageDetails.fromPage(page);
        } else {
            storeAssociatedParameters = scheduledParameterDetailsRepository
                    .findByStoreId(storeId)
                    .orElse(Collections.emptyList())
                    .stream()
                    .filter(paramRes -> !paramRes.getIsDeleted())
                    .sorted(Comparator.comparing(ScheduledParameterDetails::getUpdatedTs))
                    .toList()
                    .reversed();
            pageDetails = null;
        }

        if (storeAssociatedParameters.isEmpty() && (pageDetails == null || pageDetails.getTotalElements() == 0)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    STORE_ASSOCIATED_SCHEDULE_PARAMETER_NOT_FOUND,
                    messages.get(STORE_ASSOCIATED_SCHEDULE_PARAMETER_NOT_FOUND), new Throwable());
        }

        log.info("<-- Inside ScheduledParameterMngService getAllStoreRelatedParameters()");
        return prepareScheduleParameterResponse(storeAssociatedParameters, request.getApiInContext().getInputRefId(),
                messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    public ScheduledParameterResponse getAllMerchantRelatedParameters(
            GetMerchantAssociatedScheduledParameterRequest request) {
        evaluate(request.getApiInContext());

        checkAndValidateIfUserIsMerchant(request.getGtmsCommonRequest().getId(), request.getApiInContext(),
                merchantDetailsRepository, messages);
        merchantDetailsRepository.findByIdAndIsDeleted(request.getGtmsCommonRequest().getId(), false)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

        log.info("--> Inside ScheduledParameterMngService getAllMerchantRelatedParameters()");
        UUID merchantId = request.getGtmsCommonRequest().getId();
        Pageable pageable = PaginationUtil.getPageable(request);
        Page<ScheduledParameterDetails> page = scheduledParameterDetailsRepository
                .findAllByMerchantIdAndIsDeletedFalse(merchantId, pageable);
        List<ScheduledParameterDetails> sortedScheduleParametersList;
        PageDetails pageDetails;

        if (page != null && page.hasContent()) {
            sortedScheduleParametersList = page.getContent();
            pageDetails = PageDetails.fromPage(page);
        } else if (page != null && page.getTotalElements() > 0) {
            sortedScheduleParametersList = Collections.emptyList();
            pageDetails = PageDetails.fromPage(page);
        } else {
            sortedScheduleParametersList = scheduledParameterDetailsRepository
                    .findByMerchantId(merchantId)
                    .orElse(Collections.emptyList())
                    .stream()
                    .filter(scheduleParam -> !scheduleParam.getIsDeleted())
                    .sorted(Comparator.comparing(ScheduledParameterDetails::getUpdatedTs))
                    .toList()
                    .reversed();
            pageDetails = null;
        }

        if (sortedScheduleParametersList.isEmpty() && (pageDetails == null || pageDetails.getTotalElements() == 0)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    MERCHANT_ASSOCIATED_SCHEDULE_PARAMETER_NOT_FOUND,
                    messages.get(MERCHANT_ASSOCIATED_SCHEDULE_PARAMETER_NOT_FOUND), new Throwable());
        }

        log.info("<-- Inside ScheduledParameterMngService getAllMerchantRelatedParameters()");
        return prepareScheduleParameterResponse(sortedScheduleParametersList, request.getApiInContext().getInputRefId(),
                messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    public ScheduledParameterResponse getAllScheduleParameters(PaginationRequest request) {
        log.info("--> Inside ScheduledParameterMngService getAllScheduleParameters()");
        evaluate(request.getApiInContext());
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(),
                merchantDetailsRepository, messages);
        Pageable pageable = PaginationUtil.getPageable(request);
        Page<ScheduledParameterDetails> page;
        if (fetchedMerchantDetails != null) {
            page = scheduledParameterDetailsRepository
                    .findAllByMerchantIdAndIsDeletedFalse(fetchedMerchantDetails.getId(), pageable);
        } else {
            page = scheduledParameterDetailsRepository.findAllByIsDeletedFalse(pageable);
        }

        List<ScheduledParameterDetails> sortedAllParameters;
        PageDetails pageDetails;
        if (page != null && page.hasContent()) {
            sortedAllParameters = page.getContent();
            pageDetails = PageDetails.fromPage(page);
        } else if (page != null && page.getTotalElements() > 0) {
            sortedAllParameters = Collections.emptyList();
            pageDetails = PageDetails.fromPage(page);
        } else {
            sortedAllParameters = scheduledParameterDetailsRepository
                    .findAll()
                    .stream()
                    .filter(scheduledParam -> !scheduledParam.getIsDeleted())
                    .filter(configFiles -> fetchedMerchantDetails == null
                            || configFiles.getMerchantId().equals(fetchedMerchantDetails.getId()))
                    .sorted(Comparator.comparing(ScheduledParameterDetails::getUpdatedTs))
                    .toList()
                    .reversed();
            pageDetails = null;
        }
        log.info("<-- Inside ScheduledParameterMngService getAllScheduleParameters()");
        return prepareScheduleParameterResponse(sortedAllParameters, request.getApiInContext().getInputRefId(),
                messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    public ScheduledParameterResponse getTerminalParameters(GetBySerialNumberRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ScheduledParameterMngService getNextCommandBySerialNumbers()");
        String serialNumber = request.getSerialNumber();
        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(serialNumber,
                Boolean.FALSE);
        if (isNull(deviceDetails)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
        }

        ScheduledParameterDetails scheduledParameterDetails = scheduledParameterDetailsRepository
                .findBySerialNumberAndIsDeleted(serialNumber, false)
                .orElse(Collections.emptyList())
                .stream()
                .filter(params -> !params.getIsDeleted() && !params.getStatus().equals(ScheduleStatus.COMPLETED))
                .sorted(Comparator.comparing(ScheduledParameterDetails::getUpdatedTs))
                .toList()
                .reversed()
                .stream()
                .findFirst()
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_SCHEDULE_SERIAL_NUMBER, messages.get(INVALID_SCHEDULE_SERIAL_NUMBER), new Throwable()));

        StoreDetails storeDetails = storeDetailsRepository.findById(scheduledParameterDetails.getStoreId())
                .orElse(null);

        ScheduleParameterDto scheduleParameterDto = ScheduleParameterDto
                .builder()
                .parameterInfo(
                        scheduledParameterDetails.getStatus().name().equals(ScheduleStatus.ACTIVE.name())
                                ? scheduledParameterDetails.getParameterInfo()
                                : null)
                .heartBeatInterval(storeDetails != null ? storeDetails.getHeartBeatTimeInterval() : null)
                .build();
        log.info("<-- Inside ScheduledParameterMngService getNextCommandBySerialNumbers()");

        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(messages.get(AppErrorConstants.SUCCESS_CODE));
        apiOutContext.setOutputRefId(request.getApiInContext().getInputRefId());
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());
        apiOutContext.setNextCommandDetails(
                switch (scheduledParameterDetails.getStatus()) {
                    case ACTIVE -> NextCommandDetails.ACTIVE;
                    case INACTIVE -> NextCommandDetails.INACTIVE;
                    default -> NextCommandDetails.NONE;
                });

        ScheduledParameterResponse scheduledParameterResponse = new ScheduledParameterResponse();
        scheduledParameterResponse.setApiOutContext(apiOutContext);
        scheduledParameterResponse.setOutputData(scheduleParameterDto);
        return scheduledParameterResponse;
    }

    public ScheduledParameterResponse updateAcknowledge(CommonScheduleAckRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ScheduledParameterMngService updateNextCommandBySerialNumbers()");
        String serialNumber = request.getSerialNumber();
        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(serialNumber,
                Boolean.FALSE);
        if (isNull(deviceDetails)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
        }

        ScheduledParameterDetails scheduledParameterDetails = scheduledParameterDetailsRepository
                .findBySerialNumberAndIsDeleted(serialNumber, false)
                .orElse(Collections.emptyList())
                .stream()
                .filter(params -> !params.getIsDeleted() && !params.getStatus().equals(ScheduleStatus.COMPLETED))
                .sorted(Comparator.comparing(ScheduledParameterDetails::getUpdatedTs))
                .toList()
                .reversed()
                .stream()
                .findFirst()
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_SCHEDULE_SERIAL_NUMBER, messages.get(INVALID_SCHEDULE_SERIAL_NUMBER), new Throwable()));
        ScheduledParameterDetails cloneScheduleParameters = GTMSCommonUtils
                .copyProperties(ScheduledParameterDetails.class, scheduledParameterDetails);
        scheduledParameterDetails.setStatus(ScheduleStatus.COMPLETED);
        scheduledParameterDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        scheduledParameterDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        ScheduledParameterDetails details = scheduledParameterDetailsRepository.save(scheduledParameterDetails);
        String message = "Serial Number " + details.getSerialNumber() + " Status Updated successfully";
        String auditMessage = "Serial Number Status Updated successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneScheduleParameters, scheduledParameterDetails);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, scheduledParameterDetails.getId(),
                request.getEventType(), request.getEventSubType(), auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("<-- Inside ScheduledParameterMngService updateNextCommandBySerialNumbers()");

        return prepareScheduleParameterResponse(message, request.getApiInContext().getInputRefId(),
                messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    @Override
    public void evaluate(ScheduledParameterRequest request) throws CommonValidationException {
        // Intentionally left blank
    }

    public ScheduledParameterResponse fetchBySerialNumber(GetBySerialNumberRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ScheduledParameterMngService fetchBySerialNumber()");
        String serialNumber = request.getSerialNumber();
        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(serialNumber,
                Boolean.FALSE);
        if (isNull(deviceDetails)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
        }

        checkAndValidateIfUserIsMerchant(deviceDetails.getMerchantId(), request.getApiInContext(),
                merchantDetailsRepository, messages);
        ScheduledParameterDetails scheduledParameterDetails = scheduledParameterDetailsRepository
                .findBySerialNumberAndIsDeleted(serialNumber, false)
                .orElse(Collections.emptyList())
                .stream()
                .sorted(Comparator.comparing(ScheduledParameterDetails::getUpdatedTs))
                .toList()
                .reversed()
                .stream()
                .findFirst()
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_SCHEDULE_SERIAL_NUMBER, messages.get(INVALID_SCHEDULE_SERIAL_NUMBER), new Throwable()));
        log.info("<-- Inside ScheduledParameterMngService fetchBySerialNumber()");
        return prepareScheduleParameterResponse(scheduledParameterDetails, request.getApiInContext().getInputRefId(),
                messages.get(AppErrorConstants.SUCCESS_CODE));
    }

}
