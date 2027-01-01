#!/usr/bin/env pwsh
#requires -Version 7.0
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false

function Show-Usage {
    @(
        'Aufruf: pwsh -NoProfile -File scripts_powershell/createStandAlone.ps1 PROJEKT [-Destination ZIELORDNER]'
        'Beispiel: pwsh -NoProfile -File scripts_powershell/createStandAlone.ps1 A5_01_PeopleRoom3'
        'Standardziel: ein gleichnamiger Ordner neben MobileSystems.'
        'Relative Ziele beziehen sich auf das aktuelle Arbeitsverzeichnis.'
        'Der Ziel-Elternordner muss existieren und außerhalb von MobileSystems liegen.'
        'Bestehende Ziele werden niemals überschrieben.'
        'Benötigt PowerShell >= 7.0. Erstellt eine Projektkopie, kein ZIP.'
    )
}

function Resolve-PhysicalDirectory([string] $Path) {
    $directory = Get-Item -LiteralPath $Path -Force
    if ($directory.LinkType -in @('SymbolicLink', 'Junction')) {
        $target = [string] @($directory.Target)[0]
        if (-not [IO.Path]::IsPathRooted($target)) {
            $target = Join-Path $directory.Parent.FullName $target
        }
        return Resolve-PhysicalDirectory $target
    }
    if ($null -eq $directory.Parent) {
        return $directory.FullName
    }
    Join-Path (Resolve-PhysicalDirectory $directory.Parent.FullName) $directory.Name
}

function Copy-Tree(
    [string] $Source,
    [string] $Destination,
    [switch] $AppRoot,
    [string[]] $Ancestors = @()
) {
    $Source = Resolve-PhysicalDirectory $Source
    if ($Ancestors -contains $Source) {
        throw "Zyklische Verknüpfung: $Source"
    }
    [void] [IO.Directory]::CreateDirectory($Destination)
    foreach ($entry in Get-ChildItem -LiteralPath $Source -Force) {
        $name = $entry.Name
        if ($name -cin $excludedNames -or $name -cmatch $excludedSuffix) {
            continue
        }
        if ($AppRoot -and ($name -cin $appRootNames -or $name -clike '*.md')) {
            continue
        }

        $target = Join-Path $Destination $name
        if ($entry.PSIsContainer) {
            Copy-Tree $entry.FullName $target -Ancestors ($Ancestors + $Source)
        } else {
            [IO.File]::Copy($entry.FullName, $target)
        }
    }
}

function Replace-Once([string] $Path, [string] $Old, [string] $Replacement) {
    $content = [Text.Encoding]::UTF8.GetString([IO.File]::ReadAllBytes($Path)).TrimEnd([char] 10)
    $position = $content.IndexOf($Old, [StringComparison]::Ordinal)
    if ($position -lt 0) {
        throw "Erwartete Konfiguration fehlt in $($Path): $Old"
    }
    $end = $position + $Old.Length
    if ($content.IndexOf($Old, $end, [StringComparison]::Ordinal) -ge 0) {
        throw "Konfiguration ist mehrdeutig in $($Path): $Old"
    }
    $updated = $content.Substring(0, $position) + $Replacement + $content.Substring($end)
    [IO.File]::WriteAllText($Path, $updated + [char] 10)
}

$stage = $null
$exitCode = 0
try {
    if ($args.Count -eq 0 -or $args[0] -ceq '') {
        Show-Usage
        exit 2
    }
    if ($args[0] -cin @('-h', '--help')) {
        Show-Usage
        exit 0
    }

    $projectName = [string] $args[0]
    if ($projectName -cnotmatch '^A[0-9]+_[0-9][0-9]_[A-Za-z][A-Za-z0-9_]*$') {
        throw 'Erwartet wird ein App-Ordnername, z. B. A5_01_PeopleRoom3.'
    }
    $repo = Resolve-PhysicalDirectory (Join-Path $PSScriptRoot '..')
    $project = Join-Path $repo $projectName
    $app = Get-Item -LiteralPath $project -Force -ErrorAction SilentlyContinue
    if ($null -eq $app -or -not $app.PSIsContainer -or $app.LinkType) {
        throw "App-Projekt fehlt: $projectName"
    }

    $destination = Join-Path ([IO.Path]::GetDirectoryName($repo)) $projectName
    if ($args.Count -gt 1) {
        if ($args[1] -in @('-Destination', '--destination')) {
            if ($args.Count -ne 3) {
                throw "$($args[1]) benötigt genau einen Zielordner."
            }
            if ($args[2] -eq '') {
                throw 'Leerer Zielordner.'
            }
            $destination = [string] $args[2]
        } elseif ($args[1] -eq '') {
            throw 'Leeres Argument.'
        } else {
            throw 'Unbekanntes Argument (siehe --help).'
        }
    }
    $destination = $destination.TrimEnd([IO.Path]::DirectorySeparatorChar, [IO.Path]::AltDirectorySeparatorChar)
    $targetName = [IO.Path]::GetFileName($destination)
    if ($targetName -in @('', '.', '..')) {
        throw 'Ungültiger Zielordner.'
    }
    $parent = [IO.Path]::GetDirectoryName($destination)
    if (-not $parent) {
        $parent = '.'
    }
    if (-not (Test-Path -LiteralPath $parent -PathType Container)) {
        throw "Ziel-Elternordner fehlt: $parent"
    }
    $parent = Resolve-PhysicalDirectory $parent
    $destination = Join-Path $parent $targetName
    if ($null -ne (Get-Item -LiteralPath $destination -Force -ErrorAction SilentlyContinue)) {
        throw "Ziel existiert bereits: $destination"
    }
    $separator = [IO.Path]::DirectorySeparatorChar
    $comparison = if ($IsWindows -or $IsMacOS) { [StringComparison]::OrdinalIgnoreCase } else { [StringComparison]::Ordinal }
    if (($parent + $separator).StartsWith($repo + $separator, $comparison)) {
        throw 'Das Ziel muss außerhalb von MobileSystems liegen.'
    }

    $appFiles = @('gradlew', 'gradlew.bat', 'gradle.properties', 'settings.gradle.kts')
    $conventionFile = 'build-logic/src/main/kotlin/mobile.android.application.gradle.kts'
    $requiredFiles = @($appFiles + 'build.gradle.kts' | ForEach-Object { Join-Path $project $_ })
    $requiredFiles += @(
        'Shared/build.gradle.kts', 'build-logic/settings.gradle.kts', $conventionFile,
        'gradle/libs.versions.toml', 'gradle/wrapper/gradle-wrapper.jar',
        'gradle/wrapper/gradle-wrapper.properties', 'proguard-rules.pro'
    ) | ForEach-Object { Join-Path $repo $_ }
    foreach ($required in $requiredFiles) {
        if (-not (Test-Path -LiteralPath $required -PathType Leaf)) {
            throw "Benötigte Datei fehlt: $required"
        }
    }
    if (-not (Test-Path -LiteralPath (Join-Path $project 'src') -PathType Container)) {
        throw 'App-Quellcode fehlt.'
    }
    $hasPeopleData = (Get-Content -Raw -LiteralPath (Join-Path $project 'settings.gradle.kts')) -cmatch '(?m)^[ \t]*include\([^)\r\n]*":PeopleData"'
    if ($hasPeopleData -and -not (Test-Path -LiteralPath (Join-Path $repo 'PeopleData/build.gradle.kts') -PathType Leaf)) {
        throw 'PeopleData fehlt.'
    }

    $excludedNames = @(
        '.git', '.gradle', '.kotlin', '.idea', '.cxx', '.externalNativeBuild', 'build', 'out',
        'captures', '.cache', 'local.properties', '.DS_Store', 'Thumbs.db', 'createStandAlone', 'zipScript'
    )
    $excludedSuffix = '(\.(zip|apk|aab|log|hprof|tmp|iml|bak|swp)|~)$'
    $appRootNames = $appFiles + @('gradle', 'docs')
    $stage = Join-Path $parent ('.createStandAlone.' + [Guid]::NewGuid().ToString('N'))
    $work = Join-Path $stage $projectName
    Copy-Tree $project (Join-Path $work 'app') -AppRoot
    Copy-Tree (Join-Path $repo 'Shared') (Join-Path $work 'shared')
    if ($hasPeopleData) {
        Copy-Tree (Join-Path $repo 'PeopleData') (Join-Path $work 'peopledata')
    }
    Copy-Tree (Join-Path $repo 'build-logic') (Join-Path $work 'build-logic')
    Copy-Tree (Join-Path $repo 'gradle') (Join-Path $work 'gradle')
    foreach ($file in $appFiles) {
        [IO.File]::Copy((Join-Path $project $file), (Join-Path $work $file))
    }
    [IO.File]::Copy((Join-Path $repo 'proguard-rules.pro'), (Join-Path $work 'proguard-rules.pro'))
    foreach ($document in Get-ChildItem -LiteralPath $project -Force -File) {
        if ($document.Name -clike '*.md' -and $document.Name -cnotlike '.*') {
            [IO.File]::Copy($document.FullName, (Join-Path $work $document.Name))
        }
    }
    $docs = Join-Path $project 'docs'
    if (Test-Path -LiteralPath $docs -PathType Container) {
        Copy-Tree $docs (Join-Path $work 'docs')
    }
    if (-not $IsWindows) {
        & chmod +x (Join-Path $work 'gradlew')
        if ($LASTEXITCODE -ne 0) {
            throw 'Gradle-Wrapper konnte nicht ausführbar gemacht werden.'
        }
    }

    $settings = Join-Path $work 'settings.gradle.kts'
    $appBuild = Join-Path $work 'app/build.gradle.kts'
    Replace-Once $settings 'includeBuild("../build-logic")' 'includeBuild("build-logic")'
    Replace-Once $settings 'rootProject.name = rootDir.name' ('rootProject.name = "' + $projectName + '"')
    Replace-Once $settings 'include(":Shared")' 'include(":app", ":shared")'
    Replace-Once $settings 'project(":Shared").projectDir = file("../Shared")' 'project(":shared").projectDir = file("shared")'
    Replace-Once $appBuild '// Open this directory as a separate Gradle project; Shared is included by settings.gradle.kts.' '// Application module of the standalone project.'
    Replace-Once $appBuild '// Shared Android library: ../Shared/build.gradle.kts' '// Shared Android library in the sibling shared module.'
    Replace-Once $appBuild 'project(":Shared")' 'project(":shared")'
    if ($hasPeopleData) {
        Replace-Once $settings 'include(":PeopleData")' 'include(":peopledata")'
        Replace-Once $settings 'project(":PeopleData").projectDir = file("../PeopleData")' 'project(":peopledata").projectDir = file("peopledata")'
        Replace-Once $appBuild 'project(":PeopleData")' 'project(":peopledata")'
        Replace-Once (Join-Path $work 'peopledata/build.gradle.kts') 'project(":Shared")' 'project(":shared")'
    }
    $appConfig = [IO.File]::ReadAllText($appBuild)
    if ($appConfig.Contains(':Shared:connectedDebugAndroidTest')) {
        Replace-Once $appBuild ':Shared:connectedDebugAndroidTest' ':shared:connectedDebugAndroidTest'
    }
    if ($appConfig.Contains('rootProject.file("../local.properties")')) {
        Replace-Once $appBuild 'listOf(rootProject.file("../local.properties"), rootProject.file("local.properties"))' 'listOf(rootProject.file("local.properties"), project.file("local.properties"))'
    }
    Replace-Once (Join-Path $work $conventionFile) 'rootProject.file("../proguard-rules.pro")' 'rootProject.file("proguard-rules.pro")'

    $applicationId = 'de.rogallab.mobile.' + ($projectName.ToLowerInvariant() -creplace '[^a-z0-9]', '')
    $idBlock = @(
        '', '// Preserve the application ID of the original course project.', 'android {',
        '    defaultConfig {', ('        applicationId = "' + $applicationId + '"'), '    }', '}', ''
    )
    [IO.File]::AppendAllText($appBuild, $idBlock -join [char] 10)
    [IO.File]::WriteAllText((Join-Path $work 'build.gradle.kts'),
        '// Root project. Android plugins are applied by the local modules via build-logic.' + [char] 10)
    $ignore = @('.gradle/', '.kotlin/', '.idea/', '**/build/', 'local.properties', '*.iml', '.DS_Store', '')
    [IO.File]::WriteAllText((Join-Path $work '.gitignore'), $ignore -join [char] 10)

    # Veröffentlichung ohne Überschreiben bereits vorhandener Ziele.
    if ($IsWindows) {
        [IO.Directory]::Move($work, $destination)
    } else {
        & mkdir -- $destination
        if ($LASTEXITCODE -ne 0) {
            throw "Ziel konnte nicht neu angelegt werden: $destination"
        }
        foreach ($entry in Get-ChildItem -LiteralPath $work -Force) {
            $target = Join-Path $destination $entry.Name
            if ($entry.PSIsContainer) {
                [IO.Directory]::Move($entry.FullName, $target)
            } else {
                [IO.File]::Move($entry.FullName, $target)
            }
        }
    }
    "Standalone-Projekt erstellt: $destination"
    'Diesen Ordner in Android Studio öffnen und Gradle synchronisieren.'
    'Das Android SDK wird dort lokal eingerichtet; local.properties wurde nicht kopiert.'
}
catch {
    [Console]::Error.WriteLine("Standalone-Erstellung fehlgeschlagen: $($_.Exception.Message)")
    $exitCode = 1
}
finally {
    if ($null -ne $stage -and [IO.Directory]::Exists($stage)) {
        [IO.Directory]::Delete($stage, $true)
    }
}
exit $exitCode
