package de.rogallab.mobile

/**
 * Konfiguriert didaktische Wartezeiten für Datenzugriffe
 * und die Animationsdauer. Tests können über Dependency Injection
 * eigene Werte einsetzen.
 */
data class AppTiming(
   val delayRead: Long = Globals.delayRead,
   val delayWrite: Long = Globals.delayWrite,
   val animationDuration: Int = Globals.animationDuration,
)

/*
 * Didaktik und Lernziele
 *
 * Künstliche Wartezeiten machen Lade- und Speicherzustände sichtbar.
 * Sie sind eine Lehrkonfiguration und keine fachliche Persistenzanforderung.
 */
