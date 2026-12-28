package de.rogallab.mobile.shared.domain.utilities

import android.content.Context
import androidx.annotation.StringRes
import de.rogallab.mobile.shared.domain.IStringProvider

/**
 * Löst String-Ressourcen mit der Konfiguration des übergebenen Android-Contexts
 * auf. Formatargumente werden an Context.getString weitergegeben.
 */
class StringProvider(
   private val _context: Context
) : IStringProvider {

   override fun getString(
      @StringRes resId: Int,
      vararg args: Any
   ): String = _context.getString(resId, *args)
}