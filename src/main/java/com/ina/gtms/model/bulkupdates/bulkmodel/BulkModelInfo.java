package com.ina.gtms.model.bulkupdates.bulkmodel;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import jakarta.persistence.Transient;
import org.springframework.core.annotation.Order;

import java.io.Serial;
import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class BulkModelInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9109143031239187075L;

    @Order(1)
    @NotBlank(message = "Model name cannot be null or empty.")
    private String name;

    @Order(2)
    @NotBlank(message = "OEM cannot be null or empty.")
    private String oem;

    @Order(3)
    @NotBlank(message = "Description cannot be null or empty.")
    private String description;

    @Order(4)
    @Transient
    @Min(value = 0, message = "Row number must be a positive integer only.")
    @NotBlank(message = "Row number cannot be null or empty.")
    private String rowNo;

    @Order(5)
    private String failedReason;
}
