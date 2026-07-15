package com.calldispatcher.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimulationPropertiesTest {

    @Test
    void validProperties_shouldNotThrow() {
        SimulationProperties props = new SimulationProperties();
        props.setCallDurationMinMs(3000);
        props.setCallDurationMaxMs(5000);
        props.setInitialAgentCount(5);
        props.setDispatchIntervalMs(1000);

        assertThatCode(props::validate).doesNotThrowAnyException();
    }

    @Test
    void negativeMinDuration_shouldThrow() {
        SimulationProperties props = new SimulationProperties();
        props.setCallDurationMinMs(-1);

        assertThatThrownBy(props::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("call-duration-min-ms");
    }

    @Test
    void negativeMaxDuration_shouldThrow() {
        SimulationProperties props = new SimulationProperties();
        props.setCallDurationMaxMs(0);

        assertThatThrownBy(props::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("call-duration-max-ms");
    }

    @Test
    void minGreaterThanMax_shouldThrow() {
        SimulationProperties props = new SimulationProperties();
        props.setCallDurationMinMs(5000);
        props.setCallDurationMaxMs(3000);

        assertThatThrownBy(props::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be <=");
    }

    @Test
    void negativeInitialAgentCount_shouldThrow() {
        SimulationProperties props = new SimulationProperties();
        props.setInitialAgentCount(-1);

        assertThatThrownBy(props::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("initial-agent-count");
    }

    @Test
    void zeroInitialAgentCount_shouldNotThrow() {
        SimulationProperties props = new SimulationProperties();
        props.setInitialAgentCount(0);
        props.setCallDurationMinMs(1000);
        props.setCallDurationMaxMs(2000);
        props.setDispatchIntervalMs(500);

        assertThatCode(props::validate).doesNotThrowAnyException();
    }

    @Test
    void nonPositiveDispatchInterval_shouldThrow() {
        SimulationProperties props = new SimulationProperties();
        props.setCallDurationMinMs(1000);
        props.setCallDurationMaxMs(2000);
        props.setDispatchIntervalMs(0);

        assertThatThrownBy(props::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("dispatch-interval-ms");
    }
}
