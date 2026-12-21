CREATE TABLE assignments
(
    id           UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    course_id    UUID         NOT NULL,
    title       VARCHAR(128) NOT NULL,
    instructions TEXT         NOT NULL,
    max_points   INT          NOT NULL CHECK ( max_points > 0 ),
    deadline     TIMESTAMPTZ NOT NULL,
    status       VARCHAR(16)  NOT NULL CHECK (status IN ('DRAFT', 'PUBLISHED'))
);

CREATE TABLE submissions
(
    id            UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    assignment_id UUID REFERENCES assignments (id) NOT NULL,
    student_id    UUID                             NOT NULL,
    answer        TEXT                             NOT NULL,
    submitted_at  TIMESTAMPTZ                      NOT NULL,
    UNIQUE (assignment_id, student_id)
);

CREATE TABLE grades
(
    id            UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    submission_id UUID REFERENCES submissions (id) UNIQUE NOT NULL,
    grader_id     UUID NOT NULL,
    points        INT  NOT NULL CHECK ( points >= 0 ),
    feedback      TEXT,
    version       INT CHECK ( version > 0 ) NOT NULL,
    graded_at     TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_assignments_course_id ON assignments(course_id);
CREATE INDEX submissions_student_id ON submissions(student_id);