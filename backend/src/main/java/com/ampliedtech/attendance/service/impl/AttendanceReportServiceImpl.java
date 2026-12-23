package com.ampliedtech.attendance.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.ampliedtech.attendance.document.AttendanceDocument;
import com.ampliedtech.attendance.document.AttendanceSession;
import com.ampliedtech.attendance.document.LeaveRequest;
import com.ampliedtech.attendance.dto.response.AttendancePageResponse;
import com.ampliedtech.attendance.dto.response.DayAttendanceResponse;
import com.ampliedtech.attendance.dto.response.EmployeeDayResponse;
import com.ampliedtech.attendance.dto.response.MonthAttendanceResponse;
import com.ampliedtech.attendance.dto.response.MonthlyReportResponse;
import com.ampliedtech.attendance.dto.response.OverviewResponse;
import com.ampliedtech.attendance.entity.User;
import com.ampliedtech.attendance.enums.AttendanceStatus;
import com.ampliedtech.attendance.enums.DayStatus;
import com.ampliedtech.attendance.enums.Role;
import com.ampliedtech.attendance.exception.InvalidRequestException;
import com.ampliedtech.attendance.exception.UserNotFoundException;
import com.ampliedtech.attendance.mapper.AttendanceMapper;
import com.ampliedtech.attendance.repository.jpa.UserRepository;
import com.ampliedtech.attendance.repository.mongo.AttendanceRepository;
import com.ampliedtech.attendance.repository.mongo.AttendanceRepository.FirstAttendance;
import com.ampliedtech.attendance.repository.mongo.LeaveRequestRepository;
import com.ampliedtech.attendance.service.AttendanceReportService;
import com.ampliedtech.attendance.util.WorkCalendar;

@Service
public class AttendanceReportServiceImpl implements AttendanceReportService {
    private static final int MAX_RANGE_DAYS = 92;
    private static final int MAX_PAGE_SIZE = 100;

    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRepository;
    private final UserRepository userRepository;
    private final WorkCalendar calendar;

    public AttendanceReportServiceImpl(AttendanceRepository attendanceRepository,
            LeaveRequestRepository leaveRepository, UserRepository userRepository, WorkCalendar calendar) {
        this.attendanceRepository = attendanceRepository;
        this.leaveRepository = leaveRepository;
        this.userRepository = userRepository;
        this.calendar = calendar;
    }

    @Override
    public MonthAttendanceResponse getMonth(Long userId, YearMonth month) {
        return getMonth(userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId)), month);
    }

    @Override
    public MonthAttendanceResponse getMonth(User user, YearMonth requestedMonth) {
        LocalDate today = calendar.today();
        YearMonth month = requestedMonth != null ? requestedMonth : YearMonth.from(today);
        String keycloakId = user.getKeycloakId();

        Map<LocalDate, AttendanceDocument> records = attendanceRepository
                .findByKeycloakIdAndDateRange(keycloakId, month.atDay(1), month.atEndOfMonth()).stream()
                .collect(Collectors.toMap(AttendanceDocument::getDate, Function.identity(), (a, b) -> a));
        LocalDate firstDay = attendanceRepository.findFirstByKeycloakIdOrderByDateAsc(keycloakId)
                .map(AttendanceDocument::getDate).orElse(null);

        Set<LocalDate> leave = leaveDates(
                leaveRepository.findApprovedBetween(keycloakId, month.atDay(1), month.atEndOfMonth()));

        List<DayAttendanceResponse> days = month.atDay(1).datesUntil(month.plusMonths(1).atDay(1))
                .map(date -> dayFor(date, records.get(date), leave.contains(date), firstDay, today))
                .filter(Objects::nonNull)
                .toList();

        DayAttendanceResponse todayAttendance = attendanceRepository.findByKeycloakIdAndDate(keycloakId, today)
                .map(record -> toDay(record, today))
                .orElseGet(() -> emptyDay(today,
                        leaveDates(leaveRepository.findApprovedBetween(keycloakId, today, today)).contains(today)
                                ? DayStatus.ON_LEAVE : DayStatus.NOT_IN));

        return new MonthAttendanceResponse(month.toString(), today, calendar.zone().getId(), user.getName(),
                user.getEmail(), todayAttendance, summarize(days), days);
    }

    @Override
    public OverviewResponse getTodayOverview() {
        LocalDate today = calendar.today();
        Map<String, AttendanceDocument> records = attendanceRepository.findByDateRange(today, today).stream()
                .collect(Collectors.toMap(AttendanceDocument::getKeycloakId, Function.identity(), (a, b) -> a));
        Map<String, Set<LocalDate>> leave = leaveByEmployee(today, today);

        List<EmployeeDayResponse> people = employees().stream()
                .map(user -> {
                    AttendanceDocument record = records.get(user.getKeycloakId());
                    boolean onLeave = leave.getOrDefault(user.getKeycloakId(), Set.of()).contains(today);
                    return toEmployeeDay(user, record != null ? toDay(record, today)
                            : emptyDay(today, onLeave ? DayStatus.ON_LEAVE : DayStatus.NOT_IN));
                })
                .sorted(byName())
                .toList();

        return new OverviewResponse(today, calendar.zone().getId(), calendar.isWorkingDay(today), people.size(),
                count(people, DayStatus.WORKING), count(people, DayStatus.CHECKED_OUT),
                count(people, DayStatus.NOT_IN), count(people, DayStatus.ON_LEAVE), people);
    }

    @Override
    public AttendancePageResponse search(LocalDate requestedFrom, LocalDate requestedTo, DayStatus status,
            String query, int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidRequestException("Page must be 0 or more and size between 1 and " + MAX_PAGE_SIZE);
        }
        List<EmployeeDayResponse> rows = findAll(requestedFrom, requestedTo, status, query);
        int start = (int) Math.min((long) page * size, rows.size());
        return new AttendancePageResponse(calendar.zone().getId(), page,
                Math.max(1, (rows.size() + size - 1) / size), rows.size(),
                rows.subList(start, Math.min(start + size, rows.size())));
    }

    @Override
    public List<EmployeeDayResponse> findAll(LocalDate requestedFrom, LocalDate requestedTo, DayStatus status,
            String query) {
        LocalDate today = calendar.today();
        LocalDate from = requestedFrom != null ? requestedFrom : today;
        LocalDate to = requestedTo != null ? requestedTo : from;
        if (to.isBefore(from)) {
            throw new InvalidRequestException("The end date must not be before the start date");
        }
        if (ChronoUnit.DAYS.between(from, to) >= MAX_RANGE_DAYS) {
            throw new InvalidRequestException("Choose a range of at most " + MAX_RANGE_DAYS + " days");
        }

        // Absences exist only as missing records, so rows are built here and paged in memory
        return rowsBetween(from, to, today).stream()
                .filter(row -> status == null || row.day().status() == status)
                .filter(row -> matches(row, query))
                .sorted(Comparator.comparing((EmployeeDayResponse row) -> row.day().date()).reversed()
                        .thenComparing(byName()))
                .toList();
    }

    @Override
    public MonthlyReportResponse getMonthlyReport(YearMonth requestedMonth) {
        LocalDate today = calendar.today();
        YearMonth month = requestedMonth != null ? requestedMonth : YearMonth.from(today);
        if (month.isAfter(YearMonth.from(today))) {
            throw new InvalidRequestException("Choose the current month or an earlier one");
        }
        LocalDate end = month.atEndOfMonth().isAfter(today) ? today : month.atEndOfMonth();

        // Everyone gets a line, even without a single day to show
        Map<String, List<EmployeeDayResponse>> byEmployee = new LinkedHashMap<>();
        Map<String, MonthlyReportResponse.Row> people = new HashMap<>();
        for (User user : employees()) {
            byEmployee.put(user.getKeycloakId(), new ArrayList<>());
            people.put(user.getKeycloakId(),
                    new MonthlyReportResponse.Row(user.getId(), displayName(user), user.getEmail(), null));
        }
        for (EmployeeDayResponse row : rowsBetween(month.atDay(1), end, today)) {
            byEmployee.computeIfAbsent(row.keycloakId(), id -> new ArrayList<>()).add(row);
            people.putIfAbsent(row.keycloakId(),
                    new MonthlyReportResponse.Row(row.userId(), row.name(), row.email(), null));
        }
        List<MonthlyReportResponse.Row> rows = byEmployee.entrySet().stream()
                .map(entry -> {
                    MonthlyReportResponse.Row person = people.get(entry.getKey());
                    return new MonthlyReportResponse.Row(person.userId(), person.name(), person.email(),
                            summarize(entry.getValue().stream().map(EmployeeDayResponse::day).toList()));
                })
                .sorted(Comparator.comparing(MonthlyReportResponse.Row::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
        return new MonthlyReportResponse(month.toString(), today, rows);
    }

    private Map<String, Set<LocalDate>> leaveByEmployee(LocalDate from, LocalDate to) {
        return leaveRepository.findApprovedBetween(from, to).stream()
                .collect(Collectors.groupingBy(LeaveRequest::getKeycloakId,
                        Collectors.collectingAndThen(Collectors.toList(), this::leaveDates)));
    }

    /** Leave only uses up working days; a weekend inside it stays a weekend. */
    private Set<LocalDate> leaveDates(List<LeaveRequest> leaves) {
        Set<LocalDate> dates = new HashSet<>();
        leaves.forEach(leave -> leave.getFrom().datesUntil(leave.getTo().plusDays(1))
                .filter(calendar::isWorkingDay).forEach(dates::add));
        return dates;
    }

    private List<EmployeeDayResponse> rowsBetween(LocalDate from, LocalDate to, LocalDate today) {
        Map<String, Map<LocalDate, AttendanceDocument>> records = new HashMap<>();
        for (AttendanceDocument record : attendanceRepository.findByDateRange(from, to)) {
            records.computeIfAbsent(record.getKeycloakId(), id -> new HashMap<>()).put(record.getDate(), record);
        }
        Map<String, LocalDate> firstDays = attendanceRepository.findFirstAttendances().stream()
                .filter(first -> first.id() != null)
                .collect(Collectors.toMap(FirstAttendance::id, FirstAttendance::firstDate));
        Map<String, Set<LocalDate>> leave = leaveByEmployee(from, to);

        List<EmployeeDayResponse> rows = new ArrayList<>();
        for (User user : employees()) {
            Map<LocalDate, AttendanceDocument> own = records.remove(user.getKeycloakId());
            LocalDate firstDay = firstDays.get(user.getKeycloakId());
            Set<LocalDate> ownLeave = leave.getOrDefault(user.getKeycloakId(), Set.of());
            from.datesUntil(to.plusDays(1))
                    .map(date -> dayFor(date, own != null ? own.get(date) : null, ownLeave.contains(date), firstDay,
                            today))
                    .filter(Objects::nonNull)
                    .forEach(day -> rows.add(toEmployeeDay(user, day)));
        }
        // What is left belongs to accounts that were deleted since
        records.forEach((keycloakId, own) -> own.values().forEach(record -> rows.add(
                new EmployeeDayResponse(keycloakId, null, record.getEmail(), record.getEmail(), toDay(record, today)))));
        return rows;
    }

    /** Null when there is nothing to show: the future, days off, or before the employee's first check-in. */
    private DayAttendanceResponse dayFor(LocalDate date, AttendanceDocument record, boolean onLeave,
            LocalDate firstDay, LocalDate today) {
        if (record != null) {
            return toDay(record, today);
        }
        if (onLeave) {
            return emptyDay(date, DayStatus.ON_LEAVE);
        }
        if (date.isAfter(today) || !calendar.isWorkingDay(date)) {
            return null;
        }
        if (date.equals(today)) {
            return emptyDay(date, DayStatus.NOT_IN);
        }
        return firstDay != null && date.isAfter(firstDay) ? emptyDay(date, DayStatus.ABSENT) : null;
    }

    private static DayAttendanceResponse toDay(AttendanceDocument record, LocalDate today) {
        List<AttendanceSession> sessions = record.getSessions() != null ? record.getSessions() : List.of();
        boolean open = sessions.stream().anyMatch(session -> session.getCheckOut() == null);
        Instant firstCheckIn = sessions.isEmpty() ? null : sessions.get(0).getCheckIn();
        Instant lastCheckOut = sessions.isEmpty() ? null : sessions.get(sessions.size() - 1).getCheckOut();
        return new DayAttendanceResponse(record.getDate(),
                statusOf(record, open, !record.getDate().isBefore(today)),
                firstCheckIn, lastCheckOut, record.getTotalDurationMinutes(),
                sessions.stream()
                        .map(AttendanceMapper::toSessionResponse)
                        .toList());
    }

    private static DayStatus statusOf(AttendanceDocument record, boolean open, boolean isToday) {
        if (isToday) {
            return open ? DayStatus.WORKING : DayStatus.CHECKED_OUT;
        }
        if (open) {
            return DayStatus.MISSED_CHECKOUT;
        }
        if (record.getStatus() == AttendanceStatus.PRESENT) {
            return DayStatus.PRESENT;
        }
        return record.getStatus() == AttendanceStatus.HALFDAY ? DayStatus.HALF_DAY : DayStatus.ABSENT;
    }

    private static DayAttendanceResponse emptyDay(LocalDate date, DayStatus status) {
        return new DayAttendanceResponse(date, status, null, null, 0, List.of());
    }

    private static MonthAttendanceResponse.Summary summarize(List<DayAttendanceResponse> days) {
        Map<DayStatus, Long> counts = days.stream()
                .collect(Collectors.groupingBy(DayAttendanceResponse::status, Collectors.counting()));
        long total = days.stream().mapToLong(DayAttendanceResponse::workedMinutes).sum();
        double average = days.stream()
                .filter(day -> !day.sessions().isEmpty())
                .filter(day -> day.status() == DayStatus.PRESENT || day.status() == DayStatus.HALF_DAY
                        || day.status() == DayStatus.ABSENT)
                .mapToLong(DayAttendanceResponse::workedMinutes)
                .average().orElse(0);
        return new MonthAttendanceResponse.Summary(
                counts.getOrDefault(DayStatus.PRESENT, 0L),
                counts.getOrDefault(DayStatus.HALF_DAY, 0L),
                counts.getOrDefault(DayStatus.ABSENT, 0L),
                counts.getOrDefault(DayStatus.ON_LEAVE, 0L),
                counts.getOrDefault(DayStatus.MISSED_CHECKOUT, 0L),
                total, Math.round(average));
    }

    private List<User> employees() {
        return userRepository.findByRole(Role.ROLE_USER).stream()
                .filter(user -> user.getKeycloakId() != null)
                .toList();
    }

    private static EmployeeDayResponse toEmployeeDay(User user, DayAttendanceResponse day) {
        return new EmployeeDayResponse(user.getKeycloakId(), user.getId(), displayName(user), user.getEmail(), day);
    }

    private static String displayName(User user) {
        return user.getName() != null && !user.getName().isBlank() ? user.getName() : user.getEmail();
    }

    private static Comparator<EmployeeDayResponse> byName() {
        return Comparator.comparing(EmployeeDayResponse::name,
                Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
    }

    private static boolean matches(EmployeeDayResponse row, String query) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String needle = query.trim().toLowerCase(Locale.ROOT);
        return (row.name() != null && row.name().toLowerCase(Locale.ROOT).contains(needle))
                || (row.email() != null && row.email().toLowerCase(Locale.ROOT).contains(needle));
    }

    private static long count(List<EmployeeDayResponse> people, DayStatus status) {
        return people.stream().filter(person -> person.day().status() == status).count();
    }
}
