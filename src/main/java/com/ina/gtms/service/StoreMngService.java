package com.ina.gtms.service;

import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.entity.StoreDetails;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.StatusType;
import com.ina.gtms.exception.CommonFileUploadException;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.store.*;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.StoreDetailsRepository;
import com.ina.gtms.repository.MaxDeviceCountRequestRepository;
import com.ina.gtms.utils.GTMSCommonUtils;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.Collections;

import static com.ina.gtms.enums.MaxDeviceCountRequestStatus.PENDING;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.STORE_HAS_PENDING_REQUEST;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.DUPLICATE_STORE_NAME;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_STORE_ID;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_MERCHANT_ID;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.STORE_DEVICE_CAN_NOT_DELETED;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.MERCHANT_ASSOCIATED_STORES_NOT_FOUND;
import static com.ina.gtms.utils.GTMSCommonUtils.checkAndValidateIfUserIsMerchant;
import static com.ina.gtms.utils.GTMSCommonUtils.fetchMerchantDetailsIfUserIsMerchant;

@Service
@Slf4j
public class StoreMngService extends CommonValidator<StoreRequest> {

    private final StoreDetailsRepository storeDetailsRepository;

    private final DeviceDetailsRepository deviceDetailsRepository;

    private final AuditDetailsRepository auditDetailsRepository;

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final MaxDeviceCountRequestRepository maxDeviceCountRequestRepository;

    @Autowired
    protected StoreMngService(InaPayMessages messages, StoreDetailsRepository storeDetailsRepository, DeviceDetailsRepository deviceDetailsRepository, AuditDetailsRepository auditDetailsRepository, MerchantDetailsRepository merchantDetailsRepository, MaxDeviceCountRequestRepository maxDeviceCountRequestRepository) {
        super(messages);
        this.storeDetailsRepository = storeDetailsRepository;
        this.deviceDetailsRepository = deviceDetailsRepository;
        this.auditDetailsRepository = auditDetailsRepository;
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.maxDeviceCountRequestRepository = maxDeviceCountRequestRepository;
    }

    /**
     * This evaluate() is intentionally left blank because:
     * - This is override form the ina-pay-common
     */
    @Override
    public void evaluate(StoreRequest storeRequest) throws CommonValidationException {
        // Intentionally left blank
    }
    @Transactional
    public StoreResponse createStore(CreateStoreRequest request) {
        log.info("--> Inside StoreMngService createStore()");
        evaluate(request.getApiInContext());
        StoreInfo storeInfo = request.getStoreInfo();
        UUID merchantId = UUID.fromString(storeInfo.getMerchantId());
        checkAndValidateIfUserIsMerchant(merchantId, request.getApiInContext(), merchantDetailsRepository, messages);
        MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(merchantId,Boolean.FALSE)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

        Boolean isExists = storeDetailsRepository.existsByMerchantIdAndNameAndIsDeleted(merchantId, storeInfo.getName(), false);
        if (Boolean.TRUE.equals(isExists)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    DUPLICATE_STORE_NAME, messages.get(DUPLICATE_STORE_NAME), new Throwable());
        }

        StoreDetails storeDetails = GTMSCommonUtils.copyProperties(StoreDetails.class, storeInfo);
        storeDetails.setMerchantId(UUID.fromString(storeInfo.getMerchantId()));
        storeDetails.setHeartBeatTimeInterval(Integer.parseInt(storeInfo.getHeartBeatTimeInterval()));
        storeDetails.setCreatedBy(GTMSCommonUtils.getUserName());
        storeDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        storeDetails.setCreatedTs(Timestamp.from(Instant.now()));
        storeDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        storeDetails.setStatus(StatusType.ACTIVE);
        storeDetails.setIsDeleted(false);
        int totalNumOfDeviceCountAllowed = getTotalNumOfDeviceCountAllowed(request, merchantDetails, storeInfo);
        Integer reqStoreMaxDeviceCount = Integer.valueOf(storeInfo.getMaxDeviceCount());
        storeDetails.setMaxDeviceCount(reqStoreMaxDeviceCount);
        storeDetails.setCurrentDeviceCount(reqStoreMaxDeviceCount);
        StoreDetails persistedStore = storeDetailsRepository.save(storeDetails);
        String message = "Store Created Successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(persistedStore);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, persistedStore.getId(), request.getEventType(), request.getEventSubType(), message);
        auditDetailsRepository.save(auditDetails);
        log.info("<-- Store Created Successfully");
        log.info("<-- Updating Merchant current max device count");
        MerchantDetails cloneMerchant = GTMSCommonUtils.copyProperties(MerchantDetails.class, merchantDetails);
        merchantDetails.setCurrentDeviceCount(totalNumOfDeviceCountAllowed-reqStoreMaxDeviceCount);
        merchantDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        merchantDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        MerchantDetails updateMerchantDetails = merchantDetailsRepository.save(merchantDetails);
        Changeset merchantChangeSet = GTMSCommonUtils.getChangeSet(cloneMerchant, updateMerchantDetails);
        AuditDetails merchantAuditDetails = GTMSCommonUtils
                .prepareAuditDetails(merchantChangeSet, cloneMerchant.getId(),EventType.MERCHANT, EventSubType.UPDATE, "Updated Current device count" );
        auditDetailsRepository.save(merchantAuditDetails);
        return prepareStoreResponse(persistedStore, request.getApiInContext().getInputRefId(), message);
    }

    private int getTotalNumOfDeviceCountAllowed(CreateStoreRequest request, MerchantDetails merchantDetails, StoreInfo storeInfo) {
        int totalNumOfDeviceCountAllowed = merchantDetails.getCurrentDeviceCount();
        if(totalNumOfDeviceCountAllowed < Integer.parseInt(storeInfo.getMaxDeviceCount())) {
            throw new CommonFileUploadException(
                    "The maximum device limit count for the given store is " + totalNumOfDeviceCountAllowed + " under given merchant.",
                    HttpStatus.BAD_REQUEST.value(),
                    request.getApiInContext().getInputRefId()
            );
        }
        return totalNumOfDeviceCountAllowed;
    }

    private StoreResponse prepareStoreResponse(Object persistedStore, String inputRefId, String message) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        StoreResponse storeResponse = new StoreResponse();
        storeResponse.setApiOutContext(apiOutContext);
        storeResponse.setOutputData(persistedStore);
        return storeResponse;
    }

    public StoreResponse getStoreDetailsById(GetStoreRequest request) {
        log.info("--> Inside StoreMngService getStoreDetailsById()");
        evaluate(request.getApiInContext());
        UUID storeId = request.getGtmsCommonRequest().getId();
        StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(storeId, false)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_STORE_ID, messages.get(INVALID_STORE_ID), new Throwable()));

        checkAndValidateIfUserIsMerchant(storeDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        log.info("<-- StoreMngService getStoreDetailsById()");
        return prepareStoreResponse(storeDetails, request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    public StoreResponse updateStore(StoreRequest request) {
        log.info("--> Inside StoreMngService updateStore()");
        evaluate(request);

        UUID storeId = request.getGtmsCommonRequest().getId();
        StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(storeId, false)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_STORE_ID, messages.get(INVALID_STORE_ID), new Throwable()));
        checkAndValidateIfUserIsMerchant(storeDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        StoreDetails cloneStoreDetails = GTMSCommonUtils.copyProperties(StoreDetails.class, storeDetails);

        storeDetails.setContactName(request.getContactName());
        storeDetails.setContactEmail(request.getContactEmail());
        storeDetails.setContactPhone(request.getContactPhone());
        storeDetails.setArea(request.getArea());
        storeDetails.setPinCode(request.getPinCode());
        storeDetails.setState(request.getState());
        storeDetails.setLocality(request.getLocality());
        storeDetails.setHeartBeatTimeInterval(Integer.parseInt(request.getHeartBeatTimeInterval()));
        storeDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        storeDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        StoreDetails details = storeDetailsRepository.save(storeDetails);
        String message = "Store Updated Successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneStoreDetails, storeDetails);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, storeDetails.getId(), request.getEventType(), request.getEventSubType(), message);
        auditDetailsRepository.save(auditDetails);
        log.info("<-- StoreMngService updateStore()");
        return prepareStoreResponse(details, request.getApiInContext().getInputRefId(), message);
    }

    public StoreResponse deleteStore(CommonDeleteRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside StoreMngService deleteStore()");
        UUID storeId = request.getGtmsCommonRequest().getId();
        StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(storeId, false)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_STORE_ID, messages.get(INVALID_STORE_ID), new Throwable()));

        checkAndValidateIfUserIsMerchant(storeDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        boolean hasPendingRequest = maxDeviceCountRequestRepository
                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(storeId, PENDING)
                .isPresent();
        if (hasPendingRequest) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(), STORE_HAS_PENDING_REQUEST,
                    messages.get(STORE_HAS_PENDING_REQUEST), new Throwable()
            );
        }

        StoreDetails cloneStoreDetails = GTMSCommonUtils.copyProperties(StoreDetails.class, storeDetails);
        List<DeviceDetails> deviceDetailsList = deviceDetailsRepository.findAllByStoreId(storeId)
                .orElse(Collections.emptyList())
                .stream()
                .filter(details -> !details.getIsDeleted())
                .toList();

        if(!deviceDetailsList.isEmpty())
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    STORE_DEVICE_CAN_NOT_DELETED, messages.get(STORE_DEVICE_CAN_NOT_DELETED), new Throwable());

        storeDetails.setIsDeleted(Boolean.TRUE);
        storeDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        storeDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        storeDetailsRepository.save(storeDetails);
        String message = "Store Deleted Successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneStoreDetails, storeDetails);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, storeDetails.getId(), request.getEventType(), request.getEventSubType(), message);
        auditDetailsRepository.save(auditDetails);
        log.info("<-- StoreMngService deleteStore()");

        MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(storeDetails.getMerchantId(), false).orElse(null);
        if(merchantDetails != null){
            MerchantDetails cloneMerchant = GTMSCommonUtils.copyProperties(MerchantDetails.class, merchantDetails);
            merchantDetails.setCurrentDeviceCount(merchantDetails.getCurrentDeviceCount() + storeDetails.getMaxDeviceCount());
            MerchantDetails updateMerchantDetails = merchantDetailsRepository.save(merchantDetails);
            Changeset merchantChangeSet = GTMSCommonUtils.getChangeSet(cloneMerchant, updateMerchantDetails);
            AuditDetails merchantAuditDetails = GTMSCommonUtils
                    .prepareAuditDetails(merchantChangeSet, cloneMerchant.getId(),EventType.MERCHANT, EventSubType.UPDATE, "Updated Current device count" );
            auditDetailsRepository.save(merchantAuditDetails);
        }

        return prepareStoreResponse(null, request.getApiInContext().getInputRefId(), message);
    }

    public StoreResponse getAllStores(GetAllStoreRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside StoreMngService getAllStores()");
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);

        List<StoreDetails> storeDetailsList = storeDetailsRepository.findAllByIsDeletedFalse()
                .stream()
                .filter(storeDetails -> fetchedMerchantDetails == null || storeDetails.getMerchantId().equals(fetchedMerchantDetails.getId()))
                .sorted(Comparator.comparing(StoreDetails::getUpdatedTs))
                .toList()
                .reversed();
        log.info("<-- StoreMngService getAllStores()");
        return prepareStoreResponse(storeDetailsList, request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    public StoreResponse getAllMerchantAssociatedStores(GetMerchantAssociatedStoreRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside StoreMngService merchantAssociatedStores()");
        UUID merchantId = request.getGtmsCommonRequest().getId();

        checkAndValidateIfUserIsMerchant(merchantId, request.getApiInContext(), merchantDetailsRepository, messages);
        merchantDetailsRepository.findByIdAndIsDeleted(merchantId, Boolean.FALSE)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

        List<StoreDetails> storeDetailsList = storeDetailsRepository.findByMerchantId(request.getGtmsCommonRequest().getId())
                .orElse(Collections.emptyList())
                .stream()
                .filter(storeDetails -> storeDetails.getIsDeleted().equals(Boolean.FALSE))
                .toList();

        if ((storeDetailsList.isEmpty())){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    MERCHANT_ASSOCIATED_STORES_NOT_FOUND, messages.get(MERCHANT_ASSOCIATED_STORES_NOT_FOUND), new Throwable());
        }

        List<StoreDetails> sortedStoreDetails = storeDetailsList
                .stream()
                .filter(storeDetails -> !storeDetails.getIsDeleted())
                .sorted(Comparator.comparing(StoreDetails::getUpdatedTs))
                .toList()
                .reversed();

        log.info("<-- StoreMngService merchantAssociatedStores()");
        return prepareStoreResponse(sortedStoreDetails, request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE));
    }

}
