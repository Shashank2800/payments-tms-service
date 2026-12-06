package com.ina.gtms.model.scheduleconfigfiles;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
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
public class SerialNumbersInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9129140031231187076L;

    @NotBlank(message = "Serial number cannot be null or empty.")
    @Pattern(regexp = "\\d+", message = "Serial number must contain only digits.")
    private String serialNumber;

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private String failedReason;

}
