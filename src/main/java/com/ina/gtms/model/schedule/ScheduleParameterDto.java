package com.ina.gtms.model.schedule;

import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
@Builder
public class ScheduleParameterDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 9148643131231169175L;

    private String parameterInfo;

    private Integer heartBeatInterval;
}
