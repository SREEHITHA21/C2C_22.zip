import React from 'react';
import { CheckCircle2, AlertTriangle, MapPin, User } from 'lucide-react';

const DAYS = ['MON', 'TUE', 'WED', 'THU', 'FRI'];

export default function TimetableGrid({
  allocations = [],
  timeSlots = [],
  highlightClashes = false,
  compact = false,
  filterCourse = '',
  filterFaculty = '',
}) {
  // Derive slot rows by slot_index
  const slotRowsMap = new Map();
  timeSlots.forEach((ts) => {
    const idx = ts.slotIndex ?? ts.slot_index;
    if (!slotRowsMap.has(idx)) {
      const start = (ts.startTime || ts.start_time || '').toString().slice(0, 5);
      const end = (ts.endTime || ts.end_time || '').toString().slice(0, 5);
      slotRowsMap.set(idx, { slotIndex: idx, label: start && end ? `${start} - ${end}` : `Slot ${idx}` });
    }
  });

  if (slotRowsMap.size === 0) {
    [
      [1, '09:00 - 10:00'],
      [2, '10:00 - 11:00'],
      [3, '11:00 - 12:00'],
      [4, '13:00 - 14:00'],
      [5, '14:00 - 15:00'],
      [6, '15:00 - 16:00'],
    ].forEach(([idx, lbl]) => slotRowsMap.set(idx, { slotIndex: idx, label: lbl }));
  }

  const slotRows = Array.from(slotRowsMap.values()).sort((a, b) => a.slotIndex - b.slotIndex);

  const filtered = allocations.filter((a) => {
    const cMatch = !filterCourse || `${a.course_code} ${a.course_name} ${a.section_code}`.toLowerCase().includes(filterCourse.toLowerCase());
    const fMatch = !filterFaculty || (a.faculty_name || '').toLowerCase().includes(filterFaculty.toLowerCase());
    return cMatch && fMatch;
  });

  // Group allocations by (day, slotIndex) including duration expansion
  const cellMap = new Map();
  filtered.forEach((a) => {
    const day = a.day_of_week;
    const startIdx = a.slot_index;
    const dur = Math.max(1, a.duration_slots || 1);
    for (let off = 0; off < dur; off++) {
      const key = `${day}:${startIdx + off}`;
      if (!cellMap.has(key)) cellMap.set(key, []);
      cellMap.get(key).push({ ...a, isContinuation: off > 0 });
    }
  });

  // Detect cell-level room/faculty/multi-booking clashes for visual red highlighting
  const hasCellClash = (items) => {
    if (!highlightClashes || items.length <= 1) return false;
    const rooms = new Set();
    const facs = new Set();
    for (const item of items) {
      if (rooms.has(item.classroom_id) || facs.has(item.faculty_id)) return true;
      rooms.add(item.classroom_id);
      facs.add(item.faculty_id);
    }
    return items.length > 1;
  };

  return (
    <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
      <table className="min-w-full border-collapse text-left">
        <thead>
          <tr className="bg-slate-900 text-white">
            <th className="w-32 px-4 py-3 text-xs font-semibold uppercase tracking-wider border-r border-slate-700">
              Time Slot
            </th>
            {DAYS.map((day) => (
              <th
                key={day}
                className="min-w-[175px] px-3 py-3 text-center text-xs font-semibold uppercase tracking-wider border-r border-slate-700 last:border-r-0"
              >
                {day}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="divide-y divide-slate-200">
          {slotRows.map((row) => (
            <tr key={row.slotIndex} className="hover:bg-slate-50/50">
              <td className="px-4 py-3 text-xs font-semibold text-slate-600 bg-slate-50 border-r border-slate-200 whitespace-nowrap align-top">
                <div>Slot {row.slotIndex}</div>
                <div className="text-[11px] font-normal text-slate-500">{row.label}</div>
              </td>
              {DAYS.map((day) => {
                const items = cellMap.get(`${day}:${row.slotIndex}`) || [];
                const clash = hasCellClash(items);
                return (
                  <td
                    key={day}
                    className={`p-2 border-r border-slate-200 last:border-r-0 align-top ${
                      clash ? 'bg-red-50/90 ring-2 ring-inset ring-red-500' : ''
                    }`}
                  >
                    {items.length === 0 ? (
                      <div className="h-14 flex items-center justify-center text-[11px] text-slate-300">
                        —
                      </div>
                    ) : (
                      <div className="space-y-1.5">
                        {clash && (
                          <div className="flex items-center gap-1 text-[10px] font-bold text-red-700 bg-red-100 px-1.5 py-0.5 rounded">
                            <AlertTriangle className="w-3 h-3" /> CLASH DETECTED
                          </div>
                        )}
                        {items.map((item, idx) => (
                          <div
                            key={`${item.section_id}-${idx}`}
                            style={{
                              borderLeftColor: clash ? '#DC2626' : item.is_repaired ? '#16A34A' : item.color_hex || '#3B82F6',
                            }}
                            className={`rounded-lg border border-l-4 p-2 text-xs shadow-xs transition ${
                              clash
                                ? 'bg-red-100/80 border-red-300 text-red-950'
                                : item.is_repaired
                                ? 'bg-emerald-50/80 border-emerald-200 text-slate-900'
                                : 'bg-white border-slate-200 text-slate-900'
                            }`}
                          >
                            <div className="flex items-center justify-between gap-1">
                              <span
                                className="font-bold text-[11px] px-1.5 py-0.5 rounded text-white"
                                style={{ backgroundColor: item.color_hex || '#2563EB' }}
                              >
                                {item.course_code}
                              </span>
                              <span className="text-[10px] font-semibold text-slate-600 bg-slate-100 px-1.5 py-0.5 rounded">
                                {item.section_code}
                              </span>
                            </div>
                            {!compact && (
                              <div className="mt-1 font-medium text-slate-800 line-clamp-1">
                                {item.course_name}
                                {item.isContinuation ? ' (Cont.)' : ''}
                              </div>
                            )}
                            <div className="mt-1 flex flex-wrap items-center justify-between gap-1 text-[11px] text-slate-600">
                              <span className="inline-flex items-center gap-1">
                                <MapPin className="w-3 h-3 text-slate-400" />
                                {item.room_code}
                              </span>
                              <span className="inline-flex items-center gap-1 truncate max-w-[110px]">
                                <User className="w-3 h-3 text-slate-400" />
                                {item.faculty_name}
                              </span>
                            </div>
                            {item.is_repaired && !clash && (
                              <div className="mt-1 inline-flex items-center gap-1 text-[10px] font-semibold text-emerald-700 bg-emerald-100 px-1.5 py-0.5 rounded">
                                <CheckCircle2 className="w-3 h-3" /> AI-Repaired
                              </div>
                            )}
                          </div>
                        ))}
                      </div>
                    )}
                  </td>
                );
              })}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
