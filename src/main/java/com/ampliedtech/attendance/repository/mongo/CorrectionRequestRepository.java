package com.ampliedtech.attendance.repository.mongo;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.ampliedtech.attendance.document.CorrectionRequest;
import com.ampliedtech.attendance.enums.RequestStatus;

public interface CorrectionRequestRepository extends MongoRepository<CorrectionRequest, String> {
    List<CorrectionRequest> findByKeycloakIdOrderByCreatedAtDesc(String keycloakId);
    List<CorrectionRequest> findByStatusOrderByCreatedAtAsc(RequestStatus status);
    List<CorrectionRequest> findTop100ByStatusInOrderByDecidedAtDesc(Collection<RequestStatus> statuses);
    boolean existsByKeycloakIdAndDateAndStatus(String keycloakId, LocalDate date, RequestStatus status);
}
