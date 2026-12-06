package com.ina.gtms.model.maxrkicountrequest;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.common.model.Request;
import com.ina.gtms.enums.ModuleType;
import com.ina.gtms.enums.enumconstraint.ValidEnum;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.validator.constraints.UUID;

import java.io.Serial;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MaxRkiCountUpdateRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9104443031881168175L;

    @NotBlank(message = "Module id cannot be null or empty.")
    @UUID
    private String moduleId;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Module type cannot be null or empty.")
    @ValidEnum(
            enumClass = ModuleType.class,
            allowed = {"MERCHANT"},
            message = "Module type must be MERCHANT."
    )
    private ModuleType moduleType;

    @Min(value = 0, message = "Requested rki max count must be 0 or a positive number.")
    @Max(value = 99999999, message = "Requested rki max count cannot exceed 8 digits.")
    @NotBlank(message = "Requested rki max count cannot be null or empty.")
    private String requestedRkiMaxCount;

}
