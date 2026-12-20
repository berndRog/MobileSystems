#!/usr/bin/env pwsh
#requires -Version 7.0
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false

. (Join-Path $PSScriptRoot 'testReportHelpers.ps1')

$scriptExitCode = 0
try {
    $repoRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).ProviderPath
    Initialize-TestReports $repoRoot
    Initialize-CheckLog
    Write-CheckHeading 'Unit-Tests'
    $projects = @(Get-ChildItem -LiteralPath $repoRoot -Directory |
        Where-Object { $_.Name -cmatch '^A[0-9].*_.*$' } |
        Sort-Object -Property Name -CaseSensitive)
    $wrapperName = if ($IsWindows) { 'gradlew.bat' } else { 'gradlew' }
    $gradleWrapper = Join-Path $repoRoot $wrapperName
    if ($projects.Count -gt 0 -and -not (Test-Path -LiteralPath $gradleWrapper -PathType Leaf)) {
        throw "Gradle-Wrapper fehlt: $gradleWrapper"
    }
    Plan-TestModules 'unit' $projects

    $peopleDataProject = Find-PeopleDataProject $projects
    $sharedTested = $false
    foreach ($project in $projects) {
        if (-not $sharedTested) {
            $scriptExitCode = Invoke-TestTask 'unit' (Join-Path $repoRoot 'Shared') $project.FullName ':Shared:testDebugUnitTest'
            if ($scriptExitCode -ne 0) { break }
            $sharedTested = $true
        }
        if ($null -ne $peopleDataProject -and $project.FullName -ceq $peopleDataProject.FullName) {
            $scriptExitCode = Invoke-TestTask 'unit' (Join-Path $repoRoot 'PeopleData') $project.FullName ':PeopleData:testDebugUnitTest'
            if ($scriptExitCode -ne 0) { break }
        }
        $scriptExitCode = Invoke-TestTask 'unit' $project.FullName $project.FullName ':testDebugUnitTest'
        if ($scriptExitCode -ne 0) { break }
    }
}
catch {
    Write-CheckText $_.Exception.Message
    if ($scriptExitCode -eq 0) { $scriptExitCode = 1 }
}
exit $scriptExitCode
