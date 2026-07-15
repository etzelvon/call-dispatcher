package com.calldispatcher.controller;

import com.calldispatcher.config.SimulationProperties;
import com.calldispatcher.dto.response.SystemStatusResponse;
import com.calldispatcher.model.Agent;
import com.calldispatcher.model.AgentStatus;
import com.calldispatcher.model.CallStatus;
import com.calldispatcher.repository.AgentRepository;
import com.calldispatcher.repository.CallRepository;
import com.calldispatcher.service.AgentService;
import com.calldispatcher.service.CallService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class MonitorController {

    private static final Logger log = LoggerFactory.getLogger(MonitorController.class);

    private final AgentService agentService;
    private final CallService callService;
    private final AgentRepository agentRepository;
    private final CallRepository callRepository;
    private final SimulationProperties simulationProperties;

    public MonitorController(AgentService agentService,
                             CallService callService,
                             AgentRepository agentRepository,
                             CallRepository callRepository,
                             SimulationProperties simulationProperties) {
        this.agentService = agentService;
        this.callService = callService;
        this.agentRepository = agentRepository;
        this.callRepository = callRepository;
        this.simulationProperties = simulationProperties;
    }

    @GetMapping("/monitor")
    public SystemStatusResponse getStatus() {
        return new SystemStatusResponse(
                callService.countAll(),
                callService.countByStatus(CallStatus.WAITING),
                callService.countByStatus(CallStatus.ASSIGNED),
                callService.countByStatus(CallStatus.COMPLETED),
                agentService.countByStatus(AgentStatus.AVAILABLE),
                agentService.countByStatus(AgentStatus.BUSY),
                agentService.countByStatus(AgentStatus.OFFLINE),
                agentService.getAllAgents().size(),
                Instant.now().toString()
        );
    }

    /**
     * Reset simulation: delete all calls and agents,
     * then re-create 5 default AVAILABLE agents.
     */
    @Transactional
    @PostMapping("/admin/reset")
    public Map<String, Object> resetSimulation() {
        log.info("Resetting simulation — clearing all calls and agents...");

        long deletedCalls = callRepository.count();
        callRepository.deleteAll();

        long deletedAgents = agentRepository.count();
        agentRepository.deleteAll();

        // Re-bootstrap agents using configured count (was hardcoded to 5)
        int agentCount = simulationProperties.getInitialAgentCount();
        for (int i = 1; i <= agentCount; i++) {
            Agent agent = new Agent("Agent-" + i);
            agentRepository.save(agent);
        }

        log.info("Simulation reset: {} calls deleted, {} agents re-created", deletedCalls, agentCount);
        return Map.of(
                "status", "ok",
                "deletedCalls", deletedCalls,
                "deletedAgents", deletedAgents,
                "recreatedAgents", agentCount
        );
    }
}
