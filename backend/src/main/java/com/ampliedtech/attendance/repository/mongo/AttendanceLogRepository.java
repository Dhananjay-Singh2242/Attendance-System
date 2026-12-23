package com.ampliedtech.attendance.repository.mongo;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.ampliedtech.attendance.document.AttendanceLog;

@Repository
public interface AttendanceLogRepository extends MongoRepository<AttendanceLog, String> {
}