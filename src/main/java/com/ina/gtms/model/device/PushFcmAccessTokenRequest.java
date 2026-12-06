package com.ina.gtms.model.device;

import com.ina.common.model.Request;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class PushFcmAccessTokenRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9109143031231169175L;

    @NotBlank(message = "Serial number cannot be null or empty.")
    private String serialNumber;

    @NotBlank(message = "Fcm access token cannot be null or empty.")
    private String fcmAccessToken;

}
