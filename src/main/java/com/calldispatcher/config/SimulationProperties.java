package com.calldispatcher.config;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "simulation")
public class SimulationProperties {

    private int initialAgentCount = 5;
    private int callDurationMinMs = 3000;
    private int callDurationMaxMs = 5000;
    private int dispatchIntervalMs = 1000;

    @PostConstruct
    public void validate() {
        if (callDurationMinMs <= 0) {
            throw new IllegalStateException("call-duration-min-ms must be greater than 0");
        }
        if (callDurationMaxMs <= 0) {
            throw new IllegalStateException("call-duration-max-ms must be greater than 0");
        }
        if (callDurationMinMs > callDurationMaxMs) {
            throw new IllegalStateException(
                    "call-duration-min-ms must be <= call-duration-max-ms"
            );
        }
        if (initialAgentCount < 0) {
            throw new IllegalStateException("initial-agent-count must be >= 0");
        }
        if (dispatchIntervalMs <= 0) {
            throw new IllegalStateException("dispatch-interval-ms must be greater than 0");
        }
    }

    public int getInitialAgentCount() {
        return initialAgentCount;
    }

    public void setInitialAgentCount(int initialAgentCount) {
        this.initialAgentCount = initialAgentCount;
    }

    public int getCallDurationMinMs() {
        return callDurationMinMs;
    }

    public void setCallDurationMinMs(int callDurationMinMs) {
        this.callDurationMinMs = callDurationMinMs;
    }

    public int getCallDurationMaxMs() {
        return callDurationMaxMs;
    }

    public void setCallDurationMaxMs(int callDurationMaxMs) {
        this.callDurationMaxMs = callDurationMaxMs;
    }

    public int getDispatchIntervalMs() {
        return dispatchIntervalMs;
    }

    public void setDispatchIntervalMs(int dispatchIntervalMs) {
        this.dispatchIntervalMs = dispatchIntervalMs;
    }
}
