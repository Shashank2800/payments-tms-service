package com.ina.gtms.model.merchant;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.common.model.Request;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.enumconstraint.ValidEnum;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.hibernate.validator.constraints.URL;

import java.io.Serial;

@Data
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MerchantCreateRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9104443031231169175L;

    @Valid
    private MerchantInfo merchantInfo;

    @URL(message = "Frontend base url must be valid url.")
    @NotBlank(message = "Frontend base url cannot be null or empty.")
    private String frontendBaseUrl;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Event type cannot be null or empty.")
    @ValidEnum(
            enumClass = EventType.class,
            allowed = {"MERCHANT"},
            message = "Event type must be MERCHANT."
    )
    private EventType eventType;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Event sub type cannot be null or empty.")
    @ValidEnum(
            enumClass = EventSubType.class,
            allowed = {"CREATE"},
            message = "Event sub type must be CREATE."
    )
    private EventSubType eventSubType;

}
