package ma.ensias.pedagogicalmonitoring.attendance.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record AttendanceBulkUpsert(
        @NotNull UUID sessionId,
        @NotNull @Size(min = 1) List<@Valid AttendanceEntry> entries) {

    public record AttendanceEntry(
            @NotNull UUID studentUserId,
            @NotNull ma.ensias.pedagogicalmonitoring.attendance.entity.AttendanceStatus status,
            @Size(max = 1000) String comment) {
    }
}
