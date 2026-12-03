
# ============================================================
# start-project.ps1
# Joint Course Timetabling - Full Stack Launcher
# Usage: .\start-project.ps1 [-SkipBuild] [-MySql]
# ============================================================

param(
    [switch]$SkipBuild,
    [switch]$MySql
)

$ErrorActionPreference = "Stop"
$ROOT = $PSScriptRoot

# ---- Colour helpers ----------------------------------------
function Write-Header($msg) {
    Write-Host "`n$('='*60)" -ForegroundColor Cyan
    Write-Host "  $msg" -ForegroundColor Cyan
    Write-Host $('='*60) -ForegroundColor Cyan
}

function Write-Ok($msg) {
    Write-Host "  [OK]  $msg" -ForegroundColor Green
}

function Write-Info($msg) {
    Write-Host "  [..] $msg" -ForegroundColor Yellow
}

function Write-Fail($msg) {
    Write-Host "  [!!]  $msg" -ForegroundColor Red
}

function Write-Step($msg) {
    Write-Host "`n--- $msg ---" -ForegroundColor Magenta
}

# ---- Header ------------------------------------------------
Write-Header "Joint Course Timetabling System - Startup"

Write-Host "  Project : $ROOT" -ForegroundColor White
Write-Host "  Profile : $(if ($MySql) { 'MySQL' } else { 'H2 (in-memory)' })" -ForegroundColor White
Write-Host "  Time    : $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')" -ForegroundColor White

# ---- Port conflict guard -----------------------------------
Write-Step "Checking for port conflicts"

$ports = @{
    8000 = "Python AI Service"
    8080 = "Spring Boot Backend"
    5173 = "React Frontend"
}

$conflicts = $false

foreach ($port in $ports.Keys) {
    $conn = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue

    if ($conn) {
        Write-Fail "Port $port already in use ($($ports[$port])). Run .\stop-project.ps1 first."
        $conflicts = $true
    }
}

if ($conflicts) {
    Write-Host "`n  Run: .\stop-project.ps1 then retry." -ForegroundColor Red
    exit 1
}

Write-Ok "All ports are free"

# ---- Prerequisite check ------------------------------------
Write-Step "Checking prerequisites"

# ---- Java detection (JDK 17+) -------------------------------
$javaExe = $null

# First priority: JAVA_HOME
if ($env:JAVA_HOME) {
    $candidate = Join-Path $env:JAVA_HOME "bin\java.exe"

    if (Test-Path $candidate) {
        $javaExe = $candidate
    }
}

# Second priority: Java available on PATH
if (-not $javaExe) {
    $javaCommand = Get-Command java -ErrorAction SilentlyContinue

    if ($javaCommand) {
        $javaExe = $javaCommand.Source
    }
}

# Verify Java executable
if (-not $javaExe -or -not (Test-Path $javaExe)) {
    Write-Fail "Java not found. Set JAVA_HOME to a valid JDK 17+ installation."
    exit 1
}

# Verify Java version command

# Verify Java version command
$javaOutput = & $env:ComSpec /d /c "`"$javaExe`" -version 2>&1"
$javaExitCode = $LASTEXITCODE

if ($javaExitCode -ne 0) {
    Write-Fail "Java executable found but could not run."
    exit 1
}

$javaVersionLine = $javaOutput | Select-String 'version' | Select-Object -First 1


# Verify JDK compiler
$javacExe = Join-Path (Split-Path $javaExe -Parent) "javac.exe"

if (-not (Test-Path $javacExe)) {
    Write-Fail "JDK compiler javac.exe not found. Install a full JDK."
    exit 1
}

$javacOutput = & $javacExe -version 2>&1

if ($LASTEXITCODE -ne 0) {
    Write-Fail "JDK compiler check failed."
    exit 1
}

Write-Ok "Java: $javaVersionLine"
Write-Ok "JDK Compiler: $javacOutput"
Write-Ok "Java executable: $javaExe"

# ---- Python virtual environment ----------------------------
$PYTHON = Join-Path $ROOT "ai-service\.venv\Scripts\python.exe"

if (-not (Test-Path $PYTHON)) {
    Write-Fail "Python venv not found at ai-service\.venv"
    Write-Info "Run: cd ai-service ; python -m venv .venv ; .venv\Scripts\pip install -r requirements.txt"
    exit 1
}

Write-Ok "Python venv: $PYTHON"

# ---- Spring Boot JAR ---------------------------------------
$JAR = Join-Path $ROOT "backend\target\timetable-backend-1.0.0.jar"

if (-not (Test-Path $JAR)) {

    if ($SkipBuild) {
        Write-Fail "JAR not found and -SkipBuild was set. Build first."
        exit 1
    }

    Write-Info "JAR not found - building now..."

    $mvn = Join-Path $ROOT "backend\.mvn\apache-maven-3.9.9\bin\mvn.cmd"

    if (-not (Test-Path $mvn)) {
        Write-Fail "Maven executable not found: $mvn"
        exit 1
    }

    Push-Location (Join-Path $ROOT "backend")

    try {
        & $mvn package -DskipTests

        if ($LASTEXITCODE -ne 0) {
            Write-Fail "Maven build failed."
            exit 1
        }
    }
    finally {
        Pop-Location
    }

    if (-not (Test-Path $JAR)) {
        Write-Fail "JAR was not generated. Check Maven errors above."
        exit 1
    }

    Write-Ok "JAR built successfully"
}
else {
    $jarSize = [math]::Round((Get-Item $JAR).Length / 1MB, 1)
    Write-Ok "JAR found: timetable-backend-1.0.0.jar ($jarSize MB)"
}

# ---- Node.js check -----------------------------------------
$nodeCommand = Get-Command node -ErrorAction SilentlyContinue

if (-not $nodeCommand) {
    Write-Fail "Node.js not found on PATH."
    exit 1
}

$nodeVer = & $nodeCommand.Source --version

if ($LASTEXITCODE -ne 0) {
    Write-Fail "Node.js could not run."
    exit 1
}

Write-Ok "Node: $nodeVer"

# ---- Frontend dependencies ---------------------------------
$nodeModules = Join-Path $ROOT "frontend\node_modules"

if (-not (Test-Path $nodeModules)) {

    Write-Info "node_modules missing - installing..."

    Push-Location (Join-Path $ROOT "frontend")

    try {
        npm install

        if ($LASTEXITCODE -ne 0) {
            Write-Fail "npm install failed."
            exit 1
        }
    }
    finally {
        Pop-Location
    }
}

Write-Ok "node_modules present"

# ---- Verify Vite -------------------------------------------
$vite = Join-Path $ROOT "frontend\node_modules\vite\bin\vite.js"

if (-not (Test-Path $vite)) {
    Write-Fail "Vite not found. Check frontend dependencies."
    exit 1
}

# ---- PID tracking file -------------------------------------
$PID_FILE = Join-Path $ROOT ".running_pids"

# ---- Start AI Service --------------------------------------
Write-Step "Starting Python AI Service (port 8000)"

$aiLog = Join-Path $ROOT "ai-service\uvicorn.log"

$aiProc = Start-Process powershell.exe `
    -ArgumentList "-NoProfile -Command `"Set-Location '$ROOT\ai-service'; .\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000 --reload 2>&1 | Tee-Object -FilePath '$aiLog'`"" `
    -PassThru -WindowStyle Minimized

Write-Ok "AI Service started (PID $($aiProc.Id)) - log: ai-service\uvicorn.log"

# ---- Wait for AI Service -----------------------------------
Write-Info "Waiting for AI service to be ready..."

$ready = $false

for ($i = 0; $i -lt 20; $i++) {

    Start-Sleep 1

    try {
        $r = Invoke-WebRequest `
            -Uri http://127.0.0.1:8000/health `
            -UseBasicParsing `
            -TimeoutSec 2

        if ($r.StatusCode -eq 200) {
            $ready = $true
            break
        }
    }
    catch {}

    Write-Host "  ." -NoNewline
}

Write-Host ""

if ($ready) {
    Write-Ok "AI Service is ready at http://127.0.0.1:8000"
}
else {
    Write-Fail "AI Service did not respond in 20s - check ai-service\uvicorn.log"
}

# ---- Start Spring Boot Backend -----------------------------
Write-Step "Starting Spring Boot Backend (port 8080)"

$profile = if ($MySql) { "" } else { "--spring.profiles.active=h2" }

$backendLog = Join-Path $ROOT "backend\spring-boot.log"

$javaMemoryOptions = @(
    "-Xms128m"
    "-Xmx512m"
    "-Xss512k"
    "-XX:ActiveProcessorCount=2"
    "-XX:CICompilerCount=2"
    "-XX:+UseSerialGC"
)

$backendCommand = "& '$javaExe' $($javaMemoryOptions -join ' ') -jar '$JAR' $profile --server.port=8080 --logging.level.root=WARN --logging.level.com.university=INFO 2>&1 | Tee-Object -FilePath '$backendLog'"

$backendProc = Start-Process powershell.exe `
    -ArgumentList "-NoProfile -Command `"$backendCommand`"" `
    -PassThru -WindowStyle Minimized

Write-Ok "Backend started (PID $($backendProc.Id)) - log: backend\spring-boot.log"

# ---- Wait for Backend --------------------------------------
Write-Info "Waiting for backend to be ready..."

$ready = $false

for ($i = 0; $i -lt 30; $i++) {

    Start-Sleep 1

    try {
        $r = Invoke-WebRequest `
            -Uri http://127.0.0.1:8080/api/auth/login `
            -Method POST `
            -Body '{"username":"admin","password":"Password@123"}' `
            -ContentType "application/json" `
            -UseBasicParsing `
            -TimeoutSec 2

        if ($r.StatusCode -eq 200) {
            $ready = $true
            break
        }
    }
    catch {}

    Write-Host "  ." -NoNewline
}

Write-Host ""

if ($ready) {
    Write-Ok "Backend is ready at http://127.0.0.1:8080"
}
else {
    Write-Fail "Backend did not respond in 30s - check backend\spring-boot.log"
}

# ---- Start React Frontend ----------------------------------
Write-Step "Starting React Frontend (port 5173)"

$frontendLog = Join-Path $ROOT "frontend\vite.log"

$frontendCommand = "Set-Location '$ROOT\frontend'; node '$vite' --port 5173 --host localhost 2>&1 | Tee-Object -FilePath '$frontendLog'"

$frontendProc = Start-Process powershell.exe `
    -ArgumentList "-NoProfile -Command `"$frontendCommand`"" `
    -PassThru -WindowStyle Minimized

Write-Ok "Frontend started (PID $($frontendProc.Id)) - log: frontend\vite.log"

# ---- Wait for Frontend -------------------------------------
Write-Info "Waiting for frontend to be ready..."

$ready = $false

for ($i = 0; $i -lt 15; $i++) {

    Start-Sleep 1

    try {
        $r = Invoke-WebRequest `
            -Uri http://localhost:5173 `
            -UseBasicParsing `
            -TimeoutSec 2

        if ($r.StatusCode -eq 200) {
            $ready = $true
            break
        }
    }
    catch {}

    Write-Host "  ." -NoNewline
}

Write-Host ""

if ($ready) {
    Write-Ok "Frontend is ready at http://localhost:5173"
}
else {
    Write-Fail "Frontend did not respond in 15s - check frontend\vite.log"
}

# ---- Save PIDs ---------------------------------------------
@{
    ai_pid       = $aiProc.Id
    backend_pid  = $backendProc.Id
    frontend_pid = $frontendProc.Id
    started_at   = (Get-Date -Format "yyyy-MM-dd HH:mm:ss")
} | ConvertTo-Json | Set-Content $PID_FILE

Write-Ok "PIDs saved to .running_pids"

# ---- Summary -----------------------------------------------
Write-Header "Startup Summary"

Write-Host ""
Write-Host "  Service          URL                        PID" -ForegroundColor White
Write-Host "  -------          ---                        ---" -ForegroundColor DarkGray

Write-Host ("  Python AI        http://127.0.0.1:8000       {0}" -f $aiProc.Id) -ForegroundColor Green
Write-Host ("  Spring Boot      http://127.0.0.1:8080       {0}" -f $backendProc.Id) -ForegroundColor Green
Write-Host ("  React Frontend   http://localhost:5173        {0}" -f $frontendProc.Id) -ForegroundColor Green

Write-Host ""
Write-Host "  Demo Credentials (password: Password@123)" -ForegroundColor Cyan
Write-Host "    Admin   : admin" -ForegroundColor White
Write-Host "    Faculty : prof.sharma, prof.nair, prof.verma, prof.iyer, prof.kapoor" -ForegroundColor White
Write-Host "    Student : stu.aarav, stu.priya, stu.rohan, stu.ananya, stu.vikram" -ForegroundColor White

Write-Host ""
Write-Host "  Open in browser : http://localhost:5173" -ForegroundColor Yellow
Write-Host "  API Docs (AI)   : http://127.0.0.1:8000/docs" -ForegroundColor Yellow

Write-Host ""
Write-Host "  To stop all services, run: .\stop-project.ps1" -ForegroundColor Magenta
Write-Host ""

