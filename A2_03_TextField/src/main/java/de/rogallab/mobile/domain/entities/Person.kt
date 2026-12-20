package de.rogallab.mobile.domain.entities

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import java.util.UUID

// @Immutable sagt Compose, dass sich eine Person nach dem Erzeugen nicht
// mehr ändert.
@Immutable
data class Person(
   val firstName: String = "",
   val lastName: String = "",
   val id: String = UUID.randomUUID().toString()
)
