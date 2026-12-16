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

// resultOf liefert Fehler als Result.failure und wirft Cancellation weiter. Die
// check-Funktionen erkennen einen Write ohne Wirkung.
class ArticleRepository(
   private val _articleDao: IArticleDao,
) : IArticleRepository {

   override fun observeAll(): Flow<Result<List<Article>>> =
      _articleDao.observeAll()
         .map { articleDtos ->
            Result.success(articleDtos.map { articleDto -> articleDto.toArticle() })
         }
         .catch { throwable ->
            // Ein Abbruch der Coroutine ist kein Lesefehler.
            if (throwable is CancellationException) throw throwable
            emit(Result.failure(throwable))
         }

   override suspend fun save(article: Article): Result<Unit> =
      resultOf(
         block = {
            val rowId = _articleDao.save(article.toArticleRoomDto())
            checkInserted(rowId)
         }
      )

   override suspend fun remove(url: String): Result<Unit> =
      resultOf(
         block = {
            val rowsAffected = _articleDao.remove(url)
            checkDeleted(rowsAffected)
         }
      )
}

/*
 * Didaktik
 * Das Repository ist die Grenze zwischen Domain und Room. Nach außen arbeitet
 * es mit Article, nach innen mit ArticleRoomDto. ViewModels kennen dadurch
 * weder SQL noch Tabellen.
 *
 * Beobachten und Schreiben liegen hier in einer Klasse. Die Liste zeigt ganze
 * Artikel und braucht kein eigenes Modell. Ein getrenntes ReadModel wie in
 * A5_01 hätte deshalb keine eigene Aufgabe.
 *
 * observeAll liefert einen Flow. Ein Fehler würde ihn mit einer Exception
 * beenden. catch macht daraus ein Fehler-Result. Die Writes laufen einmal und
 * liefern ein einzelnes Result.
 *
 * Lernziele
 * - Sie können Fehler an der Grenze zu Room in ein Result umwandeln.
 * - Sie können einen Flow von einem einmaligen Write unterscheiden.
 */
