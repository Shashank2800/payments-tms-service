package com.ina.gtms.model.authdevice;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ina.common.model.Request;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@Validated
public class SetupAuthDeviceRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9114443031231169175L;

    @Valid
    @NotBlank(message = "Serial number cannot be null or empty.")
    private String serialNumber;

    @NotBlank(message = "User id cannot be null or empty.")
    @JsonProperty("userId")
    private String userId;

    @NotBlank(message = "Password cannot be null or empty.")
    @JsonProperty("password")
    private String password;

}
