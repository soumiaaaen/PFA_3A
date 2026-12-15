package ma.ensias.pedagogicalmonitoring.integration;

import ma.ensias.pedagogicalmonitoring.common.exception.NotFoundException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@Profile("local-stub")
public class LocalStubPlanningClient implements PlanningClient {

    private final PlanningProperties.Stub stub;

    public LocalStubPlanningClient(PlanningProperties properties) {
        this.stub = properties.stub();
    }

    @Override
    public PlanningSession getSession(UUID sessionId) {
        if (!stub.sessionId().equals(sessionId)) {
            throw new NotFoundException("Séance introuvable : " + sessionId);
        }
        return new PlanningSession(
                stub.sessionId(),
                stub.groupId(),
                stub.teacherUserId(),
                stub.elementId(),
                stub.periodId(),
                stub.startAt(),
                stub.endAt(),
                stub.status());
    }
}
