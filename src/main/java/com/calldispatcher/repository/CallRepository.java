package com.calldispatcher.repository;

import com.calldispatcher.model.Call;
import com.calldispatcher.model.CallStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CallRepository extends JpaRepository<Call, String> {

    List<Call> findAllByStatus(CallStatus status);

    Optional<Call> findTopByStatusOrderByCreatedAtAscIdAsc(CallStatus status);

    int countByStatus(CallStatus status);
}
