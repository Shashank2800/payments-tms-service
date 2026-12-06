package com.ina.gtms.model.model;

import jakarta.persistence.MappedSuperclass;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;
import java.io.Serializable;

@Data
@Validated
@Builder
@MappedSuperclass
@NoArgsConstructor
@AllArgsConstructor
public class ModelInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9104443031231169165L;

    @Order(1)
    @NotBlank(message = "Model name cannot be null or empty.")
    String name;

    @Order(3)
    @NotBlank(message = "OEM cannot be null or empty.")
    String oem;

    @Order(2)
    @NotBlank(message = "Description cannot be null or empty.")
    String description;
}
