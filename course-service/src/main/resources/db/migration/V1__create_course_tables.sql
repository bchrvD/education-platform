CREATE TABLE courses
(
    id          UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    teacher_id  UUID NOT NULL,
    title       VARCHAR(128) NOT NULL,
    description TEXT,
    status      VARCHAR(16) CHECK ( STATUS IN ('DRAFT', 'PUBLISHED') ) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE lessons(
    id UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    course_id UUID REFERENCES courses(id) NOT NULL,
    title VARCHAR(128) NOT NULL,
    content TEXT NOT NULL,
    position INT NOT NULL CHECK ( position > 0 ),
    UNIQUE (course_id, position)
);

CREATE TABLE enrollments(
    id UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    course_id UUID REFERENCES courses(id) NOT NULL,
    student_id UUID NOT NULL,
    enrolled_at TIMESTAMPTZ NOT NULL,
    UNIQUE (course_id,student_id)
);

CREATE INDEX idx_courses_teacher_id ON courses(teacher_id);
CREATE INDEX idx_courses_status_created_at_id ON courses(status,created_at,id);
CREATE INDEX idx_enrollments_student_id ON enrollments(student_id);