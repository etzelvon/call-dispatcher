package com.calldispatcher.service;

import com.calldispatcher.dispatcher.AssignmentEvent;
import com.calldispatcher.exception.AgentIsBusyException;
import com.calldispatcher.exception.AgentNotFoundException;
import com.calldispatcher.exception.InvalidStatusTransitionException;
import com.calldispatcher.model.Agent;
import com.calldispatcher.model.AgentStatus;
import com.calldispatcher.repository.AgentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class AgentService {

    private static final Logger log = LoggerFactory.getLogger(AgentService.class);

    private final AgentRepository agentRepository;
    private final ApplicationEventPublisher eventPublisher;

    public AgentService(AgentRepository agentRepository, ApplicationEventPublisher eventPublisher) {
        this.agentRepository = agentRepository;
        this.eventPublisher = eventPublisher;
    }

    public Agent createAgent(String name) {
        Agent agent = new Agent(name);
        agent = agentRepository.save(agent);
        log.info("Agent created: id={}, name={}", agent.getId(), agent.getName());
        return agent;
    }

    public void removeAgent(String id) {
        Agent agent = agentRepository.findById(id)
                .orElseThrow(() -> new AgentNotFoundException(id));

        if (agent.getStatus() == AgentStatus.BUSY) {
            throw new AgentIsBusyException(id);
        }

        agentRepository.delete(agent);
        log.info("Agent removed: id={}", id);
    }

    public Agent updateStatus(String id, AgentStatus newStatus) {
        Agent agent = agentRepository.findById(id)
                .orElseThrow(() -> new AgentNotFoundException(id));

        AgentStatus current = agent.getStatus();
        validateTransition(current, newStatus);

        agent.setStatus(newStatus);
        agent = agentRepository.save(agent);

        log.info("Agent status changed: id={}, name={}, {} -> {}",
                agent.getId(), agent.getName(), current, newStatus);

        if (newStatus == AgentStatus.AVAILABLE) {
            eventPublisher.publishEvent(AssignmentEvent.agentAvailable(agent.getId()));
        }

        return agent;
    }

    /**
     * Force-release a BUSY agent. Use when an agent is stuck BUSY
     * (e.g., its assigned call was externally deleted). Unlike
     * updateStatus(), this allows BUSY → AVAILABLE transition.
     *
     * Also publishes AGENT_AVAILABLE event to trigger dispatch.
     */
    public void forceReleaseAgent(String agentId) {
        Agent agent = agentRepository.findById(agentId)
                .orElseThrow(() -> new AgentNotFoundException(agentId));

        if (agent.getStatus() == AgentStatus.BUSY) {
            agent.setStatus(AgentStatus.AVAILABLE);
            agentRepository.save(agent);
            log.info("Agent force-released: id={}, name={}", agent.getId(), agent.getName());
            eventPublisher.publishEvent(AssignmentEvent.agentAvailable(agentId));
        }
    }

    public void releaseAgent(String agentId) {
        Agent agent = agentRepository.findById(agentId).orElse(null);
        if (agent != null && agent.getStatus() == AgentStatus.BUSY) {
            agent.setStatus(AgentStatus.AVAILABLE);
            agentRepository.save(agent);
            log.info("Agent released after call completion: id={}, name={}",
                    agent.getId(), agent.getName());
            eventPublisher.publishEvent(AssignmentEvent.agentAvailable(agentId));
        }
    }

    @Transactional(readOnly = true)
    public Agent getAgent(String id) {
        return agentRepository.findById(id)
                .orElseThrow(() -> new AgentNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Agent> getAllAgents() {
        return agentRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Agent> getAgentsByStatus(AgentStatus status) {
        return agentRepository.findAllByStatus(status);
    }

    @Transactional(readOnly = true)
    public int countByStatus(AgentStatus status) {
        return agentRepository.countByStatus(status);
    }

    private void validateTransition(AgentStatus current, AgentStatus target) {
        if (current == target) {
            return;
        }
        if (current == AgentStatus.BUSY && target == AgentStatus.AVAILABLE) {
            throw new InvalidStatusTransitionException(
                    "Cannot manually set BUSY agent to AVAILABLE. " +
                    "The agent will become AVAILABLE automatically when the current call completes.");
        }
        if (current == AgentStatus.BUSY && target == AgentStatus.OFFLINE) {
            throw new InvalidStatusTransitionException(
                    "Cannot set BUSY agent to OFFLINE. Wait for current call to complete.");
        }
        if (current == AgentStatus.OFFLINE && target == AgentStatus.BUSY) {
            throw new InvalidStatusTransitionException(
                    "Cannot set OFFLINE agent to BUSY. Set to AVAILABLE first.");
        }
    }
}
