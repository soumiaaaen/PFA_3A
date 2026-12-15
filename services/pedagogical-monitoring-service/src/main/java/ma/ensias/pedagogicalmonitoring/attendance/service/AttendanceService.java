package ma.ensias.pedagogicalmonitoring.attendance.service;

import ma.ensias.pedagogicalmonitoring.attendance.entity.AttendanceStatus;
import ma.ensias.pedagogicalmonitoring.attendance.entity.SessionAttendance;
import ma.ensias.pedagogicalmonitoring.attendance.entity.SessionAttendanceHistory;
import ma.ensias.pedagogicalmonitoring.attendance.repository.SessionAttendanceHistoryRepository;
import ma.ensias.pedagogicalmonitoring.attendance.repository.SessionAttendanceRepository;
import ma.ensias.pedagogicalmonitoring.attendance.web.dto.AttendanceBulkUpsert;
import ma.ensias.pedagogicalmonitoring.attendance.web.dto.AttendanceHistoryResponse;
import ma.ensias.pedagogicalmonitoring.attendance.web.dto.AttendanceResponse;
import ma.ensias.pedagogicalmonitoring.attendance.web.dto.AttendanceUpsert;
import ma.ensias.pedagogicalmonitoring.common.exception.BadRequestException;
import ma.ensias.pedagogicalmonitoring.common.exception.ConflictException;
import ma.ensias.pedagogicalmonitoring.common.exception.NotFoundException;
import ma.ensias.pedagogicalmonitoring.integration.AdministrationClient;
import ma.ensias.pedagogicalmonitoring.integration.PlanningClient;
import ma.ensias.pedagogicalmonitoring.integration.PlanningSession;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class AttendanceService {

    private final SessionAttendanceRepository attendanceRepository;
    private final SessionAttendanceHistoryRepository historyRepository;
    private final PlanningClient planningClient;
    private final AdministrationClient administrationClient;

    public AttendanceService(
            SessionAttendanceRepository attendanceRepository,
            SessionAttendanceHistoryRepository historyRepository,
            PlanningClient planningClient,
            AdministrationClient administrationClient) {
        this.attendanceRepository = attendanceRepository;
        this.historyRepository = historyRepository;
        this.planningClient = planningClient;
        this.administrationClient = administrationClient;
    }

    @Transactional
    public AttendanceResponse upsert(AttendanceUpsert request, Jwt jwt) {
        requireRole(jwt, "ENSEIGNANT");
        UUID userId = userId(jwt);
        PlanningSession session = requireOwnedSession(request.sessionId(), userId);
        requireStudentInGroup(session.groupId(), request.studentUserId());
        return upsertInternal(
                request.sessionId(),
                request.studentUserId(),
                request.status(),
                request.comment(),
                userId);
    }

    @Transactional
    public List<AttendanceResponse> bulk(AttendanceBulkUpsert request, Jwt jwt) {
        requireRole(jwt, "ENSEIGNANT");
        UUID userId = userId(jwt);
        PlanningSession session = requireOwnedSession(request.sessionId(), userId);
        List<UUID> groupStudents = administrationClient.groupStudentIds(session.groupId());

        for (AttendanceBulkUpsert.AttendanceEntry entry : request.entries()) {
            if (!groupStudents.contains(entry.studentUserId())) {
                throw new BadRequestException(
                        "Étudiant hors groupe : " + entry.studentUserId());
            }
        }

        return request.entries().stream()
                .map(entry -> upsertInternal(
                        request.sessionId(),
                        entry.studentUserId(),
                        entry.status(),
                        entry.comment(),
                        userId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> list(
            UUID sessionId,
            UUID studentUserId,
            UUID groupId,
            UUID periodId,
            int page,
            int size,
            Jwt jwt) {
        UUID userId = userId(jwt);
        PageRequest pageable = PageRequest.of(page, size);

        if (hasRole(jwt, "ETUDIANT")) {
            if (studentUserId != null && !studentUserId.equals(userId)) {
                throw new AccessDeniedException(
                        "Un étudiant ne peut lire que ses propres absences");
            }
            Page<SessionAttendance> source =
                    attendanceRepository.findByStudentUserId(userId, pageable);
            return source.stream()
                    .filter(attendance -> matchesFilters(
                            attendance, sessionId, groupId, periodId))
                    .map(AttendanceResponse::from)
                    .toList();
        }

        if (hasRole(jwt, "ENSEIGNANT")) {
            Page<SessionAttendance> source = sessionId == null
                    ? attendanceRepository.findAll(pageable)
                    : attendanceRepository.findBySessionId(sessionId, pageable);
            return source.stream()
                    .filter(attendance -> {
                        PlanningSession session =
                                planningClient.getSession(attendance.getSessionId());
                        return session.teacherUserId().equals(userId);
                    })
                    .filter(attendance -> studentUserId == null
                            || attendance.getStudentUserId().equals(studentUserId))
                    .filter(attendance -> matchesFilters(
                            attendance, sessionId, groupId, periodId))
                    .map(AttendanceResponse::from)
                    .toList();
        }

        throw new AccessDeniedException(
                "Ce rôle ne peut pas consulter les absences pour l'instant");
    }

    @Transactional(readOnly = true)
    public List<AttendanceHistoryResponse> history(
            UUID attendanceId,
            int page,
            int size,
            Jwt jwt) {
        SessionAttendance attendance = attendanceRepository.findById(attendanceId)
                .orElseThrow(() -> new NotFoundException(
                        "Absence introuvable : " + attendanceId));
        UUID userId = userId(jwt);

        if (hasRole(jwt, "ENSEIGNANT")) {
            PlanningSession session =
                    planningClient.getSession(attendance.getSessionId());
            if (!session.teacherUserId().equals(userId)) {
                throw new AccessDeniedException(
                        "Cette séance appartient à un autre enseignant");
            }
        } else if (hasRole(jwt, "ETUDIANT")) {
            if (!attendance.getStudentUserId().equals(userId)) {
                throw new AccessDeniedException(
                        "Un étudiant ne peut lire que ses propres absences");
            }
        } else {
            throw new AccessDeniedException(
                    "Ce rôle ne peut pas consulter l'historique pour l'instant");
        }

        return historyRepository
                .findByAttendanceIdOrderByChangedAtAsc(
                        attendanceId, PageRequest.of(page, size))
                .stream()
                .map(AttendanceHistoryResponse::from)
                .toList();
    }

    private AttendanceResponse upsertInternal(
            UUID sessionId,
            UUID studentUserId,
            AttendanceStatus status,
            String comment,
            UUID userId) {
        try {
            SessionAttendance attendance =
                    attendanceRepository.findBySessionIdAndStudentUserId(
                                    sessionId, studentUserId)
                            .orElse(null);
            boolean isNew = attendance == null;
            if (isNew) {
                attendance = createAttendance(
                        sessionId, studentUserId, status, comment, userId);
            }

            AttendanceStatus oldStatus = attendance.getStatus();
            boolean statusChanged = !oldStatus.equals(status);
            attendance.setStatus(status);
            attendance.setComment(comment);
            attendance.setRecordedAt(Instant.now());
            attendance.setRecordedBy(userId);

            SessionAttendance saved = attendanceRepository.saveAndFlush(attendance);
            if (isNew) {
                recordHistory(saved, null, status, userId);
            } else if (statusChanged) {
                recordHistory(saved, oldStatus, status, userId);
            }
            return AttendanceResponse.from(saved);
        } catch (DataIntegrityViolationException
                 | OptimisticLockingFailureException exception) {
            throw new ConflictException(
                    "Modification concurrente ou doublon d'absence");
        }
    }

    private SessionAttendance createAttendance(
            UUID sessionId,
            UUID studentUserId,
            AttendanceStatus status,
            String comment,
            UUID userId) {
        SessionAttendance attendance = new SessionAttendance();
        attendance.setSessionId(sessionId);
        attendance.setStudentUserId(studentUserId);
        attendance.setStatus(status);
        attendance.setComment(comment);
        attendance.setRecordedAt(Instant.now());
        attendance.setRecordedBy(userId);
        return attendance;
    }

    private void recordHistory(
            SessionAttendance attendance,
            AttendanceStatus oldStatus,
            AttendanceStatus newStatus,
            UUID changedBy) {
        SessionAttendanceHistory history = new SessionAttendanceHistory();
        history.setAttendanceId(attendance.getId());
        history.setOldStatus(oldStatus);
        history.setNewStatus(newStatus);
        history.setChangedAt(Instant.now());
        history.setChangedBy(changedBy);
        historyRepository.save(history);
    }

    private PlanningSession requireOwnedSession(UUID sessionId, UUID userId) {
        PlanningSession session = planningClient.getSession(sessionId);
        if (!session.teacherUserId().equals(userId)) {
            throw new AccessDeniedException(
                    "Cette séance appartient à un autre enseignant");
        }
        return session;
    }

    private void requireStudentInGroup(UUID groupId, UUID studentUserId) {
        if (!administrationClient.groupStudentIds(groupId).contains(studentUserId)) {
            throw new BadRequestException(
                    "Étudiant hors groupe : " + studentUserId);
        }
    }

    private boolean matchesFilters(
            SessionAttendance attendance,
            UUID sessionId,
            UUID groupId,
            UUID periodId) {
        if (sessionId != null && !attendance.getSessionId().equals(sessionId)) {
            return false;
        }
        if (groupId == null && periodId == null) {
            return true;
        }
        PlanningSession session = planningClient.getSession(attendance.getSessionId());
        return (groupId == null || session.groupId().equals(groupId))
                && (periodId == null || session.periodId().equals(periodId));
    }

    private UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    private boolean hasRole(Jwt jwt, String role) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        return roles != null && roles.contains(role);
    }

    private void requireRole(Jwt jwt, String role) {
        if (!hasRole(jwt, role)) {
            throw new AccessDeniedException("Rôle requis : " + role);
        }
    }
}
