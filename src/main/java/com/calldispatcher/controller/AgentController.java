package com.calldispatcher.controller;

import com.calldispatcher.dto.request.CreateAgentRequest;
import com.calldispatcher.dto.request.UpdateAgentStatusRequest;
import com.calldispatcher.dto.response.AgentResponse;
import com.calldispatcher.model.AgentStatus;
import com.calldispatcher.service.AgentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/agents")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AgentResponse createAgent(@Valid @RequestBody CreateAgentRequest request) {
        return AgentResponse.from(agentService.createAgent(request.name()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeAgent(@PathVariable String id) {
        agentService.removeAgent(id);
    }

    @PatchMapping("/{id}/status")
    public AgentResponse updateStatus(@PathVariable String id,
                                      @Valid @RequestBody UpdateAgentStatusRequest request) {
        return AgentResponse.from(agentService.updateStatus(id, request.status()));
    }

    @GetMapping
    public List<AgentResponse> listAgents(@RequestParam(required = false) AgentStatus status) {
        var agents = status != null
                ? agentService.getAgentsByStatus(status)
                : agentService.getAllAgents();
        return agents.stream().map(AgentResponse::from).toList();
    }

    @GetMapping("/{id}")
    public AgentResponse getAgent(@PathVariable String id) {
        return AgentResponse.from(agentService.getAgent(id));
    }
}
