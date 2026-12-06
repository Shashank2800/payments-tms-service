package com.ina.gtms.model.poslogs;

import com.ina.common.model.Request;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Builder;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Validated
public class PosLogsCreateRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9149143131231169175L;

    @NotBlank(message = "Serial number cannot be null or empty.")
//    @Pattern(regexp = "\\d+", message = "Serial number must contain only digits.")
    private String serialNumber;

    @NotBlank(message = "Terminal id cannot be null or empty.")
    @Pattern(regexp = "\\d+", message = "Terminal id must contain only digits.")
    private String tid;

    @Pattern(regexp = "\\d+", message = "Merchant given id must contain only digits.")
    @NotBlank(message = "Merchant given id cannot be null or empty.")
    private String mid;

    @NotBlank(message = "Log information cannot be null or empty.")
    private String logInformation;
}
