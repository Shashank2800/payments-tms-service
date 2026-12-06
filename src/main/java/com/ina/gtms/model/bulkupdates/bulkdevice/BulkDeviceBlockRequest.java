package com.ina.gtms.model.bulkupdates.bulkdevice;

import com.ina.common.model.Request;
import com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BulkDeviceBlockRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9149143131031169175L;

    @NotNull(message = "Serial number info cannot be null or empty.")
    private transient List<SerialNumbersInfo> serialNumbersInfo;

    @NotBlank(message = "Is block cannot be null or empty.")
    @Pattern(regexp = "^(?i)(true|false)$", message = "Is block must be true or false.")
    @Valid
    private String isBlock;

}
