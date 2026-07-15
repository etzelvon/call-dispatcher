package com.calldispatcher.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "agents")
public class Agent {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AgentStatus status;

    @Version
    private Long version;

    @Column(nullable = false)
    private Instant createdAt;

    public Agent() {
        this.id = UUID.randomUUID().toString();
        this.status = AgentStatus.AVAILABLE;
        this.createdAt = Instant.now();
    }

    public Agent(String name) {
        this();
        this.name = name;
    }

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UUID.randomUUID().toString();
        }
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        if (this.status == null) {
            this.status = AgentStatus.AVAILABLE;
        }
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public AgentStatus getStatus() {
        return status;
    }

    public void setStatus(AgentStatus status) {
        if (status == null) {
            throw new com.calldispatcher.exception.InvalidStatusTransitionException(
                    "Agent status cannot be set to null");
        }
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
