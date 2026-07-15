package com.calldispatcher.dto.response;

public record ErrorResponse(
        String error,
        int status,
        String timestamp
) {}
