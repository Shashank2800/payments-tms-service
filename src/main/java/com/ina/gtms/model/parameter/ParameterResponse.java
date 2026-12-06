package com.ina.gtms.model.parameter;

import com.ina.common.model.CommonResponse;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

@Getter
@Setter
public class ParameterResponse extends CommonResponse {

    @Serial
    private static final long serialVersionUID = 9184449811941094805L;

    private transient Object outputData;
}
