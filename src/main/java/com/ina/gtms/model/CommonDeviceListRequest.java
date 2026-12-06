package com.ina.gtms.model;

import com.ina.common.model.Request;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.enumconstraint.ValidEnum;
import com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.io.Serial;
import java.util.List;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CommonDeviceListRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9109143131231189175L;

    @NotNull(message = "Serial number info cannot be null or empty.")
    private transient List<SerialNumbersInfo> serialNumbersInfo;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Event type cannot be null or empty.")
    @ValidEnum(
            enumClass = EventType.class,
            allowed = {"DEVICE"},
            message = "Event type must be DEVICE."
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
