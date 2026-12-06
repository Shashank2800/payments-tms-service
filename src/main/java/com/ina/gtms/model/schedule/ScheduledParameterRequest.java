package com.ina.gtms.model.schedule;

import com.ina.common.model.GTMSCommonRequest;
import com.ina.common.model.Request;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.ScheduleStatus;
import com.ina.gtms.enums.enumconstraint.ValidEnum;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Validated
public class ScheduledParameterRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9149143131231169175L;

    @Valid
    private GTMSCommonRequest gtmsCommonRequest;

    @NotBlank(message = "Parameter info should not be null or empty.")
    private String parameterInfo;

    @NotBlank(message = "Valid from cannot be null or empty.")
    private String validFrom;

    @NotBlank(message = "Valid up to cannot be null or empty.")
    private String validUpTo;

    @NotNull(message = "Schedule parameter status should not be null or empty.")
    private ScheduleStatus status;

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
            allowed = {"UPDATE", "RE_SCHEDULE"},
            message = "Event sub type must be UPDATE or RE_SCHEDULE."
    )
    private EventSubType eventSubType;

}
