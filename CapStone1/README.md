# Joint Course Timetabling and Student Sectioning with Explainable Conflict Repair

> **AI-powered university timetable management system** with role-based dashboards, CP-SAT constraint optimization, and explainable conflict repair.

---

## Table of Contents

1. [Project Overview](#project-overview)
2. [Required Software](#required-software)
3. [Project Structure](#project-structure)
4. [Quick Start (VS Code)](#quick-start-vs-code)
5. [Quick Start (PowerShell)](#quick-start-powershell)
6. [Manual Startup](#manual-startup)
7. [Service URLs](#service-urls)
8. [Demo Credentials](#demo-credentials)
9. [Technology Stack](#technology-stack)
10. [AI Engine](#ai-engine)
11. [Constraints](#constraints)
12. [Troubleshooting](#troubleshooting)

---

## Project Overview

This system solves the **NP-hard** university timetabling problem using Google OR-Tools CP-SAT solver. It performs:

- **Joint Course Timetabling + Student Sectioning** in a single CP-SAT model
- **Explainable Conflict Repair (XAI)** — every repair is explained in plain English
- **Hard constraint enforcement** — no student, faculty, or classroom clash ever reaches the final schedule
- **Soft constraint optimization** — minimizes idle time, balances workloads, respects preferences

Three role-based dashboards (Admin / Faculty / Student) are connected to real-time AI optimization.

---

## Required Software

| Software | Version | Purpose | Download |
|---|---|---|---|
| **Java JDK** | 17+ (25 tested) | Spring Boot backend | [adoptium.net](https://adoptium.net) |
| **Python** | 3.10+ | AI optimization engine | [python.org](https://www.python.org/downloads/) |
| **Node.js** | 18+ (22 tested) | React frontend | [nodejs.org](https://nodejs.org) |
| **VS Code** | Latest | IDE & task runner | [code.visualstudio.com](https://code.visualstudio.com) |
| **MySQL** | 8.0 _(optional)_ | Production database | [mysql.com](https://dev.mysql.com/downloads/) |

> **MySQL is optional** — the application works out of the box with an H2 in-memory database (all data is seeded automatically on startup).

---

## Project Structure

```
CapStone1/
├── .vscode/                     ← VS Code configuration
│   ├── tasks.json               ← Run tasks (Ctrl+Shift+B or Tasks menu)
│   ├── launch.json              ← Debug configurations
│   ├── extensions.json          ← Recommended extensions
│   └── settings.json            ← Workspace settings
│
├── ai-service/                  ← Python FastAPI + OR-Tools AI engine
│   ├── app/
│   │   ├── main.py              ← FastAPI endpoints (/health /optimize /repair)
│   │   ├── solver.py            ← CP-SAT timetabling + sectioning solver
│   │   ├── explainer.py         ← XAI conflict detection & repair engine
│   │   └── models.py            ← Pydantic schemas
│   ├── tests/test_optimizer.py  ← 4 unit tests (all pass)
│   ├── .venv/                   ← Python virtual environment
│   └── requirements.txt
│
├── backend/                     ← Java Spring Boot REST API
│   ├── src/main/java/com/university/timetable/
│   │   ├── controller/          ← Auth, Admin, Faculty, Student, Timetable
│   │   ├── entity/              ← 16 JPA entities
│   │   ├── repository/          ← 11 Spring Data JPA repositories
│   │   ├── service/             ← TimetableOptimizationService
│   │   ├── config/              ← JWT security, DataInitializer, CORS
│   │   └── dto/                 ← Request/response DTOs
│   ├── target/
│   │   └── timetable-backend-1.0.0.jar  ← Pre-built fat JAR (55 MB)
│   └── pom.xml
│
├── frontend/                    ← React + Vite + Tailwind CSS
│   ├── src/
│   │   ├── components/
│   │   │   ├── LoginPage.jsx        ← 3-portal login with role selector
│   │   │   ├── AdminDashboard.jsx   ← AI generation, before/after, analytics
│   │   │   ├── FacultyDashboard.jsx ← Availability grid, schedule view
│   │   │   └── StudentDashboard.jsx ← Section view, notifications, export
│   │   ├── App.jsx
│   │   ├── api.js               ← Axios with JWT interceptors
│   │   └── utils/exportTimetable.js  ← PDF + Excel export
│   └── dist/                    ← Pre-built production bundle
│
├── database/
│   ├── schema.sql               ← MySQL 8.0 schema (15 tables)
│   └── seed.sql                 ← Realistic seed data
│
├── start-project.ps1            ← One-command full stack launcher
└── stop-project.ps1             ← Graceful service stopper
```

---

## Quick Start (VS Code)

### Step 1: Open the Project

```
File → Open Folder → C:\Users\sreeh\Desktop\CapStone1
```

### Step 2: Install Recommended Extensions

When VS Code prompts **"Install recommended extensions?"**, click **Install All**.  
Or open `Extensions` sidebar → search `@recommended` → install all.

**Key extensions:**
- Extension Pack for Java (`vscjava.vscode-java-pack`)
- Python (`ms-python.python`)
- Debugpy (`ms-python.debugpy`)
- Tailwind CSS IntelliSense (`bradlc.vscode-tailwindcss`)
- ESLint + Prettier

### Step 3: Run the Complete Project

**Option A — Keyboard shortcut:**
```
Ctrl + Shift + B   (runs the default build task: "Run Complete Project")
```

**Option B — Task menu:**
```
Ctrl + Shift + P → "Tasks: Run Task" → "Run Complete Project"
```

**Option C — Terminal inside VS Code:**
```powershell
.\start-project.ps1
```

### Step 4: Open in Browser

```
http://localhost:5173
```

### Step 5: Stop All Services

```
Ctrl + Shift + P → "Tasks: Run Task" → "Stop All Services"
```
or
```powershell
.\stop-project.ps1
```

---

## Quick Start (PowerShell)

Open PowerShell in the project folder and run:

```powershell
# Allow script execution (one-time setup)
Set-ExecutionPolicy -ExecutionPolicy RemoteSigned -Scope CurrentUser

# Start everything
.\start-project.ps1

# Stop everything
.\stop-project.ps1
```

**Options:**
```powershell
.\start-project.ps1 -SkipBuild   # Don't rebuild JAR even if missing
.\start-project.ps1 -MySql       # Use MySQL instead of H2 (requires MySQL running)
```

---

## Manual Startup

If you prefer starting services individually:

### Terminal 1 — Python AI Service

```powershell
cd C:\Users\sreeh\Desktop\CapStone1\ai-service
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000 --reload
```

### Terminal 2 — Spring Boot Backend

```powershell
cd C:\Users\sreeh\Desktop\CapStone1\backend

# H2 (no MySQL needed — recommended for local dev):
java -jar target\timetable-backend-1.0.0.jar --spring.profiles.active=h2 --server.port=8080

# MySQL (requires MySQL running and schema imported):
java -jar target\timetable-backend-1.0.0.jar --server.port=8080
```

### Terminal 3 — React Frontend

```powershell
cd C:\Users\sreeh\Desktop\CapStone1\frontend
node node_modules\.bin\vite --port 5173 --host localhost
```

### Rebuild JAR (if needed)

```powershell
cd C:\Users\sreeh\Desktop\CapStone1\backend
.mvn\apache-maven-3.9.9\bin\mvn.cmd package -DskipTests
```

---

## Service URLs

| Service | URL | Description |
|---|---|---|
| React Frontend | http://localhost:5173 | Main web application |
| Spring Boot API | http://localhost:8080 | REST API (JWT auth) |
| Python AI Service | http://127.0.0.1:8000 | OR-Tools CP-SAT engine |
| AI Swagger Docs | http://127.0.0.1:8000/docs | Interactive API docs |
| H2 Console | http://localhost:8080/h2-console | Database browser (H2 mode) |

---

## Demo Credentials

**Password for all accounts: `Password@123`**

| Role | Username | Notes |
|---|---|---|
| **Admin** | `admin` | Full system access |
| Faculty | `prof.sharma` | Dr. Priya Sharma — AI dept |
| Faculty | `prof.nair` | Dr. Ravi Nair — Math dept |
| Faculty | `prof.verma` | Dr. Sunita Verma — Physics dept |
| Faculty | `prof.iyer` | Dr. Ramesh Iyer — CS dept |
| Faculty | `prof.kapoor` | Dr. Anjali Kapoor — CS dept |
| Student | `stu.aarav` | Aarav Patel — CS student |
| Student | `stu.priya` | Priya Singh |
| Student | `stu.rohan` | Rohan Sharma |
| Student | `stu.ananya` | Ananya Gupta |
| Student | `stu.vikram` | Vikram Reddy |
| Student | `stu.meera` | Meera Joshi |
| Student | `stu.arjun` | Arjun Nair |
| Student | `stu.kavya` | Kavya Patel — ⚠️ missing CS101 prereq (demonstrates XAI detection) |

---

## Technology Stack

| Layer | Technology |
|---|---|
| **Frontend** | React 18, Vite, Tailwind CSS, Chart.js, jsPDF, xlsx, Lucide icons |
| **Backend** | Java 17+ Spring Boot 3.3.5, Spring Security, JWT (HS512), Spring Data JPA |
| **AI Engine** | Python 3.10+, FastAPI, Google OR-Tools CP-SAT 9.11, Pydantic |
| **Database** | H2 (dev) / MySQL 8.0 (production) |
| **Build** | Apache Maven 3.9.9 (embedded), npm/Vite |

---

## AI Engine

The CP-SAT solver creates three sets of boolean decision variables:

- **`x[section, occurrence, start_slot, room]`** — timetabling variables
- **`y[student, section]`** — student sectioning variables  
- **`z[student, slot]`** — derived clash-detection variables

### Hard Constraints (never violated)
- No student attends two classes at the same time
- No faculty teaches two classes at the same time
- No classroom hosts two classes at the same time
- Classroom capacity ≥ section enrollment
- Faculty available during assigned slots
- Required weekly teaching hours met
- Students only assigned to sections of their registered courses

### Soft Constraints (minimized)
- Faculty preference slot violations
- Consecutive class load
- Student idle time between classes
- Faculty teaching hour imbalance

### XAI Conflict Repair
Every repair generates a human-readable explanation:
> *"CS301 (Section A) was moved from MON 09:00–10:00 to WED 11:00–12:00 (MW-105) because Dr. Sharma had a teaching clash with MA201 on MON 09:00. Alternative slot WED 11:00 was available, room capacity 45 ≥ 32 enrolled students."*

---

## Troubleshooting

### Services Won't Start

**Port already in use:**
```powershell
.\stop-project.ps1          # Stop project services
# Or manually:
netstat -ano | findstr :8000
netstat -ano | findstr :8080
netstat -ano | findstr :5173
taskkill /PID <pid> /F
```

**JAR missing:**
```powershell
cd backend
.mvn\apache-maven-3.9.9\bin\mvn.cmd package -DskipTests
```

**Python venv missing:**
```powershell
cd ai-service
python -m venv .venv
.venv\Scripts\pip install -r requirements.txt
```

**node_modules missing:**
```powershell
cd frontend
npm install
```

### Backend Startup Issues

**Check the log:**
```powershell
Get-Content backend\spring-boot.log -Tail 50
```

**MySQL connection refused:**  
Use H2 profile — add `--spring.profiles.active=h2` to the java command.

**"Generated security password" in logs:**  
Normal — this is a Spring Boot dev warning. JWT auth works correctly.

### AI Service Issues

**Check the log:**
```powershell
Get-Content ai-service\uvicorn.log -Tail 50
```

**OR-Tools import error:**
```powershell
cd ai-service
.venv\Scripts\pip install ortools==9.11.4210
```

### Frontend Issues

**Blank page / API errors:**  
Ensure backend is running on port 8080 before opening the frontend.  
The Vite dev server proxies `/api` → `http://localhost:8080`.

**Build errors:**
```powershell
cd frontend
node node_modules\.bin\vite build
```

### VS Code Tasks Not Appearing

1. Ensure the project root is the **workspace folder** (not a subfolder)
2. Close and reopen VS Code
3. Run `Ctrl + Shift + P → Developer: Reload Window`

### Running AI Tests

```powershell
cd ai-service
.venv\Scripts\python.exe -m pytest tests/ -v
# Expected: 4 passed
```

---

## MySQL Setup (Production)

```sql
-- Create database
CREATE DATABASE timetable_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'timetable_user'@'localhost' IDENTIFIED BY 'TimetablePass@123';
GRANT ALL PRIVILEGES ON timetable_db.* TO 'timetable_user'@'localhost';
FLUSH PRIVILEGES;

-- Import schema and seed data
USE timetable_db;
SOURCE database/schema.sql;
SOURCE database/seed.sql;
```

Then start the backend without the H2 profile:
```powershell
java -jar backend\target\timetable-backend-1.0.0.jar --server.port=8080
```

---

## VS Code Debug Configurations

| Config | Description |
|---|---|
| **Debug Spring Boot (H2)** | Attach debugger to backend with H2 |
| **Debug Spring Boot (MySQL)** | Attach debugger with MySQL profile |
| **Debug Python AI Service** | Python debugger with hot-reload |
| **Full Stack Debug** | Debug AI + Backend simultaneously |

Access via `Run → Start Debugging` or `F5`.

---

*Built with ❤️ using Google OR-Tools CP-SAT · Spring Boot 3 · React 18 · FastAPI*
