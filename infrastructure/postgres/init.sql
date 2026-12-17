\set ON_ERROR_STOP on

\getenv identity_password IDENTITY_DB_PASSWORD
\getenv course_password COURSE_DB_PASSWORD
\getenv assessment_password ASSESSMENT_DB_PASSWORD
\getenv progress_password PROGRESS_DB_PASSWORD

-- Identity Service
CREATE USER identity_user WITH PASSWORD :'identity_password';
CREATE DATABASE identity_db OWNER identity_user;
REVOKE ALL ON DATABASE identity_db FROM PUBLIC;

-- Course Service
CREATE USER course_user WITH PASSWORD :'course_password';
CREATE DATABASE course_db OWNER course_user;
REVOKE ALL ON DATABASE course_db FROM PUBLIC;

-- Assessment Service
CREATE USER assessment_user WITH PASSWORD :'assessment_password';
CREATE DATABASE assessment_db OWNER assessment_user;
REVOKE ALL ON DATABASE assessment_db FROM PUBLIC;

-- Progress Service
CREATE USER progress_user WITH PASSWORD :'progress_password';
CREATE DATABASE progress_db OWNER progress_user;
REVOKE ALL ON DATABASE progress_db FROM PUBLIC;
