package com.calldispatcher.service;

import com.calldispatcher.exception.CallNotFoundException;
import com.calldispatcher.model.Call;
import com.calldispatcher.model.CallStatus;
import com.calldispatcher.repository.CallRepository;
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
class CallServiceTest {

    @Mock
    private CallRepository callRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private CallService callService;

    @BeforeEach
    void setUp() {
        callService = new CallService(callRepository, eventPublisher);
    }

    @Test
    void createCall_shouldReturnWaitingStatus() {
        when(callRepository.save(any(Call.class))).thenAnswer(i -> i.getArgument(0));

        Call call = callService.createCall("John", "555-0100");

        assertThat(call.getCustomerName()).isEqualTo("John");
        assertThat(call.getPhoneNumber()).isEqualTo("555-0100");
        assertThat(call.getStatus()).isEqualTo(CallStatus.WAITING);
        assertThat(call.getAssignedAgentId()).isNull();
    }

    @Test
    void createCall_shouldPublishEvent() {
        when(callRepository.save(any(Call.class))).thenAnswer(i -> i.getArgument(0));

        callService.createCall("John", "555-0100");

        verify(eventPublisher, atLeastOnce()).publishEvent(any(Object.class));
    }

    @Test
    void getCall_whenNotFound_shouldThrow() {
        when(callRepository.findById("nonexistent")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> callService.getCall("nonexistent"))
                .isInstanceOf(CallNotFoundException.class);
    }

    @Test
    void getCall_whenFound_shouldReturn() {
        Call call = new Call("John", "555-0100");
        when(callRepository.findById(call.getId())).thenReturn(Optional.of(call));

        Call result = callService.getCall(call.getId());

        assertThat(result).isEqualTo(call);
    }

    @Test
    void getCallsByStatus_shouldReturnFiltered() {
        var waitingCalls = List.of(new Call("A", "1"), new Call("B", "2"));
        when(callRepository.findAllByStatus(CallStatus.WAITING)).thenReturn(waitingCalls);

        List<Call> result = callService.getCallsByStatus(CallStatus.WAITING);

        assertThat(result).hasSize(2);
    }
}
