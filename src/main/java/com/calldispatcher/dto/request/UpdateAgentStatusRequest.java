package com.calldispatcher.dto.request;

import com.calldispatcher.model.AgentStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateAgentStatusRequest(
        @NotNull(message = "Status must not be null")
        AgentStatus status
) {}
