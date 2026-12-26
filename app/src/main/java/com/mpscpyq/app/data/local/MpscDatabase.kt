package com.mpscpyq.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ExamPaperEntity::class,
        QuestionEntity::class,
        TestAttemptEntity::class,
        AttemptResponseEntity::class,
        QuestionUserStateEntity::class,
        ImportBatchEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class MpscDatabase : RoomDatabase() {
    abstract fun questionDao(): QuestionDao
    abstract fun testDao(): TestDao

    companion object {
        @Volatile
        private var INSTANCE: MpscDatabase? = null

        fun getInstance(context: Context): MpscDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MpscDatabase::class.java,
                    "mpsc_pyq.db"
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
