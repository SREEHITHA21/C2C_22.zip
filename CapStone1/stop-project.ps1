# ============================================================
#  stop-project.ps1
#  Joint Course Timetabling - Graceful Service Stopper
#  Usage: .\stop-project.ps1
# ============================================================

$ErrorActionPreference = "SilentlyContinue"
$ROOT = $PSScriptRoot

function Write-Ok($msg)   { Write-Host "  [OK]  $msg" -ForegroundColor Green }
function Write-Info($msg) { Write-Host "  [..] $msg" -ForegroundColor Yellow }
function Write-Fail($msg) { Write-Host "  [!!]  $msg" -ForegroundColor Red }

Write-Host "`n$('='*60)" -ForegroundColor Cyan
Write-Host "  Stopping Joint Course Timetabling Services" -ForegroundColor Cyan
Write-Host $('='*60) -ForegroundColor Cyan
Write-Host ""

$stopped = 0

# ---- Stop via saved PIDs first (if start-project.ps1 was used) -----------
$PID_FILE = Join-Path $ROOT ".running_pids"
if (Test-Path $PID_FILE) {
    Write-Info "Reading PIDs from .running_pids..."
    $pids = Get-Content $PID_FILE | ConvertFrom-Json
    foreach ($prop in @("ai_pid","backend_pid","frontend_pid")) {
        $pid_val = $pids.$prop
        if ($pid_val) {
            $proc = Get-Process -Id $pid_val -ErrorAction SilentlyContinue
            if ($proc) {
                # Also kill children (spawned powershell windows)
                Get-Process | Where-Object { $_.Parent.Id -eq $pid_val } | Stop-Process -Force -ErrorAction SilentlyContinue
                Stop-Process -Id $pid_val -Force -ErrorAction SilentlyContinue
                Write-Ok "Stopped PID $pid_val ($($proc.ProcessName))"
                $stopped++
            }
        }
    }
    Remove-Item $PID_FILE -Force -ErrorAction SilentlyContinue
    Write-Ok "Removed .running_pids"
}

# ---- Port-based fallback: kill anything on project ports -----------------
Write-Info "Checking ports 8000, 8080, 5173 for remaining processes..."

@(8000, 8080, 5173) | ForEach-Object {
    $port = $_
    $conns = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    foreach ($conn in $conns) {
        $p = Get-Process -Id $conn.OwningProcess -ErrorAction SilentlyContinue
        if ($p) {
            # Only kill if it looks like our project processes
            $safeNames = @("python","java","node","powershell","pwsh")
            if ($safeNames -contains $p.ProcessName.ToLower()) {
                Stop-Process -Id $p.Id -Force -ErrorAction SilentlyContinue
                Write-Ok "Killed port-$port process: $($p.ProcessName) (PID $($p.Id))"
                $stopped++
            } else {
                Write-Fail "Port $port is held by '$($p.ProcessName)' (PID $($p.Id)) — skipping (not a project process)"
            }
        }
    }
}

# ---- Kill orphaned uvicorn / vite child processes -----------------------
@("uvicorn","vite") | ForEach-Object {
    Get-Process -Name $_ -ErrorAction SilentlyContinue | ForEach-Object {
        Stop-Process -Id $_.Id -Force -ErrorAction SilentlyContinue
        Write-Ok "Killed orphan: $($_.ProcessName) (PID $($_.Id))"
        $stopped++
    }
}

# ---- Summary -----------------------------------------------------------
Write-Host ""
if ($stopped -gt 0) {
    Write-Host "  $stopped process(es) stopped." -ForegroundColor Green
} else {
    Write-Host "  No project processes were running." -ForegroundColor Yellow
}
Write-Host ""
Write-Host "  To restart:  .\start-project.ps1" -ForegroundColor Cyan
Write-Host ""
