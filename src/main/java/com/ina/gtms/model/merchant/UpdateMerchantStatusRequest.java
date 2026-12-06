package com.ina.gtms.model.merchant;

import com.ina.common.model.GTMSCommonRequest;
import com.ina.common.model.Request;
import com.ina.gtms.enums.StatusType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.*;

import java.io.Serial;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UpdateMerchantStatusRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9104443031231169175L;

    @Valid
    private GTMSCommonRequest gtmsCommonRequest;

    @NotBlank(message = "Is active cannot be null or empty.")
    @Pattern(regexp = "^(?i)(true|false)$", message = "Is active must be true or false.")
    @Valid
    private String isActive;

    private StatusType status;

}
