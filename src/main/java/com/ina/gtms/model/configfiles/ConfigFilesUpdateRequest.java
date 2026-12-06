package com.ina.gtms.model.configfiles;

import com.ina.common.model.GTMSCommonRequest;
import com.ina.common.model.Request;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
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
public class ConfigFilesUpdateRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9109143131231169175L;

    @Valid
    @NotNull(message = "GTMS common request cannot be null or empty.")
    private GTMSCommonRequest gtmsCommonRequest;

    @NotBlank(message = "Config info cannot be null or empty.")
    private String configInfo;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Event type cannot be null or empty.")
    @ValidEnum(
            enumClass = EventType.class,
            allowed = {"CONFIGFILES"},
            message = "Event type must be CONFIGFILES."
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

}
