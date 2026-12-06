package com.ina.gtms.model.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.common.model.CommonResponse;
import lombok.Getter;
import lombok.Setter;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@Validated
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ModelResponse extends CommonResponse {

    @Serial
    private static final long serialVersionUID = 9104449811941094805L;

    private transient Object outputData;
}
