package com.ina.gtms.model.bulkupdates.bulktxnacquirer;

import com.ina.common.model.CommonResponse;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

@Getter
@Setter
public class BulkTxnAcquirerResponse extends CommonResponse {

    @Serial
    private static final long serialVersionUID = 9199113031231187075L;

    private transient Object bulkTxnAcquirerResponseData;
}
