package com.ina.gtms.model.bulkupdates.bulkmerchant;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import jakarta.persistence.Transient;
import org.springframework.core.annotation.Order;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;
import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "name")
@Validated
public class BulkMerchantInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9194416301270754175L;

    @Order(1)
    @NotBlank(message = "Contact name cannot be null or empty.")
    private String contactName;

    @Order(2)
    @NotBlank(message = "Name cannot be null or empty.")
    @Pattern(
            regexp = "^[a-zA-Z0-9._ -]+$",
            message = "Name can contain only letters, numbers, spaces, underscores, and hyphens."
    )
    private String name;

    @Order(3)
    @NotBlank(message = "Phone cannot be null or empty.")
    private String phone;

    @Order(4)
    @NotBlank(message = "Email cannot be null or empty.")
    private String email;

    @Order(5)
    @Transient
    @Min(value = 0, message = "Row number must be a positive integer only.")
    @NotBlank(message = "Row number cannot be null or empty.")
    private String rowNo;

    @Order(6)
    private String failedReason;

    @Order(7)
    @NotBlank(message = "Merchant given id cannot be null or empty.")
    @Pattern(regexp = "\\d{15}+", message = "Merchant given id must be exactly 15 digits.")
    private String merchantGivenId;

    @Order(8)
    @PositiveOrZero(message = "Max device count must be 0 or a positive number.")
    @Max(value = 99999999, message = "Max device count cannot exceed 8 digits.")
    @NotBlank(message = "Max device count cannot be null or empty.")
    private String maxDeviceCount;

    @Order(9)
    @PositiveOrZero(message = "Max rki count must be 0 or a positive number.")
    @Max(value = 99999999, message = "Max rki count cannot exceed 8 digits.")
    @NotBlank(message = "Max rki count cannot be null or empty.")
    private String maxRkiCount;

    @Order(10)
    @NotBlank(message = "Is otp required cannot be null or empty.")
    @Pattern(regexp = "^(?i)(true|false)$", message = "Is otp required must be either 'true' or 'false'.")
    private String isOtpRequired;

}
