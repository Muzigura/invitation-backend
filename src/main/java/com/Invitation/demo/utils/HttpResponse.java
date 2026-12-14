package com.Invitation.demo.utils;

import org.springframework.http.HttpStatus;

public class HttpResponse {
    private boolean success;
    private String message;
    private String status;

    public HttpResponse(boolean success, String message, HttpStatus httpStatus) {
        this.success = success;
        this.message = message;
        this.status = httpStatus.name();
    }

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public String getStatus() { return status; }
}
