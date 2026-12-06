package com.ina.gtms.exception;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CommonFileUploadException extends RuntimeException {
    private final String message;
    private final int error;
    private final String inputRefId;

    public CommonFileUploadException(String message, int error, String inputRefId) {
        super(message);
        this.message = message;
        this.error = error;
        this.inputRefId = inputRefId;
    }
}