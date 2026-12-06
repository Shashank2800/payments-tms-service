package com.ina.gtms.model.model;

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
public class GetModelRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9114443031231169175L;

    @Valid
    private GTMSCommonRequest gtmsCommonRequest;
}
