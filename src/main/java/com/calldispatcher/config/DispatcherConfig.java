package com.calldispatcher.config;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Configuration
@EnableConfigurationProperties(SimulationProperties.class)
public class DispatcherConfig {

    private static final Logger log = LoggerFactory.getLogger(DispatcherConfig.class);

    private ScheduledExecutorService scheduler;

    /**
     * Thread pool for simulated call processing tasks.
     * Each call runs as a scheduled task, releasing the API thread immediately.
     */
    @Bean
    public ScheduledExecutorService scheduledExecutorService() {
        scheduler = Executors.newScheduledThreadPool(10, r -> {
            Thread t = new Thread(r, "call-simulator");
            t.setDaemon(true);
            return t;
        });
        return scheduler;
    }

    /**
     * Graceful shutdown: waits up to 15 seconds for in-flight call
     * simulations to complete before terminating the thread pool.
     */
    @PreDestroy
    public void shutdown() {
        if (scheduler != null) {
            log.info("Shutting down call simulator thread pool...");
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(15, TimeUnit.SECONDS)) {
                    log.warn("Call simulator thread pool did not terminate in time, forcing shutdown");
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                log.warn("Interrupted during shutdown, forcing termination");
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
}
