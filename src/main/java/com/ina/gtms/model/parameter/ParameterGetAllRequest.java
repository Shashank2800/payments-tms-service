package com.ina.gtms.model.parameter;

import com.ina.common.model.Request;
import lombok.Getter;
import lombok.Setter;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@Validated
public class ParameterGetAllRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9129943131231169175L;

}
