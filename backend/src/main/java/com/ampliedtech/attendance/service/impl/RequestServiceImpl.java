package com.ampliedtech.attendance.service.impl;

import static net.logstash.logback.argument.StructuredArguments.kv;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Service;

import com.ampliedtech.attendance.document.AttendanceDocument;
import com.ampliedtech.attendance.document.AttendanceSession;
import com.ampliedtech.attendance.document.CorrectionRequest;
import com.ampliedtech.attendance.document.EmployeeRequest;
import com.ampliedtech.attendance.document.LeaveRequest;
import com.ampliedtech.attendance.dto.request.DecisionRequest;
import com.ampliedtech.attendance.dto.request.SubmitCorrectionRequest;
import com.ampliedtech.attendance.dto.request.SubmitLeaveRequest;
import com.ampliedtech.attendance.dto.response.AdminRequestsResponse;
import com.ampliedtech.attendance.dto.response.CorrectionRequestResponse;
import com.ampliedtech.attendance.dto.response.DayAttendanceResponse;
import com.ampliedtech.attendance.dto.response.LeaveRequestResponse;
import com.ampliedtech.attendance.dto.response.MyRequestsResponse;
import com.ampliedtech.attendance.entity.User;
import com.ampliedtech.attendance.enums.LeaveType;
import com.ampliedtech.attendance.enums.RequestStatus;
import com.ampliedtech.attendance.exception.InvalidRequestException;
import com.ampliedtech.attendance.exception.RequestAlreadyDecidedException;
import com.ampliedtech.attendance.exception.RequestNotFoundException;
import com.ampliedtech.attendance.mapper.AttendanceMapper;
import com.ampliedtech.attendance.repository.mongo.AttendanceRepository;
import com.ampliedtech.attendance.repository.mongo.CorrectionRequestRepository;
import com.ampliedtech.attendance.repository.mongo.LeaveRequestRepository;
import com.ampliedtech.attendance.service.RequestService;
import com.ampliedtech.attendance.util.AttendanceRules;
import com.ampliedtech.attendance.util.LeavePolicy;
import com.ampliedtech.attendance.util.WorkCalendar;

@Service
public class RequestServiceImpl implements RequestService {
    private static final Logger log = LoggerFactory.getLogger(RequestServiceImpl.class);
    private static final int MAX_DAYS_BACK = 31;
    private static final List<RequestStatus> DECIDED = List.of(RequestStatus.APPROVED, RequestStatus.REJECTED);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    private final LeaveRequestRepository leaveRepository;
    private final CorrectionRequestRepository correctionRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeavePolicy leavePolicy;
    private final WorkCalendar calendar;

    public RequestServiceImpl(LeaveRequestRepository leaveRepository, CorrectionRequestRepository correctionRepository,
            AttendanceRepository attendanceRepository, LeavePolicy leavePolicy, WorkCalendar calendar) {
        this.leaveRepository = leaveRepository;
        this.correctionRepository = correctionRepository;
        this.attendanceRepository = attendanceRepository;
        this.leavePolicy = leavePolicy;
        this.calendar = calendar;
    }

    @Override
    public MyRequestsResponse getOwn(User user) {
        LocalDate today = calendar.today();
        List<LeaveRequest> leaves = leaveRepository.findByKeycloakIdOrderByCreatedAtDesc(user.getKeycloakId());
        return new MyRequestsResponse(today, calendar.zone().getId(), earliestDate(),
                Arrays.stream(LeaveType.values()).map(type -> balance(leaves, type, today.getYear())).toList(),
                leaves.stream().map(this::toResponse).toList(),
                correctionRepository.findByKeycloakIdOrderByCreatedAtDesc(user.getKeycloakId()).stream()
                        .map(request -> toResponse(request, request.getPreviousSessions()))
                        .toList());
    }

    @Override
    public void submitLeave(User user, SubmitLeaveRequest request) {
        LocalDate from = request.from();
        LocalDate to = request.to();
        if (to.isBefore(from)) {
            throw new InvalidRequestException("The last day must not be before the first day");
        }
        requireNotTooOld(from);
        if (from.getYear() != to.getYear()) {
            throw new InvalidRequestException("Leave is counted per year. Send one request for each year");
        }
        if (from.getYear() > calendar.today().getYear() + 1) {
            throw new InvalidRequestException("Leave can be requested up to the end of next year");
        }
        int days = (int) from.datesUntil(to.plusDays(1)).filter(calendar::isWorkingDay).count();
        if (days == 0) {
            throw new InvalidRequestException("These dates are already days off");
        }

        List<LeaveRequest> existing = leaveRepository.findByKeycloakIdOrderByCreatedAtDesc(user.getKeycloakId());
        if (existing.stream().filter(RequestServiceImpl::isActive)
                .anyMatch(leave -> !leave.getFrom().isAfter(to) && !leave.getTo().isBefore(from))) {
            throw new InvalidRequestException("You already have a leave request for some of these days");
        }
        attendanceRepository.findByKeycloakIdAndDateRange(user.getKeycloakId(), from, to).stream()
                .map(AttendanceDocument::getDate).min(Comparator.naturalOrder())
                .ifPresent(date -> {
                    throw new InvalidRequestException(
                            "You checked in on " + DAY.format(date) + ". Choose days without a check-in");
                });
        Integer remaining = balance(existing, request.type(), from.getYear()).remaining();
        if (remaining != null && days > remaining) {
            throw new InvalidRequestException("This needs " + days + (days == 1 ? " day" : " days") + ", but you have "
                    + remaining + " left for " + from.getYear());
        }

        LeaveRequest leave = new LeaveRequest();
        fill(leave, user, request.reason());
        leave.setType(request.type());
        leave.setFrom(from);
        leave.setTo(to);
        leave.setDays(days);
        leaveRepository.save(leave);
        log.info("Leave requested {} {}", kv("requestId", leave.getId()), kv("days", days));
    }

    @Override
    public void submitCorrection(User user, SubmitCorrectionRequest request) {
        LocalDate date = request.date();
        if (!date.isBefore(calendar.today())) {
            throw new InvalidRequestException("Only past days can be corrected");
        }
        requireNotTooOld(date);
        List<AttendanceSession> sessions = toSessions(date, request.sessions());
        if (correctionRepository.existsByKeycloakIdAndDateAndStatus(user.getKeycloakId(), date, RequestStatus.PENDING)) {
            throw new InvalidRequestException(
                    "A correction for this day is already waiting. Cancel it first to send a new one");
        }

        CorrectionRequest correction = new CorrectionRequest();
        fill(correction, user, request.reason());
        correction.setDate(date);
        correction.setRequestedSessions(sessions);
        correctionRepository.save(correction);
        log.info("Correction requested {} {}", kv("requestId", correction.getId()), kv("date", date));
    }

    @Override
    public void cancelLeave(User user, String id) {
        LeaveRequest leave = own(user, leaveRepository.findById(id).orElseThrow(RequestNotFoundException::new));
        if (!isCancellable(leave)) {
            throw new InvalidRequestException("This leave can no longer be cancelled");
        }
        leave.setStatus(RequestStatus.CANCELLED);
        saveDecision(leaveRepository, leave);
    }

    @Override
    public void cancelCorrection(User user, String id) {
        CorrectionRequest correction = own(user,
                correctionRepository.findById(id).orElseThrow(RequestNotFoundException::new));
        requirePending(correction);
        correction.setStatus(RequestStatus.CANCELLED);
        saveDecision(correctionRepository, correction);
    }

    @Override
    public AdminRequestsResponse getForAdmin(boolean pending) {
        List<LeaveRequest> leaves = pending
                ? leaveRepository.findByStatusOrderByCreatedAtAsc(RequestStatus.PENDING)
                : leaveRepository.findTop100ByStatusInOrderByDecidedAtDesc(DECIDED);
        List<CorrectionRequest> corrections = pending
                ? correctionRepository.findByStatusOrderByCreatedAtAsc(RequestStatus.PENDING)
                : correctionRepository.findTop100ByStatusInOrderByDecidedAtDesc(DECIDED);
        return new AdminRequestsResponse(calendar.zone().getId(),
                leaves.stream().map(this::toResponse).toList(),
                corrections.stream()
                        .map(request -> toResponse(request, pending ? recordedSessions(request) : request.getPreviousSessions()))
                        .toList());
    }

    @Override
    public void decideLeave(String id, DecisionRequest decision, String adminName) {
        LeaveRequest leave = leaveRepository.findById(id).orElseThrow(RequestNotFoundException::new);
        decide(leave, decision, adminName);
        saveDecision(leaveRepository, leave);
        log.info("Leave decided {} {}", kv("requestId", id), kv("status", leave.getStatus()));
    }

    @Override
    public void decideCorrection(String id, DecisionRequest decision, String adminName) {
        CorrectionRequest correction = correctionRepository.findById(id).orElseThrow(RequestNotFoundException::new);
        decide(correction, decision, adminName);
        correction.setPreviousSessions(recordedSessions(correction));
        // Saved first: only the admin whose save wins may change the attendance
        CorrectionRequest saved = saveDecision(correctionRepository, correction);
        if (saved.getStatus() == RequestStatus.APPROVED) {
            try {
                apply(saved);
            } catch (RuntimeException e) {
                reopen(saved);
                throw e;
            }
        }
        log.info("Correction decided {} {}", kv("requestId", id), kv("status", saved.getStatus()));
    }

    private void apply(CorrectionRequest correction) {
        AttendanceDocument attendance = attendanceRepository
                .findByKeycloakIdAndDate(correction.getKeycloakId(), correction.getDate())
                .orElseGet(() -> AttendanceDocument.builder()
                        .keycloakId(correction.getKeycloakId())
                        .email(correction.getEmail())
                        .date(correction.getDate())
                        .build());
        long minutes = correction.getRequestedSessions().stream().mapToLong(AttendanceSession::getDurationMinutes).sum();
        attendance.setSessions(correction.getRequestedSessions());
        attendance.setTotalDurationMinutes(minutes);
        attendance.setStatus(AttendanceRules.statusFor(minutes));
        attendanceRepository.save(attendance);
    }

    private void reopen(CorrectionRequest correction) {
        correction.setStatus(RequestStatus.PENDING);
        correction.setDecidedAt(null);
        correction.setDecidedBy(null);
        correction.setDecisionNote(null);
        correction.setPreviousSessions(null);
        correctionRepository.save(correction);
    }

    private void decide(EmployeeRequest request, DecisionRequest decision, String adminName) {
        requirePending(request);
        String note = decision.note() != null && !decision.note().isBlank() ? decision.note().trim() : null;
        if (!decision.approve() && note == null) {
            throw new InvalidRequestException("Give a reason for rejecting");
        }
        request.setStatus(decision.approve() ? RequestStatus.APPROVED : RequestStatus.REJECTED);
        request.setDecidedAt(calendar.now());
        request.setDecidedBy(adminName);
        request.setDecisionNote(note);
    }

    private static <T extends EmployeeRequest> T saveDecision(MongoRepository<T, String> repository, T request) {
        try {
            return repository.save(request);
        } catch (OptimisticLockingFailureException e) {
            throw new RequestAlreadyDecidedException();
        }
    }

    private static void requirePending(EmployeeRequest request) {
        if (request.getStatus() != RequestStatus.PENDING) {
            throw new RequestAlreadyDecidedException();
        }
    }

    private static <T extends EmployeeRequest> T own(User user, T request) {
        if (!user.getKeycloakId().equals(request.getKeycloakId())) {
            throw new RequestNotFoundException();
        }
        return request;
    }

    private void fill(EmployeeRequest request, User user, String reason) {
        request.setKeycloakId(user.getKeycloakId());
        request.setName(user.getName() != null && !user.getName().isBlank() ? user.getName() : user.getEmail());
        request.setEmail(user.getEmail());
        request.setReason(reason.trim());
        request.setStatus(RequestStatus.PENDING);
        request.setCreatedAt(calendar.now());
    }

    private LocalDate earliestDate() {
        return calendar.today().minusDays(MAX_DAYS_BACK);
    }

    private void requireNotTooOld(LocalDate date) {
        if (date.isBefore(earliestDate())) {
            throw new InvalidRequestException("Choose a date in the last " + MAX_DAYS_BACK + " days");
        }
    }

    private List<AttendanceSession> toSessions(LocalDate date, List<SubmitCorrectionRequest.Session> requested) {
        List<AttendanceSession> sessions = new ArrayList<>();
        LocalTime previousEnd = null;
        for (SubmitCorrectionRequest.Session session : requested.stream()
                .sorted(Comparator.comparing(SubmitCorrectionRequest.Session::checkIn)).toList()) {
            if (!session.checkOut().isAfter(session.checkIn())) {
                throw new InvalidRequestException("Each check-out must be later than its check-in");
            }
            if (previousEnd != null && session.checkIn().isBefore(previousEnd)) {
                throw new InvalidRequestException("Sessions must not overlap");
            }
            previousEnd = session.checkOut();
            Instant in = date.atTime(session.checkIn()).atZone(calendar.zone()).toInstant();
            Instant out = date.atTime(session.checkOut()).atZone(calendar.zone()).toInstant();
            sessions.add(new AttendanceSession(in, out, Duration.between(in, out).toMinutes()));
        }
        return sessions;
    }

    private List<AttendanceSession> recordedSessions(CorrectionRequest request) {
        return attendanceRepository.findByKeycloakIdAndDate(request.getKeycloakId(), request.getDate())
                .map(AttendanceDocument::getSessions).orElse(List.of());
    }

    private static boolean isActive(EmployeeRequest request) {
        return request.getStatus() == RequestStatus.PENDING || request.getStatus() == RequestStatus.APPROVED;
    }

    /** Approved leave can be given back until it starts. */
    private boolean isCancellable(LeaveRequest leave) {
        return leave.getStatus() == RequestStatus.PENDING
                || (leave.getStatus() == RequestStatus.APPROVED && leave.getFrom().isAfter(calendar.today()));
    }

    /** Pending days count as spent, so several requests cannot add up to more than the allowance. */
    private MyRequestsResponse.LeaveBalance balance(List<LeaveRequest> leaves, LeaveType type, int year) {
        int approved = days(leaves, type, year, RequestStatus.APPROVED);
        int pending = days(leaves, type, year, RequestStatus.PENDING);
        Integer allowance = leavePolicy.allowance(type);
        return new MyRequestsResponse.LeaveBalance(type, allowance, approved, pending,
                allowance != null ? Math.max(0, allowance - approved - pending) : null);
    }

    private static int days(List<LeaveRequest> leaves, LeaveType type, int year, RequestStatus status) {
        return leaves.stream()
                .filter(leave -> leave.getType() == type && leave.getStatus() == status && leave.getFrom().getYear() == year)
                .mapToInt(LeaveRequest::getDays).sum();
    }

    private LeaveRequestResponse toResponse(LeaveRequest leave) {
        return new LeaveRequestResponse(leave.getId(), leave.getName(), leave.getEmail(), leave.getType(),
                leave.getFrom(), leave.getTo(), leave.getDays(), leave.getReason(), leave.getStatus(),
                leave.getCreatedAt(), leave.getDecidedAt(), leave.getDecidedBy(), leave.getDecisionNote(),
                isCancellable(leave));
    }

    private static CorrectionRequestResponse toResponse(CorrectionRequest request, List<AttendanceSession> recorded) {
        return new CorrectionRequestResponse(request.getId(), request.getName(), request.getEmail(), request.getDate(),
                toSessionResponses(recorded), toSessionResponses(request.getRequestedSessions()), request.getReason(),
                request.getStatus(), request.getCreatedAt(), request.getDecidedAt(), request.getDecidedBy(),
                request.getDecisionNote(), request.getStatus() == RequestStatus.PENDING);
    }

    private static List<DayAttendanceResponse.Session> toSessionResponses(List<AttendanceSession> sessions) {
        return sessions != null ? sessions.stream().map(AttendanceMapper::toSessionResponse).toList() : null;
    }
}
