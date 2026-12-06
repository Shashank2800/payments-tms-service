package com.ina.gtms.model.acquirertnx;

import com.ina.common.model.GTMSCommonRequest;
import com.ina.common.model.Request;
import jakarta.validation.Valid;
import lombok.Getter;
import lombok.Setter;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@Validated
public class AcquirerTnxRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9141143031231169175L;

    @Valid
    private GTMSCommonRequest gtmsCommonRequest;

    @Valid
    private AcquirerTnXInfo acquirerTnXInfo;
}
