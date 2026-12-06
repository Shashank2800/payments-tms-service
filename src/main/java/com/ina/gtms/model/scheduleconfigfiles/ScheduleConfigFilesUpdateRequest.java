package com.ina.gtms.model.scheduleconfigfiles;

import com.ina.common.model.GTMSCommonRequest;
import com.ina.common.model.Request;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.ScheduleConfigFilesStatus;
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

import java.io.Serial;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleConfigFilesUpdateRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9109143131231169175L;

    @Valid
    @NotNull(message = "GTMS common request cannot be null or empty.")
    private GTMSCommonRequest gtmsCommonRequest;

    @NotBlank(message = "Schedule config files info cannot be null or empty.")
    private String scheduleConfigInfo;

    @NotBlank(message = "Valid from cannot be null or empty.")
    private String validFrom;

    @NotBlank(message = "Valid up to cannot be null or empty.")
    private String validUpTo;

    @NotNull(message = "Schedule config files status cannot be null or empty.")
    private ScheduleConfigFilesStatus status;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Event type cannot be null or empty.")
    @ValidEnum(
            enumClass = EventType.class,
            allowed = {"SCHEDULECONFIGFILES"},
            message = "Event type must be SCHEDULECONFIGFILES."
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
