package com.ampliedtech.attendance.repository.mongo;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import com.ampliedtech.attendance.document.LeaveRequest;
import com.ampliedtech.attendance.enums.RequestStatus;

public interface LeaveRequestRepository extends MongoRepository<LeaveRequest, String> {
    List<LeaveRequest> findByKeycloakIdOrderByCreatedAtDesc(String keycloakId);
    List<LeaveRequest> findByStatusOrderByCreatedAtAsc(RequestStatus status);
    List<LeaveRequest> findTop100ByStatusInOrderByDecidedAtDesc(Collection<RequestStatus> statuses);

    /** Approved leave touching the range, both dates included */
    @Query("{ 'status': 'APPROVED', 'from': { $lte: ?1 }, 'to': { $gte: ?0 } }")
    List<LeaveRequest> findApprovedBetween(LocalDate from, LocalDate to);

    @Query("{ 'keycloakId': ?0, 'status': 'APPROVED', 'from': { $lte: ?2 }, 'to': { $gte: ?1 } }")
    List<LeaveRequest> findApprovedBetween(String keycloakId, LocalDate from, LocalDate to);
}
