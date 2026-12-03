import math
import time
from collections import defaultdict
from typing import Dict, List, Optional, Tuple

from ortools.sat.python import cp_model

from .explainer import (
    build_naive_baseline,
    build_repair_explanations,
    detect_conflicts,
    enrich_allocations,
    enrich_student_sections,
)
from .models import (
    AllocationDTO,
    ConflictReportDTO,
    OptimizationMetrics,
    OptimizationRequest,
    OptimizationResponse,
    RepairHistoryDTO,
    StudentSectionDTO,
)


def _solve_cp_sat(
    req: OptimizationRequest,
    pinned_allocations: Optional[List[AllocationDTO]] = None,
) -> Tuple[str, List[AllocationDTO], List[StudentSectionDTO], List[ConflictReportDTO], int, int]:
    """
    Jointly solves Course Timetabling and Student Sectioning using Google OR-Tools CP-SAT.
    Returns: (status_str, allocations, student_sections, pre_filter_conflicts, soft_penalty, solve_ms)
    """
    t0 = time.perf_counter()
    model = cp_model.CpModel()

    courses = {c.id: c for c in req.courses}
    faculty = {f.id: f for f in req.faculty}
    students = {st.id: st for st in req.students}
    rooms = [r for r in req.classrooms if r.is_available]
    room_by_id = {r.id: r for r in rooms}
    active_slots = sorted(
        [ts for ts in req.time_slots if not ts.is_break],
        key=lambda ts: (ts.day_of_week, ts.slot_index),
    )
    slot_by_id = {ts.id: ts for ts in active_slots}
    day_idx_to_slot = {(ts.day_of_week, ts.slot_index): ts for ts in active_slots}
    days = sorted({ts.day_of_week for ts in active_slots})

    avail_status: Dict[Tuple[int, int], str] = {
        (fa.faculty_id, fa.time_slot_id): fa.status for fa in req.faculty_availability
    }

    # 1. Prerequisite validation for registrations
    prereq_conflicts: List[ConflictReportDTO] = []
    eligible_regs = []
    for reg in req.registrations:
        st = students.get(reg.student_id)
        c = courses.get(reg.course_id)
        if not st or not c:
            continue
        prereq_code = c.prerequisite_course_code
        if not prereq_code and c.prerequisite_course_id and c.prerequisite_course_id in courses:
            prereq_code = courses[c.prerequisite_course_id].code
        if prereq_code and prereq_code not in st.completed_course_codes:
            prereq_conflicts.append(
                ConflictReportDTO(
                    conflict_type="PREREQUISITE_VIOLATION",
                    severity="HARD",
                    entity_description=f"{st.name} ({st.roll_number}) blocked from {c.code}",
                    affected_students=f"{st.name} ({st.roll_number})",
                    affected_courses=f"{c.code} (requires {prereq_code})",
                    explanation=(
                        f"Registration blocked by prerequisite rule: {st.name} ({st.roll_number}) "
                        f"has not completed {prereq_code}, which is mandatory for {c.code}."
                    ),
                    status="UNRESOLVED",
                )
            )
        else:
            eligible_regs.append(reg)

    sections_by_course: Dict[int, List[object]] = defaultdict(list)
    for sec in req.sections:
        sections_by_course[sec.course_id].append(sec)

    # Pre-check structural feasibility (missing sections / global capacity overflow)
    structural_conflicts: List[ConflictReportDTO] = list(prereq_conflicts)
    regs_by_course: Dict[int, List[int]] = defaultdict(list)
    for reg in eligible_regs:
        regs_by_course[reg.course_id].append(reg.student_id)

    for cid, stu_ids in regs_by_course.items():
        c = courses[cid]
        c_secs = sections_by_course.get(cid, [])
        total_cap = sum(s.max_capacity for s in c_secs)
        if not c_secs:
            structural_conflicts.append(
                ConflictReportDTO(
                    conflict_type="SECTION_OVERFLOW",
                    severity="HARD",
                    entity_description=f"No sections for {c.code}",
                    affected_courses=c.code,
                    explanation=f"Course {c.code} has {len(stu_ids)} registered students but 0 defined sections.",
                    status="UNRESOLVED",
                )
            )
        elif len(stu_ids) > total_cap:
            structural_conflicts.append(
                ConflictReportDTO(
                    conflict_type="SECTION_OVERFLOW",
                    severity="HARD",
                    entity_description=f"{c.code} capacity deficit",
                    affected_courses=c.code,
                    explanation=(
                        f"Course {c.code} has {len(stu_ids)} eligible students, exceeding combined "
                        f"section capacity of {total_cap}."
                    ),
                    status="UNRESOLVED",
                )
            )

    if any(c.conflict_type == "SECTION_OVERFLOW" for c in structural_conflicts):
        elapsed = int((time.perf_counter() - t0) * 1000)
        return "INFEASIBLE", [], [], structural_conflicts, 9999, elapsed

    # 2. Create Timetabling Variables x[sec_id, occ_idx, start_slot_id, room_id]
    lab_rooms = [r for r in rooms if r.room_type == "LAB"]
    non_lab_rooms = [r for r in rooms if r.room_type != "LAB"]
    x: Dict[Tuple[int, int, int, int], cp_model.IntVar] = {}
    sec_occ_vars: Dict[Tuple[int, int], List[Tuple[int, int, cp_model.IntVar]]] = defaultdict(list)
    sec_slot_occupants: Dict[Tuple[int, int], List[cp_model.IntVar]] = defaultdict(list)
    room_slot_occupants: Dict[Tuple[int, int], List[cp_model.IntVar]] = defaultdict(list)
    fac_slot_occupants: Dict[Tuple[int, int], List[cp_model.IntVar]] = defaultdict(list)
    sec_day_occupants: Dict[Tuple[int, str], List[cp_model.IntVar]] = defaultdict(list)
    sec_faculty: Dict[int, int] = {}

    for sec in req.sections:
        c = courses.get(sec.course_id)
        if not c or c.weekly_hours <= 0:
            continue
        fac_id = sec.faculty_id or c.assigned_faculty_id
        if fac_id is None:
            structural_conflicts.append(
                ConflictReportDTO(
                    conflict_type="FACULTY_UNAVAILABLE",
                    severity="HARD",
                    entity_description=f"No faculty for {sec.section_code}",
                    affected_courses=c.code,
                    explanation=f"Section {sec.section_code} has no assigned faculty member.",
                    status="UNRESOLVED",
                )
            )
            continue
        sec_faculty[sec.id] = fac_id

        dur = max(1, c.session_duration_slots)
        num_occ = max(1, c.weekly_hours // dur)
        if c.course_type == "LAB" and lab_rooms:
            valid_rooms = lab_rooms
        elif c.course_type != "LAB" and non_lab_rooms:
            valid_rooms = non_lab_rooms
        else:
            valid_rooms = rooms

        for occ in range(num_occ):
            for ts in active_slots:
                # Check consecutive slots for duration > 1
                covered_slots = []
                valid_start = True
                for off in range(dur):
                    nxt = day_idx_to_slot.get((ts.day_of_week, ts.slot_index + off))
                    if nxt is None or avail_status.get((fac_id, nxt.id), "AVAILABLE") == "UNAVAILABLE":
                        valid_start = False
                        break
                    covered_slots.append(nxt)
                if not valid_start:
                    continue

                for r in valid_rooms:
                    var = model.NewBoolVar(f"x_s{sec.id}_k{occ}_t{ts.id}_r{r.id}")
                    x[(sec.id, occ, ts.id, r.id)] = var
                    sec_occ_vars[(sec.id, occ)].append((ts.id, r.id, var))
                    sec_day_occupants[(sec.id, ts.day_of_week)].append(var)
                    for cov in covered_slots:
                        sec_slot_occupants[(sec.id, cov.id)].append(var)
                        room_slot_occupants[(r.id, cov.id)].append(var)
                        fac_slot_occupants[(fac_id, cov.id)].append(var)

            if not sec_occ_vars[(sec.id, occ)]:
                structural_conflicts.append(
                    ConflictReportDTO(
                        conflict_type="FACULTY_UNAVAILABLE",
                        severity="HARD",
                        entity_description=f"No valid slots for {sec.section_code}",
                        affected_faculty=faculty[fac_id].name if fac_id in faculty else str(fac_id),
                        affected_courses=c.code,
                        explanation=(
                            f"Section {sec.section_code} ({dur}-hour session) has zero feasible "
                            f"(time slot, room) pairs respecting faculty availability and room types."
                        ),
                        status="UNRESOLVED",
                    )
                )
            else:
                # Exactly one (slot, room) per occurrence
                model.AddExactlyOne([v for _, _, v in sec_occ_vars[(sec.id, occ)]])

    if any(c.status == "UNRESOLVED" and c.conflict_type != "PREREQUISITE_VIOLATION" for c in structural_conflicts):
        elapsed = int((time.perf_counter() - t0) * 1000)
        return "INFEASIBLE", [], [], structural_conflicts, 9999, elapsed

    # Boolean sec_at_slot[sec_id, slot_id]
    sec_at_slot: Dict[Tuple[int, int], cp_model.IntVar] = {}
    for (sec_id, slot_id), occ_vars in sec_slot_occupants.items():
        b = model.NewBoolVar(f"sec_at_s{sec_id}_t{slot_id}")
        model.Add(sum(occ_vars) == b)  # Also prevents same section's two occurrences overlapping!
        sec_at_slot[(sec_id, slot_id)] = b

    # Hard Constraint: Classroom cannot host multiple classes simultaneously
    for (room_id, slot_id), occ_vars in room_slot_occupants.items():
        if len(occ_vars) > 1:
            model.AddAtMostOne(occ_vars)

    # Hard Constraint: Faculty cannot teach two classes simultaneously
    for (fac_id, slot_id), occ_vars in fac_slot_occupants.items():
        if len(occ_vars) > 1:
            model.AddAtMostOne(occ_vars)

    # Hard Constraint: Faculty max weekly hours
    fac_total_hours: Dict[int, int] = defaultdict(int)
    for sec in req.sections:
        if sec.id in sec_faculty:
            c = courses[sec.course_id]
            fac_total_hours[sec_faculty[sec.id]] += c.weekly_hours
    for fac_id, total_h in fac_total_hours.items():
        fac = faculty.get(fac_id)
        if fac and total_h > fac.max_weekly_hours:
            structural_conflicts.append(
                ConflictReportDTO(
                    conflict_type="FACULTY_CLASH",
                    severity="HARD",
                    entity_description=f"{fac.name} weekly load exceeded",
                    affected_faculty=fac.name,
                    explanation=(
                        f"{fac.name} is assigned {total_h} weekly teaching hours, exceeding "
                        f"maximum allowed load of {fac.max_weekly_hours} hours."
                    ),
                    status="UNRESOLVED",
                )
            )
            elapsed = int((time.perf_counter() - t0) * 1000)
            return "INFEASIBLE", [], [], structural_conflicts, 9999, elapsed

    # 3. Student Sectioning Variables y[student_id, sec_id]
    y: Dict[Tuple[int, int], cp_model.IntVar] = {}
    stu_course_vars: Dict[Tuple[int, int], List[cp_model.IntVar]] = defaultdict(list)
    sec_enrolled_vars: Dict[int, List[cp_model.IntVar]] = defaultdict(list)
    stu_possible_secs: Dict[int, List[int]] = defaultdict(list)

    for reg in eligible_regs:
        c_secs = sections_by_course.get(reg.course_id, [])
        for sec in c_secs:
            yv = model.NewBoolVar(f"y_u{reg.student_id}_s{sec.id}")
            y[(reg.student_id, sec.id)] = yv
            stu_course_vars[(reg.student_id, reg.course_id)].append(yv)
            sec_enrolled_vars[sec.id].append(yv)
            stu_possible_secs[reg.student_id].append(sec.id)
        if stu_course_vars[(reg.student_id, reg.course_id)]:
            model.AddExactlyOne(stu_course_vars[(reg.student_id, reg.course_id)])

    # Hard Constraint: Section capacity & Room capacity coupling
    sec_enrolled_count: Dict[int, cp_model.IntVar] = {}
    for sec in req.sections:
        vars_in_sec = sec_enrolled_vars.get(sec.id, [])
        cnt = model.NewIntVar(0, sec.max_capacity, f"cnt_s{sec.id}")
        model.Add(cnt == sum(vars_in_sec))
        sec_enrolled_count[sec.id] = cnt

        c = courses.get(sec.course_id)
        if not c:
            continue
        dur = max(1, c.session_duration_slots)
        num_occ = max(1, c.weekly_hours // dur)
        for occ in range(num_occ):
            for ts_id, r_id, var in sec_occ_vars.get((sec.id, occ), []):
                r_cap = room_by_id[r_id].capacity
                # If var == 1 -> cnt <= r_cap
                model.Add(cnt <= r_cap).OnlyEnforceIf(var)

    # Hard Constraint: Student cannot attend two classes simultaneously
    stu_busy: Dict[Tuple[int, int], cp_model.IntVar] = {}
    for stu_id, sec_ids in stu_possible_secs.items():
        for ts in active_slots:
            z_list = []
            for sec_id in sec_ids:
                sat = sec_at_slot.get((sec_id, ts.id))
                yv = y.get((stu_id, sec_id))
                if sat is not None and yv is not None:
                    z = model.NewBoolVar(f"z_u{stu_id}_s{sec_id}_t{ts.id}")
                    model.AddMultiplicationEquality(z, [yv, sat])
                    z_list.append(z)
            if z_list:
                busy = model.NewBoolVar(f"busy_u{stu_id}_t{ts.id}")
                model.Add(sum(z_list) <= 1)
                model.Add(sum(z_list) == busy)
                stu_busy[(stu_id, ts.id)] = busy

    # 4. Soft Constraints Objective (Maximize utility = Rewards - Penalties)
    objective_terms = []

    # 4a. Faculty preferred slots (+30 per slot)
    for (sec_id, slot_id), sat in sec_at_slot.items():
        fac_id = sec_faculty.get(sec_id)
        if fac_id and avail_status.get((fac_id, slot_id)) == "PREFERRED":
            objective_terms.append(30 * sat)

    # 4b. Evenly distribute same section across days (-25 per extra session on same day)
    for (sec_id, day), d_vars in sec_day_occupants.items():
        if len(d_vars) > 1:
            excess = model.NewIntVar(0, len(d_vars), f"excess_s{sec_id}_{day}")
            model.Add(excess >= sum(d_vars) - 1)
            objective_terms.append(-25 * excess)

    # 4c. Minimize student idle gaps & 3+ consecutive classes on the same day
    slots_by_day: Dict[str, List[object]] = defaultdict(list)
    for ts in active_slots:
        slots_by_day[ts.day_of_week].append(ts)
    for d in slots_by_day:
        slots_by_day[d].sort(key=lambda ts: ts.slot_index)

    for stu_id in stu_possible_secs:
        for d, d_slots in slots_by_day.items():
            day_busies = [stu_busy.get((stu_id, ts.id)) for ts in d_slots]
            # Penalize 3 consecutive hours (-20)
            for i in range(len(day_busies) - 2):
                b0, b1, b2 = day_busies[i], day_busies[i + 1], day_busies[i + 2]
                if b0 is not None and b1 is not None and b2 is not None:
                    triple = model.NewBoolVar(f"triple_u{stu_id}_{d}_{i}")
                    model.Add(b0 + b1 + b2 <= 2 + triple)
                    objective_terms.append(-20 * triple)
            # Penalize idle gap: b_left == 1, b_mid == 0, b_right == 1 (-15)
            for i in range(1, len(day_busies) - 1):
                bm = day_busies[i]
                if bm is None:
                    continue
                left_vars = [b for b in day_busies[:i] if b is not None]
                right_vars = [b for b in day_busies[i + 1 :] if b is not None]
                if left_vars and right_vars:
                    has_before = model.NewBoolVar(f"hb_u{stu_id}_{d}_{i}")
                    has_after = model.NewBoolVar(f"ha_u{stu_id}_{d}_{i}")
                    model.AddMaxEquality(has_before, left_vars)
                    model.AddMaxEquality(has_after, right_vars)
                    gap = model.NewBoolVar(f"gap_u{stu_id}_{d}_{i}")
                    # gap == 1 if has_before and has_after and not bm
                    model.Add(has_before + has_after + (1 - bm) <= 2 + gap)
                    model.Add(gap <= has_before)
                    model.Add(gap <= has_after)
                    model.Add(gap <= 1 - bm)
                    objective_terms.append(-15 * gap)

    # 4d. Balance faculty daily hours (penalize > 3 slots on a single day)
    for fac_id in faculty:
        for d, d_slots in slots_by_day.items():
            f_day_vars = []
            for ts in d_slots:
                f_day_vars.extend(fac_slot_occupants.get((fac_id, ts.id), []))
            if len(f_day_vars) > 3:
                over = model.NewIntVar(0, len(f_day_vars), f"fover_{fac_id}_{d}")
                model.Add(over >= sum(f_day_vars) - 3)
                objective_terms.append(-12 * over)

    # 4e. Room fit penalty (-1 per unused max seat)
    for (sec_id, occ, ts_id, r_id), var in x.items():
        sec_obj = next((s for s in req.sections if s.id == sec_id), None)
        if sec_obj:
            waste = max(0, room_by_id[r_id].capacity - sec_obj.max_capacity)
            if waste > 0:
                objective_terms.append(-waste * var)

    # 4f. Avoid unnecessary changes from existing/pinned allocations
    ref_allocs = pinned_allocations if pinned_allocations is not None else req.existing_allocations
    if req.minimize_changes and ref_allocs:
        ref_pairs = {(a.section_id, a.time_slot_id, a.classroom_id) for a in ref_allocs}
        for (sec_id, occ, ts_id, r_id), var in x.items():
            if (sec_id, ts_id, r_id) in ref_pairs:
                objective_terms.append(22 * var)

    if req.minimize_changes and req.existing_section_assignments:
        ref_sec_pairs = {(s.student_id, s.section_id) for s in req.existing_section_assignments}
        for (stu_id, sec_id), yv in y.items():
            if (stu_id, sec_id) in ref_sec_pairs:
                objective_terms.append(12 * yv)

    if objective_terms:
        model.Maximize(sum(objective_terms))

    solver = cp_model.CpSolver()
    solver.parameters.max_time_in_seconds = float(max(2, req.time_limit_seconds))
    solver.parameters.num_search_workers = 4
    status = solver.Solve(model)
    elapsed_ms = int((time.perf_counter() - t0) * 1000)

    if status not in (cp_model.OPTIMAL, cp_model.FEASIBLE):
        # Provide diagnostic explanation of why no feasible solution exists
        if not structural_conflicts:
            structural_conflicts.append(
                ConflictReportDTO(
                    conflict_type="ROOM_CLASH",
                    severity="HARD",
                    entity_description="Global resource bottleneck",
                    explanation=(
                        "CP-SAT solver proved no clash-free assignment exists under current hard "
                        "constraints. Likely causes: insufficient classrooms/time slots for concurrent "
                        "sections, tight faculty unavailability windows, or classroom capacities smaller "
                        "than minimum required section enrollments."
                    ),
                    status="UNRESOLVED",
                )
            )
        return "INFEASIBLE", [], [], structural_conflicts, 9999, elapsed_ms

    # Extract allocations & student sections
    out_allocs: List[AllocationDTO] = []
    for (sec_id, occ, ts_id, r_id), var in x.items():
        if solver.Value(var) == 1:
            sec_obj = next(s for s in req.sections if s.id == sec_id)
            c_obj = courses[sec_obj.course_id]
            out_allocs.append(
                AllocationDTO(
                    course_id=c_obj.id,
                    section_id=sec_id,
                    faculty_id=sec_faculty[sec_id],
                    classroom_id=r_id,
                    time_slot_id=ts_id,
                    duration_slots=max(1, c_obj.session_duration_slots),
                    is_repaired=False,
                    color_hex=c_obj.color_hex,
                )
            )

    out_secs: List[StudentSectionDTO] = []
    for (stu_id, sec_id), yv in y.items():
        if solver.Value(yv) == 1:
            sec_obj = next(s for s in req.sections if s.id == sec_id)
            out_secs.append(
                StudentSectionDTO(
                    student_id=stu_id,
                    course_id=sec_obj.course_id,
                    section_id=sec_id,
                )
            )

    status_str = "OPTIMAL" if status == cp_model.OPTIMAL else "FEASIBLE"
    soft_penalty = max(0, int(-solver.ObjectiveValue())) if objective_terms else 0
    return (
        status_str,
        enrich_allocations(req, out_allocs),
        enrich_student_sections(req, out_secs),
        structural_conflicts,
        soft_penalty,
        elapsed_ms,
    )


def _compute_metrics(
    req: OptimizationRequest,
    allocations: List[AllocationDTO],
    student_sections: List[StudentSectionDTO],
    before_allocs: List[AllocationDTO],
    hard_violations: int,
    soft_penalty: int,
    solve_ms: int,
) -> OptimizationMetrics:
    slot_by_id = {ts.id: ts for ts in req.time_slots if not ts.is_break}
    day_idx_to_id = {(ts.day_of_week, ts.slot_index): ts.id for ts in slot_by_id.values()}
    avail = {(fa.faculty_id, fa.time_slot_id): fa.status for fa in req.faculty_availability}

    preferred_total = sum(1 for fa in req.faculty_availability if fa.status == "PREFERRED")
    preferred_matched = 0
    occupied_room_slots = 0
    fac_hours: Dict[int, int] = defaultdict(int)
    stu_day_slots: Dict[Tuple[int, str], List[int]] = defaultdict(list)

    sec_to_allocs: Dict[int, List[AllocationDTO]] = defaultdict(list)
    for a in allocations:
        sec_to_allocs[a.section_id].append(a)
        fac_hours[a.faculty_id] += max(1, a.duration_slots)
        occupied_room_slots += max(1, a.duration_slots)
        ts = slot_by_id.get(a.time_slot_id)
        if ts:
            for off in range(max(1, a.duration_slots)):
                sid = day_idx_to_id.get((ts.day_of_week, ts.slot_index + off))
                if sid and avail.get((a.faculty_id, sid)) == "PREFERRED":
                    preferred_matched += 1

    for sa in student_sections:
        for a in sec_to_allocs.get(sa.section_id, []):
            ts = slot_by_id.get(a.time_slot_id)
            if ts:
                for off in range(max(1, a.duration_slots)):
                    stu_day_slots[(sa.student_id, ts.day_of_week)].append(ts.slot_index + off)

    idle_gaps = 0
    for _, indices in stu_day_slots.items():
        if len(indices) > 1:
            uniq = sorted(set(indices))
            span = uniq[-1] - uniq[0] + 1
            idle_gaps += max(0, span - len(uniq))

    loads = [fac_hours.get(f.id, 0) for f in req.faculty]
    if loads:
        mean = sum(loads) / len(loads)
        fac_std = round(math.sqrt(sum((x - mean) ** 2 for x in loads) / len(loads)), 2)
    else:
        fac_std = 0.0

    total_room_slots = max(1, len([r for r in req.classrooms if r.is_available]) * len(slot_by_id))
    room_util = round((occupied_room_slots / total_room_slots) * 100.0, 2)

    unchanged_pct = 100.0
    if before_allocs:
        b_set = {(a.section_id, a.time_slot_id, a.classroom_id) for a in before_allocs}
        a_set = {(a.section_id, a.time_slot_id, a.classroom_id) for a in allocations}
        unchanged_pct = round((len(b_set & a_set) / max(1, len(b_set))) * 100.0, 2)

    fitness = max(
        0.0,
        round(
            100.0
            - hard_violations * 25.0
            - idle_gaps * 0.8
            - fac_std * 1.5
            + (preferred_matched * 1.2 if preferred_total else 0.0),
            2,
        ),
    )
    fitness = min(100.0, fitness)

    return OptimizationMetrics(
        fitness_score=fitness,
        hard_violations=hard_violations,
        soft_penalty=soft_penalty,
        preferred_slots_matched=preferred_matched,
        preferred_slots_total=preferred_total,
        student_idle_gaps=idle_gaps,
        faculty_workload_std=fac_std,
        room_utilization_pct=room_util,
        unchanged_allocations_pct=unchanged_pct,
        solve_time_ms=solve_ms,
    )


def optimize_timetable(req: OptimizationRequest) -> OptimizationResponse:
    # Build "before" baseline (either existing timetable or a naive draft showing clashes)
    if req.existing_allocations:
        before_allocs = enrich_allocations(req, req.existing_allocations)
        before_secs = enrich_student_sections(req, req.existing_section_assignments)
    else:
        before_allocs, before_secs = build_naive_baseline(req)

    detected_before = detect_conflicts(req, before_allocs, before_secs)

    status_str, after_allocs, after_secs, structural_issues, soft_penalty, solve_ms = _solve_cp_sat(req)

    if status_str == "INFEASIBLE":
        metrics = _compute_metrics(
            req,
            before_allocs,
            before_secs,
            before_allocs,
            hard_violations=len(structural_issues),
            soft_penalty=soft_penalty,
            solve_ms=solve_ms,
        )
        return OptimizationResponse(
            status="INFEASIBLE",
            message=(
                "No completely clash-free timetable exists under current hard constraints. "
                "See unresolved_conflicts for exact causes."
            ),
            allocations=[],
            student_section_assignments=[],
            before_allocations=before_allocs,
            after_allocations=[],
            detected_conflicts=detected_before,
            repair_history=[],
            unresolved_conflicts=structural_issues,
            metrics=metrics,
            section_enrollment_counts={},
        )

    marked_after, updated_reports, repairs = build_repair_explanations(
        req, before_allocs, before_secs, after_allocs, after_secs, detected_before
    )

    after_all_conflicts = detect_conflicts(req, marked_after, after_secs)
    # Blocked prerequisite registrations are already excluded from sectioning; don't count them as schedule clashes
    after_schedule_conflicts = [c for c in after_all_conflicts if c.conflict_type != "PREREQUISITE_VIOLATION"]
    unresolved = [c for c in structural_issues if c.conflict_type == "PREREQUISITE_VIOLATION"] + after_schedule_conflicts

    sec_counts: Dict[int, int] = defaultdict(int)
    for sa in after_secs:
        sec_counts[sa.section_id] += 1

    metrics = _compute_metrics(
        req,
        marked_after,
        after_secs,
        before_allocs,
        hard_violations=len(after_schedule_conflicts),
        soft_penalty=soft_penalty,
        solve_ms=solve_ms,
    )

    msg = (
        f"CP-SAT achieved {status_str} clash-free timetable in {solve_ms} ms. "
        f"Detected and explained {len(repairs)} conflict repairs across {len(marked_after)} scheduled sessions."
    )

    return OptimizationResponse(
        status=status_str,
        message=msg,
        allocations=marked_after,
        student_section_assignments=after_secs,
        before_allocations=before_allocs,
        after_allocations=marked_after,
        detected_conflicts=updated_reports,
        repair_history=repairs,
        unresolved_conflicts=unresolved,
        metrics=metrics,
        section_enrollment_counts=dict(sec_counts),
    )


def repair_broken_timetable(
    req: OptimizationRequest,
    broken_allocations: List[AllocationDTO],
    broken_section_assignments: List[StudentSectionDTO],
) -> OptimizationResponse:
    before_allocs = enrich_allocations(req, broken_allocations)
    before_secs = enrich_student_sections(req, broken_section_assignments)
    detected_before = detect_conflicts(req, before_allocs, before_secs)

    # Encourage CP-SAT to preserve non-conflicting slots/sections while repairing broken ones
    req_with_min = req.model_copy(
        update={
            "minimize_changes": True,
            "existing_allocations": before_allocs,
            "existing_section_assignments": before_secs,
        }
    )
    status_str, after_allocs, after_secs, structural_issues, soft_penalty, solve_ms = _solve_cp_sat(
        req_with_min, pinned_allocations=before_allocs
    )

    if status_str == "INFEASIBLE":
        metrics = _compute_metrics(
            req,
            before_allocs,
            before_secs,
            before_allocs,
            hard_violations=len(detected_before),
            soft_penalty=soft_penalty,
            solve_ms=solve_ms,
        )
        return OptimizationResponse(
            status="INFEASIBLE",
            message="Could not find a clash-free repair under current hard constraints.",
            allocations=before_allocs,
            student_section_assignments=before_secs,
            before_allocations=before_allocs,
            after_allocations=[],
            detected_conflicts=detected_before,
            repair_history=[],
            unresolved_conflicts=structural_issues or detected_before,
            metrics=metrics,
            section_enrollment_counts={},
        )

    marked_after, updated_reports, repairs = build_repair_explanations(
        req, before_allocs, before_secs, after_allocs, after_secs, detected_before
    )
    after_all = detect_conflicts(req, marked_after, after_secs)
    after_hard = [c for c in after_all if c.conflict_type != "PREREQUISITE_VIOLATION"]
    unresolved = [c for c in structural_issues if c.conflict_type == "PREREQUISITE_VIOLATION"] + after_hard

    sec_counts: Dict[int, int] = defaultdict(int)
    for sa in after_secs:
        sec_counts[sa.section_id] += 1

    metrics = _compute_metrics(
        req,
        marked_after,
        after_secs,
        before_allocs,
        hard_violations=len(after_hard),
        soft_penalty=soft_penalty,
        solve_ms=solve_ms,
    )

    return OptimizationResponse(
        status=status_str,
        message=f"Repaired {len(repairs)} conflicts with minimal disruption ({metrics.unchanged_allocations_pct}% preserved).",
        allocations=marked_after,
        student_section_assignments=after_secs,
        before_allocations=before_allocs,
        after_allocations=marked_after,
        detected_conflicts=updated_reports,
        repair_history=repairs,
        unresolved_conflicts=unresolved,
        metrics=metrics,
        section_enrollment_counts=dict(sec_counts),
    )
