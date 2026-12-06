package com.ina.gtms.model.schedule;

import com.ina.common.model.GTMSCommonRequest;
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
public class GetMerchantAssociatedScheduledParameterRequest extends PaginationRequest {

    @Serial
    private static final long serialVersionUID = 9149143131231169175L;

    @Valid
    private GTMSCommonRequest gtmsCommonRequest;

}
