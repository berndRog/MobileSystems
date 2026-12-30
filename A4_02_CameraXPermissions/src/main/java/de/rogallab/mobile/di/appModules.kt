package de.rogallab.mobile.di

import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.domain.usecases.PhotoUcSave
import de.rogallab.mobile.domain.usecases.VideoUcFinish
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.images.IImageMediaStore
import de.rogallab.mobile.shared.domain.images.IVideoMediaStore
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.camerax.CameraEffect
import de.rogallab.mobile.ui.camerax.CameraViewModel
import de.rogallab.mobile.ui.videoviewer.VideoViewerViewModel
import org.koin.android.ext.koin.androidApplication
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

fun appModule(): Module = module {

   val tag = "<-appModule"

   Alog.i(tag, "single    -> AppTiming")
   single<AppTiming> { AppTiming() }

   // factory gibt dem ViewModel einen eigenen Channel für seine Effects.
   // Der Qualifier unterscheidet die Typargumente, die zur Laufzeit fehlen.
   Alog.i(tag, "factory -> EffectDelegate<CameraEffect>")
   val cameraEffectQualifier = named("CameraEffect")
   factory<EffectDelegate<CameraEffect>>(cameraEffectQualifier) { EffectDelegate() }

   Alog.i(tag, "factory   -> PhotoUcSave")
   factory<PhotoUcSave> {
      PhotoUcSave(
         _imageFileStorage = get<IImageFileStorage>(),
         _imageMediaStore = get<IImageMediaStore>(),
      )
   }

   Alog.i(tag, "factory   -> VideoUcFinish")
   factory<VideoUcFinish> {
      VideoUcFinish(
         _videoMediaStore = get<IVideoMediaStore>(),
      )
   }


   Alog.i(tag, "viewModel -> CameraViewModel")
   viewModel {
      CameraViewModel(
         application = androidApplication(),
         _imageFileStorage = get<IImageFileStorage>(),
         _videoMediaStore = get<IVideoMediaStore>(),
         _photoUcSave = get<PhotoUcSave>(),
         _videoUcFinish = get<VideoUcFinish>(),
         strings = get<IStringProvider>(),
         effectDelegate = get<EffectDelegate<CameraEffect>>(cameraEffectQualifier),
      )
   }
   // Jeder Visit übergibt seine Video-URI und erhält ein eigenes ViewModel.
   Alog.i(tag, "viewModel -> VideoViewerViewModel")
   viewModel { parameters ->
      VideoViewerViewModel(
         initialVideoUri = parameters.getOrNull<String>(),
      )
   }
}

/*
 * Didaktik
 * Das Modul verbindet die Klassen der App. Bildspeicher und MediaStore-Dienste
 * kommen aus den Modulen von Shared. Mit get fragt Koin nach dem passenden Typ.
 *
 * Die Use Cases sind factory. Sie halten keinen Zustand und sind schnell
 * erzeugt.
 *
 * Lernziele
 * - Sie können Use Cases und ViewModels über Koin verbinden.
 */
