import React, { useEffect, useState } from 'react';
import { Bell, BookOpen, CalendarDays, Check, Download, FileSpreadsheet, LogOut } from 'lucide-react';
import api from '../api';
import TimetableGrid from './TimetableGrid';
import { exportTimetableExcel, exportTimetablePDF } from '../utils/exportTimetable';

export default function StudentDashboard({ user, onLogout }) {
  const [data, setData] = useState(null);

  const load = async () => {
    const res = await api.get('/student/me');
    setData(res.data);
  };

  useEffect(() => {
    load();
  }, []);

  const markRead = async (id) => {
    await api.put(`/student/notifications/${id}/read`);
    await load();
  };

  if (!data) return <div className="p-10 text-center text-sm text-slate-500">Loading Student Portal...</div>;

  return (
    <div className="min-h-screen bg-slate-100">
      <header className="bg-slate-950 text-white px-6 py-4 flex items-center justify-between">
        <div>
          <h1 className="font-bold text-lg">Student Portal — {data.student?.user?.fullName}</h1>
          <p className="text-xs text-slate-400">
            Roll No: {data.student?.rollNumber} • Semester {data.student?.semester} • {data.student?.department?.name}
          </p>
        </div>
        <button onClick={onLogout} className="inline-flex items-center gap-2 px-3 py-2 rounded-lg bg-slate-800 hover:bg-slate-700 text-xs font-semibold">
          <LogOut className="w-4 h-4" /> Sign Out
        </button>
      </header>

      <main className="max-w-7xl mx-auto p-6 space-y-6">
        {/* Enrolled Courses & AI-Assigned Sections + Notifications */}
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div className="bg-white p-5 rounded-2xl border border-slate-200">
            <h2 className="font-bold text-sm text-slate-900 mb-3 flex items-center gap-2">
              <BookOpen className="w-4 h-4 text-violet-600" /> AI-Assigned Course Sections
            </h2>
            <div className="space-y-2 text-xs">
              {(data.assignedSections || []).length === 0 ? (
                <p className="text-slate-500">Sections will appear once Admin publishes the AI timetable.</p>
              ) : (
                data.assignedSections.map((s, idx) => (
                  <div key={idx} className="p-3 rounded-xl bg-slate-50 border border-slate-200 flex items-center justify-between">
                    <span className="font-bold text-slate-800">{s.course_code}</span>
                    <span className="px-2.5 py-0.5 rounded-full bg-violet-100 text-violet-800 font-semibold">
                      {s.section_code}
                    </span>
                  </div>
                ))
              )}
            </div>
          </div>

          <div className="lg:col-span-2 bg-white p-5 rounded-2xl border border-slate-200">
            <h2 className="font-bold text-sm text-slate-900 mb-3 flex items-center gap-2">
              <Bell className="w-4 h-4 text-indigo-600" /> Timetable Notifications
            </h2>
            <div className="space-y-2 max-h-48 overflow-y-auto">
              {(data.notifications || []).map((n) => (
                <div
                  key={n.id}
                  className={`p-3 rounded-xl border text-xs flex items-start justify-between gap-3 ${
                    n.isRead ? 'bg-slate-50 border-slate-200' : 'bg-indigo-50 border-indigo-200'
                  }`}
                >
                  <div>
                    <div className="font-bold text-slate-900">{n.title}</div>
                    <div className="text-slate-600 mt-0.5">{n.message}</div>
                  </div>
                  {!n.isRead && (
                    <button
                      onClick={() => markRead(n.id)}
                      className="inline-flex items-center gap-1 px-2 py-1 rounded bg-indigo-600 text-white text-[10px] font-semibold shrink-0"
                    >
                      <Check className="w-3 h-3" /> Read
                    </button>
                  )}
                </div>
              ))}
            </div>
          </div>
        </div>

        {/* Personal Weekly Timetable */}
        <div className="bg-white p-5 rounded-2xl border border-slate-200">
          <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
            <div>
              <h2 className="font-bold text-base text-slate-900 flex items-center gap-2">
                <CalendarDays className="w-5 h-5 text-violet-600" /> My Weekly Timetable
              </h2>
              <p className="text-xs text-slate-500">
                {data.publishedTimetable
                  ? `Published: ${data.publishedTimetable.name} (0 overlapping classes guaranteed by OR-Tools)`
                  : 'Waiting for Admin to approve and publish the Fall-2026 timetable.'}
              </p>
            </div>
            <div className="flex gap-2">
              <button
                onClick={() =>
                  exportTimetablePDF(
                    `${data.student?.rollNumber} Weekly Timetable`,
                    data.schedule,
                    `Student: ${data.student?.user?.fullName} | ${data.publishedTimetable?.name || ''}`
                  )
                }
                disabled={!data.schedule?.length}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-violet-600 hover:bg-violet-700 text-white text-xs font-semibold disabled:opacity-40"
              >
                <Download className="w-3.5 h-3.5" /> Download PDF
              </button>
              <button
                onClick={() => exportTimetableExcel(`${data.student?.rollNumber}_timetable`, data.schedule)}
                disabled={!data.schedule?.length}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-300 text-xs font-semibold hover:bg-slate-50 disabled:opacity-40"
              >
                <FileSpreadsheet className="w-3.5 h-3.5" /> Export Excel
              </button>
            </div>
          </div>
          <TimetableGrid allocations={data.schedule || []} timeSlots={data.timeSlots || []} />
        </div>
      </main>
    </div>
  );
}
