package com.ina.gtms.model.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.common.model.Request;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.enumconstraint.ValidEnum;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ModelCreateRequest extends Request{

    @Serial
    private static final long serialVersionUID = 9109143031531169175L;

    @Valid
    @NotNull(message = "Model info cannot be null or empty.")
    private ModelInfo modelInfo;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Event type cannot be null or empty.")
    @ValidEnum(
            enumClass = EventType.class,
            allowed = {"MODEL"},
            message = "Event type must be MODEL."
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
