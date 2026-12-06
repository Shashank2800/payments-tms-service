package com.ina.gtms.model.schedulerki;

import com.ina.gtms.enums.RKIActionType;
import com.ina.gtms.enums.ScheduleStatus;
import com.ina.gtms.enums.enumconstraint.ValidEnum;
import com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.validator.constraints.UUID;
import org.springframework.core.annotation.Order;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScheduledRKIInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9148143131231169175L;

    @Order(1)
    @NotBlank(message = "Merchant id should not be empty or null.")
    @UUID
    private String merchantId;

    @Order(2)
    @NotNull(message = "Store id should not be null or empty.")
    @UUID
    private String storeId;

    @Order(3)
    @NotNull(message = "Serial numbers info cannot be null or empty.")
    private transient List<SerialNumbersInfo> serialNumbersInfo;

    @Order(4)
    @Enumerated(EnumType.STRING)
    @NotNull(message = "Rki action type should not be null or empty.")
    @ValidEnum(
            enumClass = RKIActionType.class,
            allowed = {"INJECT","REVOKE","ROTATE"},
            message = "Rki action type must be INJECT, REVOKE, ROTATE."
    )
    private RKIActionType rkiActionType;

    @Order(5)
    @NotBlank(message = "Valid from should not be null or empty.")
    private String validFrom;

    @Order(6)
    @NotBlank(message = "Valid up to should not be null or empty.")
    private String validUpTo;

    @Order(7)
    @NotNull(message = "Schedule rki status should not be null or empty.")
    private ScheduleStatus status;

}
