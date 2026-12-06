package com.ina.gtms.model.acquirertnx;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ina.common.model.CommonResponse;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ActualTxnObjectResponse extends CommonResponse {

    @JsonProperty("outputData")
    transient Object outputData;
}
