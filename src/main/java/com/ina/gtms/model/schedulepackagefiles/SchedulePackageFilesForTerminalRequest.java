package com.ina.gtms.model.schedulepackagefiles;

import com.ina.common.model.Request;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class SchedulePackageFilesForTerminalRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9129143131231169175L;

    @NotBlank(message = "Serial number cannot be null or empty.")
    private String serialNumber;

}
