#!/usr/bin/env pwsh
#requires -Version 7.0
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false

function Remove-Caches([string] $Directory) {
    foreach ($child in Get-ChildItem -LiteralPath $Directory -Force -Directory) {
        if (($child.Attributes -band [IO.FileAttributes]::ReparsePoint) -or
            $child.Name -ceq 'App_Data' -or $child.Name -clike '*.db') {
            continue
        }
        if ($child.Name -cnotin @('build', '.gradle', '.kotlin')) {
            Remove-Caches $child.FullName
            continue
        }
        # Datenbanken und App_Data können auch innerhalb eines Cache-Ordners liegen.
        $protected = Get-ChildItem -LiteralPath $child.FullName -Force -Recurse |
            Where-Object { $_.Name -ceq 'App_Data' -or $_.Name -clike '*.db' } |
            Select-Object -First 1
        if ($null -ne $protected) {
            $relative = [IO.Path]::GetRelativePath($repoRoot, $child.FullName)
            [Console]::Error.WriteLine("Cache mit geschützten Daten übersprungen: ./$relative")
        } else {
            [IO.Directory]::Delete($child.FullName, $true)
        }
    }
}

$repoRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).ProviderPath
# Voller Pfad: PowerShell sucht Programme nicht im aktuellen Ordner.
$wrapper = Join-Path $repoRoot $(if ($IsWindows) { 'gradlew.bat' } else { 'gradlew' })
Push-Location -LiteralPath $repoRoot
try {
    & $wrapper --stop
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
    Remove-Caches $repoRoot
}
finally {
    Pop-Location
}
