package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.BillDebtEntity
import com.example.data.model.BillPaymentEntity
import com.example.data.model.EquipmentEntity
import com.example.data.model.HouseholdSettingsEntity
import com.example.data.model.MaintenanceTaskEntity
import com.example.data.model.ServiceLogEntity

@Database(
    entities = [
        EquipmentEntity::class,
        MaintenanceTaskEntity::class,
        ServiceLogEntity::class,
        BillDebtEntity::class,
        BillPaymentEntity::class,
        HouseholdSettingsEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class RawatKuDatabase : RoomDatabase() {
    abstract fun rawatKuDao(): RawatKuDao

    companion object {
        @Volatile
        private var INSTANCE: RawatKuDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `maintenance_tasks` ADD COLUMN `calendarEventId` INTEGER")
                db.execSQL("ALTER TABLE `household_settings` ADD COLUMN `calendarAutoSync` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `household_settings` ADD COLUMN `selectedCalendarId` INTEGER")
                db.execSQL("ALTER TABLE `household_settings` ADD COLUMN `selectedCalendarName` TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `bill_debts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `linkedEquipmentId` INTEGER,
                        `creditorOrProvider` TEXT NOT NULL,
                        `totalAmount` INTEGER,
                        `installmentAmount` INTEGER NOT NULL,
                        `totalInstallments` INTEGER,
                        `initialPaidAmount` INTEGER NOT NULL,
                        `initialPaidCount` INTEGER NOT NULL,
                        `dueDayOfMonth` INTEGER,
                        `intervalMonths` INTEGER NOT NULL,
                        `nextDueDateMillis` INTEGER,
                        `reminderDaysBefore` INTEGER NOT NULL,
                        `isPaidOff` INTEGER NOT NULL,
                        `calendarEventId` INTEGER,
                        `notes` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        FOREIGN KEY(`linkedEquipmentId`) REFERENCES `equipment`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bill_debts_linkedEquipmentId` ON `bill_debts` (`linkedEquipmentId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bill_debts_nextDueDateMillis` ON `bill_debts` (`nextDueDateMillis`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `bill_payments` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `billDebtId` INTEGER NOT NULL,
                        `billTitle` TEXT NOT NULL,
                        `billType` TEXT NOT NULL,
                        `paymentDateMillis` INTEGER NOT NULL,
                        `yearMonth` TEXT NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `installmentNumber` INTEGER,
                        `paymentMethod` TEXT NOT NULL,
                        `performedByName` TEXT NOT NULL,
                        `receiptImagePath` TEXT,
                        `notes` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        FOREIGN KEY(`billDebtId`) REFERENCES `bill_debts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bill_payments_billDebtId` ON `bill_payments` (`billDebtId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bill_payments_yearMonth` ON `bill_payments` (`yearMonth`)")
            }
        }

        fun getInstance(context: Context): RawatKuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RawatKuDatabase::class.java,
                    "rawatku_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
