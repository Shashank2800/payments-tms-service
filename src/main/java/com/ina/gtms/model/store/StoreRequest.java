package com.ina.gtms.model.store;

import com.ina.common.model.GTMSCommonRequest;
import com.ina.common.model.Request;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.enumconstraint.ValidEnum;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.core.annotation.Order;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Validated
public class StoreRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9109143131231169175L;

    @Valid
    private GTMSCommonRequest gtmsCommonRequest;

    @NotBlank(message = "Contact name cannot be null or empty.")
    private String contactName;

    @NotBlank(message = "Contact email cannot be null or empty.")
    @Email(message = "Please provide a valid email.")
    private String contactEmail;

    @Pattern(regexp = "^\\d{10}$", message = "Contact phone number must be 10 digits.")
    @NotBlank(message = "Contact phone cannot be null or empty.")
    private String contactPhone;

    @NotBlank(message = "Area cannot be null or empty.")
    private String area;

    @Pattern(regexp = "\\d{6}", message = "Pin code must be exactly 6 digits.")
    @NotBlank(message = "Pin code cannot be null or empty.")
    private String pinCode;

    @NotBlank(message = "State cannot be null or empty.")
    private String state;

    @Order(10)
    @NotBlank(message = "Locality cannot be null or empty.")
    private String locality;

    @Pattern(regexp = "^\\d{2}$", message = "Heart beat time interval must be 2 digits.")
    @NotNull(message = "Heart beat time interval cannot be null or empty.")
    private String heartBeatTimeInterval;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Event type cannot be null or empty.")
    @ValidEnum(
            enumClass = EventType.class,
            allowed = {"STORE"},
            message = "Event type must be STORE."
    )
    private EventType eventType;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Event sub type cannot be null or empty.")
    @ValidEnum(
            enumClass = EventSubType.class,
            allowed = {"UPDATE"},
            message = "Event sub type must be UPDATE."
    )
    private EventSubType eventSubType;

}
