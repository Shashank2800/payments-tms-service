package com.ina.gtms.model.device;

import com.ina.common.model.Request;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@Validated
public class GetDevicePOSRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9109143031231169175L;

    @NotBlank(message = "Serial number cannot be null or empty.")
    private String serialNumber;

}
