# Shared report protocol only. Python owns outcome/XML validation and counting.
# Dot-sourcing defines functions; it never starts a run.
. (Join-Path $PSScriptRoot 'buildOutputHelpers.ps1')

function Initialize-TestReports {
    param([string] $Repository)
    $script:ReportsTool = Join-Path $Repository 'scripts/debugTestsReport.py'
    if (-not (Test-Path -LiteralPath $script:ReportsTool -PathType Leaf)) {
        throw "Testauswertung fehlt: $script:ReportsTool"
    }
    $script:ReportPython = $null
    foreach ($name in @('python3', 'python')) {
        $command = Get-Command $name -CommandType Application -ErrorAction SilentlyContinue
        if ($null -ne $command) {
            $versionOutput = @(& $command.Source '-c' 'import sys; sys.exit(0 if sys.version_info.major == 3 else 1)' 2>&1)
            if ($LASTEXITCODE -eq 0) {
                $script:ReportPython = $command.Source
                break
            }
        }
    }
    if ($null -eq $script:ReportPython) {
        throw 'Python 3 wird zur Testauswertung benötigt; python3 oder python im PATH bereitstellen.'
    }
}

function Invoke-ReportCommand {
    param([string[]] $ReportArguments)
    $previousEncoding = $env:PYTHONIOENCODING
    try {
        # Keep report text UTF-8 even when Windows Python uses a legacy code page.
        $env:PYTHONIOENCODING = 'utf-8'
        $output = @(& $script:ReportPython $script:ReportsTool @ReportArguments 2>&1)
        $code = $LASTEXITCODE
    }
    finally { $env:PYTHONIOENCODING = $previousEncoding }
    return [PSCustomObject] @{
        ExitCode = $code
        Lines = [string[]] @($output | ForEach-Object { $_.ToString() })
    }
}

function Assert-ReportCommand {
    param([string[]] $ReportArguments)
    $result = Invoke-ReportCommand $ReportArguments
    foreach ($line in $result.Lines) { Write-CheckText $line }
    if ($result.ExitCode -ne 0) {
        throw "Testprotokoll fehlgeschlagen (Exit-Code $($result.ExitCode))."
    }
}

function Find-PeopleDataProject {
    param([object[]] $Projects)
    foreach ($project in $Projects) {
        $settings = Join-Path $project.FullName 'settings.gradle.kts'
        if ((Test-Path -LiteralPath $settings -PathType Leaf) -and
            (Select-String -LiteralPath $settings -CaseSensitive -Pattern '^\s*include\([^)]*":PeopleData"' -Quiet)) {
            return $project
        }
    }
}

function Plan-TestModules {
    param([string] $Kind, [object[]] $Projects)
    if (-not [string]::IsNullOrEmpty($env:DEBUG_CHECKS_REPORT_DIR)) {
        $modules = @('Shared')
        if ($null -ne (Find-PeopleDataProject $Projects)) { $modules += 'PeopleData' }
        $modules += @($Projects | ForEach-Object { $_.Name })
        Assert-ReportCommand (@('plan', $env:DEBUG_CHECKS_REPORT_DIR, $Kind) + $modules)
    }
}

function Write-TestEvent {
    param([string] $Kind, [string] $Name, [string] $State, [string] $Code = '')
    if (-not [string]::IsNullOrEmpty($env:DEBUG_CHECKS_REPORT_DIR)) {
        $arguments = @('event', $env:DEBUG_CHECKS_REPORT_DIR, $Kind, $Name, $State)
        if ($Code -ne '') { $arguments += $Code }
        Assert-ReportCommand $arguments
    }
}

function Save-ValidationOutput {
    param([object] $Result, [string] $Path)
    [IO.File]::WriteAllLines($Path, $Result.Lines, [Text.UTF8Encoding]::new($false))
    if ($Result.ExitCode -ne 0) {
        # Validation output is new; Gradle's transcript was logged already.
        [IO.File]::AppendAllLines($env:DEBUG_CHECKS_LOG_FILE, $Result.Lines, [Text.UTF8Encoding]::new($false))
    }
}

function Invoke-TestTask {
    param([string] $Kind, [string] $SourceDirectory, [string] $ProjectDirectory, [string] $Task)
    $name = Split-Path -Leaf $SourceDirectory
    $label = if ($Kind -eq 'unit') { 'Unit-Tests' } else { 'Android-Tests' }
    Start-CheckRow $name
    Write-TestEvent $Kind $name 'running'
    $retained = -not [string]::IsNullOrEmpty($env:DEBUG_CHECKS_REPORT_DIR)
    $directory = if ($retained) { $env:DEBUG_CHECKS_REPORT_DIR } else {
        Join-Path ([IO.Path]::GetTempPath()) ('debug-reports-' + [Guid]::NewGuid().ToString('N'))
    }
    [void] [IO.Directory]::CreateDirectory($directory)
    $baseline = Join-Path $directory "$Kind-$name-before.json"
    $validationLog = Join-Path $directory "$Kind-$name-validation.log"
    $taskLog = $null
    try {
        $prepared = Invoke-ReportCommand @('prepare', $directory, $Kind, $SourceDirectory, $baseline)
        Save-ValidationOutput $prepared $validationLog
        if ($prepared.ExitCode -ne 0) {
            Write-CheckFailure "$label (Berichtsvorbereitung)" $name $prepared.ExitCode $validationLog
            return $prepared.ExitCode
        }

        $execution = Invoke-LoggedGradle $ProjectDirectory $Task
        $taskLog = $execution.TaskLog
        if ($execution.ExitCode -ne 0) {
            # A journal/logging error must not replace the original Gradle code.
            try { Write-TestEvent $Kind $name 'failed' ([string] $execution.ExitCode) }
            catch { Write-CheckText $_.Exception.Message }
            Write-CheckFailure $label $name $execution.ExitCode $taskLog
            return $execution.ExitCode
        }

        $finished = Invoke-ReportCommand @('finish', $directory, $Kind, $name, $SourceDirectory, $Task, $taskLog, $baseline)
        Save-ValidationOutput $finished $validationLog
        if ($finished.ExitCode -ne 0) {
            Write-CheckFailure "$label (Testbericht)" $name $finished.ExitCode $validationLog
        }
        elseif (Select-String -LiteralPath $taskLog -SimpleMatch "> Task $Task NO-SOURCE" -Quiet) {
            Write-CheckText 'NO-SOURCE'
        }
        else { Write-CheckText 'OK' }
        return $finished.ExitCode
    }
    finally {
        if ($null -ne $taskLog) {
            if ($retained) {
                Move-Item -LiteralPath $taskLog -Destination (Join-Path $directory "$Kind-$name.log") -Force
            }
            else { Remove-Item -LiteralPath $taskLog -ErrorAction SilentlyContinue }
        }
        if (-not $retained) {
            Remove-Item -LiteralPath $directory -Recurse -Force -ErrorAction SilentlyContinue
        }
    }
}
