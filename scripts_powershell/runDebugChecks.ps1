#!/usr/bin/env pwsh
#requires -Version 7.0
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false

. (Join-Path $PSScriptRoot 'testReportHelpers.ps1')

$scriptExitCode = 0
$logFile = $null
$stopwatch = $null
$previousLogFile = $env:DEBUG_CHECKS_LOG_FILE
$previousReportDirectory = $env:DEBUG_CHECKS_REPORT_DIR
try {
    $repoRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).ProviderPath
    # A global .NET tool is hosted by dotnet; resolve the pwsh launcher itself.
    try {
        $shellExecutable = (Get-Command pwsh -CommandType Application -ErrorAction Stop).Source
    }
    catch {
        throw "PowerShell 7: 'pwsh' wurde im PATH nicht gefunden. Das Installations- bzw. .NET-Tool-Verzeichnis zum PATH hinzufügen und erneut starten."
    }
    Initialize-TestReports $repoRoot
    $scripts = @('assembleDebug.ps1', 'testDebugUnitTest.ps1', 'connectedDebugAndroidTest.ps1')
    $durations = @($null, $null, $null)
    $statuses = @('Nicht ausgeführt', 'Nicht ausgeführt', 'Nicht ausgeführt')
    foreach ($scriptName in ($scripts + @('buildOutputHelpers.ps1', 'testReportHelpers.ps1'))) {
        $path = Join-Path $PSScriptRoot $scriptName
        if (-not (Test-Path -LiteralPath $path -PathType Leaf)) {
            throw "Skript fehlt oder ist nicht lesbar: $path"
        }
        $stream = [IO.File]::OpenRead($path)
        $stream.Dispose()
    }

    $logDirectory = Join-Path $repoRoot 'logs'
    $runDirectory = Join-Path $logDirectory (
        'debug-checks-{0}-{1}' -f (Get-Date -Format 'yyyyMMdd-HHmmss'), [Guid]::NewGuid().ToString('N')
    )
    [void] [IO.Directory]::CreateDirectory($runDirectory)
    $logFile = "$runDirectory.log"
    $env:DEBUG_CHECKS_LOG_FILE = $logFile
    $env:DEBUG_CHECKS_REPORT_DIR = $runDirectory
    $startedAt = Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz'

    function Format-Duration {
        param([long] $Seconds)
        return ('{0:00}:{1:00}:{2:00}' -f
            [long][Math]::Floor($Seconds / 3600),
            [long][Math]::Floor(($Seconds % 3600) / 60), ($Seconds % 60))
    }

    $stopwatch = [Diagnostics.Stopwatch]::StartNew()
    $projects = @(Get-ChildItem -LiteralPath $repoRoot -Directory |
        Where-Object { $_.Name -cmatch '^A[0-9].*_.*$' } |
        Sort-Object -Property Name -CaseSensitive)
    # Plan both phases before any build: unstarted projects remain visible.
    Plan-TestModules 'unit' $projects
    Plan-TestModules 'android' $projects

    for ($i = 0; $i -lt $scripts.Count; $i++) {
        Write-CheckText ''
        Write-CheckText ("Starte: {0}" -f $scripts[$i])
        $stepStarted = [long][Math]::Floor($stopwatch.Elapsed.TotalSeconds)
        $statuses[$i] = 'ABGEBROCHEN (Exit-Code 130)'
        $scriptExitCode = 130
        try {
            & $shellExecutable '-NoProfile' '-NonInteractive' '-File' (Join-Path $PSScriptRoot $scripts[$i])
            $scriptExitCode = $LASTEXITCODE
            if ($scriptExitCode -ne 0) {
                $statuses[$i] = if ($scriptExitCode -in 130, 143) {
                    "ABGEBROCHEN (Exit-Code $scriptExitCode)"
                } else { "FEHLER (Exit-Code $scriptExitCode)" }
                break
            }
            $statuses[$i] = 'OK'
        }
        finally {
            $durations[$i] = [long][Math]::Floor($stopwatch.Elapsed.TotalSeconds) - $stepStarted
        }
    }
}
catch [System.Management.Automation.PipelineStoppedException] {
    $scriptExitCode = 130
}
catch {
    [Console]::Error.WriteLine($_.Exception.Message)
    if ($scriptExitCode -eq 0) { $scriptExitCode = 1 }
}
finally {
    if ($null -ne $logFile -and $null -ne $stopwatch) {
        $stopwatch.Stop()
        Write-CheckText ''
        Write-CheckText 'Zeitprotokoll (HH:MM:SS)'
        Write-CheckText ("Start: {0}" -f $startedAt)
        Write-CheckText ("Ende:  {0}" -f (Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz'))
        Write-CheckText ''
        Write-CheckText ('{0,-32} {1,-10} {2}' -f 'Skript', 'Dauer', 'Status')
        Write-CheckText ('-' * 56)
        for ($i = 0; $i -lt $scripts.Count; $i++) {
            if ($null -ne $durations[$i]) {
                Write-CheckText ('{0,-32} {1}  {2}' -f
                    $scripts[$i], (Format-Duration $durations[$i]), $statuses[$i])
            }
            else {
                Write-CheckText ('{0,-32} --:--:--  Nicht ausgeführt' -f $scripts[$i])
            }
        }
        Write-CheckText ('{0,-32} {1}' -f 'Gesamt',
            (Format-Duration ([long][Math]::Floor($stopwatch.Elapsed.TotalSeconds))))

        # One shared Python implementation determines completeness and counts.
        # Never replace an existing Gradle/interrupt code with a reporting error.
        try {
            $summary = Invoke-ReportCommand @('summary', $runDirectory, [string]$scriptExitCode)
            [IO.File]::WriteAllLines((Join-Path $runDirectory 'summary.txt'),
                $summary.Lines, [Text.UTF8Encoding]::new($false))
            foreach ($line in $summary.Lines) { Write-CheckText $line }
            if ($summary.ExitCode -ne 0) {
                Write-CheckText 'Teststatistik ist unvollständig oder nicht verfügbar.'
                if ($scriptExitCode -eq 0) { $scriptExitCode = 1 }
            }
        }
        catch {
            Write-CheckText 'Teststatistik konnte nicht ermittelt werden.'
            Write-CheckText $_.Exception.Message
            if ($scriptExitCode -eq 0) { $scriptExitCode = 1 }
        }
        Write-CheckText ''
        Write-CheckText ("Exit-Code: {0}" -f $scriptExitCode)
        Write-CheckText ("Logdatei: {0}" -f $logFile)
        Write-CheckText ("Testberichte: {0}" -f $runDirectory)
    }
    $env:DEBUG_CHECKS_LOG_FILE = $previousLogFile
    $env:DEBUG_CHECKS_REPORT_DIR = $previousReportDirectory
    # Ctrl+C can skip statements after finally; set the actual process code here.
    exit $scriptExitCode
}
