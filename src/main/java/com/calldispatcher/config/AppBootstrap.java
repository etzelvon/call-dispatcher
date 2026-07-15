package com.calldispatcher.config;

import com.calldispatcher.model.Agent;
import com.calldispatcher.repository.AgentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class AppBootstrap implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AppBootstrap.class);

    private final AgentRepository agentRepository;
    private final SimulationProperties properties;

    public AppBootstrap(AgentRepository agentRepository, SimulationProperties properties) {
        this.agentRepository = agentRepository;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        if (agentRepository.findAll().isEmpty()) {
            int count = properties.getInitialAgentCount();
            log.info("Bootstrapping {} initial agents...", count);
            for (int i = 1; i <= count; i++) {
                Agent agent = new Agent("Agent-" + i);
                agentRepository.save(agent);
                log.info("  Created: id={}, name={}", agent.getId(), agent.getName());
            }
        }
    }
}
