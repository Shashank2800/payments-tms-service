package com.ina.gtms.constants;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

import static org.junit.jupiter.api.Assertions.*;

@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
class ApiConstantsTest {

    @Test
    void testConstantsApi() {
        assertEquals("api/ina", ApiConstants.API_ROOT);
        assertEquals("api/ina/tms", ApiConstants.API_ROOT_TMS);
        assertEquals("api/ina/tms/device", ApiConstants.API_ROOT_TMS_DEVICE);
        assertEquals("api/ina/tms/model", ApiConstants.API_ROOT_TMS_MODEL);
        assertEquals("api/ina/tms/folder", ApiConstants.API_ROOT_TMS_FOLDER);
        assertEquals("api/ina/tms/package/", ApiConstants.API_ROOT_TMS_PACKAGE);
        assertEquals("api/ina/tms/schedule", ApiConstants.API_ROOT_TMS_SCHEDULE);
        assertEquals("api/ina/tms/parameter", ApiConstants.API_ROOT_TMS_PARAMETER);
        assertEquals("api/ina/tms/heartbeat", ApiConstants.API_ROOT_TMS_HEART_BEAT);
        assertEquals("api/ina/tms/reports", ApiConstants.API_ROOT_TMS_REPORTS);
        assertEquals("api/ina/tms/parameter/batch", ApiConstants.API_ROOT_TMS_PARAMETER_BATCH);
        assertEquals("/import/create", ApiConstants.PARAMETERS_BATCH_IMPORT_CREATE);
        assertEquals("/create", ApiConstants.PARAMETERS_BATCH_CREATE);
        assertEquals("/update", ApiConstants.PARAMETERS_BATCH_UPDATE);
        assertEquals("/getList", ApiConstants.PARAMETERS_BATCH_LIST);
        assertEquals("api/ina/tms/deployment", ApiConstants.API_ROOT_TMS_DEPLOYMENT);
        assertEquals("api/ina/tms/test/deployment", ApiConstants.API_ROOT_TMS_DEPLOYMENT_TEST);
        assertEquals("search", ApiConstants.ALL_EVENT_REPORT);
        assertEquals("deviceCount", ApiConstants.DEVICE_COUNT_REPORT);
        assertEquals("apkPackage", ApiConstants.APK_PACKAGE_COUNT_REPORT);
        assertEquals("modelsReport", ApiConstants.MODEL_COUNT_REPORT);
        assertEquals("eachModelCountReport", ApiConstants.EACH_MODEL_COUNT_REPORT);
        assertEquals("batchTerminalLink", ApiConstants.BATCH_TERMINAL_LINK);
        assertEquals("app_code", ApiConstants.APP_CODE);
        assertEquals("INA-MSP", ApiConstants.MSP_APP_CODE);
    }
}