package com.ina.gtms.model.parameter;

import com.ina.common.model.GTMSCommonRequest;
import com.ina.common.model.Request;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Validated
public class ParameterGetMerchantAssociatedParameterRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9129943131231169175L;

    @Valid
    private GTMSCommonRequest gtmsCommonRequest;

}
