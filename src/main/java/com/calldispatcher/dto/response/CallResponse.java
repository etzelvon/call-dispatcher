package com.calldispatcher.dto.response;

import com.calldispatcher.model.Call;
import com.calldispatcher.model.CallStatus;

import java.time.Instant;

public record CallResponse(
        String id,
        String customerName,
        String phoneNumber,
        CallStatus status,
        String assignedAgentId,
        Instant createdAt,
        Instant completedAt
) {
    public static CallResponse from(Call call) {
        return new CallResponse(
                call.getId(),
                call.getCustomerName(),
                call.getPhoneNumber(),
                call.getStatus(),
                call.getAssignedAgentId(),
                call.getCreatedAt(),
                call.getCompletedAt()
        );
    }
}
