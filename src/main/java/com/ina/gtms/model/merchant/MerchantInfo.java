package com.ina.gtms.model.merchant;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ina.gtms.enums.StatusType;
import jakarta.persistence.MappedSuperclass;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;
import java.io.Serializable;


@Data
@Builder
@Validated
@MappedSuperclass
@NoArgsConstructor
@AllArgsConstructor
public class MerchantInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9194443031231169175L;

    @Order(1)
    @NotBlank(message = "Name cannot be null or empty.")
    @Pattern(
            regexp = "^[a-zA-Z0-9._ -]+$",
            message = "Name can contain only letters, numbers, spaces, underscores, and hyphens."
    )
    private String name;

    @Order(2)
    @NotBlank(message = "Contact name cannot be null or empty.")
    private String contactName;

    @Order(3)
    @NotBlank(message = "Email cannot be null or empty.")
    @Email(message = "Please provide a valid email.")
    private String email;

    @Order(4)
    @Pattern(regexp = "^\\d{10}$", message = "Phone number must be 10 digits.")
    @NotBlank(message = "Phone number cannot be null or empty.")
    private String phone;

    @Order(5)
    @JsonIgnore
    private StatusType merchantStatus;

    @Order(6)
    @Pattern(regexp = "\\d{15}+", message = "Merchant given id must be exactly 15 digits.")
    @NotBlank(message = "Merchant given id cannot be null or empty.")
    private String merchantGivenId;

    @Order(7)
    @PositiveOrZero(message = "Max device count must be 0 or a positive number.")
    @Max(value = 99999999, message = "Max device count cannot exceed 8 digits.")
    @NotBlank(message = "Max device count cannot be null or empty.")
    private String maxDeviceCount;

    @Order(8)
    @PositiveOrZero(message = "Max Rki count must be 0 or a positive number.")
    @Max(value = 99999999, message = "Max Rki count cannot exceed 8 digits.")
    @NotBlank(message = "Max Rki count cannot be null or empty.")
    private String maxRkiCount;

    @Order(9)
    @NotBlank(message = "Is otp required cannot be null or empty.")
    @Pattern(regexp = "^(?i)(true|false)$", message = "Is otp required must be either 'true' or 'false'.")
    private String isOtpRequired;

}
