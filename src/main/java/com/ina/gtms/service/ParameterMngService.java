package com.ina.gtms.service;

import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.entity.ParameterDetails;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.parameter.*;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.ParameterDetailsRepository;
import com.ina.gtms.repository.ScheduledParameterDetailsRepository;
import com.ina.gtms.utils.GTMSCommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_MERCHANT_ID;
import static com.ina.gtms.utils.GTMSCommonUtils.checkAndValidateIfUserIsMerchant;
import static com.ina.gtms.utils.GTMSCommonUtils.fetchMerchantDetailsIfUserIsMerchant;

@Slf4j
@Service
public class ParameterMngService extends CommonValidator<ParameterRequest> {

    private final ParameterDetailsRepository parameterDetailsRepository;

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final AuditDetailsRepository auditDetailsRepository;

    private final ScheduledParameterDetailsRepository scheduledParameterDetailsRepository;

    @Autowired
    protected ParameterMngService(InaPayMessages messages, ParameterDetailsRepository parameterDetailsRepository, MerchantDetailsRepository merchantDetailsRepository, AuditDetailsRepository auditDetailsRepository, ScheduledParameterDetailsRepository scheduledParameterDetailsRepository) {
        super(messages);
        this.parameterDetailsRepository = parameterDetailsRepository;
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.auditDetailsRepository = auditDetailsRepository;
        this.scheduledParameterDetailsRepository = scheduledParameterDetailsRepository;
    }

    @Override
    public void evaluate(ParameterRequest parameterRequest) throws CommonValidationException {
        // Intentionally left blank
    }

    public ParameterResponse parameterCreate(ParameterCreateRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ParameterMngService parameterCreate()");
        ParameterInfo parameterInfo = request.getParameterInfo();
        UUID merchantId = UUID.fromString(parameterInfo.getMerchantId());
        checkAndValidateIfUserIsMerchant(merchantId, request.getApiInContext(), merchantDetailsRepository, messages);
        merchantDetailsRepository.findByIdAndIsDeleted(merchantId,false)
                .orElseThrow(()->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                            INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));
        Boolean isExists = parameterDetailsRepository
                .existsByMerchantIdAndIsDeleted(merchantId, false);
        if (Boolean.TRUE.equals(isExists))
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    TMS_DUPLICATE_PARAMETER_INFO, messages.get(TMS_DUPLICATE_PARAMETER_INFO), new Throwable());

        ParameterDetails entity = prepareParameter(parameterInfo);
        ParameterDetails parameterDetails = parameterDetailsRepository.save(entity);
        String auditMessage = "Parameter Created Successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(parameterDetails);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, parameterDetails.getId(), request.getEventType(), request.getEventSubType(), auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("<-- ParameterMngService parameterCreate()");

        return prepareParameterResponse(parameterDetails, request.getApiInContext().getInputRefId(), auditMessage);
    }

    private ParameterResponse prepareParameterResponse(Object parameterDetails, String inputRefId, String message) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        ParameterResponse parameterResponse = new ParameterResponse();
        parameterResponse.setApiOutContext(apiOutContext);
        parameterResponse.setOutputData(parameterDetails);
        return parameterResponse;
    }

    private ParameterDetails prepareParameter(ParameterInfo parameterInfo) {
        ParameterDetails parameterDetails = new ParameterDetails();
        parameterDetails.setParameterInformation(parameterInfo.getParameterInformation());
        parameterDetails.setMerchantId(UUID.fromString(parameterInfo.getMerchantId()));
        parameterDetails.setCreatedBy(GTMSCommonUtils.getUserName());
        parameterDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        parameterDetails.setCreatedTs(Timestamp.from(Instant.now()));
        parameterDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        parameterDetails.setIsDeleted(Boolean.FALSE);
        return parameterDetails;
    }

    public ParameterResponse getParameter(ParameterGetRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ParameterMngService getParameter()");
        UUID parameterId = request.getGtmsCommonRequest().getId();
        ParameterDetails parameterDetails = parameterDetailsRepository.findByIdAndIsDeletedFalse(parameterId)
                .orElseThrow(() ->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_PARAMETER_ID, messages.get(INVALID_PARAMETER_ID), new Throwable()));
        checkAndValidateIfUserIsMerchant(parameterDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        log.info("<-- ParameterMngService getParameter()");

        return prepareParameterResponse(parameterDetails, request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    public ParameterResponse updateParameter(ParameterRequest request) {
        evaluate(request);
        log.info("--> Inside ParameterMngService updateParameter()");
        UUID parameterId = request.getGtmsCommonRequest().getId();

        ParameterDetails parameterDetails = parameterDetailsRepository.findByIdAndIsDeletedFalse(parameterId)
                .orElseThrow(() ->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_PARAMETER_ID, messages.get(INVALID_PARAMETER_ID), new Throwable()));
        checkAndValidateIfUserIsMerchant(parameterDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        ParameterDetails cloneParameterDetails = GTMSCommonUtils.copyProperties(ParameterDetails.class, parameterDetails);
        String input = GTMSCommonUtils.getChecksum(parameterDetails.getParameterInformation());
        String output = GTMSCommonUtils.getChecksum(request.getParameterInformation());

        String message;
        ParameterDetails details;
        if (!input.equals(output)) {
            parameterDetails.setParameterInformation(request.getParameterInformation());
            parameterDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
            parameterDetails.setUpdatedTs(Timestamp.from(Instant.now()));
            details = parameterDetailsRepository.save(parameterDetails);
            message = "Parameter Updated Successfully";
            Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneParameterDetails, parameterDetails);
            AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, parameterDetails.getId(), request.getEventType(), request.getEventSubType(), message);
            auditDetailsRepository.save(auditDetails);
            log.info("<-- ParameterMngService updateParameter()");

            return prepareParameterResponse(details, request.getApiInContext().getInputRefId(), message);
        } else {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    NO_CHANGE_IN_PARAMETER_INFO, messages.get(NO_CHANGE_IN_PARAMETER_INFO), new Throwable());
        }

    }

    public ParameterResponse deleteParameter(CommonDeleteRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ParameterMngService deleteParameter()");
        UUID parameterId = request.getGtmsCommonRequest().getId();
        ParameterDetails parameterDetails = parameterDetailsRepository.findByIdAndIsDeletedFalse(parameterId)
                .orElseThrow(() ->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_PARAMETER_ID, messages.get(INVALID_PARAMETER_ID), new Throwable()));
        checkAndValidateIfUserIsMerchant(parameterDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        boolean isNotEligibleToDelete = scheduledParameterDetailsRepository
                .existsByMerchantIdAndIsDeleted(parameterDetails.getMerchantId(), false);

        if(isNotEligibleToDelete){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    PARAMETERS_CANNOT_BE_DELETED, messages.get(PARAMETERS_CANNOT_BE_DELETED), new Throwable());
        }

        ParameterDetails cloneParameterDetails = GTMSCommonUtils.copyProperties(ParameterDetails.class, parameterDetails);
        parameterDetails.setIsDeleted(Boolean.TRUE);
        parameterDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        parameterDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        parameterDetailsRepository.save(parameterDetails);
        String message = "Parameter information (" + parameterDetails.getId() + ") Deleted Successfully";
        String auditMessage = "Parameter deleted successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneParameterDetails, parameterDetails);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, parameterDetails.getId(), request.getEventType(), request.getEventSubType(), auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("<-- ParameterMngService deleteParameter()");

        return prepareParameterResponse(null, request.getApiInContext().getInputRefId(), message);
    }

    public ParameterResponse getAllParameters(ParameterGetAllRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ParameterMngService getAllParameters()");
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);
        List<ParameterDetails> sortedParametersList = parameterDetailsRepository
                .findAllByIsDeletedFalse()
                .orElse(Collections.emptyList())
                .stream()
                .filter(configFiles -> fetchedMerchantDetails == null || configFiles.getMerchantId().equals(fetchedMerchantDetails.getId()))
                .sorted(Comparator.comparing(ParameterDetails::getUpdatedTs))
                .toList()
                .reversed();

        log.info("<-- ParameterMngService getAllParameters()");

        return prepareParameterResponse(sortedParametersList, request.getApiInContext().getInputRefId(), "All parameter(s)");
    }

    public ParameterResponse getParametersByMerchant(ParameterGetMerchantAssociatedParameterRequest request) {
        evaluate(request.getApiInContext());
        UUID merchantId = request.getGtmsCommonRequest().getId();
        checkAndValidateIfUserIsMerchant(merchantId, request.getApiInContext(), merchantDetailsRepository, messages);
        merchantDetailsRepository.findByIdAndIsDeleted(merchantId,false)
                .orElseThrow(()->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

        log.info("-->Inside ParameterMngService getParametersByMerchant");
        List<ParameterDetails> merchantParametersList = parameterDetailsRepository
                .findByMerchantId(merchantId)
                .orElse(Collections.emptyList())
                .stream()
                .filter(parameterDetails -> !parameterDetails.getIsDeleted())
                .sorted(Comparator.comparing(ParameterDetails::getUpdatedTs))
                .toList()
                .reversed();

        if (merchantParametersList.isEmpty()){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    MERCHANT_ASSOCIATED_PARAMETERS_NOT_FOUND, messages.get(MERCHANT_ASSOCIATED_PARAMETERS_NOT_FOUND), new Throwable());
        }

        log.info("<-- ParameterMngService getParametersByMerchant");

        return prepareParameterResponse(merchantParametersList, request.getApiInContext().getInputRefId(), "Merchant associated parameters");
    }
}
