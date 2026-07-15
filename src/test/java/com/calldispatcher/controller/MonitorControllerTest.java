package com.calldispatcher.controller;

import com.calldispatcher.config.SimulationProperties;
import com.calldispatcher.repository.AgentRepository;
import com.calldispatcher.repository.CallRepository;
import com.calldispatcher.service.AgentService;
import com.calldispatcher.service.CallService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MonitorController.class)
class MonitorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AgentService agentService;

    @MockitoBean
    private CallService callService;

    @MockitoBean
    private AgentRepository agentRepository;

    @MockitoBean
    private CallRepository callRepository;

    @MockitoBean
    private SimulationProperties simulationProperties;

    @Test
    void getStatus_shouldReturnCompleteSnapshot() throws Exception {
        when(callService.countAll()).thenReturn(10);
        when(agentService.getAllAgents()).thenReturn(java.util.List.of());

        mockMvc.perform(get("/api/monitor"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCalls").value(10))
                .andExpect(jsonPath("$.totalAgents").value(0))
                .andExpect(jsonPath("$.timestamp").exists());
    }
}
