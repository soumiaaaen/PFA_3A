package ma.ensias.pedagogicalmonitoring.attendance;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(ma.ensias.pedagogicalmonitoring.TestcontainersConfiguration.class)
@SpringBootTest(properties = {
        "app.jwt.secret=test-secret-change-me-au-moins-32-caracteres",
        "app.internal.api-key=test-internal-key"
})
@AutoConfigureMockMvc
class AttendanceApiTest {

    private static final UUID SESSION_ID =
            UUID.fromString("4adff962-c586-4dc7-8b4f-8c5e99db66a4");
    private static final UUID TEACHER_ID =
            UUID.fromString("857ffd73-996b-4bed-bf10-781446ca88db");
    private static final UUID OTHER_TEACHER_ID =
            UUID.fromString("d0228017-e60f-4b00-b4f9-5f1f3db59042");
    private static final UUID STUDENT_ID =
            UUID.fromString("55a14f3f-98cc-4fd2-8254-a880f0b3aa01");
    private static final UUID STUDENT_2_ID =
            UUID.fromString("c7672698-7878-4611-9551-6cbe8f7aa302");
    private static final UUID OUTSIDE_STUDENT_ID =
            UUID.fromString("d68ee0e2-3cc1-4353-a3a9-ec29fb7b8611");
    private static final UUID GROUP_ID =
            UUID.fromString("1d6e6de6-8103-4a18-bfcd-a7a7f82c6ec2");
    private static final UUID ELEMENT_ID =
            UUID.fromString("90ee8673-b9cc-4e9f-b29a-a8919da2877f");
    private static final UUID PERIOD_ID =
            UUID.fromString("bc857df3-75ee-4dd3-a4af-f9cf09b22537");
    private static final String JWT_SECRET =
            "test-secret-change-me-au-moins-32-caracteres";

    private static final WireMockServer WIREMOCK =
            new WireMockServer(options().dynamicPort());

    static {
        WIREMOCK.start();
    }

    @DynamicPropertySource
    static void wireMockProperties(DynamicPropertyRegistry registry) {
        registry.add("app.planning.base-url",
                () -> "http://localhost:" + WIREMOCK.port());
        registry.add("app.administration.base-url",
                () -> "http://localhost:" + WIREMOCK.port());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        WIREMOCK.resetAll();
        jdbcTemplate.update(
                "DELETE FROM pedagogical_monitoring.session_attendance_history");
        jdbcTemplate.update(
                "DELETE FROM pedagogical_monitoring.session_attendance");

        WIREMOCK.stubFor(WireMock.get(urlEqualTo("/internal/sessions/" + SESSION_ID))
                .withHeader("X-Internal-Key", equalTo("test-internal-key"))
                .willReturn(WireMock.aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "id": "%s",
                                  "groupId": "%s",
                                  "teacherUserId": "%s",
                                  "elementId": "%s",
                                  "periodId": "%s",
                                  "startAt": "2026-12-14T10:30:00Z",
                                  "endAt": "2026-12-14T12:30:00Z",
                                  "status": "CONFIRMED"
                                }
                                """.formatted(
                                SESSION_ID, GROUP_ID, TEACHER_ID,
                                ELEMENT_ID, PERIOD_ID))));

        WIREMOCK.stubFor(WireMock.get(
                        urlEqualTo("/internal/groups/" + GROUP_ID + "/students"))
                .withHeader("X-Internal-Key", equalTo("test-internal-key"))
                .willReturn(WireMock.aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                ["%s", "%s"]
                                """.formatted(STUDENT_ID, STUDENT_2_ID))));
    }

    @AfterAll
    static void stopWireMock() {
        WIREMOCK.stop();
    }

    @Test
    void teacherCanUpsertAndDuplicateDoesNotCreateASecondRow() throws Exception {
        String body = attendanceBody(STUDENT_ID, "PRESENT");

        mockMvc.perform(post("/api/absences")
                        .header("Authorization", "Bearer " + token(TEACHER_ID, "ENSEIGNANT"))
                        .contentType("application/json")
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentUserId").value(STUDENT_ID.toString()));

        mockMvc.perform(post("/api/absences")
                        .header("Authorization", "Bearer " + token(TEACHER_ID, "ENSEIGNANT"))
                        .contentType("application/json")
                        .content(body))
                .andExpect(status().isOk());

        assertEquals(1, attendanceCount());
        assertEquals(1, historyCount());
    }

    @Test
    void otherTeacherGetsForbidden() throws Exception {
        mockMvc.perform(post("/api/absences")
                        .header("Authorization", "Bearer "
                                + token(OTHER_TEACHER_ID, "ENSEIGNANT"))
                        .contentType("application/json")
                        .content(attendanceBody(STUDENT_ID, "PRESENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentOutsideGroupGetsBadRequest() throws Exception {
        mockMvc.perform(post("/api/absences")
                        .header("Authorization", "Bearer " + token(TEACHER_ID, "ENSEIGNANT"))
                        .contentType("application/json")
                        .content(attendanceBody(OUTSIDE_STUDENT_ID, "ABSENT")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void bulkInvalidEntryRollsBackEverything() throws Exception {
        mockMvc.perform(post("/api/absences/bulk")
                        .header("Authorization", "Bearer " + token(TEACHER_ID, "ENSEIGNANT"))
                        .contentType("application/json")
                        .content("""
                                {
                                  "sessionId": "%s",
                                  "entries": [
                                    {"studentUserId": "%s", "status": "PRESENT"},
                                    {"studentUserId": "%s", "status": "ABSENT"}
                                  ]
                                }
                                """.formatted(SESSION_ID, STUDENT_ID, OUTSIDE_STUDENT_ID)))
                .andExpect(status().isBadRequest());

        assertEquals(0, attendanceCount());
        assertEquals(0, historyCount());
    }

    @Test
    void studentReadsOnlyOwnAbsences() throws Exception {
        mockMvc.perform(post("/api/absences/bulk")
                        .header("Authorization", "Bearer " + token(TEACHER_ID, "ENSEIGNANT"))
                        .contentType("application/json")
                        .content("""
                                {
                                  "sessionId": "%s",
                                  "entries": [
                                    {"studentUserId": "%s", "status": "PRESENT"},
                                    {"studentUserId": "%s", "status": "ABSENT"}
                                  ]
                                }
                                """.formatted(SESSION_ID, STUDENT_ID, STUDENT_2_ID)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/absences")
                        .header("Authorization", "Bearer " + token(STUDENT_ID, "ETUDIANT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].studentUserId").value(STUDENT_ID.toString()));
    }

    @Test
    void requestWithoutTokenGetsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/absences"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void concurrentUpdateReturnsConflict() throws Exception {
        mockMvc.perform(post("/api/absences")
                        .header("Authorization", "Bearer " + token(TEACHER_ID, "ENSEIGNANT"))
                        .contentType("application/json")
                        .content(attendanceBody(STUDENT_ID, "PRESENT")))
                .andExpect(status().isOk());

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Integer> absent = executor.submit(() -> {
                ready.countDown();
                start.await();
                return mockMvc.perform(post("/api/absences")
                                .header("Authorization", "Bearer "
                                        + token(TEACHER_ID, "ENSEIGNANT"))
                                .contentType("application/json")
                                .content(attendanceBody(STUDENT_ID, "ABSENT")))
                        .andReturn().getResponse().getStatus();
            });
            Future<Integer> present = executor.submit(() -> {
                ready.countDown();
                start.await();
                return mockMvc.perform(post("/api/absences")
                                .header("Authorization", "Bearer "
                                        + token(TEACHER_ID, "ENSEIGNANT"))
                                .contentType("application/json")
                                .content(attendanceBody(STUDENT_ID, "PRESENT")))
                        .andReturn().getResponse().getStatus();
            });

            ready.await();
            start.countDown();
            List<Integer> statuses = List.of(absent.get(), present.get());
            assertTrue(statuses.contains(409),
                    "Expected one concurrent request to return 409: " + statuses);
        } finally {
            executor.shutdownNow();
        }
    }

    private String attendanceBody(UUID studentId, String status) {
        return """
                {
                  "sessionId": "%s",
                  "studentUserId": "%s",
                  "status": "%s"
                }
                """.formatted(SESSION_ID, studentId, status);
    }

    private int attendanceCount() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pedagogical_monitoring.session_attendance",
                Integer.class);
        return count == null ? 0 : count;
    }

    private int historyCount() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pedagogical_monitoring.session_attendance_history",
                Integer.class);
        return count == null ? 0 : count;
    }

    private String token(UUID userId, String role) {
        SecretKey key = new SecretKeySpec(
                JWT_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtEncoder encoder = new NimbusJwtEncoder(
                new com.nimbusds.jose.jwk.source.ImmutableSecret<>(key));
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("ensias-admin-academic")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .subject(userId.toString())
                .claim("roles", List.of(role))
                .build();
        return encoder.encode(JwtEncoderParameters.from(
                        org.springframework.security.oauth2.jwt.JwsHeader
                                .with(MacAlgorithm.HS256)
                                .build(),
                        claims))
                .getTokenValue();
    }
}
