package com.calldispatcher.service;

import com.calldispatcher.model.Agent;
import com.calldispatcher.model.AgentStatus;
import com.calldispatcher.model.Call;
import com.calldispatcher.model.CallStatus;
import com.calldispatcher.repository.AgentRepository;
import com.calldispatcher.repository.CallRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import org.springframework.scheduling.annotation.Scheduled;

import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;

@Service
@Transactional
public class DispatchService {

    private static final Logger log = LoggerFactory.getLogger(DispatchService.class);

    private final AgentRepository agentRepository;
    private final CallRepository callRepository;
    private final CallSimulator callSimulator;

    private final ReentrantLock dispatchLock = new ReentrantLock(true);

    public DispatchService(AgentRepository agentRepository,
                           CallRepository callRepository,
                           CallSimulator callSimulator) {
        this.agentRepository = agentRepository;
        this.callRepository = callRepository;
        this.callSimulator = callSimulator;
    }

    /**
     * Core auto-assignment algorithm. Thread-safe via ReentrantLock.
     * Called when: (a) new call created, (b) agent becomes available, (c) call completes.
     *
     * Uses tryLock(): if another thread is already dispatching, just return —
     * the running dispatch cycle will handle all waiting calls.
     *
     * @Transactional ensures atomic call+agent state changes. Optimistic locking
     * (@Version on Agent/Call) prevents lost updates from concurrent REST API calls.
     */
    @Transactional
    public void dispatch() {
        if (!dispatchLock.tryLock()) {
            return;
        }
        try {
            while (true) {
                Optional<Call> nextCall = callRepository.findTopByStatusOrderByCreatedAtAscIdAsc(CallStatus.WAITING);
                if (nextCall.isEmpty()) {
                    break;
                }

                Optional<Agent> nextAgent = agentRepository.findTopByStatusOrderByCreatedAtAscIdAsc(AgentStatus.AVAILABLE);
                if (nextAgent.isEmpty()) {
                    break;
                }

                assign(nextCall.get(), nextAgent.get());
            }
        } finally {
            dispatchLock.unlock();
        }
    }

    /**
     * Assign one call to one agent. Both entities are updated atomically
     * within the dispatch lock.
     */
    private void assign(Call call, Agent agent) {
        log.info("Assigning call {} (customer: {}) to agent {} ({})",
                call.getId(), call.getCustomerName(), agent.getId(), agent.getName());

        call.setStatus(CallStatus.ASSIGNED);
        call.setAssignedAgentId(agent.getId());
        callRepository.save(call);

        agent.setStatus(AgentStatus.BUSY);
        agentRepository.save(agent);

        callSimulator.simulateCallProcessing(call.getId(), agent.getId());
    }

    /**
     * Safety-net scheduled dispatch. Runs every N milliseconds to catch
     * any calls that may have been missed by the event-driven dispatch.
     */
    @Scheduled(fixedDelayString = "${simulation.dispatch-interval-ms:1000}")
    public void scheduledDispatch() {
        dispatch();
    }
}
