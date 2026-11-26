-- Student Academic Management System (SAMS) MySQL Schema

CREATE DATABASE IF NOT EXISTS sams_db;
USE sams_db;

CREATE TABLE IF NOT EXISTS students (
    student_id VARCHAR(50) PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    program VARCHAR(150) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS courses (
    course_code VARCHAR(50) PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    credits INT NOT NULL CHECK (credits > 0),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS enrollments (
    student_id VARCHAR(50) NOT NULL,
    course_code VARCHAR(50) NOT NULL,
    enrolled_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (student_id, course_code),
    CONSTRAINT fk_enrollments_student
        FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE,
    CONSTRAINT fk_enrollments_course
        FOREIGN KEY (course_code) REFERENCES courses(course_code) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS attendance_records (
    id INT AUTO_INCREMENT PRIMARY KEY,
    student_id VARCHAR(50) NOT NULL,
    course_code VARCHAR(50) NOT NULL,
    attendance_date VARCHAR(20) NOT NULL,
    present BOOLEAN NOT NULL,
    recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_attendance_entry UNIQUE (student_id, course_code, attendance_date),
    CONSTRAINT fk_attendance_enrollment
        FOREIGN KEY (student_id, course_code) REFERENCES enrollments(student_id, course_code) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS examinations (
    exam_id VARCHAR(50) PRIMARY KEY,
    course_code VARCHAR(50) NOT NULL,
    title VARCHAR(150) NOT NULL,
    max_marks DOUBLE NOT NULL CHECK (max_marks > 0),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_examinations_course
        FOREIGN KEY (course_code) REFERENCES courses(course_code) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS exam_results (
    exam_id VARCHAR(50) NOT NULL,
    student_id VARCHAR(50) NOT NULL,
    marks_obtained DOUBLE NOT NULL CHECK (marks_obtained >= 0),
    recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (exam_id, student_id),
    CONSTRAINT fk_results_exam
        FOREIGN KEY (exam_id) REFERENCES examinations(exam_id) ON DELETE CASCADE,
    CONSTRAINT fk_results_student
        FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE
);
