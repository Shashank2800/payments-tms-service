package com.ina.gtms.model.heartbeat;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.common.model.CommonResponse;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HeartBeatResponse extends CommonResponse {

    @Serial
    private static final long serialVersionUID = -4355272585342679772L;

    private transient Object responseData;

}
