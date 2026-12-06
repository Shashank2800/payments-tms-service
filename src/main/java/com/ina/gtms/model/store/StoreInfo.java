package com.ina.gtms.model.store;

import jakarta.persistence.MappedSuperclass;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.validation.annotation.Validated;
import org.hibernate.validator.constraints.UUID;

import java.io.Serial;
import java.io.Serializable;

@Data
@Builder
@Validated
@NoArgsConstructor
@AllArgsConstructor
@MappedSuperclass
public class StoreInfo  implements Serializable {

    @Serial
    private static final long serialVersionUID = 9109143131231187075L;

    @Order(1)
    @NotBlank(message = "Name cannot be null or empty.")
    private String name;

    @Order(2)
    @NotNull(message = "Merchant id cannot be null or empty.")
    @UUID
    private String merchantId;

    @Order(3)
    @NotBlank(message = "Merchant name cannot be null or empty.")
    private String merchantName;

    @Order(4)
    @NotBlank(message = "Contact name cannot be null or empty.")
    private String contactName;

    @Order(5)
    @NotBlank(message = "Contact email cannot be null or empty.")
    @Email(message = "Please provide a valid email.")
    private String contactEmail;

    @Order(6)
    @Pattern(regexp = "^\\d{10}$", message = "Contact phone number must be 10 digits.")
    @NotBlank(message = "Contact phone cannot be null or empty.")
    private String contactPhone;

    @Order(7)
    @NotBlank(message = "Area cannot be null or empty.")
    private String area;

    @Order(8)
    @Pattern(regexp = "\\d{6}", message = "Pin code must be exactly 6 digits.")
    @NotBlank(message = "Pin code cannot be null or empty.")
    private String pinCode;

    @Order(9)
    @NotBlank(message = "State cannot be null or empty.")
    private String state;

    @Order(10)
    @NotBlank(message = "Locality cannot be null or empty.")
    private String locality;

    @Order(12)
    @Pattern(regexp = "^\\d{2}$", message = "Heart beat time interval must be 2 digits.")
    @NotNull(message = "Heart beat time interval cannot be null or empty.")
    private String heartBeatTimeInterval;

    @Order(13)
    @PositiveOrZero(message = "Max device count must be 0 or a positive number.")
    @Max(value = 99999999, message = "Max device count cannot exceed 8 digits.")
    @NotBlank(message = "Max device count cannot be null or empty.")
    private String maxDeviceCount;

}
