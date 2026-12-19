plugins {
   id("mobile.android.library")
}

android {
   namespace = "de.rogallab.mobile.peopledata"
}

dependencies {
   implementation(project(":Shared"))
   implementation(libs.androidx.room3.runtime)
   implementation(libs.androidx.sqlite.bundled)
   ksp(libs.androidx.room3.compiler)
   implementation(libs.koin.core)
   implementation(libs.koin.android)
}
