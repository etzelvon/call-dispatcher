package com.calldispatcher.service;

import com.calldispatcher.dispatcher.AssignmentEvent;
import com.calldispatcher.exception.CallNotFoundException;
import com.calldispatcher.model.Call;
import com.calldispatcher.model.CallStatus;
import com.calldispatcher.repository.CallRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CallService {

    private static final Logger log = LoggerFactory.getLogger(CallService.class);

    private final CallRepository callRepository;
    private final ApplicationEventPublisher eventPublisher;

    public CallService(CallRepository callRepository, ApplicationEventPublisher eventPublisher) {
        this.callRepository = callRepository;
        this.eventPublisher = eventPublisher;
    }

    public Call createCall(String customerName, String phoneNumber) {
        Call call = new Call(customerName, phoneNumber);
        callRepository.save(call);
        log.info("Call created: id={}, customer={}, status=WAITING",
                call.getId(), call.getCustomerName());

        eventPublisher.publishEvent(AssignmentEvent.callCreated());
        return call;
    }

    public Call getCall(String id) {
        return callRepository.findById(id)
                .orElseThrow(() -> new CallNotFoundException(id));
    }

    public List<Call> getAllCalls() {
        return callRepository.findAll();
    }

    public List<Call> getCallsByStatus(CallStatus status) {
        return callRepository.findAllByStatus(status);
    }

    public int countByStatus(CallStatus status) {
        return callRepository.countByStatus(status);
    }

    public int countAll() {
        return (int) callRepository.count();
    }
}
