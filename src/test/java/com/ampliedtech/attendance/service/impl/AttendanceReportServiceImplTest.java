package com.ampliedtech.attendance.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ampliedtech.attendance.document.AttendanceDocument;
import com.ampliedtech.attendance.document.AttendanceSession;
import com.ampliedtech.attendance.document.LeaveRequest;
import com.ampliedtech.attendance.dto.response.AttendancePageResponse;
import com.ampliedtech.attendance.dto.response.MonthAttendanceResponse;
import com.ampliedtech.attendance.dto.response.MonthlyReportResponse;
import com.ampliedtech.attendance.dto.response.OverviewResponse;
import com.ampliedtech.attendance.entity.User;
import com.ampliedtech.attendance.enums.AttendanceStatus;
import com.ampliedtech.attendance.enums.DayStatus;
import com.ampliedtech.attendance.enums.Role;
import com.ampliedtech.attendance.exception.InvalidRequestException;
import com.ampliedtech.attendance.repository.jpa.UserRepository;
import com.ampliedtech.attendance.repository.mongo.AttendanceRepository;
import com.ampliedtech.attendance.repository.mongo.AttendanceRepository.FirstAttendance;
import com.ampliedtech.attendance.repository.mongo.LeaveRequestRepository;
import com.ampliedtech.attendance.util.WorkCalendar;

@ExtendWith(MockitoExtension.class)
class AttendanceReportServiceImplTest {
    /** Wednesday */
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 16);

    @Mock
    private AttendanceRepository attendanceRepository;
    @Mock
    private LeaveRequestRepository leaveRepository;
    @Mock
    private UserRepository userRepository;

    private AttendanceReportServiceImpl service;
    private final User asha = user(1L, "kc-asha", "Asha");
    private final User ravi = user(2L, "kc-ravi", "Ravi");

    @BeforeEach
    void setUp() {
        WorkCalendar calendar = new WorkCalendar(
                Clock.fixed(Instant.parse("2026-12-16T09:00:00Z"), ZoneId.of("Asia/Kolkata")),
                Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY));
        service = new AttendanceReportServiceImpl(attendanceRepository, leaveRepository, userRepository, calendar);
        lenient().when(userRepository.findByRole(Role.ROLE_USER)).thenReturn(List.of(ravi, asha));
    }

    @Test
    void month_fillsAbsences_onlyOnWorkingDaysAfterFirstCheckIn() {
        AttendanceDocument thursday = closed("kc-asha", LocalDate.of(2026, 12, 10), 480, AttendanceStatus.PRESENT);
        AttendanceDocument monday = open("kc-asha", LocalDate.of(2026, 12, 14));
        when(attendanceRepository.findByKeycloakIdAndDateRange("kc-asha", LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31))).thenReturn(List.of(thursday, monday));
        when(attendanceRepository.findFirstByKeycloakIdOrderByDateAsc("kc-asha")).thenReturn(Optional.of(thursday));
        when(attendanceRepository.findByKeycloakIdAndDate("kc-asha", TODAY)).thenReturn(Optional.empty());

        MonthAttendanceResponse month = service.getMonth(asha, YearMonth.of(2026, 12));

        assertThat(month.days()).extracting(day -> day.date().getDayOfMonth(), day -> day.status()).containsExactly(
                tuple(10, DayStatus.PRESENT),
                tuple(11, DayStatus.ABSENT),
                // 12 and 13 are a weekend
                tuple(14, DayStatus.MISSED_CHECKOUT),
                tuple(15, DayStatus.ABSENT),
                tuple(16, DayStatus.NOT_IN));
        assertThat(month.todayAttendance().status()).isEqualTo(DayStatus.NOT_IN);
        // Days without known hours must not drag the average down
        assertThat(month.summary()).isEqualTo(new MonthAttendanceResponse.Summary(1, 0, 2, 0, 1, 480, 480));
    }

    @Test
    void overview_countsEveryEmployee_includingThoseWithoutARecord() {
        when(attendanceRepository.findByDateRange(TODAY, TODAY)).thenReturn(List.of(open("kc-ravi", TODAY)));

        OverviewResponse overview = service.getTodayOverview();

        assertThat(overview.people()).extracting(person -> person.name(), person -> person.day().status())
                .containsExactly(tuple("Asha", DayStatus.NOT_IN), tuple("Ravi", DayStatus.WORKING));
        assertThat(List.of(overview.employees(), overview.working(), overview.checkedOut(), overview.notIn()))
                .containsExactly(2L, 1L, 0L, 1L);
    }

    @Test
    void search_filtersAndPages_andKeepsRecordsOfDeletedAccounts() {
        LocalDate monday = LocalDate.of(2026, 12, 14);
        LocalDate tuesday = LocalDate.of(2026, 12, 15);
        when(attendanceRepository.findByDateRange(monday, tuesday)).thenReturn(List.of(
                closed("kc-asha", monday, 480, AttendanceStatus.PRESENT),
                closed("kc-gone", monday, 200, AttendanceStatus.HALFDAY)));
        when(attendanceRepository.findFirstAttendances()).thenReturn(List.of(new FirstAttendance("kc-asha", monday)));

        AttendancePageResponse all = service.search(monday, tuesday, null, null, 0, 2);
        assertThat(all.totalElements()).isEqualTo(3);
        assertThat(all.totalPages()).isEqualTo(2);
        assertThat(all.content()).hasSize(2);

        assertThat(service.search(monday, tuesday, DayStatus.ABSENT, "ASH", 0, 10).content()).singleElement()
                .satisfies(row -> assertThat(row.day().date()).isEqualTo(tuesday));
        assertThat(service.search(monday, tuesday, DayStatus.HALF_DAY, null, 0, 10).content()).singleElement()
                .satisfies(row -> assertThat(row.userId()).isNull());
        assertThat(service.search(monday, tuesday, null, null, 9, 10).content()).isEmpty();
    }

    @Test
    void monthlyReport_countsLeaveInsteadOfAbsence_andListsEveryEmployee() {
        LocalDate friday = LocalDate.of(2026, 12, 11);
        LeaveRequest leave = new LeaveRequest();
        leave.setKeycloakId("kc-asha");
        leave.setFrom(LocalDate.of(2026, 12, 12)); // Saturday
        leave.setTo(LocalDate.of(2026, 12, 14));
        when(attendanceRepository.findByDateRange(LocalDate.of(2026, 12, 1), TODAY))
                .thenReturn(List.of(closed("kc-asha", friday, 480, AttendanceStatus.PRESENT)));
        when(attendanceRepository.findFirstAttendances()).thenReturn(List.of(new FirstAttendance("kc-asha", friday)));
        when(leaveRepository.findApprovedBetween(LocalDate.of(2026, 12, 1), TODAY)).thenReturn(List.of(leave));

        MonthlyReportResponse report = service.getMonthlyReport(null);

        assertThat(report.employees()).extracting(MonthlyReportResponse.Row::name, MonthlyReportResponse.Row::summary)
                .containsExactly(
                        tuple("Asha", new MonthAttendanceResponse.Summary(1, 0, 1, 1, 0, 480, 480)),
                        tuple("Ravi", new MonthAttendanceResponse.Summary(0, 0, 0, 0, 0, 0, 0)));
        assertThatThrownBy(() -> service.getMonthlyReport(YearMonth.of(2027, 1)))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void search_rejectsBadRanges() {
        assertThatThrownBy(() -> service.search(TODAY, TODAY.minusDays(1), null, null, 0, 10))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> service.search(TODAY.minusYears(1), TODAY, null, null, 0, 10))
                .isInstanceOf(InvalidRequestException.class);
    }

    private static User user(Long id, String keycloakId, String name) {
        User user = new User();
        user.setId(id);
        user.setKeycloakId(keycloakId);
        user.setName(name);
        user.setEmail(name.toLowerCase() + "@example.com");
        return user;
    }

    private static AttendanceDocument closed(String keycloakId, LocalDate date, long minutes, AttendanceStatus status) {
        Instant in = date.atTime(4, 0).toInstant(java.time.ZoneOffset.UTC);
        return record(keycloakId, date, minutes, status,
                new AttendanceSession(in, in.plusSeconds(minutes * 60), minutes));
    }

    private static AttendanceDocument open(String keycloakId, LocalDate date) {
        return record(keycloakId, date, 0, AttendanceStatus.PRESENT,
                new AttendanceSession(date.atTime(4, 0).toInstant(java.time.ZoneOffset.UTC), null, 0L));
    }

    private static AttendanceDocument record(String keycloakId, LocalDate date, long minutes, AttendanceStatus status,
            AttendanceSession session) {
        return AttendanceDocument.builder().keycloakId(keycloakId).email(keycloakId + "@example.com").date(date)
                .sessions(List.of(session)).totalDurationMinutes(minutes).status(status).build();
    }
}
