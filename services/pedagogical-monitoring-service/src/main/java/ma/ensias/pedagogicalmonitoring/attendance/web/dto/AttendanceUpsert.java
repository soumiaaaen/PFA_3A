package ma.ensias.pedagogicalmonitoring.attendance.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ma.ensias.pedagogicalmonitoring.attendance.entity.AttendanceStatus;

import java.util.UUID;

public record AttendanceUpsert(
        @NotNull UUID sessionId,
        @NotNull UUID studentUserId,
        @NotNull AttendanceStatus status,
        @Size(max = 1000) String comment) {
}
