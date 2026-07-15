package com.calldispatcher.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "calls")
public class Call {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false)
    private String customerName;

    @Column(nullable = false)
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CallStatus status;

    @Column(length = 36)
    private String assignedAgentId;

    @Version
    private Long version;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant completedAt;

    public Call() {
        this.id = UUID.randomUUID().toString();
        this.status = CallStatus.WAITING;
        this.createdAt = Instant.now();
    }

    public Call(String customerName, String phoneNumber) {
        this();
        this.customerName = customerName;
        this.phoneNumber = phoneNumber;
    }

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UUID.randomUUID().toString();
        }
        if (this.status == null) {
            this.status = CallStatus.WAITING;
        }
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public CallStatus getStatus() {
        return status;
    }

    public void setStatus(CallStatus newStatus) {
        if (newStatus == null) {
            throw new com.calldispatcher.exception.InvalidStatusTransitionException(
                    "Status cannot be set to null");
        }
        if (this.status == CallStatus.COMPLETED && newStatus != CallStatus.COMPLETED) {
            throw new com.calldispatcher.exception.InvalidStatusTransitionException(
                    "Cannot change call status from COMPLETED to " + newStatus);
        }
        if (this.status == CallStatus.WAITING && newStatus == CallStatus.COMPLETED) {
            throw new com.calldispatcher.exception.InvalidStatusTransitionException(
                    "Cannot skip directly from WAITING to COMPLETED");
        }
        if (this.status == CallStatus.ASSIGNED && newStatus == CallStatus.WAITING) {
            throw new com.calldispatcher.exception.InvalidStatusTransitionException(
                    "Cannot move ASSIGNED call back to WAITING");
        }
        this.status = newStatus;
    }

    public String getAssignedAgentId() {
        return assignedAgentId;
    }

    public void setAssignedAgentId(String assignedAgentId) {
        this.assignedAgentId = assignedAgentId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }
}
