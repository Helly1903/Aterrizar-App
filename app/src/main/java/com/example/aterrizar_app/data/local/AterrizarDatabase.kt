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
        ChecklistItemEntity::class,
        UsuarioEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AterrizarDatabase : RoomDatabase() {

    abstract fun aterrizarDao(): AterrizarDao
    abstract fun usuarioDao(): UsuarioDao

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
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE reservas ADD COLUMN remoteId TEXT DEFAULT NULL")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE reservas ADD COLUMN usuarioId TEXT NOT NULL DEFAULT ''"
                )
                database.execSQL(
                    "CREATE TABLE favoritos_nuevo (" +
                        "usuarioId TEXT NOT NULL DEFAULT '', " +
                        "destinoId INTEGER NOT NULL, " +
                        "PRIMARY KEY(usuarioId, destinoId))"
                )
                database.execSQL(
                    "INSERT INTO favoritos_nuevo(usuarioId, destinoId) " +
                        "SELECT '', destinoId FROM favoritos"
                )
                database.execSQL("DROP TABLE favoritos")
                database.execSQL("ALTER TABLE favoritos_nuevo RENAME TO favoritos")
                database.execSQL(
                    "CREATE TABLE usuarios (" +
                        "id TEXT NOT NULL, " +
                        "correo TEXT NOT NULL, " +
                        "correoNormalizado TEXT NOT NULL, " +
                        "contrasenaHash TEXT NOT NULL, " +
                        "sal TEXT NOT NULL, " +
                        "PRIMARY KEY(id))"
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX index_usuarios_correoNormalizado " +
                        "ON usuarios(correoNormalizado)"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE reservas ADD COLUMN fotoEquipajePath TEXT DEFAULT NULL"
                )
            }
        }
    }
}
