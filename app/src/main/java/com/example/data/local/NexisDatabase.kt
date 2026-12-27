package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE messages ADD COLUMN attachmentType TEXT")
        db.execSQL("ALTER TABLE messages ADD COLUMN attachmentMimeType TEXT")
    }
}

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        FeedbackEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class NexisDatabase : RoomDatabase() {
    abstract fun nexisDao(): NexisDao

    companion object {
        @Volatile
        private var instance: NexisDatabase? = null

        fun getInstance(context: Context): NexisDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NexisDatabase::class.java,
                    "nexis_local.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}
