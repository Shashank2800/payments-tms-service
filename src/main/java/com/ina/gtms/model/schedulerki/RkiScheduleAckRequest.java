package com.ina.gtms.model.schedulerki;

import com.ina.common.model.Request;
import com.ina.gtms.enums.*;
import com.ina.gtms.enums.enumconstraint.ValidEnum;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class RkiScheduleAckRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9109143131231169175L;

    @NotBlank(message = "Serial number cannot be null or empty.")
    private String serialNumber;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Rki action type cannot be null or empty.")
    @ValidEnum(
            enumClass = RKIActionType.class,
            allowed = {"INJECT","REVOKE","ROTATE"},
            message = "Rki action type must be INJECT, REVOKE, ROTATE."
    )
    private RKIActionType rkiActionType;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Status cannot be null or empty.")
    @ValidEnum(
            enumClass = ScheduleStatus.class,
            allowed = {"CREATED","PENDING","COMPLETED", "INPROGRESS", "FAILED","CANCELED", "ACTIVE", "INACTIVE"},
            message = "Status must be CREATED, PENDING, INPROGRESS, COMPLETED, CANCELED, ACTIVE, INACTIVE, FAILED."
    )
    private ScheduleStatus status;

    @NotBlank(message = "Rki acknowledgement cannot be null or empty.")
    private String rkiAcknowledgement;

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
            allowed = {"UPDATE"},
            message = "Event sub type must be UPDATE."
    )
    private EventSubType eventSubType;

    @NotBlank(message = "Is manual cannot be null or empty.")
    @Pattern(regexp = "^(?i)(true|false)$", message = "Is manual must be true or false.")
    @Valid
    private String isManual;

}
