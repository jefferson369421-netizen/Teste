package com.example.core.di

import android.content.Context
import com.example.data.database.AppDatabase
import com.example.data.repositories.AuditRepository
import com.example.data.repositories.CatalogRepository
import com.example.data.repositories.DataStoreSettingsRepository
import com.example.data.repositories.HistoryRepository
import com.example.data.repositories.RoomAuditRepository
import com.example.data.repositories.RoomCatalogRepository
import com.example.data.repositories.RoomHistoryRepository
import com.example.data.repositories.RoomTransferRepository
import com.example.data.repositories.SettingsRepository
import com.example.data.repositories.TransferRepository
import com.example.data.services.AndroidFeedbackService
import com.example.data.services.FeedbackService
import com.example.data.services.ImportParserServiceImpl
import com.example.data.services.VariationDetectorServiceImpl

/**
 * Contêiner de Injeção de Dependências com banco Room, DataStore Preferences e serviços nativos.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }

    val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(appContext)
    }

    val transferRepository: TransferRepository by lazy {
        RoomTransferRepository(database.transferDao())
    }

    val catalogRepository: CatalogRepository by lazy {
        RoomCatalogRepository(database.catalogDao())
    }

    val historyRepository: HistoryRepository by lazy {
        RoomHistoryRepository(
            transferDao = database.transferDao(),
            backupDao = database.backupAndAuditDao(),
        )
    }

    val auditRepository: AuditRepository by lazy {
        RoomAuditRepository(database.backupAndAuditDao())
    }

    val feedbackService: FeedbackService by lazy {
        AndroidFeedbackService(
            context = appContext,
            settingsRepository = settingsRepository,
        )
    }

    val variationDetectorService: VariationDetectorServiceImpl by lazy {
        VariationDetectorServiceImpl()
    }

    val importParserService: ImportParserServiceImpl by lazy {
        ImportParserServiceImpl()
    }
}
