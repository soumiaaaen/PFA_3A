package ma.ensias.pedagogicalmonitoring.attendance.repository;

import ma.ensias.pedagogicalmonitoring.attendance.entity.SessionAttendance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SessionAttendanceRepository extends JpaRepository<SessionAttendance, UUID> {

    Optional<SessionAttendance> findBySessionIdAndStudentUserId(
            UUID sessionId, UUID studentUserId);

    Page<SessionAttendance> findBySessionId(UUID sessionId, Pageable pageable);

    Page<SessionAttendance> findByStudentUserId(UUID studentUserId, Pageable pageable);
}
