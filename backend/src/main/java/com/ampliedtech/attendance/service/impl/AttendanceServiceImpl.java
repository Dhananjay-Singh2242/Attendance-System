package com.ampliedtech.attendance.service.impl;

import com.ampliedtech.attendance.service.AttendanceService;
import com.ampliedtech.attendance.service.UserService;

import static net.logstash.logback.argument.StructuredArguments.kv;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.ampliedtech.attendance.constants.AttendanceConstants;
import com.ampliedtech.attendance.document.AttendanceDocument;
import com.ampliedtech.attendance.document.AttendanceSession;
import com.ampliedtech.attendance.enums.AttendanceStatus;
import com.ampliedtech.attendance.entity.User;
import com.ampliedtech.attendance.messaging.AttendanceEvent;
import com.ampliedtech.attendance.exception.AlreadyCheckedInException;
import com.ampliedtech.attendance.exception.NoActiveCheckInException;
import com.ampliedtech.attendance.repository.mongo.AttendanceRepository;
import com.ampliedtech.attendance.messaging.AttendanceEventPublisher;
import com.ampliedtech.attendance.util.AttendanceRules;
import com.ampliedtech.attendance.util.WorkCalendar;
import com.ampliedtech.attendance.util.UserRoleValidator;

import org.springframework.security.oauth2.jwt.Jwt;

import jakarta.transaction.Transactional;

@Service
public class AttendanceServiceImpl implements AttendanceService {
    private static final Logger log = LoggerFactory.getLogger(AttendanceServiceImpl.class);
    private final UserService userService;
    private final AttendanceRepository attendanceRepository;
    private final StringRedisTemplate redisTemplate;
    private final AttendanceEventPublisher attendanceEventPublisher;
    private final UserRoleValidator userRoleValidator;
    private final WorkCalendar calendar;

    public AttendanceServiceImpl(UserService userService, AttendanceRepository attendanceRepository,
            StringRedisTemplate redisTemplate,
            AttendanceEventPublisher attendanceEventPublisher,
            UserRoleValidator userRoleValidator,
            WorkCalendar calendar) {
        this.userService = userService;
        this.attendanceRepository = attendanceRepository;
        this.redisTemplate = redisTemplate;
        this.attendanceEventPublisher = attendanceEventPublisher;
        this.userRoleValidator = userRoleValidator;
        this.calendar = calendar;
    }

    @Override
    @Transactional
    public void checkIn(@AuthenticationPrincipal Jwt jwt) {
        userRoleValidator.validate(jwt);

        User user = userService.findOrCreateUserByJwt(jwt);

        String redisKey = AttendanceConstants.REDIS_KEY_ACTIVE_PREFIX + user.getKeycloakId();

        Instant now = calendar.now();
        LocalDate today = calendar.today();

        // Atomic, so a double click cannot open two sessions. The session itself lives in MongoDB.
        Boolean claimed = redisTemplate.opsForValue().setIfAbsent(redisKey, now.toString(), calendar.untilMidnight());
        if (!Boolean.TRUE.equals(claimed)) {
            throw new AlreadyCheckedInException();
        }

        int sessionNo;
        try {
            sessionNo = openSession(user, today, now);
        } catch (RuntimeException e) {
            redisTemplate.delete(redisKey);
            throw e;
        }

        publish(user.getKeycloakId(), user.getEmail(), "CHECK_IN");
        log.info("Check-in recorded {} {}", kv("date", today), kv("sessionNo", sessionNo));
    }

    private int openSession(User user, LocalDate today, Instant now) {
        AttendanceDocument attendance = attendanceRepository
                .findByKeycloakIdAndDate(user.getKeycloakId(), today)
                .orElse(
                        AttendanceDocument.builder()
                                .keycloakId(user.getKeycloakId())
                                .email(user.getEmail())
                                .date(today)
                                .sessions(new ArrayList<>())
                                .totalDurationMinutes(0)
                                .status(AttendanceStatus.PRESENT)
                                .build());

        if (lastOpenSession(attendance) != null) {
            throw new AlreadyCheckedInException();
        }
        attendance.getSessions().add(
                AttendanceSession.builder()
                        .checkIn(now)
                        .build());

        attendanceRepository.save(attendance);

        return attendance.getSessions().size();
    }

    @Override
    @Transactional
    public void checkOut(@AuthenticationPrincipal Jwt jwt) {
        userRoleValidator.validate(jwt);

        String keycloakId = jwt.getSubject();
        String email = jwt.getClaimAsString("email");

        String redisKey = AttendanceConstants.REDIS_KEY_ACTIVE_PREFIX + keycloakId;

        AttendanceDocument attendance = attendanceRepository
                .findByKeycloakIdAndDate(keycloakId, calendar.today())
                .orElse(null);
        AttendanceSession openSession = attendance != null ? lastOpenSession(attendance) : null;
        if (openSession == null) {
            redisTemplate.delete(redisKey);
            throw new NoActiveCheckInException();
        }

        Instant checkOutTime = calendar.now();
        long minutes = Duration.between(openSession.getCheckIn(), checkOutTime).toMinutes();
        openSession.setCheckOut(checkOutTime);
        openSession.setDurationMinutes(minutes);

        attendance.setTotalDurationMinutes(attendance.getTotalDurationMinutes() + minutes);
        attendance.setStatus(AttendanceRules.statusFor(attendance.getTotalDurationMinutes()));

        attendanceRepository.save(attendance);
        redisTemplate.delete(redisKey);

        publish(keycloakId, email, "CHECK_OUT");
        log.info("Check-out recorded {} {} {}", kv("durationMinutes", minutes),
                kv("totalMinutes", attendance.getTotalDurationMinutes()), kv("status", attendance.getStatus()));
    }

    private static AttendanceSession lastOpenSession(AttendanceDocument attendance) {
        List<AttendanceSession> sessions = attendance.getSessions();
        if (sessions.isEmpty()) {
            return null;
        }
        AttendanceSession last = sessions.get(sessions.size() - 1);
        return last.getCheckOut() == null ? last : null;
    }

    private void publish(String keycloakId, String email, String action) {
        AttendanceEvent event = new AttendanceEvent();
        event.setKeycloakId(keycloakId);
        event.setEmail(email);
        event.setAction(action);
        event.setTime(LocalDateTime.now());
        attendanceEventPublisher.publish(event);
    }
}
