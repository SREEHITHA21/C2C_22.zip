import React, { useEffect, useState } from 'react';
import { Bell, BookOpen, CalendarDays, Clock, Download, FileSpreadsheet, LogOut, Save, CheckCircle2 } from 'lucide-react';
import api from '../api';
import TimetableGrid from './TimetableGrid';
import { exportTimetableExcel, exportTimetablePDF } from '../utils/exportTimetable';

const DAYS = ['MON', 'TUE', 'WED', 'THU', 'FRI'];
const CYCLE = { AVAILABLE: 'PREFERRED', PREFERRED: 'UNAVAILABLE', UNAVAILABLE: 'AVAILABLE' };

export default function FacultyDashboard({ user, onLogout }) {
  const [data, setData] = useState(null);
  const [availMap, setAvailMap] = useState({});
  const [saving, setSaving] = useState(false);
  const [msg, setMsg] = useState('');

  const load = async () => {
    const res = await api.get('/faculty/me');
    setData(res.data);
    const map = {};
    (res.data.availability || []).forEach((a) => {
      map[a.timeSlot.id] = a.availabilityStatus;
    });
    setAvailMap(map);
  };

  useEffect(() => {
    load();
  }, []);

  const toggleSlot = (slotId) => {
    const curr = availMap[slotId] || 'AVAILABLE';
    setAvailMap({ ...availMap, [slotId]: CYCLE[curr] });
  };

  const savePreferences = async () => {
    setSaving(true);
    setMsg('');
    try {
      const items = (data?.timeSlots || []).map((ts) => ({
        timeSlotId: ts.id,
        availabilityStatus: availMap[ts.id] || 'AVAILABLE',
        notes: 'Updated via Faculty Portal',
      }));
      await api.put('/faculty/me/availability', { items });
      setMsg('Preferences saved! Admin AI optimizations will respect your updated hours.');
      await load();
    } finally {
      setSaving(false);
    }
  };

  if (!data) return <div className="p-10 text-center text-sm text-slate-500">Loading Faculty Portal...</div>;

  const slotRows = Array.from(new Set((data.timeSlots || []).map((s) => s.slotIndex))).sort((a, b) => a - b);

  return (
    <div className="min-h-screen bg-slate-100">
      <header className="bg-slate-950 text-white px-6 py-4 flex items-center justify-between">
        <div>
          <h1 className="font-bold text-lg">Faculty Portal — {data.faculty?.user?.fullName}</h1>
          <p className="text-xs text-slate-400">
            {data.faculty?.employeeCode} • {data.faculty?.designation} • {data.faculty?.department?.name}
          </p>
        </div>
        <button onClick={onLogout} className="inline-flex items-center gap-2 px-3 py-2 rounded-lg bg-slate-800 hover:bg-slate-700 text-xs font-semibold">
          <LogOut className="w-4 h-4" /> Sign Out
        </button>
      </header>

      <main className="max-w-7xl mx-auto p-6 space-y-6">
        {msg && (
          <div className="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-medium flex items-center gap-2">
            <CheckCircle2 className="w-4 h-4" /> {msg}
          </div>
        )}

        {/* Assigned Courses & Sections */}
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div className="bg-white p-5 rounded-2xl border border-slate-200">
            <h2 className="font-bold text-sm text-slate-900 mb-3 flex items-center gap-2">
              <BookOpen className="w-4 h-4 text-emerald-600" /> Assigned Courses &amp; Sections
            </h2>
            <div className="space-y-2.5 text-xs">
              {(data.assignedSections || []).map((sec) => (
                <div key={sec.id} className="p-3 rounded-xl bg-slate-50 border border-slate-200 flex items-center justify-between">
                  <div>
                    <div className="font-bold text-slate-900">{sec.sectionCode}</div>
                    <div className="text-slate-500">{sec.course?.name}</div>
                  </div>
                  <span className="px-2 py-1 rounded bg-emerald-100 text-emerald-800 font-semibold">
                    {sec.enrolledCount}/{sec.maxCapacity} students
                  </span>
                </div>
              ))}
            </div>
          </div>

          {/* Notifications */}
          <div className="lg:col-span-2 bg-white p-5 rounded-2xl border border-slate-200">
            <h2 className="font-bold text-sm text-slate-900 mb-3 flex items-center gap-2">
              <Bell className="w-4 h-4 text-indigo-600" /> Academic &amp; Timetable Updates
            </h2>
            <div className="space-y-2 max-h-44 overflow-y-auto">
              {(data.notifications || []).map((n) => (
                <div key={n.id} className="p-3 rounded-xl bg-indigo-50/50 border border-indigo-100 text-xs">
                  <div className="font-bold text-slate-900">{n.title}</div>
                  <div className="text-slate-600 mt-0.5">{n.message}</div>
                </div>
              ))}
            </div>
          </div>
        </div>

        {/* Personal Teaching Schedule */}
        <div className="bg-white p-5 rounded-2xl border border-slate-200">
          <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
            <div>
              <h2 className="font-bold text-base text-slate-900 flex items-center gap-2">
                <CalendarDays className="w-5 h-5 text-indigo-600" /> My Teaching Schedule
              </h2>
              <p className="text-xs text-slate-500">
                {data.activeTimetable ? `${data.activeTimetable.name} (${data.activeTimetable.status})` : 'No timetable generated yet'}
              </p>
            </div>
            <div className="flex gap-2">
              <button
                onClick={() => exportTimetablePDF(`${data.faculty?.user?.fullName} Schedule`, data.schedule)}
                disabled={!data.schedule?.length}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border text-xs font-medium hover:bg-slate-50 disabled:opacity-40"
              >
                <Download className="w-3.5 h-3.5" /> PDF
              </button>
              <button
                onClick={() => exportTimetableExcel(`${data.faculty?.employeeCode}_schedule`, data.schedule)}
                disabled={!data.schedule?.length}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border text-xs font-medium hover:bg-slate-50 disabled:opacity-40"
              >
                <FileSpreadsheet className="w-3.5 h-3.5" /> Excel
              </button>
            </div>
          </div>
          <TimetableGrid allocations={data.schedule || []} timeSlots={data.timeSlots || []} />
        </div>

        {/* Interactive Availability Grid */}
        <div className="bg-white p-5 rounded-2xl border border-slate-200">
          <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
            <div>
              <h2 className="font-bold text-base text-slate-900 flex items-center gap-2">
                <Clock className="w-5 h-5 text-emerald-600" /> Teaching Availability &amp; Preferred Slots
              </h2>
              <p className="text-xs text-slate-500">
                Click any slot to cycle: <span className="font-semibold text-slate-700">AVAILABLE</span> →{' '}
                <span className="font-semibold text-emerald-700">PREFERRED</span> →{' '}
                <span className="font-semibold text-red-700">UNAVAILABLE</span>
              </p>
            </div>
            <button
              onClick={savePreferences}
              disabled={saving}
              className="inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold"
            >
              <Save className="w-4 h-4" /> {saving ? 'Saving...' : 'Save Preferences'}
            </button>
          </div>
          <div className="overflow-x-auto">
            <table className="min-w-full text-xs border border-slate-200 rounded-xl overflow-hidden">
              <thead className="bg-slate-900 text-white">
                <tr>
                  <th className="p-2.5 text-left">Slot</th>
                  {DAYS.map((d) => <th key={d} className="p-2.5 text-center">{d}</th>)}
                </tr>
              </thead>
              <tbody className="divide-y">
                {slotRows.map((idx) => (
                  <tr key={idx}>
                    <td className="p-2.5 font-semibold bg-slate-50">Slot {idx}</td>
                    {DAYS.map((day) => {
                      const ts = (data.timeSlots || []).find((s) => s.dayOfWeek === day && s.slotIndex === idx);
                      if (!ts) return <td key={day} className="p-2 text-center">—</td>;
                      const st = availMap[ts.id] || 'AVAILABLE';
                      const cls =
                        st === 'PREFERRED'
                          ? 'bg-emerald-100 text-emerald-800 border-emerald-300'
                          : st === 'UNAVAILABLE'
                          ? 'bg-red-100 text-red-800 border-red-300'
                          : 'bg-slate-50 text-slate-700 border-slate-200';
                      return (
                        <td key={day} className="p-1.5 text-center">
                          <button
                            type="button"
                            onClick={() => toggleSlot(ts.id)}
                            className={`w-full py-2 px-2 rounded-lg border font-semibold transition ${cls}`}
                          >
                            {st}
                          </button>
                        </td>
                      );
                    })}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </main>
    </div>
  );
}
