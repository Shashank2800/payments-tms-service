package com.ina.gtms.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ina.common.connector.ClientService;
import com.ina.common.connector.HttpConnectionManager;
import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiInContext;
import com.ina.common.model.ApiOutContext;
import com.ina.common.model.DeviceMetadata;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import com.ina.gtms.bulkjob.enums.BulkJobType;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.bulkjob.service.BulkJobService;
import com.ina.gtms.entity.AcquirerTnxDetails;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.model.acquirertnx.*;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.bulkupdates.BulkCommonResponse;
import com.ina.gtms.model.bulkupdates.bulktxnacquirer.BulkTxnAcquirerInfo;
import com.ina.gtms.model.bulkupdates.bulktxnacquirer.BulkTxnAcquirerRequest;
import com.ina.gtms.repository.AcquirerTnxDetailsRepository;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.utils.GTMSCommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.concurrent.DelegatingSecurityContextExecutor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;

import java.sql.Timestamp;
import java.time.Instant;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.ina.gtms.constants.ApiConstants.MERCHANT;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static com.ina.gtms.utils.GTMSCommonUtils.checkAndValidateIfUserIsMerchant;

@Slf4j
@Service
@Transactional
public class AcquirerTnxMngService extends CommonValidator<AcquirerTnxRequest> {

    private final AcquirerTnxDetailsRepository acquirerTnxDetailsRepository;

    private final AuditDetailsRepository auditDetailsRepository;

    private final HttpConnectionManager connectionManager;

    private final ObjectMapper objectMapper;

    private final DeviceDetailsRepository deviceDetailsRepository;

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final BulkJobService bulkJobService;

    @Qualifier("bulkExecutor")
    private final Executor bulkExecutor;

    @Value("${tnx.acquirer.create}")
    private String tnxCreateBaseUrl;

    @Value("${tnx.acquirer.update}")
    private String tnxUpdateBaseUrl;

    @Value("${tnx.acquirer.delete}")
    private String tnxDeleteBaseUrl;

    @Autowired
    protected AcquirerTnxMngService(InaPayMessages messages, AcquirerTnxDetailsRepository acquirerTnxDetailsRepository, AuditDetailsRepository auditDetailsRepository, HttpConnectionManager connectionManager, ObjectMapper objectMapper, DeviceDetailsRepository deviceDetailsRepository, MerchantDetailsRepository merchantDetailsRepository, BulkJobService bulkJobService, Executor bulkExecutor) {
        super(messages);
        this.acquirerTnxDetailsRepository = acquirerTnxDetailsRepository;
        this.auditDetailsRepository = auditDetailsRepository;
        this.connectionManager = connectionManager;
        this.objectMapper = objectMapper;
        this.deviceDetailsRepository = deviceDetailsRepository;
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.bulkJobService = bulkJobService;
        this.bulkExecutor = bulkExecutor;
    }

    public AcquirerTnxMngService(InaPayMessages messages, AcquirerTnxDetailsRepository acquirerTnxDetailsRepository, AuditDetailsRepository auditDetailsRepository, HttpConnectionManager connectionManager, ObjectMapper objectMapper, DeviceDetailsRepository deviceDetailsRepository, MerchantDetailsRepository merchantDetailsRepository) {
        this(messages, acquirerTnxDetailsRepository, auditDetailsRepository, connectionManager, objectMapper, deviceDetailsRepository, merchantDetailsRepository, null, null);
    }

    public AcquirerTnxResponse createAcquirer(AcquirerTnxCreateRequest request) {
        log.info("Started creation of acquirer...!");
        evaluate(request.getApiInContext());

        AcquirerTnXInfo acquirerTnXInfo = request.getAcquirerTnXInfo();

        String inputRefId = request.getApiInContext().getInputRefId();

        if (acquirerTnxDetailsRepository.existsByPpNameAndStatus(acquirerTnXInfo.getPpName(), "A")){
            throw new CommonValidationException(inputRefId, DUPLICATE_ACQUIRER_NAME,
                    messages.get(DUPLICATE_ACQUIRER_NAME), new Throwable());
        }
        if(acquirerTnxDetailsRepository.existsByPpIdAndStatus(Integer.parseInt(acquirerTnXInfo.getPpId()), "A")){
            throw new CommonValidationException(inputRefId, DUPLICATE_ACQUIRER_ID,
                    messages.get(DUPLICATE_ACQUIRER_ID), new Throwable());
        }

        // Preparing acquirer details.
        AcquirerTnxDetails acquirerTnxDetails = GTMSCommonUtils.copyProperties(AcquirerTnxDetails.class, acquirerTnXInfo);
        acquirerTnxDetails.setPpId(Integer.parseInt(acquirerTnXInfo.getPpId()));
        acquirerTnxDetails.setEnteredBy(GTMSCommonUtils.getUserName());
        acquirerTnxDetails.setEnteredDate(Timestamp.from(Instant.now()));
        acquirerTnxDetails.setStatus("A");
        acquirerTnxDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        acquirerTnxDetails.setUpdatedDate(Timestamp.from(Instant.now()));

        Changeset changeSet = GTMSCommonUtils.getChangeSet(acquirerTnxDetails);

        AcquirerTnxRequest acquirerTnxRequest = new AcquirerTnxRequest();
        acquirerTnxRequest.setApiInContext(request.getApiInContext());
        acquirerTnxRequest.setAcquirerTnXInfo(request.getAcquirerTnXInfo());

        ActualTxnAcquirerRequest acquirerRequest = prepareTXNRequest(acquirerTnxRequest, null);
        acquirerRequest.setStatus("A");
        ActualTxnObjectResponse acqRes;

        acqRes = callApiToSendAcquirerRequest(acquirerRequest, tnxCreateBaseUrl, connectionManager, objectMapper, "createAcquirer");

        if(null != acqRes && !acqRes.getApiOutContext().getCode().equalsIgnoreCase("201")) {
            throw new CommonValidationException(inputRefId, INA_TXN_SERVICE_IS_NOT_REACHABLE,
                    messages.get(INA_TXN_SERVICE_IS_NOT_REACHABLE), acqRes.getApiOutContext().toString(), new Throwable());
        }

        AcquirerTnxDetails tnxDetails = acquirerTnxDetailsRepository.save(acquirerTnxDetails);
        String message = "Acquirer added successfully";
        String auditMessage = "Acquirer created successfully";
        log.info(auditMessage);
        AuditDetails auditDetails = GTMSCommonUtils
                .prepareAuditDetails(changeSet, tnxDetails.getId(), EventType.ACQUIRER, EventSubType.CREATE, auditMessage);

        auditDetailsRepository.save(auditDetails);
        log.info("Audit details updated successfully for acquirer creation");
        return prepareAcquirerTnxResponse(inputRefId, message, tnxDetails);
    }

    private static AcquirerTnxResponse prepareAcquirerTnxResponse(String referenceId, String message, Object resInfo) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(referenceId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());
        AcquirerTnxResponse acquirerTnxResponse = new AcquirerTnxResponse();
        acquirerTnxResponse.setOutputData(resInfo);
        acquirerTnxResponse.setApiOutContext(apiOutContext);
        return acquirerTnxResponse;
    }

    private ActualTxnAcquirerRequest prepareTXNRequest(AcquirerTnxRequest request, AcquirerTnxDetails acquirerTnxDetails) {

        log.info("Preparing TXN request to create acquirer in txn");
        AcquirerTnXInfo acquirerTnXInfo = request.getAcquirerTnXInfo();
        ActualTxnAcquirerRequest acquirerRequest = GTMSCommonUtils.copyProperties(ActualTxnAcquirerRequest.class, acquirerTnXInfo);
        acquirerRequest.setPpId(Integer.parseInt(acquirerTnXInfo.getPpId()));
        acquirerRequest.setDeviceMetadata(
                DeviceMetadata
                        .builder()
                        .deviceId("123145261253")
                        .build()
        );
        if(acquirerTnxDetails != null) {
            acquirerRequest.setPpName(acquirerTnxDetails.getPpName());
            acquirerRequest.setPpId(acquirerTnxDetails.getPpId());
        }

        acquirerRequest.setApiInContext(request.getApiInContext());
        acquirerRequest.setEnteredBy(GTMSCommonUtils.getUserName());
        acquirerRequest.setEntryDate(GTMSCommonUtils.getTimesAndZone());
        acquirerRequest.setUpdatedBy(GTMSCommonUtils.getUserName());
        acquirerRequest.setUpdatedDate(GTMSCommonUtils.getTimesAndZone());
        return acquirerRequest;
    }

    public AcquirerTnxResponse getAcquirer(AcquirerTnxGetRequest request) {
        evaluate(request.getApiInContext());
        log.info("Get acquirer details for the acquirer id : {}", request.getGtmsCommonRequest().getId());
        UUID acquirerId = request.getGtmsCommonRequest().getId();
        String inputRefId = request.getApiInContext().getInputRefId();
        AcquirerTnxDetails acquirerTnxDetails = acquirerTnxDetailsRepository.findById(acquirerId)
                .orElseThrow(() -> new CommonValidationException(inputRefId,
                        INVALID_ACQUIRER_ID, messages.get(INVALID_ACQUIRER_ID), new Throwable()));
        if(acquirerTnxDetails.getStatus().equalsIgnoreCase("D")) {
            throw new CommonValidationException(inputRefId,
                    INVALID_ACQUIRER_ID, messages.get(INVALID_ACQUIRER_ID), new Throwable());
        }

        log.info("<-- AcquirerTnxMngService getAcquirer()");
        return prepareAcquirerTnxResponse(inputRefId, messages.get(AppErrorConstants.SUCCESS_CODE), acquirerTnxDetails);
    }

    public AcquirerTnxResponse deleteAcquirer(AcquirerTnxDeleteRequest request) {

        evaluate(request.getApiInContext());

        log.info("Acquirer to be deleted with id  : {}", request.getGtmsCommonRequest().getId());
        UUID acquirerId = request.getGtmsCommonRequest().getId();
        String inputRefId = request.getApiInContext().getInputRefId();

        AcquirerTnxDetails acquirerTnxDetails = acquirerTnxDetailsRepository.findById(acquirerId)
                .orElseThrow(() -> new CommonValidationException(inputRefId,
                        INVALID_ACQUIRER_ID, messages.get(INVALID_ACQUIRER_ID), new Throwable()));

        if(acquirerTnxDetails.getStatus().equalsIgnoreCase("D")) {
            throw new CommonValidationException(inputRefId,
                    INVALID_ACQUIRER_ID, messages.get(INVALID_ACQUIRER_ID), new Throwable());
        }
        checkUserIsEligible(acquirerTnxDetails, request.getApiInContext().getInputRefId());

        List<String> listOfSerialNumbers = new ArrayList<>();
        List<DeviceDetails> devicesWhichAreAssociatedWithGivenAcquirer = deviceDetailsRepository
                .findAllByIsDeletedFalse()
                .stream()
                .filter(deviceDetails -> {
                    if(deviceDetails.getAcquirerIds() != null && deviceDetails.getAcquirerIds().stream().toList().contains(acquirerId)){
                        listOfSerialNumbers.add(deviceDetails.getSerialNumber());
                        return true;
                    }
                    else {
                        return false;
                    }
                })
                .toList();

        if(!devicesWhichAreAssociatedWithGivenAcquirer.isEmpty()){
            throw new CommonValidationException(inputRefId,
                    ACQUIRER_CANNOT_BE_DELETED, messages.get(ACQUIRER_CANNOT_BE_DELETED), "Associated serial numbers : " + listOfSerialNumbers ,new Throwable());
        }

        AcquirerTnxDetails cloneAcquirerDetails = GTMSCommonUtils.copyProperties(AcquirerTnxDetails.class, acquirerTnxDetails);
        acquirerTnxDetails.setStatus("D");
        acquirerTnxDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        acquirerTnxDetails.setUpdatedDate(Timestamp.from(Instant.now()));

        Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneAcquirerDetails, acquirerTnxDetails);

        ActualTxnAcquirerRequest acquirerRequest = GTMSCommonUtils.copyProperties(ActualTxnAcquirerRequest.class, acquirerTnxDetails);
        acquirerRequest.setApiInContext(request.getApiInContext());
        ActualTxnObjectResponse acqRes = callApiToSendAcquirerRequest(acquirerRequest, tnxDeleteBaseUrl, connectionManager, objectMapper, "deleteAcquirer");
        if(null != acqRes && !acqRes.getApiOutContext().getCode().equalsIgnoreCase("201")) {
            throw new CommonValidationException(inputRefId,
                    INA_TXN_SERVICE_IS_NOT_REACHABLE, messages.get(INA_TXN_SERVICE_IS_NOT_REACHABLE), acqRes.getApiOutContext().toString(), new Throwable());
        }
        AcquirerTnxDetails tnxDetails = acquirerTnxDetailsRepository.save(acquirerTnxDetails);
        String message = "Acquirer deleted successfully";
        String auditMessage = "Acquirer deleted successfully";
        log.info(auditMessage);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, tnxDetails.getId(), EventType.ACQUIRER, EventSubType.DELETE, auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("Deleted acquirer info audited successfully.....!");
        return prepareAcquirerTnxResponse(inputRefId, message, null);
    }

    public ActualTxnAcquirerDeleteRequest prepareTxnDeleteRequest(ActualTxnAcquirerRequest acquirerRequest) {
        log.info("preparing a request object for the txn service to delete an acquirer");
        ActualTxnAcquirerDeleteRequest actualTxnAcquirerDeleteRequest = new ActualTxnAcquirerDeleteRequest();
        actualTxnAcquirerDeleteRequest.setApiInContext(
                ApiInContext
                        .builder()
                        .timeStamp(GTMSCommonUtils.getTimesAndZone())
                        .inputRefId("198284289374172")
                        .build()
        );
        actualTxnAcquirerDeleteRequest.setDeviceMetadata(
                DeviceMetadata
                        .builder()
                        .deviceId("1493428y428y4")
                        .build()
        );
        actualTxnAcquirerDeleteRequest.setPpName(acquirerRequest.getPpName());
        return actualTxnAcquirerDeleteRequest;
    }

    public AcquirerTnxResponse updateAcquirer(AcquirerTnxRequest request) {
        evaluate(request);
        log.info("Update acquirer info the acquirer id : {}", request.getGtmsCommonRequest().getId());
        UUID acquirerId = request.getGtmsCommonRequest().getId();
        AcquirerTnXInfo acquirerTnXInfo = request.getAcquirerTnXInfo();

        AcquirerTnxDetails acquirerTnxDetails = acquirerTnxDetailsRepository.findById(acquirerId)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_ACQUIRER_ID, messages.get(INVALID_ACQUIRER_ID), new Throwable()));

        if(acquirerTnxDetails.getStatus().equalsIgnoreCase("D")) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_ACQUIRER_ID, messages.get(INVALID_ACQUIRER_ID), new Throwable());
        }
        checkUserIsEligible(acquirerTnxDetails, request.getApiInContext().getInputRefId());
        validateUpdateAcquirerRequest(request, acquirerTnxDetails);

        AcquirerTnxDetails updatedAcquirerDetails = updateAcquirerData(acquirerTnxDetails, acquirerTnXInfo);
        Changeset changeSet = GTMSCommonUtils.getChangeSet(acquirerTnxDetails, updatedAcquirerDetails);
        ActualTxnAcquirerRequest acquirerRequest = prepareTXNRequest(request, acquirerTnxDetails);
        acquirerRequest.setStatus("A");

        ActualTxnObjectResponse acqRes = callApiToSendAcquirerRequest(acquirerRequest, tnxUpdateBaseUrl, connectionManager, objectMapper,"updateAcquirer");
        if(null != acqRes && !acqRes.getApiOutContext().getCode().equalsIgnoreCase("201")) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INA_TXN_SERVICE_IS_NOT_REACHABLE, messages.get(INA_TXN_SERVICE_IS_NOT_REACHABLE), acqRes.getApiOutContext().toString(), new Throwable());
        }

        AcquirerTnxDetails tnxDetails = acquirerTnxDetailsRepository.save(updatedAcquirerDetails);
        String message = "Acquirer Details updated successfully";
        String auditMessage = "Acquirer updated successfully";
        log.info(auditMessage);

        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, tnxDetails.getId(), EventType.ACQUIRER, EventSubType.UPDATE, auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("Updated acquirer info audited successfully.....!");

        return prepareAcquirerTnxResponse(request.getApiInContext().getInputRefId(), message, tnxDetails);
    }

    private void checkUserIsEligible(AcquirerTnxDetails acquirerTnxDetails, String inputRefId) {
        if(GTMSCommonUtils.getUserRoles().contains(MERCHANT) && !GTMSCommonUtils.getUserName().equals(acquirerTnxDetails.getEnteredBy())){
            throw new CommonValidationException(inputRefId, MERCHANT_NOT_ELIGIBLE_FOR_ACQUIRER,
                    messages.get(MERCHANT_NOT_ELIGIBLE_FOR_ACQUIRER), new Throwable());
        }
    }

    private void validateUpdateAcquirerRequest(AcquirerTnxRequest request, AcquirerTnxDetails acquirerTnxDetails) {
        if(!request.getAcquirerTnXInfo().getPpName().equalsIgnoreCase(acquirerTnxDetails.getPpName())){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    PP_NAME_NOT_MATCH, messages.get(PP_NAME_NOT_MATCH), new Throwable());
        }
        if (Integer.parseInt(request.getAcquirerTnXInfo().getPpId()) != acquirerTnxDetails.getPpId()) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    PP_ID_NOT_MATCH, messages.get(PP_ID_NOT_MATCH), new Throwable());
        }
    }

    private AcquirerTnxDetails updateAcquirerData(AcquirerTnxDetails acquirerTnxDetails, AcquirerTnXInfo acquirerTnXInfo) {

        log.info("Started updating acquirer info...!");
        AcquirerTnxDetails prepareAcquirerTxnDetails = GTMSCommonUtils.copyProperties(AcquirerTnxDetails.class, acquirerTnXInfo);
        prepareAcquirerTxnDetails.setId(acquirerTnxDetails.getId());
        prepareAcquirerTxnDetails.setPpId(acquirerTnxDetails.getPpId());
        prepareAcquirerTxnDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        prepareAcquirerTxnDetails.setUpdatedDate(Timestamp.from(Instant.now()));
        prepareAcquirerTxnDetails.setEnteredBy(acquirerTnxDetails.getEnteredBy());
        prepareAcquirerTxnDetails.setEnteredDate(acquirerTnxDetails.getEnteredDate());
        prepareAcquirerTxnDetails.setStatus(acquirerTnxDetails.getStatus());
        return prepareAcquirerTxnDetails;
    }

    public AcquirerTnxResponse getAllAcquirers(AcquirerTnxGetAllRequest request) {
        evaluate(request.getApiInContext());
        log.info("Started fetching all acquirer details.....!");
        List<AcquirerTnxDetails> acquirerTnxDetailsList = acquirerTnxDetailsRepository.findAll()
                .stream()
                .filter(details -> !details.getStatus().equalsIgnoreCase("D"))
                .sorted(Comparator.comparing(AcquirerTnxDetails::getUpdatedDate))
                .toList()
                .reversed();
        log.info("Acquirer details fetched successfully....!");
        return prepareAcquirerTnxResponse(request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE), acquirerTnxDetailsList);
    }

    @Override
    public void evaluate(AcquirerTnxRequest acquirerTnxRequest) throws CommonValidationException {
        //no validation for this service
    }

    @SuppressWarnings({"java:S3776"})
    protected ActualTxnObjectResponse callApiToSendAcquirerRequest(ActualTxnAcquirerRequest request, String baseURl, HttpConnectionManager connectionManager, ObjectMapper objectMapper, String callingFrom) {
        Map<String,String> headers = new HashMap<>();
        headers.put("Authorization", GTMSCommonUtils.extractBearerToken());

        Map<String,Object> map = null;
        try {
            if(!callingFrom.equals("deleteAcquirer")) {
                ClientService<ActualTxnAcquirerRequest, Object> clientService = new ClientService<>(
                        connectionManager, baseURl, "", "txn service", headers);
                log.info("request from TMS  : {}, and headers {} to create/update acquirer", request.toString(), headers);
                Object response = clientService.process(request, Object.class);
                map = objectMapper.convertValue(response,Map.class);
            }
            else{
                ClientService<ActualTxnAcquirerDeleteRequest, Object> clientService = new ClientService<>(
                        connectionManager, baseURl, "", "txn service", headers);
                log.info("request from TMS  : {}, and headers {} to delete an acquirer", request.toString(), headers);
                ActualTxnAcquirerDeleteRequest actualTxnAcquirerDeleteRequest = prepareTxnDeleteRequest(request);
                Object response = clientService.process(actualTxnAcquirerDeleteRequest, Object.class);
                map = objectMapper.convertValue(response,Map.class);
            }
            log.info("response from Transaction service  : {}", map);
            return objectMapper.convertValue(map, ActualTxnObjectResponse.class);
        } catch(HttpClientErrorException httpClientErrorException) {
            log.error("error while interacting with TXN service {}", httpClientErrorException.toString());
            String inputRefId = request.getApiInContext().getInputRefId();
            if(callingFrom.equalsIgnoreCase("bulk")) {
                BulkTxnAcquirerInfo bulkTxnAcquirerInfo =
                        GTMSCommonUtils.copyProperties(BulkTxnAcquirerInfo.class, request);

                Pattern pattern = Pattern.compile("\"message\":\"([^\"]+)\"");
                Matcher matcher = pattern.matcher(httpClientErrorException.getMessage());

                if(matcher.find()) {
                    bulkTxnAcquirerInfo.setFailedReason(matcher.group(1));
                } else {
                    bulkTxnAcquirerInfo.setFailedReason("Invalid entry from txn service");
                }

                ApiOutContext apiOutContext = new ApiOutContext();
                apiOutContext.setMessage(messages.get(AppErrorConstants.SUCCESS_CODE));
                apiOutContext.setOutputRefId(inputRefId);
                apiOutContext.setCode(String.valueOf(HttpStatus.BAD_REQUEST.value()));
                apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

                ActualTxnObjectResponse acquirerTnxResponse = new ActualTxnObjectResponse();
                acquirerTnxResponse.setOutputData(bulkTxnAcquirerInfo);
                acquirerTnxResponse.setApiOutContext(apiOutContext);

                return acquirerTnxResponse;
            }
            if(httpClientErrorException.getMessage().contains("1113")) {
                throw new CommonValidationException(inputRefId, DUPLICATE_ACQUIRER_NAME_OR_GIVEN_ID,
                        messages.get(DUPLICATE_ACQUIRER_NAME_OR_GIVEN_ID), new Throwable());
            }
            if(httpClientErrorException.getMessage().contains("1001")) {
                throw new CommonValidationException(inputRefId, INA_TXN_INVALID_VALID_ACQUIRER_ID,
                        messages.get(INA_TXN_INVALID_VALID_ACQUIRER_ID), new Throwable());
            }
            throw new CommonValidationException(inputRefId, httpClientErrorException.getMessage(),
                    INA_TXN_SERVICE_IS_NOT_REACHABLE, new Throwable());
        } catch (Exception exception) {
            log.error("General error while interacting with TXN service: {}", exception.getMessage(), exception);
            String inputRefId = request.getApiInContext() != null ? request.getApiInContext().getInputRefId() : "";
            if (callingFrom.equalsIgnoreCase("bulk")) {
                BulkTxnAcquirerInfo bulkTxnAcquirerInfo =
                        GTMSCommonUtils.copyProperties(BulkTxnAcquirerInfo.class, request);
                bulkTxnAcquirerInfo.setFailedReason("TXN service error: " + exception.getMessage());

                ApiOutContext apiOutContext = new ApiOutContext();
                apiOutContext.setMessage(messages.get(AppErrorConstants.SUCCESS_CODE));
                apiOutContext.setOutputRefId(inputRefId);
                apiOutContext.setCode(String.valueOf(HttpStatus.INTERNAL_SERVER_ERROR.value()));
                apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

                ActualTxnObjectResponse acquirerTnxResponse = new ActualTxnObjectResponse();
                acquirerTnxResponse.setOutputData(bulkTxnAcquirerInfo);
                acquirerTnxResponse.setApiOutContext(apiOutContext);

                return acquirerTnxResponse;
            }
            throw new CommonValidationException(inputRefId, exception.getMessage(),
                    INA_TXN_SERVICE_IS_NOT_REACHABLE, new Throwable());
        }
    }

    public AcquirerTnxResponse getDevicesAssociatedAcquirer(GetDeviceAssociatedAcquirerTxns request) {
        evaluate(request.getApiInContext());
        UUID deviceId = request.getGtmsCommonRequest().getId();
        log.info("Fetch device associated acquirer info for device id : {}", deviceId);

        String inputRefId = request.getApiInContext().getInputRefId();
        DeviceDetails deviceDetails = deviceDetailsRepository.findByIdAndIsDeleted(deviceId, false)
                .orElseThrow(
                        () -> new CommonValidationException(inputRefId, INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable()));

        checkAndValidateIfUserIsMerchant(deviceDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        List<UUID> acquirerIds = deviceDetails.getAcquirerIds();
        List<AcquirerTnxDetails> acquirerDetailsList = Collections.emptyList();

        if(CollectionUtils.isNotEmpty(acquirerIds)) {
            acquirerDetailsList = acquirerIds
                    .stream()
                    .flatMap(acquiredId ->
                            acquirerTnxDetailsRepository.findByIdAndStatus(acquiredId, "A").stream())
                    .sorted(Comparator.comparing(AcquirerTnxDetails::getUpdatedDate))
                    .toList()
                    .reversed();
        }
        log.info("Fetched all associated acquirers mapped to device id : {}", deviceId);
        return prepareAcquirerTnxResponse(inputRefId, messages.get(AppErrorConstants.SUCCESS_CODE), acquirerDetailsList);
    }

    public BulkJobStatusResponse processBulkAcquirerCreation(BulkTxnAcquirerRequest request) {
        BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.ACQUIRER, request.getBulkTxnAcquirerInfos().size());
        CompletableFuture.runAsync(
                () -> bulkAcquirerCreation(bulkJobStatus.getJobId(), request),
                new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext())
        );
        return bulkJobService.prepareBulkJobStatusResponse(bulkJobStatus, request.getApiInContext().getInputRefId(), "bulk acquirer creation job created.");
    }

    public void bulkAcquirerCreation(String jobId, BulkTxnAcquirerRequest request) {
        log.info("--> AcquirerTnxMngService bulkAcquirerCreation() for jobId: {}", jobId);
        List<AcquirerTnxDetails> createdAcquirers = new ArrayList<>();
        List<BulkTxnAcquirerInfo> failedList = new ArrayList<>();

        try {
            evaluate(request.getApiInContext());
            List<BulkTxnAcquirerInfo> bulkAcquirerInfoList = validateBulkAcquirerInfoList(request.getBulkTxnAcquirerInfos());

            List<BulkTxnAcquirerInfo> failedReasonExistedList = bulkAcquirerInfoList
                    .stream()
                    .filter(info -> StringUtils.isNotBlank(info.getFailedReason()))
                    .toList();

            Map<Boolean, List<BulkTxnAcquirerInfo>> acquirerDBValidation = bulkAcquirerInfoList
                    .stream()
                    .filter(info -> !StringUtils.isNotBlank(info.getFailedReason()))
                    .collect(Collectors.partitioningBy(acquirerInfo -> {
                                try {
                                    if (acquirerTnxDetailsRepository.existsByPpNameAndStatus(acquirerInfo.getPpName(), "A")) {
                                        acquirerInfo.setFailedReason("Acquirer name is already existed");
                                        return true;
                                    }
                                    if (acquirerTnxDetailsRepository.existsByPpIdAndStatus(Integer.parseInt(acquirerInfo.getPpId()), "A")) {
                                        acquirerInfo.setFailedReason("Acquirer id is already existed");
                                        return true;
                                    }
                                } catch (Exception e) {
                                    log.error("Error validating acquirer in DB for {}: {}", acquirerInfo.getPpName(), e.getMessage());
                                    acquirerInfo.setFailedReason("DB validation error: " + e.getMessage());
                                    return true;
                                }
                                return false;
                            }
                    ));

            List<BulkTxnAcquirerInfo> acquirersEligibleForInsert = acquirerDBValidation.get(false);
            List<BulkTxnAcquirerInfo> duplicateAcquirersInDB = acquirerDBValidation.get(true);

            failedList.addAll(duplicateAcquirersInDB);
            failedList.addAll(failedReasonExistedList);

            if (!failedList.isEmpty()) {
                bulkJobService.markFailed(jobId, failedList.size());
            }

            if (!acquirersEligibleForInsert.isEmpty()) {
                insertEligibleAcquirers(jobId, request, acquirersEligibleForInsert, failedList, createdAcquirers);
            }
        } catch (Exception e) {
            log.error("Unexpected error in bulkAcquirerCreation for jobId {}: {}", jobId, e.getMessage(), e);
        } finally {
            log.info("<-- AcquirerTnxMngService bulkAcquirerCreation() finished for jobId: {}, success: {}, failed: {}",
                    jobId, createdAcquirers.size(), failedList.size());
            BulkCommonResponse bulkCommonResponse = new BulkCommonResponse();
            bulkCommonResponse.setCreated(createdAcquirers);
            bulkCommonResponse.setFailed(failedList);
            bulkJobService.markCompleted(jobId, bulkCommonResponse);
        }
    }

    @SuppressWarnings({"java:S3776", "java:S1141"})
    private void insertEligibleAcquirers(String jobId, BulkTxnAcquirerRequest request, List<BulkTxnAcquirerInfo> acquirersEligibleForInsert, List<BulkTxnAcquirerInfo> failedList, List<AcquirerTnxDetails> createdAcquirers) {
        int batchSize = 25;
        for (int start = 0; start < acquirersEligibleForInsert.size(); start += batchSize) {
            int end = Math.min(start + batchSize, acquirersEligibleForInsert.size());
            List<BulkTxnAcquirerInfo> batchInfos = acquirersEligibleForInsert.subList(start, end);

            try {
                List<BulkTxnAcquirerInfo> batchFailedTxnList = new ArrayList<>();

                for (BulkTxnAcquirerInfo bulkInfo : batchInfos) {
                    try {
                        ActualTxnAcquirerRequest acquirerRequest = GTMSCommonUtils.copyProperties(ActualTxnAcquirerRequest.class, bulkInfo);
                        acquirerRequest.setPpId(Integer.parseInt(bulkInfo.getPpId()));
                        acquirerRequest.setDeviceMetadata(
                                DeviceMetadata.builder().deviceId("123145261253").build()
                        );
                        acquirerRequest.setApiInContext(request.getApiInContext());
                        acquirerRequest.setEnteredBy(GTMSCommonUtils.getUserName());
                        acquirerRequest.setEntryDate(GTMSCommonUtils.getTimesAndZone());
                        acquirerRequest.setUpdatedBy(GTMSCommonUtils.getUserName());
                        acquirerRequest.setUpdatedDate(GTMSCommonUtils.getTimesAndZone());
                        acquirerRequest.setStatus("A");

                        ActualTxnObjectResponse acqRes = callApiToSendAcquirerRequest(acquirerRequest, tnxCreateBaseUrl, connectionManager, objectMapper, "bulk");

                        if (acqRes != null && !acqRes.getApiOutContext().getCode().startsWith("2")) {
                            BulkTxnAcquirerInfo failedInfo = acqRes.getOutputData() != null
                                    ? GTMSCommonUtils.copyProperties(BulkTxnAcquirerInfo.class, acqRes.getOutputData())
                                    : bulkInfo;
                            if (StringUtils.isBlank(failedInfo.getFailedReason())) {
                                failedInfo.setFailedReason("TXN service error code: " + acqRes.getApiOutContext().getCode());
                            }
                            batchFailedTxnList.add(failedInfo);
                        }
                    } catch (Exception ex) {
                        log.error("Failed sending acquirer to TXN service for {}: {}", bulkInfo.getPpName(), ex.getMessage(), ex);
                        bulkInfo.setFailedReason("TXN call error: " + ex.getMessage());
                        batchFailedTxnList.add(bulkInfo);
                    }
                }

                Set<String> failedPpNames = batchFailedTxnList.stream()
                        .map(BulkTxnAcquirerInfo::getPpName)
                        .collect(Collectors.toSet());

                List<BulkTxnAcquirerInfo> successfulBatchInfos = batchInfos.stream()
                        .filter(info -> !failedPpNames.contains(info.getPpName()))
                        .toList();

                if (!batchFailedTxnList.isEmpty()) {
                    failedList.addAll(batchFailedTxnList);
                    bulkJobService.markFailed(jobId, batchFailedTxnList.size());
                }

                if (!successfulBatchInfos.isEmpty()) {
                    List<AcquirerTnxDetails> preparedBatch = successfulBatchInfos.stream()
                            .map(acquirerInfo -> {
                                AcquirerTnxDetails acquirerDetails = GTMSCommonUtils.copyProperties(AcquirerTnxDetails.class, acquirerInfo);
                                acquirerDetails.setPpId(Integer.parseInt(acquirerInfo.getPpId()));
                                acquirerDetails.setEnteredBy(GTMSCommonUtils.getUserName());
                                acquirerDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
                                acquirerDetails.setEnteredDate(Timestamp.from(Instant.now()));
                                acquirerDetails.setUpdatedDate(Timestamp.from(Instant.now()));
                                acquirerDetails.setStatus("A");
                                return acquirerDetails;
                            })
                            .toList();

                    List<AcquirerTnxDetails> savedBatch = acquirerTnxDetailsRepository.saveAll(preparedBatch);
                    createdAcquirers.addAll(savedBatch);
                    bulkJobService.markSuccess(jobId, savedBatch.size());

                    List<AuditDetails> batchAudits = new ArrayList<>();
                    for (AcquirerTnxDetails acquirerTnxDetails : savedBatch) {
                        String auditMessage = "Acquirer created successfully";
                        Changeset changeset = GTMSCommonUtils.getChangeSet(acquirerTnxDetails);
                        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(
                                changeset, acquirerTnxDetails.getId(), EventType.ACQUIRER, EventSubType.CREATE, auditMessage);
                        batchAudits.add(auditDetails);
                    }
                    if (!batchAudits.isEmpty()) {
                        try {
                            auditDetailsRepository.saveAll(batchAudits);
                        } catch (Exception auditEx) {
                            log.warn("Non-fatal: Failed to save batch acquirer audit details: {}", auditEx.getMessage(), auditEx);
                        }
                    }
                    log.info("Batch of {} acquirers created and audited successfully.", savedBatch.size());
                }
            } catch (Exception batchEx) {
                log.error("Exception in acquirer batch [{} to {}]: {}", start, end, batchEx.getMessage(), batchEx);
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

    private List<BulkTxnAcquirerInfo> validateBulkAcquirerInfoList(List<BulkTxnAcquirerInfo> bulkTxnAcquirerInfoList) {

        Set<String> seen = new HashSet<>();
        List<BulkTxnAcquirerInfo> filteredBulkTxnAcquirerInfoList = bulkTxnAcquirerInfoList
                .stream()
                .map(info -> {
                    info.setFailedReason("");
                    if( !seen.add(info.getRowNo())){
                        info.setFailedReason(info.getFailedReason() + "Duplicate row number in the given list ");
                    }
                    if( !seen.add(info.getPpName())){
                        info.setFailedReason(info.getFailedReason() + "Duplicate Acquirer name in the given list ");
                    }
                    if( !seen.add(String.valueOf(info.getPpId()))){
                        info.setFailedReason(info.getFailedReason() + "Duplicate Acquirer id in the given list ");
                    }
                    return info;
                })
                .toList();

        GTMSCommonUtils.applyConstraintValidations(filteredBulkTxnAcquirerInfoList, BulkTxnAcquirerInfo::setFailedReason);

        return bulkTxnAcquirerInfoList;
    }
}
