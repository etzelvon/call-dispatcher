package com.calldispatcher.controller;

import com.calldispatcher.dto.request.CreateAgentRequest;
import com.calldispatcher.dto.request.UpdateAgentStatusRequest;
import com.calldispatcher.exception.AgentNotFoundException;
import com.calldispatcher.model.Agent;
import com.calldispatcher.model.AgentStatus;
import com.calldispatcher.service.AgentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AgentController.class)
class AgentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AgentService agentService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createAgent_shouldReturn201() throws Exception {
        Agent agent = new Agent("Alice");
        when(agentService.createAgent("Alice")).thenReturn(agent);

        mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateAgentRequest("Alice"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Alice"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));
    }

    @Test
    void createAgent_withEmptyName_shouldReturn400() throws Exception {
        mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateAgentRequest(""))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteAgent_shouldReturn204() throws Exception {
        mockMvc.perform(delete("/api/agents/some-id"))
                .andExpect(status().isNoContent());
    }

    @Test
    void getAgent_notFound_shouldReturn404() throws Exception {
        when(agentService.getAgent("nonexistent"))
                .thenThrow(new AgentNotFoundException("nonexistent"));

        mockMvc.perform(get("/api/agents/nonexistent"))
                .andExpect(status().isNotFound());
    }

    @Test
    void listAgents_shouldReturn200() throws Exception {
        when(agentService.getAllAgents()).thenReturn(List.of(new Agent("A"), new Agent("B")));

        mockMvc.perform(get("/api/agents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void updateStatus_shouldReturn200() throws Exception {
        Agent agent = new Agent("Alice");
        agent.setStatus(AgentStatus.OFFLINE);
        when(agentService.updateStatus(eq(agent.getId()), eq(AgentStatus.OFFLINE)))
                .thenReturn(agent);

        mockMvc.perform(patch("/api/agents/" + agent.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateAgentStatusRequest(AgentStatus.OFFLINE))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OFFLINE"));
    }
}
