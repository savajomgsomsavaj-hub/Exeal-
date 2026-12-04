package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [WorkbookEntity::class, FolderEntity::class],
    version = 2,
    exportSchema = false
)
abstract class GridmindDatabase : RoomDatabase() {
    abstract fun workbookDao(): WorkbookDao

    companion object {
        @Volatile
        private var instance: GridmindDatabase? = null

        fun getInstance(context: Context): GridmindDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GridmindDatabase::class.java,
                    "gridmind_offline.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}
