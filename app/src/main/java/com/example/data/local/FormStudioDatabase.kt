package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [FormProjectEntity::class, AuditLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class FormStudioDatabase : RoomDatabase() {
    abstract fun formProjectDao(): FormProjectDao
    abstract fun auditLogDao(): AuditLogDao

    companion object {
        @Volatile
        private var INSTANCE: FormStudioDatabase? = null

        fun getInstance(context: Context): FormStudioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FormStudioDatabase::class.java,
                    "formstudio_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
