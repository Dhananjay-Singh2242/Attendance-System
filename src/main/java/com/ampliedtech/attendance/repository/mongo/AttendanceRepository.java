package com.ampliedtech.attendance.repository.mongo;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Aggregation;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import com.ampliedtech.attendance.document.AttendanceDocument;

@Repository
public interface AttendanceRepository extends MongoRepository<AttendanceDocument, String> {
    Optional<AttendanceDocument> findByKeycloakIdAndDate(String keycloakId, LocalDate date);
    Page<AttendanceDocument> findByEmailAndDate(String email, Pageable pageable);
    List<AttendanceDocument> findAllByKeycloakIdOrderByDateDesc(String keycloakId);
    Optional<AttendanceDocument> findFirstByKeycloakIdOrderByDateAsc(String keycloakId);
    List<AttendanceDocument> findByDate(LocalDate date);

    // Explicit because derived "Between" queries leave out both end dates
    @Query("{ 'date': { $gte: ?0, $lte: ?1 } }")
    List<AttendanceDocument> findByDateRange(LocalDate from, LocalDate to);

    @Query("{ 'keycloakId': ?0, 'date': { $gte: ?1, $lte: ?2 } }")
    List<AttendanceDocument> findByKeycloakIdAndDateRange(String keycloakId, LocalDate from, LocalDate to);

    @Aggregation("{ $group: { _id: '$keycloakId', firstDate: { $min: '$date' } } }")
    List<FirstAttendance> findFirstAttendances();

    /** id is the employee's keycloakId */
    record FirstAttendance(String id, LocalDate firstDate) {
    }
}
