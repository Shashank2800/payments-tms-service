package com.ina.gtms.model.device;

import com.ina.common.model.CommonResponse;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

@Getter
@Setter
public class DeviceResponse extends CommonResponse {

    @Serial
    private static final long serialVersionUID = 9104449811941094805L;

    private transient Object outputData;
}
