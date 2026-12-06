package com.ina.gtms.model.acquirertnx;

import com.ina.common.model.CommonRequest;
import lombok.*;

@Data
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class ActualTxnAcquirerDeleteRequest extends CommonRequest {

    private String ppName;

}
