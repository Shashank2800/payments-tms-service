package com.ina.gtms.model.scheduledeviceactions;

import com.ina.common.model.Request;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.enumconstraint.ValidEnum;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Validated
public class ScheduleDeviceActionsCreateRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9149143131231169175L;

    @Valid
    @NotNull(message = "Schedule rki info cannot be null or empty.")
    private ScheduledDeviceActionsInfo scheduledDeviceActionsInfo;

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
            allowed = {"CREATE"},
            message = "Event sub type must be CREATE."
    )
    private EventSubType eventSubType;

}