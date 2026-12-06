package com.ina.gtms.model.bulkupdates.bulkmerchant;

import com.ina.common.model.CommonResponse;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

@Getter
@Setter
public class BulkMerchantResponse extends CommonResponse {

    @Serial
    private static final long serialVersionUID = 9199143031231187075L;
    private transient Object bulkMerchantResponseData;
}
