package com.calldispatcher.exception;

public class AgentIsBusyException extends RuntimeException {
    public AgentIsBusyException(String agentId) {
        super("Agent " + agentId + " is currently BUSY. Set to OFFLINE first before removing.");
    }
}
