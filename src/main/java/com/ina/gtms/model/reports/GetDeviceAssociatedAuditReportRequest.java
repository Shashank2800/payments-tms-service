package com.ina.gtms.model.reports;

import com.ina.common.model.GTMSCommonRequest;
import com.ina.gtms.model.common.PaginationRequest;
import jakarta.validation.Valid;
import lombok.*;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@Validated
public class GetDeviceAssociatedAuditReportRequest extends PaginationRequest {

    @Serial
    private static final long serialVersionUID = 9147143132231169175L;

    @Valid
    private GTMSCommonRequest gtmsCommonRequest;
}
