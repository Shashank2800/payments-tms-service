package com.ina.gtms.model.merchant;

import com.ina.common.model.Request;
import lombok.Getter;
import lombok.Setter;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@Validated
public class MerchantGetAllRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9104443031231169175L;


}
