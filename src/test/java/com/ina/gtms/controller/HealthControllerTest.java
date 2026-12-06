package com.ina.gtms.controller;

import com.ina.common.health.service.HealthService;
import com.ina.common.model.ApiOutContext;
import com.ina.common.model.CommonResponse;
import com.ina.gtms.constants.GTMSCommonTestUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class HealthControllerTest {

    @Mock
    private HealthService healthService;

    @InjectMocks
    private HealthController healthController;

    @Test
    void healthCheck() {
        ApiOutContext apiOutContext = GTMSCommonTestUtils.getApiOutContext();
        apiOutContext.setCode(String.valueOf(HttpStatus.OK.value()));
        CommonResponse commonResponse = healthController.healthCheck();
        assertNotNull(commonResponse);
    }
}