package com.ina.gtms.model.maxdevicecountrequest;

import com.ina.common.model.Request;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.enumconstraint.ValidEnum;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Builder;

import java.io.Serial;
import java.util.List;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateStoreMaxDeviceCountRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9109143131232289175L;

    @NotNull(message = "Bulk store ids list cannot be null or empty.")
    private transient List<@NotNull(message = "Bulk store ids cannot be null or empty.") BulkStoreIdsInfo> bulkStoreIdsInfoList;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Event type cannot be null or empty.")
    @ValidEnum(
            enumClass = EventType.class,
            allowed = {"STORE"},
            message = "Event type must be STORE."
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
