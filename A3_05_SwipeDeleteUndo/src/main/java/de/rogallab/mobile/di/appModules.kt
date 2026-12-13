package de.rogallab.mobile.di

import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.data.local.Seed
import de.rogallab.mobile.data.local.SeedDatabase
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.data.local.IPersonDao
import de.rogallab.mobile.shared.data.local.database.AppDatabasePerson
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.domain.IVisualRemoval
import de.rogallab.mobile.shared.ui.removal.VisualRemovalDelegate
import de.rogallab.mobile.ui.people.PersonValidator
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

fun appModule(): Module = module {

   single { AppTiming() }

    val tag = "<-appModule"

    Alog.i(tag, "single    -> Seed")
    single<Seed> {
        Seed(
           _imageFileStorage = get<IImageFileStorage>()
        )
    }

    Alog.i(tag, "single    -> SeedDatabase")
    single<SeedDatabase> {
        SeedDatabase(
           _personDao = get<IPersonDao>(),
           _database = get<AppDatabasePerson>(),
           _seed = get<Seed>()
        )
    }

    Alog.i(tag, "single    -> PersonRepository: IPersonRepository")
    single<IPersonRepository> {
        PersonRepository(
           _personDao = get<IPersonDao>()
        )
    }

    Alog.i(tag, "single    -> PersonValidator")
    single<PersonValidator> {
        PersonValidator(
           context = androidContext(),
        )
    }

    // VisualRemovalDelegate enthält temporären State und darf deshalb nicht
    // zwischen verschiedenen PeopleViewModel-Instanzen geteilt werden.
    Alog.i(tag, "factory   -> VisualRemovalDelegate: IVisualRemoval<Person>")
    factory<IVisualRemoval<Person>> {
        VisualRemovalDelegate<Person>(
           idOf = { person: Person -> person.id }
        )
    }

    Alog.i(tag, "viewModel -> PersonViewModel")
    viewModel { parameters ->
        PersonViewModel(
           personId = parameters.getOrNull<String>(),
           _repository = get<IPersonRepository>(),
           _stringProvider = get(),
           _validator = get<PersonValidator>(),
           _timing = get(),
           _effectDelegate = get<EffectDelegate<PersonEffect>>(personEffectQualifier),
        )
    }

    Alog.i(tag, "viewModel -> PeopleViewModel")
    viewModel {
        PeopleViewModel(
           _repository = get<IPersonRepository>(),
           _stringProvider = get(),
           _visualRemoval = get<IVisualRemoval<Person>>(),
           _timing = get(),
           _effectDelegate = get<EffectDelegate<PeopleEffect>>(peopleEffectQualifier),
        )
    }

}

/*
 * Didaktik und Lernziele
 *
 * - Koin stellt IVisualRemoval<Person> per Constructor Injection für das
 *   PeopleViewModel bereit. Das ViewModel kennt dadurch nur die Schnittstelle
 *   und nicht die konkrete Klasse VisualRemovalDelegate.
 *
 * - Für VisualRemovalDelegate wird bewusst factory statt single verwendet.
 *   Der Delegate enthält veränderlichen temporären Zustand. Jede Instanz eines
 *   PeopleViewModels benötigt deshalb ihren eigenen Delegate.
 *
 * - Dependency Injection und Delegation erfüllen unterschiedliche Aufgaben:
 *   DI bestimmt, welches Laufzeitobjekt bereitgestellt wird. Das ViewModel
 *   delegiert anschließend die Verwaltung des temporären Löschzustands durch
 *   explizite Methodenaufrufe an dieses Objekt.
 *
 * Lernziele:
 *
 * - Zustandsbehaftete Hilfsobjekte mit passendem Koin-Scope bereitstellen.
 * - Gegen Interfaces programmieren und konkrete Implementierungen per DI binden.
 * - Dependency Injection von Delegation als Entwurfsentscheidung unterscheiden.
 */
