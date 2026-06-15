package com.paytrack.simple.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.paytrack.simple.data.dao.PayTrackDao
import com.paytrack.simple.data.entity.*

@Database(
    entities = [
        WorkEntryEntity::class,
        ShiftEntity::class,
        MiscellaneousEntity::class,
        PaymentEntity::class,
        SettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PayTrackDatabase : RoomDatabase() {
    abstract fun dao(): PayTrackDao

    companion object {
        @Volatile
        private var INSTANCE: PayTrackDatabase? = null

        fun getDatabase(context: Context): PayTrackDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PayTrackDatabase::class.java,
                    "paytrack_simple_db"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
