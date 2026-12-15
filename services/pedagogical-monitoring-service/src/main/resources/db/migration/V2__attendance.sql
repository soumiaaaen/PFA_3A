CREATE TABLE session_attendance (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    session_id       UUID NOT NULL,
    student_user_id  UUID NOT NULL,
    status           VARCHAR(20) NOT NULL,
    comment          TEXT,
    recorded_at      TIMESTAMPTZ NOT NULL,
    recorded_by      UUID NOT NULL,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_attendance_session_student UNIQUE (session_id, student_user_id)
);

CREATE TABLE session_attendance_history (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    attendance_id    UUID NOT NULL,
    old_status       VARCHAR(20),
    new_status       VARCHAR(20) NOT NULL,
    changed_at       TIMESTAMPTZ NOT NULL,
    changed_by       UUID NOT NULL
);

CREATE INDEX idx_attendance_session ON session_attendance(session_id);
CREATE INDEX idx_attendance_student ON session_attendance(student_user_id);
CREATE INDEX idx_attendance_history_attendance
    ON session_attendance_history(attendance_id, changed_at);
