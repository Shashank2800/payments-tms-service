package com.ina.gtms.model.weblogo;

import com.ina.common.model.CommonResponse;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

@Getter
@Setter
public class WebLogoResponse extends CommonResponse {
    @Serial
    private static final long serialVersionUID = 9184449891941094805L;
    private transient Object outputData;
}
