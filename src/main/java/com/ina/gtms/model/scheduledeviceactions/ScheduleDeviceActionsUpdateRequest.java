package com.ina.gtms.model.scheduledeviceactions;

import com.ina.common.model.GTMSCommonRequest;
import com.ina.common.model.Request;
import com.ina.gtms.enums.*;
import com.ina.gtms.enums.enumconstraint.ValidEnum;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.io.Serial;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ScheduleDeviceActionsUpdateRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9109143131231068175L;

    @Valid
    @NotNull(message = "GTMS common request cannot be null or empty.")
    private GTMSCommonRequest gtmsCommonRequest;

    @NotNull(message = "Device action should not be null or empty.")
    private DeviceAction deviceAction;

    @NotBlank(message = "Valid from cannot be null or empty.")
    private String validFrom;

    @NotBlank(message = "Valid up to cannot be null or empty.")
    private String validUpTo;

    @NotNull(message = "Schedule rki status should not be null or empty.")
    private ScheduleStatus status;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Event type cannot be null or empty.")
    @ValidEnum(
            enumClass = EventType.class,
            allowed = {"SCHEDULEDEVICEACTIONS"},
            message = "Event type must be SCHEDULEDEVICEACTIONS."
    )
    private EventType eventType;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Event sub type cannot be null or empty.")
    @ValidEnum(
            enumClass = EventSubType.class,
            allowed = {"UPDATE", "RE_SCHEDULE"},
            message = "Event sub type must be UPDATE or RE_SCHEDULE."
    )
    private EventSubType eventSubType;
}