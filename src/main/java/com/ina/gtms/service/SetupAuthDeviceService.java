package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiInContext;
import com.ina.common.model.DeviceMetadata;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.model.authdevice.PosLoginResponse;
import com.ina.gtms.model.authdevice.SetupAuthDeviceRequest;
import com.ina.gtms.model.authdevice.UserLoginRequest;
import com.ina.gtms.model.authdevice.UserMetaData;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.StoreDetailsRepository;
import com.ina.gtms.utils.GTMSCommonUtils;
import com.nimbusds.jose.util.Base64URL;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_DEVICE;
import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

@Service
public class SetupAuthDeviceService extends CommonValidator<SetupAuthDeviceRequest> {

    private final DeviceDetailsRepository deviceDetailsRepository;

    private final StoreDetailsRepository storeDetailsRepository;

    private final DeviceMngServiceHelper deviceHelper;

    private final JwtDecoder jwtDecoder;

    @Value("${keyAuth.login.pos}")
    private String posLoginUrl;

    public SetupAuthDeviceService(DeviceDetailsRepository deviceDetailsRepository, DeviceMngServiceHelper deviceHelper,
                                  InaPayMessages inaPayMessages, StoreDetailsRepository storeDetailsRepository, JwtDecoder jwtDecoder) {
        super(inaPayMessages);
        this.deviceDetailsRepository = deviceDetailsRepository;
        this.deviceHelper = deviceHelper;
        this.storeDetailsRepository = storeDetailsRepository;
        this.jwtDecoder = jwtDecoder;
    }

    public PosLoginResponse authDevice(SetupAuthDeviceRequest deviceRequest) {
        UserLoginRequest userLoginRequest = getUserLoginRequest(deviceRequest);

        PosLoginResponse tokenOriginalResponse = deviceHelper.callApiToFetchToken(userLoginRequest, posLoginUrl);
        String accessToken = tokenOriginalResponse.getTokenMetaData().getAccessToken();

        Jwt jwt = jwtDecoder.decode(accessToken);

        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(jwt));

        DeviceDetails device = validateAndFetchDevice(deviceRequest);
        Integer heartBeatTimeInterval = storeDetailsRepository.findByIdAndIsDeleted(device.getStoreId(), false)
                .map(com.ina.gtms.entity.StoreDetails::getHeartBeatTimeInterval)
                .orElse(1);

        String encodedToken = "";
        if (nonNull(accessToken) && !accessToken.isBlank()) {
            String sn = deviceRequest.getSerialNumber();
            String randomChar = "__";
            encodedToken = Base64URL.encode(accessToken + randomChar + sn).toString();

        }
        tokenOriginalResponse.getTokenMetaData().setAccessToken(encodedToken);
        tokenOriginalResponse.setHeartBeatTimeInterval(heartBeatTimeInterval);
        return tokenOriginalResponse;
    }

    private DeviceDetails validateAndFetchDevice(SetupAuthDeviceRequest deviceRequest) {
        DeviceDetails device = deviceDetailsRepository.findBySerialNumberAndIsDeleted(deviceRequest.getSerialNumber(), false);
        if (isNull(device)){
            throw new CommonValidationException(deviceRequest.getApiInContext().getInputRefId(),
                    INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
        }
        return device;
    }

    private UserLoginRequest getUserLoginRequest(SetupAuthDeviceRequest deviceRequest) {
        UserLoginRequest userLoginRequest = new UserLoginRequest();
        UserMetaData userMetaData = new UserMetaData();
        userMetaData.setUserId(deviceRequest.getUserId());
        userMetaData.setPassword(deviceRequest.getPassword());
        ApiInContext apiInContext = new ApiInContext();
        apiInContext.setInputRefId(deviceRequest.getApiInContext().getInputRefId());
        apiInContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());
        DeviceMetadata deviceMetadata = new DeviceMetadata();
        deviceMetadata.setDeviceId(deviceRequest.getSerialNumber());
        userLoginRequest.setUserMetaData(userMetaData);
        userLoginRequest.setApiInContext(apiInContext);
        userLoginRequest.setDeviceMetaData(deviceMetadata);
        return userLoginRequest;
    }

    @Override
    public void evaluate(SetupAuthDeviceRequest deviceRequest) throws CommonValidationException {
        validateAndFetchDevice(deviceRequest);
    }

}
