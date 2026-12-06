package com.ina.gtms.service;

import com.ina.common.enums.NextCommandDetails;
import com.ina.common.model.ApiInContext;
import com.ina.common.model.CommonResponse;
import com.ina.common.model.Request;
import com.ina.common.model.GTMSCommonRequest;
import com.ina.gtms.entity.*;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.keyauth.model.UserDataRequest;
import com.ina.gtms.keyauth.service.UserCreationService;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.CommonDeviceListRequest;
import com.ina.gtms.model.acquirertnx.ActualTxnAcquirerRequest;
import com.ina.gtms.model.acquirertnx.ActualTxnObjectResponse;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.bulkupdates.BulkCommonResponse;
import com.ina.gtms.model.bulkupdates.bulkdevice.BulkDeviceBlockRequest;
import com.ina.gtms.model.bulkupdates.bulkdevice.BulkDeviceInfo;
import com.ina.gtms.model.bulkupdates.bulkdevice.BulkDeviceRequest;
import com.ina.gtms.model.device.*;
import com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo;
import com.ina.gtms.repository.*;
import com.ina.gtms.utils.CommonOverview;
import com.ina.gtms.utils.GTMSCommonUtils;
import com.ina.gtms.enums.StatusType;

import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;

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
import java.util.concurrent.Executor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import static com.ina.gtms.constants.ApiConstants.MERCHANT;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static com.ina.gtms.utils.GTMSCommonUtils.*;
import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

@Slf4j
@Service
public class DeviceMngService extends CommonValidator<DeviceRequest> {

    private final UserCreationService userCreationService;

    private final DeviceDetailsRepository deviceDetailsRepository;

    private final AcquirerTnxDetailsRepository acquirerTnxDetailsRepository;

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final ModelDetailsRepository modelDetailsRepository;

    private final StoreDetailsRepository storeDetailsRepository;

    private final AuditDetailsRepository auditDetailsRepository;

    private final DeviceMngServiceHelper deviceMngServiceHelper;

    private final ScheduledParameterDetailsRepository scheduledParameterDetailsRepository;

    private final ScheduleConfigFilesRepository scheduleConfigFilesRepository;

    private final SchedulePackageFilesRepository schedulePackageFilesRepository;

    private final ScheduledRkiKeysRepository scheduledRkiKeysRepository;

    private final HeartBeatDetailsRepository heartBeatDetailsRepository;

    private final BulkJobService bulkJobService;

    @Qualifier("bulkExecutor")
    private final Executor bulkExecutor;

    @Value("${tnx.device.create}")
    private String tnxDeviceCreateBaseUrl;

    @Value("${tnx.acquirer.create}")
    private String tnxAcquirerCreateBaseUrl;

    @Autowired
    protected DeviceMngService(InaPayMessages messages, UserCreationService userCreationService, DeviceDetailsRepository repository, AcquirerTnxDetailsRepository acquirerDetailsRepository, MerchantDetailsRepository merchantDetailsRepository, ModelDetailsRepository modelDetailsRepository, StoreDetailsRepository storeDetailsRepository, AuditDetailsRepository auditDetailsRepository, DeviceMngServiceHelper deviceMngServiceHelper, ScheduledParameterDetailsRepository scheduledParameterDetailsRepository, ScheduleConfigFilesRepository scheduleConfigFilesRepository, SchedulePackageFilesRepository schedulePackageFilesRepository, ScheduledRkiKeysRepository scheduledRkiKeysRepository, HeartBeatDetailsRepository heartBeatDetailsRepository, BulkJobService bulkJobService, Executor bulkExecutor) {
        super(messages);
        this.userCreationService = userCreationService;
        this.deviceDetailsRepository = repository;
        this.acquirerTnxDetailsRepository = acquirerDetailsRepository;
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.modelDetailsRepository = modelDetailsRepository;
        this.storeDetailsRepository = storeDetailsRepository;
        this.auditDetailsRepository = auditDetailsRepository;
        this.deviceMngServiceHelper = deviceMngServiceHelper;
        this.scheduledParameterDetailsRepository = scheduledParameterDetailsRepository;
        this.scheduleConfigFilesRepository = scheduleConfigFilesRepository;
        this.schedulePackageFilesRepository = schedulePackageFilesRepository;
        this.scheduledRkiKeysRepository = scheduledRkiKeysRepository;
        this.heartBeatDetailsRepository = heartBeatDetailsRepository;
        this.bulkJobService = bulkJobService;
        this.bulkExecutor = bulkExecutor;
    }

    /**
     * This evaluate() is intentionally left blank because:
     * - This is override form the ina-pay-common
     */
    @Override
    public void evaluate(DeviceRequest request) throws CommonValidationException {
        // Intentionally left blank
    }

    public DeviceResponse addDevice(DeviceRequest request) {

        log.info("Started adding device into TMS.....!");
        DeviceInfo deviceInfo = request.getDeviceInfo();

        String inputRefId = request.getApiInContext().getInputRefId();

        checkAndValidateIfUserIsMerchant(
                UUID.fromString(request.getDeviceInfo().getMerchantId()), request.getApiInContext(), merchantDetailsRepository, messages
        );

        if(deviceInfo.getSerialNumber().equals(deviceInfo.getTerminalId())){
            throw new CommonValidationException(inputRefId, SERIAL_NUMBER_AND_TERMINAL_ID_SHOULD_NOT_SAME,
                    messages.get(SERIAL_NUMBER_AND_TERMINAL_ID_SHOULD_NOT_SAME), new Throwable());
        }

        evaluate(request.getApiInContext());

        boolean isRecordExists = deviceDetailsRepository
                .existsBySerialNumberAndIsDeleted(deviceInfo.getSerialNumber(), false);

        if (isRecordExists) {
            throw new CommonValidationException(inputRefId, DUPLICATE_DEVICE,
                    messages.get(DUPLICATE_DEVICE), new Throwable());
        }

        boolean isTerminalIdExists = deviceDetailsRepository
                .existsByTerminalIdAndIsDeleted(deviceInfo.getTerminalId(), false);

        if (isTerminalIdExists) {
            throw new CommonValidationException(inputRefId, INVALID_TERMINAL_ID,
                    messages.get(INVALID_TERMINAL_ID), new Throwable());
        }
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);
        if(fetchedMerchantDetails != null && !fetchedMerchantDetails.getId().equals(UUID.fromString(deviceInfo.getMerchantId()))){
            throw new CommonValidationException(inputRefId, ACCESS_DENIED,
                    messages.get(ACCESS_DENIED), new Throwable());
        }

        MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(UUID.fromString(deviceInfo.getMerchantId()), false)
                .orElseThrow(() -> new CommonValidationException(inputRefId, INVALID_MERCHANT_ID,
                        messages.get(INVALID_MERCHANT_ID), new Throwable()));
        if(!merchantDetails.getName().equalsIgnoreCase(deviceInfo.getMerchantName())){
            throw new CommonValidationException(inputRefId, INVALID_MERCHANT_NAME,
                    messages.get(INVALID_MERCHANT_NAME), new Throwable());
        }

        StoreDetails storeDetails = validateDeviceInfo(deviceInfo, inputRefId);
        int totalNumOfDeviceCountAllowed = storeDetails.getCurrentDeviceCount();
        if(totalNumOfDeviceCountAllowed <= 0) {
            throw new CommonValidationException(inputRefId, MAX_DEVICE_COUNT_LIMIT_REACHED,
                    messages.get(MAX_DEVICE_COUNT_LIMIT_REACHED), new Throwable());
        }

        DeviceDetails device = getDeviceDetails(deviceInfo);
        DeviceTxnRequest actualTxnDevice = deviceMngServiceHelper.prepareTxnDevice(deviceInfo.getSerialNumber(), deviceInfo.getTerminalId(), request.getApiInContext());
        actualTxnDevice.setMId(merchantDetails.getMerchantGivenId());
        actualTxnDevice.setStatus("A");

        ActualTxnObjectResponse dts = deviceMngServiceHelper.callApiToSendDeviceTxnRequest(actualTxnDevice, tnxDeviceCreateBaseUrl, "deviceCreate");

        if(null != dts && !dts.getApiOutContext().getCode().equalsIgnoreCase(AppErrorConstants.SUCCESS_CODE)) {
            throw new CommonValidationException(inputRefId, INA_TXN_SERVICE_IS_NOT_REACHABLE,
                    messages.get(INA_TXN_SERVICE_IS_NOT_REACHABLE), new Throwable());
        }
        DeviceDetails details = deviceDetailsRepository.save(device);
        log.info("Device info saved into system : {}", details);
        String auditMessage = "Device is added Successfully ";
        log.info(auditMessage);
        Changeset changeSet = GTMSCommonUtils.getChangeSet(details);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, details.getId(), request.getEventType(), request.getEventSubType(), auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("Add device info audited successfully...!");
        StoreDetails cloneStoreDetails = GTMSCommonUtils.copyProperties(StoreDetails.class, storeDetails);
        storeDetails.setCurrentDeviceCount(storeDetails.getCurrentDeviceCount() - 1);
        storeDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        storeDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        StoreDetails updateStoreDetails = storeDetailsRepository.save(storeDetails);
        Changeset storeChangeSet = GTMSCommonUtils.getChangeSet(cloneStoreDetails, updateStoreDetails);
        AuditDetails storeAuditDetails = GTMSCommonUtils.prepareAuditDetails(storeChangeSet, storeDetails.getId(), EventType.STORE, EventSubType.UPDATE, "Updated Current device count. ");
        auditDetailsRepository.save(storeAuditDetails);

        return prepareDeviceResponse(request.getApiInContext(), auditMessage, details);
    }

    private static DeviceResponse prepareDeviceResponse(ApiInContext apiInContext, String message, Object details) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(apiInContext.getInputRefId());
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());
        DeviceResponse deviceResponse = new DeviceResponse();
        deviceResponse.setApiOutContext(apiOutContext);
        deviceResponse.setOutputData(details);
        return deviceResponse;
    }

    private static DeviceDetails getDeviceDetails(DeviceInfo deviceInfo) {
        DeviceDetails device = GTMSCommonUtils.copyProperties(DeviceDetails.class, deviceInfo);
        device.setMerchantId(UUID.fromString(deviceInfo.getMerchantId()));
        device.setModelId(UUID.fromString(deviceInfo.getModelId()));
        device.setModelLogoUrl(deviceInfo.getModelLogoUrl());
        device.setStoreId(UUID.fromString(deviceInfo.getStoreId()));
        device.setStatus(StatusType.ACTIVE);
        device.setAcquirerIds(deviceInfo.getAcquirerIds().stream().map(UUID::fromString).toList());
        device.setCreatedBy(GTMSCommonUtils.getUserName());
        device.setUpdatedBy(GTMSCommonUtils.getUserName());
        device.setIsDeleted(false);
        device.setCreatedTs(Timestamp.from(Instant.now()));
        device.setUpdatedTs(Timestamp.from(Instant.now()));
        return device;
    }

    public CommonResponse swapDevice(DeviceSwapRequest request) {

        UUID deviceId = request.getGtmsCommonRequest().getId();
        log.info("Initiated performing swap device for device id : {}", deviceId);

        evaluate(request.getApiInContext());
        String inputRefId = request.getApiInContext().getInputRefId();

        if(request.getSerialNumber().equals(request.getTerminalId())){
            throw new CommonValidationException(inputRefId, SERIAL_NUMBER_AND_TERMINAL_ID_SHOULD_NOT_SAME,
                    messages.get(SERIAL_NUMBER_AND_TERMINAL_ID_SHOULD_NOT_SAME), new Throwable());
        }

        DeviceDetails deviceDetails = deviceDetailsRepository.findByIdAndIsDeleted(deviceId, false)
                .orElseThrow(
                        () -> new CommonValidationException(inputRefId,
                                INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable()));
        checkAndValidateIfUserIsMerchant(deviceDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);

        if (deviceDetails.getStatus().equals(StatusType.BLOCK)) {
            throw new CommonValidationException(inputRefId,
                    DEVICE_BLOCKED, messages.get(DEVICE_BLOCKED), new Throwable());
        }

        if(request.getSerialNumber().equals(deviceDetails.getSerialNumber()) && request.getTerminalId().equals(deviceDetails.getTerminalId())){
            throw new CommonValidationException(inputRefId,
                    NO_CHANGE_IN_SERIAL_NUMBER_OR_TERMINAL_ID, messages.get(NO_CHANGE_IN_SERIAL_NUMBER_OR_TERMINAL_ID), new Throwable());
        }

        DeviceDetails cloneDeviceDetails = GTMSCommonUtils.copyProperties(DeviceDetails.class, deviceDetails);
        DeviceDetails deviceDetailsUpdate = swapDeviceInfo(request, deviceDetails);

        MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(deviceDetails.getMerchantId(), false)
                .orElseThrow(() -> new CommonValidationException(inputRefId,
                        INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));
        ScheduledDeviceResponse response = validateDeviceIsEligible(deviceDetails, request.getApiInContext(), "swap");
        if(response != null){
            return response;
        }
        DeviceTxnRequest actualTxnDevice = deviceMngServiceHelper.prepareTxnDevice(request);
        actualTxnDevice.setMId(merchantDetails.getMerchantGivenId());
        actualTxnDevice.setStatus("A");

        ActualTxnObjectResponse dts = deviceMngServiceHelper
                .callApiToSendDeviceTxnRequest(actualTxnDevice, tnxDeviceCreateBaseUrl, "deviceCreate");

        if(null != dts && !dts.getApiOutContext().getCode().equalsIgnoreCase(AppErrorConstants.SUCCESS_CODE)) {
            throw new CommonValidationException(inputRefId,
                    INA_TXN_SERVICE_IS_NOT_REACHABLE, messages.get(INA_TXN_SERVICE_IS_NOT_REACHABLE), new Throwable());
        }

        DeviceDetails details = deviceDetailsRepository.save(deviceDetailsUpdate);
        log.info("Swapped device info :{}", details);
        String message = "Device (" + details.getId() + ") swapped successfully";
        String auditMessage = "Device swapped successfully";
        log.info(auditMessage);
        Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneDeviceDetails, details);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, details.getId(),request.getEventType(), request.getEventSubType(), auditMessage);
        auditDetailsRepository.save(auditDetails);

        log.info("swapped device info audited successfully....!");
        return prepareDeviceResponse(request.getApiInContext(), message, details);
    }

    private DeviceDetails swapDeviceInfo(DeviceSwapRequest request, DeviceDetails dbDeviceDetails) {

        deviceDetailsRepository.findAllByIsDeletedFalse()
                .stream()
                .filter(device -> !dbDeviceDetails.getId().equals(device.getId()))
                .forEach(device -> {
                    if(request.getSerialNumber().equals(device.getSerialNumber())){
                        throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_SERIAL_NUMBER, messages.get(INVALID_SERIAL_NUMBER), new Throwable());
                    }
                    if(request.getTerminalId().equals(device.getTerminalId())){
                        throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_TERMINAL_ID, messages.get(INVALID_TERMINAL_ID), new Throwable());
                    }
                });
        dbDeviceDetails.setSerialNumber(request.getSerialNumber());
        dbDeviceDetails.setTerminalId(request.getTerminalId());
        dbDeviceDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        dbDeviceDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        return dbDeviceDetails;
    }

    public DeviceResponse getDevice(GetDeviceRequest request) {

        evaluate(request.getApiInContext());
        UUID deviceId = request.getGtmsCommonRequest().getId();
        log.info("Fetched device data for device id : {}", deviceId);

        DeviceDetails deviceDetails = deviceDetailsRepository.findByIdAndIsDeleted(deviceId, false)
                .orElseThrow(() ->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable())
                );
        setDeviceIsOnline(deviceDetails);
        checkAndValidateIfUserIsMerchant(deviceDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        log.info("Device details fetched successfully : {}", deviceDetails);

        return prepareDeviceResponse(request.getApiInContext(), messages.get(AppErrorConstants.SUCCESS_CODE), deviceDetails);
    }

    public DeviceDetails setDeviceIsOnline(DeviceDetails deviceDetails){
        Pageable pageable = PageRequest.of(0, 1);
        storeDetailsRepository.findByIdAndIsDeleted(deviceDetails.getStoreId(), false)
                .ifPresent(storeDetails -> {
                    Page<HeartBeatDetails> latestPageHB = heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(deviceDetails.getSerialNumber(), pageable);
                    List<HeartBeatDetails> latestPageHBContent = latestPageHB.getContent();
                    HeartBeatDetails latestHB = latestPageHBContent
                            .stream().findFirst()
                            .orElse(null);

                    if(null != latestHB) {
                        Boolean inRange = GTMSCommonUtils.isTimestampWithinRange(latestHB.getCreatedTs(), storeDetails.getHeartBeatTimeInterval());
                        deviceDetails.setIsDeviceOnline(inRange);
                    }
                    else deviceDetails.setIsDeviceOnline(false);
                });
        return deviceDetails;
    }

    public CommonResponse deleteDevice(CommonDeleteRequest request) {

        evaluate(request.getApiInContext());
        UUID deviceId = request.getGtmsCommonRequest().getId();
        log.info("Delete the device data for the requested device id : {}", deviceId);
        String inputRefId = request.getApiInContext().getInputRefId();
        DeviceDetails deviceDetails = deviceDetailsRepository.findByIdAndIsDeleted(deviceId, false)
                .orElseThrow(() ->
                        new CommonValidationException(inputRefId,
                                INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable())
                );
        if(deviceDetails.getStatus().equals(StatusType.BLOCK)){
            throw new CommonValidationException(inputRefId, DEVICE_BLOCKED,
                    messages.get(DEVICE_BLOCKED), new Throwable());
        }
        checkAndValidateIfUserIsMerchant(deviceDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(deviceDetails.getMerchantId(), false)
                .orElseThrow(() -> new CommonValidationException(inputRefId,
                        INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));
        if(!merchantDetails.getStatus().equals(StatusType.ACTIVE)){
            throw new CommonValidationException(inputRefId, MERCHANT_IS_INACTIVE,
                    messages.get(MERCHANT_IS_INACTIVE), new Throwable());
        }

        ScheduledDeviceResponse response = validateDeviceIsEligible(deviceDetails, request.getApiInContext(), "delete");
        if(response != null){
            return response;
        }

        DeviceTxnRequest actualTxnDevice = deviceMngServiceHelper.prepareTxnDevice(deviceDetails.getSerialNumber(), deviceDetails.getTerminalId(), request.getApiInContext());
        actualTxnDevice.setMId(merchantDetails.getMerchantGivenId());
        actualTxnDevice.setStatus("D");
        log.info("Call TXN api to delete device...!");
        ActualTxnObjectResponse dts = deviceMngServiceHelper.callApiToSendDeviceTxnRequest(actualTxnDevice, tnxDeviceCreateBaseUrl, "deviceDelete");
        if(null != dts && !dts.getApiOutContext().getCode().equalsIgnoreCase(AppErrorConstants.SUCCESS_CODE)) {
            throw new CommonValidationException(inputRefId,
                    INA_TXN_SERVICE_IS_NOT_REACHABLE, messages.get(INA_TXN_SERVICE_IS_NOT_REACHABLE), new Throwable());
        }

        DeviceDetails persistedDeviceDetails = GTMSCommonUtils.copyProperties(DeviceDetails.class, deviceDetails);
        deviceDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        deviceDetails.setIsDeleted(true);
        deviceDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        Changeset changeSet = GTMSCommonUtils.getChangeSet(persistedDeviceDetails, deviceDetails);
        deviceDetailsRepository.save(deviceDetails);

        String message = "successfully deleted the Device";
        log.info(message);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, deviceDetails.getId(),request.getEventType(), request.getEventSubType(), message);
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
        return prepareDeviceResponse(request.getApiInContext(), messages.get(AppErrorConstants.SUCCESS_CODE), null);
    }

    private ScheduledDeviceResponse validateDeviceIsEligible(DeviceDetails deviceDetails, ApiInContext apiInContext, String typeOfOperation) {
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

        if(scheduledParameterDetails != null || scheduleConfigFiles != null || !schedulePackageFilesList.isEmpty() || scheduleRkiKeys != null){
            ScheduledDeviceResponse response = new ScheduledDeviceResponse();
            String message = messages.get(DEVICE_ASSOCIATED_ALL_TYPE_OF_SCHEDULE_FILES_ARE_FOUND);
            List<String> messageParts = new ArrayList<>();

            if (scheduledParameterDetails != null) {
                response.setScheduledParameterDetailsId(scheduledParameterDetails.getId());
                messageParts.add("parameters");
            }

            if (scheduleConfigFiles != null) {
                response.setScheduleConfigFilesId(scheduleConfigFiles.getId());
                messageParts.add("config files");
            }

            if (!schedulePackageFilesList.isEmpty()) {
                response.setSchedulePackageFilesIdList(
                        schedulePackageFilesList.stream()
                                .map(SchedulePackageFiles::getId)
                                .toList()
                );
                messageParts.add("package files");
            }

            if (scheduleRkiKeys != null) {
                response.setScheduleRkiKeysId(scheduleRkiKeys.getId());
                messageParts.add("RKI keys");
            }

            message += " " + String.join(", ", messageParts) + " so can't be " + typeOfOperation;
            DeviceResponse deviceResponse = prepareDeviceResponse(apiInContext, message, "");
            deviceResponse.getApiOutContext().setCode(AppErrorConstants.ERROR_BAD_REQUEST);
            response.setApiOutContext(deviceResponse.getApiOutContext());
            return response;
        }
        return null;
    }

    public CommonResponse updateDevice(DeviceUpdateRequest request) {

        UUID deviceId = request.getGtmsCommonRequest().getId();
        log.info("Update device information for requested id : {}", deviceId);

        evaluate(request.getApiInContext());
        String inputRefId = request.getApiInContext().getInputRefId();
        checkAndValidateIfUserIsMerchant(
                UUID.fromString(request.getDeviceInfo().getMerchantId()), request.getApiInContext(), merchantDetailsRepository, messages
        );

        DeviceDetails deviceDetails = deviceDetailsRepository.findByIdAndIsDeleted(deviceId, false)
                .orElseThrow(
                        () -> new CommonValidationException(inputRefId, INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable()));

        if(!deviceDetails.getSerialNumber().equals(request.getDeviceInfo().getSerialNumber())){
            throw new CommonValidationException(inputRefId, SERIAL_NUMBER_NOT_MATCH,
                    messages.get(SERIAL_NUMBER_NOT_MATCH), new Throwable());
        }
        if(!deviceDetails.getTerminalId().equals(request.getDeviceInfo().getTerminalId())){
            throw new CommonValidationException(inputRefId, TERMINAL_ID_NOT_MATCH,
                    messages.get(TERMINAL_ID_NOT_MATCH), new Throwable());
        }

        UUID previousStoreId = deviceDetails.getStoreId();
        String previousStoreName = deviceDetails.getStoreName();

        StoreDetails changedStoreDetails = validateDeviceInfo(request.getDeviceInfo(), request.getApiInContext().getInputRefId());
        if( !previousStoreName.equals(changedStoreDetails.getName()) && changedStoreDetails.getCurrentDeviceCount() <= 0){
            throw new CommonValidationException(inputRefId, MAX_DEVICE_COUNT_LIMIT_REACHED,
                    messages.get(MAX_DEVICE_COUNT_LIMIT_REACHED), new Throwable());
        }

        DeviceDetails clonedDeviceDetails = GTMSCommonUtils.copyProperties(DeviceDetails.class, deviceDetails);
        DeviceDetails deviceDetailsUpdate = updateDeviceInfo(request, deviceDetails);

        MerchantDetails merchantDetailsAfterUpdate = merchantDetailsRepository.findByIdAndIsDeleted(deviceDetailsUpdate.getMerchantId(), false)
                .orElseThrow(() -> new CommonValidationException(inputRefId,
                        INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));
        if(!merchantDetailsAfterUpdate.getName().equalsIgnoreCase(request.getDeviceInfo().getMerchantName())){
            throw new CommonValidationException(inputRefId, INVALID_MERCHANT_NAME,
                    messages.get(INVALID_MERCHANT_NAME), new Throwable());
        }
        if(!merchantDetailsAfterUpdate.getStatus().equals(StatusType.ACTIVE)){
            throw new CommonValidationException(inputRefId, MERCHANT_IS_INACTIVE,
                    messages.get(MERCHANT_IS_INACTIVE), new Throwable());
        }

        ScheduledDeviceResponse response = validateDeviceIsEligible(deviceDetails, request.getApiInContext(), "update");
        if(response != null){
            return response;
        }

        Changeset changeSet = GTMSCommonUtils.getChangeSet(clonedDeviceDetails, deviceDetailsUpdate);

        DeviceTxnRequest actualTxnDevice = deviceMngServiceHelper.prepareTxnDevice(deviceDetails.getSerialNumber(), deviceDetails.getTerminalId(), request.getApiInContext());
        actualTxnDevice.setMId(merchantDetailsAfterUpdate.getMerchantGivenId());
        if(deviceDetailsUpdate.getStatus().equals(StatusType.BLOCK)) {
            actualTxnDevice.setStatus("B");
        } else {
            actualTxnDevice.setStatus("A");
        }

        ActualTxnObjectResponse dts = deviceMngServiceHelper.callApiToSendDeviceTxnRequest(actualTxnDevice, tnxDeviceCreateBaseUrl, "deviceUpdate");
        if(null != dts && !dts.getApiOutContext().getCode().equalsIgnoreCase(AppErrorConstants.SUCCESS_CODE)) {
            throw new CommonValidationException(inputRefId, INA_TXN_SERVICE_IS_NOT_REACHABLE,
                    messages.get(INA_TXN_SERVICE_IS_NOT_REACHABLE), new Throwable());
        }

        DeviceDetails details = deviceDetailsRepository.save(deviceDetailsUpdate);
        String auditMessage = "Device details update successfully";
        log.info(auditMessage);

        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, deviceDetails.getId(),request.getEventType(),
                request.getEventSubType(), auditMessage);

        auditDetailsRepository.save(auditDetails);
        log.info("Device info updated audited successfully....!");

        if(!previousStoreName.equals(changedStoreDetails.getName())){
            StoreDetails previousStoreDetails = storeDetailsRepository.findByIdAndIsDeleted(previousStoreId , false).orElse(null);
            if(previousStoreDetails != null){
                StoreDetails clonePreviousStoreDetails = GTMSCommonUtils.copyProperties(StoreDetails.class, previousStoreDetails);
                previousStoreDetails.setCurrentDeviceCount(previousStoreDetails.getCurrentDeviceCount() + 1);
                previousStoreDetails.setUpdatedTs(Timestamp.from(Instant.now()));
                previousStoreDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
                StoreDetails updateStoreDetails = storeDetailsRepository.save(previousStoreDetails);
                Changeset storeChangeSet = GTMSCommonUtils.getChangeSet(clonePreviousStoreDetails, updateStoreDetails);
                AuditDetails storeAuditDetails = GTMSCommonUtils.prepareAuditDetails(storeChangeSet, updateStoreDetails.getId(), EventType.STORE, EventSubType.UPDATE, "Updated Current device count.");
                auditDetailsRepository.save(storeAuditDetails);
            }

            StoreDetails cloneChangedStoreDetails = GTMSCommonUtils.copyProperties(StoreDetails.class, changedStoreDetails);
            changedStoreDetails.setCurrentDeviceCount(changedStoreDetails.getCurrentDeviceCount() - 1);
            changedStoreDetails.setUpdatedTs(Timestamp.from(Instant.now()));
            changedStoreDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
            StoreDetails updateStoreDetails = storeDetailsRepository.save(changedStoreDetails);
            Changeset storeChangeSet = GTMSCommonUtils.getChangeSet(cloneChangedStoreDetails, updateStoreDetails);
            AuditDetails storeAuditDetails = GTMSCommonUtils.prepareAuditDetails(storeChangeSet, updateStoreDetails.getId(), EventType.STORE, EventSubType.UPDATE, "Updated Current device count.");
            auditDetailsRepository.save(storeAuditDetails);
            log.info("Updated and audited store level current device count successfully....!");
        }

        return prepareDeviceResponse(request.getApiInContext(), auditMessage, details);
    }

    private StoreDetails validateDeviceInfo(DeviceInfo deviceInfo,String inputRefId) {

        ModelDetails modelDetails = modelDetailsRepository.findByIdAndIsDeleted(UUID.fromString(deviceInfo.getModelId()), false)
                .orElseThrow(() -> new CommonValidationException(inputRefId, INVALID_MODEL_ID,
                        messages.get(INVALID_MODEL_ID), new Throwable()));
        if(!modelDetails.getName().equalsIgnoreCase(deviceInfo.getModelName())){
            throw new CommonValidationException(inputRefId, INVALID_MODEL_NAME,
                    messages.get(INVALID_MODEL_NAME), new Throwable());
        }
        if(modelDetails.getModelLogoUrl() != null) deviceInfo.setModelLogoUrl(modelDetails.getModelLogoUrl());

        StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(UUID.fromString(deviceInfo.getStoreId()), false)
                .orElseThrow(() -> new CommonValidationException(inputRefId, INVALID_STORE_ID,
                        messages.get(INVALID_STORE_ID), new Throwable()));
        if(!storeDetails.getName().equalsIgnoreCase(deviceInfo.getStoreName())){
            throw new CommonValidationException(inputRefId, INVALID_STORE_NAME,
                    messages.get(INVALID_STORE_NAME), new Throwable());
        }
        if(!storeDetails.getMerchantId().equals(UUID.fromString(deviceInfo.getMerchantId()))){
            throw new CommonValidationException(inputRefId, STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT,
                    messages.get(STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT), new Throwable());
        }

        for (String acquirerId : deviceInfo.getAcquirerIds()){
            acquirerTnxDetailsRepository.findByIdAndStatus(UUID.fromString(acquirerId),"A")
                    .orElseThrow(() -> new CommonValidationException(inputRefId, INVALID_ACQUIRER_ID,
                            messages.get(INVALID_ACQUIRER_ID) + " : " + acquirerId, new Throwable()));
        }

        return storeDetails;
    }

    private DeviceDetails updateDeviceInfo(DeviceUpdateRequest request, DeviceDetails deviceDetails) {
        log.info("--> Inside DeviceMngService updateDeviceInfo()");
        DeviceInfo deviceInfo = request.getDeviceInfo();

        deviceDetails.setModelId(UUID.fromString(deviceInfo.getModelId()));
        deviceDetails.setModelName(deviceInfo.getModelName());
        deviceDetails.setModelLogoUrl(deviceInfo.getModelLogoUrl());
        deviceDetails.setMerchantId(UUID.fromString(deviceInfo.getMerchantId()));
        deviceDetails.setMerchantName(deviceInfo.getMerchantName());
        deviceDetails.setStoreId(UUID.fromString(deviceInfo.getStoreId()));
        deviceDetails.setStoreName(deviceInfo.getStoreName());
        deviceDetails.setStatus(deviceInfo.getStatus());
        deviceDetails.setAcquirerIds(deviceInfo
                .getAcquirerIds()
                .stream()
                .map(UUID::fromString)
                .toList());

        deviceDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        deviceDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        log.info("<-- Inside DeviceMngService updateDeviceInfo()");
        return deviceDetails;
    }

    public DeviceResponse getDeviceBySNo(GetDevicePOSRequest request) {

        String serialNo = request.getSerialNumber();
        log.info("Fetch Device info for requested serial number : {}", serialNo);

        evaluate(request.getApiInContext());
        DeviceDetails device = deviceDetailsRepository.findBySerialNumberAndIsDeleted(serialNo, false);
        if (device != null) {
            checkAndValidateIfUserIsMerchant(device.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
            setDeviceIsOnline(device);
            log.info("Retrieved device details : {}", device);
            return prepareDeviceResponse(request.getApiInContext(), messages.get(AppErrorConstants.SUCCESS_CODE), device);
        }

        throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
    }

    public DeviceResponse getDeviceBySNoForPos(GetDevicePOSRequest request) {
        String serialNo = request.getSerialNumber();
        log.info("Fetch Device data  for requested serial number : {}", serialNo);
        evaluate(request.getApiInContext());
        DeviceDetails device = deviceDetailsRepository.findBySerialNumberAndIsDeleted(serialNo, false);

        log.info("POS device details retrieved from db : {}", device);
        if (nonNull(device)) {
            if(device.getDeviceRegisteredOn() == null) {
                DeviceDetails clonedDeviceDetails = GTMSCommonUtils.copyProperties(DeviceDetails.class, device);
                device.setDeviceRegisteredOn(Timestamp.from(Instant.now()));
                device = deviceDetailsRepository.save(device);
                String auditMessage = "Device registration successful for pos";
                Changeset changeSet = GTMSCommonUtils.getChangeSet(clonedDeviceDetails, device);
                AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, device.getId(),EventType.DEVICE,
                        EventSubType.UPDATE, auditMessage);
                auditDetailsRepository.save(auditDetails);
                log.info("Device registration audited successfully....!");

            }
            return prepareDeviceResponseForPos(request, device, messages);
        }
        throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
    }

    public DeviceResponse prepareDeviceResponseForPos(Request request, DeviceDetails device, InaPayMessages messages) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(messages.get(AppErrorConstants.SUCCESS_CODE));
        apiOutContext.setOutputRefId(request.getApiInContext().getInputRefId());
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());
        apiOutContext.setNextCommandDetails(
                switch (device.getStatus()) {
                    case ACTIVE -> NextCommandDetails.ACTIVE;
                    case INACTIVE -> NextCommandDetails.INACTIVE;
                    case BLOCK -> NextCommandDetails.BLOCK;
                    default -> NextCommandDetails.NONE;
                }
        );
        DeviceResponse deviceResponse = new DeviceResponse();
        deviceResponse.setApiOutContext(apiOutContext);
        if(device.getDeviceRegisteredOn() != null) {
            deviceResponse.setOutputData(RegisterDeviceDto.builder().deviceRegisteredOn(device.getDeviceRegisteredOn()).build());
        }
        return deviceResponse;
    }

    public DeviceResponse getAllDevices(GetAllDeviceRequest request) {
        log.info("Retrieve all devices existed in system...");
        evaluate(request.getApiInContext());
        List<DeviceDetails> allByIsDeletedFalse;

        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);
        if(fetchedMerchantDetails != null){
            allByIsDeletedFalse = deviceDetailsRepository.findAllByMerchantId(fetchedMerchantDetails.getId())
                    .orElse(Collections.emptyList())
                    .stream()
                    .filter(deviceDetails -> deviceDetails.getIsDeleted().equals(Boolean.FALSE))
                    .toList();
        } else {
            allByIsDeletedFalse = deviceDetailsRepository.findAllByIsDeletedFalse();
        }
        List<DeviceDetails> sortedDeviceList = allByIsDeletedFalse
                .stream()
                .sorted(Comparator.comparing(DeviceDetails::getUpdatedTs))
                .map(this::setDeviceIsOnline)
                .toList()
                .reversed();
        log.info("Devices retrieved from system");
        return prepareDeviceResponse(request.getApiInContext(), messages.get(AppErrorConstants.SUCCESS_CODE), sortedDeviceList);
    }

    public DeviceResponse getAllDevicesByMerchantId(GetMerchantAssociatedDevicesRequest request) {

        evaluate(request.getApiInContext());
        String inputRefId = request.getApiInContext().getInputRefId();
        UUID merchantId = request.getGtmsCommonRequest().getId();
        log.info("Devices associated to merchant requested merchant id : {}", merchantId);
        checkAndValidateIfUserIsMerchant(
                request.getGtmsCommonRequest().getId(), request.getApiInContext(), merchantDetailsRepository, messages
        );
        merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)
                .orElseThrow(() -> new CommonValidationException(inputRefId, INVALID_MERCHANT_ID,
                        messages.get(INVALID_MERCHANT_ID), new Throwable()));

        List<DeviceDetails> deviceListByMerchantId = deviceDetailsRepository.findAllByMerchantId(merchantId)
                .orElse(Collections.emptyList());

        List<DeviceDetails> sortedDeviceList = deviceListByMerchantId
                .stream()
                .filter(deviceDetails -> !deviceDetails.getIsDeleted())
                .sorted(Comparator.comparing(DeviceDetails::getUpdatedTs))
                .map(this::setDeviceIsOnline)
                .toList()
                .reversed();

        if (sortedDeviceList.isEmpty()){
            throw new CommonValidationException(inputRefId, MERCHANT_ASSOCIATED_DEVICES_NOT_FOUND,
                    messages.get(MERCHANT_ASSOCIATED_DEVICES_NOT_FOUND), new Throwable());
        }

        log.info("Devices retrieved successfully.....!");
        return prepareDeviceResponse(request.getApiInContext(), messages.get(AppErrorConstants.SUCCESS_CODE), sortedDeviceList);
    }

    public DeviceResponse getAllDevicesByStoreId(GetStoreAssociatedDevicesRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside DeviceMngService getAllDevicesByStoreId()");
        UUID storeId = request.getGtmsCommonRequest().getId();
        log.info("Devices associated to store requested store id : {}", storeId);

        StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(storeId, Boolean.FALSE)
                .orElseThrow(()->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_STORE_ID, messages.get(INVALID_STORE_ID), new Throwable()));

        checkAndValidateIfUserIsMerchant(storeDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);

        List<DeviceDetails> deviceDetailsList = deviceDetailsRepository.findAllByStoreId(storeId)
                .orElse(Collections.emptyList());
        List<DeviceDetails> sortedDeviceList = deviceDetailsList
                .stream()
                .filter(deviceDetails -> !deviceDetails.getIsDeleted())
                .sorted(Comparator.comparing(DeviceDetails::getUpdatedTs))
                .map(this::setDeviceIsOnline)
                .toList()
                .reversed();

        if(sortedDeviceList.isEmpty()) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    NO_DEVICES_ARE_ASSOCIATED_WITH_GIVEN_STORE_ID, messages.get(NO_DEVICES_ARE_ASSOCIATED_WITH_GIVEN_STORE_ID), new Throwable());
        }

        log.info("Devices retrieved successfully .....!");
        return prepareDeviceResponse(request.getApiInContext(), messages.get(AppErrorConstants.SUCCESS_CODE), sortedDeviceList);
    }

    public DeviceResponse getAllDeviceModelMerchantStoreAndAcquirerCounts(GetAllCountsAssociatedDeviceRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> DeviceMngService getAllCounts()");
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);
        Long merchantCount = fetchedMerchantDetails != null ? 1 : merchantDetailsRepository.countByIsDeletedFalse();
        Long terminalCount = fetchedMerchantDetails != null ? deviceDetailsRepository.countByMerchantIdAndIsDeletedFalse(fetchedMerchantDetails.getId()) : deviceDetailsRepository.countByIsDeletedFalse();
        Long storesCount = fetchedMerchantDetails != null ? storeDetailsRepository.countByMerchantIdAndIsDeletedFalse(fetchedMerchantDetails.getId()) : storeDetailsRepository.countByIsDeletedFalse();
        Long modelCount = fetchedMerchantDetails != null ?
                (long) fetchMerchantRelatedModelDetailsList(fetchedMerchantDetails, deviceDetailsRepository, modelDetailsRepository).size()
                : modelDetailsRepository.countByIsDeletedFalse();

        ArrayList<CommonOverview> commonOverview = new ArrayList<>();
        commonOverview.add(
                CommonOverview
                        .builder()
                        .name("StoreCount")
                        .count(storesCount)
                        .build()
        );
        commonOverview.add(
                CommonOverview
                        .builder()
                        .name("MerchantCount")
                        .count(merchantCount)
                        .build()
        );
        commonOverview.add(
                CommonOverview
                        .builder()
                        .name("TerminalCount")
                        .count(terminalCount)
                        .build()
        );
        commonOverview.add(
                CommonOverview
                        .builder()
                        .name("ModelCount")
                        .count(modelCount)
                        .build()
        );

        log.info("<-- DeviceMngService getAllCounts()");
        return prepareDeviceResponse(request.getApiInContext(), messages.get(AppErrorConstants.SUCCESS_CODE), commonOverview);
    }

    private int parseSafeInt(String val) {
        if (StringUtils.isBlank(val)) {
            return 0;
        }
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public BulkJobStatusResponse processBulkDeviceCreation(BulkDeviceRequest request) {
        evaluate(request.getApiInContext());
        int total = (request.getBulkDeviceInfoList() != null) ? request.getBulkDeviceInfoList().size() : 0;
        BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.DEVICE, total);
        CompletableFuture.runAsync(
                () -> bulkDeviceCreation(bulkJobStatus.getJobId(), request),
                new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext())
        );
        return bulkJobService.prepareBulkJobStatusResponse(bulkJobStatus, request.getApiInContext().getInputRefId(), "bulk device creation job created.");
    }

    public void bulkDeviceCreation(String jobId, BulkDeviceRequest request) {
        log.info("--> DeviceMngService bulkDeviceCreation() for jobId: {}", jobId);
        List<DeviceDetails> createdDevices = new ArrayList<>();
        List<BulkDeviceInfo> failedList = new ArrayList<>();

        try {
            evaluate(request.getApiInContext());
            List<BulkDeviceInfo> bulkDeviceInfoList = validateBulkDeviceRequest(request.getBulkDeviceInfoList());

            List<BulkDeviceInfo> failedReasonExistedList = bulkDeviceInfoList
                    .stream()
                    .filter(info -> StringUtils.isNotBlank(info.getFailedReason()))
                    .toList();

            Map<Boolean, List<BulkDeviceInfo>> deviceDBValidation = bulkDeviceInfoList
                    .stream()
                    .filter(info -> !StringUtils.isNotBlank(info.getFailedReason()))
                    .collect(Collectors.partitioningBy(deviceInfo -> {
                        try {
                            if (deviceDetailsRepository.existsBySerialNumberAndIsDeleted(deviceInfo.getSerialNumber(), false)) {
                                deviceInfo.setFailedReason("Device serial number already existed in the DB");
                                return true;
                            }
                            if (deviceDetailsRepository.existsByTerminalIdAndIsDeleted(deviceInfo.getTerminalId(), false)) {
                                deviceInfo.setFailedReason("Device terminal id already existed in the DB");
                                return true;
                            }
                        } catch (Exception e) {
                            log.error("DB validation error for device {}: {}", deviceInfo.getSerialNumber(), e.getMessage());
                            deviceInfo.setFailedReason("DB validation error: " + e.getMessage());
                            return true;
                        }
                        return false;
                    }));

            List<BulkDeviceInfo> devicesEligibleToInsert = deviceDBValidation.get(false);
            List<BulkDeviceInfo> duplicateDevicesInDB = deviceDBValidation.get(true);

            failedList.addAll(duplicateDevicesInDB);
            failedList.addAll(failedReasonExistedList);

            if (!failedList.isEmpty()) {
                bulkJobService.markFailed(jobId, failedList.size());
            }

            if (!devicesEligibleToInsert.isEmpty()) {
                insertEligibleDevices(jobId, request, devicesEligibleToInsert, failedList, createdDevices);
            }
        } catch (Exception e) {
            log.error("Unexpected error in bulkDeviceCreation for jobId {}: {}", jobId, e.getMessage(), e);
        } finally {
            log.info("<-- DeviceMngService bulkDeviceCreation() finished for jobId: {}, success: {}, failed: {}",
                    jobId, createdDevices.size(), failedList.size());
            BulkCommonResponse bulkCommonResponse = new BulkCommonResponse();
            bulkCommonResponse.setCreated(createdDevices);
            bulkCommonResponse.setFailed(failedList);
            bulkJobService.markCompleted(jobId, bulkCommonResponse);
        }
    }

    @SuppressWarnings({"java:S3776", "java:S1141", "java:S6541"})
    private void insertEligibleDevices(String jobId, BulkDeviceRequest request, List<BulkDeviceInfo> devicesEligibleToInsert, List<BulkDeviceInfo> failedList, List<DeviceDetails> createdDevices) {
        final Map<String, Integer> storeDeviceCountCache = new ConcurrentHashMap<>();
        int batchSize = 25;
        for (int start = 0; start < devicesEligibleToInsert.size(); start += batchSize) {
            int end = Math.min(start + batchSize, devicesEligibleToInsert.size());
            List<BulkDeviceInfo> batchInfos = devicesEligibleToInsert.subList(start, end);

            try {
                List<BulkDeviceInfo> batchFailedList = new ArrayList<>();
                List<BulkDeviceInfo> batchSuccessList = new ArrayList<>();

                for (BulkDeviceInfo deviceInfo : batchInfos) {
                    try {
                        boolean ok = prepareAndProcessModel(deviceInfo)
                                && prepareAndProcessMerchant(deviceInfo, request.getFrontendBaseUrl())
                                && prepareAndProcessStore(deviceInfo, storeDeviceCountCache)
                                && prepareAcquirerFromDeviceBulk(deviceInfo)
                                && prepareDeviceFromBulkDeviceCreate(deviceInfo, request);

                        if (ok && StringUtils.isBlank(deviceInfo.getFailedReason())) {
                            batchSuccessList.add(deviceInfo);
                        } else {
                            if (StringUtils.isBlank(deviceInfo.getFailedReason())) {
                                deviceInfo.setFailedReason("Device preparation failed");
                            }
                            batchFailedList.add(deviceInfo);
                        }
                    } catch (Exception ex) {
                        log.error("Error processing device {}: {}", deviceInfo.getSerialNumber(), ex.getMessage(), ex);
                        deviceInfo.setFailedReason("Processing error : " + ex.getMessage());
                        batchFailedList.add(deviceInfo);
                    }
                }

                if (!batchFailedList.isEmpty()) {
                    failedList.addAll(batchFailedList);
                    bulkJobService.markFailed(jobId, batchFailedList.size());
                }

                if (!batchSuccessList.isEmpty()) {
                    List<DeviceDetails> deviceDetailsListToInsert = batchSuccessList.stream()
                            .map(deviceInfo -> {
                                DeviceDetails deviceDetails = GTMSCommonUtils.copyProperties(DeviceDetails.class, deviceInfo);
                                deviceDetails.setAcquirerIds(List.of(deviceInfo.getAcquirerId()));
                                deviceDetails.setCreatedTs(Timestamp.from(Instant.now()));
                                deviceDetails.setUpdatedTs(Timestamp.from(Instant.now()));
                                deviceDetails.setCreatedBy(GTMSCommonUtils.getUserName());
                                deviceDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
                                deviceDetails.setIsDeleted(Boolean.FALSE);
                                deviceDetails.setStatus(StatusType.ACTIVE);
                                return deviceDetails;
                            }).toList();

                    List<DeviceDetails> savedDevices = deviceDetailsRepository.saveAll(deviceDetailsListToInsert);
                    createdDevices.addAll(savedDevices);
                    bulkJobService.markSuccess(jobId, savedDevices.size());

                    List<AuditDetails> batchAudits = new ArrayList<>();
                    Map<UUID, Integer> storeDecrementCounts = new HashMap<>();

                    for (DeviceDetails deviceDetails : savedDevices) {
                        String auditMessage = "Device created successfully";
                        Changeset changeset = GTMSCommonUtils.getChangeSet(deviceDetails);
                        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(
                                changeset, deviceDetails.getId(), EventType.DEVICE, EventSubType.CREATE, auditMessage);
                        batchAudits.add(auditDetails);

                        if (deviceDetails.getStoreId() != null) {
                            storeDecrementCounts.merge(deviceDetails.getStoreId(), 1, Integer::sum);
                        }
                    }

                    for (Map.Entry<UUID, Integer> entry : storeDecrementCounts.entrySet()) {
                        try {
                            StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(entry.getKey(), false).orElse(null);
                            if (storeDetails != null) {
                                StoreDetails cloneStoreDetails = GTMSCommonUtils.copyProperties(StoreDetails.class, storeDetails);
                                storeDetails.setCurrentDeviceCount(storeDetails.getCurrentDeviceCount() - entry.getValue());
                                storeDetails.setUpdatedTs(Timestamp.from(Instant.now()));
                                storeDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
                                StoreDetails updatedStore = storeDetailsRepository.save(storeDetails);
                                Changeset storeChangeSet = GTMSCommonUtils.getChangeSet(cloneStoreDetails, updatedStore);
                                AuditDetails storeAudit = GTMSCommonUtils.prepareAuditDetails(
                                        storeChangeSet, storeDetails.getId(), EventType.STORE, EventSubType.UPDATE, "Updated current device count.");
                                batchAudits.add(storeAudit);
                            }
                        } catch (Exception storeEx) {
                            log.error("Failed to update store count for store {}: {}", entry.getKey(), storeEx.getMessage(), storeEx);
                        }
                    }

                    if (!batchAudits.isEmpty()) {
                        try {
                            auditDetailsRepository.saveAll(batchAudits);
                        } catch (Exception auditEx) {
                            log.warn("Non-fatal: Failed to save batch audit details: {}", auditEx.getMessage(), auditEx);
                        }
                    }
                    log.info("Batch of {} devices processed and saved successfully.", savedDevices.size());
                }
            } catch (Exception batchEx) {
                log.error("Exception in device batch [{} to {}]: {}", start, end, batchEx.getMessage(), batchEx);
                batchInfos.forEach(info -> {
                    if (StringUtils.isBlank(info.getFailedReason())) {
                        info.setFailedReason("Batch error: " + batchEx.getMessage());
                        failedList.add(info);
                    }
                });
                bulkJobService.markFailed(jobId, batchInfos.size());
            }
        }
    }

    private List<BulkDeviceInfo> validateBulkDeviceRequest(List<BulkDeviceInfo> bulkDeviceInfoList) {

        Set<String> seen = new HashSet<>();
        List<BulkDeviceInfo> filteredBulkDeviceInfoList = bulkDeviceInfoList
                .stream()
                .map(info -> {
                    info.setFailedReason("");
                    if( !seen.add(info.getRowNo())){
                        info.setFailedReason(info.getFailedReason() + "Duplicate row number in the given list ");
                    }
                    if( info.getSerialNumber() != null && info.getTerminalId() != null && info.getSerialNumber().equals(info.getTerminalId())){
                        info.setFailedReason(info.getFailedReason() + "Device serial number and terminal id should not be same ");
                    }
                    else if( !seen.add(info.getSerialNumber())){
                        info.setFailedReason(info.getFailedReason() + "Duplicate serial number in the given list ");
                    }
                    if( !seen.add(info.getTerminalId())){
                        info.setFailedReason(info.getFailedReason() + "Duplicate terminal id in the given list ");
                    }
                    return info;
                })
                .toList();

        GTMSCommonUtils.applyConstraintValidations(filteredBulkDeviceInfoList, BulkDeviceInfo::setFailedReason);

        return bulkDeviceInfoList;
    }

    private Boolean prepareDeviceFromBulkDeviceCreate(BulkDeviceInfo bulkDeviceInfo, BulkDeviceRequest request) {

        DeviceTxnRequest actualTxnDevice = deviceMngServiceHelper.prepareTxnDevice(bulkDeviceInfo.getSerialNumber(), bulkDeviceInfo.getTerminalId(), request.getApiInContext());
        actualTxnDevice.setMId(bulkDeviceInfo.getMerchantGivenId());
        actualTxnDevice.setStatus("A");
        try {
            ActualTxnObjectResponse dts = deviceMngServiceHelper.callApiToSendDeviceTxnRequest(actualTxnDevice, tnxDeviceCreateBaseUrl, "bulk");
            if (null != dts && dts.getApiOutContext().getCode().equalsIgnoreCase(HttpStatus.BAD_REQUEST.name())) {
                bulkDeviceInfo.setFailedReason(dts.getApiOutContext().getMessage());
                return false;
            }
            return true;
        } catch (Exception exception) {
            bulkDeviceInfo.setFailedReason(exception.getMessage());
            return false;
        }
    }

    private boolean prepareAndProcessMerchant(BulkDeviceInfo bulkDeviceInfo, String frontendBaseUrl) {
        log.info("--> Inside DeviceMngService prepareMerchantFromBulkDeviceCreate()");
        if(!bulkDeviceInfo.getFailedReason().equalsIgnoreCase("")) {
            return false;
        }

        MerchantDetails checkMerchantDetails = merchantDetailsRepository.findByNameAndIsDeleted(bulkDeviceInfo.getMerchantName(), false)
                .orElse(null);
        if(checkMerchantDetails != null) {
            try {
                checkAndValidateIfUserIsMerchant(checkMerchantDetails.getId(), ApiInContext.builder().inputRefId("").build(), merchantDetailsRepository, messages);
            } catch (Exception e) {
                bulkDeviceInfo.setFailedReason(e.getMessage());
                return false;
            }
            bulkDeviceInfo.setMerchantId(checkMerchantDetails.getId());
            return true;
        }
        if(GTMSCommonUtils.getUserRoles().contains(MERCHANT)){
            bulkDeviceInfo.setFailedReason(messages.get(ACCESS_DENIED) + "To create new merchant");
            return false;
        }
        if (merchantDetailsRepository.existsByMerchantGivenIdAndIsDeleted(bulkDeviceInfo.getMerchantGivenId(), false)){
            bulkDeviceInfo.setFailedReason("Merchant given id is already existed DB ");
            return false;
        }

        MerchantDetails details = new MerchantDetails();
        details.setName(bulkDeviceInfo.getMerchantName());
        details.setMerchantGivenId(bulkDeviceInfo.getMerchantGivenId());
        details.setStatus(StatusType.ACTIVE);
        details.setPhone(bulkDeviceInfo.getMerchantPhone());
        details.setEmail(bulkDeviceInfo.getMerchantEmail());
        details.setCreatedTs(Timestamp.from(Instant.now()));
        details.setUpdatedTs(Timestamp.from(Instant.now()));
        details.setCreatedBy(GTMSCommonUtils.getUserName());
        details.setUpdatedBy(GTMSCommonUtils.getUserName());
        details.setIsDeleted(Boolean.FALSE);

        int storeMax = parseSafeInt(bulkDeviceInfo.getStoreMaxDeviceCount());
        int merchantMax = parseSafeInt(bulkDeviceInfo.getMerchantMaxDeviceCount());
        if(storeMax > merchantMax){
            bulkDeviceInfo.setFailedReason("store max device count must be less than or equal to store max device count.");
            return false;
        }
        details.setMaxDeviceCount(merchantMax);
        details.setCurrentDeviceCount(merchantMax);
        int rkiMax = parseSafeInt(bulkDeviceInfo.getMerchantMaxRkiCount());
        details.setMaxRkiCount(rkiMax);
        details.setCurrentRkiCount(rkiMax);
        MerchantDetails merchantDetails = merchantDetailsRepository.save(details);
        try {
            String authToken = extractBearerToken();
            String clientUuid = userCreationService.getClientUuid(authToken);
            String merchantRoleUuid = userCreationService.getClientRoleId(clientUuid, MERCHANT, authToken);
            UserDataRequest userDataRequest = userCreationService.createUserAndAssignMerchantRoleInKeycloak(
                    prepareUserDataRequestList(List.of(details)).getFirst(),
                    authToken, clientUuid, merchantRoleUuid, frontendBaseUrl).block();

            if(userDataRequest != null){
                details.setUserId(userDataRequest.getUserId());
                details = merchantDetailsRepository.save(details);
            }
        } catch (Exception exception){
            merchantDetailsRepository.delete(details);
            bulkDeviceInfo.setFailedReason("Failed to create new merchant due to " + exception.getMessage());
            return false;
        }
        bulkDeviceInfo.setMerchantId(merchantDetails.getId());
        log.info("prepared merchant from bulk devices: {}", merchantDetails);

        String auditMessage = "Merchant Created Successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(details);
        AuditDetails auditDetails = GTMSCommonUtils
                .prepareAuditDetails(changeSet, details.getId(),EventType.MERCHANT, EventSubType.CREATE, auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("Add merchant audited successfully...!");

        log.info("<-- DeviceMngService prepareMerchantFromBulkDeviceCreate()");
        return true;
    }

    private Boolean prepareAndProcessStore(BulkDeviceInfo bulkDeviceInfo, Map<String,Integer> storeDeviceCountCache) {
        log.info("--> Inside DeviceMngService prepareStoreFromBulkDeviceCreate()");
        if(!bulkDeviceInfo.getFailedReason().equalsIgnoreCase("")) {
            return false;
        }
        StoreDetails storeDetails = storeDetailsRepository
                .findByMerchantIdAndNameAndIsDeleted(bulkDeviceInfo.getMerchantId(), bulkDeviceInfo.getStoreName(), false)
                .orElse(null);
        if(storeDetails != null) {
            bulkDeviceInfo.setStoreId(storeDetails.getId());

            String storeName = storeDetails.getName();
            storeDeviceCountCache.putIfAbsent(storeName, storeDetails.getCurrentDeviceCount());

            while (true) {
                int allowedCount = storeDeviceCountCache.get(storeName);
                if (allowedCount <= 0) {
                    bulkDeviceInfo.setFailedReason(messages.get(MAX_DEVICE_COUNT_LIMIT_REACHED));
                    return false;
                }
                if (storeDeviceCountCache.replace(storeName, allowedCount, allowedCount - 1)) {
                    break;
                }
            }
            return true;
        }

        int storeMax = parseSafeInt(bulkDeviceInfo.getStoreMaxDeviceCount());
        MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(bulkDeviceInfo.getMerchantId(),Boolean.FALSE).orElse(null);
        if(merchantDetails != null){
            int totalNumOfDeviceCountAllowed = merchantDetails.getCurrentDeviceCount();
            if(totalNumOfDeviceCountAllowed < storeMax) {
                bulkDeviceInfo.setFailedReason("The maximum device limit count for the given store is " + totalNumOfDeviceCountAllowed + " under given merchant.");
                return false;
            }
        }

        StoreDetails details = new StoreDetails();
        details.setName(bulkDeviceInfo.getStoreName());
        details.setCreatedTs(Timestamp.from(Instant.now()));
        details.setUpdatedTs(Timestamp.from(Instant.now()));
        details.setCreatedBy(GTMSCommonUtils.getUserName());
        details.setUpdatedBy(GTMSCommonUtils.getUserName());
        details.setIsDeleted(Boolean.FALSE);
        details.setStatus(StatusType.ACTIVE);
        details.setMerchantId(bulkDeviceInfo.getMerchantId());
        details.setMerchantName(bulkDeviceInfo.getMerchantName());
        details.setHeartBeatTimeInterval(10);
        details.setMaxDeviceCount(storeMax);
        details.setCurrentDeviceCount(storeMax);
        StoreDetails persistedStoreDetails = storeDetailsRepository.save(details);
        bulkDeviceInfo.setStoreId(persistedStoreDetails.getId());
        log.info("prepared store from bulk devices: {}", persistedStoreDetails);

        String auditMessage = "Store Created Successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(persistedStoreDetails);
        AuditDetails auditDetails = GTMSCommonUtils
                .prepareAuditDetails(changeSet, persistedStoreDetails.getId(), EventType.STORE, EventSubType.CREATE, auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("<-- Add Store audited successfully....!");
        log.info("<-- DeviceMngService prepareStoreFromBulkDeviceCreate()");

        MerchantDetails cloneMerchant = GTMSCommonUtils.copyProperties(MerchantDetails.class, merchantDetails);
        assert merchantDetails != null;
        merchantDetails.setCurrentDeviceCount(merchantDetails.getCurrentDeviceCount() - storeMax);
        merchantDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        merchantDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        MerchantDetails updateMerchantDetails = merchantDetailsRepository.save(merchantDetails);
        Changeset merchantChangeSet = GTMSCommonUtils.getChangeSet(cloneMerchant, updateMerchantDetails);
        AuditDetails merchantAuditDetails = GTMSCommonUtils
                .prepareAuditDetails(merchantChangeSet, merchantDetails.getId(),EventType.MERCHANT, EventSubType.UPDATE, "Updated Current device count" );
        auditDetailsRepository.save(merchantAuditDetails);

        log.info("<-- Store Created Successfully");
        log.info("<-- Updating Merchant current max device count");
        return true;
    }

    private Boolean prepareAndProcessModel(BulkDeviceInfo deviceInfo) {
        log.info("--> Inside DeviceMngService prepareModelFromBulkDeviceCreate()");
        if(!deviceInfo.getFailedReason().equalsIgnoreCase("")) {
            return false;
        }

        ModelDetails checkModelDetails = modelDetailsRepository
                .findByNameAndIsDeleted(deviceInfo.getModelName(), false)
                .orElse(null);
        if(checkModelDetails != null) {
            deviceInfo.setModelId(checkModelDetails.getId());
            String modelLogoUrl = checkModelDetails.getModelLogoUrl() != null ? checkModelDetails.getModelLogoUrl() : "";
            deviceInfo.setModelLogoUrl(modelLogoUrl);
            return true;
        }

        ModelDetails modelDetailsToPersist = new ModelDetails();
        modelDetailsToPersist.setName(deviceInfo.getModelName());
        modelDetailsToPersist.setOem(deviceInfo.getModelOem());
        modelDetailsToPersist.setModelLogoUrl("");
        modelDetailsToPersist.setCreatedTs(Timestamp.from(Instant.now()));
        modelDetailsToPersist.setUpdatedTs(Timestamp.from(Instant.now()));
        modelDetailsToPersist.setCreatedBy(GTMSCommonUtils.getUserName());
        modelDetailsToPersist.setUpdatedBy(GTMSCommonUtils.getUserName());
        modelDetailsToPersist.setIsDeleted(Boolean.FALSE);
        ModelDetails modelDetails = modelDetailsRepository.save(modelDetailsToPersist);
        deviceInfo.setModelId(modelDetails.getId());
        deviceInfo.setModelLogoUrl("");
        log.info("prepared model from bulk devices: {}", modelDetails);

        String auditMessage = "Model Created successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(modelDetails);
        AuditDetails auditDetails = GTMSCommonUtils
                .prepareAuditDetails(changeSet, modelDetails.getId(),EventType.MODEL, EventSubType.CREATE, auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("Add model audited successfully...!");

        log.info("<-- DeviceMngService prepareModelFromBulkDeviceCreate()");
        return true;
    }

    private Boolean prepareAcquirerFromDeviceBulk(BulkDeviceInfo acquirerDeviceInfo) {
        log.info("--> Inside DeviceMngService prepareAcquirerFromDeviceBulk()");
        if(!acquirerDeviceInfo.getFailedReason().equalsIgnoreCase("")) {
            return false;
        }

        AcquirerTnxDetails acquirerDetails = acquirerTnxDetailsRepository.findByPpNameAndStatus(acquirerDeviceInfo.getPpName(), "A")
                .orElse(null);
        if(acquirerDetails != null) {
            acquirerDeviceInfo.setAcquirerId(acquirerDetails.getId());
            return true;
        }

        int ppId = parseSafeInt(acquirerDeviceInfo.getPpId());
        if(acquirerTnxDetailsRepository.existsByPpIdAndStatus(ppId, "A")){
            acquirerDeviceInfo.setFailedReason("Acquirer id is already existed DB ");
            return false;
        }

        AcquirerTnxDetails acquirerTnxDetailsForGTMS = GTMSCommonUtils.copyProperties(AcquirerTnxDetails.class, acquirerDeviceInfo);
        acquirerTnxDetailsForGTMS.setPpId(ppId);
        acquirerTnxDetailsForGTMS.setEnteredBy(GTMSCommonUtils.getUserName());
        acquirerTnxDetailsForGTMS.setEnteredDate(Timestamp.from(Instant.now()));
        acquirerTnxDetailsForGTMS.setStatus("A");
        acquirerTnxDetailsForGTMS.setUpdatedDate(Timestamp.from(Instant.now()));
        acquirerTnxDetailsForGTMS.setUpdatedBy(GTMSCommonUtils.getUserName());
        ActualTxnAcquirerRequest actualTxnDeviceForTXNService = deviceMngServiceHelper.prepareAcquirerTxnDeviceBulkUpload(acquirerDeviceInfo);
        ActualTxnObjectResponse dts = deviceMngServiceHelper.callApiToSendAcquirerRequest(actualTxnDeviceForTXNService, tnxAcquirerCreateBaseUrl, "bulk");
        if (dts.getApiOutContext().getCode().equalsIgnoreCase(HttpStatus.BAD_REQUEST.name())) {
            acquirerDeviceInfo.setFailedReason(dts.getApiOutContext().getMessage());
            return false;
        }
        AcquirerTnxDetails persistedAcquirerDetails = acquirerTnxDetailsRepository.save(acquirerTnxDetailsForGTMS);
        acquirerDeviceInfo.setAcquirerId(persistedAcquirerDetails.getId());
        Changeset changeSet = GTMSCommonUtils.getChangeSet(acquirerDeviceInfo);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, persistedAcquirerDetails.getId(), EventType.ACQUIRER, EventSubType.CREATE, "Acquirer created successfully");
        auditDetailsRepository.save(auditDetails);
        log.info("prepared acquirer from bulk devices: {}", persistedAcquirerDetails);
        log.info("<-- DeviceMngService prepareAcquirerFromDeviceBulk()");
        return true;
    }

    public BulkJobStatusResponse processBulkBlockOrUnBlock(BulkDeviceBlockRequest request) {
        evaluate(request.getApiInContext());
        int total = (request.getSerialNumbersInfo() != null) ? request.getSerialNumbersInfo().size() : 0;
        BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.DEVICE_BLOCK_UNBLOCK, total);
        CompletableFuture.runAsync(
                () -> bulkBlockOrUnBlockDevices(bulkJobStatus.getJobId(), request),
                new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext())
        );
        return bulkJobService.prepareBulkJobStatusResponse(bulkJobStatus, request.getApiInContext().getInputRefId(), "bulk block/unblock job created.");
    }

    @SuppressWarnings({"java:S3776", "java:S6541"})
    public void bulkBlockOrUnBlockDevices(String jobId, BulkDeviceBlockRequest request) {
        log.info("--> DeviceMngService bulkBlockOrUnBlockDevices() for jobId: {}", jobId);
        List<DeviceDetails> allSuccessDevices = new ArrayList<>();
        List<SerialNumbersInfo> failedList = new ArrayList<>();

        try {
            List<SerialNumbersInfo> validatedInfoList = validateSerialNumbersInfo(request.getSerialNumbersInfo());
            StatusType statusType = Boolean.parseBoolean(request.getIsBlock()) ? StatusType.BLOCK : StatusType.ACTIVE;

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

            performBulkBlockOrUnBlockDevices(jobId, request, eligibleList, statusType, failedList, allSuccessDevices);
        } catch (Exception e) {
            log.error("Unexpected error in bulkBlockOrUnBlockDevices for jobId {}: {}", jobId, e.getMessage(), e);
        } finally {
            log.info("<-- DeviceMngService bulkBlockOrUnBlockDevices() finished for jobId: {}, success: {}, failed: {}",
                    jobId, allSuccessDevices.size(), failedList.size());
            BulkCommonResponse bulkCommonResponse = new BulkCommonResponse();
            bulkCommonResponse.setCreated(allSuccessDevices);
            bulkCommonResponse.setFailed(failedList);
            bulkJobService.markCompleted(jobId, bulkCommonResponse);
        }
    }

    @SuppressWarnings({"java:S3776", "java:S6541", })
    private void performBulkBlockOrUnBlockDevices(String jobId, BulkDeviceBlockRequest request, List<SerialNumbersInfo> eligibleList, StatusType statusType, List<SerialNumbersInfo> failedList, List<DeviceDetails> allSuccessDevices) {
        int batchSize = 25;
        for (int start = 0; start < eligibleList.size(); start += batchSize) {
            int end = Math.min(start + batchSize, eligibleList.size());
            List<SerialNumbersInfo> batch = eligibleList.subList(start, end);

            List<DeviceDetails> batchDeviceList = new ArrayList<>();
            List<SerialNumbersInfo> batchFailed = new ArrayList<>();

            for (SerialNumbersInfo info : batch) {
                try {
                    DeviceDetails deviceDetails = deviceDetailsRepository
                            .findBySerialNumberAndIsDeleted(info.getSerialNumber(), false);
                    if (isNull(deviceDetails)) {
                        info.setFailedReason(messages.get(INVALID_DEVICE));
                        batchFailed.add(info);
                        continue;
                    }
                    if (isValidateByDB(info, deviceDetails, request.getApiInContext(), statusType)) {
                        batchDeviceList.add(deviceDetails);
                    } else {
                        batchFailed.add(info);
                    }
                } catch (Exception ex) {
                    log.error("Unexpected error processing device {}: {}", info.getSerialNumber(), ex.getMessage(), ex);
                    info.setFailedReason("Processing error: " + ex.getMessage());
                    batchFailed.add(info);
                }
            }

            if (!batchFailed.isEmpty()) {
                failedList.addAll(batchFailed);
                bulkJobService.markFailed(jobId, batchFailed.size());
            }

            if (!batchDeviceList.isEmpty()) {
                List<AuditDetails> auditDetailsList = batchDeviceList.stream()
                        .map(deviceDetails -> {
                            DeviceDetails cloneDeviceDetails = GTMSCommonUtils.copyProperties(DeviceDetails.class, deviceDetails);
                            deviceDetails.setStatus(statusType);
                            String auditMessage = "Device details updated successfully as " + statusType.name() + " status. ";
                            deviceDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
                            deviceDetails.setUpdatedTs(Timestamp.from(Instant.now()));
                            Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneDeviceDetails, deviceDetails);
                            return GTMSCommonUtils.prepareAuditDetails(changeSet, deviceDetails.getId(), EventType.DEVICE, EventSubType.UPDATE, auditMessage);
                        }).toList();
                List<DeviceDetails> savedDevices = deviceDetailsRepository.saveAll(batchDeviceList);
                auditDetailsRepository.saveAll(auditDetailsList);
                allSuccessDevices.addAll(savedDevices);
                bulkJobService.markSuccess(jobId, savedDevices.size());
            }
        }
    }

    public DeviceResponse blockOrUnBlockBulkDevices(BulkDeviceBlockRequest request) {

        log.info("--> Inside DeviceMngService blockOrUnBlockBulkDevices()");
        List<SerialNumbersInfo> serialNumbersInfo = validateSerialNumbersInfo(request.getSerialNumbersInfo());
        List<DeviceDetails> deviceDetailsList = new ArrayList<>();

        StatusType statusType = Boolean.parseBoolean(request.getIsBlock()) ? StatusType.BLOCK : StatusType.ACTIVE;
        serialNumbersInfo
                .stream()
                .filter(info -> !StringUtils.isNotBlank(info.getFailedReason()))
                .forEach(info -> {
                    DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(info.getSerialNumber(), false);
                    if(isNull(deviceDetails)){
                        info.setFailedReason(messages.get(INVALID_DEVICE));
                    }
                    else if(isValidateByDB(info, deviceDetails, request.getApiInContext(), statusType)){
                        deviceDetailsList.add(deviceDetails);
                    }
                });
        List<DeviceDetails> updatedDeviceDetailsList = new ArrayList<>();
        if(!deviceDetailsList.isEmpty()){
            List<AuditDetails> auditDetailsList = deviceDetailsList
                    .stream()
                    .map(deviceDetails -> {
                        DeviceDetails cloneDeviceDetails = GTMSCommonUtils.copyProperties(DeviceDetails.class, deviceDetails);
                        deviceDetails.setStatus(statusType);
                        String  auditMessage = "Device details updated successfully with " + statusType.name() + " status. ";
                        deviceDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
                        deviceDetails.setUpdatedTs(Timestamp.from(Instant.now()));
                        Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneDeviceDetails, deviceDetails);
                        return GTMSCommonUtils.prepareAuditDetails(changeSet, deviceDetails.getId(), EventType.DEVICE, EventSubType.UPDATE, auditMessage);
                    }).toList();
            updatedDeviceDetailsList = deviceDetailsRepository.saveAll(deviceDetailsList);
            auditDetailsRepository.saveAll(auditDetailsList);
        }
        log.info("<-- Device details updated by {}, audited successfully.....!", statusType.name());

        BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(
                updatedDeviceDetailsList,
                serialNumbersInfo.stream()
                        .filter(info -> StringUtils.isNotBlank(info.getFailedReason()))
                        .toList()
        );
        log.info("<-- DeviceMngService blockOrUnBlockBulkDevices()");
        return prepareDeviceResponse(request.getApiInContext(), "Device details updated successfully with " + statusType.name() + " status.", bulkCommonResponse);
    }

    private boolean isValidateByDB(SerialNumbersInfo info, DeviceDetails deviceDetails, ApiInContext apiInContext, StatusType statusType) {
        try {
            checkAndValidateIfUserIsMerchant(deviceDetails.getMerchantId(), ApiInContext.builder().inputRefId("").build(), merchantDetailsRepository, messages);
        } catch (Exception e) {
            info.setFailedReason(e.getMessage());
            return false;
        }
        MerchantDetails merchantDetails = merchantDetailsRepository
                .findByIdAndIsDeleted(deviceDetails.getMerchantId(), false)
                .orElse(null);
        if (merchantDetails == null || !StatusType.ACTIVE.equals(merchantDetails.getStatus())) {
            info.setFailedReason(messages.get(MERCHANT_IS_INACTIVE));
            return false;
        }

        ScheduledDeviceResponse scheduledDeviceResponse = validateDeviceIsEligible(deviceDetails, apiInContext, "block");
        if(scheduledDeviceResponse != null){
            info.setFailedReason(scheduledDeviceResponse.getApiOutContext().getMessage());
            return false;
        }
        CompletableFuture.runAsync(() ->updateInTxnService(deviceDetails, statusType, merchantDetails.getMerchantGivenId(), apiInContext));
        updateInTxnService(deviceDetails, statusType, merchantDetails.getMerchantGivenId(), apiInContext);

        return true;
    }

    public void updateInTxnService(DeviceDetails deviceDetails, StatusType statusType, String mid, ApiInContext apiInContext) {
        DeviceTxnRequest actualTxnDevice = deviceMngServiceHelper.prepareTxnDevice(deviceDetails.getSerialNumber(), deviceDetails.getTerminalId(), apiInContext);
        actualTxnDevice.setMId(mid);
        if(statusType.equals(StatusType.BLOCK)) {
            actualTxnDevice.setStatus("B");
        } else {
            actualTxnDevice.setStatus("A");
        }
        try {
            ActualTxnObjectResponse dts = deviceMngServiceHelper.callApiToSendDeviceTxnRequest(actualTxnDevice, tnxDeviceCreateBaseUrl, "deviceUpdate");
            if(null != dts && !dts.getApiOutContext().getCode().equalsIgnoreCase(AppErrorConstants.SUCCESS_CODE)) {
                log.error("An exception while interacting txn service due to {}", messages.get(INA_TXN_SERVICE_IS_NOT_REACHABLE));
            }
        } catch (CommonValidationException exception){
            log.error("An exception occurred due to {}", exception.getMessage());
        }
    }

    public DeviceResponse getFcmAccessTokenAndSave(PushFcmAccessTokenRequest request) {
        String serialNo = request.getSerialNumber();
        log.info("--> Inside DeviceMngService getFcmAccessTokenAndSave() for device ");
        evaluate(request.getApiInContext());
        DeviceDetails device = deviceDetailsRepository.findBySerialNumberAndIsDeleted(serialNo, false);
        if (nonNull(device)) {
            checkAndValidateIfUserIsMerchant(device.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
            device.setFcmAccessToken(request.getFcmAccessToken());
            deviceDetailsRepository.save(device);
            log.info("<-- DeviceMngService fcm access token received and saved successfully");
            return prepareDeviceResponseForPos(request, device, messages);
        }
        throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
    }

    public BulkJobStatusResponse processBulkDeviceDeletion(CommonDeviceListRequest request) {
        evaluate(request.getApiInContext());
        int total = (request.getSerialNumbersInfo() != null) ? request.getSerialNumbersInfo().size() : 0;
        BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.DEVICE_DELETE, total);
        CompletableFuture.runAsync(
                () -> bulkDeviceDeletion(bulkJobStatus.getJobId(), request),
                new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext())
        );
        return bulkJobService.prepareBulkJobStatusResponse(bulkJobStatus, request.getApiInContext().getInputRefId(), "bulk device deletion job created.");
    }

    @SuppressWarnings({"java:S3776", "java:S135", "java:S1141"})
    public void bulkDeviceDeletion(String jobId, CommonDeviceListRequest request) {
        log.info("--> DeviceMngService bulkDeviceDeletion() for jobId: {}", jobId);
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

            CommonDeleteRequest commonDeleteRequest = new CommonDeleteRequest();
            commonDeleteRequest.setApiInContext(request.getApiInContext());
            commonDeleteRequest.setEventType(EventType.DEVICE);
            commonDeleteRequest.setEventSubType(EventSubType.DELETE);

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
                        checkAndValidateIfUserIsMerchant(deviceDetails.getMerchantId(),
                                request.getApiInContext(), merchantDetailsRepository, messages);

                        GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
                        gtmsCommonRequest.setId(deviceDetails.getId());
                        commonDeleteRequest.setGtmsCommonRequest(gtmsCommonRequest);

                        CommonResponse commonResponse = deleteDevice(commonDeleteRequest);
                        if (commonResponse.getApiOutContext().getMessage().equalsIgnoreCase("Success")) {
                            batchSuccess.add(info);
                        } else {
                            info.setFailedReason(commonResponse.getApiOutContext().getMessage());
                            batchFailed.add(info);
                        }
                    } catch (CommonValidationException ex) {
                        log.warn("Validation error deleting device {}: {}", info.getSerialNumber(), ex.getMessage());
                        info.setFailedReason(ex.getMessage());
                        batchFailed.add(info);
                    } catch (Exception ex) {
                        log.error("Unexpected error deleting device {}: {}", info.getSerialNumber(), ex.getMessage(), ex);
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
        } catch (Exception e) {
            log.error("Unexpected error in bulkDeviceDeletion for jobId {}: {}", jobId, e.getMessage(), e);
        } finally {
            log.info("<-- DeviceMngService bulkDeviceDeletion() finished for jobId: {}, success: {}, failed: {}",
                    jobId, successList.size(), failedList.size());
            BulkCommonResponse bulkCommonResponse = new BulkCommonResponse();
            bulkCommonResponse.setCreated(successList);
            bulkCommonResponse.setFailed(failedList);
            bulkJobService.markCompleted(jobId, bulkCommonResponse);
        }
    }

}
