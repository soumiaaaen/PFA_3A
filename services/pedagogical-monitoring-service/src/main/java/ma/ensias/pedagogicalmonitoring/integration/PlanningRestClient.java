package ma.ensias.pedagogicalmonitoring.integration;

import ma.ensias.pedagogicalmonitoring.common.exception.NotFoundException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
@Profile("!local-stub")
public class PlanningRestClient implements PlanningClient {

    private final RestClient restClient;
    private final String internalApiKey;

    public PlanningRestClient(PlanningProperties properties,
                              @org.springframework.beans.factory.annotation.Value(
                                      "${app.internal.api-key}") String internalApiKey) {
        this.restClient = RestClient.builder().baseUrl(properties.baseUrl()).build();
        this.internalApiKey = internalApiKey;
    }

    @Override
    public PlanningSession getSession(UUID sessionId) {
        try {
            return restClient.get()
                    .uri("/internal/sessions/{id}", sessionId)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError,
                            (request, response) -> {
                                throw new NotFoundException(
                                        "Séance introuvable : " + sessionId);
                            })
                    .body(PlanningSession.class);
        } catch (org.springframework.web.client.RestClientResponseException exception) {
            throw new NotFoundException("Séance introuvable : " + sessionId);
        }
    }
}
