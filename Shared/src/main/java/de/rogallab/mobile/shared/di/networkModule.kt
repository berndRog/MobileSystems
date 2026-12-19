package de.rogallab.mobile.shared.di

import de.rogallab.mobile.shared.data.network.ConnectionChecker
import de.rogallab.mobile.shared.data.network.ConnectionInterceptor
import de.rogallab.mobile.shared.data.network.ConnectionPolicy
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.Alog
import java.util.concurrent.TimeUnit
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Registriert einen Retrofit-Client samt Verbindungspolitik,
 * JSON-Konfiguration und Fehlerklassifikation. Zusätzliche Interceptors laufen
 * zwischen Verbindungsprüfung und HTTP-Logging.
 * @param baseUrl Basis-URL für Retrofit, aus der standardmäßig auch
 *    die ConnectionPolicy folgt.
 * @param isDebug Aktiviert das HTTP-Logging auf der Stufe BASIC.
 *    Bekannte Authentifizierungsheader werden im Log maskiert.
 * @param rwTimeout Gemeinsamer Grenzwert in Sekunden
 *    für Lese- und Schreibvorgänge.
 */
@OptIn(ExperimentalSerializationApi::class)
fun networkModule(
   baseUrl: String,
   isDebug: Boolean = true,
   connectionPolicy: ConnectionPolicy = ConnectionChecker.policyFor(baseUrl),
   additionalInterceptors: List<Interceptor> = emptyList(),
   connectTimeout: Long = 10,
   rwTimeout: Long = 30,
   callTimeout: Long = 60,
   prettyPrint: Boolean = false,
): Module = module {

   val tag = "<-networkModule"

   Alog.i(tag, "single    -> NetworkExceptionMapper")
   single<NetworkExceptionMapper> {
      NetworkExceptionMapper()
   }

   Alog.i(tag, "single    -> ConnectionChecker ($connectionPolicy)")
   single<ConnectionChecker> {
      ConnectionChecker(
         context = androidContext(),
         _policy = connectionPolicy,
      )
   }

   Alog.i(tag, "single    -> ConnectionInterceptor ")
   single<ConnectionInterceptor> {
      ConnectionInterceptor(
         _connectionChecker = get<ConnectionChecker>(),
      )
   }

   Alog.i(tag, "single    -> HttpLoggingInterceptor")
   single<HttpLoggingInterceptor> {
      HttpLoggingInterceptor().apply {
         // Die Werte dieser Header werden im HTTP-Log maskiert.
         redactHeader("Authorization")
         redactHeader("Cookie")
         redactHeader("Set-Cookie")
         redactHeader("X-Api-Key")
         level = if (isDebug) {
            // BASIC zeigt Methode, URL, Status und Größe.
            // BODY zeigt zusätzlich JSON, gibt bei einem Upload
            // aber auch die Bilddaten aus.
            HttpLoggingInterceptor.Level.BASIC
         } else {
            HttpLoggingInterceptor.Level.NONE
         }
      }
   }

   Alog.i(tag, "single    -> OkHttpClient")
   single<OkHttpClient> {
      OkHttpClient.Builder()
         .addInterceptor(get<ConnectionInterceptor>())
         .apply { additionalInterceptors.forEach {
            addInterceptor(it) }
         }
         .addInterceptor(get<HttpLoggingInterceptor>())
         .connectTimeout(connectTimeout, TimeUnit.SECONDS)
         .readTimeout(rwTimeout, TimeUnit.SECONDS)
         .writeTimeout(rwTimeout, TimeUnit.SECONDS)
         .callTimeout(callTimeout, TimeUnit.SECONDS)
         .build()
   }

   Alog.i(tag, "single    -> Json")
   single<Json> {
      Json {
         // Die DTOs müssen zusätzliche JSON-Felder
         // eines Servers nicht abbilden.
         ignoreUnknownKeys = true

         // null-Werte entfallen beim Serialisieren.
         // Fehlt beim Lesen eine nullable Property ohne Standardwert,
         // setzt die Deserialisierung den Wert auf null.
         explicitNulls = false

         // Ein unerlaubtes null oder ein unbekannter Enum-Wert gilt
         // als fehlende Eingabe.
         // Dadurch kann kotlinx.serialization einen vorhandenen
         // Standardwert einsetzen.
         coerceInputValues = true

         // Der Parser verlangt reguläre JSON-Syntax.
         // Schlüssel und String-Werte müssen in Anführungszeichen stehen.
         isLenient = false

         // Einrückung und Zeilenumbrüche machen serialisiertes JSON
         // bei der Fehlersuche leichter lesbar.
         this.prettyPrint = prettyPrint
      }
   }

   Alog.i(tag, "single    -> Retrofit")
   single<Retrofit> {
      val json: Json = get<Json>()

      Retrofit.Builder()
         .baseUrl(baseUrl)
         .client(get<OkHttpClient>())
         .addConverterFactory(
            json.asConverterFactory("application/json".toMediaType())
         )
         .build()
   }
}

/*
 * Didaktik
 * Die Netzwerktechnik hängt an keiner bestimmten REST-API. Mehrere Projekte
 * nutzen sie deshalb gemeinsam. Das Interface des Webservice bleibt im
 * Projekt. Retrofit baut dort daraus den Client.
 *
 * Der Client entsteht in Schichten:
 *
 *    ConnectionInterceptor     -> prüft vor jedem Aufruf die Verbindung
 *    eigene Interceptors       -> etwa für einen API-Schlüssel
 *    HttpLoggingInterceptor    -> schreibt das Log
 *    OkHttpClient              -> führt den Request aus
 *    Retrofit                  -> verbindet baseUrl, Client und JSON
 *
 * Ohne eigene Interceptors bleibt das Verhalten gleich. Der Logger nutzt im
 * Debug BASIC, sonst NONE. BASIC hält das Log auch bei Bild-Uploads kurz.
 * Zur Fehlersuche kann man kurz HEADERS oder BODY setzen. Authorization,
 * Cookie, Set-Cookie und X-Api-Key sind immer maskiert. Werte in der URL
 * und im Body maskiert der Logger aber nicht.
 *
 * Nur die Policy INTERNET verlangt ein bestätigtes Internet. Timeouts für
 * Verbindung, Lesen, Schreiben und den ganzen Aufruf verhindern endloses
 * Warten. Sie gelten für alle Projekte. NetworkExceptionMapper übersetzt
 * Fehler in NetworkException-Typen. Texte für Nutzer entstehen erst in der
 * UI. Json richtet kotlinx.serialization ein.
 *
 * Lernziele
 * - Sie können den Aufbau eines OkHttpClient mit Interceptors erklären.
 * - Sie können eine gemeinsame Netzwerktechnik für mehrere Projekte nutzen.
 */