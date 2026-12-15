package ma.ensias.pedagogicalmonitoring.integration;

import java.util.UUID;

public interface PlanningClient {

    PlanningSession getSession(UUID sessionId);
}
