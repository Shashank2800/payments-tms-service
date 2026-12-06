package com.ina.gtms.model.schedulerki;

import com.ina.common.model.GTMSCommonRequest;
import com.ina.common.model.Request;
import com.ina.gtms.enums.*;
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
import lombok.Builder;

import java.io.Serial;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UpdateScheduledRkiRequest  extends Request {

    @Serial
    private static final long serialVersionUID = 9109143131231168175L;

    @Valid
    @NotNull(message = "GTMS common request cannot be null or empty.")
    private GTMSCommonRequest gtmsCommonRequest;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Rki action type should not be null or empty.")
    @ValidEnum(
            enumClass = EventType.class,
            allowed = {"INJECT","REVOKE","ROTATE"},
            message = "Rki action type must be INJECT, REVOKE, ROTATE."
    )
    private RKIActionType rkiActionType;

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
            allowed = {"SCHEDULERKIKEYS"},
            message = "Event type must be SCHEDULERKIKEYS."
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
