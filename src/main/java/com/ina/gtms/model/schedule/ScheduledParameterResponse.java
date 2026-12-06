package com.ina.gtms.model.schedule;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.common.model.CommonResponse;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.model.common.PageDetails;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

@Getter
@Setter
public class ScheduledParameterResponse extends CommonResponse {

    @Serial
    private static final long serialVersionUID = 9184449811941094805L;

    private transient Object outputData;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private transient BulkJobStatus bulkJobStatus;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private PageDetails pageDetails;
}
