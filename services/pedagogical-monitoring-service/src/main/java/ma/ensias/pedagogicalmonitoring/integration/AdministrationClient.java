package ma.ensias.pedagogicalmonitoring.integration;

import ma.ensias.pedagogicalmonitoring.common.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.UUID;

@Component
public class AdministrationClient {

    private final RestClient restClient;
    private final String internalApiKey;

    public AdministrationClient(
            @Value("${app.administration.base-url}") String baseUrl,
            @Value("${app.internal.api-key}") String internalApiKey) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.internalApiKey = internalApiKey;
    }

    public List<UUID> groupStudentIds(UUID groupId) {
        try {
            List<UUID> ids = restClient.get()
                    .uri("/internal/groups/{id}/students", groupId)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            return ids == null ? List.of() : ids;
        } catch (org.springframework.web.client.RestClientResponseException exception) {
            throw new BadRequestException("Groupe introuvable : " + groupId);
        }
    }
}
