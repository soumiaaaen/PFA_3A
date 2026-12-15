package ma.ensias.pedagogicalmonitoring.api;

import java.util.List;

public record WhoamiResponse(String userId, List<String> roles) {
}
