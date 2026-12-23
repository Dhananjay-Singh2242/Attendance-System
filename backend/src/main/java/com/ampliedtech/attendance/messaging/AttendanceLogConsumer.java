package com.ampliedtech.attendance.messaging;

import static net.logstash.logback.argument.StructuredArguments.kv;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import com.ampliedtech.attendance.document.AttendanceLog;
import com.ampliedtech.attendance.logging.LoggingConstants;
import com.ampliedtech.attendance.repository.mongo.AttendanceLogRepository;
import com.ampliedtech.attendance.config.RabbitMqConfig;

@Component
public class AttendanceLogConsumer {
    private static final Logger log = LoggerFactory.getLogger(AttendanceLogConsumer.class);
    private final AttendanceLogRepository attendanceLogRepository;

    public AttendanceLogConsumer(AttendanceLogRepository attendanceLogRepository) {
        this.attendanceLogRepository = attendanceLogRepository;
    }

    @RabbitListener(queues = RabbitMqConfig.LOG_QUEUE)
    public void consume(AttendanceEvent event,
                        @Header(name = LoggingConstants.REQUEST_ID_HEADER, required = false) String requestId) {
        if (requestId != null) {
            MDC.put(LoggingConstants.MDC_REQUEST_ID, requestId);
        }
        if (event.getKeycloakId() != null) {
            MDC.put(LoggingConstants.MDC_USER_ID, event.getKeycloakId());
        }
        try {
            AttendanceLog attendanceLog = new AttendanceLog();
            attendanceLog.setUserId(event.getKeycloakId());
            attendanceLog.setEmail(event.getEmail());
            attendanceLog.setAction(event.getAction());
            attendanceLog.setTime(event.getTime());

            attendanceLogRepository.save(attendanceLog);
            log.debug("Attendance event stored {}", kv("action", event.getAction()));
        } finally {
            MDC.remove(LoggingConstants.MDC_REQUEST_ID);
            MDC.remove(LoggingConstants.MDC_USER_ID);
        }
    }
}
