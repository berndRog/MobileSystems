package de.rogallab.mobile.shared.domain.images

data class ImageChange(
   // null bedeutet unverändert; eine leere Liste bedeutet, dass die Auswahl geleert wurde.
   val paths: List<String>? = null,
   val failedImports: Int = 0,
)
