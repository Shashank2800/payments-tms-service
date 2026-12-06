package com.ina.gtms.bulkjob.model;

import com.ina.common.model.CommonResponse;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

@Setter
@Getter
public class BulkJobStatusResponse extends CommonResponse {

    @Serial
    private static final long serialVersionUID = 9199143031231187075L;

    private transient BulkJobStatus bulkJobStatus;

}

