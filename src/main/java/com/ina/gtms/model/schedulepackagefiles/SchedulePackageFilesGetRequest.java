package com.ina.gtms.model.schedulepackagefiles;

import com.ina.common.model.GTMSCommonRequest;
import com.ina.gtms.model.common.PaginationRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class SchedulePackageFilesGetRequest extends PaginationRequest {

    @Serial
    private static final long serialVersionUID = 9129143131231169175L;

    @Valid
    @NotNull(message = "GTMS common request cannot be null or empty.")
    private GTMSCommonRequest gtmsCommonRequest;

}
