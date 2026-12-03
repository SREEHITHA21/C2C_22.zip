import React, { useState } from 'react';
import { ShieldCheck, GraduationCap, Users, Cpu, Lock, Mail, User as UserIcon, Sparkles } from 'lucide-react';
import api from '../api';

const PORTALS = [
  {
    role: 'ADMIN',
    title: 'Admin Portal',
    subtitle: 'Manage academics, run OR-Tools AI & publish timetables',
    demoUser: 'admin',
    icon: ShieldCheck,
    accent: 'from-blue-600 to-indigo-700',
  },
  {
    role: 'FACULTY',
    title: 'Faculty Portal',
    subtitle: 'Set preferred/unavailable hours & view teaching schedule',
    demoUser: 'prof.sharma',
    icon: Users,
    accent: 'from-emerald-600 to-teal-700',
  },
  {
    role: 'STUDENT',
    title: 'Student Portal',
    subtitle: 'View AI-assigned sections, weekly timetable & download PDF',
    demoUser: 'stu.aarav',
    icon: GraduationCap,
    accent: 'from-violet-600 to-purple-700',
  },
];

export default function LoginPage({ onLogin }) {
  const [selectedPortal, setSelectedPortal] = useState(PORTALS[0]);
  const [mode, setMode] = useState('login'); // 'login' | 'register'
  const [username, setUsername] = useState('admin');
  const [password, setPassword] = useState('Password@123');
  const [email, setEmail] = useState('');
  const [fullName, setFullName] = useState('');
  const [codeOrRoll, setCodeOrRoll] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const switchPortal = (portal) => {
    setSelectedPortal(portal);
    setUsername(portal.demoUser);
    setPassword('Password@123');
    setError('');
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    try {
      const endpoint = mode === 'login' ? '/auth/login' : '/auth/register';
      const payload =
        mode === 'login'
          ? { username, password }
          : {
              username,
              password,
              email,
              fullName,
              role: selectedPortal.role,
              codeOrRoll,
            };
      const { data } = await api.post(endpoint, payload);
      localStorage.setItem('ut_token', data.token);
      localStorage.setItem('ut_user', JSON.stringify(data));
      onLogin(data);
    } catch (err) {
      setError(err.response?.data?.error || 'Authentication failed. Check credentials and backend server.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-gradient-to-br from-slate-950 via-slate-900 to-indigo-950 flex flex-col justify-center py-10 px-4 sm:px-6 lg:px-8">
      <div className="max-w-5xl w-full mx-auto">
        <div className="text-center mb-8">
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-indigo-500/20 border border-indigo-400/30 text-indigo-200 text-xs font-semibold mb-3">
            <Cpu className="w-4 h-4" /> Powered by Google OR-Tools CP-SAT &amp; Explainable AI
          </div>
          <h1 className="text-3xl sm:text-4xl font-extrabold text-white tracking-tight">
            Joint Course Timetabling &amp; Student Sectioning
          </h1>
          <p className="mt-2 text-slate-300 text-sm sm:text-base">
            Intelligent clash-free university scheduling with transparent conflict repair explanations
          </p>
        </div>

        {/* Role Portal Selector */}
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mb-6">
          {PORTALS.map((p) => {
            const Icon = p.icon;
            const active = selectedPortal.role === p.role;
            return (
              <button
                key={p.role}
                type="button"
                onClick={() => switchPortal(p)}
                className={`text-left p-4 rounded-2xl border transition-all ${
                  active
                    ? 'bg-white/15 border-indigo-400 shadow-lg shadow-indigo-500/20 scale-[1.01]'
                    : 'bg-white/5 border-white/10 hover:bg-white/10'
                }`}
              >
                <div className="flex items-center gap-3">
                  <div className={`p-2.5 rounded-xl bg-gradient-to-br ${p.accent} text-white`}>
                    <Icon className="w-5 h-5" />
                  </div>
                  <div>
                    <div className="font-bold text-white text-sm">{p.title}</div>
                    <div className="text-[11px] text-slate-300">Demo: {p.demoUser}</div>
                  </div>
                </div>
                <p className="mt-2 text-xs text-slate-300">{p.subtitle}</p>
              </button>
            );
          })}
        </div>

        {/* Auth Card */}
        <div className="max-w-md mx-auto bg-white rounded-2xl shadow-2xl overflow-hidden">
          <div className={`bg-gradient-to-r ${selectedPortal.accent} px-6 py-4 text-white flex items-center justify-between`}>
            <div>
              <h2 className="font-bold text-lg">{selectedPortal.title}</h2>
              <p className="text-xs text-white/80">
                {mode === 'login' ? 'Sign in to access your workspace' : `Register a new ${selectedPortal.role} account`}
              </p>
            </div>
            <Sparkles className="w-6 h-6 opacity-80" />
          </div>

          <form onSubmit={handleSubmit} className="p-6 space-y-4">
            {error && (
              <div className="p-3 rounded-lg bg-red-50 border border-red-200 text-red-700 text-xs font-medium">
                {error}
              </div>
            )}

            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Username</label>
              <div className="relative">
                <UserIcon className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
                <input
                  type="text"
                  required
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  className="w-full pl-9 pr-3 py-2 text-sm border border-slate-300 rounded-lg focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500 outline-none"
                  placeholder="Enter username"
                />
              </div>
            </div>

            {mode === 'register' && (
              <>
                <div>
                  <label className="block text-xs font-semibold text-slate-600 mb-1">Full Name</label>
                  <input
                    type="text"
                    required
                    value={fullName}
                    onChange={(e) => setFullName(e.target.value)}
                    className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
                    placeholder="e.g., Dr. Rohan Kulkarni"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-600 mb-1">Email</label>
                  <div className="relative">
                    <Mail className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
                    <input
                      type="email"
                      required
                      value={email}
                      onChange={(e) => setEmail(e.target.value)}
                      className="w-full pl-9 pr-3 py-2 text-sm border border-slate-300 rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
                      placeholder="name@univ.edu"
                    />
                  </div>
                </div>
                {selectedPortal.role !== 'ADMIN' && (
                  <div>
                    <label className="block text-xs font-semibold text-slate-600 mb-1">
                      {selectedPortal.role === 'FACULTY' ? 'Employee Code' : 'Roll Number'}
                    </label>
                    <input
                      type="text"
                      value={codeOrRoll}
                      onChange={(e) => setCodeOrRoll(e.target.value)}
                      className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
                      placeholder={selectedPortal.role === 'FACULTY' ? 'FAC-401' : '2024CSE099'}
                    />
                  </div>
                )}
              </>
            )}

            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Password</label>
              <div className="relative">
                <Lock className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
                <input
                  type="password"
                  required
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  className="w-full pl-9 pr-3 py-2 text-sm border border-slate-300 rounded-lg focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500 outline-none"
                  placeholder="••••••••"
                />
              </div>
              {mode === 'login' && (
                <p className="mt-1 text-[11px] text-slate-400">
                  Demo password prefilled: <code className="text-slate-600">Password@123</code>
                </p>
              )}
            </div>

            <button
              type="submit"
              disabled={loading}
              className="w-full py-2.5 px-4 rounded-lg bg-slate-900 hover:bg-slate-800 text-white font-semibold text-sm transition disabled:opacity-50"
            >
              {loading ? 'Authenticating...' : mode === 'login' ? `Sign In as ${selectedPortal.role}` : 'Create Account'}
            </button>

            <div className="text-center text-xs text-slate-500 pt-1">
              {mode === 'login' ? (
                <>
                  Need an account?{' '}
                  <button type="button" onClick={() => setMode('register')} className="text-indigo-600 font-semibold hover:underline">
                    Register here
                  </button>
                </>
              ) : (
                <>
                  Already registered?{' '}
                  <button type="button" onClick={() => setMode('login')} className="text-indigo-600 font-semibold hover:underline">
                    Back to Login
                  </button>
                </>
              )}
            </div>
          </form>
        </div>
      </div>
    </div>
  );
}
