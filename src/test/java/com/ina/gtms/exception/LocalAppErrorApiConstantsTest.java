package com.ina.gtms.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LocalAppErrorApiConstantsTest {
    @Test
    void testLocalAppErrorConstants() {
        assertEquals("0500", GTMSAppErrorMessageConstants.INTERNAL_SERVER_ERROR);
        assertEquals("Merchant already exists with given name", GTMSAppErrorMessageConstants.IUS_MERCHANT_DUPLICATE_NAME);
    }
}