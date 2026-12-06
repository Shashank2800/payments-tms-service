package com.ina.gtms.model.schedulepackagefiles;

import com.ina.gtms.enums.SchedulePackageFilesStatus;
import com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Builder;
import org.hibernate.validator.constraints.UUID;
import org.springframework.core.annotation.Order;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SchedulePackageFilesInfo implements Serializable {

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
    @Enumerated(EnumType.STRING)
    @NotNull(message = "File type cannot be null or empty.")
    private FileType fileType;

    @Order(5)
    @NotNull(message = "List of file urls cannot be null or empty.")
    private List<@UUID String> listOfFilesId;

    @Order(6)
    @NotBlank(message = "Valid from cannot be null or empty.")
    private String validFrom;

    @Order(7)
    @NotBlank(message = "Valid up to cannot be null or empty.")
    private String validUpTo;

    @Order(8)
    @NotNull(message = "Schedule package files status cannot be null or empty.")
    private SchedulePackageFilesStatus status;

    @Order(8)
    @NotNull(message = "Installation type cannot be null or empty.")
    @Enumerated(EnumType.STRING)
    private InstallationType installationType;

}
