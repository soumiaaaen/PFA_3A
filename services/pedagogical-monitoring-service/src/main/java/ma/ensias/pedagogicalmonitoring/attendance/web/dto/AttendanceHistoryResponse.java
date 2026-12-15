package ma.ensias.pedagogicalmonitoring.attendance.web.dto;

import ma.ensias.pedagogicalmonitoring.attendance.entity.AttendanceStatus;
import ma.ensias.pedagogicalmonitoring.attendance.entity.SessionAttendanceHistory;

import java.time.Instant;
import java.util.UUID;

public record AttendanceHistoryResponse(
        UUID id,
        UUID attendanceId,
        AttendanceStatus oldStatus,
        AttendanceStatus newStatus,
        Instant changedAt,
        UUID changedBy) {

    public static AttendanceHistoryResponse from(
            SessionAttendanceHistory history) {
        return new AttendanceHistoryResponse(
                history.getId(),
                history.getAttendanceId(),
                history.getOldStatus(),
                history.getNewStatus(),
                history.getChangedAt(),
                history.getChangedBy());
    }
}
