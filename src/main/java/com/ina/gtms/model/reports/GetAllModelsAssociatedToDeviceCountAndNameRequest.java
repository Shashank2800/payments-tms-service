package com.ina.gtms.model.reports;

import com.ina.gtms.model.common.PaginationRequest;
import lombok.Getter;
import lombok.Setter;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@Validated
public class GetAllModelsAssociatedToDeviceCountAndNameRequest extends PaginationRequest {

    @Serial
    private static final long serialVersionUID = 9147143111231169175L;
}
