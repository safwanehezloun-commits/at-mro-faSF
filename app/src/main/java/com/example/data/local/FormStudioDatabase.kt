package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [FormProjectEntity::class, AuditLogEntity::class],
    version = 2,
    exportSchema = true
)
abstract class FormStudioDatabase : RoomDatabase() {
    abstract fun formProjectDao(): FormProjectDao
    abstract fun auditLogDao(): AuditLogDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE form_projects ADD COLUMN publishedSchemaHash TEXT")
            }
        }

        @Volatile
        private var INSTANCE: FormStudioDatabase? = null

        fun getInstance(context: Context): FormStudioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FormStudioDatabase::class.java,
                    "formstudio_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
