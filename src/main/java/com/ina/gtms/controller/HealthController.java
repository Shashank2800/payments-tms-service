package com.ina.gtms.controller;

import com.ina.common.model.ApiOutContext;
import com.ina.common.model.CommonResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ina.gtms.constants.ApiConstants.HEALTH_ENDPOINT;

@RestController
@RequestMapping(value = HEALTH_ENDPOINT)
@Slf4j
public class HealthController {

    @GetMapping
    public CommonResponse healthCheck() {
        CommonResponse commonResponse = new CommonResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage("Success");
        apiOutContext.setCode(String.valueOf(HttpStatus.OK.value()));
        commonResponse.setApiOutContext(apiOutContext);
        return commonResponse;
    }
}
