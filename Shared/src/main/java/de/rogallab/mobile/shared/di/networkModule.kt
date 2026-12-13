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
         // Verhindern, dass sensible HTTP-Header in Logs erscheinen.
         redactHeader("Authorization")
         redactHeader("Cookie")
         redactHeader("Set-Cookie")
         redactHeader("X-Api-Key")
         level = if (isDebug) {
//          HttpLoggingInterceptor.Level.HEADERS
            HttpLoggingInterceptor.Level.BODY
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
         // Unbekannte JSON-Eigenschaften ignorieren, die nicht in den DTOs definiert sind.
         ignoreUnknownKeys = true

         // null-Eigenschaften bei der Serialisierung auslassen.
         // Bei der Deserialisierung werden fehlende nullable Eigenschaften ohne
         // Standardwerte werden als null interpretiert.
         explicitNulls = false

         // null-Werte für nicht nullable Eigenschaften und unbekannte Enum-
         // Werte als fehlend behandeln, damit Standardwerte verwendet werden können.
         coerceInputValues = true

         // Keine gelockerte JSON-Syntax erlauben, etwa unquotierte Keys
         // oder unquotierte String-Werte.
         isLenient = false

         // Serialisiertes JSON mit Einrückung und Zeilenumbrüchen formatieren
         // für bessere Lesbarkeit bei der Fehlersuche.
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
 * - Die technische Netzwerk-Infrastruktur ist nicht an eine konkrete REST-API
 *   gebunden und kann deshalb von mehreren Vorlesungsprojekten verwendet werden.
 *
 * - Zusätzliche projektspezifische Interceptors werden nach der Verbindungsprüfung
 *   und vor dem Logging in denselben Client eingefügt. Ohne Parameter bleibt
 *   das Verhalten der vorhandenen Projekte unverändert.
 * - HttpLoggingInterceptor verwendet BODY bei isDebug=true und sonst NONE.
 *   Authorization, Cookie, Set-Cookie und X-Api-Key werden unabhängig von der
 *   Stufe maskiert. Übertragene Header bleiben dabei unverändert.
 *   Headernamen dürfen im Log erscheinen, ihre Zugangsdaten nicht. Die Redaktion
 *   betrifft keine vertraulichen Werte in URLs oder Request-/Response-Bodies.
 * - ConnectionChecker prüft das aktive Netzwerk und den von Android
 *   validierten Internetzugang.
 * - ConnectionInterceptor führt diese Prüfung unmittelbar vor jedem
 *   HTTP-Request aus und bricht den Request bei fehlender Verbindung ab.
 * - NetworkExceptionMapper übersetzt technische Netzwerk-, Timeout- und
 *   HTTP-Fehler in technische NetworkException-Typen ohne Ressourcenabhängigkeit.
 *   Erst userMessageOr(...) in Shared/UI löst lokalisierte Benutzermeldungen auf.
 * - OkHttpClient führt anschließend die eigentliche HTTP-Kommunikation aus.
 *   Connect-, Read-, Write- und Gesamt-Timeout verhindern unbegrenzt wartende
 *   Requests und werden zentral für alle verwendenden Projekte festgelegt.
 * - Json konfiguriert kotlinx.serialization für die JSON-Konvertierung.
 * - Retrofit verbindet Base-URL, OkHttpClient und JSON-Converter.
 *
 * - Die projektspezifische Webservice-Schnittstelle bleibt außerhalb von Shared.
 *   Retrofit erzeugt daraus im jeweiligen Projekt den Client für den Webservice.
 */