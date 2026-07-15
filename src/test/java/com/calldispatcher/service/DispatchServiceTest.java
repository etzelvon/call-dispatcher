package com.calldispatcher.service;

import com.calldispatcher.model.Agent;
import com.calldispatcher.model.AgentStatus;
import com.calldispatcher.model.Call;
import com.calldispatcher.model.CallStatus;
import com.calldispatcher.repository.AgentRepository;
import com.calldispatcher.repository.CallRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DispatchServiceTest {

    @Mock
    private AgentRepository agentRepository;

    @Mock
    private CallRepository callRepository;

    @Mock
    private CallSimulator callSimulator;

    private DispatchService dispatchService;

    @BeforeEach
    void setUp() {
        dispatchService = new DispatchService(agentRepository, callRepository, callSimulator);
    }

    @Test
    void dispatch_whenWaitingCallAndAvailableAgent_shouldAssign() {
        Call call = new Call("John", "555-0100");
        Agent agent = new Agent("Alice");

        when(callRepository.findTopByStatusOrderByCreatedAtAscIdAsc(CallStatus.WAITING))
                .thenReturn(Optional.of(call))
                .thenReturn(Optional.empty());
        when(agentRepository.findTopByStatusOrderByCreatedAtAscIdAsc(AgentStatus.AVAILABLE))
                .thenReturn(Optional.of(agent));

        dispatchService.dispatch();

        assertThat(call.getStatus()).isEqualTo(CallStatus.ASSIGNED);
        assertThat(call.getAssignedAgentId()).isEqualTo(agent.getId());
        assertThat(agent.getStatus()).isEqualTo(AgentStatus.BUSY);
        verify(callSimulator).simulateCallProcessing(call.getId(), agent.getId());
    }

    @Test
    void dispatch_whenNoWaitingCalls_shouldDoNothing() {
        when(callRepository.findTopByStatusOrderByCreatedAtAscIdAsc(CallStatus.WAITING))
                .thenReturn(Optional.empty());

        dispatchService.dispatch();

        verify(agentRepository, never()).findTopByStatusOrderByCreatedAtAscIdAsc(any());
        verify(callSimulator, never()).simulateCallProcessing(anyString(), anyString());
    }

    @Test
    void dispatch_whenNoAvailableAgents_shouldNotAssign() {
        Call call = new Call("John", "555-0100");

        when(callRepository.findTopByStatusOrderByCreatedAtAscIdAsc(CallStatus.WAITING))
                .thenReturn(Optional.of(call));
        when(agentRepository.findTopByStatusOrderByCreatedAtAscIdAsc(AgentStatus.AVAILABLE))
                .thenReturn(Optional.empty());

        dispatchService.dispatch();

        assertThat(call.getStatus()).isEqualTo(CallStatus.WAITING);
        verify(callSimulator, never()).simulateCallProcessing(anyString(), anyString());
    }

    @Test
    void dispatch_whenAllAgentsBusy_shouldNotAssign() {
        Call call = new Call("John", "555-0100");
        when(callRepository.findTopByStatusOrderByCreatedAtAscIdAsc(CallStatus.WAITING))
                .thenReturn(Optional.of(call));
        when(agentRepository.findTopByStatusOrderByCreatedAtAscIdAsc(AgentStatus.AVAILABLE))
                .thenReturn(Optional.empty());

        dispatchService.dispatch();

        assertThat(call.getStatus()).isEqualTo(CallStatus.WAITING);
    }

    @Test
    void dispatch_withMultipleWaitingCalls_shouldAssignAllUntilNoAvailableAgents() {
        Call call1 = new Call("A", "1");
        Call call2 = new Call("B", "2");
        Agent agent = new Agent("Alice");
        agent.setStatus(AgentStatus.AVAILABLE);

        when(callRepository.findTopByStatusOrderByCreatedAtAscIdAsc(CallStatus.WAITING))
                .thenReturn(Optional.of(call1))
                .thenReturn(Optional.of(call2))
                .thenReturn(Optional.empty());
        when(agentRepository.findTopByStatusOrderByCreatedAtAscIdAsc(AgentStatus.AVAILABLE))
                .thenReturn(Optional.of(agent))
                .thenReturn(Optional.empty());

        dispatchService.dispatch();

        assertThat(call1.getStatus()).isEqualTo(CallStatus.ASSIGNED);
        assertThat(call2.getStatus()).isEqualTo(CallStatus.WAITING);
        verify(callSimulator, times(1)).simulateCallProcessing(anyString(), anyString());
    }
}
