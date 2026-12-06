package com.ina.gtms.model.scheduledeviceactions;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.common.model.CommonResponse;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.model.common.PageDetails;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

@Getter
@Setter
public class ScheduleDeviceActionsResponse extends CommonResponse {

    @Serial
    private static final long serialVersionUID = 9184449811991094805L;

    private transient Object outputData;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private transient BulkJobStatus bulkJobStatus;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private PageDetails pageDetails;
}