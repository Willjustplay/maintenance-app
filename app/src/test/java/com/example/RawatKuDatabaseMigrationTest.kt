package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.RawatKuDatabase
import com.example.data.model.BillDebtEntity
import com.example.data.model.BillDebtType
import com.example.data.repository.RawatKuRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RawatKuDatabaseMigrationTest {

    @Test
    fun `migration 1 to 2 preserves existing data and supports bills, payments, and backup v2`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_v1_v2.db"
        context.deleteDatabase(dbName)

        // Create a genuine v1 schema database matching RawatKu v1.0
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqlite.execSQL(
            """
            CREATE TABLE `equipment` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `brandOrLocation` TEXT NOT NULL,
                `currentOdometerKm` INTEGER,
                `notes` TEXT NOT NULL,
                `createdAtMillis` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE `maintenance_tasks` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `equipmentId` INTEGER NOT NULL,
                `title` TEXT NOT NULL,
                `intervalDays` INTEGER NOT NULL,
                `intervalKm` INTEGER,
                `lastServiceDateMillis` INTEGER,
                `nextDueDateMillis` INTEGER NOT NULL,
                `nextDueKm` INTEGER,
                `estimatedCost` INTEGER NOT NULL,
                `reminderDaysBefore` INTEGER NOT NULL,
                `notes` TEXT NOT NULL,
                FOREIGN KEY(`equipmentId`) REFERENCES `equipment`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        sqlite.execSQL("CREATE INDEX `index_maintenance_tasks_equipmentId` ON `maintenance_tasks` (`equipmentId`)")
        sqlite.execSQL("CREATE INDEX `index_maintenance_tasks_nextDueDateMillis` ON `maintenance_tasks` (`nextDueDateMillis`)")
        sqlite.execSQL(
            """
            CREATE TABLE `service_logs` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `equipmentId` INTEGER NOT NULL,
                `taskId` INTEGER,
                `equipmentName` TEXT NOT NULL,
                `taskTitle` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `serviceDateMillis` INTEGER NOT NULL,
                `yearMonth` TEXT NOT NULL,
                `cost` INTEGER NOT NULL,
                `odometerKm` INTEGER,
                `notes` TEXT NOT NULL,
                `receiptImagePath` TEXT,
                `performedByName` TEXT NOT NULL,
                `createdAtMillis` INTEGER NOT NULL,
                FOREIGN KEY(`equipmentId`) REFERENCES `equipment`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        sqlite.execSQL("CREATE INDEX `index_service_logs_equipmentId` ON `service_logs` (`equipmentId`)")
        sqlite.execSQL("CREATE INDEX `index_service_logs_yearMonth` ON `service_logs` (`yearMonth`)")
        sqlite.execSQL(
            """
            CREATE TABLE `household_settings` (
                `id` INTEGER NOT NULL,
                `householdName` TEXT NOT NULL,
                `activeMemberName` TEXT NOT NULL,
                `membersCsv` TEXT NOT NULL,
                `monthlyTotalBudget` INTEGER NOT NULL,
                `categoryBudgetsJson` TEXT NOT NULL,
                `remindersEnabled` INTEGER NOT NULL,
                `reminderDaysCsv` TEXT NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            "INSERT INTO `equipment` (`id`, `name`, `category`, `brandOrLocation`, `notes`, `createdAtMillis`) VALUES (1, 'Motor Vario', 'VEHICLE', 'Garasi', '', 1700000000000)"
        )
        sqlite.execSQL(
            "INSERT INTO `household_settings` (`id`, `householdName`, `activeMemberName`, `membersCsv`, `monthlyTotalBudget`, `categoryBudgetsJson`, `remindersEnabled`, `reminderDaysCsv`) VALUES (1, 'Rumah Budi', 'Budi', 'Budi,Sari', 1500000, '', 1, '7,3,1')"
        )
        sqlite.version = 1
        sqlite.close()

        // Open with Room v2 + MIGRATION_1_2 (Room validates exact schema!)
        val roomDb = Room.databaseBuilder(context, RawatKuDatabase::class.java, dbName)
            .addMigrations(RawatKuDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

        try {
            val dao = roomDb.rawatKuDao()
            val repo = RawatKuRepository(dao, context)

            // Existing v1 data preserved
            val eqList = dao.getAllEquipmentOnce()
            assertEquals(1, eqList.size)
            assertEquals("Motor Vario", eqList.first().name)
            assertEquals("Rumah Budi", dao.getSettingsOnce()?.householdName)

            // Create installment linked to existing equipment with prior progress (already paid 2 of 3)
            val billId = repo.addOrUpdateBillDebt(
                BillDebtEntity(
                    title = "Cicilan Motor Vario",
                    type = BillDebtType.INSTALLMENT.id,
                    linkedEquipmentId = 1L,
                    totalAmount = 3_000_000L,
                    installmentAmount = 1_000_000L,
                    totalInstallments = 3,
                    initialPaidAmount = 2_000_000L,
                    initialPaidCount = 2,
                    dueDayOfMonth = 5,
                    intervalMonths = 1,
                    nextDueDateMillis = 1_796_200_000_000L
                )
            )
            val savedBill = dao.getBillDebtById(billId)!!
            assertFalse(savedBill.isPaidOff)

            // Record final 3rd payment -> automatically marks paid off!
            val updatedBill = repo.recordBillPayment(
                bill = savedBill,
                paymentDateMillis = 1_796_200_000_000L,
                amount = 1_000_000L,
                paymentMethod = "Transfer",
                notes = "Pelunasan",
                receiptImagePath = null,
                performedByName = "Budi"
            )
            assertTrue(updatedBill.isPaidOff)
            val payments = dao.getBillPaymentsForDebtOnce(billId)
            assertEquals(1, payments.size)
            assertEquals(3, payments.first().installmentNumber)

            // Export v2 JSON and re-import round-trip
            val backupJson = repo.exportHouseholdBackupJson()
            assertTrue(backupJson.contains("\"version\": 2"))
            assertTrue(backupJson.contains("Cicilan Motor Vario"))

            val importResult = repo.importHouseholdBackupJson(backupJson)
            assertTrue(importResult.isSuccess)
            assertEquals(1 to 1, importResult.getOrNull())
            assertEquals(1, dao.getAllBillDebtsOnce().size)
            assertEquals(1, dao.getAllBillPaymentsOnce().size)
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
