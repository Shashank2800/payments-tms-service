package com.ina.gtms.model.device;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ina.gtms.enums.StatusType;
import jakarta.persistence.MappedSuperclass;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.validation.annotation.Validated;
import org.hibernate.validator.constraints.UUID;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Data
@Builder
@Validated
@NoArgsConstructor
@AllArgsConstructor
@MappedSuperclass
public class DeviceInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9109143031231187075L;

    @Order(1)
    @NotBlank(message = "Serial number cannot be null or empty.")
    @Pattern(regexp = "\\d+", message = "Serial number must contain only digits.")
    private String serialNumber;

    @Order(2)
    @NotBlank(message = "Model name cannot be null or empty.")
    private String modelName;

    @Order(3)
    @NotBlank(message = "Model cannot be null or empty.")
    @UUID
    private String modelId;

    @JsonIgnore
    private String modelLogoUrl;

    @Order(4)
    @NotNull(message = "Status type cannot be null or empty.")
    private StatusType status;

    @Order(6)
    @NotBlank(message = "Merchant name cannot be null or empty.")
    private String merchantName;

    @Order(7)
    @NotBlank(message = "Merchant id cannot be null or empty.")
    @UUID
    private String merchantId;

    @Order(8)
    @NotBlank(message = "Store id cannot be null or empty.")
    @UUID
    private String storeId;

    @Order(9)
    @NotBlank(message = "Store name cannot be null or empty.")
    private String storeName;

    @Order(10)
    @NotEmpty(message = "Acquirer ids list cannot be null or empty.")
    private List<@NotNull(message = "Acquirer id cannot be null or empty.") @UUID String> acquirerIds;

    @Order(11)
    @NotBlank(message = "Terminal id cannot be null or empty.")
    @Pattern(regexp = "\\d{8}+", message = "Terminal id must contain exactly 8 digits.")
    private String terminalId;
}
