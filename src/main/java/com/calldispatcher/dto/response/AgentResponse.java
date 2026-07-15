package com.calldispatcher.dto.response;

import com.calldispatcher.model.Agent;
import com.calldispatcher.model.AgentStatus;

import java.time.Instant;

public record AgentResponse(
        String id,
        String name,
        AgentStatus status,
        Instant createdAt
) {
    public static AgentResponse from(Agent agent) {
        return new AgentResponse(agent.getId(), agent.getName(), agent.getStatus(), agent.getCreatedAt());
    }
}
