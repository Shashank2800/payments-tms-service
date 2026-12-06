package com.ina.gtms.service;

import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.model.Request;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.entity.PosLogs;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.StatusType;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.poslogs.PosLogsCreateRequest;
import com.ina.gtms.model.poslogs.PosLogsGetBySerialNumberRequest;
import com.ina.gtms.model.poslogs.PosLogsResponse;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.PosLogsRepository;
import com.ina.gtms.utils.GTMSCommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static com.ina.gtms.utils.GTMSCommonUtils.checkAndValidateIfUserIsMerchant;
import static java.util.Objects.isNull;

@Slf4j
@Service
public class PosLogsService extends CommonValidator<Request> {

    private final PosLogsRepository posLogsRepository;

    private final DeviceDetailsRepository deviceDetailsRepository;

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final AuditDetailsRepository auditDetailsRepository;

    @Autowired
    public PosLogsService(InaPayMessages inaPayMessages, PosLogsRepository posLogsRepository, DeviceDetailsRepository deviceDetailsRepository, MerchantDetailsRepository merchantDetailsRepository, AuditDetailsRepository auditDetailsRepository) {
        super(inaPayMessages);
        this.posLogsRepository = posLogsRepository;
        this.deviceDetailsRepository = deviceDetailsRepository;
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.auditDetailsRepository = auditDetailsRepository;
    }

    public PosLogsResponse addPosLogs(PosLogsCreateRequest request) {
        evaluate(request.getApiInContext());
        log.info("---> Started add pos logs.....!");
        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(request.getSerialNumber(), Boolean.FALSE);
        if(isNull(deviceDetails)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
        }
        if(deviceDetails.getStatus().equals(StatusType.BLOCK)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    DEVICE_BLOCKED, messages.get(DEVICE_BLOCKED), new Throwable());
        }
        if(!deviceDetails.getTerminalId().equals(request.getTid())) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    TERMINAL_ID_NOT_MATCH, messages.get(TERMINAL_ID_NOT_MATCH), new Throwable());
        }
        MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(deviceDetails.getMerchantId(), Boolean.FALSE)
                .orElseThrow(()->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                MID_NOT_MATCH, messages.get(MID_NOT_MATCH), new Throwable()));
        if (!merchantDetails.getMerchantGivenId().equals(request.getMid())){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    MID_NOT_MATCH, messages.get(MID_NOT_MATCH), new Throwable());
        }

        PosLogs posLogsToSave = preparePosLogs(request);
        PosLogs posLogs = posLogsRepository.save(posLogsToSave);
        String auditMessage = "Pos logs are added successfully";
        log.info(auditMessage);
        Changeset changeSet = GTMSCommonUtils.getChangeSet(posLogs);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, posLogs.getId(), EventType.POSLOGS, EventSubType.CREATE, auditMessage);
        auditDetailsRepository.save(auditDetails);

        log.info("<-- Add Pos logs audited successfully.....!");
        return preparePosLogsResponse(null, request.getApiInContext().getInputRefId(), auditMessage);
    }

    public PosLogsResponse fetchPosLogsBySerialNumber(PosLogsGetBySerialNumberRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Started fetching all pos logs based on the serial number : {}", request.getSerialNumber());

        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(request.getSerialNumber(), Boolean.FALSE);
        if(isNull(deviceDetails)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
        }
        checkAndValidateIfUserIsMerchant(deviceDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);

        List<PosLogs> sortedPosLogsList = posLogsRepository.findBySerialNumberAndIsDeleted(request.getSerialNumber(), Boolean.FALSE)
                .orElse(Collections.emptyList())
                .stream()
                .sorted(Comparator.comparing(PosLogs::getUpdatedTs))
                .toList()
                .reversed();

        if(sortedPosLogsList.isEmpty()){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    POS_LOGS_NOT_FOUND, messages.get(POS_LOGS_NOT_FOUND), new Throwable());
        }
        log.info("<-- Fetched all pos logs based on the serial number successfully.....!");
        return preparePosLogsResponse(sortedPosLogsList, request.getApiInContext().getInputRefId(), "Serial number associated pos logs");
    }

    private PosLogsResponse preparePosLogsResponse(Object outputData, String inputRefId, String message) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setStatus("Success");
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        PosLogsResponse posLogsResponse = new PosLogsResponse();
        posLogsResponse.setApiOutContext(apiOutContext);
        if(outputData != null) {
            posLogsResponse.setOutputData(outputData);
        }
        return posLogsResponse;
    }

    private PosLogs preparePosLogs(PosLogsCreateRequest request) {
        return PosLogs
                .builder()
                .serialNumber(request.getSerialNumber())
                .tid(request.getTid())
                .mid(request.getMid())
                .logInformation(request.getLogInformation())
                .isDeleted(Boolean.FALSE)
                .createdBy(GTMSCommonUtils.getUserName())
                .updatedBy(GTMSCommonUtils.getUserName())
                .createdTs(Timestamp.from(Instant.now()))
                .updatedTs(Timestamp.from(Instant.now()))
                .build();
    }

    @Override
    public void evaluate(Request request) throws CommonValidationException {
        // Intentionally left blank
    }
}
