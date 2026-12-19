// Central plugin repository configuration for the complete Gradle build.
pluginManagement {
   // Shared Kotlin build conventions for every independent app project.
   includeBuild("../build-logic")
   repositories {
      google {
         content {
            includeGroupByRegex("com\\.android.*")
            includeGroupByRegex("com\\.google.*")
            includeGroupByRegex("androidx.*")
         }
      }

      mavenCentral()
      gradlePluginPortal()
   }
}

// Automatically provisions a matching Java toolchain when necessary.
plugins {
   id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

// All modules resolve their external libraries from the same repositories.
dependencyResolutionManagement {

   // Module-specific repository declarations are rejected deliberately.
   repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)

   repositories {
      google()
      mavenCentral()
   }
}

rootProject.name = rootDir.name

// The selected application includes both course libraries.
include(":Shared")
project(":Shared").projectDir = file("../Shared")

include(":PeopleData")
project(":PeopleData").projectDir = file("../PeopleData")
