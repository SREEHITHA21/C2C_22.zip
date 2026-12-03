from app.main import detect, health, optimize, repair
from app.models import (
    AllocationDTO,
    ClassroomInput,
    CourseInput,
    FacultyAvailabilityInput,
    FacultyInput,
    OptimizationRequest,
    RegistrationInput,
    RepairRequest,
    SectionInput,
    StudentInput,
    StudentSectionDTO,
    TimeSlotInput,
)


def _sample_request() -> OptimizationRequest:
    slots = []
    sid = 1
    for day in ["MON", "TUE", "WED", "THU", "FRI"]:
        for idx, (st, en) in enumerate(
            [("09:00", "10:00"), ("10:00", "11:00"), ("11:00", "12:00"), ("13:00", "14:00"), ("14:00", "15:00")],
            start=1,
        ):
            slots.append(
                TimeSlotInput(
                    id=sid,
                    day_of_week=day,
                    slot_index=idx,
                    start_time=st,
                    end_time=en,
                    label=f"{day} {st} - {en}",
                )
            )
            sid += 1

    return OptimizationRequest(
        semester="Fall-2026",
        time_limit_seconds=10,
        faculty=[
            FacultyInput(id=1, name="Dr. Priya Sharma", max_weekly_hours=12),
            FacultyInput(id=2, name="Prof. Karthik Nair", max_weekly_hours=12),
            FacultyInput(id=3, name="Dr. Sneha Verma", max_weekly_hours=12),
        ],
        students=[
            StudentInput(id=1, name="Aarav Patel", roll_number="2024CSE001", completed_course_codes=["CS101"]),
            StudentInput(id=2, name="Diya Menon", roll_number="2024CSE002", completed_course_codes=["CS101"]),
            StudentInput(id=3, name="Rohan Gupta", roll_number="2024CSE003", completed_course_codes=["CS101"]),
            StudentInput(id=4, name="Kavya Subramanian", roll_number="2024CSE010", completed_course_codes=[]),
        ],
        courses=[
            CourseInput(
                id=1, code="CS301", name="Artificial Intelligence", weekly_hours=3,
                session_duration_slots=1, max_section_capacity=2, course_type="LECTURE",
                prerequisite_course_code="CS101", assigned_faculty_id=1, color_hex="#2563EB"
            ),
            CourseInput(
                id=2, code="MA201", name="Discrete Mathematics", weekly_hours=3,
                session_duration_slots=1, max_section_capacity=4, course_type="LECTURE",
                assigned_faculty_id=3, color_hex="#D97706"
            ),
            CourseInput(
                id=3, code="CS310", name="AI Systems Lab", weekly_hours=2,
                session_duration_slots=2, max_section_capacity=3, course_type="LAB",
                prerequisite_course_code="CS101", assigned_faculty_id=2, color_hex="#DB2777"
            ),
        ],
        sections=[
            SectionInput(id=1, course_id=1, section_code="CS301-A", faculty_id=1, max_capacity=2),
            SectionInput(id=2, course_id=1, section_code="CS301-B", faculty_id=1, max_capacity=2),
            SectionInput(id=3, course_id=2, section_code="MA201-A", faculty_id=3, max_capacity=4),
            SectionInput(id=4, course_id=3, section_code="CS310-L1", faculty_id=2, max_capacity=3),
        ],
        registrations=[
            RegistrationInput(student_id=1, course_id=1),
            RegistrationInput(student_id=1, course_id=2),
            RegistrationInput(student_id=1, course_id=3),
            RegistrationInput(student_id=2, course_id=1),
            RegistrationInput(student_id=2, course_id=2),
            RegistrationInput(student_id=2, course_id=3),
            RegistrationInput(student_id=3, course_id=1),
            RegistrationInput(student_id=3, course_id=2),
            RegistrationInput(student_id=3, course_id=3),
            RegistrationInput(student_id=4, course_id=1),
            RegistrationInput(student_id=4, course_id=2),
        ],
        classrooms=[
            ClassroomInput(id=1, room_code="TB-101", capacity=5, room_type="LECTURE_HALL"),
            ClassroomInput(id=2, room_code="EH-201", capacity=5, room_type="LECTURE_HALL"),
            ClassroomInput(id=3, room_code="LAB-01", capacity=4, room_type="LAB"),
        ],
        time_slots=slots,
        faculty_availability=[
            FacultyAvailabilityInput(faculty_id=1, time_slot_id=1, status="PREFERRED"),
            FacultyAvailabilityInput(faculty_id=1, time_slot_id=5, status="UNAVAILABLE"),
        ],
    )


def test_health():
    res = health()
    assert res["status"] == "UP"


def test_joint_optimize_and_prerequisite_check():
    req = _sample_request()
    data = optimize(req)
    assert data.status in ("OPTIMAL", "FEASIBLE")
    assert data.metrics.hard_violations == 0
    assert len(data.allocations) > 0
    prereqs = [c for c in data.unresolved_conflicts if c.conflict_type == "PREREQUISITE_VIOLATION"]
    assert len(prereqs) == 1
    assert "Kavya" in prereqs[0].affected_students
    counts = data.section_enrollment_counts
    assert counts[1] + counts[2] == 3
    assert counts[1] <= 2 and counts[2] <= 2


def test_explainable_conflict_repair():
    req = _sample_request()
    broken_allocs = [
        AllocationDTO(course_id=1, section_id=1, faculty_id=1, classroom_id=1, time_slot_id=1, duration_slots=1),
        AllocationDTO(course_id=2, section_id=3, faculty_id=3, classroom_id=1, time_slot_id=1, duration_slots=1),
    ]
    broken_secs = [
        StudentSectionDTO(student_id=1, course_id=1, section_id=1),
        StudentSectionDTO(student_id=1, course_id=2, section_id=3),
    ]
    data = repair(RepairRequest(problem=req, broken_allocations=broken_allocs, broken_section_assignments=broken_secs))
    assert data.status in ("OPTIMAL", "FEASIBLE")
    assert data.metrics.hard_violations == 0
    assert len(data.repair_history) >= 1
    assert any(r.status == "REPAIRED" for r in data.detected_conflicts)
    assert any("AI Repair:" in h.explanation for h in data.repair_history)


def test_infeasible_explanation():
    req = _sample_request()
    req.sections[0].max_capacity = 1
    req.sections[1].max_capacity = 1
    data = optimize(req)
    assert data.status == "INFEASIBLE"
    assert len(data.unresolved_conflicts) >= 1
