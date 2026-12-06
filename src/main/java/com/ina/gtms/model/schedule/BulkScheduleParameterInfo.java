package com.ina.gtms.model.schedule;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class BulkScheduleParameterInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9129140031231187076L;

    @NotBlank(message = "Serial number cannot be null or empty.")
//    @Pattern(regexp = "\\d+", message = "SerialNumber must contain only digits.")
    private String serialNumber;

    @NotBlank(message = "Parameter info should not be null or empty.")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String parameterInfo;

    private String failedReason;

}
