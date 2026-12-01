
#!/usr/bin/env bash
set -euo pipefail

usage() {
   printf 'Aufruf: %s A6_01_Sensors\n' "${0##*/}" >&2
   exit 2
}

# Validate the project name.
[[ $# -eq 1 ]] || usage

name=$1

if [[ ! $name =~ ^A[1-9][0-9]*_[0-9][0-9]_[A-Za-z][A-Za-z0-9]*$ ]]; then
   printf 'Ungültiger Name: %s\n' "$name" >&2
   printf 'Erwartet wird z. B. A6_01_Sensors.\n' >&2
   exit 2
fi

# Determine the repository and destination directories.
repo_root=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)
parent_dir=$(dirname -- "$repo_root")

apps_dir="$parent_dir/Apps"
target="$apps_dir/$name"
template="$repo_root/A2_02_Layout"

# Prevent overwriting an existing project.
if [[ -e $target || -L $target ]]; then
   printf 'Der Projektordner existiert bereits: %s\n' "$target" >&2
   exit 1
fi

# Verify that all required files exist.
for required in \
   "$template/settings.gradle.kts" \
   "$template/build.gradle.kts" \
   "$repo_root/Shared/build.gradle.kts" \
   "$repo_root/build-logic/settings.gradle.kts" \
   "$repo_root/build-logic/build.gradle.kts" \
   "$repo_root/build-logic/src/main/kotlin/mobile.android.application.gradle.kts" \
   "$repo_root/build-logic/src/main/kotlin/mobile.android.library.gradle.kts" \
   "$repo_root/gradle/libs.versions.toml" \
   "$repo_root/gradle.properties" \
   "$repo_root/gradlew" \
   "$repo_root/gradlew.bat"; do

   if [[ ! -e $required ]]; then
      printf 'Benötigte Datei fehlt: %s\n' "$required" >&2
      exit 1
   fi
done

# Derive the application ID using the common naming convention.
application_id="de.rogallab.mobile.$(
   printf '%s' "$name" |
      tr '[:upper:]' '[:lower:]' |
      tr -cd 'a-z0-9'
)"

# Create the destination directory if necessary.
mkdir -p -- "$apps_dir"

# Check for duplicate application IDs within Apps.
for existing in "$apps_dir"/A[0-9]*_*/; do

   [[ -d $existing ]] || continue

   existing_name=${existing%/}
   existing_name=${existing_name##*/}

   existing_id="de.rogallab.mobile.$(
      printf '%s' "$existing_name" |
         tr '[:upper:]' '[:lower:]' |
         tr -cd 'a-z0-9'
   )"

   if [[ $application_id == "$existing_id" ]]; then
      printf 'Die Application-ID ist bereits belegt durch %s: %s\n' \
         "$existing_name" "$application_id" >&2
      exit 1
   fi
done

# Create a temporary project directory.
# Remove it automatically if project creation fails.
staging=$(mktemp -d "$apps_dir/.new-app.XXXXXXXX")
trap 'rm -rf -- "$staging"' EXIT

# Relative path from the new project to MobileSystems.
repo_relative="../../${repo_root##*/}"

# Copy the Gradle configuration and adjust repository references.
for gradle_file in settings.gradle.kts build.gradle.kts; do
   sed \
      -e "s|\\.\\./Shared|$repo_relative/Shared|g" \
      -e "s|\\.\\./build-logic|$repo_relative/build-logic|g" \
      -e "s|\\.\\./gradle/|$repo_relative/gradle/|g" \
      -e "s|\\.\\./gradle.properties|$repo_relative/gradle.properties|g" \
      -e "s|\\.\\./local.properties|$repo_relative/local.properties|g" \
      "$template/$gradle_file" > "$staging/$gradle_file"
done

# Link the shared Gradle infrastructure.
ln -s "$repo_relative/gradle" "$staging/gradle"
ln -s "$repo_relative/gradle.properties" "$staging/gradle.properties"
ln -s "$repo_relative/gradlew" "$staging/gradlew"
ln -s "$repo_relative/gradlew.bat" "$staging/gradlew.bat"

# Link local SDK settings and local configuration.
if [[ -f $repo_root/local.properties ]]; then
   ln -s "$repo_relative/local.properties" "$staging/local.properties"
fi

# Create the source directory.
source_dir="$staging/src/main/java/de/rogallab/mobile/ui"
mkdir -p -- "$source_dir"

# Create the Android manifest.
cat > "$staging/src/main/AndroidManifest.xml" <<EOF
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

   <application
      android:label="$name"
      android:theme="@android:style/Theme.Material.Light.NoActionBar">

      <activity
         android:name=".ui.MainActivity"
         android:exported="true">

         <intent-filter>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.LAUNCHER" />
         </intent-filter>

      </activity>

   </application>

</manifest>
EOF

# Create a minimal Compose activity.
cat > "$source_dir/MainActivity.kt" <<EOF
package de.rogallab.mobile.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text

class MainActivity : ComponentActivity() {

   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)

      setContent {
         MaterialTheme {
            Text("$name")
         }
      }
   }
}
EOF

# Move the completed project to its final destination.
mv -- "$staging" "$target"
trap - EXIT

# Report successful project creation.
printf '\n'
printf 'Projekt erfolgreich erstellt.\n'
printf '\n'
printf 'Projektordner:  %s\n' "$target"
printf 'Application-ID: %s\n' "$application_id"
printf 'Repository:    %s\n' "$repo_root"
printf '\n'
printf 'In Android Studio diesen Projektordner direkt öffnen.\n'
