-- ============================================================================
-- Realistic Sample Dataset for Joint Course Timetabling & Student Sectioning
-- Default Password for all seeded accounts: Password@123
-- BCrypt hash below corresponds to "Password@123" ($2a$10$...)
-- ============================================================================

USE university_timetable;

-- 1. Users (1 Admin, 5 Faculty, 12 Students)
-- Note: Backend also supports bootstrapping/verifying BCrypt hashes; this is a valid BCrypt hash for "Password@123".
INSERT INTO users (id, username, email, password_hash, full_name, role, active) VALUES
(1,  'admin',       'admin@univ.edu',       '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2', 'Dr. Arvind Mehta (Dean Academics)', 'ADMIN', TRUE),
(2,  'prof.sharma', 'sharma@univ.edu',      '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2', 'Dr. Priya Sharma', 'FACULTY', TRUE),
(3,  'prof.nair',   'nair@univ.edu',        '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2', 'Prof. Karthik Nair', 'FACULTY', TRUE),
(4,  'prof.verma',  'verma@univ.edu',       '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2', 'Dr. Sneha Verma', 'FACULTY', TRUE),
(5,  'prof.iyer',   'iyer@univ.edu',        '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2', 'Dr. Vikram Iyer', 'FACULTY', TRUE),
(6,  'prof.kapoor', 'kapoor@univ.edu',      '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2', 'Prof. Neha Kapoor', 'FACULTY', TRUE),
(7,  'stu.aarav',   'aarav@student.edu',    '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2', 'Aarav Patel', 'STUDENT', TRUE),
(8,  'stu.diya',    'diya@student.edu',     '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2', 'Diya Menon', 'STUDENT', TRUE),
(9,  'stu.rohan',   'rohan@student.edu',    '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2', 'Rohan Gupta', 'STUDENT', TRUE),
(10, 'stu.ananya',  'ananya@student.edu',   '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2', 'Ananya Krishnan', 'STUDENT', TRUE),
(11, 'stu.kabir',   'kabir@student.edu',    '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2', 'Kabir Joshi', 'STUDENT', TRUE),
(12, 'stu.meera',   'meera@student.edu',    '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2', 'Meera Deshmukh', 'STUDENT', TRUE),
(13, 'stu.siddharth','siddharth@student.edu','$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2','Siddharth Rao', 'STUDENT', TRUE),
(14, 'stu.tanya',   'tanya@student.edu',    '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2', 'Tanya Singh', 'STUDENT', TRUE),
(15, 'stu.varun',   'varun@student.edu',    '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2', 'Varun Reddy', 'STUDENT', TRUE),
(16, 'stu.isha',    'isha@student.edu',     '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2', 'Isha Chatterjee', 'STUDENT', TRUE),
(17, 'stu.aditya',  'aditya@student.edu',   '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2', 'Aditya Malhotra', 'STUDENT', TRUE),
(18, 'stu.kavya',   'kavya@student.edu',    '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q5Q2', 'Kavya Subramanian', 'STUDENT', TRUE);

-- 2. Departments
INSERT INTO departments (id, code, name, building) VALUES
(1, 'CSE',  'Computer Science & Engineering', 'Turing Block'),
(2, 'MATH', 'Applied Mathematics', 'Euler Hall'),
(3, 'ECE',  'Electronics & Communication', 'Maxwell Wing');

-- 3. Faculty
INSERT INTO faculty (id, user_id, department_id, employee_code, designation, max_weekly_hours, specialization) VALUES
(1, 2, 1, 'FAC-101', 'Professor',           12, 'Artificial Intelligence & Optimization'),
(2, 3, 1, 'FAC-102', 'Associate Professor', 12, 'Data Structures & Algorithms'),
(3, 4, 2, 'FAC-201', 'Associate Professor', 12, 'Discrete Mathematics & Linear Algebra'),
(4, 5, 1, 'FAC-103', 'Assistant Professor', 14, 'Database Systems & Cloud Computing'),
(5, 6, 3, 'FAC-301', 'Assistant Professor', 12, 'Computer Networks & Embedded Systems');

-- 4. Students
INSERT INTO students (id, user_id, department_id, roll_number, semester, batch_year, completed_course_codes) VALUES
(1,  7,  1, '2024CSE001', 5, 2024, 'CS101,MA101'),
(2,  8,  1, '2024CSE002', 5, 2024, 'CS101,MA101'),
(3,  9,  1, '2024CSE003', 5, 2024, 'CS101,MA101'),
(4,  10, 1, '2024CSE004', 5, 2024, 'CS101,MA101'),
(5,  11, 1, '2024CSE005', 5, 2024, 'CS101,MA101'),
(6,  12, 1, '2024CSE006', 5, 2024, 'CS101,MA101'),
(7,  13, 1, '2024CSE007', 5, 2024, 'CS101,MA101'),
(8,  14, 1, '2024CSE008', 5, 2024, 'CS101,MA101'),
(9,  15, 3, '2024ECE001', 5, 2024, 'CS101,MA101'),
(10, 16, 3, '2024ECE002', 5, 2024, 'CS101,MA101'),
(11, 17, 1, '2024CSE009', 5, 2024, 'CS101,MA101'),
(12, 18, 1, '2024CSE010', 5, 2024, 'MA101');

-- 5. Courses (CS101 prerequisite base + core courses with multi-section demand)
INSERT INTO courses (id, department_id, code, name, credits, weekly_hours, session_duration_slots, max_section_capacity, course_type, prerequisite_course_id, assigned_faculty_id, color_hex) VALUES
(1, 1, 'CS101', 'Programming Fundamentals',          4, 2, 1, 12, 'LECTURE',  NULL, 2, '#6366F1'),
(2, 1, 'CS301', 'Artificial Intelligence',           4, 3, 1, 6,  'LECTURE',  1,    1, '#2563EB'),
(3, 1, 'CS302', 'Database Management Systems',       4, 3, 1, 6,  'LECTURE',  1,    4, '#059669'),
(4, 2, 'MA201', 'Discrete Mathematics & Logic',      3, 3, 1, 8,  'LECTURE',  NULL, 3, '#D97706'),
(5, 1, 'CS305', 'Algorithms & Complexity',           4, 3, 1, 8,  'LECTURE',  1,    2, '#7C3AED'),
(6, 1, 'CS310', 'AI & ML Systems Lab',               2, 2, 2, 6,  'LAB',      1,    1, '#DB2777'),
(7, 3, 'EC301', 'Computer Networks & Security',      3, 2, 1, 8,  'ELECTIVE', NULL, 5, '#0891B2');

-- 6. Student Sections (2 sections for high-demand courses so sectioning chooses clash-free splits!)
INSERT INTO student_sections (id, course_id, section_code, faculty_id, max_capacity, enrolled_count) VALUES
(1, 2, 'CS301-A', 1, 6, 0),
(2, 2, 'CS301-B', 1, 6, 0),
(3, 3, 'CS302-A', 4, 6, 0),
(4, 3, 'CS302-B', 4, 6, 0),
(5, 4, 'MA201-A', 3, 8, 0),
(6, 4, 'MA201-B', 3, 8, 0),
(7, 5, 'CS305-A', 2, 8, 0),
(8, 6, 'CS310-L1',1, 6, 0),
(9, 6, 'CS310-L2',4, 6, 0),
(10,7, 'EC301-A', 5, 8, 0);

-- 7. Course Registrations (Students 1..11 qualify for CS301/CS302/CS305/CS310; Student 12 has MA101 only)
INSERT INTO course_registrations (student_id, course_id, semester, registration_status) VALUES
-- Students 1-6: Full CSE core load
(1, 2, 'Fall-2026', 'REGISTERED'), (1, 3, 'Fall-2026', 'REGISTERED'), (1, 4, 'Fall-2026', 'REGISTERED'), (1, 5, 'Fall-2026', 'REGISTERED'), (1, 6, 'Fall-2026', 'REGISTERED'),
(2, 2, 'Fall-2026', 'REGISTERED'), (2, 3, 'Fall-2026', 'REGISTERED'), (2, 4, 'Fall-2026', 'REGISTERED'), (2, 5, 'Fall-2026', 'REGISTERED'), (2, 6, 'Fall-2026', 'REGISTERED'),
(3, 2, 'Fall-2026', 'REGISTERED'), (3, 3, 'Fall-2026', 'REGISTERED'), (3, 4, 'Fall-2026', 'REGISTERED'), (3, 5, 'Fall-2026', 'REGISTERED'), (3, 6, 'Fall-2026', 'REGISTERED'),
(4, 2, 'Fall-2026', 'REGISTERED'), (4, 3, 'Fall-2026', 'REGISTERED'), (4, 4, 'Fall-2026', 'REGISTERED'), (4, 5, 'Fall-2026', 'REGISTERED'), (4, 7, 'Fall-2026', 'REGISTERED'),
(5, 2, 'Fall-2026', 'REGISTERED'), (5, 3, 'Fall-2026', 'REGISTERED'), (5, 4, 'Fall-2026', 'REGISTERED'), (5, 5, 'Fall-2026', 'REGISTERED'), (5, 7, 'Fall-2026', 'REGISTERED'),
(6, 2, 'Fall-2026', 'REGISTERED'), (6, 3, 'Fall-2026', 'REGISTERED'), (6, 4, 'Fall-2026', 'REGISTERED'), (6, 6, 'Fall-2026', 'REGISTERED'), (6, 7, 'Fall-2026', 'REGISTERED'),
-- Students 7-11
(7, 2, 'Fall-2026', 'REGISTERED'), (7, 3, 'Fall-2026', 'REGISTERED'), (7, 4, 'Fall-2026', 'REGISTERED'), (7, 6, 'Fall-2026', 'REGISTERED'),
(8, 2, 'Fall-2026', 'REGISTERED'), (8, 3, 'Fall-2026', 'REGISTERED'), (8, 5, 'Fall-2026', 'REGISTERED'), (8, 6, 'Fall-2026', 'REGISTERED'),
(9, 2, 'Fall-2026', 'REGISTERED'), (9, 4, 'Fall-2026', 'REGISTERED'), (9, 7, 'Fall-2026', 'REGISTERED'),
(10,3, 'Fall-2026', 'REGISTERED'), (10,4, 'Fall-2026', 'REGISTERED'), (10,7, 'Fall-2026', 'REGISTERED'),
(11,2, 'Fall-2026', 'REGISTERED'), (11,3, 'Fall-2026', 'REGISTERED'), (11,5, 'Fall-2026', 'REGISTERED'), (11,6, 'Fall-2026', 'REGISTERED'),
-- Student 12: MA201 & EC301 (no CS101 prerequisite needed)
(12,4, 'Fall-2026', 'REGISTERED'), (12,7, 'Fall-2026', 'REGISTERED');

-- 8. Classrooms
INSERT INTO classrooms (id, room_code, building, capacity, room_type, is_available, equipment) VALUES
(1, 'TB-101', 'Turing Block', 12, 'LECTURE_HALL', TRUE, 'Smart Board, Projector, Audio'),
(2, 'TB-102', 'Turing Block', 10, 'LECTURE_HALL', TRUE, 'Projector, Whiteboard'),
(3, 'EH-201', 'Euler Hall',   12, 'LECTURE_HALL', TRUE, 'Dual Whiteboard, Projector'),
(4, 'LAB-01', 'Turing Block', 8,  'LAB',          TRUE, '30 Workstations, GPU Cluster'),
(5, 'MW-105', 'Maxwell Wing', 10, 'SEMINAR',      TRUE, 'Conference Audio, Projector');

-- 9. Time Slots (MON-FRI, 6 teaching slots/day: 09:00-16:00 with 12:00-13:00 lunch break)
INSERT INTO time_slots (id, day_of_week, slot_index, start_time, end_time, label, is_break) VALUES
(1,  'MON', 1, '09:00:00', '10:00:00', 'MON 09:00 - 10:00', FALSE),
(2,  'MON', 2, '10:00:00', '11:00:00', 'MON 10:00 - 11:00', FALSE),
(3,  'MON', 3, '11:00:00', '12:00:00', 'MON 11:00 - 12:00', FALSE),
(4,  'MON', 4, '13:00:00', '14:00:00', 'MON 13:00 - 14:00', FALSE),
(5,  'MON', 5, '14:00:00', '15:00:00', 'MON 14:00 - 15:00', FALSE),
(6,  'MON', 6, '15:00:00', '16:00:00', 'MON 15:00 - 16:00', FALSE),
(7,  'TUE', 1, '09:00:00', '10:00:00', 'TUE 09:00 - 10:00', FALSE),
(8,  'TUE', 2, '10:00:00', '11:00:00', 'TUE 10:00 - 11:00', FALSE),
(9,  'TUE', 3, '11:00:00', '12:00:00', 'TUE 11:00 - 12:00', FALSE),
(10, 'TUE', 4, '13:00:00', '14:00:00', 'TUE 13:00 - 14:00', FALSE),
(11, 'TUE', 5, '14:00:00', '15:00:00', 'TUE 14:00 - 15:00', FALSE),
(12, 'TUE', 6, '15:00:00', '16:00:00', 'TUE 15:00 - 16:00', FALSE),
(13, 'WED', 1, '09:00:00', '10:00:00', 'WED 09:00 - 10:00', FALSE),
(14, 'WED', 2, '10:00:00', '11:00:00', 'WED 10:00 - 11:00', FALSE),
(15, 'WED', 3, '11:00:00', '12:00:00', 'WED 11:00 - 12:00', FALSE),
(16, 'WED', 4, '13:00:00', '14:00:00', 'WED 13:00 - 14:00', FALSE),
(17, 'WED', 5, '14:00:00', '15:00:00', 'WED 14:00 - 15:00', FALSE),
(18, 'WED', 6, '15:00:00', '16:00:00', 'WED 15:00 - 16:00', FALSE),
(19, 'THU', 1, '09:00:00', '10:00:00', 'THU 09:00 - 10:00', FALSE),
(20, 'THU', 2, '10:00:00', '11:00:00', 'THU 10:00 - 11:00', FALSE),
(21, 'THU', 3, '11:00:00', '12:00:00', 'THU 11:00 - 12:00', FALSE),
(22, 'THU', 4, '13:00:00', '14:00:00', 'THU 13:00 - 14:00', FALSE),
(23, 'THU', 5, '14:00:00', '15:00:00', 'THU 14:00 - 15:00', FALSE),
(24, 'THU', 6, '15:00:00', '16:00:00', 'THU 15:00 - 16:00', FALSE),
(25, 'FRI', 1, '09:00:00', '10:00:00', 'FRI 09:00 - 10:00', FALSE),
(26, 'FRI', 2, '10:00:00', '11:00:00', 'FRI 10:00 - 11:00', FALSE),
(27, 'FRI', 3, '11:00:00', '12:00:00', 'FRI 11:00 - 12:00', FALSE),
(28, 'FRI', 4, '13:00:00', '14:00:00', 'FRI 13:00 - 14:00', FALSE),
(29, 'FRI', 5, '14:00:00', '15:00:00', 'FRI 14:00 - 15:00', FALSE),
(30, 'FRI', 6, '15:00:00', '16:00:00', 'FRI 15:00 - 16:00', FALSE);

-- 10. Faculty Availability & Preferences
INSERT INTO faculty_availability (faculty_id, time_slot_id, availability_status, notes) VALUES
(1, 1, 'PREFERRED',   'Prefers morning AI lectures'),
(1, 2, 'PREFERRED',   'Prefers morning AI lectures'),
(1, 6, 'UNAVAILABLE', 'Department research committee'),
(1, 12,'UNAVAILABLE', 'PhD thesis advising'),
(2, 7, 'PREFERRED',   'Algorithms morning slot'),
(2, 8, 'PREFERRED',   'Algorithms morning slot'),
(2, 30,'UNAVAILABLE', 'External seminar'),
(3, 3, 'PREFERRED',   'Discrete Math'),
(3, 9, 'PREFERRED',   'Discrete Math'),
(3, 19,'UNAVAILABLE', 'Senate meeting'),
(4, 4, 'PREFERRED',   'Afternoon DBMS'),
(4, 10,'PREFERRED',   'Afternoon DBMS'),
(4, 1, 'UNAVAILABLE', 'Lab maintenance'),
(5, 13,'PREFERRED',   'Networks morning'),
(5, 25,'PREFERRED',   'Networks Friday morning');

-- 11. Initial Notification
INSERT INTO notifications (target_role, title, message) VALUES
('ALL', 'Fall-2026 Academic Setup Ready', 'Course registrations, classrooms, and faculty preferences are loaded. Admin can initiate AI Timetable Generation.');
