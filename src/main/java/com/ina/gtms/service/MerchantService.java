package com.ina.gtms.service;

import com.ina.common.model.ApiInContext;
import com.ina.gtms.entity.*;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.StatusType;
import com.ina.gtms.exception.CommonFileUploadException;
import com.ina.gtms.keyauth.model.UserCreationResult;
import com.ina.gtms.keyauth.model.UserDataRequest;
import com.ina.gtms.keyauth.service.UserCreationService;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.bulkupdates.BulkCommonResponse;
import com.ina.gtms.model.bulkupdates.bulkmerchant.BulkMerchantInfo;
import com.ina.gtms.model.bulkupdates.bulkmerchant.BulkMerchantRequest;
import com.ina.gtms.model.merchant.*;
import com.ina.gtms.repository.*;
import com.ina.gtms.utils.GTMSCommonUtils;
import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.concurrent.DelegatingSecurityContextExecutor;
import org.springframework.security.concurrent.DelegatingSecurityContextRunnable;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ina.gtms.bulkjob.enums.BulkJobType;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.bulkjob.service.BulkJobService;
import com.ina.gtms.model.common.PageDetails;
import com.ina.gtms.utils.PaginationUtil;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.stream.Collectors;

import static com.ina.gtms.constants.ApiConstants.MERCHANT;
import static com.ina.gtms.enums.MaxDeviceCountRequestStatus.PENDING;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static com.ina.gtms.utils.GTMSCommonUtils.*;

@Slf4j
@Service
public class MerchantService extends CommonValidator<MerchantUpdateRequest> {

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final DeviceDetailsRepository deviceDetailsRepository;

    private final DeviceMngService deviceMngService;

    private final StoreDetailsRepository storeDetailsRepository;

    private final AcquirerTnxDetailsRepository acquirerDetailsRepository;

    private final AuditDetailsRepository auditDetailsRepository;

    private final MaxDeviceCountRequestRepository maxDeviceCountRequestRepository;

    private final MaxRkiCountRequestRepository maxRkiCountRequestRepository;

    private final EmailService emailService;

    private final ExecutorService executorService;

    private final UserCreationService userCreationService;

    private final BulkJobService bulkJobService;

    @Qualifier("bulkExecutor")
    private final Executor bulkExecutor;

    @Value("${tnx.device.create}")
    private String tnxDeviceCreateBaseUrl;

    @Value("${config.heartbeat-interval}")
    private Integer heartBeatInterval;

    @Autowired
    protected MerchantService(InaPayMessages messages, MerchantDetailsRepository merchantDetailsRepository,
            DeviceDetailsRepository deviceDetailsRepository, DeviceMngService deviceMngService,
            StoreDetailsRepository storeDetailsRepository, AcquirerTnxDetailsRepository acquirerDetailsRepository,
            AuditDetailsRepository auditDetailsRepository,
            MaxDeviceCountRequestRepository maxDeviceCountRequestRepository,
            MaxRkiCountRequestRepository maxRkiCountRequestRepository, EmailService emailService,
            ExecutorService executorService, UserCreationService userCreationService, BulkJobService bulkJobService,
            Executor bulkExecutor) {
        super(messages);
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.deviceDetailsRepository = deviceDetailsRepository;
        this.deviceMngService = deviceMngService;
        this.storeDetailsRepository = storeDetailsRepository;
        this.acquirerDetailsRepository = acquirerDetailsRepository;
        this.auditDetailsRepository = auditDetailsRepository;
        this.maxDeviceCountRequestRepository = maxDeviceCountRequestRepository;
        this.maxRkiCountRequestRepository = maxRkiCountRequestRepository;
        this.emailService = emailService;
        this.executorService = executorService;
        this.userCreationService = userCreationService;
        this.bulkJobService = bulkJobService;
        this.bulkExecutor = bulkExecutor;
    }

    /**
     * This evaluates() is intentionally left blank because:
     * - This is override form the ina-pay-common
     */
    @Override
    public void evaluate(MerchantUpdateRequest request) throws CommonValidationException {
        // Intentionally left blank
    }

    @Transactional
    public MerchantResponse addMerchant(MerchantCreateRequest request) {

        log.info("Started add merchant......!");
        evaluate(request.getApiInContext());
        MerchantInfo merchantInfo = request.getMerchantInfo();
        merchantInfo.setName(merchantInfo.getName().replace(" ", "_"));

        boolean isExists = merchantDetailsRepository.existsByNameAndIsDeleted(merchantInfo.getName(), Boolean.FALSE);
        if (isExists) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    DUPLICATE_MERCHANT_NAME, messages.get(DUPLICATE_MERCHANT_NAME), new Throwable());
        } else if (merchantDetailsRepository.existsByMerchantGivenIdAndIsDeleted(merchantInfo.getMerchantGivenId(),
                Boolean.FALSE)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    DUPLICATE_MERCHANT_GIVEN_ID, messages.get(DUPLICATE_MERCHANT_GIVEN_ID), new Throwable());
        } else {
            MerchantDetails merchantDetails = getMerchantDetails(merchantInfo);
            MerchantDetails details = merchantDetailsRepository.save(merchantDetails);
            try {
                String authToken = extractBearerToken();
                String clientUuid = userCreationService.getClientUuid(authToken);
                String merchantRoleUuid = userCreationService.getClientRoleId(clientUuid, MERCHANT, authToken);
                UserDataRequest userDataRequest = userCreationService.createUserAndAssignMerchantRoleInKeycloak(
                        prepareUserDataRequestList(List.of(details)).getFirst(),
                        authToken, clientUuid, merchantRoleUuid, request.getFrontendBaseUrl()).block();

                if (userDataRequest != null) {
                    details.setUserId(userDataRequest.getUserId());
                    details = merchantDetailsRepository.save(details);
                }
            } catch (Exception exception) {
                merchantDetailsRepository.delete(details);
                throw new CommonFileUploadException(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR.value(),
                        request.getApiInContext().getInputRefId());
            }
            log.info("Merchant details fetched successfully : {}", details);
            String message = "Merchant Created Successfully";
            Changeset changeSet = GTMSCommonUtils.getChangeSet(details);
            AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, details.getId(),
                    request.getEventType(), request.getEventSubType(), message);
            auditDetailsRepository.save(auditDetails);
            log.info("Add merchant audited successfully...!");
            return getMerchantResponse(message, request.getApiInContext(), details);
        }

    }

    public MerchantResponse updateMerchant(MerchantUpdateRequest request) {

        log.info("Initiate updating merchant info....!");
        evaluate(request);
        UUID merchantId = request.getGtmsCommonRequest().getId();
        log.info("Update merchant details for the requested merchant id : {}", merchantId);
        checkAndValidateIfUserIsMerchant(merchantId, request.getApiInContext(), merchantDetailsRepository, messages);
        MerchantDetails persistedMerchant = merchantDetailsRepository
                .findByIdAndIsDeleted(merchantId, false)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

        MerchantDetails cloneMerchant = GTMSCommonUtils
                .copyProperties(MerchantDetails.class, persistedMerchant);
        persistedMerchant.setContactName(request.getContactName());
        persistedMerchant.setPhone(request.getPhone());
        StatusType statusToApply = null;
        if (request.getMerchantStatus() != null) {
            statusToApply = request.getMerchantStatus();
        }

        if (statusToApply != null) {
            persistedMerchant.setStatus(statusToApply);
            if (persistedMerchant.getUserId() != null && !persistedMerchant.getUserId().isBlank()) {
                boolean isUserEnabled = StatusType.ACTIVE.equals(statusToApply);
                userCreationService.updateUserEnableStatusInKeycloak(persistedMerchant.getUserId(), isUserEnabled);
            }
        }

        if (request.getIsOtpRequired() != null && !request.getIsOtpRequired().isBlank()) {
            boolean isOtp = Boolean.parseBoolean(request.getIsOtpRequired().trim());
            persistedMerchant.setIsOtpRequired(isOtp);
            if (persistedMerchant.getUserId() != null && !persistedMerchant.getUserId().isBlank()) {
                userCreationService.updateUserOtpStatusInKeycloak(persistedMerchant.getUserId(), isOtp);
            }
        }

        persistedMerchant.setUpdatedBy(GTMSCommonUtils.getUserName());
        persistedMerchant.setUpdatedTs(Timestamp.from(Instant.now()));
        MerchantDetails merchantDetails = merchantDetailsRepository.save(persistedMerchant);
        String addMessage = "Merchant Updated Successfully";
        log.info(addMessage);
        Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneMerchant, persistedMerchant);
        AuditDetails auditDetails = GTMSCommonUtils
                .prepareAuditDetails(changeSet, cloneMerchant.getId(), request.getEventType(),
                        request.getEventSubType(), addMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("Audit info saved successfully merchant update");
        return getMerchantResponse(addMessage, request.getApiInContext(), merchantDetails);
    }

    private MerchantDetails getMerchantDetails(MerchantInfo merchantInfo) {
        return MerchantDetails.builder()
                .name(merchantInfo.getName())
                .contactName(merchantInfo.getContactName())
                .phone(merchantInfo.getPhone())
                .email(merchantInfo.getEmail())
                .status(merchantInfo.getMerchantStatus())
                .createdBy(GTMSCommonUtils.getUserName())
                .updatedBy(GTMSCommonUtils.getUserName())
                .createdTs(Timestamp.from(Instant.now()))
                .updatedTs(Timestamp.from(Instant.now()))
                .status(StatusType.ACTIVE)
                .merchantGivenId(merchantInfo.getMerchantGivenId())
                .isDeleted(false)
                .maxDeviceCount(Integer.parseInt(merchantInfo.getMaxDeviceCount()))
                .currentDeviceCount(Integer.parseInt(merchantInfo.getMaxDeviceCount()))
                .maxRkiCount(Integer.parseInt(merchantInfo.getMaxRkiCount()))
                .currentRkiCount(Integer.parseInt(merchantInfo.getMaxRkiCount()))
                .isOtpRequired(merchantInfo.getIsOtpRequired() != null
                        && Boolean.parseBoolean(merchantInfo.getIsOtpRequired().trim()))
                .build();
    }

    public MerchantResponse delete(CommonDeleteRequest request) {
        log.info("initiated delete merchant.....!");
        evaluate(request.getApiInContext());
        UUID merchantId = request.getGtmsCommonRequest().getId();

        log.info("Requested merchant id for deletion: {}", merchantId);
        String inputRefId = request.getApiInContext().getInputRefId();

        MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)
                .orElseThrow(() -> new CommonValidationException(inputRefId,
                        INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

        boolean hasPendingRequest = maxDeviceCountRequestRepository
                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(merchantId, PENDING)
                .isPresent();
        if (hasPendingRequest) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(), MERCHANT_HAS_PENDING_REQUEST,
                    messages.get(MERCHANT_HAS_PENDING_REQUEST), new Throwable());
        }
        boolean hasRkiPendingRequest = maxRkiCountRequestRepository
                .findByModuleIdAndMaxRkiCountRequestStatusAndIsDeletedFalse(merchantId, PENDING)
                .isPresent();
        if (hasRkiPendingRequest) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    MERCHANT_HAS_RKI_PENDING_REQUEST,
                    messages.get(MERCHANT_HAS_RKI_PENDING_REQUEST), new Throwable());
        }

        MerchantDetails cloneMerchantDetails = GTMSCommonUtils.copyProperties(MerchantDetails.class, merchantDetails);
        List<DeviceDetails> allByMerchantId = deviceDetailsRepository.findAllByMerchantId(merchantId)
                .orElse(Collections.emptyList());
        List<DeviceDetails> filteredDeviceDetailsList = allByMerchantId
                .stream()
                .filter(details -> !details.getIsDeleted())
                .toList();

        if (CollectionUtils.isNotEmpty(filteredDeviceDetailsList))
            throw new CommonValidationException(inputRefId,
                    MERCHANT_DEVICE_CAN_NOT_DELETED, messages.get(MERCHANT_DEVICE_CAN_NOT_DELETED), new Throwable());

        List<StoreDetails> filteredStoreList = storeDetailsRepository.findByMerchantId(merchantId)
                .orElse(Collections.emptyList())
                .stream()
                .filter(storeDetails -> !storeDetails.getIsDeleted())
                .toList();

        if (CollectionUtils.isNotEmpty(filteredStoreList))
            throw new CommonValidationException(inputRefId,
                    MERCHANT_STORE_CAN_NOT_DELETED, messages.get(MERCHANT_STORE_CAN_NOT_DELETED), new Throwable());

        List<AcquirerTnxDetails> filterdAcquirerList = allByMerchantId
                .stream()
                .filter(details -> !details.getIsDeleted())
                .flatMap(details -> acquirerDetailsRepository.findAllById(details.getAcquirerIds()).stream())
                .filter(acquirerDetails -> acquirerDetails.getStatus().equalsIgnoreCase("A"))
                .toList();

        if (CollectionUtils.isNotEmpty(filterdAcquirerList))
            throw new CommonValidationException(inputRefId,
                    MERCHANT_ACQUIRER_CAN_NOT_DELETED, messages.get(MERCHANT_ACQUIRER_CAN_NOT_DELETED),
                    new Throwable());

        merchantDetails.setIsDeleted(Boolean.TRUE);
        merchantDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        merchantDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        if (merchantDetails.getUserId() != null) {
            try {
                userCreationService.deleteKeycloakUser(merchantDetails.getUserId());
            } catch (Exception exception) {
                log.error("Exception occurred due to : {}", exception.getMessage(), exception);
            }
        }
        merchantDetailsRepository.save(merchantDetails);
        String message = "Merchant deleted successfully";
        log.info("{} with merchant id :{}", message, merchantId);
        Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneMerchantDetails, merchantDetails);
        AuditDetails auditDetails = GTMSCommonUtils
                .prepareAuditDetails(changeSet, merchantDetails.getId(), EventType.MERCHANT, EventSubType.DELETE,
                        message);

        auditDetailsRepository.save(auditDetails);
        log.info("Audit details updated for merchant delete");

        return getMerchantResponse(message, request.getApiInContext(), null);
    }

    public MerchantResponse getMerchant(MerchantGetRequest request) {
        UUID id = request.getGtmsCommonRequest().getId();
        log.info("Stated Get merchant details for requested merchant id : {}", id);
        evaluate(request.getApiInContext());
        checkAndValidateIfUserIsMerchant(id, request.getApiInContext(), merchantDetailsRepository, messages);
        MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(id, false)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

        log.info("Fetched merchant details :{}", merchantDetails);
        return getMerchantResponse(messages.get(AppErrorConstants.SUCCESS_CODE), request.getApiInContext(),
                merchantDetails);
    }

    public MerchantResponse getAllMerchants(MerchantGetAllRequest request) {
        evaluate(request.getApiInContext());
        log.info("Get all merchants");
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(),
                merchantDetailsRepository, messages);
        List<MerchantDetails> merchantsList;
        if (fetchedMerchantDetails != null) {
            merchantsList = List.of(fetchedMerchantDetails);
        } else {
            merchantsList = merchantDetailsRepository.findAllByIsDeletedFalse();
        }

        List<MerchantDetails> sortedMerchantsList = merchantsList
                .stream()
                .sorted(Comparator.comparing(MerchantDetails::getUpdatedTs))
                .toList()
                .reversed();

        log.info("<-- Inside MerchantService getAllMerchants()");
        return getMerchantResponse(messages.get(AppErrorConstants.SUCCESS_CODE), request.getApiInContext(),
                sortedMerchantsList);
    }

    public MerchantResponse getAllMerchantWithStores(GetAllMerchantWithStoresRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside MerchantService getAllMerchantWithStores()");

        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(
                request.getApiInContext(), merchantDetailsRepository, messages);

        UUID requestedMerchantId = null;
        if (StringUtils.isNotBlank(request.getMerchantId())) {
            try {
                requestedMerchantId = UUID.fromString(request.getMerchantId());
            } catch (IllegalArgumentException e) {
                throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), e);
            }
        }

        if (fetchedMerchantDetails != null) {
            if (requestedMerchantId != null && !fetchedMerchantDetails.getId().equals(requestedMerchantId)) {
                throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable());
            }
            requestedMerchantId = fetchedMerchantDetails.getId();
        }

        boolean isPagination = Boolean.TRUE.equals(request.getIsPaginationRequired())
                || (request.getPageNumber() != null && request.getPageSize() != null);

        List<MerchantWithStoresDetails> merchantWithStoresList;
        PageDetails pageDetails = null;

        if (requestedMerchantId != null) {
            MerchantDetails merchant = (fetchedMerchantDetails != null
                    && fetchedMerchantDetails.getId().equals(requestedMerchantId))
                            ? fetchedMerchantDetails
                            : merchantDetailsRepository.findByIdAndIsDeleted(requestedMerchantId, false)
                                    .orElseThrow(() -> new CommonValidationException(
                                            request.getApiInContext().getInputRefId(),
                                            INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

            List<StoreDetails> stores = storeDetailsRepository.findAllByMerchantIdAndIsDeletedFalse(merchant.getId());
            merchantWithStoresList = List.of(MerchantWithStoresDetails.from(merchant, stores));
            if (isPagination) {
                pageDetails = PageDetails.builder()
                        .pageNumber(0)
                        .pageSize(request.getPageSize() != null ? request.getPageSize() : 1)
                        .totalElements(1L)
                        .totalPages(1)
                        .isFirst(true)
                        .isLast(true)
                        .hasNext(false)
                        .hasPrevious(false)
                        .build();
            }
        } else if (isPagination) {
            Pageable pageable = PaginationUtil.getPageable(request.getPageNumber(), request.getPageSize(),
                    request.getSortBy(), request.getSortDirection());
            Page<MerchantDetails> merchantPage = merchantDetailsRepository.findAllByIsDeletedFalse(pageable);

            if (merchantPage.hasContent()) {
                List<UUID> merchantIds = merchantPage.getContent().stream()
                        .map(MerchantDetails::getId)
                        .toList();

                List<StoreDetails> storeList = storeDetailsRepository
                        .findAllByMerchantIdInAndIsDeletedFalse(merchantIds);
                Map<UUID, List<StoreDetails>> storeMap = storeList.stream()
                        .collect(Collectors.groupingBy(StoreDetails::getMerchantId));

                merchantWithStoresList = merchantPage.getContent().stream()
                        .map(merchant -> MerchantWithStoresDetails.from(
                                merchant,
                                storeMap.getOrDefault(merchant.getId(), Collections.emptyList())))
                        .toList();
            } else {
                merchantWithStoresList = Collections.emptyList();
            }
            pageDetails = PageDetails.fromPage(merchantPage);
        } else {
            List<MerchantDetails> merchants = merchantDetailsRepository.findAllByIsDeletedFalse();
            List<StoreDetails> allStores = storeDetailsRepository.findAllByIsDeletedFalse();

            Map<UUID, List<StoreDetails>> storeMap = allStores.stream()
                    .collect(Collectors.groupingBy(StoreDetails::getMerchantId));

            Comparator<MerchantDetails> comparator = Comparator.comparing(
                    MerchantDetails::getUpdatedTs,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            if ("ASC".equalsIgnoreCase(request.getSortDirection())) {
                merchants = merchants.stream().sorted(comparator).toList();
            } else {
                merchants = merchants.stream().sorted(comparator.reversed()).toList();
            }

            merchantWithStoresList = merchants.stream()
                    .map(merchant -> MerchantWithStoresDetails.from(
                            merchant,
                            storeMap.getOrDefault(merchant.getId(), Collections.emptyList())))
                    .toList();
        }

        log.info("<-- Inside MerchantService getAllMerchantWithStores(), total merchants: {}",
                merchantWithStoresList.size());
        return getMerchantResponse(messages.get(AppErrorConstants.SUCCESS_CODE),
                request.getApiInContext(), merchantWithStoresList, pageDetails);
    }

    private MerchantResponse getMerchantResponse(String message, ApiInContext apiInContext, Object merchantsList,
            PageDetails pageDetails) {
        MerchantResponse merchantResponse = getMerchantResponse(message, apiInContext, merchantsList);
        merchantResponse.setPageDetails(pageDetails);
        return merchantResponse;
    }

    private MerchantResponse getMerchantResponse(String message, ApiInContext apiInContext, Object merchantsList) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setOutputRefId(apiInContext.getInputRefId());
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setMessage(message);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        MerchantResponse merchantResponse = new MerchantResponse();
        merchantResponse.setOutputData(merchantsList);
        merchantResponse.setApiOutContext(apiOutContext);
        return merchantResponse;
    }

    public BulkJobStatusResponse processBulkMerchantCreation(BulkMerchantRequest request) {
        BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.MERCHANT,
                request.getBulkMerchantInfoList().size());
        CompletableFuture.runAsync(
                () -> bulkMerchantCreation(bulkJobStatus.getJobId(), request),
                new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext()));
        return bulkJobService.prepareBulkJobStatusResponse(bulkJobStatus, request.getApiInContext().getInputRefId(),
                "bulk merchant creation job created.");
    }

    public void bulkMerchantCreation(String jobId, BulkMerchantRequest request) {
        log.info("--> MerchantService bulkMerchantCreation() for jobId: {}", jobId);
        List<MerchantDetails> createdMerchants = new ArrayList<>();
        List<BulkMerchantInfo> failedList = new ArrayList<>();

        try {
            evaluate(request.getApiInContext());
            List<BulkMerchantInfo> bulkMerchantInfoList = validateBulkMerchantInfoList(
                    request.getBulkMerchantInfoList());

            List<BulkMerchantInfo> failedReasonExistedList = bulkMerchantInfoList
                    .stream()
                    .filter(info -> StringUtils.isNotBlank(info.getFailedReason()))
                    .toList();

            Map<Boolean, List<BulkMerchantInfo>> merchantDBValidatedList = bulkMerchantInfoList
                    .stream()
                    .filter(info -> !StringUtils.isNotBlank(info.getFailedReason()))
                    .collect(Collectors.partitioningBy(merchantInfo -> {
                        try {
                            if (merchantDetailsRepository.existsByNameAndIsDeleted(merchantInfo.getName(),
                                    Boolean.FALSE)) {
                                merchantInfo.setFailedReason("Merchant name is already existed in DB");
                                return true;
                            }
                            if (merchantDetailsRepository.existsByMerchantGivenIdAndIsDeleted(
                                    merchantInfo.getMerchantGivenId(), Boolean.FALSE)) {
                                merchantInfo.setFailedReason("Merchant given id is already existed in DB");
                                return true;
                            }
                        } catch (Exception e) {
                            log.error("Error validating merchant existence in DB for {}: {}", merchantInfo.getName(),
                                    e.getMessage());
                            merchantInfo.setFailedReason("DB validation error: " + e.getMessage());
                            return true;
                        }
                        return false;
                    }));

            List<BulkMerchantInfo> uniqueMerchantRecordsToInsert = merchantDBValidatedList.get(false);
            List<BulkMerchantInfo> duplicateMerchantsAndMerchantDBValidationFailedList = merchantDBValidatedList
                    .get(true);
            failedList.addAll(duplicateMerchantsAndMerchantDBValidationFailedList);
            failedList.addAll(failedReasonExistedList);
            if (!failedList.isEmpty()) {
                bulkJobService.markFailed(jobId, failedList.size());
            }
            if (!uniqueMerchantRecordsToInsert.isEmpty()) {
                insertUniqueMerchantRecords(jobId, request, uniqueMerchantRecordsToInsert, failedList,
                        createdMerchants);
            }
        } catch (Exception e) {
            log.error("Unexpected error in bulkMerchantCreation for jobId {}: {}", jobId, e.getMessage(), e);
        } finally {
            log.info("<-- MerchantService bulkMerchantCreation() finished for jobId: {}, success: {}, failed: {}",
                    jobId, createdMerchants.size(), failedList.size());
            BulkCommonResponse bulkCommonResponse = new BulkCommonResponse();
            bulkCommonResponse.setCreated(createdMerchants);
            bulkCommonResponse.setFailed(failedList);
            bulkJobService.markCompleted(jobId, bulkCommonResponse);
        }
    }

    @SuppressWarnings({ "java:S3776", "java:S1141" })
    private void insertUniqueMerchantRecords(String jobId, BulkMerchantRequest request,
            List<BulkMerchantInfo> uniqueMerchantRecordsToInsert, List<BulkMerchantInfo> failedList,
            List<MerchantDetails> createdMerchants) {
        int batchSize = 25;
        for (int start = 0; start < uniqueMerchantRecordsToInsert.size(); start += batchSize) {
            int end = Math.min(start + batchSize, uniqueMerchantRecordsToInsert.size());
            List<BulkMerchantInfo> batchInfos = uniqueMerchantRecordsToInsert.subList(start, end);
            List<MerchantDetails> savedBatch = Collections.emptyList();

            try {
                List<MerchantDetails> preparedMerchants = new ArrayList<>();
                for (BulkMerchantInfo merchantInfo : batchInfos) {
                    try {
                        MerchantDetails merchantDetails = GTMSCommonUtils.copyProperties(MerchantDetails.class,
                                merchantInfo);
                        merchantDetails.setStatus(StatusType.ACTIVE);
                        merchantDetails.setCreatedBy(GTMSCommonUtils.getUserName());
                        merchantDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
                        merchantDetails.setCreatedTs(Timestamp.from(Instant.now()));
                        merchantDetails.setUpdatedTs(Timestamp.from(Instant.now()));
                        merchantDetails.setIsDeleted(false);
                        int maxDevice = Integer.parseInt(merchantInfo.getMaxDeviceCount());
                        int maxRki = Integer.parseInt(merchantInfo.getMaxRkiCount());
                        merchantDetails.setMaxDeviceCount(maxDevice);
                        merchantDetails.setCurrentDeviceCount(maxDevice);
                        merchantDetails.setMaxRkiCount(maxRki);
                        merchantDetails.setCurrentRkiCount(maxRki);
                        boolean isOtp = merchantInfo.getIsOtpRequired() != null && Boolean.parseBoolean(merchantInfo.getIsOtpRequired().trim());
                        merchantDetails.setIsOtpRequired(isOtp);
                        preparedMerchants.add(merchantDetails);
                    } catch (Exception parseEx) {
                        merchantInfo.setFailedReason("Invalid merchant configuration: " + parseEx.getMessage());
                        failedList.add(merchantInfo);
                    }
                }

                if (!preparedMerchants.isEmpty()) {
                    savedBatch = merchantDetailsRepository.saveAll(preparedMerchants);
                    List<MerchantDetails> successfulSavedList = processBatchUserCreation(savedBatch, batchInfos,
                            request.getFrontendBaseUrl(), failedList, jobId);
                    createdMerchants.addAll(successfulSavedList);

                    List<AuditDetails> batchAudits = new ArrayList<>();
                    for (MerchantDetails merchantDetails : successfulSavedList) {
                        String auditMessage = "Merchant Created Successfully";
                        Changeset changeSet = GTMSCommonUtils.getChangeSet(merchantDetails);
                        AuditDetails auditDetails = GTMSCommonUtils
                                .prepareAuditDetails(changeSet, merchantDetails.getId(), EventType.MERCHANT,
                                        EventSubType.CREATE, auditMessage);
                        batchAudits.add(auditDetails);
                    }
                    if (!batchAudits.isEmpty()) {
                        auditDetailsRepository.saveAll(batchAudits);
                    }
                    log.info("Batch of {} merchants processed successfully.", successfulSavedList.size());
                }
            } catch (Exception ex) {
                log.error("Exception occurred during bulk merchant creation batch [{} to {}]: {}", start, end,
                        ex.getMessage(), ex);
                batchInfos.forEach(info -> {
                    if (StringUtils.isBlank(info.getFailedReason())) {
                        info.setFailedReason("Batch error: " + ex.getMessage());
                        failedList.add(info);
                    }
                });
                if (!savedBatch.isEmpty()) {
                    try {
                        merchantDetailsRepository.deleteAll(savedBatch);
                    } catch (Exception delEx) {
                        log.warn("Could not cleanup failed batch: {}", delEx.getMessage(), delEx);
                    }
                }
                bulkJobService.markFailed(jobId, batchInfos.size());
            }
        }
    }

    @SuppressWarnings({ "java:S3776", "java:S1141" })
    private List<MerchantDetails> processBatchUserCreation(List<MerchantDetails> merchantDetailsList,
            List<BulkMerchantInfo> batchInfos, String frontendBaseUrl, List<BulkMerchantInfo> failedList,
            String jobId) {
        UserCreationResult userCreationResult = null;
        try {
            userCreationResult = userCreationService
                    .createUsersInKeycloak(prepareUserDataRequestList(merchantDetailsList), frontendBaseUrl).block();
        } catch (Exception ex) {
            log.error("Keycloak user creation call threw exception: {}", ex.getMessage(), ex);
        }

        if (userCreationResult != null) {
            List<MerchantDetails> successfulMerchants = new ArrayList<>();
            userCreationResult.getSuccessfulUsers().forEach(userDataRequest -> merchantDetailsList.stream()
                    .filter(merchant -> merchant.getId().equals(UUID.fromString(userDataRequest.getMid())))
                    .findFirst()
                    .ifPresent(merchant -> {
                        merchant.setUserId(userDataRequest.getUserId());
                        successfulMerchants.add(merchant);
                    }));
            if (!userCreationResult.getFailedUsers().isEmpty()) {
                Map<String, String> failedReasonsByUsername = userCreationResult.getFailedUsers()
                        .stream()
                        .collect(Collectors.toMap(
                                UserDataRequest::getUsername,
                                UserDataRequest::getFailedReason,
                                (existing, replacement) -> existing));
                batchInfos.forEach(bulkMerchantInfo -> {
                    String failedReason = failedReasonsByUsername.get(bulkMerchantInfo.getName());
                    if (StringUtils.isNotBlank(failedReason)) {
                        bulkMerchantInfo.setFailedReason(failedReason);
                        failedList.add(bulkMerchantInfo);
                    }
                });
                List<MerchantDetails> failedMerchants = merchantDetailsList.stream()
                        .filter(merchantDetails -> merchantDetails.getUserId() == null)
                        .toList();
                try {
                    merchantDetailsRepository.deleteAll(failedMerchants);
                } catch (Exception ex) {
                    log.warn("Cleanup of failed merchants failed: {}", ex.getMessage(), ex);
                }
                bulkJobService.markFailed(jobId, failedMerchants.size());
            }
            if (!successfulMerchants.isEmpty()) {
                List<MerchantDetails> savedMerchants = merchantDetailsRepository.saveAll(successfulMerchants);
                bulkJobService.markSuccess(jobId, savedMerchants.size());
                return savedMerchants;
            }
        } else {
            batchInfos.forEach(info -> {
                info.setFailedReason("Keycloak user creation returned null or failed");
                failedList.add(info);
            });
            try {
                merchantDetailsRepository.deleteAll(merchantDetailsList);
            } catch (Exception ex) {
                log.warn("Cleanup of merchantDetailsList failed: {}", ex.getMessage(), ex);
            }
            bulkJobService.markFailed(jobId, merchantDetailsList.size());
        }
        return Collections.emptyList();
    }

    private List<BulkMerchantInfo> validateBulkMerchantInfoList(List<BulkMerchantInfo> bulkMerchantInfoList) {

        Set<String> seen = new HashSet<>();
        List<BulkMerchantInfo> filterBulkMerchantInfoList = bulkMerchantInfoList
                .stream()
                .map(info -> {
                    info.setFailedReason("");
                    if (!seen.add(info.getRowNo())) {
                        info.setFailedReason(info.getFailedReason() + "Duplicate row number in the given list ");
                    }
                    info.setName(info.getName().replace(" ", "_"));
                    if (!seen.add(info.getName())) {
                        info.setFailedReason(info.getFailedReason() + "Duplicate name in the given list ");
                    }
                    if (!seen.add(info.getMerchantGivenId())) {
                        info.setFailedReason(info.getFailedReason() + "Duplicate merchant given id in the given list ");
                    }
                    return info;
                })
                .toList();

        GTMSCommonUtils.applyConstraintValidations(filterBulkMerchantInfoList, BulkMerchantInfo::setFailedReason);
        return bulkMerchantInfoList;

    }

    public MerchantResponse updateMerchantStatusActiveOrInActive(UpdateMerchantStatusRequest request) {
        UUID merchantId = request.getGtmsCommonRequest().getId();
        log.info("Started updating merchant details status for requested merchant id : {}", merchantId);
        evaluate(request.getApiInContext());
        StatusType statusTypeToBeUpdate;
        if (request.getStatus() != null) {
            statusTypeToBeUpdate = request.getStatus();
        } else {
            statusTypeToBeUpdate = Boolean.parseBoolean(request.getIsActive()) ? StatusType.ACTIVE
                    : StatusType.INACTIVE;
        }

        MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

        if (merchantDetails.getUserId() != null && !merchantDetails.getUserId().isBlank()) {
            boolean isUserEnabled = StatusType.ACTIVE.equals(statusTypeToBeUpdate);
            userCreationService.updateUserEnableStatusInKeycloak(merchantDetails.getUserId(), isUserEnabled);
        }

        SecurityContext context = SecurityContextHolder.getContext();
        executorService.submit(
                new DelegatingSecurityContextRunnable(() -> {
                    try {
                        updateDeviceStatus(merchantId, statusTypeToBeUpdate, merchantDetails,
                                request.getApiInContext());
                        updateStoreStatus(merchantId, statusTypeToBeUpdate);
                    } catch (Exception exception) {
                        log.error("Exception due to {}", exception.getMessage(), exception);
                    }
                }, context));

        MerchantDetails cloneMerchantDetails = GTMSCommonUtils.copyProperties(MerchantDetails.class, merchantDetails);
        merchantDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        merchantDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        merchantDetails.setStatus(statusTypeToBeUpdate);
        MerchantDetails updatedMerchantDetails = merchantDetailsRepository.save(merchantDetails);
        Changeset changeset = GTMSCommonUtils.getChangeSet(cloneMerchantDetails, updatedMerchantDetails);
        String auditMessage = "Merchant details updated as " + statusTypeToBeUpdate.name() + " successfully";
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeset, merchantDetails.getId(),
                EventType.MERCHANT, EventSubType.UPDATE, auditMessage);
        auditDetailsRepository.save(auditDetails);
        String message = "Merchant, associated stores and devices are now " + statusTypeToBeUpdate.name().toLowerCase();
        log.info(message);
        return getMerchantResponse(message, request.getApiInContext(), null);
    }

    public void updateDeviceStatus(UUID merchantId, StatusType statusTypeToBeUpdate, MerchantDetails merchantDetails,
            ApiInContext apiInContext) {
        List<DeviceDetails> deviceDetailsList = deviceDetailsRepository.findAllByMerchantId(merchantId)
                .orElse(Collections.emptyList())
                .stream()
                .filter(details -> !details.getIsDeleted())
                .toList();
        StatusType statusType = StatusType.ACTIVE.equals(statusTypeToBeUpdate) ? StatusType.ACTIVE : StatusType.BLOCK;
        List<AuditDetails> auditDetailsList = deviceDetailsList
                .stream()
                .map(deviceDetails -> {
                    deviceMngService.updateInTxnService(deviceDetails, statusType, merchantDetails.getMerchantGivenId(),
                            apiInContext);
                    DeviceDetails cloneDeviceDetails = GTMSCommonUtils.copyProperties(DeviceDetails.class,
                            deviceDetails);
                    deviceDetails.setStatus(statusType);
                    String auditMessage = "Device details updated successfully with " + statusType + " status.";
                    deviceDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
                    deviceDetails.setUpdatedTs(Timestamp.from(Instant.now()));
                    Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneDeviceDetails, deviceDetails);
                    return GTMSCommonUtils.prepareAuditDetails(changeSet, deviceDetails.getId(), EventType.DEVICE,
                            EventSubType.UPDATE, auditMessage);
                }).toList();
        deviceDetailsRepository.saveAll(deviceDetailsList);
        auditDetailsRepository.saveAll(auditDetailsList);
        log.info("updated device details status type successfully");
    }

    public void updateStoreStatus(UUID merchantId, StatusType statusTypeToBeUpdate) {
        List<StoreDetails> storeDetailsList = storeDetailsRepository.findByMerchantId(merchantId)
                .orElse(Collections.emptyList())
                .stream()
                .filter(storeDetails -> !storeDetails.getIsDeleted())
                .toList();
        List<AuditDetails> auditDetailsList = storeDetailsList
                .stream()
                .map(storeDetails -> {
                    StoreDetails cloneStoreDetails = GTMSCommonUtils.copyProperties(StoreDetails.class, storeDetails);
                    storeDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
                    storeDetails.setUpdatedTs(Timestamp.from(Instant.now()));
                    storeDetails.setStatus(statusTypeToBeUpdate);
                    Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneStoreDetails, storeDetails);
                    String auditMessage = "Store details updated as " + statusTypeToBeUpdate.name() + " successfully";
                    return GTMSCommonUtils.prepareAuditDetails(changeSet, storeDetails.getId(), EventType.STORE,
                            EventSubType.UPDATE, auditMessage);
                })
                .toList();
        storeDetailsRepository.saveAll(storeDetailsList);
        auditDetailsRepository.saveAll(auditDetailsList);
        log.info("updated store details status type successfully");
    }

    public MerchantResponse pushUpdateToAllMerchants(PushUpdateToAllMerchantsRequest request) {
        log.info("--> Inside MerchantService pushUpdateToAllMerchants()");
        validateDates("", request.getValidFromDate(), request.getValidUpToDate(), request.getApiInContext(), messages);
        log.info("Fetch all merchants and their mail ids");
        List<MerchantDetails> merchantDetailsList = merchantDetailsRepository.findAllByIsDeletedFalse();
        for (MerchantDetails merchantDetails : merchantDetailsList) {
            executorService.submit(() -> emailService.sendEmail(
                    merchantDetails.getEmail(),
                    request.getSubject(),
                    emailService.constructPushUpdateEmailBody(merchantDetails.getName(), request)));
        }
        log.info("<-- Inside MerchantService pushUpdateToAllMerchants() ");
        return getMerchantResponse(messages.get(AppErrorConstants.SUCCESS_CODE), request.getApiInContext(), null);
    }

}
