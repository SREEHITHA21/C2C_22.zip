from typing import List
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from .explainer import detect_conflicts
from .models import (
    AllocationDTO,
    ConflictReportDTO,
    OptimizationRequest,
    OptimizationResponse,
    RepairRequest,
    StudentSectionDTO,
)
from .solver import optimize_timetable, repair_broken_timetable

app = FastAPI(
    title="Joint Course Timetabling & Student Sectioning AI Engine",
    description="Google OR-Tools CP-SAT optimization and Explainable Conflict Repair service",
    version="1.0.0",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.get("/health")
def health():
    return {"status": "UP", "engine": "OR-Tools CP-SAT", "version": "1.0.0"}


@app.post("/optimize", response_model=OptimizationResponse)
def optimize(request: OptimizationRequest):
    return optimize_timetable(request)


@app.post("/repair", response_model=OptimizationResponse)
def repair(request: RepairRequest):
    return repair_broken_timetable(
        request.problem,
        request.broken_allocations,
        request.broken_section_assignments,
    )


class DetectRequest(OptimizationRequest):
    allocations: List[AllocationDTO]
    student_section_assignments: List[StudentSectionDTO] = []


@app.post("/detect-conflicts", response_model=List[ConflictReportDTO])
def detect(request: DetectRequest):
    return detect_conflicts(request, request.allocations, request.student_section_assignments)
