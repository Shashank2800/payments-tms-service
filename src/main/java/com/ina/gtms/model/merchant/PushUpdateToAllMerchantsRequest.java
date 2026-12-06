package com.ina.gtms.model.merchant;

import com.ina.common.model.Request;
import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PushUpdateToAllMerchantsRequest  extends Request {

    @Serial
    private static final long serialVersionUID = 9104443031231169175L;

    @NotBlank(message = "Subject cannot be null or empty.")
    private String subject;

    @NotBlank(message = "Body cannot be null or empty.")
    private String body;

    @NotBlank(message = "Valid from date time cannot be null or empty.")
    private String validFromDate;

    @NotBlank(message = "Valid up to date time cannot be null or empty.")
    private String validUpToDate;

}
