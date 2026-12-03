import React, { useEffect, useState } from 'react';
import {
  BarChart3,
  BrainCircuit,
  CalendarDays,
  CheckCircle2,
  Database,
  Download,
  FileSpreadsheet,
  GitCompare,
  History,
  LogOut,
  Plus,
  RefreshCw,
  Send,
  ShieldAlert,
  Sparkles,
  Trash2,
  Users,
  BookOpen,
  Building2,
  GraduationCap,
} from 'lucide-react';
import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  BarElement,
  Title,
  Tooltip,
  Legend,
} from 'chart.js';
import { Bar } from 'react-chartjs-2';
import api from '../api';
import TimetableGrid from './TimetableGrid';
import { exportTimetableExcel, exportTimetablePDF } from '../utils/exportTimetable';

ChartJS.register(CategoryScale, LinearScale, BarElement, Title, Tooltip, Legend);

export default function AdminDashboard({ user, onLogout }) {
  const [tab, setTab] = useState('ai'); // 'overview' | 'ai' | 'academics' | 'history'
  const [acadSubTab, setAcadSubTab] = useState('courses');
  const [overview, setOverview] = useState(null);
  const [versions, setVersions] = useState([]);
  const [selectedVersionId, setSelectedVersionId] = useState(null);
  const [ttDetail, setTtDetail] = useState(null);
  const [aiResult, setAiResult] = useState(null); // holds before_allocations + after_allocations + metrics
  const [compareMode, setCompareMode] = useState('after'); // 'after' | 'before' | 'split'

  const [departments, setDepartments] = useState([]);
  const [faculty, setFaculty] = useState([]);
  const [students, setStudents] = useState([]);
  const [courses, setCourses] = useState([]);
  const [sections, setSections] = useState([]);
  const [classrooms, setClassrooms] = useState([]);
  const [timeSlots, setTimeSlots] = useState([]);
  const [registrations, setRegistrations] = useState([]);
  const [allRepairs, setAllRepairs] = useState([]);

  const [filterCourse, setFilterCourse] = useState('');
  const [filterFaculty, setFilterFaculty] = useState('');
  const [busy, setBusy] = useState(false);
  const [banner, setBanner] = useState(null);

  // Quick creation forms
  const [courseForm, setCourseForm] = useState({ departmentId: '', code: '', name: '', credits: 3, weeklyHours: 3, sessionDurationSlots: 1, maxSectionCapacity: 10, courseType: 'LECTURE', assignedFacultyId: '', colorHex: '#2563EB' });
  const [facultyForm, setFacultyForm] = useState({ username: '', email: '', fullName: '', departmentId: '', employeeCode: '', designation: 'Assistant Professor', maxWeeklyHours: 14, specialization: '' });
  const [studentForm, setStudentForm] = useState({ username: '', email: '', fullName: '', departmentId: '', rollNumber: '', semester: 5, completedCourseCodes: 'CS101,MA101' });
  const [roomForm, setRoomForm] = useState({ roomCode: '', building: 'Turing Block', capacity: 30, roomType: 'LECTURE_HALL', equipment: 'Projector' });
  const [sectionForm, setSectionForm] = useState({ courseId: '', sectionCode: '', facultyId: '', maxCapacity: 10 });
  const [regForm, setRegForm] = useState({ studentId: '', courseId: '', semester: 'Fall-2026' });

  const loadAll = async () => {
    try {
      const [ov, vers, deps, fac, stu, crs, sec, rms, tss, regs, reps] = await Promise.all([
        api.get('/admin/overview'),
        api.get('/timetables'),
        api.get('/admin/departments'),
        api.get('/admin/faculty'),
        api.get('/admin/students'),
        api.get('/admin/courses'),
        api.get('/admin/sections'),
        api.get('/admin/classrooms'),
        api.get('/admin/time-slots'),
        api.get('/admin/registrations'),
        api.get('/timetables/repair-history'),
      ]);
      setOverview(ov.data);
      setVersions(vers.data);
      setDepartments(deps.data);
      setFaculty(fac.data);
      setStudents(stu.data);
      setCourses(crs.data);
      setSections(sec.data);
      setClassrooms(rms.data);
      setTimeSlots(tss.data);
      setRegistrations(regs.data);
      setAllRepairs(reps.data);

      if (deps.data.length && !courseForm.departmentId) {
        setCourseForm((p) => ({ ...p, departmentId: deps.data[0].id, assignedFacultyId: fac.data[0]?.id || '' }));
        setFacultyForm((p) => ({ ...p, departmentId: deps.data[0].id }));
        setStudentForm((p) => ({ ...p, departmentId: deps.data[0].id }));
      }
      if (crs.data.length && !sectionForm.courseId) {
        setSectionForm((p) => ({ ...p, courseId: crs.data[0].id, facultyId: fac.data[0]?.id || '' }));
        setRegForm((p) => ({ ...p, courseId: crs.data[0].id, studentId: stu.data[0]?.id || '' }));
      }

      if (vers.data.length > 0) {
        const targetId = selectedVersionId || vers.data[0].id;
        setSelectedVersionId(targetId);
        const det = await api.get(`/timetables/${targetId}`);
        setTtDetail(det.data);
      }
    } catch (err) {
      setBanner({ type: 'error', text: err.response?.data?.error || 'Failed to load dashboard data' });
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const selectVersion = async (id) => {
    setSelectedVersionId(id);
    setAiResult(null);
    const { data } = await api.get(`/timetables/${id}`);
    setTtDetail(data);
  };

  const handleGenerateAI = async () => {
    setBusy(true);
    setBanner(null);
    try {
      const { data } = await api.post('/timetables/generate', {
        semester: 'Fall-2026',
        timeLimitSeconds: 15,
        minimizeChanges: true,
        baseTimetableId: selectedVersionId,
      });
      setAiResult(data.aiResponse);
      setSelectedVersionId(data.timetable.id);
      setBanner({
        type: data.aiResponse.status === 'INFEASIBLE' ? 'error' : 'success',
        text: data.aiResponse.message,
      });
      await loadAll();
      const det = await api.get(`/timetables/${data.timetable.id}`);
      setTtDetail(det.data);
    } catch (err) {
      setBanner({ type: 'error', text: err.response?.data?.error || 'AI Timetable Generation failed' });
    } finally {
      setBusy(false);
    }
  };

  const handleSimulateRepair = async () => {
    setBusy(true);
    setBanner(null);
    try {
      const { data } = await api.post('/timetables/simulate-conflict', {
        timetableId: selectedVersionId,
      });
      setAiResult(data.aiResponse);
      setCompareMode('split');
      setSelectedVersionId(data.timetable.id);
      setBanner({
        type: 'success',
        text: `Explainable Conflict Repair complete: ${data.aiResponse.repair_history?.length || 0} clashes detected & repaired transparently!`,
      });
      await loadAll();
      const det = await api.get(`/timetables/${data.timetable.id}`);
      setTtDetail(det.data);
    } catch (err) {
      setBanner({ type: 'error', text: err.response?.data?.error || 'Conflict simulation failed' });
    } finally {
      setBusy(false);
    }
  };

  const handlePublish = async () => {
    if (!selectedVersionId) return;
    setBusy(true);
    try {
      const { data } = await api.post(`/timetables/${selectedVersionId}/publish`);
      setBanner({ type: 'success', text: `Published "${data.name}"! Students and faculty have been notified.` });
      await loadAll();
      const det = await api.get(`/timetables/${selectedVersionId}`);
      setTtDetail(det.data);
    } catch (err) {
      setBanner({ type: 'error', text: err.response?.data?.error || 'Publish failed' });
    } finally {
      setBusy(false);
    }
  };

  const submitForm = async (url, payload, resetFn) => {
    setBusy(true);
    try {
      await api.post(url, payload);
      setBanner({ type: 'success', text: 'Record added successfully!' });
      if (resetFn) resetFn();
      await loadAll();
    } catch (err) {
      setBanner({ type: 'error', text: err.response?.data?.error || 'Operation failed' });
    } finally {
      setBusy(false);
    }
  };

  const deleteRecord = async (url) => {
    try {
      await api.delete(url);
      await loadAll();
    } catch (err) {
      setBanner({ type: 'error', text: err.response?.data?.error || 'Delete failed (record may be referenced)' });
    }
  };

  const activeAllocs = aiResult?.after_allocations || ttDetail?.allocations || [];
  const beforeAllocs = aiResult?.before_allocations || [];
  const activeConflicts = aiResult?.detected_conflicts || ttDetail?.conflictReports || [];
  const activeRepairs = aiResult?.repair_history || ttDetail?.repairHistory || [];
  const unresolvedList = aiResult?.unresolved_conflicts || (ttDetail?.conflictReports || []).filter((c) => c.status === 'UNRESOLVED');

  const workloadChartData = {
    labels: Object.keys(overview?.facultyWorkloadChart || {}),
    datasets: [
      {
        label: 'Assigned Teaching Hours / Week',
        data: Object.values(overview?.facultyWorkloadChart || {}),
        backgroundColor: 'rgba(37, 99, 235, 0.8)',
        borderRadius: 6,
      },
    ],
  };

  const roomChartData = {
    labels: Object.keys(overview?.roomUsageChart || {}),
    datasets: [
      {
        label: 'Scheduled Slots / Week',
        data: Object.values(overview?.roomUsageChart || {}),
        backgroundColor: 'rgba(16, 185, 129, 0.8)',
        borderRadius: 6,
      },
    ],
  };

  return (
    <div className="min-h-screen flex bg-slate-100">
      {/* Sidebar */}
      <aside className="w-64 bg-slate-950 text-slate-200 flex flex-col shrink-0">
        <div className="p-5 border-b border-slate-800">
          <div className="flex items-center gap-2 text-indigo-400 font-bold text-sm">
            <BrainCircuit className="w-5 h-5" /> UniTime AI
          </div>
          <div className="text-xs text-slate-400 mt-1">Admin Control Center</div>
        </div>
        <nav className="flex-1 p-3 space-y-1 text-sm">
          {[
            { id: 'ai', label: 'AI Timetable & Repair', icon: Sparkles },
            { id: 'overview', label: 'Analytics & Versions', icon: BarChart3 },
            { id: 'academics', label: 'Academic Data & Rules', icon: Database },
            { id: 'history', label: 'Repair Audit Trail', icon: History },
          ].map((item) => {
            const Icon = item.icon;
            return (
              <button
                key={item.id}
                onClick={() => setTab(item.id)}
                className={`w-full flex items-center gap-3 px-3 py-2.5 rounded-xl transition ${
                  tab === item.id ? 'bg-indigo-600 text-white font-semibold' : 'hover:bg-slate-900 text-slate-300'
                }`}
              >
                <Icon className="w-4 h-4" />
                {item.label}
              </button>
            );
          })}
        </nav>
        <div className="p-4 border-t border-slate-800 text-xs">
          <div className="font-semibold text-white truncate">{user.fullName}</div>
          <div className="text-slate-400 mb-3">{user.role}</div>
          <button
            onClick={onLogout}
            className="w-full flex items-center justify-center gap-2 py-2 px-3 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-200"
          >
            <LogOut className="w-4 h-4" /> Sign Out
          </button>
        </div>
      </aside>

      {/* Main Content */}
      <main className="flex-1 p-6 overflow-y-auto">
        {/* KPI Cards */}
        <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-6 gap-4 mb-6">
          {[
            { label: 'Students', val: overview?.totalStudents ?? 0, icon: GraduationCap, color: 'text-blue-600 bg-blue-50' },
            { label: 'Faculty', val: overview?.totalFaculty ?? 0, icon: Users, color: 'text-emerald-600 bg-emerald-50' },
            { label: 'Courses', val: overview?.totalCourses ?? 0, icon: BookOpen, color: 'text-violet-600 bg-violet-50' },
            { label: 'Classrooms', val: overview?.totalClassrooms ?? 0, icon: Building2, color: 'text-amber-600 bg-amber-50' },
            { label: 'Conflicts Repaired', val: overview?.repairedConflicts ?? 0, icon: CheckCircle2, color: 'text-teal-600 bg-teal-50' },
            { label: 'AI Fitness Score', val: overview?.latestTimetable ? `${overview.latestTimetable.fitnessScore}%` : '—', icon: Sparkles, color: 'text-indigo-600 bg-indigo-50' },
          ].map((k) => {
            const Icon = k.icon;
            return (
              <div key={k.label} className="bg-white rounded-xl p-4 border border-slate-200 shadow-xs">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-medium text-slate-500">{k.label}</span>
                  <span className={`p-1.5 rounded-lg ${k.color}`}>
                    <Icon className="w-4 h-4" />
                  </span>
                </div>
                <div className="mt-2 text-2xl font-bold text-slate-900">{k.val}</div>
              </div>
            );
          })}
        </div>

        {banner && (
          <div
            className={`mb-5 p-3.5 rounded-xl border text-sm flex items-center justify-between ${
              banner.type === 'error'
                ? 'bg-red-50 border-red-200 text-red-800'
                : 'bg-emerald-50 border-emerald-200 text-emerald-800'
            }`}
          >
            <span>{banner.text}</span>
            <button onClick={() => setBanner(null)} className="text-xs font-bold px-2">✕</button>
          </div>
        )}

        {/* TAB: AI GENERATOR & EXPLAINABLE REPAIR */}
        {tab === 'ai' && (
          <div className="space-y-6">
            <div className="bg-white p-5 rounded-2xl border border-slate-200 shadow-xs flex flex-wrap items-center justify-between gap-4">
              <div>
                <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
                  <BrainCircuit className="w-5 h-5 text-indigo-600" />
                  OR-Tools CP-SAT Joint Timetabling &amp; Sectioning
                </h2>
                <p className="text-xs text-slate-500 mt-0.5">
                  Dynamically optimizes course slots, classrooms, faculty availability, and student section splits.
                </p>
              </div>
              <div className="flex flex-wrap items-center gap-2.5">
                <button
                  onClick={handleGenerateAI}
                  disabled={busy}
                  className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold shadow-sm disabled:opacity-50"
                >
                  <RefreshCw className={`w-4 h-4 ${busy ? 'animate-spin' : ''}`} />
                  {busy ? 'Solving CP-SAT...' : 'Generate AI Timetable'}
                </button>
                <button
                  onClick={handleSimulateRepair}
                  disabled={busy || versions.length === 0}
                  className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-amber-600 hover:bg-amber-700 text-white text-xs font-semibold shadow-sm disabled:opacity-50"
                >
                  <GitCompare className="w-4 h-4" />
                  Simulate Clash &amp; AI Repair
                </button>
                <button
                  onClick={handlePublish}
                  disabled={busy || !selectedVersionId}
                  className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold shadow-sm disabled:opacity-50"
                >
                  <Send className="w-4 h-4" />
                  Approve &amp; Publish
                </button>
              </div>
            </div>

            {/* Toolbar: Version, Filters, Comparison Mode, Exports */}
            <div className="bg-white p-4 rounded-xl border border-slate-200 flex flex-wrap items-center justify-between gap-3">
              <div className="flex flex-wrap items-center gap-3">
                <select
                  value={selectedVersionId || ''}
                  onChange={(e) => selectVersion(Number(e.target.value))}
                  className="px-3 py-1.5 text-xs font-semibold border border-slate-300 rounded-lg bg-slate-50"
                >
                  {versions.length === 0 && <option value="">No versions generated yet</option>}
                  {versions.map((v) => (
                    <option key={v.id} value={v.id}>
                      v{v.versionNumber} — {v.name} ({v.status})
                    </option>
                  ))}
                </select>
                <input
                  type="text"
                  placeholder="Filter course or section..."
                  value={filterCourse}
                  onChange={(e) => setFilterCourse(e.target.value)}
                  className="px-3 py-1.5 text-xs border border-slate-300 rounded-lg"
                />
                <input
                  type="text"
                  placeholder="Filter faculty..."
                  value={filterFaculty}
                  onChange={(e) => setFilterFaculty(e.target.value)}
                  className="px-3 py-1.5 text-xs border border-slate-300 rounded-lg"
                />
              </div>

              <div className="flex flex-wrap items-center gap-2">
                {beforeAllocs.length > 0 && (
                  <div className="inline-flex rounded-lg border border-slate-300 overflow-hidden text-xs">
                    {['after', 'before', 'split'].map((m) => (
                      <button
                        key={m}
                        onClick={() => setCompareMode(m)}
                        className={`px-3 py-1.5 font-medium capitalize ${
                          compareMode === m ? 'bg-slate-900 text-white' : 'bg-white text-slate-700'
                        }`}
                      >
                        {m === 'split' ? 'Before vs After' : m}
                      </button>
                    ))}
                  </div>
                )}
                <button
                  onClick={() => exportTimetablePDF(ttDetail?.timetable?.name || 'Master Timetable', activeAllocs)}
                  disabled={!activeAllocs.length}
                  className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-300 text-xs font-medium hover:bg-slate-50 disabled:opacity-40"
                >
                  <Download className="w-3.5 h-3.5" /> PDF
                </button>
                <button
                  onClick={() => exportTimetableExcel(ttDetail?.timetable?.name || 'Master_Timetable', activeAllocs)}
                  disabled={!activeAllocs.length}
                  className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-300 text-xs font-medium hover:bg-slate-50 disabled:opacity-40"
                >
                  <FileSpreadsheet className="w-3.5 h-3.5" /> Excel
                </button>
              </div>
            </div>

            {/* Timetable Grids (Before / After / Split) */}
            {versions.length === 0 ? (
              <div className="bg-white rounded-2xl border border-dashed border-slate-300 p-12 text-center">
                <CalendarDays className="w-10 h-10 text-indigo-500 mx-auto mb-3" />
                <h3 className="font-bold text-slate-800">No AI Timetable Generated Yet</h3>
                <p className="text-xs text-slate-500 mt-1 mb-4">
                  Click &ldquo;Generate AI Timetable&rdquo; above to run Google OR-Tools CP-SAT on your MySQL academic dataset.
                </p>
                <button
                  onClick={handleGenerateAI}
                  disabled={busy}
                  className="px-4 py-2 rounded-lg bg-indigo-600 text-white text-xs font-semibold"
                >
                  Run Optimization Now
                </button>
              </div>
            ) : (
              <div className="space-y-6">
                {(compareMode === 'before' || compareMode === 'split') && beforeAllocs.length > 0 && (
                  <div>
                    <div className="mb-2 flex items-center gap-2 text-xs font-bold text-red-700">
                      <ShieldAlert className="w-4 h-4" /> BEFORE AI REPAIR (Detected Clashes Highlighted in Red)
                    </div>
                    <TimetableGrid
                      allocations={beforeAllocs}
                      timeSlots={timeSlots}
                      highlightClashes={true}
                      filterCourse={filterCourse}
                      filterFaculty={filterFaculty}
                    />
                  </div>
                )}

                {(compareMode === 'after' || compareMode === 'split') && (
                  <div>
                    <div className="mb-2 flex items-center justify-between">
                      <span className="inline-flex items-center gap-2 text-xs font-bold text-emerald-700">
                        <CheckCircle2 className="w-4 h-4" />
                        AFTER AI OPTIMIZATION ({ttDetail?.timetable?.status || 'OPTIMIZED'} — Repaired Slots in Green)
                      </span>
                      {aiResult?.metrics && (
                        <span className="text-xs text-slate-500">
                          Solved in {aiResult.metrics.solve_time_ms} ms • Idle gaps: {aiResult.metrics.student_idle_gaps} • Preferred matched: {aiResult.metrics.preferred_slots_matched}/{aiResult.metrics.preferred_slots_total}
                        </span>
                      )}
                    </div>
                    <TimetableGrid
                      allocations={activeAllocs}
                      timeSlots={timeSlots}
                      highlightClashes={false}
                      filterCourse={filterCourse}
                      filterFaculty={filterFaculty}
                    />
                  </div>
                )}
              </div>
            )}

            {/* Explainable Conflict Repair & Unresolved Alerts */}
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
              <div className="bg-white rounded-2xl border border-slate-200 p-5">
                <h3 className="font-bold text-sm text-slate-900 mb-3 flex items-center gap-2">
                  <Sparkles className="w-4 h-4 text-emerald-600" />
                  Explainable Conflict Repair Trace ({activeRepairs.length})
                </h3>
                {activeRepairs.length === 0 ? (
                  <p className="text-xs text-slate-500">Generate or simulate a conflict to view step-by-step AI repair explanations.</p>
                ) : (
                  <div className="space-y-3 max-h-96 overflow-y-auto pr-1">
                    {activeRepairs.map((r, i) => (
                      <div key={i} className="p-3.5 rounded-xl bg-emerald-50/60 border border-emerald-200 text-xs space-y-1.5">
                        <div className="flex items-center justify-between">
                          <span className="font-bold text-emerald-800">{r.repair_action || r.repairAction}</span>
                          <span className="px-2 py-0.5 rounded bg-emerald-600 text-white text-[10px] font-bold">RESOLVED</span>
                        </div>
                        <p className="text-slate-700 leading-relaxed">{r.explanation}</p>
                        <div className="grid grid-cols-2 gap-2 pt-1 text-[11px]">
                          <div className="bg-red-50 border border-red-200 rounded p-1.5 text-red-900">
                            <span className="font-semibold">Before:</span> {r.original_allocation_summary || r.originalAllocationSummary}
                          </div>
                          <div className="bg-emerald-100/70 border border-emerald-300 rounded p-1.5 text-emerald-900">
                            <span className="font-semibold">After:</span> {r.repaired_allocation_summary || r.repairedAllocationSummary}
                          </div>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              <div className="bg-white rounded-2xl border border-slate-200 p-5">
                <h3 className="font-bold text-sm text-slate-900 mb-3 flex items-center gap-2">
                  <ShieldAlert className="w-4 h-4 text-amber-600" />
                  Constraint &amp; Prerequisite Diagnostics ({activeConflicts.length})
                </h3>
                {unresolvedList.length > 0 && (
                  <div className="mb-3 space-y-2">
                    {unresolvedList.map((u, idx) => (
                      <div key={idx} className="p-3 rounded-xl bg-red-50 border border-red-200 text-xs text-red-900">
                        <span className="font-bold">[{u.conflict_type || u.conflictType}]</span> {u.explanation}
                      </div>
                    ))}
                  </div>
                )}
                <div className="space-y-2 max-h-72 overflow-y-auto pr-1">
                  {activeConflicts.map((c, idx) => {
                    const status = c.status;
                    return (
                      <div key={idx} className="p-3 rounded-xl border border-slate-200 bg-slate-50 text-xs flex items-start justify-between gap-2">
                        <div>
                          <div className="font-bold text-slate-800">{c.conflict_type || c.conflictType} — {c.entity_description || c.entityDescription}</div>
                          <div className="text-slate-600 mt-0.5">{c.explanation}</div>
                        </div>
                        <span
                          className={`px-2 py-0.5 rounded text-[10px] font-bold shrink-0 ${
                            status === 'REPAIRED' ? 'bg-emerald-100 text-emerald-800' : 'bg-red-100 text-red-800'
                          }`}
                        >
                          {status}
                        </span>
                      </div>
                    );
                  })}
                </div>
              </div>
            </div>
          </div>
        )}

        {/* TAB: OVERVIEW & ANALYTICS */}
        {tab === 'overview' && (
          <div className="space-y-6">
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
              <div className="bg-white p-5 rounded-2xl border border-slate-200">
                <h3 className="font-bold text-sm text-slate-900 mb-4">Faculty Weekly Teaching Load Balance</h3>
                <Bar data={workloadChartData} options={{ responsive: true, plugins: { legend: { display: false } } }} />
              </div>
              <div className="bg-white p-5 rounded-2xl border border-slate-200">
                <h3 className="font-bold text-sm text-slate-900 mb-4">Classroom Utilization (Slots / Week)</h3>
                <Bar data={roomChartData} options={{ responsive: true, plugins: { legend: { display: false } } }} />
              </div>
            </div>

            <div className="bg-white p-5 rounded-2xl border border-slate-200">
              <h3 className="font-bold text-sm text-slate-900 mb-3">Timetable Version History</h3>
              <div className="overflow-x-auto">
                <table className="min-w-full text-xs text-left">
                  <thead className="bg-slate-50 text-slate-600 uppercase">
                    <tr>
                      <th className="p-3">Version</th>
                      <th className="p-3">Name</th>
                      <th className="p-3">Status</th>
                      <th className="p-3">Fitness</th>
                      <th className="p-3">Hard Violations</th>
                      <th className="p-3">Summary</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {versions.map((v) => (
                      <tr key={v.id} className="hover:bg-slate-50">
                        <td className="p-3 font-bold">v{v.versionNumber}</td>
                        <td className="p-3">{v.name}</td>
                        <td className="p-3">
                          <span className={`px-2 py-0.5 rounded font-semibold ${v.status === 'PUBLISHED' ? 'bg-emerald-100 text-emerald-800' : 'bg-indigo-100 text-indigo-800'}`}>
                            {v.status}
                          </span>
                        </td>
                        <td className="p-3 font-semibold">{v.fitnessScore}%</td>
                        <td className="p-3">{v.hardViolations}</td>
                        <td className="p-3 text-slate-600">{v.summary}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}

        {/* TAB: ACADEMIC DATA MANAGEMENT */}
        {tab === 'academics' && (
          <div className="space-y-5">
            <div className="flex flex-wrap gap-2">
              {['courses', 'sections', 'faculty', 'students', 'classrooms', 'registrations'].map((st) => (
                <button
                  key={st}
                  onClick={() => setAcadSubTab(st)}
                  className={`px-4 py-2 rounded-xl text-xs font-semibold capitalize ${
                    acadSubTab === st ? 'bg-slate-900 text-white' : 'bg-white border border-slate-200 text-slate-700'
                  }`}
                >
                  {st}
                </button>
              ))}
            </div>

            {acadSubTab === 'courses' && (
              <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    submitForm('/admin/courses', { ...courseForm, departmentId: Number(courseForm.departmentId), assignedFacultyId: courseForm.assignedFacultyId ? Number(courseForm.assignedFacultyId) : null });
                  }}
                  className="bg-white p-5 rounded-2xl border border-slate-200 space-y-3 text-xs"
                >
                  <h3 className="font-bold text-sm">Add Course</h3>
                  <input required placeholder="Code (e.g. CS401)" value={courseForm.code} onChange={(e) => setCourseForm({ ...courseForm, code: e.target.value })} className="w-full p-2 border rounded-lg" />
                  <input required placeholder="Course Name" value={courseForm.name} onChange={(e) => setCourseForm({ ...courseForm, name: e.target.value })} className="w-full p-2 border rounded-lg" />
                  <div className="grid grid-cols-2 gap-2">
                    <input type="number" placeholder="Weekly Hrs" value={courseForm.weeklyHours} onChange={(e) => setCourseForm({ ...courseForm, weeklyHours: Number(e.target.value) })} className="p-2 border rounded-lg" />
                    <input type="number" placeholder="Max Cap" value={courseForm.maxSectionCapacity} onChange={(e) => setCourseForm({ ...courseForm, maxSectionCapacity: Number(e.target.value) })} className="p-2 border rounded-lg" />
                  </div>
                  <select value={courseForm.courseType} onChange={(e) => setCourseForm({ ...courseForm, courseType: e.target.value })} className="w-full p-2 border rounded-lg">
                    <option value="LECTURE">LECTURE</option>
                    <option value="LAB">LAB</option>
                    <option value="ELECTIVE">ELECTIVE</option>
                  </select>
                  <select value={courseForm.assignedFacultyId} onChange={(e) => setCourseForm({ ...courseForm, assignedFacultyId: e.target.value })} className="w-full p-2 border rounded-lg">
                    {faculty.map((f) => <option key={f.id} value={f.id}>{f.user.fullName}</option>)}
                  </select>
                  <button type="submit" className="w-full py-2 bg-indigo-600 text-white font-semibold rounded-lg flex items-center justify-center gap-1">
                    <Plus className="w-4 h-4" /> Add Course
                  </button>
                </form>
                <div className="lg:col-span-2 bg-white p-5 rounded-2xl border border-slate-200 overflow-x-auto">
                  <table className="min-w-full text-xs">
                    <thead className="bg-slate-50 text-slate-600">
                      <tr><th className="p-2 text-left">Code</th><th className="p-2 text-left">Name</th><th className="p-2">Type</th><th className="p-2">Hrs</th><th className="p-2 text-left">Faculty</th><th className="p-2"></th></tr>
                    </thead>
                    <tbody className="divide-y">
                      {courses.map((c) => (
                        <tr key={c.id}>
                          <td className="p-2 font-bold">{c.code}</td>
                          <td className="p-2">{c.name}</td>
                          <td className="p-2 text-center">{c.courseType}</td>
                          <td className="p-2 text-center">{c.weeklyHours}h</td>
                          <td className="p-2">{c.assignedFaculty?.user?.fullName || 'Unassigned'}</td>
                          <td className="p-2 text-right">
                            <button onClick={() => deleteRecord(`/admin/courses/${c.id}`)} className="text-red-500 hover:text-red-700"><Trash2 className="w-4 h-4" /></button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {acadSubTab === 'sections' && (
              <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    submitForm('/admin/sections', { ...sectionForm, courseId: Number(sectionForm.courseId), facultyId: Number(sectionForm.facultyId) });
                  }}
                  className="bg-white p-5 rounded-2xl border border-slate-200 space-y-3 text-xs"
                >
                  <h3 className="font-bold text-sm">Add Section</h3>
                  <select value={sectionForm.courseId} onChange={(e) => setSectionForm({ ...sectionForm, courseId: e.target.value })} className="w-full p-2 border rounded-lg">
                    {courses.map((c) => <option key={c.id} value={c.id}>{c.code} - {c.name}</option>)}
                  </select>
                  <input required placeholder="Section Code (e.g. CS301-C)" value={sectionForm.sectionCode} onChange={(e) => setSectionForm({ ...sectionForm, sectionCode: e.target.value })} className="w-full p-2 border rounded-lg" />
                  <input type="number" placeholder="Max Capacity" value={sectionForm.maxCapacity} onChange={(e) => setSectionForm({ ...sectionForm, maxCapacity: Number(e.target.value) })} className="w-full p-2 border rounded-lg" />
                  <button type="submit" className="w-full py-2 bg-indigo-600 text-white font-semibold rounded-lg">Create Section</button>
                </form>
                <div className="lg:col-span-2 bg-white p-5 rounded-2xl border border-slate-200 overflow-x-auto">
                  <table className="min-w-full text-xs">
                    <thead className="bg-slate-50"><tr><th className="p-2 text-left">Section</th><th className="p-2 text-left">Course</th><th className="p-2">Enrolled / Cap</th><th className="p-2"></th></tr></thead>
                    <tbody className="divide-y">
                      {sections.map((s) => (
                        <tr key={s.id}>
                          <td className="p-2 font-bold">{s.sectionCode}</td>
                          <td className="p-2">{s.course?.code} - {s.course?.name}</td>
                          <td className="p-2 text-center font-semibold">{s.enrolledCount} / {s.maxCapacity}</td>
                          <td className="p-2 text-right"><button onClick={() => deleteRecord(`/admin/sections/${s.id}`)} className="text-red-500"><Trash2 className="w-4 h-4" /></button></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {acadSubTab === 'faculty' && (
              <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    submitForm('/admin/faculty', { ...facultyForm, departmentId: Number(facultyForm.departmentId) });
                  }}
                  className="bg-white p-5 rounded-2xl border border-slate-200 space-y-2.5 text-xs"
                >
                  <h3 className="font-bold text-sm">Add Faculty Member</h3>
                  <input required placeholder="Username" value={facultyForm.username} onChange={(e) => setFacultyForm({ ...facultyForm, username: e.target.value })} className="w-full p-2 border rounded-lg" />
                  <input required placeholder="Full Name" value={facultyForm.fullName} onChange={(e) => setFacultyForm({ ...facultyForm, fullName: e.target.value })} className="w-full p-2 border rounded-lg" />
                  <input required type="email" placeholder="Email" value={facultyForm.email} onChange={(e) => setFacultyForm({ ...facultyForm, email: e.target.value })} className="w-full p-2 border rounded-lg" />
                  <input required placeholder="Employee Code" value={facultyForm.employeeCode} onChange={(e) => setFacultyForm({ ...facultyForm, employeeCode: e.target.value })} className="w-full p-2 border rounded-lg" />
                  <button type="submit" className="w-full py-2 bg-indigo-600 text-white font-semibold rounded-lg">Add Faculty</button>
                </form>
                <div className="lg:col-span-2 bg-white p-5 rounded-2xl border border-slate-200 overflow-x-auto">
                  <table className="min-w-full text-xs">
                    <thead className="bg-slate-50"><tr><th className="p-2 text-left">Code</th><th className="p-2 text-left">Name</th><th className="p-2">Dept</th><th className="p-2">Max Hrs</th></tr></thead>
                    <tbody className="divide-y">
                      {faculty.map((f) => (
                        <tr key={f.id}>
                          <td className="p-2 font-bold">{f.employeeCode}</td>
                          <td className="p-2">{f.user?.fullName}</td>
                          <td className="p-2 text-center">{f.department?.code}</td>
                          <td className="p-2 text-center">{f.maxWeeklyHours}h</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {acadSubTab === 'students' && (
              <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    submitForm('/admin/students', { ...studentForm, departmentId: Number(studentForm.departmentId) });
                  }}
                  className="bg-white p-5 rounded-2xl border border-slate-200 space-y-2.5 text-xs"
                >
                  <h3 className="font-bold text-sm">Add Student</h3>
                  <input required placeholder="Username" value={studentForm.username} onChange={(e) => setStudentForm({ ...studentForm, username: e.target.value })} className="w-full p-2 border rounded-lg" />
                  <input required placeholder="Full Name" value={studentForm.fullName} onChange={(e) => setStudentForm({ ...studentForm, fullName: e.target.value })} className="w-full p-2 border rounded-lg" />
                  <input required type="email" placeholder="Email" value={studentForm.email} onChange={(e) => setStudentForm({ ...studentForm, email: e.target.value })} className="w-full p-2 border rounded-lg" />
                  <input required placeholder="Roll Number" value={studentForm.rollNumber} onChange={(e) => setStudentForm({ ...studentForm, rollNumber: e.target.value })} className="w-full p-2 border rounded-lg" />
                  <input placeholder="Completed Courses (e.g. CS101,MA101)" value={studentForm.completedCourseCodes} onChange={(e) => setStudentForm({ ...studentForm, completedCourseCodes: e.target.value })} className="w-full p-2 border rounded-lg" />
                  <button type="submit" className="w-full py-2 bg-indigo-600 text-white font-semibold rounded-lg">Add Student</button>
                </form>
                <div className="lg:col-span-2 bg-white p-5 rounded-2xl border border-slate-200 overflow-x-auto">
                  <table className="min-w-full text-xs">
                    <thead className="bg-slate-50"><tr><th className="p-2 text-left">Roll No</th><th className="p-2 text-left">Name</th><th className="p-2">Dept</th><th className="p-2 text-left">Prerequisites Completed</th></tr></thead>
                    <tbody className="divide-y">
                      {students.map((s) => (
                        <tr key={s.id}>
                          <td className="p-2 font-bold">{s.rollNumber}</td>
                          <td className="p-2">{s.user?.fullName}</td>
                          <td className="p-2 text-center">{s.department?.code}</td>
                          <td className="p-2 text-slate-600">{s.completedCourseCodes || 'None'}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {acadSubTab === 'classrooms' && (
              <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    submitForm('/admin/classrooms', roomForm);
                  }}
                  className="bg-white p-5 rounded-2xl border border-slate-200 space-y-2.5 text-xs"
                >
                  <h3 className="font-bold text-sm">Add Classroom</h3>
                  <input required placeholder="Room Code (e.g. TB-205)" value={roomForm.roomCode} onChange={(e) => setRoomForm({ ...roomForm, roomCode: e.target.value })} className="w-full p-2 border rounded-lg" />
                  <input required placeholder="Building" value={roomForm.building} onChange={(e) => setRoomForm({ ...roomForm, building: e.target.value })} className="w-full p-2 border rounded-lg" />
                  <input required type="number" placeholder="Capacity" value={roomForm.capacity} onChange={(e) => setRoomForm({ ...roomForm, capacity: Number(e.target.value) })} className="w-full p-2 border rounded-lg" />
                  <select value={roomForm.roomType} onChange={(e) => setRoomForm({ ...roomForm, roomType: e.target.value })} className="w-full p-2 border rounded-lg">
                    <option value="LECTURE_HALL">LECTURE_HALL</option>
                    <option value="LAB">LAB</option>
                    <option value="SEMINAR">SEMINAR</option>
                  </select>
                  <button type="submit" className="w-full py-2 bg-indigo-600 text-white font-semibold rounded-lg">Add Classroom</button>
                </form>
                <div className="lg:col-span-2 bg-white p-5 rounded-2xl border border-slate-200 overflow-x-auto">
                  <table className="min-w-full text-xs">
                    <thead className="bg-slate-50"><tr><th className="p-2 text-left">Room</th><th className="p-2 text-left">Building</th><th className="p-2">Capacity</th><th className="p-2">Type</th><th className="p-2">Status</th></tr></thead>
                    <tbody className="divide-y">
                      {classrooms.map((r) => (
                        <tr key={r.id}>
                          <td className="p-2 font-bold">{r.roomCode}</td>
                          <td className="p-2">{r.building}</td>
                          <td className="p-2 text-center">{r.capacity}</td>
                          <td className="p-2 text-center">{r.roomType}</td>
                          <td className="p-2 text-center">
                            <button
                              onClick={async () => { await api.put(`/admin/classrooms/${r.id}/toggle-availability`); loadAll(); }}
                              className={`px-2 py-0.5 rounded font-semibold ${r.isAvailable ? 'bg-emerald-100 text-emerald-800' : 'bg-red-100 text-red-800'}`}
                            >
                              {r.isAvailable ? 'Available' : 'Unavailable'}
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {acadSubTab === 'registrations' && (
              <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    submitForm('/admin/registrations', { studentId: Number(regForm.studentId), courseId: Number(regForm.courseId), semester: regForm.semester });
                  }}
                  className="bg-white p-5 rounded-2xl border border-slate-200 space-y-3 text-xs"
                >
                  <h3 className="font-bold text-sm">Register Student for Course</h3>
                  <select value={regForm.studentId} onChange={(e) => setRegForm({ ...regForm, studentId: e.target.value })} className="w-full p-2 border rounded-lg">
                    {students.map((s) => <option key={s.id} value={s.id}>{s.rollNumber} - {s.user?.fullName}</option>)}
                  </select>
                  <select value={regForm.courseId} onChange={(e) => setRegForm({ ...regForm, courseId: e.target.value })} className="w-full p-2 border rounded-lg">
                    {courses.map((c) => <option key={c.id} value={c.id}>{c.code} - {c.name}</option>)}
                  </select>
                  <button type="submit" className="w-full py-2 bg-indigo-600 text-white font-semibold rounded-lg">Add Registration</button>
                </form>
                <div className="lg:col-span-2 bg-white p-5 rounded-2xl border border-slate-200 overflow-x-auto max-h-96 overflow-y-auto">
                  <table className="min-w-full text-xs">
                    <thead className="bg-slate-50"><tr><th className="p-2 text-left">Student</th><th className="p-2 text-left">Course</th><th className="p-2">Assigned Section</th><th className="p-2">Status</th></tr></thead>
                    <tbody className="divide-y">
                      {registrations.map((reg) => (
                        <tr key={reg.id}>
                          <td className="p-2">{reg.student?.rollNumber} ({reg.student?.user?.fullName})</td>
                          <td className="p-2 font-semibold">{reg.course?.code}</td>
                          <td className="p-2 text-center">{reg.assignedSection?.sectionCode || 'Pending AI'}</td>
                          <td className="p-2 text-center">{reg.registrationStatus}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}
          </div>
        )}

        {/* TAB: REPAIR AUDIT LOG */}
        {tab === 'history' && (
          <div className="bg-white p-5 rounded-2xl border border-slate-200">
            <h3 className="font-bold text-base text-slate-900 mb-4">Complete Conflict Repair Audit Trail</h3>
            {allRepairs.length === 0 ? (
              <p className="text-xs text-slate-500">No repairs logged yet.</p>
            ) : (
              <div className="space-y-3">
                {allRepairs.map((r) => (
                  <div key={r.id} className="p-4 rounded-xl border border-slate-200 bg-slate-50 text-xs">
                    <div className="font-bold text-indigo-700">{r.repairAction}</div>
                    <p className="mt-1 text-slate-800">{r.explanation}</p>
                    <div className="mt-2 text-slate-500">
                      Before: {r.originalAllocationSummary} → After: {r.repairedAllocationSummary}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}
      </main>
    </div>
  );
}
