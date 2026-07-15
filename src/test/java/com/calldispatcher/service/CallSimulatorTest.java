package com.calldispatcher.service;

import com.calldispatcher.config.SimulationProperties;
import com.calldispatcher.dispatcher.AssignmentEvent;
import com.calldispatcher.model.Agent;
import com.calldispatcher.model.AgentStatus;
import com.calldispatcher.model.Call;
import com.calldispatcher.model.CallStatus;
import com.calldispatcher.repository.CallRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CallSimulatorTest {

    @Mock
    private CallRepository callRepository;

    @Mock
    private AgentService agentService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private ScheduledExecutorService scheduler;

    private SimulationProperties properties;
    private CallSimulator callSimulator;

    @BeforeEach
    void setUp() {
        properties = new SimulationProperties();
        properties.setCallDurationMinMs(3000);
        properties.setCallDurationMaxMs(5000);
        callSimulator = new CallSimulator(callRepository, agentService,
                properties, scheduler, eventPublisher);
    }

    @Test
    void simulateCallProcessing_shouldScheduleTask() {
        Call call = new Call("John", "555-0100");
        Agent agent = new Agent("Alice");

        callSimulator.simulateCallProcessing(call.getId(), agent.getId());

        verify(scheduler).schedule(any(Runnable.class), anyLong(), eq(TimeUnit.MILLISECONDS));
    }

    @Test
    void completeCall_shouldSetCallCompletedAndReleaseAgent() {
        Call call = new Call("John", "555-0100");
        call.setStatus(CallStatus.ASSIGNED);
        call.setAssignedAgentId("agent-1");

        Agent agent = new Agent("Alice");
        agent.setStatus(AgentStatus.BUSY);

        when(callRepository.findById(call.getId())).thenReturn(Optional.of(call));

        callSimulator.completeCall(call.getId(), agent.getId());

        assertThat(call.getStatus()).isEqualTo(CallStatus.COMPLETED);
        assertThat(call.getCompletedAt()).isNotNull();
        verify(callRepository).save(call);
        verify(agentService).releaseAgent(agent.getId());
        verify(eventPublisher).publishEvent(any(AssignmentEvent.class));
    }

    @Test
    void completeCall_whenAlreadyCompleted_shouldNotProcessAgain() {
        Call call = new Call("John", "555-0100");
        call.setStatus(CallStatus.ASSIGNED);
        call.setStatus(CallStatus.COMPLETED);

        when(callRepository.findById(call.getId())).thenReturn(Optional.of(call));

        callSimulator.completeCall(call.getId(), "any-agent");

        verify(callRepository, never()).save(any(Call.class));
        verify(agentService, never()).releaseAgent(anyString());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void completeCall_whenCallNotFound_shouldNotThrow() {
        when(callRepository.findById("missing")).thenReturn(Optional.empty());

        // Should not throw
        callSimulator.completeCall("missing", "any-agent");

        verify(callRepository, never()).save(any(Call.class));
    }
}
