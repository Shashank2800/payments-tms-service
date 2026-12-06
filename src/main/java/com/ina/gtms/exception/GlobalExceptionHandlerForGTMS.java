package com.ina.gtms.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.ina.common.constants.AppConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.model.CommonResponse;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.model.common.FieldErrorInfo;
import com.ina.gtms.model.common.ValidationApiOutContext;
import com.ina.gtms.utils.GTMSCommonUtils;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.jboss.logging.MDC;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.dao.DataAccessResourceFailureException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandlerForGTMS {

    private final InaPayMessages messages;

    public GlobalExceptionHandlerForGTMS(InaPayMessages messages) {
        this.messages = messages;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<CommonResponse> handleHttpMessageNotReadableException(HttpMessageNotReadableException ex) {
        Throwable cause = ex.getCause();
        if (cause instanceof InvalidFormatException ife && ife.getTargetType().isEnum()) {
            String invalidValue = String.valueOf(ife.getValue());
            Class<?> enumClass = ife.getTargetType();
            String allowedValues = Arrays.toString(enumClass.getEnumConstants());
            String message = String.format("Invalid value '%s' for enum '%s'. Allowed values are: %s", invalidValue,
                    enumClass.getSimpleName(), allowedValues);
            return getBadRequestResponse(message);
        }
        if (cause instanceof MismatchedInputException mie && mie.getPath() != null && !mie.getPath().isEmpty()) {
            String field = mie.getPath().getFirst().getFieldName();
            String errorField = mie.getPath().getLast().getFieldName();
            String message = "Invalid field in '" + field + "', " + errorField + " is not required";

            if (ex.getMessage() != null && ex.getMessage().contains("UUID")) {
                message = GTMSAppErrorMessageConstants.INVALID_UUID;
            }
            return getBadRequestResponse(message);
        } else if (cause instanceof JsonMappingException jme && jme.getPath() != null && !jme.getPath().isEmpty()) {
            String field = jme.getPath().getFirst().getFieldName();
            String originalMessage = jme.getOriginalMessage();
            int indexOfMessage = originalMessage != null ? originalMessage.indexOf(":") : -1;
            String detail = indexOfMessage > 0
                    ? originalMessage.substring(0, indexOfMessage)
                    : (originalMessage != null ? originalMessage : "invalid value");
            String message = "Invalid value and " + detail
                    + " for the field inside the '" + field + "' ";
            return getBadRequestResponse(message);
        }
        return getBadRequestResponse();
    }

    private ResponseEntity<CommonResponse> getBadRequestResponse() {
        CommonResponse commonResponse = new CommonResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setOutputRefId(getOutputRefId());
        apiOutContext.setMessage(GTMSAppErrorMessageConstants.INVALID_REQUEST);
        apiOutContext.setCode("0400");
        commonResponse.setApiOutContext(apiOutContext);
        return new ResponseEntity<>(commonResponse, HttpStatus.BAD_REQUEST);
    }

    private ResponseEntity<CommonResponse> getBadRequestResponse(String message) {
        CommonResponse commonResponse = new CommonResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setOutputRefId(getOutputRefId());
        apiOutContext.setMessage(message);
        apiOutContext.setCode("0400");
        commonResponse.setApiOutContext(apiOutContext);
        return new ResponseEntity<>(commonResponse, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(InvalidDataAccessApiUsageException.class)
    public ResponseEntity<CommonResponse> handleInvalidDataAccessApiUsageException(
            InvalidDataAccessApiUsageException ex) {
        return getBadRequestResponse(ex.getMessage());
    }

    @ExceptionHandler(DateTimeParseException.class)
    public ResponseEntity<CommonResponse> handleDateTimeParseException(DateTimeParseException ex) {
        return getBadRequestResponse(GTMSAppErrorMessageConstants.INVALID_TIME_FORMAT);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<CommonResponse> handleMethodArgumentNotValidException(MethodArgumentNotValidException ex) {
        List<FieldErrorInfo> errorList = new ArrayList<>();

        if (ex.getBindingResult() != null) {
            if (ex.getBindingResult().getFieldErrors() != null) {
                for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
                    String field = fieldError.getField();
                    String errorMessage = fieldError.getDefaultMessage();
                    log.error("Validation error on field '{}': {}", field, errorMessage);
                    String shortField = field != null && field.contains(".")
                            ? field.substring(field.lastIndexOf('.') + 1)
                            : field;
                    errorList.add(FieldErrorInfo.builder()
                            .field(shortField)
                            .message(errorMessage)
                            .rejectedValue(sanitizeRejectedValue(field, fieldError.getRejectedValue()))
                            .build());
                }
            }

            if (ex.getBindingResult().getGlobalErrors() != null) {
                for (ObjectError globalError : ex.getBindingResult().getGlobalErrors()) {
                    if (!(globalError instanceof FieldError)) {
                        log.error("Validation error on object '{}': {}", globalError.getObjectName(), globalError.getDefaultMessage());
                        errorList.add(FieldErrorInfo.builder()
                                .field(globalError.getObjectName())
                                .message(globalError.getDefaultMessage())
                                .build());
                    }
                }
            }
        }

        return buildValidationBadRequestResponse(errorList);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<CommonResponse> handleConstraintViolationException(ConstraintViolationException ex) {
        List<FieldErrorInfo> errorList = new ArrayList<>();
        if (ex.getConstraintViolations() != null) {
            for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
                String propertyPath = violation.getPropertyPath() != null ? violation.getPropertyPath().toString() : "";
                String field = propertyPath.contains(".")
                        ? propertyPath.substring(propertyPath.lastIndexOf('.') + 1)
                        : propertyPath;
                log.error("Constraint violation on field '{}': {}", field, violation.getMessage());
                errorList.add(FieldErrorInfo.builder()
                        .field(field)
                        .message(violation.getMessage())
                        .rejectedValue(sanitizeRejectedValue(field, violation.getInvalidValue()))
                        .build());
            }
        }
        return buildValidationBadRequestResponse(errorList);
    }

    private ResponseEntity<CommonResponse> buildValidationBadRequestResponse(List<FieldErrorInfo> errorList) {
        String summaryMessage = errorList.isEmpty()
                ? "Validation failed."
                : "Validation failed for " + errorList.size() + " field(s).";

        ValidationApiOutContext apiOutContext = new ValidationApiOutContext();
        apiOutContext.setOutputRefId(getOutputRefId());
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());
        apiOutContext.setCode(String.valueOf(HttpStatus.BAD_REQUEST.value()));
        apiOutContext.setMessage(summaryMessage);
        apiOutContext.setErrors(!errorList.isEmpty() ? errorList : null);

        CommonResponse commonResponse = new CommonResponse();
        commonResponse.setApiOutContext(apiOutContext);
        return new ResponseEntity<>(commonResponse, HttpStatus.BAD_REQUEST);
    }

    private Object sanitizeRejectedValue(String field, Object rejectedValue) {
        if (rejectedValue == null) {
            return null;
        }
        if (field != null) {
            String lowerField = field.toLowerCase();
            if (lowerField.contains("password") || lowerField.contains("secret") || lowerField.contains("pin") || lowerField.contains("token")) {
                return "*****";
            }
        }
        return rejectedValue;
    }

    @ExceptionHandler(InvalidFormatException.class)
    public ResponseEntity<CommonResponse> handleInvalidFormatException(InvalidFormatException exception) {
        return getBadRequestResponse(exception.getMessage());
    }

    @ExceptionHandler(CommonFileUploadException.class)
    public ResponseEntity<CommonResponse> handleCommonFileUploadException(CommonFileUploadException ex) {
        return getBadRequestResponse(ex.getMessage());
    }

    @ExceptionHandler({ CommonValidationException.class })
    public ResponseEntity<CommonResponse> handleValidationException(CommonValidationException ex) {
        CommonResponse commonResponse = new CommonResponse();
        commonResponse.setApiOutContext(this.buildApiOutContext(ex));
        return new ResponseEntity<>(commonResponse, HttpStatus.BAD_REQUEST);
    }

    private ApiOutContext buildApiOutContext(CommonValidationException ex) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setOutputRefId(getOutputRefId());
        apiOutContext.setCode(ex.getCode());
        apiOutContext.setMessage(this.messages.get(ex.getCode()));
        if (ex.getAddMessage() != null)
            apiOutContext.setAddMessage(ex.getAddMessage());
        return apiOutContext;
    }

    public static String getOutputRefId() {
        Object refId = MDC.get(AppConstants.MDC_IN_REF_ID);
        return refId != null ? refId.toString() : "1234567890";
    }

    @ExceptionHandler({ RedisConnectionFailureException.class, RedisSystemException.class })
    public ResponseEntity<CommonResponse> handleRedisException(Exception ex) {
        log.error("Redis server is unavailable or connection failed", ex);
        CommonResponse commonResponse = new CommonResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setOutputRefId(getOutputRefId());
        apiOutContext.setCode(String.valueOf(HttpStatus.SERVICE_UNAVAILABLE.value()));
        apiOutContext.setMessage("Redis cache server is currently unavailable. Please try again later.");
        commonResponse.setApiOutContext(apiOutContext);
        return new ResponseEntity<>(commonResponse, HttpStatus.SERVICE_UNAVAILABLE);
    }

    @ExceptionHandler({ ResourceAccessException.class, ConnectException.class, SocketTimeoutException.class })
    public ResponseEntity<CommonResponse> handleConnectionException(Exception ex) {
        log.error("Network or dependent service connection failed", ex);
        CommonResponse commonResponse = new CommonResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setOutputRefId(getOutputRefId());
        apiOutContext.setCode(String.valueOf(HttpStatus.SERVICE_UNAVAILABLE.value()));
        apiOutContext.setMessage("Dependent service is temporarily unavailable. Please try again later.");
        commonResponse.setApiOutContext(apiOutContext);
        return new ResponseEntity<>(commonResponse, HttpStatus.SERVICE_UNAVAILABLE);
    }

    @ExceptionHandler({ CannotCreateTransactionException.class, DataAccessResourceFailureException.class })
    public ResponseEntity<CommonResponse> handleDatabaseConnectionException(Exception ex) {
        log.error("Database connection failure", ex);
        CommonResponse commonResponse = new CommonResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setOutputRefId(getOutputRefId());
        apiOutContext.setCode(String.valueOf(HttpStatus.SERVICE_UNAVAILABLE.value()));
        apiOutContext.setMessage("Database service is temporarily unreachable. Please try again later.");
        commonResponse.setApiOutContext(apiOutContext);
        return new ResponseEntity<>(commonResponse, HttpStatus.SERVICE_UNAVAILABLE);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<CommonResponse> handleAccessDeniedException(AccessDeniedException ex) {
        log.warn("Access denied: {}", ex.getMessage());
        CommonResponse commonResponse = new CommonResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setOutputRefId(getOutputRefId());
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());
        apiOutContext.setCode(String.valueOf(HttpStatus.FORBIDDEN.value()));
        String message = (ex.getMessage() != null && !ex.getMessage().isBlank())
                ? ex.getMessage()
                : "Access Denied: You do not have permission to access this resource.";
        apiOutContext.setMessage(message);
        commonResponse.setApiOutContext(apiOutContext);
        return new ResponseEntity<>(commonResponse, HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<CommonResponse> handleAuthenticationException(AuthenticationException ex) {
        log.warn("Authentication failed: {}", ex.getMessage());
        CommonResponse commonResponse = new CommonResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setOutputRefId(getOutputRefId());
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());
        apiOutContext.setCode(String.valueOf(HttpStatus.UNAUTHORIZED.value()));
        String message = (ex.getMessage() != null && !ex.getMessage().isBlank())
                ? ex.getMessage()
                : "Authentication required to access this resource.";
        apiOutContext.setMessage(message);
        commonResponse.setApiOutContext(apiOutContext);
        return new ResponseEntity<>(commonResponse, HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<CommonResponse> handleGenericException(Exception ex) {
        log.error("Unhandled internal server exception", ex);
        CommonResponse commonResponse = new CommonResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setOutputRefId(getOutputRefId());
        apiOutContext.setCode(String.valueOf(HttpStatus.INTERNAL_SERVER_ERROR.value()));
        apiOutContext.setMessage("An unexpected internal server error occurred. Please try again later.");
        commonResponse.setApiOutContext(apiOutContext);
        return new ResponseEntity<>(commonResponse, HttpStatus.INTERNAL_SERVER_ERROR);
    }

}