package com.ina.gtms.model.reports;

import com.ina.gtms.enums.StatusType;
import com.ina.gtms.enums.TerminalOnlineStatus;
import jakarta.persistence.MappedSuperclass;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.io.Serializable;
import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@MappedSuperclass
public class DeviceConnectionReportInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9109143031231187075L;

    private UUID id;

    private String serialNumber;

    private String modelName;

    private UUID modelId;

    private StatusType status;

    private String merchantName;

    private UUID merchantId;

    private UUID storeId;

    private String storeName;

    private List<UUID> acquirerIds;

    private String terminalId;

    private TerminalOnlineStatus onlineStatus;

    private Timestamp lastConnectedTime;
}
