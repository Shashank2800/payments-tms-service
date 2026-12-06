package com.ina.gtms.model.authdevice;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.common.model.CommonResponse;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Builder;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PosLoginResponse extends CommonResponse {
    private TokenMetaData tokenMetaData;
    private String sessionKeyId;
    private Integer heartBeatTimeInterval;
}
