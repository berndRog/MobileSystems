plugins {
   id("mobile.android.library")
}

dependencies {
   // Compose Activity integration: https://developer.android.com/jetpack/androidx/releases/activity
   implementation(libs.androidx.activity.compose)

   // Navigation 3: https://developer.android.com/jetpack/androidx/releases/navigation3
   // Export types used by the shared navigation API without changing versions.
   api(platform(libs.androidx.compose.bom))
   api(libs.androidx.ui)
   api(libs.androidx.animation)
   api(libs.androidx.navigation3.runtime)
   implementation(libs.androidx.navigation3.ui)
   implementation(libs.androidx.lifecycle.viewmodel.navigation3)

   // Room 3 and bundled SQLite: https://developer.android.com/jetpack/androidx/releases/room3
   implementation(libs.androidx.room3.runtime)
   implementation(libs.androidx.sqlite.bundled)
   ksp(libs.androidx.room3.compiler)

   // Koin dependency injection: https://insert-koin.io/docs/reference/koin-android/start/
   implementation(libs.koin.core)
   implementation(libs.koin.android)

   // Coil image loading: https://coil-kt.github.io/coil/
   implementation(libs.coil.compose)
   implementation(libs.coil.network.okhttp)

   // Videoplayer
   implementation(libs.androidx.media3.exoplayer)
   implementation(libs.androidx.media3.ui.compose)

   // Retrofit, JSON converters, and HTTP logging: https://square.github.io/retrofit/
   implementation(libs.retrofit2.core)
   implementation(libs.retrofit2.kotlinx.serialization)
   implementation(libs.retrofit2.logging)

   // Kotlin serialization: https://kotlinlang.org/docs/serialization.html
   implementation(libs.kotlinx.serialization.json)

   // Compose restoration and bottom-navigation tests on Robolectric.
   testImplementation(libs.androidx.ui.test.junit4)

   // Koin testing: https://insert-koin.io/docs/reference/koin-test/testing/
   testImplementation(libs.koin.test)
   testImplementation(libs.koin.test.junit4)

   // MockWebServer: https://square.github.io/okhttp/#mockwebserver
   testImplementation(libs.okhttp.mockwebserver3)

   androidTestImplementation(libs.koin.test)
   androidTestImplementation(libs.koin.test.junit4)
}
