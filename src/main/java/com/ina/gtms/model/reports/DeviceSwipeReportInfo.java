package com.ina.gtms.model.reports;

import jakarta.persistence.MappedSuperclass;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.ObjectUtils;

import java.io.Serial;
import java.io.Serializable;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@MappedSuperclass
public class DeviceSwipeReportInfo  implements Serializable {

    @Serial
    private static final long serialVersionUID = 9179143031231187075L;

    private String currentDeviceSerialNumber;
    private String swappedOutDeviceSerialNumber;
    private String currentDeviceTerminalId;
    private String swappedOutDeviceTerminalId;
    private UUID deviceId;
    private String swappedOn;

    public boolean hasAllNullFields() {
        return ObjectUtils.allNull(
                currentDeviceSerialNumber,
                swappedOutDeviceSerialNumber,
                currentDeviceTerminalId,
                swappedOutDeviceTerminalId,
                deviceId,
                swappedOn
                );
    }
}
