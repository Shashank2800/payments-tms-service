package com.ina.gtms.model.reports;

import com.ina.common.model.Request;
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
public class GetSignalStrengthGraphRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9147143111231169175L;

    @Valid
    private ReportInfo reportInfo;
}
