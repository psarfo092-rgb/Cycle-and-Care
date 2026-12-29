package com.example.core

import android.app.Application
import com.example.data.CycleCareRepository
import com.example.data.db.AppDatabase
import com.example.notifications.ReminderScheduler

class AppContainer(application: Application) {
    val database: AppDatabase = AppDatabase.getInstance(application)
    val documentService: DocumentService = DocumentService(application)
    val repository: CycleCareRepository = CycleCareRepository(database, documentService)
    val securityManager: SecurityManager = SecurityManager(application)
    val backupService: BackupService = BackupService(application, database, documentService)
    val reportExportService: ReportExportService = ReportExportService(application)
    val reminderScheduler: ReminderScheduler = ReminderScheduler(application)
}

class CycleCareApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.reminderScheduler.ensureChannel()
    }
}
