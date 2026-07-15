package com.calldispatcher.service;

import com.calldispatcher.config.SimulationProperties;
import com.calldispatcher.dispatcher.AssignmentEvent;
import com.calldispatcher.model.Call;
import com.calldispatcher.model.CallStatus;
import com.calldispatcher.repository.CallRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

@Component
public class CallSimulator {

    private static final Logger log = LoggerFactory.getLogger(CallSimulator.class);

    private final CallRepository callRepository;
    private final AgentService agentService;
    private final SimulationProperties properties;
    private final ScheduledExecutorService scheduler;
    private final ApplicationEventPublisher eventPublisher;

    public CallSimulator(CallRepository callRepository,
                         AgentService agentService,
                         SimulationProperties properties,
                         ScheduledExecutorService scheduler,
                         ApplicationEventPublisher eventPublisher) {
        this.callRepository = callRepository;
        this.agentService = agentService;
        this.properties = properties;
        this.scheduler = scheduler;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Schedule a simulated call processing task. After a random delay
     * (between callDurationMinMs and callDurationMaxMs), the call
     * transitions to COMPLETED and the agent becomes AVAILABLE.
     */
    public void simulateCallProcessing(String callId, String agentId) {
        int delayMs = ThreadLocalRandom.current().nextInt(
                properties.getCallDurationMinMs(),
                properties.getCallDurationMaxMs() + 1
        );

        log.info("Call {} — processing started ({}ms duration)", callId, delayMs);

        scheduler.schedule(() -> completeCall(callId, agentId), delayMs, TimeUnit.MILLISECONDS);
    }

    /**
     * Complete a call: set call COMPLETED, release agent, publish event.
     *
     * Idempotency guards ensure a call is only processed once. If the
     * agent was deleted, the call is still transitioned to COMPLETED
     * to prevent orphaned calls.
     *
     * Uses AgentService.releaseAgent() (not direct model manipulation)
     * and publishes CALL_COMPLETED event (not direct DispatchService call)
     * to eliminate the circular dependency.
     *
     * @Transactional ensures atomicity: if releaseAgent() fails,
     * the call stays ASSIGNED (rollback) instead of COMPLETED with stuck BUSY agent.
     */
    @Transactional
    void completeCall(String callId, String agentId) {
        Call call = callRepository.findById(callId).orElse(null);

        if (call == null) {
            log.warn("completeCall: call {} not found", callId);
            return;
        }

        // Idempotency guard: only process ASSIGNED calls
        if (call.getStatus() != CallStatus.ASSIGNED) {
            log.warn("completeCall skipped: call {} is not ASSIGNED (current: {})",
                    callId, call.getStatus());
            return;
        }

        // Transition call to COMPLETED regardless of agent state
        call.setStatus(CallStatus.COMPLETED);
        call.setCompletedAt(Instant.now());
        callRepository.save(call);

        // Release agent via service (clean separation of concerns)
        agentService.releaseAgent(agentId);

        log.info("Call {} completed — customer: {}, agent: {}",
                callId, call.getCustomerName(), agentId);

        // Publish event — AssignmentEventListener triggers next dispatch
        eventPublisher.publishEvent(AssignmentEvent.callCompleted(callId, agentId));
    }
}
