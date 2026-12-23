package com.ampliedtech.attendance.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.oauth2.jwt.Jwt;

import com.ampliedtech.attendance.document.AttendanceDocument;
import com.ampliedtech.attendance.document.AttendanceSession;
import com.ampliedtech.attendance.entity.User;
import com.ampliedtech.attendance.enums.AttendanceStatus;
import com.ampliedtech.attendance.exception.AlreadyCheckedInException;
import com.ampliedtech.attendance.exception.NoActiveCheckInException;
import com.ampliedtech.attendance.messaging.AttendanceEventPublisher;
import com.ampliedtech.attendance.repository.mongo.AttendanceRepository;
import com.ampliedtech.attendance.service.UserService;
import com.ampliedtech.attendance.util.UserRoleValidator;
import com.ampliedtech.attendance.util.WorkCalendar;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceImplTest {
    private static final String KEY = "attendance:active:kc-1";
    /** 01:30 on 17 December in India, still the 16th in UTC. */
    private static final Instant NOW = Instant.parse("2026-12-16T20:00:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 17);

    @Mock
    private UserService userService;
    @Mock
    private AttendanceRepository attendanceRepository;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> redisValues;
    @Mock
    private AttendanceEventPublisher attendanceEventPublisher;
    @Mock
    private UserRoleValidator userRoleValidator;
    @Mock
    private Jwt jwt;

    private AttendanceServiceImpl service;

    @BeforeEach
    void setUp() {
        User user = new User();
        user.setKeycloakId("kc-1");
        user.setEmail("u@example.com");
        lenient().when(userService.findOrCreateUserByJwt(jwt)).thenReturn(user);
        lenient().when(jwt.getSubject()).thenReturn("kc-1");
        lenient().when(redisTemplate.opsForValue()).thenReturn(redisValues);
        WorkCalendar calendar = new WorkCalendar(Clock.fixed(NOW, ZoneId.of("Asia/Kolkata")),
                Set.of(DayOfWeek.MONDAY));
        service = new AttendanceServiceImpl(userService, attendanceRepository, redisTemplate,
                attendanceEventPublisher, userRoleValidator, calendar);
    }

    @Test
    void checkIn_throws_whenAlreadyClaimed() {
        when(redisValues.setIfAbsent(eq(KEY), any(), any(Duration.class))).thenReturn(false);

        assertThatThrownBy(() -> service.checkIn(jwt)).isInstanceOf(AlreadyCheckedInException.class);

        verify(userRoleValidator).validate(jwt);
        verify(attendanceRepository, never()).save(any());
    }

    @Test
    void checkIn_usesOfficeDate_notServerDate() {
        when(redisValues.setIfAbsent(KEY, NOW.toString(), Duration.ofMinutes(22 * 60 + 30))).thenReturn(true);
        when(attendanceRepository.findByKeycloakIdAndDate("kc-1", TODAY)).thenReturn(Optional.empty());

        service.checkIn(jwt);

        ArgumentCaptor<AttendanceDocument> saved = ArgumentCaptor.forClass(AttendanceDocument.class);
        verify(attendanceRepository).save(saved.capture());
        assertThat(saved.getValue().getDate()).isEqualTo(TODAY);
        assertThat(saved.getValue().getSessions()).singleElement()
                .satisfies(session -> assertThat(session.getCheckIn()).isEqualTo(NOW));
    }

    @Test
    void checkIn_releasesClaim_whenSavingFails() {
        when(redisValues.setIfAbsent(eq(KEY), any(), any(Duration.class))).thenReturn(true);
        when(attendanceRepository.findByKeycloakIdAndDate("kc-1", TODAY)).thenReturn(Optional.empty());
        when(attendanceRepository.save(any())).thenThrow(new IllegalStateException("mongo down"));

        assertThatThrownBy(() -> service.checkIn(jwt)).isInstanceOf(IllegalStateException.class);

        verify(redisTemplate).delete(KEY);
    }

    @Test
    void checkOut_closesSession_andAddsToEarlierMinutes() {
        AttendanceDocument today = record(100, new AttendanceSession(NOW.minusSeconds(30 * 60), null, 0L));
        when(attendanceRepository.findByKeycloakIdAndDate("kc-1", TODAY)).thenReturn(Optional.of(today));

        service.checkOut(jwt);

        assertThat(today.getSessions().get(0).getCheckOut()).isEqualTo(NOW);
        assertThat(today.getTotalDurationMinutes()).isEqualTo(130);
        assertThat(today.getStatus()).isEqualTo(AttendanceStatus.HALFDAY);
        verify(redisTemplate).delete(KEY);
    }

    @Test
    void checkOut_throws_whenNothingIsOpen() {
        AttendanceDocument today = record(30, new AttendanceSession(NOW.minusSeconds(3600), NOW, 60L));
        when(attendanceRepository.findByKeycloakIdAndDate("kc-1", TODAY)).thenReturn(Optional.of(today));

        assertThatThrownBy(() -> service.checkOut(jwt)).isInstanceOf(NoActiveCheckInException.class);

        verify(attendanceRepository, never()).save(any());
    }

    private static AttendanceDocument record(long minutes, AttendanceSession session) {
        return AttendanceDocument.builder().keycloakId("kc-1").date(TODAY)
                .sessions(new ArrayList<>(List.of(session))).totalDurationMinutes(minutes).build();
    }
}
