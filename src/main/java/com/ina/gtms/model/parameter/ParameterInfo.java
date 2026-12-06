package com.ina.gtms.model.parameter;

import jakarta.persistence.MappedSuperclass;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class ParameterInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9109143135231187075L;

    @Order(1)
    @NotBlank(message = "Parameter info can not be null or empty.")
    private String parameterInformation;

    @Order(2)
    @NotNull(message = "Merchant id can not be null or empty.")
    @UUID
    private String merchantId;

}
