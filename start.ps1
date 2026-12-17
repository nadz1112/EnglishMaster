param(
    [int]$Port = 8080,
    [switch]$SeparateWindows,
    [switch]$CheckOnly
)

$ErrorActionPreference = "Stop"

$RootDir = $PSScriptRoot
$AiDir = Join-Path $RootDir "ai-service"
$JavaDir = Join-Path $RootDir "EngMaster"
$VenvPython = Join-Path $AiDir ".venv\Scripts\python.exe"
$AiScript = Join-Path $AiDir "app\server.py"
$Mvnw = Join-Path $JavaDir "mvnw.cmd"

function Get-JavaMajorVersion {
    param([string]$JdkHome)

    if ([string]::IsNullOrWhiteSpace($JdkHome)) { return 0 }
    $javaExe = Join-Path $JdkHome "bin\java.exe"
    if (-not (Test-Path $javaExe)) { return 0 }

    $releaseFile = Join-Path $JdkHome "release"
    if (Test-Path $releaseFile) {
        $match = Select-String -Path $releaseFile -Pattern 'JAVA_VERSION="(\d+)(?:\.(\d+))?' -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($match -and $match.Matches.Count -gt 0) {
            $first = [int]$match.Matches[0].Groups[1].Value
            if ($first -eq 1 -and $match.Matches[0].Groups[2].Success) {
                return [int]$match.Matches[0].Groups[2].Value
            }
            return $first
        }
    }

    $output = & cmd.exe /c "`"$javaExe`" -version 2>&1"
    foreach ($line in $output) {
        if ($line -match 'version "(\d+)(?:\.(\d+))?') {
            $first = [int]$matches[1]
            if ($first -eq 1 -and $matches[2]) {
                return [int]$matches[2]
            }
            return $first
        }
    }
    return 0
}

function Find-Jdk21OrNewer {
    $candidates = New-Object System.Collections.Generic.List[string]

    if ($env:JAVA_HOME) {
        $candidates.Add($env:JAVA_HOME)
    }

    $javaCmd = Get-Command java -ErrorAction SilentlyContinue
    if ($javaCmd -and $javaCmd.Source) {
        $binDir = Split-Path -Parent $javaCmd.Source
        $jdkParent = Split-Path -Parent $binDir
        $candidates.Add($jdkParent)
    }

    $patterns = @(
        (Join-Path $env:USERPROFILE ".jdks\ms-21*"),
        (Join-Path $env:USERPROFILE ".jdks\*21*"),
        (Join-Path $env:USERPROFILE ".jdks\*"),
        "C:\Program Files\Java\jdk-21*",
        "C:\Program Files\Java\jdk-22*",
        "C:\Program Files\Java\*",
        "C:\Program Files\Eclipse Adoptium\jdk-21*",
        "C:\Program Files\Eclipse Adoptium\*",
        "C:\Program Files\Microsoft\jdk-21*"
    )

    foreach ($pattern in $patterns) {
        $dirs = Get-ChildItem -Path $pattern -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending
        foreach ($d in $dirs) {
            $candidates.Add($d.FullName)
        }
    }

    $seen = @{}
    foreach ($cand in $candidates) {
        if ([string]::IsNullOrWhiteSpace($cand)) { continue }
        $norm = $cand.TrimEnd('\')
        if ($seen.ContainsKey($norm)) { continue }
        $seen[$norm] = $true

        $major = Get-JavaMajorVersion -JdkHome $norm
        if ($major -ge 21) {
            return @{
                Home  = $norm
                Major = $major
            }
        }
    }
    return $null
}

function Test-PortInUse {
    param([int]$TargetPort)
    $conn = Get-NetTCPConnection -LocalPort $TargetPort -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
    return $conn
}

function Wait-AiHealth {
    param(
        [string]$Url,
        [int]$TimeoutSeconds = 45,
        [System.Diagnostics.Process]$Process = $null
    )

    Add-Type -AssemblyName System.Net.Http
    $handler = New-Object System.Net.Http.HttpClientHandler
    $handler.UseProxy = $false
    $client = New-Object System.Net.Http.HttpClient($handler)
    $client.Timeout = [TimeSpan]::FromSeconds(3)

    try {
        $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
        while ((Get-Date) -lt $deadline) {
            if ($Process -and $Process.HasExited) {
                return $false
            }
            try {
                $resp = $client.GetAsync($Url).GetAwaiter().GetResult()
                if ([int]$resp.StatusCode -eq 200) {
                    return $true
                }
            } catch {
                # Keep polling until deadline
            }
            Start-Sleep -Milliseconds 500
        }
        return $false
    } finally {
        $client.Dispose()
        $handler.Dispose()
    }
}

Write-Host "=== EngMaster Unified Launcher ==="

# 1. Verify JDK 21+
$jdkInfo = Find-Jdk21OrNewer
if (-not $jdkInfo) {
    Write-Host "[ERROR] JDK 21 or newer was not found." -ForegroundColor Red
    Write-Host "        Install JDK 21+ or set JAVA_HOME before running start.ps1."
    exit 1
}
$env:JAVA_HOME = $jdkInfo.Home
$env:PATH = "$($jdkInfo.Home)\bin;$env:PATH"
Write-Host "[OK] JDK $($jdkInfo.Major): $($jdkInfo.Home)"

# 2. Verify AI virtual environment and entry scripts
if (-not (Test-Path $VenvPython)) {
    Write-Host "[ERROR] Python venv not found at: $VenvPython" -ForegroundColor Red
    Write-Host "        Create it with: cd ai-service ; python -m venv .venv ; .\.venv\Scripts\pip install -r requirements.txt"
    exit 1
}
if (-not (Test-Path $AiScript)) {
    Write-Host "[ERROR] AI server entrypoint not found at: $AiScript" -ForegroundColor Red
    exit 1
}
if (-not (Test-Path $Mvnw)) {
    Write-Host "[ERROR] Maven wrapper not found at: $Mvnw" -ForegroundColor Red
    exit 1
}
Write-Host "[OK] AI Python venv: $VenvPython"

# 3. Verify required ports are free
foreach ($p in @(5000, $Port)) {
    $busy = Test-PortInUse -TargetPort $p
    if ($busy) {
        Write-Host "[ERROR] Port $p is already in use by PID $($busy.OwningProcess)." -ForegroundColor Red
        exit 1
    }
}
Write-Host "[OK] Ports 5000 (AI) and $Port (Java) are free"

if ($CheckOnly) {
    Write-Host "[OK] Pre-flight check completed cleanly."
    exit 0
}

if ([string]::IsNullOrWhiteSpace($env:AI_SERVICE_KEY)) {
    $secretBytes = New-Object byte[] 32
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($secretBytes)
    $env:AI_SERVICE_KEY = ([System.BitConverter]::ToString($secretBytes) -replace '-', '').ToLowerInvariant()
}

# 4. Separate windows mode
if ($SeparateWindows) {
    Write-Host "[INFO] Starting AI service in a separate window..."
    $aiLaunchCmd = "`$env:AI_SERVICE_KEY = '$($env:AI_SERVICE_KEY)'; & '$VenvPython' '$AiScript'"
    Start-Process powershell.exe -WorkingDirectory $AiDir -ArgumentList @(
        "-NoExit",
        "-Command",
        $aiLaunchCmd
    ) | Out-Null

    Write-Host "[INFO] Waiting for AI service on http://127.0.0.1:5000/health ..."
    $ready = Wait-AiHealth -Url "http://127.0.0.1:5000/health" -TimeoutSeconds 45
    if (-not $ready) {
        Write-Host "[WARN] AI service did not respond within 45s; check the AI window for logs." -ForegroundColor Yellow
    } else {
        Write-Host "[OK] AI service is ready on http://127.0.0.1:5000"
    }

    Write-Host "[INFO] Starting Spring Boot on port $Port in a separate window..."
    $javaLaunchCmd = "`$env:JAVA_HOME = '$($jdkInfo.Home)'; `$env:PATH = '$($jdkInfo.Home)\bin;' + `$env:PATH; `$env:AI_SERVICE_KEY = '$($env:AI_SERVICE_KEY)'; & '$Mvnw' spring-boot:run '-Dspring-boot.run.arguments=--server.port=$Port'"
    Start-Process powershell.exe -WorkingDirectory $JavaDir -ArgumentList @(
        "-NoExit",
        "-Command",
        $javaLaunchCmd
    ) | Out-Null

    Write-Host "[OK] Launched both windows."
    Write-Host "     Web App : http://localhost:$Port"
    Write-Host "     AI API  : http://127.0.0.1:5000/health"
    exit 0
}

# 5. Single-terminal mode: Flask in background + Spring Boot in foreground
$aiStdout = Join-Path $env:TEMP "engmaster-ai-stdout.log"
$aiStderr = Join-Path $env:TEMP "engmaster-ai-stderr.log"

$flaskProc = $null
try {
    Write-Host "[INFO] Starting AI service (http://127.0.0.1:5000)..."
    $flaskProc = Start-Process -FilePath $VenvPython `
        -ArgumentList "`"$AiScript`"" `
        -WorkingDirectory $AiDir `
        -WindowStyle Hidden `
        -RedirectStandardOutput $aiStdout `
        -RedirectStandardError $aiStderr `
        -PassThru

    $aiReady = Wait-AiHealth -Url "http://127.0.0.1:5000/health" -TimeoutSeconds 45 -Process $flaskProc
    if (-not $aiReady) {
        Write-Host "[ERROR] AI service failed to become healthy within 45s." -ForegroundColor Red
        if (Test-Path $aiStderr) {
            Write-Host "--- AI stderr ---"
            Get-Content $aiStderr -Tail 30
        }
        if (Test-Path $aiStdout) {
            Write-Host "--- AI stdout ---"
            Get-Content $aiStdout -Tail 30
        }
        exit 1
    }
    Write-Host "[OK] AI service is ready (PID $($flaskProc.Id)): http://127.0.0.1:5000"

    Write-Host "[INFO] Starting Spring Boot on http://localhost:$Port (Press Ctrl+C to stop both)..."
    Push-Location $JavaDir
    try {
        & $Mvnw spring-boot:run "-Dspring-boot.run.arguments=--server.port=$Port"
        $mvnExit = $LASTEXITCODE
    } finally {
        Pop-Location
    }
    exit $mvnExit
} finally {
    if ($flaskProc -and -not $flaskProc.HasExited) {
        Write-Host "[INFO] Stopping AI service (PID $($flaskProc.Id))..."
        & taskkill.exe /PID $flaskProc.Id /T /F | Out-Null
    }
}
