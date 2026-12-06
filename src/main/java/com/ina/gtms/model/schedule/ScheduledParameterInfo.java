package com.ina.gtms.model.schedule;

import com.ina.gtms.enums.ScheduleStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.core.annotation.Order;
import org.springframework.validation.annotation.Validated;
import org.hibernate.validator.constraints.UUID;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Validated
public class ScheduledParameterInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9148143131231169175L;

    @Order(1)
    @NotBlank(message = "Merchant id should not be empty or null.")
    @UUID
    private String merchantId;

    @Order(2)
    @NotNull(message = "Serial number info cannot be null or empty.")
    private transient List<BulkScheduleParameterInfo> bulkScheduleParameterInfo;

    @Order(3)
    @NotBlank(message = "Valid from should not be null or empty.")
    private String validFrom;

    @Order(4)
    @NotBlank(message = "Valid up to should not be null or empty.")
    private String validUpTo;

    @Order(5)
    @NotBlank(message = "Task Type should not be null or empty.")
    private String taskType;

    @Order(6)
    @NotBlank(message = "Reference should not be null or empty.")
    private String reference;

    @Order(7)
    @NotNull(message = "Schedule parameter status should not be null or empty.")
    private ScheduleStatus status;

    @Order(8)
    @NotNull(message = "Store id should not be null or empty.")
    @UUID
    private String storeId;

}
