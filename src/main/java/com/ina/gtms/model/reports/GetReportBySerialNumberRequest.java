package com.ina.gtms.model.reports;

import com.ina.gtms.model.common.PaginationRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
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
@Validated
public class GetReportBySerialNumberRequest extends PaginationRequest {

    @Serial
    private static final long serialVersionUID = 9147143111231169175L;

    @NotBlank(message = "Serial number cannot be null or empty.")
    @Pattern(regexp = "\\d+", message = "Serial number must contain only digits.")
    private String serialNumber;
}
