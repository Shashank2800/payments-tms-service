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
import com.ina.gtms.model.acquirertnx.ActualTxnAcquirerRequest;
import com.ina.gtms.model.acquirertnx.ActualTxnObjectResponse;
import com.ina.gtms.model.authdevice.PosLoginResponse;
import com.ina.gtms.model.authdevice.UserLoginRequest;
import com.ina.gtms.model.bulkupdates.bulkdevice.BulkDeviceInfo;
import com.ina.gtms.model.bulkupdates.bulktxnacquirer.BulkTxnAcquirerInfo;
import com.ina.gtms.model.device.DeviceSwapRequest;
import com.ina.gtms.model.device.DeviceTxnRequest;
import com.ina.gtms.utils.GTMSCommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;

import java.util.Map;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.ina.gtms.constants.ApiConstants.AUTHORIZATION;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.DUPLICATE_DEVICE;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INA_TXN_SERVICE_IS_NOT_REACHABLE;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INA_TXN_TOO_LONG_TERMINAL_ID;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INA_TXN_TOO_LONG_SERIAL_NUMBER;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.DUPLICATE_ACQUIRER_NAME_OR_GIVEN_ID;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INA_KEY_AUTH_SERVICE_IS_NOT_REACHABLE;

@Slf4j
@Service
public class DeviceMngServiceHelper extends CommonValidator<DeviceTxnRequest> {

    private final HttpConnectionManager connectionManager;

    private final ObjectMapper objectMapper;

    @Autowired
    public DeviceMngServiceHelper(InaPayMessages messages, HttpConnectionManager connectionManager, ObjectMapper objectMapper) {
        super(messages);
        this.connectionManager = connectionManager;
        this.objectMapper = objectMapper;
    }

    public ActualTxnObjectResponse callApiToSendDeviceTxnRequest(DeviceTxnRequest request, String baseURl, String callingFrom) {
        Map<String,String> headers = new HashMap<>();
        headers.put(AUTHORIZATION, GTMSCommonUtils.extractBearerToken());
        Map<String,Object> map = null;
        String inputRefId = request.getApiInContext().getInputRefId();
        try {
            ClientService<DeviceTxnRequest, Object> clientService = new ClientService<>(
                    connectionManager, baseURl, "", "TXN", headers);
            log.info("request from TMS  : {}, and headers {}", request, headers);
            Object response = clientService.process(request, Object.class);
            map = objectMapper.convertValue(response,Map.class);
            return objectMapper.convertValue(map, ActualTxnObjectResponse.class);
        } catch(HttpClientErrorException httpClientErrorException) {
            log.error("error while interacting with TXN service : {}", httpClientErrorException.toString());
            if(callingFrom.equalsIgnoreCase("bulk")) {
                ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
                ApiOutContext apiOutContext = new ApiOutContext();
                apiOutContext.setCode(HttpStatus.BAD_REQUEST.name());
                apiOutContext.setStatus(HttpStatus.BAD_REQUEST.name());
                Pattern pattern = Pattern.compile("\"message\":\"([^\"]+)\"");
                Matcher matcher = pattern.matcher(httpClientErrorException.getMessage());
                if(matcher.find()) {
                    apiOutContext.setMessage(matcher.group(1));
                } else {
                    apiOutContext.setMessage(httpClientErrorException.getMessage());
                }
                actualTxnObjectResponse.setApiOutContext(apiOutContext);
                return actualTxnObjectResponse;
            }
            if(httpClientErrorException.getMessage().contains("1113")) {
                throw new CommonValidationException(inputRefId, DUPLICATE_DEVICE, messages.get(DUPLICATE_DEVICE), new Throwable());
            }
            throw new CommonValidationException(inputRefId, INA_TXN_SERVICE_IS_NOT_REACHABLE,
                    messages.get(INA_TXN_SERVICE_IS_NOT_REACHABLE), new Throwable());
        } catch (HttpServerErrorException.InternalServerError exception) {
            log.error(exception.getMessage());
            throw new CommonValidationException(inputRefId, INA_TXN_SERVICE_IS_NOT_REACHABLE,
                    messages.get(INA_TXN_SERVICE_IS_NOT_REACHABLE), new Throwable());
        } catch (Exception ex) {
            log.error(String.valueOf(ex));
            throw new CommonValidationException(inputRefId, INA_TXN_SERVICE_IS_NOT_REACHABLE,
                    messages.get(INA_TXN_SERVICE_IS_NOT_REACHABLE), new Throwable());
        }
    }

    public DeviceTxnRequest prepareTxnDevice(String serialNumber, String terminalId, ApiInContext apiInContext ) {
        apiInContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        DeviceMetadata deviceMetadata = new DeviceMetadata();
        deviceMetadata.setDeviceId(Long.toString(GTMSCommonUtils.getRandomNumber()));
        deviceTxnRequest.setTId(terminalId);
        deviceTxnRequest.setSerialId(serialNumber);
        deviceTxnRequest.setEnteredBy(GTMSCommonUtils.getUserName());
        deviceTxnRequest.setEntryDate(GTMSCommonUtils.getTimesAndZone());
        deviceTxnRequest.setUpdatedBy(GTMSCommonUtils.getUserName());
        deviceTxnRequest.setUpdatedDate(GTMSCommonUtils.getTimesAndZone());
        deviceTxnRequest.setDeviceMetadata(deviceMetadata);
        deviceTxnRequest.setApiInContext(apiInContext);
        validateTxnDevice(deviceTxnRequest);
        return deviceTxnRequest;
    }

    public DeviceTxnRequest prepareTxnDevice(DeviceSwapRequest request) {
        request.getApiInContext().setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        DeviceMetadata deviceMetadata = new DeviceMetadata();
        deviceMetadata.setDeviceId(Long.toString(GTMSCommonUtils.getRandomNumber()));
        deviceTxnRequest.setTId(request.getTerminalId());
        deviceTxnRequest.setSerialId(request.getSerialNumber());
        deviceTxnRequest.setEnteredBy(GTMSCommonUtils.getUserName());
        deviceTxnRequest.setEntryDate(GTMSCommonUtils.getTimesAndZone());
        deviceTxnRequest.setDeviceMetadata(deviceMetadata);
        deviceTxnRequest.setApiInContext(request.getApiInContext());
        validateTxnDevice(deviceTxnRequest);
        return deviceTxnRequest;
    }

    @Override
    public void evaluate(DeviceTxnRequest deviceTxnRequest) throws CommonValidationException {
        // Intentionally left blank
    }

    public ActualTxnAcquirerRequest prepareAcquirerTxnDeviceBulkUpload(BulkDeviceInfo bulkDeviceInfo) {

        ActualTxnAcquirerRequest acquirerRequest =
                GTMSCommonUtils.copyProperties(ActualTxnAcquirerRequest.class, bulkDeviceInfo);

        acquirerRequest.setDeviceMetadata(DeviceMetadata.builder()
                        .deviceId("123145261253")
                        .build());

        acquirerRequest.setApiInContext(ApiInContext.builder()
                        .inputRefId("2835248572")
                        .timeStamp(GTMSCommonUtils.getTimesAndZone())
                        .build());
        acquirerRequest.setPpId(Integer.parseInt(bulkDeviceInfo.getPpId()));
        acquirerRequest.setEnteredBy(GTMSCommonUtils.getUserName());
        acquirerRequest.setEntryDate(GTMSCommonUtils.getTimesAndZone());
        acquirerRequest.setUpdatedBy(GTMSCommonUtils.getUserName());
        acquirerRequest.setUpdatedDate(GTMSCommonUtils.getTimesAndZone());
        acquirerRequest.setStatus("A");

        return acquirerRequest;
    }

    public void validateTxnDevice(DeviceTxnRequest request) {
        String inputRefId = request.getApiInContext().getInputRefId();
        if(request.getSerialId().length() >= 33) { // as mentioned in TXN DB
            throw new CommonValidationException(inputRefId, INA_TXN_TOO_LONG_SERIAL_NUMBER,
                    messages.get(INA_TXN_TOO_LONG_SERIAL_NUMBER), new Throwable());
        }
        if(request.getTId().length() >= 17) { // as mentioned in TXN DB
            throw new CommonValidationException(inputRefId, INA_TXN_TOO_LONG_TERMINAL_ID,
                    messages.get(INA_TXN_TOO_LONG_TERMINAL_ID), new Throwable());
        }
    }


    public ActualTxnObjectResponse callApiToSendAcquirerRequest(ActualTxnAcquirerRequest request, String baseURl, String callingFrom) {
        Map<String,String> headers = new HashMap<>();
        headers.put(AUTHORIZATION, GTMSCommonUtils.extractBearerToken());

        Map<String,Object> map = null;
        try {
            ClientService<ActualTxnAcquirerRequest, Object> clientService = new ClientService<>(
                    connectionManager, baseURl, "", "v1", headers);
            log.info("callApiToSendAcquirerRequest request from TMS  : {}, and headers {}", request.toString(), headers);
            Object response = clientService.process(request, Object.class);
            map = objectMapper.convertValue(response,Map.class);
            log.info("response from Transaction service  : {}", map);
            return objectMapper.convertValue(map, ActualTxnObjectResponse.class);
        } catch(HttpClientErrorException httpClientErrorException) {
            log.error("callApiToSendAcquirerRequest error while interacting with TXN service {}", httpClientErrorException.toString());
            if(callingFrom.equalsIgnoreCase("bulk")) {
                BulkTxnAcquirerInfo bulkTxnAcquirerInfo = GTMSCommonUtils.copyProperties(BulkTxnAcquirerInfo.class, request);
                bulkTxnAcquirerInfo.setFailedReason("Invalid entry from txn service");

                return getActualTxnObjectResponse(request, bulkTxnAcquirerInfo);
            }
            if(httpClientErrorException.getMessage().contains("1113")) {
                throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                        DUPLICATE_ACQUIRER_NAME_OR_GIVEN_ID, messages.get(DUPLICATE_ACQUIRER_NAME_OR_GIVEN_ID), new Throwable());
            }
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INA_TXN_SERVICE_IS_NOT_REACHABLE, messages.get(INA_TXN_SERVICE_IS_NOT_REACHABLE), new Throwable());
        }
    }

    private ActualTxnObjectResponse getActualTxnObjectResponse(ActualTxnAcquirerRequest request, BulkTxnAcquirerInfo bulkTxnAcquirerInfo) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(messages.get(AppErrorConstants.SUCCESS_CODE));
        apiOutContext.setOutputRefId(request.getApiInContext().getInputRefId());
        apiOutContext.setCode(String.valueOf(HttpStatus.BAD_REQUEST.value()));
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        ActualTxnObjectResponse acquirerTnxResponse = new ActualTxnObjectResponse();
        acquirerTnxResponse.setOutputData(bulkTxnAcquirerInfo);
        acquirerTnxResponse.setApiOutContext(apiOutContext);
        return acquirerTnxResponse;
    }

    public PosLoginResponse callApiToFetchToken(UserLoginRequest request, String baseURl) {
        Map<String,String> headers = new HashMap<>();
        Map<String,Object> map;
        try {
            ClientService<UserLoginRequest, Object> clientService = new ClientService<>(
                    connectionManager, baseURl, "", "v1", headers);
            log.info("callApiToFetchLoginToken request from TMS  : {}, and headers {}", request.toString(), headers);
            Object response = clientService.process(request, Object.class);
            map = objectMapper.convertValue(response,Map.class);
            log.info("response from keyAuth service  : {}", map);
            return objectMapper.convertValue(map, PosLoginResponse.class);
        } catch(HttpClientErrorException httpClientErrorException) {
            log.error("callApiToFetchLoginToken error while interacting with KeyAuth service {}", httpClientErrorException.toString());
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INA_KEY_AUTH_SERVICE_IS_NOT_REACHABLE, messages.get(INA_KEY_AUTH_SERVICE_IS_NOT_REACHABLE), new Throwable());
        }
    }

}
