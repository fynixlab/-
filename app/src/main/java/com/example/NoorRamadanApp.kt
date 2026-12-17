package com.example

import android.app.Application
import com.example.core.audio.QuranAudioService
import com.example.core.notifications.PrayerNotificationHelper
import com.example.data.backup.BackupManager
import com.example.data.local.NoorDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.NoorRepository
import com.example.data.sync.CloudSyncGateway
import com.example.data.sync.LocalOnlyCloudSyncGateway

class AppContainer(application: Application) {
    val database: NoorDatabase = NoorDatabase.getInstance(application)
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(application)
    val cloudSyncGateway: CloudSyncGateway = LocalOnlyCloudSyncGateway()
    val noorRepository: NoorRepository = NoorRepository(
        dao = database.noorDao(),
        cloudSyncGateway = cloudSyncGateway
    )
    val backupManager: BackupManager = BackupManager(
        dao = database.noorDao(),
        prefsRepo = preferencesRepository
    )
}

class NoorRamadanApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        PrayerNotificationHelper.ensureChannel(this)
        QuranAudioService.ensureAudioChannel(this)
    }
}
