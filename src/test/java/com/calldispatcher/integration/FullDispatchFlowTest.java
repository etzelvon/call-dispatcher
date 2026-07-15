package com.calldispatcher.integration;

import com.calldispatcher.dto.request.CreateCallRequest;
import com.calldispatcher.dto.response.CallResponse;
import com.calldispatcher.dto.response.SystemStatusResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class FullDispatchFlowTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void applicationShouldStartWith5Agents() {
        ResponseEntity<SystemStatusResponse> response = restTemplate.getForEntity(
                "/api/monitor", SystemStatusResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        SystemStatusResponse status = response.getBody();
        assertThat(status).isNotNull();
        assertThat(status.totalAgents()).isEqualTo(5);
        assertThat(status.availableAgents()).isEqualTo(5);
    }

    @Test
    void createCall_shouldAutoAssignAndComplete() {
        // Create a call
        ResponseEntity<CallResponse> createResponse = restTemplate.postForEntity(
                "/api/calls",
                new CreateCallRequest("Integration Test", "555-9999"),
                CallResponse.class);

        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        CallResponse call = createResponse.getBody();
        assertThat(call).isNotNull();
        assertThat(call.customerName()).isEqualTo("Integration Test");

        String callId = call.id();

        // Wait for the call to be assigned and then completed (max 10 seconds)
        await().atMost(Duration.ofSeconds(10))
                .pollInterval(Duration.ofMillis(500))
                .until(() -> {
                    ResponseEntity<CallResponse> getResp = restTemplate.getForEntity(
                            "/api/calls/" + callId, CallResponse.class);
                    return getResp.getBody() != null
                            && "COMPLETED".equals(getResp.getBody().status().name());
                });

        // Verify the call is completed
        ResponseEntity<CallResponse> finalCall = restTemplate.getForEntity(
                "/api/calls/" + callId, CallResponse.class);
        assertThat(finalCall.getBody().status().name()).isEqualTo("COMPLETED");

        // Verify agent returned to available
        ResponseEntity<SystemStatusResponse> monitor = restTemplate.getForEntity(
                "/api/monitor", SystemStatusResponse.class);
        assertThat(monitor.getBody().availableAgents()).isEqualTo(5);
        assertThat(monitor.getBody().completedCalls()).isEqualTo(1);
    }

    @Test
    void createMultipleCalls_shouldQueueAndProcess() {
        // Create 7 calls (more than the 5 agents)
        for (int i = 0; i < 7; i++) {
            restTemplate.postForEntity("/api/calls",
                    new CreateCallRequest("Customer " + i, "555-000" + i),
                    CallResponse.class);
        }

        // Wait for all calls to be completed
        await().atMost(Duration.ofSeconds(20))
                .pollInterval(Duration.ofSeconds(1))
                .until(() -> {
                    ResponseEntity<SystemStatusResponse> resp = restTemplate.getForEntity(
                            "/api/monitor", SystemStatusResponse.class);
                    SystemStatusResponse status = resp.getBody();
                    return status != null && status.completedCalls() == 7;
                });

        // Verify final state
        ResponseEntity<SystemStatusResponse> monitor = restTemplate.getForEntity(
                "/api/monitor", SystemStatusResponse.class);
        SystemStatusResponse status = monitor.getBody();
        assertThat(status).isNotNull();
        assertThat(status.completedCalls()).isEqualTo(7);
        assertThat(status.waitingCalls()).isEqualTo(0);
        assertThat(status.activeCalls()).isEqualTo(0);
        assertThat(status.availableAgents()).isEqualTo(5);
    }
}
