package com.ina.gtms.controller;

import com.ina.common.model.CommonResponse;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomErrorControllerTest {

    @Mock
    private HttpServletRequest request;

    @InjectMocks
    private CustomErrorController errorController;

    @Test
    void testHandleErrorWithStatusCodeAndMessage() {
        when(request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE)).thenReturn(500);
        when(request.getAttribute(RequestDispatcher.ERROR_MESSAGE)).thenReturn("Something went wrong");
        when(request.getAttribute(RequestDispatcher.ERROR_EXCEPTION)).thenReturn(null);

        ResponseEntity<CommonResponse> response = errorController.handleError(request);

        assertNotNull(response);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Something went wrong", response.getBody().getApiOutContext().getMessage());
        assertEquals("500", response.getBody().getApiOutContext().getCode());
    }

    @Test
    void testHandleErrorWithException() {
        when(request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE)).thenReturn(503);
        when(request.getAttribute(RequestDispatcher.ERROR_MESSAGE)).thenReturn(null);
        when(request.getAttribute(RequestDispatcher.ERROR_EXCEPTION)).thenReturn(new RuntimeException("Redis connection failure"));

        ResponseEntity<CommonResponse> response = errorController.handleError(request);

        assertNotNull(response);
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Redis connection failure", response.getBody().getApiOutContext().getMessage());
        assertEquals("503", response.getBody().getApiOutContext().getCode());
    }

    @ParameterizedTest
    @CsvSource(value = {
            "not-a-num | '   ' | '   ' | 500 | Internal server error occurred",
            "999       | null  | null  | 500 | Internal server error occurred"
    }, delimiter = '|', nullValues = "null")
    void testHandleErrorFallbackBranches(String statusAttr, String msgAttr, String exMsg, int expectedCode, String expectedMsg) {
        when(request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE)).thenReturn(statusAttr);
        when(request.getAttribute(RequestDispatcher.ERROR_MESSAGE)).thenReturn(msgAttr);
        when(request.getAttribute(RequestDispatcher.ERROR_EXCEPTION))
                .thenReturn(exMsg != null || "999".equals(statusAttr) ? new RuntimeException(exMsg) : null);

        ResponseEntity<CommonResponse> response = errorController.handleError(request);
        assertEquals(HttpStatus.valueOf(expectedCode), response.getStatusCode());
        assertEquals(expectedMsg, response.getBody().getApiOutContext().getMessage());
    }
}
