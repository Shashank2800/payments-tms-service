package com.ina.gtms.model.schedulepackagefiles;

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

import java.io.Serial;
import java.util.List;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class SchedulePackageFilesDeleteRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9129143131231169175L;

    @Valid
    @NotNull(message = "SchedulePackageFilesIds cannot be null or empty.")
    private transient List<BulkIdsInfo> schedulePackageFilesIds;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Event type cannot be null or empty.")
    @ValidEnum(
            enumClass = EventType.class,
            allowed = {"SCHEDULEPACKAGEFILES"},
            message = "Event type must be SCHEDULEPACKAGEFILES."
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
