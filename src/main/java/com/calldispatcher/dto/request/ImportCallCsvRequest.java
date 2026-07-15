package com.calldispatcher.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ImportCallCsvRequest(
        @NotBlank(message = "Customer name must not be blank")
        String customerName,

        @NotBlank(message = "Phone number must not be blank")
        @Pattern(regexp = "^\\+?[0-9\\-\\s()]{7,20}$",
                message = "Phone number must be 7-20 digits")
        String phoneNumber
) {}
