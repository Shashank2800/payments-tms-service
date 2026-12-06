package com.ina.gtms.model.weblogo;

import com.ina.common.model.Request;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import org.hibernate.validator.constraints.URL;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Validated
public class WebLogoAddRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9149193131231169175L;

    @URL(message = "Logo url must be a valid URL.")
    private String logoUrl;

    @NotBlank(message = "Header background cannot be null or empty.")
    private String headerBackground;

    @NotBlank(message = "Header text colour cannot be null or empty.")
    private String headerTextColour;

    @NotBlank(message = "Footer background cannot be null or empty.")
    private String footerBackground;

    @NotBlank(message = "Footer text colour cannot be null or empty.")
    private String footerTextColour;

}
