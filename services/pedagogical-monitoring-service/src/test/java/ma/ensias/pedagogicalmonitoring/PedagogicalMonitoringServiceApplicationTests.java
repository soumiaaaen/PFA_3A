package ma.ensias.pedagogicalmonitoring;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "app.jwt.secret=test-secret-change-me-au-moins-32-caracteres")
@AutoConfigureMockMvc
class PedagogicalMonitoringServiceApplicationTests {

    private static final String JWT_SECRET =
            "test-secret-change-me-au-moins-32-caracteres";
    private static final UUID USER_ID =
            UUID.fromString("857ffd73-996b-4bed-bf10-781446ca88db");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoadsAndFlywayCreatesProcessedEventTable() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pedagogical_monitoring.processed_event",
                Integer.class);
        org.junit.jupiter.api.Assertions.assertEquals(0, count);
    }

    @Test
    void whoamiWithoutTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/whoami"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void whoamiWithValidTokenReturnsUserAndRoles() throws Exception {
        mockMvc.perform(get("/api/whoami")
                        .header("Authorization", "Bearer " + token(List.of("ENSEIGNANT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(USER_ID.toString()))
                .andExpect(jsonPath("$.roles[0]").value("ENSEIGNANT"));
    }

    @Test
    void whoamiWithWrongRoleReturnsForbidden() throws Exception {
        mockMvc.perform(get("/api/whoami")
                        .header("Authorization", "Bearer " + token(List.of("UNKNOWN_ROLE"))))
                .andExpect(status().isForbidden());
    }

    private String token(List<String> roles) {
        SecretKey key = new SecretKeySpec(
                JWT_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("ensias-admin-academic")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .subject(USER_ID.toString())
                .claim("roles", roles)
                .build();
        return encoder.encode(JwtEncoderParameters.from(
                        org.springframework.security.oauth2.jwt.JwsHeader
                                .with(MacAlgorithm.HS256)
                                .build(),
                        claims))
                .getTokenValue();
    }
}
