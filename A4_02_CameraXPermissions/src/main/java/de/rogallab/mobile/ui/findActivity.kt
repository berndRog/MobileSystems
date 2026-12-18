package de.rogallab.mobile.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

// Ein Compose-Context kann eine Activity umhüllen. Die Funktion sucht sie.
fun Context.findActivity(): Activity? = when (this) {
   is Activity -> this
   is ContextWrapper -> baseContext.findActivity()
   else -> null
}