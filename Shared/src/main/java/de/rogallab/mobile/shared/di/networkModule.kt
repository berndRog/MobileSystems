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
 * Didaktik und Lernziele
 *
 * - Die technische Netzwerk-Infrastruktur ist nicht an eine konkrete
 *   REST-API gebunden und kann deshalb von mehreren Vorlesungsprojekten
 *   verwendet werden.
 *
 * - Zusätzliche projektspezifische Interceptors werden nach der
 *   Verbindungsprüfung und vor dem Logging in denselben Client eingefügt.
 *   Ohne Parameter bleibt das Verhalten der vorhandenen Projekte unverändert.
 * - HttpLoggingInterceptor verwendet BASIC bei isDebug=true und sonst NONE.
 *   BASIC hält das Log auch bei Bild-Uploads kurz. Für die Fehlersuche
 *   kann man vorübergehend HEADERS oder BODY setzen.
 *   Authorization, Cookie, Set-Cookie und X-Api-Key werden unabhängig von der
 *   Stufe maskiert. Übertragene Header bleiben dabei unverändert.
 *   Ab HEADERS bleiben die Header-Namen im Log sichtbar. Die Maskierung
 *   erfasst weder URL-Werte noch den Inhalt von Requests und Responses.
 * - ConnectionChecker wertet das aktive Netzwerk gemäß ConnectionPolicy aus.
 *   Nur die Policy INTERNET verlangt bestätigten Internetzugang.
 * - ConnectionInterceptor prüft die Verbindung zu Beginn des OkHttp-Aufrufs
 *   und bricht ihn ab, wenn die konfigurierte Voraussetzung nicht erfüllt ist.
 * - NetworkExceptionMapper übersetzt technische Netzwerk-,
 *   Timeout- und HTTP-Fehler in technische NetworkException-Typen
 *   ohne Ressourcenabhängigkeit. Erst userMessageOr(...)
 *   in Shared/UI löst lokalisierte Benutzermeldungen auf.
 * - OkHttpClient führt anschließend die eigentliche HTTP-Kommunikation aus.
 *   Connect-, Read-, Write- und Gesamt-Timeout verhindern unbegrenzt wartende
 *   Requests und werden zentral für alle verwendenden Projekte festgelegt.
 * - Json konfiguriert kotlinx.serialization für die JSON-Konvertierung.
 * - Retrofit verbindet Base-URL, OkHttpClient und JSON-Converter.
 *
 * - Die projektspezifische Webservice-Schnittstelle bleibt außerhalb
 *   von Shared. Retrofit erzeugt daraus im jeweiligen Projekt
 *   den Client für den Webservice.
 */