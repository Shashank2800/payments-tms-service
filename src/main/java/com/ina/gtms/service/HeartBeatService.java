package com.ina.gtms.service;

import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.HeartBeatDetails;
import com.ina.gtms.entity.ScheduleConfigFiles;
import com.ina.gtms.entity.ScheduledParameterDetails;
import com.ina.gtms.entity.SchedulePackageFiles;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.entity.ScheduleRkiKeys;
import com.ina.gtms.entity.ScheduleDeviceActions;
import com.ina.gtms.enums.ScheduleConfigFilesStatus;
import com.ina.gtms.enums.SchedulePackageFilesStatus;
import com.ina.gtms.enums.ScheduleStatus;
import com.ina.gtms.enums.StatusType;
import com.ina.gtms.enums.RKIActionType;
import com.ina.gtms.enums.DeviceAction;
import com.ina.gtms.model.heartbeat.HeartBeatInfo;
import com.ina.gtms.model.heartbeat.HeartBeatRequest;
import com.ina.gtms.model.heartbeat.HeartBeatResponse;
import com.ina.gtms.model.heartbeat.ResponseData;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.HeartBeatDetailsRepository;
import com.ina.gtms.repository.ScheduleConfigFilesRepository;
import com.ina.gtms.repository.SchedulePackageFilesRepository;
import com.ina.gtms.repository.ScheduledParameterDetailsRepository;
import com.ina.gtms.repository.ScheduleDeviceActionsRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.ScheduledRkiKeysRepository;
import com.ina.gtms.utils.GTMSCommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collections;
import java.util.Comparator;
import java.util.Optional;

import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.DEVICE_BLOCKED;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_DEVICE;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.MERCHANT_INACTIVE;
import static java.util.Objects.isNull;

@Slf4j
@Service
public class HeartBeatService extends CommonValidator<HeartBeatRequest> {

    private final HeartBeatDetailsRepository heartBeatDetailsRepository;

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final DeviceDetailsRepository deviceDetailsRepository;

    private final ScheduledParameterDetailsRepository scheduledParameterDetailsRepository;

    private final ScheduleConfigFilesRepository scheduleConfigFilesRepository;

    private final SchedulePackageFilesRepository schedulePackageFilesRepository;

    private final ScheduledRkiKeysRepository scheduledRkiKeysRepository;

    private final ScheduleDeviceActionsRepository scheduleDeviceActionsRepository;

    @Autowired
    protected HeartBeatService(InaPayMessages messages,
                               MerchantDetailsRepository merchantDetailsRepository,
                               DeviceDetailsRepository deviceDetailsRepository,
                               HeartBeatDetailsRepository heartBeatDetailsRepository,
                               ScheduledParameterDetailsRepository scheduledParameterDetails,
                               ScheduleConfigFilesRepository scheduleConfigFilesRepository,
                               SchedulePackageFilesRepository schedulePackageFilesRepository,
                               ScheduledRkiKeysRepository scheduledRkiKeysRepository, ScheduleDeviceActionsRepository scheduleDeviceActionsRepository) {
        super(messages);
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.heartBeatDetailsRepository = heartBeatDetailsRepository;
        this.deviceDetailsRepository = deviceDetailsRepository;
        this.scheduledParameterDetailsRepository = scheduledParameterDetails;
        this.scheduleConfigFilesRepository = scheduleConfigFilesRepository;
        this.schedulePackageFilesRepository = schedulePackageFilesRepository;
        this.scheduledRkiKeysRepository = scheduledRkiKeysRepository;
        this.scheduleDeviceActionsRepository = scheduleDeviceActionsRepository;
    }

    public HeartBeatResponse heartBeat(HeartBeatRequest request) {

        log.info("Initiated Heartbeat method.......!");

        evaluate(request);
        HeartBeatInfo heartBeatInfo = request.getHeartBeatInfo();

        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(heartBeatInfo.getSerialNumber(), false);
        if(isNull(deviceDetails))
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());

        Optional<MerchantDetails> merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(deviceDetails.getMerchantId(), false);
        if(merchantDetails.isPresent() && merchantDetails.get().getStatus().equals(StatusType.INACTIVE)) {
                throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                        MERCHANT_INACTIVE, messages.get(MERCHANT_INACTIVE), new Throwable());
        }

        if(deviceDetails.getStatus().equals(StatusType.BLOCK)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    DEVICE_BLOCKED, messages.get(DEVICE_BLOCKED), new Throwable());
        }
        HeartBeatDetails heartBeatDetails = buildHeartBeat(heartBeatInfo);

        ScheduledParameterDetails scheduledParameterDetails = scheduledParameterJobStatus(heartBeatInfo);
        ScheduleConfigFiles scheduleConfigFiles = scheduleConfigFilesJobStatus(heartBeatInfo);
        SchedulePackageFiles schedulePackageFiles = schedulePackageFilesJobStatus(heartBeatInfo);
        ScheduleRkiKeys scheduleRkiKeys = scheduledRkiJobStatus(heartBeatInfo);
        ScheduleDeviceActions scheduleDeviceActions = getScheduleDeviceActions(heartBeatInfo);
        HeartBeatDetails details = heartBeatDetailsRepository.save(heartBeatDetails);
        String message = "Heart Beat of (" + details.getSerialNumber() + ") noticed & stored successfully";
        log.info(message);

        HeartBeatResponse heartBeatResponse = new HeartBeatResponse();
        heartBeatResponse.setApiOutContext(getApiOutContext(request, message));
        heartBeatResponse.setResponseData(getResponseData(scheduledParameterDetails, scheduleConfigFiles, schedulePackageFiles, scheduleRkiKeys, scheduleDeviceActions));
        return heartBeatResponse;
    }

    private ScheduleDeviceActions getScheduleDeviceActions(HeartBeatInfo heartBeatInfo) {
        log.info("Started to fetch schedule device action job status....");
        ScheduleDeviceActions scheduleDeviceActions = scheduleDeviceActionsRepository.findBySerialNumberAndIsDeleted(heartBeatInfo.getSerialNumber(), false)
                .orElse(Collections.emptyList())
                .stream()
                .filter(deviceActions -> deviceActions.getStatus().equals(ScheduleStatus.ACTIVE))
                .filter(deviceActions -> GTMSCommonUtils.isCurrentDateBetween(deviceActions.getValidFrom(), deviceActions.getValidUpTo()))
                .min(Comparator.comparing(ScheduleDeviceActions::getUpdatedTs))
                .orElse(null);

        if(isNull(scheduleDeviceActions)) {
            ScheduleDeviceActions details = new ScheduleDeviceActions();
            details.setDeviceAction(DeviceAction.INACTIVE);
            return details;
        }
        log.info("Schedule device actions info : {}", scheduleDeviceActions);
        return scheduleDeviceActions;
    }

    private ApiOutContext getApiOutContext(HeartBeatRequest request, String message) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(request.getApiInContext().getInputRefId());
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());
        return apiOutContext;
    }

    private Object getResponseData(ScheduledParameterDetails scheduledParameterDetails,
                                   ScheduleConfigFiles scheduleConfigFiles,
                                   SchedulePackageFiles schedulePackageFiles,
                                   ScheduleRkiKeys scheduleRkiKeys,
                                   ScheduleDeviceActions scheduleDeviceActions){

        return ResponseData.builder()
                .scheduleStatus(scheduledParameterDetails.getStatus())
                .scheduleConfigFilesStatus(scheduleConfigFiles.getStatus())
                .schedulePackageFilesStatus(schedulePackageFiles.getStatus())
                .scheduleRkiActionType(scheduleRkiKeys.getRkiActionType())
                .scheduleDeviceAction(scheduleDeviceActions.getDeviceAction())
                .build();
    }

    private ScheduledParameterDetails scheduledParameterJobStatus(HeartBeatInfo heartBeatInfo) {
        log.info("Started to fetchScheduled parameter job status....");
        ScheduledParameterDetails scheduledParameterDetails = scheduledParameterDetailsRepository.findBySerialNumber(heartBeatInfo.getSerialNumber())
                .orElse(Collections.emptyList())
                .stream()
                .filter(param -> !param.getIsDeleted())
                .filter(param -> param.getStatus().equals(ScheduleStatus.ACTIVE))
                .filter(param -> GTMSCommonUtils.isCurrentDateBetween(param.getValidFrom(), param.getValidUpTo()))
                .min(Comparator.comparing(ScheduledParameterDetails::getUpdatedTs))
                .orElse(null);

        if(isNull(scheduledParameterDetails)) {
            ScheduledParameterDetails details = new ScheduledParameterDetails();
            details.setStatus(ScheduleStatus.INACTIVE);
            return details;
        }
        log.info("Scheduled parameter job info : {}", scheduledParameterDetails);
        return scheduledParameterDetails;
    }

    private ScheduleRkiKeys scheduledRkiJobStatus(HeartBeatInfo heartBeatInfo) {
        log.info("Started to fetchScheduled rki job status....");
        ScheduleRkiKeys scheduleRkiKeys = scheduledRkiKeysRepository.findBySerialNumberAndIsDeleted(heartBeatInfo.getSerialNumber(), false)
                .orElse(Collections.emptyList())
                .stream()
                .filter(rkiKeys -> rkiKeys.getStatus().equals(ScheduleStatus.ACTIVE))
                .filter(param -> GTMSCommonUtils.isCurrentDateBetween(param.getValidFrom(), param.getValidUpTo()))
                .min(Comparator.comparing(ScheduleRkiKeys::getUpdatedTs))
                .orElse(null);

        if(isNull(scheduleRkiKeys)) {
            ScheduleRkiKeys details = new ScheduleRkiKeys();
            details.setRkiActionType(RKIActionType.INACTIVE);
            return details;
        }
        log.info("Scheduled rki job info : {}", scheduleRkiKeys);
        return scheduleRkiKeys;
    }

    private ScheduleConfigFiles scheduleConfigFilesJobStatus(HeartBeatInfo heartBeatInfo) {
        log.info("Started to fetch ScheduleConfigFiles job status....");

        ScheduleConfigFiles scheduleConfigFiles = scheduleConfigFilesRepository
                .findBySerialNumberAndIsDeleted(heartBeatInfo.getSerialNumber(), Boolean.FALSE)
                .orElse(Collections.emptyList())
                .stream()
                .filter(files -> files.getStatus().equals(ScheduleConfigFilesStatus.ACTIVE))
                .filter(files -> GTMSCommonUtils.isCurrentDateBetween(files.getValidFrom(), files.getValidUpTo()))
                .min(Comparator.comparing(ScheduleConfigFiles::getUpdatedTs))
                .orElse(null);

        if(isNull(scheduleConfigFiles)) {
            ScheduleConfigFiles newScheduleConfigFiles = new ScheduleConfigFiles();
            newScheduleConfigFiles.setStatus(ScheduleConfigFilesStatus.INACTIVE);
            return newScheduleConfigFiles;
        }
        log.info("Scheduled config files job info : {}", scheduleConfigFiles);
        return scheduleConfigFiles;
    }

    private SchedulePackageFiles schedulePackageFilesJobStatus(HeartBeatInfo heartBeatInfo) {
        log.info("Started to fetch SchedulePackageFiles job status....");

        SchedulePackageFiles schedulePackageFiles = schedulePackageFilesRepository
                .findBySerialNumberAndIsDeleted(heartBeatInfo.getSerialNumber(), Boolean.FALSE)
                .orElse(Collections.emptyList())
                .stream()
                .filter(files -> files.getStatus().equals(SchedulePackageFilesStatus.ACTIVE))
                .filter(files -> GTMSCommonUtils.isCurrentDateBetween(files.getValidFrom(), files.getValidUpTo()))
                .min(Comparator.comparing(SchedulePackageFiles::getUpdatedTs))
                .orElse(null);

        if(isNull(schedulePackageFiles)) {
            SchedulePackageFiles newSchedulePackageFiles = new SchedulePackageFiles();
            newSchedulePackageFiles.setStatus(SchedulePackageFilesStatus.INACTIVE);
            return newSchedulePackageFiles;
        }
        log.info("Scheduled package files job info : {}", schedulePackageFiles);
        return schedulePackageFiles;
    }

    private HeartBeatDetails buildHeartBeat(HeartBeatInfo heartBeatInfo) {
        HeartBeatDetails prepareHeartBeatObj = GTMSCommonUtils
                .copyProperties(HeartBeatDetails.class, heartBeatInfo);
        prepareHeartBeatObj.setDeviceStatus(StatusType.ACTIVE);
        prepareHeartBeatObj.setCreatedTs(Timestamp.from(Instant.now()));
        prepareHeartBeatObj.setUpdatedTs(Timestamp.from(Instant.now()));
        prepareHeartBeatObj.setUpdatedBy(GTMSCommonUtils.getUserName());
        prepareHeartBeatObj.setCreatedBy(GTMSCommonUtils.getUserName());
        prepareHeartBeatObj.setIsDeleted(Boolean.FALSE);
        return prepareHeartBeatObj;
    }

    @Override
    public void evaluate(HeartBeatRequest heartBeatNewRequest) throws CommonValidationException {
        // Intentionally left blank
    }
}
