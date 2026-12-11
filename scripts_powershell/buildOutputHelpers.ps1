# Presentation only: dot-sourcing defines functions, never starts a check.
function Initialize-CheckLog {
    if ([string]::IsNullOrEmpty($env:DEBUG_CHECKS_LOG_FILE)) {
        $directory = Join-Path $repoRoot 'logs'
        [void] [IO.Directory]::CreateDirectory($directory)
        $env:DEBUG_CHECKS_LOG_FILE = Join-Path $directory (
            'debug-checks-{0}-{1}.log' -f (Get-Date -Format 'yyyyMMdd-HHmmss'), [Guid]::NewGuid().ToString('N')
        )
        Write-CheckText ("Logdatei: {0}" -f $env:DEBUG_CHECKS_LOG_FILE)
    }
}

function Write-CheckText {
    param([string] $Text, [switch] $NoNewline)
    $ending = if ($NoNewline) { '' } else { [Environment]::NewLine }
    [Console]::Write($Text + $ending)
    if (-not [string]::IsNullOrEmpty($env:DEBUG_CHECKS_LOG_FILE)) {
        [IO.File]::AppendAllText($env:DEBUG_CHECKS_LOG_FILE, $Text + $ending, [Text.UTF8Encoding]::new($false))
    }
}

function Write-CheckHeading {
    param([string] $Label)
    Write-CheckText ("`n{0}`n{1}" -f $Label, ('-' * 56))
}

function Start-CheckRow {
    param([string] $Name)
    Write-CheckText ('{0,-36} ' -f $Name) -NoNewline
}

function Invoke-LoggedGradle {
    param([string] $ProjectDirectory, [string] $Task)
    $taskLog = [IO.Path]::GetTempFileName()
    $utf8 = [Text.UTF8Encoding]::new($false)
    # Stream stdout AND stderr into the full log, with no successful console replay.
    # No external command inside the consumer can overwrite Gradle's LASTEXITCODE.
    & $gradleWrapper '-p' $ProjectDirectory $Task '--console=plain' 2>&1 | ForEach-Object {
        $line = $_.ToString() + [Environment]::NewLine
        [IO.File]::AppendAllText($taskLog, $line, $utf8)
        [IO.File]::AppendAllText($env:DEBUG_CHECKS_LOG_FILE, $line, $utf8)
    }
    $code = $LASTEXITCODE
    return [PSCustomObject] @{ ExitCode = $code; TaskLog = $taskLog }
}

function Write-CheckFailure {
    param([string] $Kind, [string] $Name, [int] $Code, [string] $TaskLog)
    Write-CheckText ("FEHLER (Exit-Code {0})" -f $Code)
    Write-CheckText ("{0} fehlgeschlagen: {1}" -f $Kind, $Name)
    # The entire failed invocation preserves every compiler/test diagnostic.
    Get-Content -LiteralPath $TaskLog | ForEach-Object { [Console]::Error.WriteLine($_) }
    Write-CheckText ("Vollständige Logdatei: {0}" -f $env:DEBUG_CHECKS_LOG_FILE)
}
