package com.ina.gtms.model.maxrkicountrequest;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.common.model.CommonResponse;
import com.ina.gtms.model.common.PageDetails;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MaxRkiCountRequestResponse extends CommonResponse {

    @Serial
    private static final long serialVersionUID = 4355272585342679782L;

    private transient Object outputData;

    private PageDetails pageDetails;

}

