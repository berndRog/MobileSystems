package de.rogallab.mobile

/**
 * Artificial read/write delays and transition duration for classroom demonstrations.
 * Injection allows tests to use shorter durations without changing operation logic.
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
