package com.ina.gtms.model.configfiles;

import com.ina.common.model.CommonResponse;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

@Setter
@Getter
public class ConfigFilesResponse extends CommonResponse {

    @Serial
    private static final long serialVersionUID = 9184449811941094805L;

    private transient Object outputData;

}
