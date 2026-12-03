from typing import Dict, List, Literal, Optional
from pydantic import BaseModel, Field


class FacultyInput(BaseModel):
    id: int
    name: str
    employee_code: str = ""
    department_code: str = ""
    max_weekly_hours: int = 16


class StudentInput(BaseModel):
    id: int
    name: str
    roll_number: str
    completed_course_codes: List[str] = Field(default_factory=list)


class CourseInput(BaseModel):
    id: int
    code: str
    name: str
    weekly_hours: int = 3
    session_duration_slots: int = 1
    max_section_capacity: int = 40
    course_type: Literal["LECTURE", "LAB", "ELECTIVE"] = "LECTURE"
    prerequisite_course_id: Optional[int] = None
    prerequisite_course_code: Optional[str] = None
    assigned_faculty_id: Optional[int] = None
    color_hex: str = "#3B82F6"


class SectionInput(BaseModel):
    id: int
    course_id: int
    section_code: str
    faculty_id: Optional[int] = None
    max_capacity: int = 40


class RegistrationInput(BaseModel):
    student_id: int
    course_id: int


class ClassroomInput(BaseModel):
    id: int
    room_code: str
    building: str = ""
    capacity: int
    room_type: Literal["LECTURE_HALL", "LAB", "SEMINAR"] = "LECTURE_HALL"
    is_available: bool = True


class TimeSlotInput(BaseModel):
    id: int
    day_of_week: str
    slot_index: int
    start_time: str
    end_time: str
    label: str
    is_break: bool = False


class FacultyAvailabilityInput(BaseModel):
    faculty_id: int
    time_slot_id: int
    status: Literal["AVAILABLE", "PREFERRED", "UNAVAILABLE"] = "AVAILABLE"


class AllocationDTO(BaseModel):
    course_id: int
    course_code: str = ""
    course_name: str = ""
    section_id: int
    section_code: str = ""
    faculty_id: int
    faculty_name: str = ""
    classroom_id: int
    room_code: str = ""
    time_slot_id: int
    slot_label: str = ""
    day_of_week: str = ""
    slot_index: int = 0
    duration_slots: int = 1
    is_repaired: bool = False
    color_hex: str = "#3B82F6"
    notes: str = ""


class StudentSectionDTO(BaseModel):
    student_id: int
    student_name: str = ""
    roll_number: str = ""
    course_id: int
    course_code: str = ""
    section_id: int
    section_code: str = ""


class ConflictReportDTO(BaseModel):
    conflict_type: Literal[
        "STUDENT_CLASH",
        "FACULTY_CLASH",
        "ROOM_CLASH",
        "CAPACITY_EXCEEDED",
        "FACULTY_UNAVAILABLE",
        "PREREQUISITE_VIOLATION",
        "MISSING_HOURS",
        "SECTION_OVERFLOW",
    ]
    severity: Literal["HARD", "SOFT"] = "HARD"
    entity_description: str
    affected_students: str = ""
    affected_faculty: str = ""
    affected_courses: str = ""
    affected_classroom: str = ""
    time_slot_label: str = ""
    explanation: str
    status: Literal["DETECTED", "REPAIRED", "UNRESOLVED"] = "DETECTED"


class RepairHistoryDTO(BaseModel):
    repair_action: str
    original_allocation_summary: str
    repaired_allocation_summary: str
    explanation: str
    reason: str
    delta_cost: int = 0
    applied_automatically: bool = True


class OptimizationMetrics(BaseModel):
    fitness_score: float
    hard_violations: int
    soft_penalty: int
    preferred_slots_matched: int
    preferred_slots_total: int
    student_idle_gaps: int
    faculty_workload_std: float
    room_utilization_pct: float
    unchanged_allocations_pct: float
    solve_time_ms: int


class OptimizationRequest(BaseModel):
    semester: str = "Fall-2026"
    time_limit_seconds: int = 15
    minimize_changes: bool = True
    faculty: List[FacultyInput]
    students: List[StudentInput]
    courses: List[CourseInput]
    sections: List[SectionInput]
    registrations: List[RegistrationInput]
    classrooms: List[ClassroomInput]
    time_slots: List[TimeSlotInput]
    faculty_availability: List[FacultyAvailabilityInput] = Field(default_factory=list)
    existing_allocations: List[AllocationDTO] = Field(default_factory=list)
    existing_section_assignments: List[StudentSectionDTO] = Field(default_factory=list)


class RepairRequest(BaseModel):
    problem: OptimizationRequest
    broken_allocations: List[AllocationDTO]
    broken_section_assignments: List[StudentSectionDTO] = Field(default_factory=list)


class OptimizationResponse(BaseModel):
    status: Literal["OPTIMAL", "FEASIBLE", "INFEASIBLE"]
    message: str
    allocations: List[AllocationDTO]
    student_section_assignments: List[StudentSectionDTO]
    before_allocations: List[AllocationDTO]
    after_allocations: List[AllocationDTO]
    detected_conflicts: List[ConflictReportDTO]
    repair_history: List[RepairHistoryDTO]
    unresolved_conflicts: List[ConflictReportDTO]
    metrics: OptimizationMetrics
    section_enrollment_counts: Dict[int, int] = Field(default_factory=dict)
