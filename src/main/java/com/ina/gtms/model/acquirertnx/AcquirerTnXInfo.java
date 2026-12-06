package com.ina.gtms.model.acquirertnx;

import jakarta.persistence.MappedSuperclass;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.hibernate.validator.constraints.URL;
import org.springframework.core.annotation.Order;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;
import java.io.Serializable;

@Data
@SuperBuilder
@Validated
@NoArgsConstructor
@AllArgsConstructor
@MappedSuperclass
public class AcquirerTnXInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9109140631231187075L;

    @Order(1)
    @NotBlank(message = "Acquirer name cannot be null or empty.")
    private String ppName;

    @Order(2)
    @URL(message = "Acquirer base url must be a valid URL.")
    @NotBlank(message = "Acquirer base url cannot be null or empty.")
    private String ppBaseUrl;

    @Order(3)
    @NotBlank(message = "Acquirer id is required.")
    @Size(max = 8, message = "Acquirer id must not exceed 8 digits.")
    @Pattern(
            regexp = "^[1-9][0-9]*$",
            message = "Acquirer id must contain only digits and must be greater than zero."
    )
    private String ppId;

    @Order(4)
    @Size(max = 36, message = "Acquirer mm requester id must not exceed 36 digits.")
    @NotBlank(message = "Acquirer mm requester id cannot be null or empty.")
    private String ppMwRequesterId;

    @Order(5)
    @NotBlank(message = "Service data protocol cannot be null or empty.")
    private String serviceDataProtocol;

    @Order(6)
    @NotBlank(message = "Service auth type cannot be null or empty.")
    private String serviceAuthType;

    @Order(7)
    @NotNull(message = "Service auth enabled cannot be null or empty.")
    private Boolean serviceAuthEnabled;

    @Order(8)
    @NotBlank(message = "Connectivity type cannot be null or empty.")
    private String connectivityType;

    @Order(9)
    @Min(value = 0, message = "Pin transaction required must be positive.")
    @NotNull(message = "Pin transaction required cannot be null or empty.")
    private Integer pinTransRequired;

    @Order(10)
    @Min(value = 0, message = "Data enc required must be positive.")
    @NotNull(message = "Data enc required cannot be null or empty.")
    private Integer dataEncRequired;

    @Order(11)
    @Min(value = 0, message = "Mac check must be positive.")
    @NotNull(message = "Mac check cannot be null or empty.")
    private Integer macCheckRequired;

    @Order(12)
    @NotBlank(message = "Address cannot be null or empty.")
    private String address;

    @Order(13)
    @NotBlank(message = "City cannot be null or empty.")
    private String city;

    @Order(14)
    @NotBlank(message = "State cannot be null or empty.")
    private String state;

    @Order(15)
    @NotBlank(message = "Country cannot be null or empty.")
    private String country;

    @Order(16)
    @NotBlank(message = "Pin code cannot be null or empty.")
    @Pattern(regexp = "^\\d{6}$", message = "Pin code must be 6 digits.")
    private String pinCode;

}
