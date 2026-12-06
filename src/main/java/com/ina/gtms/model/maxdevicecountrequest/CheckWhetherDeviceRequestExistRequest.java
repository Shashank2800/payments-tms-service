package com.ina.gtms.model.maxdevicecountrequest;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.common.model.Request;
import com.ina.gtms.enums.ModuleType;
import com.ina.gtms.enums.enumconstraint.ValidEnum;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.*;
import org.hibernate.validator.constraints.UUID;

import java.io.Serial;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CheckWhetherDeviceRequestExistRequest extends Request {

    @Serial
    private static final long serialVersionUID = 1L;

    @UUID
    private String moduleId;

    @UUID
    private String merchantId;

    @Enumerated(EnumType.STRING)
    @ValidEnum(enumClass = ModuleType.class, allowed = { "MERCHANT",
            "STORE" }, message = "Module type must be MERCHANT, STORE.")
    private ModuleType moduleType;

    public String getModuleId() {
        if (moduleId != null && !moduleId.isBlank()) {
            return moduleId;
        }
        return merchantId;
    }

    public String getMerchantId() {
        if (merchantId != null && !merchantId.isBlank()) {
            return merchantId;
        }
        return moduleId;
    }

    public ModuleType getModuleType() {
        if (moduleType != null) {
            return moduleType;
        }
        return ModuleType.MERCHANT;
    }

}
