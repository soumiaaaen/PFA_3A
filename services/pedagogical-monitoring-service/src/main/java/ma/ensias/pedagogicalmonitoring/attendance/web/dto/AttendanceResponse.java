package ma.ensias.pedagogicalmonitoring.attendance.web.dto;

import ma.ensias.pedagogicalmonitoring.attendance.entity.AttendanceStatus;
import ma.ensias.pedagogicalmonitoring.attendance.entity.SessionAttendance;

import java.time.Instant;
import java.util.UUID;

public record AttendanceResponse(
        UUID id,
        UUID sessionId,
        UUID studentUserId,
        AttendanceStatus status,
        String comment,
        Instant recordedAt,
        UUID recordedBy) {

    public static AttendanceResponse from(SessionAttendance attendance) {
        return new AttendanceResponse(
                attendance.getId(),
                attendance.getSessionId(),
                attendance.getStudentUserId(),
                attendance.getStatus(),
                attendance.getComment(),
                attendance.getRecordedAt(),
                attendance.getRecordedBy());
    }
}
