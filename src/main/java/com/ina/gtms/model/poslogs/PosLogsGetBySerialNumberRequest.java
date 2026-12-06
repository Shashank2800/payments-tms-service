package com.ina.gtms.model.poslogs;

import com.ina.common.model.Request;
import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Validated
public class PosLogsGetBySerialNumberRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9149143131231169175L;

    @NotBlank(message = "Serial number cannot be null or empty.")
//    @Pattern(regexp = "\\d+", message = "Serial number must contain only digits.")
    private String serialNumber;

}
