package com.example

import android.app.Application
import com.example.contacts.ContactsRepository
import com.example.data.local.AppDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.MessagingRepository
import com.example.notifications.NotificationHelper
import com.example.sms.SimManager
import com.example.sms.SmsSenderService
import com.example.sms.SystemSmsSyncManager

class AppContainer(application: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(application) }
    val messagingRepository: MessagingRepository by lazy { MessagingRepository(database) }
    val contactsRepository: ContactsRepository by lazy { ContactsRepository(application) }
    val simManager: SimManager by lazy { SimManager(application) }
    val smsSenderService: SmsSenderService by lazy {
        SmsSenderService(application, messagingRepository, simManager)
    }
    val systemSmsSyncManager: SystemSmsSyncManager by lazy {
        SystemSmsSyncManager(
            context = application,
            db = database,
            repository = messagingRepository,
            contactsRepository = contactsRepository,
            simManager = simManager
        )
    }
}

class LoveChatApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannel(this)
    }
}
