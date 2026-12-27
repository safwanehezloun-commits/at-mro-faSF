package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FormProjectDao {
    @Query("SELECT * FROM form_projects ORDER BY updatedAt DESC")
    fun observeAllProjects(): Flow<List<FormProjectEntity>>

    @Query("SELECT * FROM form_projects WHERE formId = :formId LIMIT 1")
    fun observeProject(formId: String): Flow<FormProjectEntity?>

    @Query("SELECT * FROM form_projects WHERE formId = :formId LIMIT 1")
    suspend fun getProjectById(formId: String): FormProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(entity: FormProjectEntity)

    @Delete
    suspend fun deleteProject(entity: FormProjectEntity)

    @Query("DELETE FROM form_projects WHERE formId = :formId")
    suspend fun deleteById(formId: String)
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT 120")
    fun observeLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AuditLogEntity)

    @Query("DELETE FROM audit_logs")
    suspend fun clearAll()
}
