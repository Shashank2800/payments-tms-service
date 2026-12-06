package com.ina.gtms.model.acquirertnx;

import com.ina.common.model.CommonResponse;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

@Getter
@Setter
public class AcquirerTnxResponse extends CommonResponse {

    @Serial
    private static final long serialVersionUID = 9109183031231169175L;

    private transient Object outputData;
}