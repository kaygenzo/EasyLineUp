/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.application

import android.location.Geocoder
import com.telen.easylineup.HomeViewModel
import com.telen.easylineup.dashboard.DashboardViewModel
import com.telen.easylineup.domain.ports.Clock
import com.telen.easylineup.domain.ports.DemoDataSource
import com.telen.easylineup.domain.ports.StoredImages
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.ExportFileWriter
import com.telen.easylineup.domain.ports.GeocodingProvider
import com.telen.easylineup.domain.ports.ImportFileReader
import com.telen.easylineup.domain.ports.PhoneNumberValidator
import com.telen.easylineup.domain.ports.StringResourcesProvider
import com.telen.easylineup.lineup.LineupRosterUseCases
import com.telen.easylineup.lineup.LineupViewModel
import com.telen.easylineup.lineup.create.LineupCreationViewModel
import com.telen.easylineup.lineup.edition.LineupEditionViewModel
import com.telen.easylineup.login.LoginViewModel
import com.telen.easylineup.player.PlayerViewModel
import com.telen.easylineup.settings.SettingsViewModel
import com.telen.easylineup.splashscreen.SplashViewModel
import com.telen.easylineup.team.TeamViewModel
import com.telen.easylineup.team.createTeam.SetupViewModel
import com.telen.easylineup.tournaments.list.LineupListViewModel
import com.telen.easylineup.tournaments.statistics.TournamentStatisticsViewModel
import com.telen.easylineup.utils.AnalyticsTracker
import com.telen.easylineup.utils.DispatcherProviderImpl
import com.telen.easylineup.utils.ExportFileWriterImpl
import com.telen.easylineup.utils.FirebaseAnalyticsTracker
import com.telen.easylineup.utils.GeocodingProviderImpl
import com.telen.easylineup.utils.ImageStore
import com.telen.easylineup.utils.ImageStoreImpl
import com.telen.easylineup.utils.ImageMaintenanceWorker
import com.telen.easylineup.utils.ImportFileReaderImpl
import com.telen.easylineup.utils.LineupPdfWriter
import com.telen.easylineup.utils.LineupPdfWriterImpl
import com.telen.easylineup.utils.PhoneNumberValidatorImpl
import com.telen.easylineup.utils.AssetDemoDataSource
import com.telen.easylineup.utils.SharedPreferencesUserPreferencesStore
import com.telen.easylineup.utils.StringResourcesProviderImpl
import com.telen.easylineup.utils.UserPreferencesStore
import com.telen.easylineup.utils.WallClock
import org.koin.androidx.viewmodel.dsl.viewModelOf
import org.koin.androidx.workmanager.dsl.workerOf
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val appModules = module {
    single<DispatcherProvider> { DispatcherProviderImpl() }
    single<Clock> { WallClock() }
    single<StringResourcesProvider> { StringResourcesProviderImpl(get()) }
    single<GeocodingProvider> { GeocodingProviderImpl(Geocoder(get())) }
    single<PhoneNumberValidator> { PhoneNumberValidatorImpl() }
    single { ImageStoreImpl(get()) }
    single<ImageStore> { get<ImageStoreImpl>() }
    single<StoredImages> { get<ImageStoreImpl>() }
    workerOf(::ImageMaintenanceWorker)
    single<ExportFileWriter> { ExportFileWriterImpl(get(), get()) }
    single<UserPreferencesStore> { SharedPreferencesUserPreferencesStore(get()) }
    single<ImportFileReader> { ImportFileReaderImpl(get(), get()) }
    single<DemoDataSource> { AssetDemoDataSource(get()) }
    single<LineupPdfWriter> { LineupPdfWriterImpl(get(), get(), get()) }
    single<AnalyticsTracker> { FirebaseAnalyticsTracker(get()) }
    factoryOf(::LineupRosterUseCases)

    // Every ViewModel in the app is constructor-injected and registered explicitly here -
    // no ViewModel resolves its own dependencies via KoinComponent/by inject().
    viewModelOf(::SettingsViewModel)
    viewModelOf(::SetupViewModel)
    viewModelOf(::TeamViewModel)
    viewModelOf(::PlayerViewModel)
    viewModelOf(::DashboardViewModel)
    viewModelOf(::LineupCreationViewModel)
    viewModelOf(::LineupEditionViewModel)
    viewModelOf(::TournamentStatisticsViewModel)
    viewModelOf(::LineupListViewModel)
    viewModelOf(::LineupViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::LoginViewModel)
    viewModelOf(::SplashViewModel)
}
