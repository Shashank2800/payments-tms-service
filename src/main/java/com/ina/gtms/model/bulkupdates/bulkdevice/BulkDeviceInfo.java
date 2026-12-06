package com.ina.gtms.model.bulkupdates.bulkdevice;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import jakarta.persistence.Transient;
import org.hibernate.validator.constraints.URL;
import org.springframework.core.annotation.Order;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;
import java.io.Serializable;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of ={"serialNumber", "modelName", "storeName", "merchantName"})
@Validated
public class BulkDeviceInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9122737728983187075L;

    @Order(1)
    @NotBlank(message = "Model name cannot be null or empty.")
    private String modelName;

    @Order(2)
    @NotBlank(message = "Model oem cannot be null or empty.")
    private String modelOem;

    @Order(3)
    @NotBlank(message = "Serial number cannot be null or empty.")
    @Pattern(regexp = "\\d+", message = "Serial number must contain only digits.")
    private String serialNumber;

    @Order(4)
    @NotBlank(message = "Store Name cannot be null or empty.")
    private String storeName;

    @Order(5)
    @NotBlank(message = "Merchant name cannot be null or empty.")
    private String merchantName;

    @Order(6)
    @NotBlank(message = "Merchant email cannot be null or empty.")
    @Email(message = "Please provide a valid merchant email.")
    private String merchantEmail;

    @Order(7)
    @NotBlank(message = "Merchant phone cannot be null or empty.")
    @Pattern(regexp = "^\\d{10}$", message = "Phone number must be 10 digits.")
    private String merchantPhone;

    @Order(8)
    @NotBlank(message = "Terminal id cannot be null or empty.")
    @Pattern(regexp = "\\d{8}+", message = "Terminal id must contain exactly 8 digits.")
    private String terminalId;

    @Order(9)
    @Min(value = 0, message = "Mac check must be positive.")
    @NotNull(message = "Mac check cannot be null or empty.")
    private int macCheckRequired;

    @Order(10)
    @Min(value = 0, message = "Data enc required must be positive.")
    @NotNull(message = "Data enc required cannot be null or empty.")
    private int dataEncRequired;

    @Order(11)
    @Transient
    @Min(value = 0, message = "Row number must be a positive integer only.")
    @NotBlank(message = "Row number cannot be null or empty.")
    private String rowNo;

    @Order(12)
    @JsonIgnore
    private UUID acquirerId;

    @Order(13)
    private String failedReason;

    @Order(14)
    @JsonIgnore
    private UUID merchantId;

    @Order(16)
    @JsonIgnore
    private UUID modelId;

    @JsonIgnore
    private String modelLogoUrl;

    @Order(17)
    @JsonIgnore
    private UUID storeId;

    @Order(18)
    @NotBlank(message = "Merchant given id cannot be null or empty.")
    @Pattern(regexp = "\\d{15}+", message = "Merchant given id must be exactly 15 digits.")
    private String merchantGivenId;

    @Order(19)
    @NotBlank(message = "Acquirer name cannot be null or empty.")
    private String ppName;

    @Order(20)
    @URL(message = "Acquirer base url must be a valid URL.")
    @NotBlank(message = "Acquirer base url cannot be null or empty.")
    private String ppBaseUrl;

    @Order(21)
    @Min(value = 0, message = "Acquirer id must be positive.")
    @Digits(integer = 15, fraction = 0, message = "Acquirer id must be a valid integer (up to 15 digits).")
    @NotBlank(message = "Acquirer id cannot be null or empty.")
    private String ppId;

    @Order(22)
    @NotBlank(message = "Acquirer mw requester id cannot be null or empty.")
    private String ppMwRequesterId;

    @Order(23)
    @NotBlank(message = "Service data protocol cannot be null or empty.")
    private String serviceDataProtocol;

    @Order(24)
    @NotBlank(message = "Service auth type cannot be null or empty.")
    private String serviceAuthType;

    @Order(25)
    @NotNull(message = "Service auth enabled cannot be null or empty.")
    private Boolean serviceAuthEnabled;

    @Order(26)
    @NotBlank(message = "Connectivity type cannot be null or empty.")
    private String connectivityType;

    @Order(27)
    @Min(value = 0, message = "Pin transaction required must be positive.")
    @NotNull(message = "Pin transaction required cannot be null or empty.")
    private int pinTransRequired;

    @Order(28)
    @PositiveOrZero(message = "Merchant max device count must be 0 or a positive number.")
    @Max(value = 99999999, message = "Merchant max device count cannot exceed 8 digits.")
    @NotBlank(message = "Merchant max device count cannot be null or empty.")
    private String merchantMaxDeviceCount;

    @Order(29)
    @PositiveOrZero(message = "Store max device count must be 0 or a positive number.")
    @Max(value = 99999999, message = "Store max device count cannot exceed 8 digits.")
    @NotBlank(message = "Store max device count cannot be null or empty.")
    private String storeMaxDeviceCount;

    @Order(30)
    @PositiveOrZero(message = "Merchant max Rki count must be 0 or a positive number.")
    @Max(value = 99999999, message = "Merchant max Rki count cannot exceed 8 digits.")
    @NotBlank(message = "Merchant max Rki count cannot be null or empty.")
    private String merchantMaxRkiCount;

}
