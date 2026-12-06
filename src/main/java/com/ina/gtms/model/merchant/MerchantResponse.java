package com.ina.gtms.model.merchant;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.common.model.CommonResponse;
import com.ina.gtms.model.common.PageDetails;
import lombok.Getter;
import lombok.Setter;
import java.io.Serial;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MerchantResponse extends CommonResponse {

    @Serial
    private static final long serialVersionUID = 9104449811941160805L;

    private transient Object outputData;

    private PageDetails pageDetails;
}
