package com.calldispatcher.dto.response;

public record SystemStatusResponse(
        int totalCalls,
        int waitingCalls,
        int activeCalls,
        int completedCalls,
        int availableAgents,
        int busyAgents,
        int offlineAgents,
        int totalAgents,
        String timestamp
) {}
