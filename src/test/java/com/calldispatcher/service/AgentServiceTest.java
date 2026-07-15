package com.calldispatcher.service;

import com.calldispatcher.exception.AgentIsBusyException;
import com.calldispatcher.exception.AgentNotFoundException;
import com.calldispatcher.exception.InvalidStatusTransitionException;
import com.calldispatcher.model.Agent;
import com.calldispatcher.model.AgentStatus;
import com.calldispatcher.repository.AgentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AgentServiceTest {

    @Mock
    private AgentRepository agentRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private AgentService agentService;

    @BeforeEach
    void setUp() {
        agentService = new AgentService(agentRepository, eventPublisher);
    }

    @Test
    void createAgent_shouldReturnAgentWithAvailableStatus() {
        when(agentRepository.save(any(Agent.class))).thenAnswer(i -> i.getArgument(0));

        Agent agent = agentService.createAgent("Alice");

        assertThat(agent.getName()).isEqualTo("Alice");
        assertThat(agent.getStatus()).isEqualTo(AgentStatus.AVAILABLE);
        assertThat(agent.getId()).isNotNull();
    }

    @Test
    void removeAgent_whenAvailable_shouldSucceed() {
        Agent agent = new Agent("Alice");
        when(agentRepository.findById(agent.getId())).thenReturn(Optional.of(agent));

        agentService.removeAgent(agent.getId());

        verify(agentRepository).delete(agent);
    }

    @Test
    void removeAgent_whenOffline_shouldSucceed() {
        Agent agent = new Agent("Alice");
        agent.setStatus(AgentStatus.OFFLINE);
        when(agentRepository.findById(agent.getId())).thenReturn(Optional.of(agent));

        agentService.removeAgent(agent.getId());

        verify(agentRepository).delete(agent);
    }

    @Test
    void removeAgent_whenBusy_shouldThrow() {
        Agent agent = new Agent("Alice");
        agent.setStatus(AgentStatus.BUSY);
        when(agentRepository.findById(agent.getId())).thenReturn(Optional.of(agent));

        assertThatThrownBy(() -> agentService.removeAgent(agent.getId()))
                .isInstanceOf(AgentIsBusyException.class);

        verify(agentRepository, never()).delete(any());
    }

    @Test
    void removeAgent_whenNotFound_shouldThrow() {
        when(agentRepository.findById("nonexistent")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> agentService.removeAgent("nonexistent"))
                .isInstanceOf(AgentNotFoundException.class);
    }

    @Test
    void releaseAgent_whenBusy_shouldSetAvailableAndPublishEvent() {
        Agent agent = new Agent("Alice");
        agent.setStatus(AgentStatus.BUSY);
        when(agentRepository.findById(agent.getId())).thenReturn(Optional.of(agent));
        when(agentRepository.save(any(Agent.class))).thenAnswer(i -> i.getArgument(0));

        agentService.releaseAgent(agent.getId());

        assertThat(agent.getStatus()).isEqualTo(AgentStatus.AVAILABLE);
        verify(agentRepository).save(agent);
        verify(eventPublisher, atLeastOnce()).publishEvent(any(Object.class));
    }

    @Test
    void releaseAgent_whenAlreadyAvailable_shouldDoNothing() {
        Agent agent = new Agent("Alice");
        agent.setStatus(AgentStatus.AVAILABLE);
        when(agentRepository.findById(agent.getId())).thenReturn(Optional.of(agent));

        agentService.releaseAgent(agent.getId());

        verify(agentRepository, never()).save(any());
    }

    @Test
    void updateStatus_toAvailable_shouldPublishEvent() {
        Agent agent = new Agent("Alice");
        agent.setStatus(AgentStatus.OFFLINE);
        when(agentRepository.findById(agent.getId())).thenReturn(Optional.of(agent));
        when(agentRepository.save(any(Agent.class))).thenAnswer(i -> i.getArgument(0));

        Agent result = agentService.updateStatus(agent.getId(), AgentStatus.AVAILABLE);

        assertThat(result.getStatus()).isEqualTo(AgentStatus.AVAILABLE);
        verify(eventPublisher, atLeastOnce()).publishEvent(any(Object.class));
    }

    @Test
    void updateStatus_busyToOffline_shouldThrow() {
        Agent agent = new Agent("Alice");
        agent.setStatus(AgentStatus.BUSY);
        when(agentRepository.findById(agent.getId())).thenReturn(Optional.of(agent));

        assertThatThrownBy(() -> agentService.updateStatus(agent.getId(), AgentStatus.OFFLINE))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void getAgentsByStatus_shouldReturnFiltered() {
        var available = List.of(new Agent("A"), new Agent("B"));
        when(agentRepository.findAllByStatus(AgentStatus.AVAILABLE)).thenReturn(available);

        List<Agent> result = agentService.getAgentsByStatus(AgentStatus.AVAILABLE);

        assertThat(result).hasSize(2);
    }
}
