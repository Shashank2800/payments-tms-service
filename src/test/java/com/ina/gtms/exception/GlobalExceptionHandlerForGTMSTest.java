package com.ina.gtms.exception;


import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.CommonResponse;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.model.common.FieldErrorInfo;
import com.ina.gtms.model.common.ValidationApiOutContext;
import com.ina.gtms.model.device.DeviceInfo;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;

import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_UUID;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.UNPROCESSABLE_ENTITY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerForGTMSTest {

    @Mock
    private InaPayMessages messages;

    @InjectMocks
    GlobalExceptionHandlerForGTMS exceptionHandler;

    @Test
    void testEnumInvalidFormatException() {
        Class<EventType> enumClass = EventType.class;
        InvalidFormatException invalidFormatException = InvalidFormatException.from(null, "Cannot parse value", "BAD_VALUE", enumClass);
        HttpMessageNotReadableException ex =
                new HttpMessageNotReadableException("error", invalidFormatException, mock(HttpInputMessage.class));
        CommonResponse commonResponse = exceptionHandler.handleHttpMessageNotReadableException(ex).getBody();
        assertNotNull(commonResponse);
        assertEquals("0400", commonResponse.getApiOutContext().getCode());
    }

    @Test
    void testHandleHttpMessageNotReadableExceptionOfUUID() {
        MismatchedInputException mismatchedInputException = MismatchedInputException.from(null, DeviceInfo.class, "uuid_field");
        mismatchedInputException.prependPath(DeviceInfo.class, "uuid_field");
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException("UUID", mismatchedInputException, mock(HttpInputMessage.class));
        CommonResponse response = exceptionHandler.handleHttpMessageNotReadableException(ex).getBody();
        assertNotNull(response);
        assertEquals(INVALID_UUID, response.getApiOutContext().getMessage());
    }

    @Test
    void testJsonMappingExceptionWithPath() {
        JsonMappingException.Reference reference = new JsonMappingException.Reference("my_parent", "my_field");
        JsonMappingException jme = JsonMappingException.from((JsonParser) null, "some test message: details");
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException("map error", jme, mock(HttpInputMessage.class));
        jme.prependPath(reference);
        CommonResponse commonResponse = exceptionHandler.handleHttpMessageNotReadableException(ex).getBody();
        assertNotNull(commonResponse);
        assertEquals("0400", commonResponse.getApiOutContext().getCode());
    }

    @Test
    void testHandleHttpMessageNotReadableException() {
        String errorMessage = "Not readable";
        HttpInputMessage httpInputMessage = mock(HttpInputMessage.class);
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException(errorMessage,new RuntimeException("Not readable"),httpInputMessage);
        CommonResponse response = exceptionHandler.handleHttpMessageNotReadableException(ex).getBody();
        assertNotNull(response);
        assertEquals("0400", response.getApiOutContext().getCode());
    }

    @Test
    void testHandleInvalidDataAccessApiUsageException() {
        String errorMessage = "Invalid data access";
        InvalidDataAccessApiUsageException ex = new InvalidDataAccessApiUsageException(errorMessage);
        CommonResponse response = exceptionHandler.handleInvalidDataAccessApiUsageException(ex).getBody();
        assertNotNull(response);
        assertEquals("0400", response.getApiOutContext().getCode());
    }

    @Test
    void testHandleDateTimeParseException() {
        String errorMessage = "Invalid date time parsing";
        CharSequence charSequence = mock(CharSequence.class);
        int number = 10;
        DateTimeParseException ex = new DateTimeParseException(errorMessage,charSequence,number);
        CommonResponse response = exceptionHandler.handleDateTimeParseException(ex).getBody();
        assertNotNull(response);
        assertEquals("0400", response.getApiOutContext().getCode());
    }

    @Test
    void testHandleMethodArgumentNotValidException() {
        BindingResult bindingResult = mock(BindingResult.class);
        MethodParameter methodParameter = mock(MethodParameter.class);
        MethodArgumentNotValidException methodArgumentNotValidException = new MethodArgumentNotValidException(methodParameter,bindingResult);
        CommonResponse response = exceptionHandler.handleMethodArgumentNotValidException(methodArgumentNotValidException).getBody();
        assertNotNull(response);
        assertEquals("400", response.getApiOutContext().getCode());
        assertEquals("Validation failed.", response.getApiOutContext().getMessage());
    }

    @Test
    void testHandleMethodArgumentNotValidExceptionWithFieldErrors() throws Exception {
        BindingResult bindingResult = mock(BindingResult.class);
        MethodParameter methodParameter = mock(MethodParameter.class);

        FieldError fieldError1 = new FieldError("paginationRequest", "paginationRequest.pageNumber", "-1", false, null, null, "pageNumber must be a valid non-negative integer");
        FieldError fieldError2 = new FieldError("paginationRequest", "pageSize", "0", false, null, null, "pageSize must be a valid positive integer");

        when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError1, fieldError2));

        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(methodParameter, bindingResult);
        CommonResponse response = exceptionHandler.handleMethodArgumentNotValidException(ex).getBody();

        assertNotNull(response);
        assertInstanceOf(ValidationApiOutContext.class, response.getApiOutContext());
        ValidationApiOutContext outContext = (ValidationApiOutContext) response.getApiOutContext();

        assertEquals("400", outContext.getCode());
        assertEquals("Validation failed for 2 field(s).", outContext.getMessage());
        assertNotNull(outContext.getErrors());
        assertEquals(2, outContext.getErrors().size());

        FieldErrorInfo error1 = outContext.getErrors().get(0);
        assertEquals("pageNumber", error1.getField());
        assertEquals("pageNumber must be a valid non-negative integer", error1.getMessage());
        assertEquals("-1", error1.getRejectedValue());

        FieldErrorInfo error2 = outContext.getErrors().get(1);
        assertEquals("pageSize", error2.getField());
        assertEquals("pageSize must be a valid positive integer", error2.getMessage());
        assertEquals("0", error2.getRejectedValue());

        // Verify JSON serialization includes structured errors
        ObjectMapper mapper = new ObjectMapper();
        String json = mapper.writeValueAsString(response);
        assertTrue(json.contains("\"field\":\"pageNumber\""));
        assertTrue(json.contains("\"rejectedValue\":\"-1\""));
        assertTrue(json.contains("\"field\":\"pageSize\""));
    }

    @Test
    void testHandleMethodArgumentNotValidExceptionWithSensitiveField() {
        BindingResult bindingResult = mock(BindingResult.class);
        MethodParameter methodParameter = mock(MethodParameter.class);

        FieldError passwordError = new FieldError("userRequest", "userPassword", "mySecret123", false, null, null, "password cannot be empty");
        when(bindingResult.getFieldErrors()).thenReturn(List.of(passwordError));

        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(methodParameter, bindingResult);
        CommonResponse response = exceptionHandler.handleMethodArgumentNotValidException(ex).getBody();

        assertNotNull(response);
        ValidationApiOutContext outContext = (ValidationApiOutContext) response.getApiOutContext();
        assertEquals(1, outContext.getErrors().size());
        assertEquals("userPassword", outContext.getErrors().get(0).getField());
        assertEquals("*****", outContext.getErrors().get(0).getRejectedValue());
    }

    @Test
    void testHandleMethodArgumentNotValidExceptionWithGlobalError() {
        BindingResult bindingResult = mock(BindingResult.class);
        MethodParameter methodParameter = mock(MethodParameter.class);

        ObjectError globalError = new ObjectError("customRequest", "Cross-field validation failed between startDate and endDate");
        when(bindingResult.getGlobalErrors()).thenReturn(List.of(globalError));

        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(methodParameter, bindingResult);
        CommonResponse response = exceptionHandler.handleMethodArgumentNotValidException(ex).getBody();

        assertNotNull(response);
        ValidationApiOutContext outContext = (ValidationApiOutContext) response.getApiOutContext();
        assertEquals(1, outContext.getErrors().size());
        assertEquals("customRequest", outContext.getErrors().get(0).getField());
        assertEquals("Cross-field validation failed between startDate and endDate", outContext.getErrors().get(0).getMessage());
    }

    @Test
    void testHandleConstraintViolationException() {
        ConstraintViolation<?> violation = mock(ConstraintViolation.class);
        Path propertyPath = mock(Path.class);
        when(propertyPath.toString()).thenReturn("request.merchantId");
        when(violation.getPropertyPath()).thenReturn(propertyPath);
        when(violation.getMessage()).thenReturn("merchantId cannot be null or empty");
        when(violation.getInvalidValue()).thenReturn("");

        ConstraintViolationException ex = new ConstraintViolationException(Set.of(violation));
        CommonResponse response = exceptionHandler.handleConstraintViolationException(ex).getBody();

        assertNotNull(response);
        assertInstanceOf(ValidationApiOutContext.class, response.getApiOutContext());
        ValidationApiOutContext outContext = (ValidationApiOutContext) response.getApiOutContext();

        assertEquals("400", outContext.getCode());
        assertEquals("Validation failed for 1 field(s).", outContext.getMessage());
        assertEquals(1, outContext.getErrors().size());
        assertEquals("merchantId", outContext.getErrors().get(0).getField());
        assertEquals("merchantId cannot be null or empty", outContext.getErrors().get(0).getMessage());
    }

    @Test
    void testHandleInvalidFormatException() {
        InvalidFormatException mockException = InvalidFormatException.from(null, "Invalid format", "badValue", Integer.class);
        CommonResponse response = exceptionHandler.handleInvalidFormatException(mockException).getBody();
        assertNotNull(response);
        assertEquals("0400", response.getApiOutContext().getCode());
    }

    @Test
    void testHandleCommonFileUploadException() {
        CommonFileUploadException mockException = new CommonFileUploadException("test-message", 500, "test-inputRefId");
        CommonResponse response = exceptionHandler.handleCommonFileUploadException(mockException).getBody();
        assertNotNull(response);
        assertEquals("0400", response.getApiOutContext().getCode());
    }

    @Test
    void testHandleCommonValidationException() {
        CommonValidationException mockException = new CommonValidationException("test-input-ref-id", UNPROCESSABLE_ENTITY, messages.get(UNPROCESSABLE_ENTITY), new Throwable());
        MDC.put("inRefId", "test-ref-id");
        CommonResponse response = exceptionHandler.handleValidationException(mockException).getBody();
        assertNotNull(response);
        assertEquals("422", response.getApiOutContext().getCode());
    }

    @Test
    void testHandleRedisException() {
        org.springframework.data.redis.RedisConnectionFailureException ex =
                new org.springframework.data.redis.RedisConnectionFailureException("Connection refused");
        CommonResponse response = exceptionHandler.handleRedisException(ex).getBody();
        assertNotNull(response);
        assertEquals("503", response.getApiOutContext().getCode());
        org.junit.jupiter.api.Assertions.assertTrue(response.getApiOutContext().getMessage().contains("Redis cache server is currently unavailable"));
    }

    @Test
    void testHandleConnectionException() {
        java.net.ConnectException ex = new java.net.ConnectException("Connection timed out");
        CommonResponse response = exceptionHandler.handleConnectionException(ex).getBody();
        assertNotNull(response);
        assertEquals("503", response.getApiOutContext().getCode());
        org.junit.jupiter.api.Assertions.assertTrue(response.getApiOutContext().getMessage().contains("Dependent service is temporarily unavailable"));
    }

    @Test
    void testHandleDatabaseConnectionException() {
        org.springframework.transaction.CannotCreateTransactionException ex =
                new org.springframework.transaction.CannotCreateTransactionException("DB down");
        CommonResponse response = exceptionHandler.handleDatabaseConnectionException(ex).getBody();
        assertNotNull(response);
        assertEquals("503", response.getApiOutContext().getCode());
        org.junit.jupiter.api.Assertions.assertTrue(response.getApiOutContext().getMessage().contains("Database service is temporarily unreachable"));
    }

    @Test
    void testHandleGenericException() {
        RuntimeException ex = new RuntimeException("Unexpected error");
        CommonResponse response = exceptionHandler.handleGenericException(ex).getBody();
        assertNotNull(response);
        assertEquals("500", response.getApiOutContext().getCode());
        org.junit.jupiter.api.Assertions.assertTrue(response.getApiOutContext().getMessage().contains("unexpected internal server error"));
    }

    @Test
    void testHandleAccessDeniedExceptionWithDetailedMessage() {
        AccessDeniedException ex = new AccessDeniedException("Access Denied: Missing required permission 'DEVICE:CREATE'");
        var responseEntity = exceptionHandler.handleAccessDeniedException(ex);
        assertEquals(org.springframework.http.HttpStatus.FORBIDDEN, responseEntity.getStatusCode());

        CommonResponse response = responseEntity.getBody();
        assertNotNull(response);
        assertNotNull(response.getApiOutContext());
        assertEquals("403", response.getApiOutContext().getCode());
        assertEquals("Access Denied: Missing required permission 'DEVICE:CREATE'", response.getApiOutContext().getMessage());
        assertNotNull(response.getApiOutContext().getTimeStamp());
    }

    @Test
    void testHandleAccessDeniedExceptionWithBlankMessage() {
        AccessDeniedException ex = new AccessDeniedException("   ");
        var responseEntity = exceptionHandler.handleAccessDeniedException(ex);
        assertEquals(org.springframework.http.HttpStatus.FORBIDDEN, responseEntity.getStatusCode());

        CommonResponse response = responseEntity.getBody();
        assertNotNull(response);
        assertNotNull(response.getApiOutContext());
        assertEquals("403", response.getApiOutContext().getCode());
        assertEquals("Access Denied: You do not have permission to access this resource.", response.getApiOutContext().getMessage());
    }

    @Test
    void testHandleAuthenticationException() {
        BadCredentialsException ex = new BadCredentialsException("Invalid token");
        var responseEntity = exceptionHandler.handleAuthenticationException(ex);
        assertEquals(org.springframework.http.HttpStatus.UNAUTHORIZED, responseEntity.getStatusCode());

        CommonResponse response = responseEntity.getBody();
        assertNotNull(response);
        assertNotNull(response.getApiOutContext());
        assertEquals("401", response.getApiOutContext().getCode());
        assertEquals("Invalid token", response.getApiOutContext().getMessage());
    }

    @Test
    void testRemainingExceptionHandlerEdgeBranches() {
        // 1. Non-enum InvalidFormatException, empty MismatchedInput path, JsonMappingException without colon
        InvalidFormatException nonEnumIfe = InvalidFormatException.from(null, "bad int", "abc", Integer.class);
        assertEquals("0400", exceptionHandler.handleHttpMessageNotReadableException(
                new HttpMessageNotReadableException("err", nonEnumIfe, mock(HttpInputMessage.class)))
                .getBody().getApiOutContext().getCode());

        MismatchedInputException emptyPathMie = MismatchedInputException.from(null, DeviceInfo.class, "no path");
        assertEquals("0400", exceptionHandler.handleHttpMessageNotReadableException(
                new HttpMessageNotReadableException("err", emptyPathMie, mock(HttpInputMessage.class)))
                .getBody().getApiOutContext().getCode());

        JsonMappingException jmeNoColon = JsonMappingException.from((JsonParser) null, "plain msg");
        jmeNoColon.prependPath(new JsonMappingException.Reference("parent", "field"));
        assertEquals("0400", exceptionHandler.handleHttpMessageNotReadableException(
                new HttpMessageNotReadableException("err", jmeNoColon, mock(HttpInputMessage.class)))
                .getBody().getApiOutContext().getCode());

        JsonMappingException jmeEmptyPath = JsonMappingException.from((JsonParser) null, "no path");
        assertEquals("0400", exceptionHandler.handleHttpMessageNotReadableException(
                new HttpMessageNotReadableException("err", jmeEmptyPath, mock(HttpInputMessage.class)))
                .getBody().getApiOutContext().getCode());

        // 2. MethodArgumentNotValidException: dot field + sensitive names (secret/pin/token) + null rejectedValue + global FieldError + empty list
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError dotSecret = new FieldError("obj", "nested.clientSecret", "sec", false, null, null, "bad");
        FieldError dotToken = new FieldError("obj", "authToken", "tok", false, null, null, "bad");
        FieldError dotPin = new FieldError("obj", "pinCode", null, false, null, null, "bad");
        when(bindingResult.getFieldErrors()).thenReturn(List.of(dotSecret, dotToken, dotPin));
        when(bindingResult.getGlobalErrors()).thenReturn(List.of(dotPin, new ObjectError("obj", "global err")));
        MethodArgumentNotValidException manve = mock(MethodArgumentNotValidException.class);
        when(manve.getBindingResult()).thenReturn(bindingResult);
        ValidationApiOutContext ctx = (ValidationApiOutContext) exceptionHandler
                .handleMethodArgumentNotValidException(manve).getBody().getApiOutContext();
        assertEquals("*****", ctx.getErrors().get(0).getRejectedValue());
        assertEquals("*****", ctx.getErrors().get(1).getRejectedValue());

        // Empty BindingResult -> "Validation failed." & errors == null
        BindingResult emptyBr = mock(BindingResult.class);
        when(emptyBr.getFieldErrors()).thenReturn(List.of());
        when(emptyBr.getGlobalErrors()).thenReturn(List.of());
        when(manve.getBindingResult()).thenReturn(emptyBr);
        assertEquals("Validation failed.", exceptionHandler
                .handleMethodArgumentNotValidException(manve).getBody().getApiOutContext().getMessage());

        // 3. ConstraintViolationException: no-dot path & sensitive field
        @SuppressWarnings("unchecked")
        ConstraintViolation<Object> cv = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("password");
        when(cv.getPropertyPath()).thenReturn(path);
        when(cv.getMessage()).thenReturn("weak");
        when(cv.getInvalidValue()).thenReturn("123");
        ConstraintViolationException cve = new ConstraintViolationException(Set.of(cv));
        ValidationApiOutContext cvCtx = (ValidationApiOutContext) exceptionHandler
                .handleConstraintViolationException(cve).getBody().getApiOutContext();
        assertEquals("*****", cvCtx.getErrors().get(0).getRejectedValue());

        // 4. CommonValidationException with non-null addMessage + null messages on AccessDenied / Authentication
        when(messages.get("ERR")).thenReturn("msg");
        CommonValidationException cveWithAdd = new CommonValidationException("ref", "ERR", "msg", "extra-info", new Throwable());
        assertEquals("extra-info", exceptionHandler.handleValidationException(cveWithAdd).getBody().getApiOutContext().getAddMessage());

        assertTrue(exceptionHandler.handleAccessDeniedException(new AccessDeniedException(null))
                .getBody().getApiOutContext().getMessage().contains("Access Denied"));
        assertTrue(exceptionHandler.handleAuthenticationException(new BadCredentialsException("  "))
                .getBody().getApiOutContext().getMessage().contains("Authentication required"));
    }
}
