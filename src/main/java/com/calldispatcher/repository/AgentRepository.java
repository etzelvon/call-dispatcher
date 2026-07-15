package com.calldispatcher.repository;

import com.calldispatcher.model.Agent;
import com.calldispatcher.model.AgentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AgentRepository extends JpaRepository<Agent, String> {

    List<Agent> findAllByStatus(AgentStatus status);

    Optional<Agent> findTopByStatusOrderByCreatedAtAscIdAsc(AgentStatus status);

    int countByStatus(AgentStatus status);
}
