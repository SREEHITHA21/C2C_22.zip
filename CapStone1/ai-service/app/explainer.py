from collections import defaultdict
from typing import Dict, List, Optional, Tuple

from .models import (
    AllocationDTO,
    ConflictReportDTO,
    OptimizationRequest,
    RepairHistoryDTO,
    StudentSectionDTO,
)


def _slot_map_by_day_idx(req: OptimizationRequest) -> Dict[Tuple[str, int], int]:
    return {(ts.day_of_week, ts.slot_index): ts.id for ts in req.time_slots if not ts.is_break}


def _covered_slot_ids(
    alloc: AllocationDTO,
    slot_by_id: Dict[int, object],
    day_idx_to_id: Dict[Tuple[str, int], int],
) -> List[int]:
    ts = slot_by_id.get(alloc.time_slot_id)
    if not ts:
        return [alloc.time_slot_id]
    ids = [ts.id]
    for offset in range(1, max(1, alloc.duration_slots)):
        nxt = day_idx_to_id.get((ts.day_of_week, ts.slot_index + offset))
        if nxt is not None:
            ids.append(nxt)
    return ids


def enrich_allocations(
    req: OptimizationRequest, allocations: List[AllocationDTO]
) -> List[AllocationDTO]:
    courses = {c.id: c for c in req.courses}
    sections = {s.id: s for s in req.sections}
    faculty = {f.id: f for f in req.faculty}
    rooms = {r.id: r for r in req.classrooms}
    slots = {ts.id: ts for ts in req.time_slots}

    enriched: List[AllocationDTO] = []
    for a in allocations:
        c = courses.get(a.course_id)
        s = sections.get(a.section_id)
        f = faculty.get(a.faculty_id)
        r = rooms.get(a.classroom_id)
        ts = slots.get(a.time_slot_id)
        enriched.append(
            a.model_copy(
                update={
                    "course_code": c.code if c else a.course_code,
                    "course_name": c.name if c else a.course_name,
                    "color_hex": c.color_hex if c else a.color_hex,
                    "section_code": s.section_code if s else a.section_code,
                    "faculty_name": f.name if f else a.faculty_name,
                    "room_code": r.room_code if r else a.room_code,
                    "slot_label": ts.label if ts else a.slot_label,
                    "day_of_week": ts.day_of_week if ts else a.day_of_week,
                    "slot_index": ts.slot_index if ts else a.slot_index,
                }
            )
        )
    return enriched


def enrich_student_sections(
    req: OptimizationRequest, assignments: List[StudentSectionDTO]
) -> List[StudentSectionDTO]:
    students = {st.id: st for st in req.students}
    courses = {c.id: c for c in req.courses}
    sections = {s.id: s for s in req.sections}
    out: List[StudentSectionDTO] = []
    for item in assignments:
        st = students.get(item.student_id)
        c = courses.get(item.course_id)
        s = sections.get(item.section_id)
        out.append(
            item.model_copy(
                update={
                    "student_name": st.name if st else item.student_name,
                    "roll_number": st.roll_number if st else item.roll_number,
                    "course_code": c.code if c else item.course_code,
                    "section_code": s.section_code if s else item.section_code,
                }
            )
        )
    return out


def build_naive_baseline(
    req: OptimizationRequest,
) -> Tuple[List[AllocationDTO], List[StudentSectionDTO]]:
    """
    Constructs a fast greedy/unoptimized initial draft without cross-student clash checks
    so the XAI module can demonstrate detected clashes and explain how CP-SAT repaired them.
    """
    courses = {c.id: c for c in req.courses}
    sections_by_course: Dict[int, List[object]] = defaultdict(list)
    for sec in req.sections:
        sections_by_course[sec.course_id].append(sec)

    active_slots = sorted(
        [ts for ts in req.time_slots if not ts.is_break],
        key=lambda x: (x.day_of_week, x.slot_index),
    )
    day_idx_to_id = _slot_map_by_day_idx(req)
    rooms = [r for r in req.classrooms if r.is_available]
    lab_rooms = [r for r in rooms if r.room_type == "LAB"] or rooms
    lec_rooms = [r for r in rooms if r.room_type != "LAB"] or rooms

    # Naive student sectioning: pack into first section until full
    sec_counts: Dict[int, int] = defaultdict(int)
    stu_secs: List[StudentSectionDTO] = []
    for reg in req.registrations:
        c = courses.get(reg.course_id)
        if not c:
            continue
        c_secs = sections_by_course.get(c.id, [])
        if not c_secs:
            continue
        chosen = c_secs[0]
        for candidate in c_secs:
            if sec_counts[candidate.id] < candidate.max_capacity:
                chosen = candidate
                break
        sec_counts[chosen.id] += 1
        stu_secs.append(
            StudentSectionDTO(
                student_id=reg.student_id,
                course_id=c.id,
                section_id=chosen.id,
            )
        )

    # Naive timetabling: put every course's sections into early slots (intentionally ignores student clashes!)
    allocs: List[AllocationDTO] = []
    slot_cursor = 0
    for sec in req.sections:
        c = courses.get(sec.course_id)
        if not c:
            continue
        fac_id = sec.faculty_id or c.assigned_faculty_id
        if fac_id is None and req.faculty:
            fac_id = req.faculty[0].id
        if fac_id is None or not active_slots or not rooms:
            continue

        dur = max(1, c.session_duration_slots)
        num_sessions = max(1, c.weekly_hours // dur)
        candidate_rooms = lab_rooms if c.course_type == "LAB" else lec_rooms
        room = candidate_rooms[sec.id % len(candidate_rooms)]

        for k in range(num_sessions):
            # Intentionally wrap around early slots to expose realistic student/room clashes
            ts = active_slots[(slot_cursor + k * 5) % min(len(active_slots), 10)]
            if dur > 1 and (ts.day_of_week, ts.slot_index + dur - 1) not in day_idx_to_id:
                for cand_ts in active_slots:
                    if (cand_ts.day_of_week, cand_ts.slot_index + dur - 1) in day_idx_to_id:
                        ts = cand_ts
                        break
            allocs.append(
                AllocationDTO(
                    course_id=c.id,
                    section_id=sec.id,
                    faculty_id=fac_id,
                    classroom_id=room.id,
                    time_slot_id=ts.id,
                    duration_slots=dur,
                    is_repaired=False,
                    color_hex=c.color_hex,
                    notes="Initial unoptimized draft",
                )
            )
        slot_cursor = (slot_cursor + 1) % 4

    return enrich_allocations(req, allocs), enrich_student_sections(req, stu_secs)


def detect_conflicts(
    req: OptimizationRequest,
    allocations: List[AllocationDTO],
    section_assignments: List[StudentSectionDTO],
) -> List[ConflictReportDTO]:
    allocations = enrich_allocations(req, allocations)
    section_assignments = enrich_student_sections(req, section_assignments)

    courses = {c.id: c for c in req.courses}
    sections = {s.id: s for s in req.sections}
    faculty = {f.id: f for f in req.faculty}
    students = {st.id: st for st in req.students}
    rooms = {r.id: r for r in req.classrooms}
    slots = {ts.id: ts for ts in req.time_slots}
    day_idx_to_id = _slot_map_by_day_idx(req)

    unavail_set = {
        (fa.faculty_id, fa.time_slot_id)
        for fa in req.faculty_availability
        if fa.status == "UNAVAILABLE"
    }

    conflicts: List[ConflictReportDTO] = []

    # 1. Prerequisite violations
    for reg in req.registrations:
        st = students.get(reg.student_id)
        c = courses.get(reg.course_id)
        if not st or not c:
            continue
        prereq_code = c.prerequisite_course_code
        if not prereq_code and c.prerequisite_course_id and c.prerequisite_course_id in courses:
            prereq_code = courses[c.prerequisite_course_id].code
        if prereq_code and prereq_code not in st.completed_course_codes:
            conflicts.append(
                ConflictReportDTO(
                    conflict_type="PREREQUISITE_VIOLATION",
                    severity="HARD",
                    entity_description=f"{st.name} ({st.roll_number}) -> {c.code}",
                    affected_students=f"{st.name} ({st.roll_number})",
                    affected_courses=f"{c.code} (requires {prereq_code})",
                    explanation=(
                        f"Student {st.name} ({st.roll_number}) registered for {c.code} ({c.name}) "
                        f"without completing required prerequisite {prereq_code}."
                    ),
                    status="DETECTED",
                )
            )

    # 2. Section enrollment vs section max capacity
    enrolled_by_section: Dict[int, List[StudentSectionDTO]] = defaultdict(list)
    for sa in section_assignments:
        enrolled_by_section[sa.section_id].append(sa)

    for sec_id, members in enrolled_by_section.items():
        sec = sections.get(sec_id)
        if sec and len(members) > sec.max_capacity:
            c = courses.get(sec.course_id)
            conflicts.append(
                ConflictReportDTO(
                    conflict_type="SECTION_OVERFLOW",
                    severity="HARD",
                    entity_description=f"Section {sec.section_code}",
                    affected_students=", ".join(m.roll_number or str(m.student_id) for m in members),
                    affected_courses=c.code if c else sec.section_code,
                    explanation=(
                        f"Section {sec.section_code} has {len(members)} assigned students, "
                        f"exceeding section capacity of {sec.max_capacity}."
                    ),
                    status="DETECTED",
                )
            )

    # Expand allocations across occupied slots
    fac_slot_map: Dict[Tuple[int, int], List[AllocationDTO]] = defaultdict(list)
    room_slot_map: Dict[Tuple[int, int], List[AllocationDTO]] = defaultdict(list)
    sec_slot_map: Dict[Tuple[int, int], List[AllocationDTO]] = defaultdict(list)
    sec_hours_map: Dict[int, int] = defaultdict(int)

    for alloc in allocations:
        sec_hours_map[alloc.section_id] += max(1, alloc.duration_slots)
        covered = _covered_slot_ids(alloc, slots, day_idx_to_id)
        enrolled_count = len(enrolled_by_section.get(alloc.section_id, []))
        room = rooms.get(alloc.classroom_id)

        if room and enrolled_count > room.capacity:
            conflicts.append(
                ConflictReportDTO(
                    conflict_type="CAPACITY_EXCEEDED",
                    severity="HARD",
                    entity_description=f"{alloc.section_code} in {room.room_code}",
                    affected_courses=alloc.course_code,
                    affected_classroom=room.room_code,
                    time_slot_label=alloc.slot_label,
                    explanation=(
                        f"Section {alloc.section_code} has {enrolled_count} students assigned, "
                        f"which exceeds classroom {room.room_code} capacity ({room.capacity})."
                    ),
                    status="DETECTED",
                )
            )

        for sid in covered:
            fac_slot_map[(alloc.faculty_id, sid)].append(alloc)
            room_slot_map[(alloc.classroom_id, sid)].append(alloc)
            sec_slot_map[(alloc.section_id, sid)].append(alloc)
            if (alloc.faculty_id, sid) in unavail_set:
                ts = slots.get(sid)
                f = faculty.get(alloc.faculty_id)
                conflicts.append(
                    ConflictReportDTO(
                        conflict_type="FACULTY_UNAVAILABLE",
                        severity="HARD",
                        entity_description=f"{f.name if f else alloc.faculty_id} @ {ts.label if ts else sid}",
                        affected_faculty=f.name if f else alloc.faculty_name,
                        affected_courses=alloc.course_code,
                        affected_classroom=alloc.room_code,
                        time_slot_label=ts.label if ts else alloc.slot_label,
                        explanation=(
                            f"{f.name if f else 'Faculty'} is marked UNAVAILABLE on "
                            f"{ts.label if ts else alloc.slot_label} for {alloc.section_code}."
                        ),
                        status="DETECTED",
                    )
                )

    # 3. Faculty clashes
    for (fac_id, sid), items in fac_slot_map.items():
        if len(items) > 1:
            ts = slots.get(sid)
            f = faculty.get(fac_id)
            desc = " & ".join(f"{x.section_code} ({x.room_code})" for x in items)
            conflicts.append(
                ConflictReportDTO(
                    conflict_type="FACULTY_CLASH",
                    severity="HARD",
                    entity_description=f"{f.name if f else fac_id} double-booked",
                    affected_faculty=f.name if f else "",
                    affected_courses=", ".join(sorted({x.course_code for x in items})),
                    time_slot_label=ts.label if ts else "",
                    explanation=(
                        f"{f.name if f else 'Faculty'} is assigned to teach {desc} "
                        f"simultaneously at {ts.label if ts else sid}."
                    ),
                    status="DETECTED",
                )
            )

    # 4. Classroom clashes
    for (room_id, sid), items in room_slot_map.items():
        if len(items) > 1:
            ts = slots.get(sid)
            r = rooms.get(room_id)
            desc = " & ".join(x.section_code for x in items)
            conflicts.append(
                ConflictReportDTO(
                    conflict_type="ROOM_CLASH",
                    severity="HARD",
                    entity_description=f"Room {r.room_code if r else room_id} double-booked",
                    affected_courses=", ".join(sorted({x.course_code for x in items})),
                    affected_classroom=r.room_code if r else "",
                    time_slot_label=ts.label if ts else "",
                    explanation=(
                        f"Classroom {r.room_code if r else room_id} is booked for both {desc} "
                        f"at {ts.label if ts else sid}."
                    ),
                    status="DETECTED",
                )
            )

    # 5. Student clashes
    stu_sections_by_stu: Dict[int, List[StudentSectionDTO]] = defaultdict(list)
    for sa in section_assignments:
        stu_sections_by_stu[sa.student_id].append(sa)

    for stu_id, stu_secs in stu_sections_by_stu.items():
        st = students.get(stu_id)
        slot_courses: Dict[int, List[AllocationDTO]] = defaultdict(list)
        for sa in stu_secs:
            for alloc in allocations:
                if alloc.section_id == sa.section_id:
                    for sid in _covered_slot_ids(alloc, slots, day_idx_to_id):
                        slot_courses[sid].append(alloc)
        for sid, items in slot_courses.items():
            if len(items) > 1:
                ts = slots.get(sid)
                course_names = " and ".join(f"{x.course_code} ({x.section_code})" for x in items)
                conflicts.append(
                    ConflictReportDTO(
                        conflict_type="STUDENT_CLASH",
                        severity="HARD",
                        entity_description=f"{st.name if st else stu_id} ({st.roll_number if st else ''})",
                        affected_students=f"{st.name} ({st.roll_number})" if st else str(stu_id),
                        affected_courses=", ".join(sorted({x.course_code for x in items})),
                        time_slot_label=ts.label if ts else "",
                        explanation=(
                            f"Student {st.name if st else stu_id} has overlapping classes "
                            f"{course_names} at {ts.label if ts else sid}."
                        ),
                        status="DETECTED",
                    )
                )

    # 6. Missing weekly hours
    for sec in req.sections:
        c = courses.get(sec.course_id)
        if not c:
            continue
        scheduled = sec_hours_map.get(sec.id, 0)
        if scheduled < c.weekly_hours:
            conflicts.append(
                ConflictReportDTO(
                    conflict_type="MISSING_HOURS",
                    severity="HARD",
                    entity_description=f"Section {sec.section_code} missing hours",
                    affected_courses=c.code,
                    explanation=(
                        f"Section {sec.section_code} ({c.name}) has only {scheduled} scheduled hours "
                        f"out of {c.weekly_hours} required weekly hours."
                    ),
                    status="DETECTED",
                )
            )

    return conflicts


def build_repair_explanations(
    req: OptimizationRequest,
    before_allocs: List[AllocationDTO],
    before_secs: List[StudentSectionDTO],
    after_allocs: List[AllocationDTO],
    after_secs: List[StudentSectionDTO],
    detected_before: List[ConflictReportDTO],
) -> Tuple[List[AllocationDTO], List[ConflictReportDTO], List[RepairHistoryDTO]]:
    """
    Compares before vs after timetables to mark repaired allocations and generate
    transparent, human-readable XAI repair narratives.
    """
    before_by_sec: Dict[int, List[AllocationDTO]] = defaultdict(list)
    after_by_sec: Dict[int, List[AllocationDTO]] = defaultdict(list)
    for a in before_allocs:
        before_by_sec[a.section_id].append(a)
    for a in after_allocs:
        after_by_sec[a.section_id].append(a)

    before_stu_sec = {(s.student_id, s.course_id): s for s in before_secs}
    after_stu_sec = {(s.student_id, s.course_id): s for s in after_secs}

    # Determine which sections changed slot/room
    changed_sections = set()
    section_diff_summary: Dict[int, Tuple[str, str]] = {}
    for sec_id, after_list in after_by_sec.items():
        b_list = before_by_sec.get(sec_id, [])
        b_sig = sorted((x.time_slot_id, x.classroom_id) for x in b_list)
        a_sig = sorted((x.time_slot_id, x.classroom_id) for x in after_list)
        if b_sig != a_sig:
            changed_sections.add(sec_id)
            b_txt = "; ".join(f"{x.slot_label} @ {x.room_code}" for x in b_list) or "Unscheduled"
            a_txt = "; ".join(f"{x.slot_label} @ {x.room_code}" for x in after_list)
            section_diff_summary[sec_id] = (b_txt, a_txt)

    marked_after: List[AllocationDTO] = []
    for a in after_allocs:
        was_repaired = a.section_id in changed_sections
        marked_after.append(
            a.model_copy(
                update={
                    "is_repaired": was_repaired,
                    "notes": "AI-Repaired (Moved to clash-free slot/room)" if was_repaired else "Optimal placement",
                }
            )
        )

    # Mark conflicts as REPAIRED when they don't appear in after conflicts
    after_conflicts = detect_conflicts(req, marked_after, after_secs)
    after_keys = {(c.conflict_type, c.entity_description, c.time_slot_label) for c in after_conflicts}

    updated_reports: List[ConflictReportDTO] = []
    repairs: List[RepairHistoryDTO] = []
    seen_repair_signatures = set()

    courses_by_code = {c.code: c for c in req.courses}
    sections_by_course: Dict[int, List[int]] = defaultdict(list)
    for sec in req.sections:
        sections_by_course[sec.course_id].append(sec.id)

    for conf in detected_before:
        key = (conf.conflict_type, conf.entity_description, conf.time_slot_label)
        if key in after_keys:
            updated_reports.append(conf.model_copy(update={"status": "UNRESOLVED"}))
            continue

        updated_reports.append(conf.model_copy(update={"status": "REPAIRED"}))

        # Construct targeted explanation for this resolved conflict
        affected_codes = [c.strip() for c in conf.affected_courses.split(",") if c.strip()]
        moved_msgs: List[str] = []
        orig_parts: List[str] = []
        new_parts: List[str] = []

        for code in affected_codes:
            c_obj = courses_by_code.get(code)
            if not c_obj:
                continue
            for sec_id in sections_by_course.get(c_obj.id, []):
                if sec_id in section_diff_summary:
                    b_txt, a_txt = section_diff_summary[sec_id]
                    sec_name = next((s.section_code for s in req.sections if s.id == sec_id), f"Sec-{sec_id}")
                    orig_parts.append(f"{sec_name}: [{b_txt}]")
                    new_parts.append(f"{sec_name}: [{a_txt}]")
                    moved_msgs.append(f"reallocated {sec_name} from ({b_txt}) to ({a_txt})")

        # Also check student re-sectioning
        resection_msgs: List[str] = []
        for (stu_id, course_id), after_s in after_stu_sec.items():
            before_s = before_stu_sec.get((stu_id, course_id))
            if before_s and before_s.section_id != after_s.section_id:
                if after_s.course_code in affected_codes:
                    resection_msgs.append(
                        f"reassigned {after_s.student_name} from {before_s.section_code} to {after_s.section_code}"
                    )

        action_name = f"AI_REPAIR_{conf.conflict_type}"
        orig_summary = " | ".join(orig_parts) if orig_parts else conf.entity_description
        repaired_summary = " | ".join(new_parts) if new_parts else "Re-sectioned & balanced"
        if resection_msgs and not orig_parts:
            orig_summary = f"{conf.entity_description} @ {conf.time_slot_label}"
            repaired_summary = "; ".join(resection_msgs[:3])

        details = "; ".join((moved_msgs + resection_msgs)[:3])
        if not details:
            details = "optimized slot, classroom, and student section allocation via CP-SAT"

        sig = (action_name, orig_summary, repaired_summary)
        if sig in seen_repair_signatures:
            continue
        seen_repair_signatures.add(sig)

        repairs.append(
            RepairHistoryDTO(
                repair_action=action_name,
                original_allocation_summary=orig_summary,
                repaired_allocation_summary=repaired_summary,
                explanation=f"{conf.explanation} AI Repair: The system {details} after checking faculty availability, classroom capacity, and student clash constraints. Result: Conflict successfully resolved.",
                reason=f"Resolved {conf.conflict_type} ({conf.affected_courses}) at {conf.time_slot_label or 'schedule horizon'}.",
                delta_cost=0,
                applied_automatically=True,
            )
        )

    return marked_after, updated_reports, repairs
