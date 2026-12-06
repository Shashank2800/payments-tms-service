package com.ina.gtms.model.reports;

import com.ina.gtms.model.common.PaginationRequest;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Validated
public class GetDeviceOverviewRequest extends PaginationRequest {

    @Serial
    private static final long serialVersionUID = 9147143111931169175L;

    @Valid
    private ReportInfo reportInfo;
}

