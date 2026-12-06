package com.ina.gtms.model.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ina.common.model.CommonResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidationApiOutContextTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void testValidationApiOutContextProperties() {
        FieldErrorInfo fieldError = FieldErrorInfo.builder()
                .field("pageSize")
                .message("pageSize must be a valid positive integer")
                .rejectedValue("0")
                .build();

        ValidationApiOutContext context = new ValidationApiOutContext();
        context.setCode("400");
        context.setMessage("Validation failed for 1 field(s).");
        context.setOutputRefId("REF-1234");
        context.setTimeStamp("2026-11-26 11:30:00");
        context.setErrors(List.of(fieldError));

        assertEquals("400", context.getCode());
        assertEquals("Validation failed for 1 field(s).", context.getMessage());
        assertEquals("REF-1234", context.getOutputRefId());
        assertEquals("2026-11-26 11:30:00", context.getTimeStamp());
        assertNotNull(context.getErrors());
        assertEquals(1, context.getErrors().size());
        assertEquals("pageSize", context.getErrors().getFirst().getField());
        assertEquals("pageSize must be a valid positive integer", context.getErrors().getFirst().getMessage());
        assertEquals("0", context.getErrors().getFirst().getRejectedValue());
    }

    @Test
    void testSerializationWithNonNullErrors() throws Exception {
        FieldErrorInfo fieldError1 = FieldErrorInfo.builder()
                .field("pageNumber")
                .message("pageNumber must be a valid non-negative integer")
                .rejectedValue("-1")
                .build();

        FieldErrorInfo fieldError2 = FieldErrorInfo.builder()
                .field("pageSize")
                .message("pageSize must be a valid positive integer")
                .rejectedValue("0")
                .build();

        ValidationApiOutContext outContext = new ValidationApiOutContext(List.of(fieldError1, fieldError2));
        outContext.setCode("400");
        outContext.setMessage("Validation failed for 2 field(s).");

        CommonResponse commonResponse = new CommonResponse();
        commonResponse.setApiOutContext(outContext);

        String json = objectMapper.writeValueAsString(commonResponse);

        assertTrue(json.contains("\"code\":\"400\""));
        assertTrue(json.contains("\"message\":\"Validation failed for 2 field(s).\""));
        assertTrue(json.contains("\"errors\":["));
        assertTrue(json.contains("\"field\":\"pageNumber\""));
        assertTrue(json.contains("\"rejectedValue\":\"-1\""));
        assertTrue(json.contains("\"field\":\"pageSize\""));
        assertTrue(json.contains("\"rejectedValue\":\"0\""));
    }

    @Test
    void testSerializationOmitsNullErrors() throws Exception {
        ValidationApiOutContext outContext = new ValidationApiOutContext();
        outContext.setCode("400");
        outContext.setMessage("Validation failed");
        outContext.setErrors(null);

        CommonResponse commonResponse = new CommonResponse(outContext);

        String json = objectMapper.writeValueAsString(commonResponse);

        assertTrue(json.contains("\"code\":\"400\""));
        assertTrue(json.contains("\"message\":\"Validation failed\""));
        assertFalse(json.contains("\"errors\""));
    }

    @Test
    void testFieldErrorInfoConstructorAndSetters() {
        FieldErrorInfo error = new FieldErrorInfo();
        error.setField("status");
        error.setMessage("status is invalid");
        error.setRejectedValue("UNKNOWN");

        assertEquals("status", error.getField());
        assertEquals("status is invalid", error.getMessage());
        assertEquals("UNKNOWN", error.getRejectedValue());

        FieldErrorInfo fullError = new FieldErrorInfo("category", "category is required", null);
        assertEquals("category", fullError.getField());
        assertEquals("category is required", fullError.getMessage());
        assertNull(fullError.getRejectedValue());
    }
}
