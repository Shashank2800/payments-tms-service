package com.ina.gtms.model.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.common.model.ApiOutContext;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ValidationApiOutContext extends ApiOutContext {

    @Serial
    private static final long serialVersionUID = 1L;

    private List<FieldErrorInfo> errors;
}
