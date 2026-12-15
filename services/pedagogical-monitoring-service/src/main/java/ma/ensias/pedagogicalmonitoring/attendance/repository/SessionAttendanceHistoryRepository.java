package ma.ensias.pedagogicalmonitoring.attendance.repository;

import ma.ensias.pedagogicalmonitoring.attendance.entity.SessionAttendanceHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SessionAttendanceHistoryRepository
        extends JpaRepository<SessionAttendanceHistory, UUID> {

    Page<SessionAttendanceHistory> findByAttendanceIdOrderByChangedAtAsc(
            UUID attendanceId, Pageable pageable);
}
