package com.ina.gtms.model.schedulerki;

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
import lombok.Builder;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Validated
public class CreateScheduledRkiRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9149143131231169175L;

    @Valid
    @NotNull(message = "Schedule rki info cannot be null or empty.")
    private ScheduledRKIInfo scheduledRKIInfo;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Event type cannot be null or empty.")
    @ValidEnum(
            enumClass = EventType.class,
            allowed = {"SCHEDULERKIKEYS"},
            message = "Event type must be SCHEDULERKIKEYS."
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
