package de.rogallab.mobile.shared.di

import de.rogallab.mobile.shared.data.local.io.ImageFileStorage
import de.rogallab.mobile.shared.data.local.io.ImageMediaStore
import de.rogallab.mobile.shared.data.local.io.VideoMediaStore
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.images.IImageMediaStore
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.images.IImageEdit
import de.rogallab.mobile.shared.domain.images.IVideoMediaStore
import de.rogallab.mobile.shared.ui.images.ImageEdit
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * Registriert Dateispeicher und MediaStore-Dienste als Singletons. Jede
 * Auflösung von IImageEdit erzeugt einen neuen Zustand für eine Editor-Session.
 * @param ioDispatcher Dispatcher für privaten Bildspeicher und Bildexport.
 *    Der Videodienst nutzt seinen eigenen Standard-Dispatcher.
 */
fun imageStorageModule(
   directoryName: String,
   ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) = module {

   val tag = "<-imageStorageModule"

   Alog.i(tag,"single    -> ImageFileStorage: IImageFileStorage,  directory=$directoryName")
   single<IImageFileStorage> {
      ImageFileStorage(
         context = androidContext(),
         directoryName = directoryName,
         ioDispatcher = ioDispatcher,
      )
   }

   Alog.i(tag,"single    -> ImageMediaStore: IImageMediaStore")
   single<IImageMediaStore> {
      ImageMediaStore(
         context = androidContext(),
         ioDispatcher = ioDispatcher,
      )
   }

   Alog.i(tag,"single    -> VideoMediaStore: IVideoMediaStore")
   single<IVideoMediaStore> {
      VideoMediaStore(context = androidContext())
   }

   Alog.i(tag,"factory   -> ImageEdit: IImageEdit")
   factory<IImageEdit> {
      ImageEdit(
         _imageFileStorage = get<IImageFileStorage>(),
      )
   }

}