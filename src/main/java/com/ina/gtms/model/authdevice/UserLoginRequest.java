package com.ina.gtms.model.authdevice;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.common.model.DeviceMetadata;
import com.ina.common.model.Request;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserLoginRequest extends Request {

    @NotNull(message = "User meta data cannot be null or empty.")
    @Valid
    private UserMetaData userMetaData;

    @NotNull(message = "Device meta data cannot be null.")
    @Valid
    private DeviceMetadata deviceMetaData;

}
