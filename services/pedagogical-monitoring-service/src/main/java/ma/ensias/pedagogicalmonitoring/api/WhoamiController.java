package ma.ensias.pedagogicalmonitoring.api;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class WhoamiController {

    @GetMapping("/api/whoami")
    @PreAuthorize("hasAnyRole('ADMIN', 'CHEF_DEPARTEMENT', 'CHEF_FILIERE', 'ENSEIGNANT', 'ETUDIANT')")
    public WhoamiResponse whoami(@AuthenticationPrincipal Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        return new WhoamiResponse(jwt.getSubject(), roles == null ? List.of() : roles);
    }
}
