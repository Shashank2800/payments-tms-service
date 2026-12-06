package com.ina.gtms.model.scheduledeviceactions;

import com.ina.common.model.Request;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.enumconstraint.ValidEnum;
import com.ina.gtms.model.schedule.BulkIdsInfo;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Validated
public class ScheduleDeviceActionsDeleteRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9149143131239169175L;

    @Valid
    @NotNull(message = "Scheduled device actions ids cannot be null or empty.")
    private transient List<BulkIdsInfo> scheduledDeviceActionsIds;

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
            allowed = {"DELETE"},
            message = "Event sub type must be DELETE."
    )
    private EventSubType eventSubType;

}
