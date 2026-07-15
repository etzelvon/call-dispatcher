package com.calldispatcher.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateCallRequest(
        @NotBlank(message = "Customer name must not be blank")
        @Size(max = 100, message = "Customer name must be at most 100 characters")
        String customerName,

        @NotBlank(message = "Phone number must not be blank")
        @Pattern(regexp = "^\\+?[0-9\\-\\s()]{7,20}$",
                message = "Phone number must be 7-20 digits, optionally with +, -, spaces, or parentheses")
        String phoneNumber
) {}
