package com.ina.gtms.model.store;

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
public class GetMerchantAssociatedStoreRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9109143131231669175L;

    @Valid
    private GTMSCommonRequest gtmsCommonRequest;

}

