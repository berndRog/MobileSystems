package de.rogallab.mobile.shared.domain

import androidx.annotation.StringRes

/**
 * Löst String-Ressourcen in der Sprache und Konfiguration der jeweiligen
 * Implementierung auf. Das Interface erlaubt Tests mit einem Fake
 * ohne Ressourcen-Context.
 */
interface IStringProvider {
   fun getString(
      @StringRes resId: Int,
      vararg args: Any
   ): String
}