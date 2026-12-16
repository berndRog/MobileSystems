package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.local.IArticleDao
import de.rogallab.mobile.data.mapping.toArticle
import de.rogallab.mobile.data.mapping.toArticleRoomDto
import de.rogallab.mobile.domain.repositories.IArticleRepository
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.data.local.checkInserted
import de.rogallab.mobile.shared.data.local.checkDeleted
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class ArticleRepository(
   private val _articleDao: IArticleDao,
) : IArticleRepository {

   override fun observeAll(): Flow<Result<List<Article>>> =
      _articleDao.observeAll()
         .map { articleDtos ->
            // Überträgt Werte aus der Room-Zeile in die Domain-Entität.
            Result.success(articleDtos.map { articleDto -> articleDto.toArticle() })
         }
         .catch { throwable ->
            // Eine fachliche Auswertung erhält Flow-Fehler als Result.
            // Coroutine-Abbruch behält seine eigene Bedeutung.
            if (throwable is CancellationException) throw throwable
            emit(Result.failure(throwable))
         }

   override suspend fun save(article: Article): Result<Unit> =
      resultOf(
         block = {
            // Vor dem Speichern bildet das Repository
            // Article auf ArticleRoomDto ab.
            val rowId = _articleDao.save(article.toArticleRoomDto())
            checkInserted(rowId)
         }
      )

   override suspend fun remove(url: String): Result<Unit> =
      resultOf(
         block = {
            // Das DAO löscht den Datensatz anhand seiner URL.
            val rowsAffected = _articleDao.remove(url)
            // Null betroffene Zeilen sind kein erfolgreicher Löschvorgang,
            // etwa wenn der Artikel bereits aus Room entfernt wurde.
            checkDeleted(rowsAffected)
         }
      )
}

/*
 * Didaktik und Lernziele
 *
 * - ArticleRepository kapselt DAO und Mapping für die lokale Artikelsammlung.
 *   ViewModels arbeiten ausschließlich mit der Domain-Entität Article.
 *
 * - observeAll() bewahrt die Reaktivität von Room. save() und remove() sind
 *   dagegen einzelne suspendierende Schreiboperationen mit Result-Rückgabe.
 *
 * - Auch hier bleibt Coroutine-Cancellation erhalten und wird nicht in einen
 *   fachlich scheinenden Fehlerwert umgewandelt.
 *
 * Lernziele:
 *
 * - DTOs und Domain-Entitäten über ein Repository entkoppeln.
 * - Beobachtete Listenwerte von den Rückgaben einzelner
 *    Schreibzugriffe unterscheiden.
 */
