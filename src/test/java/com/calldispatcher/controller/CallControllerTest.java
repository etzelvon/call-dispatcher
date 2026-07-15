package com.calldispatcher.controller;

import com.calldispatcher.dto.request.CreateCallRequest;
import com.calldispatcher.exception.CallNotFoundException;
import com.calldispatcher.model.Call;
import com.calldispatcher.model.CallStatus;
import com.calldispatcher.service.CallService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CallController.class)
class CallControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CallService callService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createCall_shouldReturn201() throws Exception {
        Call call = new Call("John", "555-0100");
        when(callService.createCall("John", "555-0100")).thenReturn(call);

        mockMvc.perform(post("/api/calls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCallRequest("John", "555-0100"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerName").value("John"))
                .andExpect(jsonPath("$.status").value("WAITING"));
    }

    @Test
    void createCall_withEmptyName_shouldReturn400() throws Exception {
        mockMvc.perform(post("/api/calls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCallRequest("", "555-0100"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getCall_notFound_shouldReturn404() throws Exception {
        when(callService.getCall("nonexistent"))
                .thenThrow(new CallNotFoundException("nonexistent"));

        mockMvc.perform(get("/api/calls/nonexistent"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getWaitingCalls_shouldReturn200() throws Exception {
        when(callService.getCallsByStatus(CallStatus.WAITING))
                .thenReturn(List.of(new Call("A", "1"), new Call("B", "2")));

        mockMvc.perform(get("/api/calls/waiting"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void getActiveCalls_shouldReturn200() throws Exception {
        when(callService.getCallsByStatus(CallStatus.ASSIGNED))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/calls/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getCompletedCalls_shouldReturn200() throws Exception {
        when(callService.getCallsByStatus(CallStatus.COMPLETED))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/calls/completed"))
                .andExpect(status().isOk());
    }

    @Test
    void exportCompletedCallsCsv_shouldReturn200() throws Exception {
        Call call = new Call("Ahmet", "555-1234");
        call.setStatus(CallStatus.ASSIGNED);
        call.setStatus(CallStatus.COMPLETED);
        call.setAssignedAgentId("agent-1");
        when(callService.getCallsByStatus(CallStatus.COMPLETED))
                .thenReturn(List.of(call));

        mockMvc.perform(get("/api/calls/completed/csv"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/csv;charset=UTF-8"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ahmet")));
    }
}
