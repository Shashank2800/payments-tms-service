package com.ina.gtms.model.maxdevicecountrequest;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.common.model.Request;
import com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.io.Serial;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DeleteDevicesRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9104443018813869175L;

    @NotNull(message = "Serial number info cannot be null or empty.")
    private transient List<SerialNumbersInfo> serialNumbersInfo;

}
