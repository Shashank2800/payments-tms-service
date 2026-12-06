package com.ina.gtms.model.schedule;

import com.ina.common.model.Request;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.enumconstraint.ValidEnum;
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
public class DeleteScheduledParameterRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9149143131231169175L;

    @Valid
    @NotNull(message = "ScheduledParameterIds cannot be null or empty.")
    private transient List<BulkIdsInfo> scheduledParameterIds;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Event type cannot be null or empty.")
    @ValidEnum(
            enumClass = EventType.class,
            allowed = {"SCHEDULE"},
            message = "Event type must be SCHEDULE."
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
