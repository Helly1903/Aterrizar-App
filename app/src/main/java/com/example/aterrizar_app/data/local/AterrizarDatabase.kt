package com.example.aterrizar_app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FavoritoEntity::class,
        ReservaEntity::class,
        ChecklistItemEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AterrizarDatabase : RoomDatabase() {

    abstract fun aterrizarDao(): AterrizarDao

    companion object {
        @Volatile
        private var INSTANCE: AterrizarDatabase? = null

        fun getDatabase(context: Context): AterrizarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AterrizarDatabase::class.java,
                    "aterrizar_database"
                )
                    .addMigrations(MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE reservas ADD COLUMN remoteId TEXT DEFAULT NULL")
            }
        }
    }
}
