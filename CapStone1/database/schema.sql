-- ============================================================================
-- Joint Course Timetabling and Student Sectioning with Explainable Conflict Repair
-- MySQL 8.0 Relational Schema
-- ============================================================================

CREATE DATABASE IF NOT EXISTS university_timetable
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE university_timetable;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS repair_history;
DROP TABLE IF EXISTS conflict_reports;
DROP TABLE IF EXISTS timetable_student_sections;
DROP TABLE IF EXISTS timetable_allocations;
DROP TABLE IF EXISTS timetables;
DROP TABLE IF EXISTS faculty_availability;
DROP TABLE IF EXISTS time_slots;
DROP TABLE IF EXISTS classrooms;
DROP TABLE IF EXISTS course_registrations;
DROP TABLE IF EXISTS student_sections;
DROP TABLE IF EXISTS courses;
DROP TABLE IF EXISTS students;
DROP TABLE IF EXISTS faculty;
DROP TABLE IF EXISTS departments;
DROP TABLE IF EXISTS users;

SET FOREIGN_KEY_CHECKS = 1;

-- 1. Users (Authentication & Role-Based Access Control)
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    role ENUM('ADMIN', 'FACULTY', 'STUDENT') NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. Departments
CREATE TABLE departments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(16) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    building VARCHAR(80) NOT NULL
) ENGINE=InnoDB;

-- 3. Faculty
CREATE TABLE faculty (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    department_id BIGINT NOT NULL,
    employee_code VARCHAR(32) NOT NULL UNIQUE,
    designation VARCHAR(80) NOT NULL,
    max_weekly_hours INT NOT NULL DEFAULT 16,
    specialization VARCHAR(150),
    CONSTRAINT fk_faculty_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_faculty_dept FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 4. Students
CREATE TABLE students (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    department_id BIGINT NOT NULL,
    roll_number VARCHAR(32) NOT NULL UNIQUE,
    semester INT NOT NULL DEFAULT 5,
    batch_year INT NOT NULL DEFAULT 2024,
    completed_course_codes VARCHAR(500) DEFAULT '',
    CONSTRAINT fk_student_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_student_dept FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 5. Courses
CREATE TABLE courses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    department_id BIGINT NOT NULL,
    code VARCHAR(24) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    credits INT NOT NULL DEFAULT 3,
    weekly_hours INT NOT NULL DEFAULT 3,
    session_duration_slots INT NOT NULL DEFAULT 1,
    max_section_capacity INT NOT NULL DEFAULT 40,
    course_type ENUM('LECTURE', 'LAB', 'ELECTIVE') NOT NULL DEFAULT 'LECTURE',
    prerequisite_course_id BIGINT NULL,
    assigned_faculty_id BIGINT NULL,
    color_hex VARCHAR(16) NOT NULL DEFAULT '#3B82F6',
    CONSTRAINT fk_course_dept FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT,
    CONSTRAINT fk_course_prereq FOREIGN KEY (prerequisite_course_id) REFERENCES courses(id) ON DELETE SET NULL,
    CONSTRAINT fk_course_faculty FOREIGN KEY (assigned_faculty_id) REFERENCES faculty(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 6. Student Sections
CREATE TABLE student_sections (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    course_id BIGINT NOT NULL,
    section_code VARCHAR(24) NOT NULL,
    faculty_id BIGINT NULL,
    max_capacity INT NOT NULL DEFAULT 40,
    enrolled_count INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_course_section (course_id, section_code),
    CONSTRAINT fk_section_course FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE,
    CONSTRAINT fk_section_faculty FOREIGN KEY (faculty_id) REFERENCES faculty(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 7. Course Registrations
CREATE TABLE course_registrations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    assigned_section_id BIGINT NULL,
    semester VARCHAR(32) NOT NULL DEFAULT 'Fall-2026',
    registration_status ENUM('REGISTERED', 'SECTIONED', 'WAITLISTED', 'DROPPED') NOT NULL DEFAULT 'REGISTERED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_student_course_sem (student_id, course_id, semester),
    CONSTRAINT fk_reg_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_reg_course FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE,
    CONSTRAINT fk_reg_section FOREIGN KEY (assigned_section_id) REFERENCES student_sections(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 8. Classrooms
CREATE TABLE classrooms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    room_code VARCHAR(32) NOT NULL UNIQUE,
    building VARCHAR(80) NOT NULL,
    capacity INT NOT NULL,
    room_type ENUM('LECTURE_HALL', 'LAB', 'SEMINAR') NOT NULL DEFAULT 'LECTURE_HALL',
    is_available BOOLEAN NOT NULL DEFAULT TRUE,
    equipment VARCHAR(200) DEFAULT 'Projector, Whiteboard'
) ENGINE=InnoDB;

-- 9. Time Slots
CREATE TABLE time_slots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    day_of_week ENUM('MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT') NOT NULL,
    slot_index INT NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    label VARCHAR(40) NOT NULL,
    is_break BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE KEY uk_day_slot (day_of_week, slot_index)
) ENGINE=InnoDB;

-- 10. Faculty Availability & Preferences
CREATE TABLE faculty_availability (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    faculty_id BIGINT NOT NULL,
    time_slot_id BIGINT NOT NULL,
    availability_status ENUM('AVAILABLE', 'PREFERRED', 'UNAVAILABLE') NOT NULL DEFAULT 'AVAILABLE',
    notes VARCHAR(200),
    UNIQUE KEY uk_fac_slot (faculty_id, time_slot_id),
    CONSTRAINT fk_avail_faculty FOREIGN KEY (faculty_id) REFERENCES faculty(id) ON DELETE CASCADE,
    CONSTRAINT fk_avail_slot FOREIGN KEY (time_slot_id) REFERENCES time_slots(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 11. Timetables (Versioned Master Timetable Header)
CREATE TABLE timetables (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    semester VARCHAR(32) NOT NULL DEFAULT 'Fall-2026',
    version_number INT NOT NULL DEFAULT 1,
    status ENUM('DRAFT', 'OPTIMIZED', 'PUBLISHED', 'ARCHIVED') NOT NULL DEFAULT 'DRAFT',
    parent_timetable_id BIGINT NULL,
    fitness_score DOUBLE NOT NULL DEFAULT 0.0,
    hard_violations INT NOT NULL DEFAULT 0,
    soft_penalty INT NOT NULL DEFAULT 0,
    summary TEXT,
    created_by BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMP NULL,
    CONSTRAINT fk_tt_parent FOREIGN KEY (parent_timetable_id) REFERENCES timetables(id) ON DELETE SET NULL,
    CONSTRAINT fk_tt_creator FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 12. Timetable Allocations (Section -> Faculty + Classroom + TimeSlot)
CREATE TABLE timetable_allocations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    timetable_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    section_id BIGINT NOT NULL,
    faculty_id BIGINT NOT NULL,
    classroom_id BIGINT NOT NULL,
    time_slot_id BIGINT NOT NULL,
    duration_slots INT NOT NULL DEFAULT 1,
    is_repaired BOOLEAN NOT NULL DEFAULT FALSE,
    color_hex VARCHAR(16) NOT NULL DEFAULT '#3B82F6',
    notes VARCHAR(255),
    CONSTRAINT fk_alloc_tt FOREIGN KEY (timetable_id) REFERENCES timetables(id) ON DELETE CASCADE,
    CONSTRAINT fk_alloc_course FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE,
    CONSTRAINT fk_alloc_section FOREIGN KEY (section_id) REFERENCES student_sections(id) ON DELETE CASCADE,
    CONSTRAINT fk_alloc_faculty FOREIGN KEY (faculty_id) REFERENCES faculty(id) ON DELETE RESTRICT,
    CONSTRAINT fk_alloc_room FOREIGN KEY (classroom_id) REFERENCES classrooms(id) ON DELETE RESTRICT,
    CONSTRAINT fk_alloc_slot FOREIGN KEY (time_slot_id) REFERENCES time_slots(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 12b. Per-Timetable Student Sectioning Snapshot
CREATE TABLE timetable_student_sections (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    timetable_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    section_id BIGINT NOT NULL,
    UNIQUE KEY uk_tt_stu_course (timetable_id, student_id, course_id),
    CONSTRAINT fk_ttss_tt FOREIGN KEY (timetable_id) REFERENCES timetables(id) ON DELETE CASCADE,
    CONSTRAINT fk_ttss_stu FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_ttss_course FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE,
    CONSTRAINT fk_ttss_sec FOREIGN KEY (section_id) REFERENCES student_sections(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 13. Conflict Reports
CREATE TABLE conflict_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    timetable_id BIGINT NOT NULL,
    conflict_type ENUM(
        'STUDENT_CLASH',
        'FACULTY_CLASH',
        'ROOM_CLASH',
        'CAPACITY_EXCEEDED',
        'FACULTY_UNAVAILABLE',
        'PREREQUISITE_VIOLATION',
        'MISSING_HOURS',
        'SECTION_OVERFLOW'
    ) NOT NULL,
    severity ENUM('HARD', 'SOFT') NOT NULL DEFAULT 'HARD',
    entity_description VARCHAR(255) NOT NULL,
    affected_students TEXT,
    affected_faculty VARCHAR(255),
    affected_courses VARCHAR(255),
    affected_classroom VARCHAR(100),
    time_slot_label VARCHAR(80),
    explanation TEXT NOT NULL,
    status ENUM('DETECTED', 'REPAIRED', 'UNRESOLVED') NOT NULL DEFAULT 'DETECTED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_conf_tt FOREIGN KEY (timetable_id) REFERENCES timetables(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 14. Repair History (Explainable Before/After Audit Trail)
CREATE TABLE repair_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    timetable_id BIGINT NOT NULL,
    conflict_report_id BIGINT NULL,
    repair_action VARCHAR(120) NOT NULL,
    original_allocation_summary TEXT NOT NULL,
    repaired_allocation_summary TEXT NOT NULL,
    explanation TEXT NOT NULL,
    reason TEXT NOT NULL,
    delta_cost INT NOT NULL DEFAULT 0,
    applied_automatically BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rep_tt FOREIGN KEY (timetable_id) REFERENCES timetables(id) ON DELETE CASCADE,
    CONSTRAINT fk_rep_conf FOREIGN KEY (conflict_report_id) REFERENCES conflict_reports(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 15. Notifications
CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL,
    target_role ENUM('ALL', 'ADMIN', 'FACULTY', 'STUDENT') NOT NULL DEFAULT 'ALL',
    title VARCHAR(150) NOT NULL,
    message TEXT NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    timetable_id BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_notif_tt FOREIGN KEY (timetable_id) REFERENCES timetables(id) ON DELETE SET NULL
) ENGINE=InnoDB;
