package com.ina.gtms.model.reports;

import com.ina.common.model.GTMSCommonRequest;
import com.ina.common.model.Request;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Builder;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Validated
@Builder
public class ReportRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9147143131231169175L;

    @Valid
    private GTMSCommonRequest gtmsCommonRequest;

    @Valid
    private ReportInfo reportInfo;
}
