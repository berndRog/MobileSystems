package de.rogallab.mobile

/**
 * Künstliche Lese-/Schreibverzögerungen und Transitionsdauer für Demonstrationen.
 * Injection erlaubt kürzere Testzeiten ohne Änderung der Operationslogik.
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
