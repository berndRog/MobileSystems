package de.rogallab.mobile.shared.data.network

import java.io.IOException

/**
 * Basistyp für klassifizierte technische Fehler beim Netzwerkzugriff.
 * Die geschlossene Hierarchie erlaubt eine vollständige
 * Zuordnung zu Meldungen an der UI-Grenze.
 */
sealed class NetworkException(
   message: String,
   cause: Throwable? = null,
) : IOException(message, cause)

/**
 * Das aktive Standardnetz erfüllt die Voraussetzung für LOCAL_NETWORK nicht,
 * weil Android weder WLAN noch Ethernet als Transport meldet.
 */
class NoLocalNetworkException(
   message: String = "No active Wi-Fi or Ethernet connection",
) : NetworkException(message)

/**
 * Android meldet kein aktives Standardnetz oder liefert dazu
 * keine NetworkCapabilities.
 */
class NoNetworkConnectionException(
   message: String = "No active network connection",
) : NetworkException(message)

/**
 * Dem aktiven Standardnetz fehlen die für INTERNET erforderlichen Fähigkeiten.
 */
class NoInternetConnectionException(
   message: String = "No validated internet connection",
) : NetworkException(message)

/**
 * Ein Socket- oder Call-Timeout wurde bei einem Netzwerkaufruf erkannt.
 */
class NetworkTimeoutException(
   message: String,
   cause: Throwable? = null,
) : NetworkException(message, cause)

/**
 * Die Verbindung zum Zielserver oder die Auflösung seines Hostnamens
 * ist fehlgeschlagen.
 */
class ServerUnreachableException(
   message: String,
   cause: Throwable? = null,
) : NetworkException(message, cause)

/**
 * Der Server hat mit einem HTTP-Fehlerstatus geantwortet.
 * @property code HTTP-Status zur weiteren Klassifikation.
 */
class HttpRequestException(
   val code: Int,
   message: String,
   cause: Throwable? = null,
) : NetworkException(message, cause)

/**
 * Allgemeiner I/O-Fehler bei einem Request, der keiner spezifischeren
 * Klasse zugeordnet wurde.
 */
class NetworkRequestException(
   message: String,
   cause: Throwable? = null,
) : NetworkException(message, cause)

/*
 * Didaktik
 * Shared beschreibt technische Netzwerkfehler mit einer gemeinsamen
 * Hierarchie. Die sealed class legt alle Fälle fest. Alle erben von
 * IOException. So passen sie in die Fehlerbehandlung von OkHttp und
 * Retrofit. cause behält die ursprüngliche Ursache für Log und Diagnose.
 *
 * Fehler bei der Prüfung vor dem Request:
 *
 *    NoNetworkConnectionException  -> kein aktives Netzwerk
 *    NoLocalNetworkException       -> weder WLAN noch Ethernet
 *    NoInternetConnectionException -> kein bestätigtes Internet
 *
 * Fehler beim Request:
 *
 *    NetworkTimeoutException       -> Zeitlimit überschritten
 *    ServerUnreachableException    -> keine Verbindung zum Server
 *    HttpRequestException          -> HTTP-Status ohne Erfolg
 *    NetworkRequestException       -> sonstiger Netzwerkfehler
 *
 * Die Data-Schicht übersetzt technische Fehler in diese Typen. Die
 * ViewModels kennen dadurch weder OkHttp noch Retrofit. Alle Features
 * behandeln Fehler gleich.
 *
 * message beschreibt den Fehler technisch. HttpRequestException.code nennt
 * den HTTP-Status, ohne dass die UI Retrofit kennt. Texte für Nutzer
 * enthalten die Exceptions nicht. Die löst userMessageOr() in der UI auf.
 * Für andere Fehler nutzt die UI ihren eigenen Ersatztext.
 *
 * Auch nach einer erfolgreichen Prüfung kann ein Request scheitern. Die
 * Prüfung ergänzt die Fehlerbehandlung, ersetzt sie aber nicht.
 *
 * Lernziele
 * - Sie können Fehler mit einer sealed class vollständig beschreiben.
 * - Sie können technische Ursache und Text für Nutzer trennen.
 */