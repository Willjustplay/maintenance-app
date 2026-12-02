package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.EquipmentEntity
import com.example.data.model.HouseholdSettingsEntity
import com.example.data.model.MaintenanceTaskEntity
import com.example.data.model.ServiceLogEntity

@Database(
    entities = [
        EquipmentEntity::class,
        MaintenanceTaskEntity::class,
        ServiceLogEntity::class,
        HouseholdSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RawatKuDatabase : RoomDatabase() {
    abstract fun rawatKuDao(): RawatKuDao

    companion object {
        @Volatile
        private var INSTANCE: RawatKuDatabase? = null

        fun getInstance(context: Context): RawatKuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RawatKuDatabase::class.java,
                    "rawatku_database"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
