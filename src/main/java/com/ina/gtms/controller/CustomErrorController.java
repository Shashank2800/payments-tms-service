package com.ina.gtms.controller;

import com.ina.common.model.ApiOutContext;
import com.ina.common.model.CommonResponse;
import com.ina.gtms.exception.GlobalExceptionHandlerForGTMS;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
public class CustomErrorController implements ErrorController {

    @RequestMapping(value = "/error", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CommonResponse> handleError(HttpServletRequest request) {
        Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        Object messageObj = request.getAttribute(RequestDispatcher.ERROR_MESSAGE);
        Object exceptionObj = request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);

        HttpStatus httpStatus = HttpStatus.INTERNAL_SERVER_ERROR;
        if (status != null) {
            try {
                int statusCode = Integer.parseInt(status.toString());
                HttpStatus resolved = HttpStatus.resolve(statusCode);
                if (resolved != null) {
                    httpStatus = resolved;
                }
            } catch (NumberFormatException ex) {
                log.debug("Invalid error status code attribute: {}", status, ex);
            }
        }

        String message = (messageObj != null && !messageObj.toString().isBlank())
                ? messageObj.toString()
                : "Internal server error occurred";

        if (exceptionObj instanceof Throwable t) {
            log.error("Internal server error dispatched to /error", t);
            if (t.getMessage() != null && !t.getMessage().isBlank()) {
                message = t.getMessage();
            }
        }

        CommonResponse response = new CommonResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setOutputRefId(GlobalExceptionHandlerForGTMS.getOutputRefId());
        apiOutContext.setCode(String.valueOf(httpStatus.value()));
        apiOutContext.setMessage(message);
        response.setApiOutContext(apiOutContext);

        return new ResponseEntity<>(response, httpStatus);
    }
}
