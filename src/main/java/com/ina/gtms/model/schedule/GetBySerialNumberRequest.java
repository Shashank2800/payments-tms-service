package com.ina.gtms.model.schedule;

import com.ina.common.model.Request;
import jakarta.validation.constraints.NotBlank;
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
public class GetBySerialNumberRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9149143131231169175L;

    @NotBlank(message = "Serial number cannot be null or empty.")
    private String serialNumber;

}
