package com.calldispatcher.dispatcher;

import com.calldispatcher.service.DispatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class AssignmentEventListener {

    private static final Logger log = LoggerFactory.getLogger(AssignmentEventListener.class);

    private final DispatchService dispatchService;

    public AssignmentEventListener(DispatchService dispatchService) {
        this.dispatchService = dispatchService;
    }

    @EventListener
    public void onAssignmentEvent(AssignmentEvent event) {
        log.debug("Assignment event received: type={}, agentId={}", event.type(), event.agentId());
        dispatchService.dispatch();
    }
}
