import jsPDF from 'jspdf';
import autoTable from 'jspdf-autotable';
import * as XLSX from 'xlsx';

export function exportTimetablePDF(title, allocations = [], subtitle = '') {
  const doc = new jsPDF({ orientation: 'landscape' });
  doc.setFontSize(16);
  doc.text(title || 'University Timetable', 14, 16);
  if (subtitle) {
    doc.setFontSize(10);
    doc.setTextColor(100);
    doc.text(subtitle, 14, 23);
  }

  const rows = [...allocations]
    .sort((a, b) => (a.day_of_week || '').localeCompare(b.day_of_week || '') || (a.slot_index || 0) - (b.slot_index || 0))
    .map((a) => [
      a.day_of_week || '',
      a.slot_label || '',
      `${a.course_code || ''} - ${a.course_name || ''}`,
      a.section_code || '',
      a.faculty_name || '',
      a.room_code || '',
      `${a.duration_slots || 1} hr(s)`,
      a.is_repaired ? 'AI-Repaired' : 'Optimal',
    ]);

  autoTable(doc, {
    startY: subtitle ? 28 : 22,
    head: [['Day', 'Time Slot', 'Course', 'Section', 'Faculty', 'Room', 'Duration', 'Status']],
    body: rows,
    styles: { fontSize: 9 },
    headStyles: { fillColor: [37, 99, 235] },
  });

  doc.save(`${(title || 'timetable').replace(/\s+/g, '_').toLowerCase()}.pdf`);
}

export function exportTimetableExcel(filename, allocations = []) {
  const data = [...allocations]
    .sort((a, b) => (a.day_of_week || '').localeCompare(b.day_of_week || '') || (a.slot_index || 0) - (b.slot_index || 0))
    .map((a) => ({
      Day: a.day_of_week,
      TimeSlot: a.slot_label,
      CourseCode: a.course_code,
      CourseName: a.course_name,
      Section: a.section_code,
      Faculty: a.faculty_name,
      Classroom: a.room_code,
      DurationSlots: a.duration_slots || 1,
      Status: a.is_repaired ? 'AI-Repaired' : 'Optimal',
      Notes: a.notes || '',
    }));

  const ws = XLSX.utils.json_to_sheet(data);
  const wb = XLSX.utils.book_new();
  XLSX.utils.book_append_sheet(wb, ws, 'Timetable');
  XLSX.writeFile(wb, `${(filename || 'timetable').replace(/\s+/g, '_').toLowerCase()}.xlsx`);
}
