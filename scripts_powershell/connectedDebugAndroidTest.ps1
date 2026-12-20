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
    Write-CheckHeading 'Android-Tests'
    $projects = @(Get-ChildItem -LiteralPath $repoRoot -Directory |
        Where-Object { $_.Name -cmatch '^A[0-9].*_.*$' } |
        Sort-Object -Property Name -CaseSensitive)
    $wrapperName = if ($IsWindows) { 'gradlew.bat' } else { 'gradlew' }
    $gradleWrapper = Join-Path $repoRoot $wrapperName
    if ($projects.Count -gt 0 -and -not (Test-Path -LiteralPath $gradleWrapper -PathType Leaf)) {
        throw "Gradle-Wrapper fehlt: $gradleWrapper"
    }
    Plan-TestModules 'android' $projects

    function Invoke-AndroidTests {
        param([string] $SourceDirectory, [string] $ProjectDirectory, [string] $Task)
        $name = Split-Path -Leaf $SourceDirectory
        $sourceRoot = Join-Path $SourceDirectory 'src/androidTest'
        $hasTests = $false
        if (Test-Path -LiteralPath $sourceRoot -PathType Container) {
            $testSource = Get-ChildItem -LiteralPath $sourceRoot -Recurse -File |
                Where-Object { $_.Extension -in '.kt', '.java' } |
                Select-Object -First 1
            $hasTests = $null -ne $testSource
        }
        if (-not $hasTests) {
            Start-CheckRow $name
            Write-CheckText 'NO-SOURCE (keine Android-Testquellen)'
            Write-TestEvent 'android' $name 'no-tests'
            return 0
        }
        # Preserve XML for explicit UP-TO-DATE/FROM-CACHE confirmation in Python.
        return (Invoke-TestTask 'android' $SourceDirectory $ProjectDirectory $Task)
    }

    $peopleDataProject = Find-PeopleDataProject $projects
    $sharedTested = $false
    foreach ($project in $projects) {
        if (-not $sharedTested) {
            $scriptExitCode = Invoke-AndroidTests (Join-Path $repoRoot 'Shared') $project.FullName ':Shared:connectedDebugAndroidTest'
            if ($scriptExitCode -ne 0) { break }
            $sharedTested = $true
        }
        if ($null -ne $peopleDataProject -and $project.FullName -ceq $peopleDataProject.FullName) {
            $scriptExitCode = Invoke-AndroidTests (Join-Path $repoRoot 'PeopleData') $project.FullName ':PeopleData:connectedDebugAndroidTest'
            if ($scriptExitCode -ne 0) { break }
        }
        $scriptExitCode = Invoke-AndroidTests $project.FullName $project.FullName ':connectedDebugAndroidTest'
        if ($scriptExitCode -ne 0) { break }
    }
}
catch {
    Write-CheckText $_.Exception.Message
    if ($scriptExitCode -eq 0) { $scriptExitCode = 1 }
}
exit $scriptExitCode
