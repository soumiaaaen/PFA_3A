package ma.ensias.pedagogicalmonitoring.integration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Instant;
import java.util.UUID;

@ConfigurationProperties(prefix = "app.planning")
public record PlanningProperties(String baseUrl, Stub stub) {

    public record Stub(
            UUID sessionId,
            UUID groupId,
            UUID teacherUserId,
            UUID elementId,
            UUID periodId,
            Instant startAt,
            Instant endAt,
            String status) {
    }
}
