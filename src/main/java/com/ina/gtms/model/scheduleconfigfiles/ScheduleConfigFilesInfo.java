package com.ina.gtms.model.scheduleconfigfiles;

import com.ina.gtms.enums.ScheduleConfigFilesStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.springframework.core.annotation.Order;
import org.hibernate.validator.constraints.UUID;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ScheduleConfigFilesInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9148143131231169175L;

    @Order(1)
    @NotNull(message = "Merchant id cannot be null or empty.")
    @UUID
    private String merchantId;

    @Order(2)
    @NotNull(message = "Store id cannot be null or empty.")
    @UUID
    private String storeId;

    @Order(3)
    @NotNull(message = "Serial number info cannot be null or empty.")
    private transient List<SerialNumbersInfo> serialNumbersInfo;

    @Order(4)
    @NotBlank(message = "Schedule config files info cannot be null or empty.")
    private String scheduleConfigInfo;

    @Order(5)
    @NotBlank(message = "Valid from cannot be null or empty.")
    private String validFrom;

    @Order(6)
    @NotBlank(message = "Valid up to cannot be null or empty.")
    private String validUpTo;

    @Order(7)
    @NotNull(message = "Schedule config files status cannot be null or empty.")
    private ScheduleConfigFilesStatus status;

}
