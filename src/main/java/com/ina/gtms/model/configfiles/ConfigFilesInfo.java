package com.ina.gtms.model.configfiles;

import jakarta.validation.constraints.NotBlank;
import lombok.*;
import org.springframework.core.annotation.Order;
import org.hibernate.validator.constraints.UUID;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ConfigFilesInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9194443031231169175L;

    @Order(1)
    @NotBlank(message = "Merchant id cannot be null or empty.")
    @UUID
    private String merchantId;

    @Order(2)
    @NotBlank(message = "Config info cannot be null or empty.")
    private String configInfo;

}
