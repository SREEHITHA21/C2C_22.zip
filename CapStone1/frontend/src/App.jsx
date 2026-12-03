import React, { useState } from 'react';
import LoginPage from './components/LoginPage';
import AdminDashboard from './components/AdminDashboard';
import FacultyDashboard from './components/FacultyDashboard';
import StudentDashboard from './components/StudentDashboard';

export default function App() {
  const [user, setUser] = useState(() => {
    try {
      const raw = localStorage.getItem('ut_user');
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });

  const handleLogout = () => {
    localStorage.removeItem('ut_token');
    localStorage.removeItem('ut_user');
    setUser(null);
  };

  if (!user) {
    return <LoginPage onLogin={setUser} />;
  }

  if (user.role === 'ADMIN') {
    return <AdminDashboard user={user} onLogout={handleLogout} />;
  }
  if (user.role === 'FACULTY') {
    return <FacultyDashboard user={user} onLogout={handleLogout} />;
  }
  return <StudentDashboard user={user} onLogout={handleLogout} />;
}
