package com.ina.gtms.model.schedulepackagefiles;

import com.ina.common.model.GTMSCommonRequest;
import com.ina.common.model.Request;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.SchedulePackageFilesStatus;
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
import org.hibernate.validator.constraints.UUID;

import java.io.Serial;
import java.util.List;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class SchedulePackageFilesUpdateRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9109143131231169175L;

    @Valid
    @NotNull(message = "GTMS common request cannot be null or empty.")
    private GTMSCommonRequest gtmsCommonRequest;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "File type cannot be null or empty.")
    private FileType fileType;

    @NotBlank(message = "Valid from cannot be null or empty.")
    private String validFrom;

    @NotBlank(message = "Valid up to cannot be null or empty.")
    private String validUpTo;

    @NotNull(message = "Schedule package files status cannot be null or empty.")
    private SchedulePackageFilesStatus status;

    @NotNull(message = "Installation type cannot be null or empty.")
    @Enumerated(EnumType.STRING)
    private InstallationType installationType;

    @NotNull(message = "List of file urls cannot be null or empty.")
    private List<@UUID String> listOfFilesId;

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
            allowed = {"UPDATE", "RE_SCHEDULE"},
            message = "Event sub type must be UPDATE or RE_SCHEDULE."
    )
    private EventSubType eventSubType;

}
