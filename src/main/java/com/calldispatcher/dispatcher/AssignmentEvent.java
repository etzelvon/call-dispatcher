package com.calldispatcher.dispatcher;

public record AssignmentEvent(
        Type type,
        String callId,
        String agentId
) {
    public enum Type {
        CALL_CREATED,
        AGENT_AVAILABLE,
        CALL_COMPLETED
    }

    public static AssignmentEvent callCreated() {
        return new AssignmentEvent(Type.CALL_CREATED, null, null);
    }

    public static AssignmentEvent agentAvailable(String agentId) {
        return new AssignmentEvent(Type.AGENT_AVAILABLE, null, agentId);
    }

    public static AssignmentEvent callCompleted(String callId, String agentId) {
        return new AssignmentEvent(Type.CALL_COMPLETED, callId, agentId);
    }
}
