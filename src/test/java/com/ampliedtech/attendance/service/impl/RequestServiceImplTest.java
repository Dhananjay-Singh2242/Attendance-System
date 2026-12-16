package com.ampliedtech.attendance.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;

import com.ampliedtech.attendance.document.AttendanceDocument;
import com.ampliedtech.attendance.document.AttendanceSession;
import com.ampliedtech.attendance.document.CorrectionRequest;
import com.ampliedtech.attendance.document.LeaveRequest;
import com.ampliedtech.attendance.dto.request.DecisionRequest;
import com.ampliedtech.attendance.dto.request.SubmitCorrectionRequest;
import com.ampliedtech.attendance.dto.request.SubmitCorrectionRequest.Session;
import com.ampliedtech.attendance.dto.request.SubmitLeaveRequest;
import com.ampliedtech.attendance.entity.User;
import com.ampliedtech.attendance.enums.AttendanceStatus;
import com.ampliedtech.attendance.enums.LeaveType;
import com.ampliedtech.attendance.enums.RequestStatus;
import com.ampliedtech.attendance.exception.InvalidRequestException;
import com.ampliedtech.attendance.exception.RequestAlreadyDecidedException;
import com.ampliedtech.attendance.exception.RequestNotFoundException;
import com.ampliedtech.attendance.repository.mongo.AttendanceRepository;
import com.ampliedtech.attendance.repository.mongo.CorrectionRequestRepository;
import com.ampliedtech.attendance.repository.mongo.LeaveRequestRepository;
import com.ampliedtech.attendance.util.LeavePolicy;
import com.ampliedtech.attendance.util.WorkCalendar;

@ExtendWith(MockitoExtension.class)
class RequestServiceImplTest {
    /** Wednesday */
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 16);
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);

    @Mock
    private LeaveRequestRepository leaveRepository;
    @Mock
    private CorrectionRequestRepository correctionRepository;
    @Mock
    private AttendanceRepository attendanceRepository;

    private RequestServiceImpl service;
    private final User user = new User();

    @BeforeEach
    void setUp() {
        user.setKeycloakId("kc-1");
        user.setEmail("u@example.com");
        WorkCalendar calendar = new WorkCalendar(
                Clock.fixed(Instant.parse("2026-12-16T09:00:00Z"), ZoneId.of("Asia/Kolkata")),
                Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY));
        service = new RequestServiceImpl(leaveRepository, correctionRepository, attendanceRepository,
                new LeavePolicy(3, 3), calendar);
        lenient().when(correctionRepository.save(any())).thenAnswer(call -> call.getArgument(0));
        lenient().when(leaveRepository.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void leave_countsWorkingDaysOnly() {
        // Friday to Monday
        service.submitLeave(user, leave(LeaveType.CASUAL, TODAY.plusDays(2), TODAY.plusDays(5)));

        ArgumentCaptor<LeaveRequest> saved = ArgumentCaptor.forClass(LeaveRequest.class);
        verify(leaveRepository).save(saved.capture());
        assertThat(saved.getValue().getDays()).isEqualTo(2);
        assertThat(saved.getValue().getStatus()).isEqualTo(RequestStatus.PENDING);
    }

    @Test
    void leave_respectsBalance_includingPendingDays_exceptUnpaid() {
        when(leaveRepository.findByKeycloakIdOrderByCreatedAtDesc("kc-1"))
                .thenReturn(List.of(existing(LeaveType.CASUAL, RequestStatus.PENDING, TODAY, 2)));
        LocalDate from = LocalDate.of(2026, 12, 21);

        assertInvalid(leave(LeaveType.CASUAL, from, from.plusDays(1)), "you have 1 left");
        service.submitLeave(user, leave(LeaveType.UNPAID, from, from.plusDays(4)));
        // A new year starts with a full balance
        service.submitLeave(user, leave(LeaveType.CASUAL, LocalDate.of(2027, 1, 4), LocalDate.of(2027, 1, 6)));
    }

    @Test
    void leave_rejectsBadDates() {
        when(leaveRepository.findByKeycloakIdOrderByCreatedAtDesc("kc-1"))
                .thenReturn(List.of(existing(LeaveType.SICK, RequestStatus.APPROVED, TODAY, 1)));
        when(attendanceRepository.findByKeycloakIdAndDateRange("kc-1", MONDAY, MONDAY))
                .thenReturn(List.of(AttendanceDocument.builder().date(MONDAY).build()));

        assertInvalid(leave(LeaveType.CASUAL, TODAY, TODAY.minusDays(1)), "last day");
        assertInvalid(leave(LeaveType.CASUAL, TODAY.minusDays(40), TODAY), "last 31 days");
        assertInvalid(leave(LeaveType.CASUAL, LocalDate.of(2026, 12, 30), LocalDate.of(2027, 1, 2)), "each year");
        assertInvalid(leave(LeaveType.CASUAL, LocalDate.of(2026, 12, 19), LocalDate.of(2026, 12, 20)), "days off");
        assertInvalid(leave(LeaveType.CASUAL, TODAY, TODAY.plusDays(1)), "already have");
        assertInvalid(leave(LeaveType.CASUAL, MONDAY, MONDAY), "checked in on 14 Dec");
    }

    @Test
    void leave_canBeCancelled_untilItStarts_andOnlyByItsOwner() {
        LeaveRequest upcoming = existing(LeaveType.CASUAL, RequestStatus.APPROVED, TODAY.plusDays(1), 1);
        LeaveRequest started = existing(LeaveType.CASUAL, RequestStatus.APPROVED, TODAY, 1);
        LeaveRequest foreign = existing(LeaveType.CASUAL, RequestStatus.PENDING, TODAY, 1);
        foreign.setKeycloakId("kc-2");
        when(leaveRepository.findById("upcoming")).thenReturn(Optional.of(upcoming));
        when(leaveRepository.findById("started")).thenReturn(Optional.of(started));
        when(leaveRepository.findById("foreign")).thenReturn(Optional.of(foreign));

        service.cancelLeave(user, "upcoming");
        assertThat(upcoming.getStatus()).isEqualTo(RequestStatus.CANCELLED);
        assertThatThrownBy(() -> service.cancelLeave(user, "started")).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> service.cancelLeave(user, "foreign")).isInstanceOf(RequestNotFoundException.class);
    }

    @Test
    void correction_rejectsTodayOverlapsAndReversedTimes() {
        assertThatThrownBy(() -> service.submitCorrection(user, correction(TODAY, session(9, 10))))
                .hasMessageContaining("past days");
        assertThatThrownBy(() -> service.submitCorrection(user, correction(MONDAY, session(10, 9))))
                .hasMessageContaining("later than");
        assertThatThrownBy(() -> service.submitCorrection(user, correction(MONDAY, session(12, 18), session(9, 13))))
                .hasMessageContaining("overlap");
        verify(correctionRepository, never()).save(any());
    }

    @Test
    void approvingCorrection_replacesSessions_andKeepsTheOldOnes() {
        AttendanceSession open = new AttendanceSession(Instant.parse("2026-12-14T04:00:00Z"), null, 0L);
        AttendanceDocument recorded = AttendanceDocument.builder().keycloakId("kc-1").date(MONDAY)
                .sessions(List.of(open)).status(AttendanceStatus.PRESENT).build();
        when(attendanceRepository.findByKeycloakIdAndDate("kc-1", MONDAY)).thenReturn(Optional.of(recorded));
        CorrectionRequest request = submitted(session(14, 16), session(9, 10));

        service.decideCorrection("c1", new DecisionRequest(true, null), "Admin");

        assertThat(request.getStatus()).isEqualTo(RequestStatus.APPROVED);
        assertThat(request.getPreviousSessions()).containsExactly(open);
        assertThat(recorded.getTotalDurationMinutes()).isEqualTo(180);
        assertThat(recorded.getStatus()).isEqualTo(AttendanceStatus.HALFDAY);
        // 09:00 in India, and sorted although sent in the other order
        assertThat(recorded.getSessions().get(0).getCheckIn()).isEqualTo(Instant.parse("2026-12-14T03:30:00Z"));
    }

    @Test
    void approvingCorrection_reopensRequest_whenAttendanceCannotBeSaved() {
        CorrectionRequest request = submitted(session(9, 18));
        when(attendanceRepository.save(any())).thenThrow(new IllegalStateException("mongo down"));

        assertThatThrownBy(() -> service.decideCorrection("c1", new DecisionRequest(true, null), "Admin"))
                .isInstanceOf(IllegalStateException.class);

        assertThat(request.getStatus()).isEqualTo(RequestStatus.PENDING);
    }

    @Test
    void decision_failsWithoutTouchingAttendance_whenAnotherAdminWasFaster() {
        submitted(session(9, 18));
        when(correctionRepository.save(any())).thenThrow(new OptimisticLockingFailureException("version"));

        assertThatThrownBy(() -> service.decideCorrection("c1", new DecisionRequest(true, null), "Admin"))
                .isInstanceOf(RequestAlreadyDecidedException.class);

        verify(attendanceRepository, never()).save(any());
    }

    @Test
    void rejecting_needsAReason() {
        submitted(session(9, 18));

        assertThatThrownBy(() -> service.decideCorrection("c1", new DecisionRequest(false, " "), "Admin"))
                .hasMessageContaining("reason");
        service.decideCorrection("c1", new DecisionRequest(false, "Not at the office"), "Admin");

        verify(attendanceRepository, never()).save(any());
    }

    private CorrectionRequest submitted(Session... sessions) {
        service.submitCorrection(user, correction(MONDAY, sessions));
        ArgumentCaptor<CorrectionRequest> saved = ArgumentCaptor.forClass(CorrectionRequest.class);
        verify(correctionRepository).save(saved.capture());
        when(correctionRepository.findById("c1")).thenReturn(Optional.of(saved.getValue()));
        return saved.getValue();
    }

    private void assertInvalid(SubmitLeaveRequest request, String message) {
        assertThatThrownBy(() -> service.submitLeave(user, request))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining(message);
    }

    private static SubmitLeaveRequest leave(LeaveType type, LocalDate from, LocalDate to) {
        return new SubmitLeaveRequest(type, from, to, "Family");
    }

    private static SubmitCorrectionRequest correction(LocalDate date, Session... sessions) {
        return new SubmitCorrectionRequest(date, List.of(sessions), "Forgot");
    }

    private static Session session(int in, int out) {
        return new Session(LocalTime.of(in, 0), LocalTime.of(out, 0));
    }

    private static LeaveRequest existing(LeaveType type, RequestStatus status, LocalDate from, int days) {
        LeaveRequest leave = new LeaveRequest();
        leave.setKeycloakId("kc-1");
        leave.setType(type);
        leave.setStatus(status);
        leave.setFrom(from);
        leave.setTo(from.plusDays(days - 1));
        leave.setDays(days);
        return leave;
    }
}
