package ma.ensias.pedagogicalmonitoring.integration;

import java.time.Instant;
import java.util.UUID;

public record PlanningSession(
        UUID id,
        UUID groupId,
        UUID teacherUserId,
        UUID elementId,
        UUID periodId,
        Instant startAt,
        Instant endAt,
        String status) {
}
