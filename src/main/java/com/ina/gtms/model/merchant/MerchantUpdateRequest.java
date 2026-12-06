package com.ina.gtms.model.merchant;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ina.common.model.GTMSCommonRequest;
import com.ina.common.model.Request;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.StatusType;
import com.ina.gtms.enums.enumconstraint.ValidEnum;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

@Data
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MerchantUpdateRequest extends Request {

        @Serial
        private static final long serialVersionUID = 9104443031231169175L;

        @Valid
        private GTMSCommonRequest gtmsCommonRequest;

        @NotBlank(message = "Contact name cannot be null or empty.")
        private String contactName;

        @Pattern(regexp = "^\\d{10}$", message = "Phone number must be 10 digits.")
        @NotBlank(message = "Phone number cannot be null or empty.")
        private String phone;

        @JsonProperty("status")
        @JsonAlias({ "status", "merchantStatus" })
        private StatusType merchantStatus;

        @Pattern(regexp = "^(?i)(true|false)$", message = "Is otp required must be either 'true' or 'false'.")
        private String isOtpRequired;

        @Enumerated(EnumType.STRING)
        @NotNull(message = "Event type cannot be null or empty.")
        @ValidEnum(enumClass = EventType.class, allowed = { "MERCHANT" }, message = "EventType must be MERCHANT.")
        private EventType eventType;

        @Enumerated(EnumType.STRING)
        @NotNull(message = "Event sub type cannot be null or empty.")
        @ValidEnum(enumClass = EventSubType.class, allowed = { "UPDATE" }, message = "EventSubType must be UPDATE.")
        private EventSubType eventSubType;
}
