package com.orangehrm.api;

/**
 * A call to the API that was expected to succeed did not. The message holds the status and the body of the response,
 * which names what the API did not accept, e.g. {@code "invalidParamKeys":["employeeId"]}.
 */
public class ApiException extends RuntimeException {

    private final int status;

    public ApiException(int status, String responseBody) {
        super("The API answered HTTP " + status + ": " + responseBody);
        this.status = status;
    }

    public int status() {
        return status;
    }

    public boolean isServerError() {
        return status >= 500;
    }
}
