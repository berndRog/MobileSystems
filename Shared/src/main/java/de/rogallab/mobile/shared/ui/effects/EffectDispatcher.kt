package de.rogallab.mobile.shared.ui.effects

import androidx.annotation.StringRes
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/**
 * Erzeugt typisierte Effects aus Meldungstexten und übergibt sie an den
 * EffectDelegate. Suspendierende Methoden verwenden die aufrufende Coroutine.
 * Die Methoden mit dem Präfix launch starten im übergebenen
 * Scope und liefern den Job.
 */
class EffectDispatcher<E>(
   private val _scope: CoroutineScope,
   private val _effectDelegate: EffectDelegate<E>,
   private val _stringProvider: IStringProvider,
   private val _errorEffect: (String) -> E,
   private val _tag: String,
   private val _messageEffect: ((String) -> E)? = null,
) {
   /**
    * Prüft, ob die aktuelle Coroutine aktiv ist, und sendet den Effect an den
    * Delegate. Der Aufruf kann bis zur Übergabe an den Channel suspendieren.
    */
   suspend fun emit(effect: E) {
      // Der Versand folgt der Lebensdauer der aufrufenden Coroutine.
      currentCoroutineContext().ensureActive()
      _effectDelegate.emit(effect)
   }

   fun launchEmit(effect: E): Job =
      _scope.launch { emit(effect) }

   /**
    * Sendet einen Fehler-Effect für den bereits aufgelösten Text.
    * Einen übergebenen Throwable protokolliert der Dispatcher,
    * sofern kein Abbruch vorliegt.
    * @throws CancellationException Bei Abbruch der Coroutine
    *    oder entsprechender Exception als Argument.
    */
   suspend fun showError(
      message: String,
      throwable: Throwable? = null,
   ) = sendError(throwable) { message }

   suspend fun showError(
      @StringRes resId: Int,
      throwable: Throwable? = null,
      vararg args: Any,
   ) = sendError(throwable) { _stringProvider.getString(resId, *args) }

   private suspend fun sendError(
      throwable: Throwable?,
      message: () -> String,
   ) {
      // Eine übergebene CancellationException gehört zum Abbruchpfad.
      if (throwable is CancellationException) throw throwable
      currentCoroutineContext().ensureActive()

      // Bei einem Abbruch entfällt bereits das Auflösen der String-Ressource.
      val text = message()

      // Meldungen ohne zugehörigen Throwable werden
      // ohne Exception-Log versendet.
      if (throwable != null) Alog.e(_tag, text, throwable)
      emit(_errorEffect(text))
   }

   fun launchShowError(
      @StringRes resId: Int,
      throwable: Throwable? = null,
      vararg args: Any,
   ): Job = _scope.launch { showError(resId, throwable, *args) }

   fun launchShowError(
      message: String,
      throwable: Throwable? = null,
   ): Job = _scope.launch { showError(message, throwable) }

   /**
    * Erzeugt einen Meldungs-Effect mit der konfigurierten Factory.
    * @throws IllegalStateException Wenn keine Factory für Meldungs-Effects
    *    eingerichtet ist.
    */
   suspend fun showMessage(message: String) =
      sendMessage { message }

   suspend fun showMessage(
      @StringRes resId: Int,
      vararg args: Any,
   ) = sendMessage { _stringProvider.getString(resId, *args) }

   private suspend fun sendMessage(message: () -> String) {
      currentCoroutineContext().ensureActive()
      val text = message()

      // Wer nur Fehlermeldungen ausgibt, muss keine Factory
      // für Meldungs-Effects übergeben.
      val create = checkNotNull(_messageEffect) {
         "No message effect factory configured"
      }
      emit(create(text))
   }

   fun launchShowMessage(
      @StringRes resId: Int,
      vararg args: Any,
   ): Job = _scope.launch { showMessage(resId, *args) }

   fun launchShowMessage(message: String): Job =
      _scope.launch { showMessage(message) }
}

/*
 * Didaktik und Lernziele
 *
 * - EffectDispatcher bereitet Meldungen auf; EffectDelegate transportiert sie.
 *   Er verwendet denselben Delegate wie IEffectSource im ViewModel und arbeitet
 *   mit dem CoroutineScope des Aufrufers.
 *
 * - Factory-Funktionen erzeugen die typisierten Effects des jeweiligen
 *   Features. Eine optionale Message-Factory unterstützt
 *   Features mit reinen Fehlermeldungen.
 *
 * - showError, showMessage und emit sind suspendierend und bleiben
 *   im Kontext des Aufrufers. Nur launchShowError, launchShowMessage
 *   und launchEmit starten eine neue Coroutine im übergebenen Scope
 *   und liefern deren Job zurück.
 *
 * - Zusammengehörige Effects werden innerhalb derselben Coroutine nacheinander
 *   gesendet. Ein abgeschlossener Versand bestätigt noch keine UI-Verarbeitung.
 *
 * - Ressourcen und Formatargumente werden über IStringProvider aufgelöst.
 *   Bereits aufgelöste Texte bleiben unverändert.
 *   Nur Fehler mit Throwable protokolliert der Dispatcher.
 *   So kann der Aufrufer auf einen zweiten Logeintrag verzichten.
 *   Cancellation wird vor dem Auflösen des Textes weitergegeben.
 *
 * - Persistente Ladefehler, Validierungsentscheidungen und fachliche Abläufe
 *   bleiben im ViewModel. Der Dispatcher übernimmt keine Zustandsverwaltung.
 *
 * Lernziele:
 *
 * - Aufbereitung, Transport und UI-Verarbeitung von Effects unterscheiden.
 * - Generische Infrastruktur mit typisierten Factory-Funktionen konfigurieren.
 * - Suspendierende Aufrufe von neu gestarteten Coroutines unterscheiden.
 * - Cancellation, Effect-Reihenfolge und Scope-Lebensdauer berücksichtigen.
 */
