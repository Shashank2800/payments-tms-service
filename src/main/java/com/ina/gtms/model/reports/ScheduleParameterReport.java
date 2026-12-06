package com.ina.gtms.model.reports;

import com.ina.gtms.enums.ScheduleStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleParameterReport implements Serializable {

    @Serial
    private static final long serialVersionUID = 9139643031231187075L;

    private String serialNumber;

    private UUID deviceId;

    private String merchantName;

    private String storeName;

    private String modelName;

    private ScheduleStatus jobStatus;

    private String validFrom;

    private String validUpTo;

    private String errorMessage;

}
