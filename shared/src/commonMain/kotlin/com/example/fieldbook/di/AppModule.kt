package com.example.fieldbook.di

import androidx.room.RoomDatabase
import com.example.fieldbook.core.database.AppDatabase
import com.example.fieldbook.core.database.buildDatabase
import com.example.fieldbook.feature.visits.data.remote.FakeVisitApi
import com.example.fieldbook.feature.visits.data.remote.VisitApi
import com.example.fieldbook.feature.visits.data.repository.VisitRepositoryImpl
import com.example.fieldbook.feature.visits.data.sync.SyncEngine
import com.example.fieldbook.feature.visits.domain.repository.VisitRepository
import com.example.fieldbook.feature.visits.presentation.form.LogVisitViewModel
import com.example.fieldbook.feature.visits.presentation.list.TodayVisitsViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.Clock

fun appModule(databaseBuilder: RoomDatabase.Builder<AppDatabase>) = module {
    single<Clock> { Clock.System }
    single<CoroutineDispatcher> { Dispatchers.Default }
    // App-wide scope for background sync work; lives as long as the process.
    single<CoroutineScope> { CoroutineScope(SupervisorJob() + get<CoroutineDispatcher>()) }

    single { databaseBuilder.buildDatabase() }
    single { get<AppDatabase>().visitDao() }

    single { FakeVisitApi() } bind VisitApi::class
    single { SyncEngine(dao = get(), api = get(), clock = get(), scope = get()) }
    single<VisitRepository> { VisitRepositoryImpl(dao = get(), syncEngine = get(), fakeApi = get(), clock = get()) }

    viewModelOf(::TodayVisitsViewModel)
    viewModelOf(::LogVisitViewModel)
}

/** Call once per process from the platform host, before showing App(). Also starts sync. */
fun initKoin(databaseBuilder: RoomDatabase.Builder<AppDatabase>) {
    val koin = startKoin { modules(appModule(databaseBuilder)) }.koin
    koin.get<SyncEngine>().start()
}
