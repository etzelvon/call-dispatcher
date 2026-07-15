package com.calldispatcher.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateAgentRequest(
        @NotBlank(message = "Agent name must not be blank")
        @Size(max = 100, message = "Agent name must be at most 100 characters")
        String name
) {}
