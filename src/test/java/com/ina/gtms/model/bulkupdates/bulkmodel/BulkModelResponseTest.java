package com.ina.gtms.model.bulkupdates.bulkmodel;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BulkModelResponseTest {

    @Test
    void testBulkModelResponseGetterSetter() {
        BulkModelResponse response = new BulkModelResponse();
        Object data = "test-data";
        response.setBulkModelResponseData(data);
        assertEquals(data, response.getBulkModelResponseData());
    }
}
