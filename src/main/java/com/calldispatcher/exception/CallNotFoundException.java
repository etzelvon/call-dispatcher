package com.calldispatcher.exception;

public class CallNotFoundException extends RuntimeException {
    public CallNotFoundException(String id) {
        super("Call not found with id: " + id);
    }
}
