package de.rogallab.mobile.di

import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.article.ArticleEffect
import de.rogallab.mobile.ui.articles.ArticlesEffect
import de.rogallab.mobile.ui.news.NewsEffect
import org.koin.core.qualifier.named
import org.koin.dsl.module

// Zur Laufzeit fehlen auf der JVM die Typargumente. Die Qualifier
// unterscheiden deshalb die drei EffectDelegates.
val newsEffectQualifier = named("newsEffect")
val articlesEffectQualifier = named("articlesEffect")
val articleEffectQualifier = named("articleEffect")

fun effectModule() = module {

   // factory gibt jedem ViewModel einen eigenen Channel für seine Effects.
   factory<EffectDelegate<NewsEffect>>(newsEffectQualifier) {
      EffectDelegate<NewsEffect>()
   }

   factory<EffectDelegate<ArticlesEffect>>(articlesEffectQualifier) {
      EffectDelegate<ArticlesEffect>()
   }

   factory<EffectDelegate<ArticleEffect>>(articleEffectQualifier) {
      EffectDelegate<ArticleEffect>()
   }
}

/*
 * Didaktik
 * Jedes ViewModel braucht einen eigenen EffectDelegate. Ein gemeinsamer
 * Delegate würde Effects an den falschen Adapter liefern. Deshalb verwendet
 * Koin hier factory und nicht single.
 *
 * Alle Delegates haben dieselbe Klasse und unterscheiden sich nur im
 * Typargument. Zur Laufzeit ist dieses Argument nicht mehr vorhanden. Der
 * Qualifier gibt jeder Definition deshalb einen eigenen Namen.
 *
 * Lernziele
 * - Sie können gleichartige generische Abhängigkeiten in Koin unterscheiden.
 * - Sie können begründen, wann factory statt single passt.
 */
