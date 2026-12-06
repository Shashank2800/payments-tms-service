package com.ina.gtms.model.device;

import com.ina.common.model.GTMSCommonRequest;
import com.ina.common.model.Request;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.enumconstraint.ValidEnum;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@Validated
public class DeviceSwapRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9109143031231169175L;

    @Valid
    private GTMSCommonRequest gtmsCommonRequest;

    @NotBlank(message = "Serial number cannot be null or empty.")
    @Pattern(regexp = "\\d+", message = "SerialNumber must contain only digits.")
    private String serialNumber;

    @NotBlank(message = "Terminal id cannot be null or empty.")
    @Pattern(regexp = "\\d{8}+", message = "Terminal id must contain exactly 8 digits.")
    private String terminalId;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Event type cannot be null or empty.")
    @ValidEnum(
            enumClass = EventType.class,
            allowed = {"DEVICE"},
            message = "Event type must be DEVICE."
    )
    private EventType eventType;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Event sub type cannot be null or empty.")
    @ValidEnum(
            enumClass = EventSubType.class,
            allowed = {"SWAP"},
            message = "Event sub type must be SWAP."
    )
    private EventSubType eventSubType;

}
