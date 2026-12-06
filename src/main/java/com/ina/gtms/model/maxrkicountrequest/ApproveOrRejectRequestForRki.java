package com.ina.gtms.model.maxrkicountrequest;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.common.model.Request;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.*;
import org.hibernate.validator.constraints.UUID;

import java.io.Serial;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApproveOrRejectRequestForRki extends Request {

    @Serial
    private static final long serialVersionUID = 9104443031881868175L;

    @NotBlank(message = "Max rki count request id cannot be null or empty.")
    @UUID
    private String maxRkiCountRequestId;

    @NotBlank(message = "Is approved cannot be null or empty.")
    @Pattern(regexp = "^(?i)(true|false)$", message = "Is approved must be true or false.")
    @Valid
    private String isApproved;

    @NotBlank(message = "Acknowledgement cannot be null or empty.")
    private String acknowledgement;

}
