package com.elurbano.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PendingReportEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ElUrbanoDatabase : RoomDatabase() {
    abstract fun pendingReportDao(): PendingReportDao

    companion object {
        @Volatile
        private var instance: ElUrbanoDatabase? = null

        fun getInstance(context: Context): ElUrbanoDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ElUrbanoDatabase::class.java,
                    "el_urbano.db"
                ).build().also { instance = it }
            }
    }
}
