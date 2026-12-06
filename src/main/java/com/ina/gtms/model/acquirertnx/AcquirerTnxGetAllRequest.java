package com.ina.gtms.model.acquirertnx;

import com.ina.common.model.Request;
import lombok.Getter;
import lombok.Setter;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@Validated
public class AcquirerTnxGetAllRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9141143031231169175L;

}
