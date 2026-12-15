package ma.ensias.pedagogicalmonitoring.attendance.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import ma.ensias.pedagogicalmonitoring.attendance.service.AttendanceService;
import ma.ensias.pedagogicalmonitoring.attendance.web.dto.AttendanceBulkUpsert;
import ma.ensias.pedagogicalmonitoring.attendance.web.dto.AttendanceHistoryResponse;
import ma.ensias.pedagogicalmonitoring.attendance.web.dto.AttendanceResponse;
import ma.ensias.pedagogicalmonitoring.attendance.web.dto.AttendanceUpsert;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/absences")
@Validated
public class AttendanceController {

    private final AttendanceService service;

    public AttendanceController(AttendanceService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ENSEIGNANT', 'ETUDIANT')")
    public List<AttendanceResponse> list(
            @RequestParam(required = false) UUID sessionId,
            @RequestParam(required = false) UUID studentUserId,
            @RequestParam(required = false) UUID groupId,
            @RequestParam(required = false) UUID periodId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @AuthenticationPrincipal Jwt jwt) {
        return service.list(
                sessionId, studentUserId, groupId, periodId, page, size, jwt);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasRole('ENSEIGNANT')")
    public AttendanceResponse upsert(
            @Valid @RequestBody AttendanceUpsert request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.upsert(request, jwt);
    }

    @PostMapping("/bulk")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasRole('ENSEIGNANT')")
    public List<AttendanceResponse> bulk(
            @Valid @RequestBody AttendanceBulkUpsert request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.bulk(request, jwt);
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("hasAnyRole('ENSEIGNANT', 'ETUDIANT')")
    public List<AttendanceHistoryResponse> history(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @AuthenticationPrincipal Jwt jwt) {
        return service.history(id, page, size, jwt);
    }
}
