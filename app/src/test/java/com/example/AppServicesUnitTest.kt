package com.example

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.di.AppContainer
import com.example.data.database.AppDatabase
import com.example.data.services.FeedbackSource
import com.example.data.services.FeedbackTone
import com.example.data.services.ImportMode
import com.example.data.services.ImportParserServiceImpl
import com.example.domain.entities.BeepSoundProfile
import com.example.domain.entities.ConferenceState
import com.example.domain.entities.ItemStatus
import com.example.ui.controllers.ConferenceViewModel
import com.example.ui.controllers.HistoryViewModel
import com.example.ui.controllers.ImportItemsViewModel
import com.example.ui.controllers.MainViewModel
import com.example.ui.controllers.PendingDialogState
import com.example.ui.widgets.NewTransferFormResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppServicesUnitTest {

    private fun awaitCondition(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(20L)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Condition not met within ${timeoutMs}ms", predicate())
    }

    @Test
    fun `room v1 to v2 migration succeeds with existing data and is idempotent`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `transfer_sessions` (`id` TEXT NOT NULL, `number` TEXT NOT NULL, `origin` TEXT NOT NULL, `destination` TEXT NOT NULL, `responsible` TEXT NOT NULL, `roomName` TEXT NOT NULL, `createdDate` TEXT NOT NULL, `createdTime` TEXT NOT NULL, `startedAtMillis` INTEGER NOT NULL, `expiresAtMillis` INTEGER, `status` TEXT NOT NULL, `isActive` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `transfer_items` (`id` TEXT NOT NULL, `transferId` TEXT NOT NULL, `code` TEXT NOT NULL, `barcodesJson` TEXT NOT NULL, `description` TEXT NOT NULL, `stockOrigin` INTEGER NOT NULL, `stockDestination` INTEGER NOT NULL, `expectedQty` INTEGER NOT NULL, `countedQty` INTEGER NOT NULL, `status` TEXT NOT NULL, `conferenceState` TEXT NOT NULL, `sequenceOrder` INTEGER, `isOutOfList` INTEGER NOT NULL, `variationNote` TEXT, `updatedAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transfer_items_transferId` ON `transfer_items` (`transferId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transfer_items_code` ON `transfer_items` (`code`)")
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `ean_catalog` (`barcode` TEXT NOT NULL, `itemCode` TEXT NOT NULL, `description` TEXT NOT NULL, `updatedAtMillis` INTEGER NOT NULL, PRIMARY KEY(`barcode`))",
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `snapshot_backups` (`id` TEXT NOT NULL, `transferId` TEXT NOT NULL, `label` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, `payloadJson` TEXT NOT NULL, PRIMARY KEY(`id`))",
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_snapshot_backups_transferId_createdAtMillis` ON `snapshot_backups` (`transferId`, `createdAtMillis`)")
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `variation_alerts` (`id` TEXT NOT NULL, `transferId` TEXT NOT NULL, `itemCode` TEXT NOT NULL, `description` TEXT NOT NULL, `detectedCategory` TEXT NOT NULL, `confirmedVariation` TEXT, `isOutOfList` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_variation_alerts_transferId_createdAtMillis` ON `variation_alerts` (`transferId`, `createdAtMillis`)")
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `audit_logs` (`id` TEXT NOT NULL, `transferId` TEXT NOT NULL, `action` TEXT NOT NULL, `details` TEXT NOT NULL, `source` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_audit_logs_createdAtMillis` ON `audit_logs` (`createdAtMillis`)")
                        db.execSQL(
                            "INSERT INTO `transfer_items` VALUES ('item1','t1','1001','[]','PRODUTO TESTE',10,2,5,5,'NORMAL','PENDENTE',NULL,0,NULL,1000)",
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        val rawDb = helper.writableDatabase
        AppDatabase.MIGRATION_1_2.migrate(rawDb)
        rawDb.close()

        val migrated = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
        runBlocking {
            val items = migrated.transferDao().getItemsForTransferOnce("t1")
            assertEquals(1, items.size)
            assertEquals("1001", items.first().code)
            assertEquals(0, items.first().displayOrder)
        }
        migrated.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `import parser handles zlib compressed pdf malformed binary image streams and preserves order`() = runBlocking {
        val parser = ImportParserServiceImpl()
        val textSample = """
            CODIGO DESCRICAO EST.ORIG EST.DEST QTD STATUS
            1001 PRODUTO ALFA 500ML 20 5 10 NORMAL
            1002 PRODUTO BETA 1L 12 2 4 CRITICO
            1003 PRODUTO GAMA 250G 8 1 6 NORMAL
        """.trimIndent()
        val parsed = parser.parseTextLines(textSample, "t1")
        assertEquals(listOf("1001", "1002", "1003"), parsed.map { it.code })
        assertEquals(listOf(0, 1, 2), parsed.map { it.displayOrder })

        val contentOperators = """
            BT
            1 0 0 1 40 740 Tm
            (1001 PRODUTO UM 10 2 5 NORMAL) Tj
            1 0 0 1 40 720 Tm
            (1002 PRODUTO DOIS 8 1 3 CRITICO) Tj
            ET
        """.trimIndent().toByteArray(Charsets.ISO_8859_1)

        val deflater = Deflater()
        deflater.setInput(contentOperators)
        deflater.finish()
        val zlibOut = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (!deflater.finished()) {
            val n = deflater.deflate(buf)
            zlibOut.write(buf, 0, n)
        }
        deflater.end()

        val fakeImageStream = ByteArray(128) { idx -> if (idx % 7 == 0) '('.code.toByte() else (idx and 0xFF).toByte() }
        val pdfBytes = ByteArrayOutputStream().apply {
            write("%PDF-1.4\n1 0 obj\n<< /Subtype /Image /Length 128 >>\nstream\n".toByteArray(Charsets.ISO_8859_1))
            write(fakeImageStream)
            write("\nendstream\nendobj\n2 0 obj\n<< /Length ${zlibOut.size()} /Filter /FlateDecode >>\nstream\n".toByteArray(Charsets.ISO_8859_1))
            write(zlibOut.toByteArray())
            write("\nendstream\nendobj\n%%EOF".toByteArray(Charsets.ISO_8859_1))
        }.toByteArray()

        val pdfItems = parser.parsePdfBytes(pdfBytes, "t_pdf")
        assertEquals(2, pdfItems.size)
        assertEquals(listOf("1001", "1002"), pdfItems.map { it.code })
        assertEquals(ItemStatus.CRITICO, pdfItems[1].status)

        val merged = parser.mergeItems(
            existing = pdfItems,
            incoming = parsed,
            mode = ImportMode.MERGE,
            transferId = "t_pdf",
        )
        assertEquals(3, merged.size)
        assertEquals(merged.size, merged.map { it.id }.distinct().size)
    }

    @Test
    fun `conference import history and feedback services run full cycle without crashes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)

        val mainVm = MainViewModel(
            settingsRepository = container.settingsRepository,
            transferRepository = container.transferRepository,
            historyRepository = container.historyRepository,
            catalogRepository = container.catalogRepository,
            auditRepository = container.auditRepository,
            feedbackService = container.feedbackService,
        )
        val confVm = ConferenceViewModel(
            transferRepository = container.transferRepository,
            catalogRepository = container.catalogRepository,
            historyRepository = container.historyRepository,
            auditRepository = container.auditRepository,
            settingsRepository = container.settingsRepository,
            feedbackService = container.feedbackService,
            variationDetector = container.variationDetectorService,
        )
        val importVm = ImportItemsViewModel(
            transferRepository = container.transferRepository,
            historyRepository = container.historyRepository,
            auditRepository = container.auditRepository,
            importParser = container.importParserService,
            feedbackService = container.feedbackService,
        )
        val historyVm = HistoryViewModel(
            transferRepository = container.transferRepository,
            historyRepository = container.historyRepository,
            auditRepository = container.auditRepository,
            feedbackService = container.feedbackService,
        )

        assertTrue(mainVm.verifyGuardPasswordSync("2222"))
        assertFalse(mainVm.verifyGuardPasswordSync("0000"))

        val uiCollectorJob = CoroutineScope(Dispatchers.Main).launch {
            confVm.uiState.collect {}
        }

        try {
            confVm.saveTransferForm(
                NewTransferFormResult(
                    origin = "Matriz 01",
                    destination = "Filial 05",
                    number = "4501",
                    responsible = "Carlos",
                    roomName = "Sala Teste",
                    durationMinutes = 60,
                ),
            )
            awaitCondition {
                runBlocking { container.transferRepository.getActiveSessionOnce()?.roomName == "Sala Teste" }
            }

            importVm.updatePastedText(
                """
                1001;REFRIGERANTE COCA COLA;10
                1002;ARROZ TIPO 1 5KG;4;CRITICO
                """.trimIndent(),
            )
            importVm.analyzePastedText()
            awaitCondition { importVm.uiState.value.previewItems.size == 2 }

            var importMsg = ""
            importVm.confirmImport { importMsg = it }
            awaitCondition { importMsg.contains("2") }

            val activeItems = runBlocking { container.transferRepository.getActiveItemsOnce() }
            assertEquals(2, activeItems.size)

            confVm.requestSaveItem(activeItems.first())
            awaitCondition { confVm.uiState.value.dialogState is PendingDialogState.VariationPrompt }

            confVm.confirmVariationAndProceed(activeItems.first(), "Coca Cola / Refrigerante", "Lata 350ml")
            awaitCondition { confVm.uiState.value.dialogState is PendingDialogState.SaveConfirm }

            val confirmDialog = confVm.uiState.value.dialogState as PendingDialogState.SaveConfirm
            confVm.confirmSaveItem(confirmDialog.item)
            awaitCondition {
                runBlocking {
                    container.transferRepository.getActiveItemsOnce()
                        .firstOrNull { it.code == "1001" }?.conferenceState == ConferenceState.CONFERIDO
                }
            }

            confVm.openCameraScanner()
            confVm.onCameraBarcodeDetected("1001", "Code 128", true)
            confVm.onCameraBarcodeDetected("9999999999999", "EAN-13", false)
            confVm.closeCameraScanner()
            shadowOf(Looper.getMainLooper()).idle()

            BeepSoundProfile.entries.forEach { profile ->
                container.feedbackService.previewProfile(profile, FeedbackTone.NOT_FOUND)
            }
            container.feedbackService.trigger(FeedbackTone.NOT_FOUND, FeedbackSource.CAMERA)

            var archivedMsg = ""
            historyVm.archiveActiveSnapshotNow { archivedMsg = it }
            awaitCondition { archivedMsg.isNotBlank() }

            val sessions = runBlocking { container.historyRepository.sessions.first() }
            assertNotNull(sessions.firstOrNull())
            historyVm.loadSessionForReadOnly(sessions.first().id)
            awaitCondition { !historyVm.readOnlyState.value.isLoading }
        } finally {
            uiCollectorJob.cancel()
        }
    }
}
