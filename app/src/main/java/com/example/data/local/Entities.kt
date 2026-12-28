package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "form_projects")
data class FormProjectEntity(
    @PrimaryKey val formId: String,
    val title: String,
    val description: String,
    val schemaJson: String,
    val templateName: String,
    val status: String, // DRAFT, PUBLISHED, PAUSED
    val sourceUrl: String?,
    val publishedLongUrl: String?,
    val publishedShortUrl: String?,
    val responseSheetUrl: String?,
    val driveFolderUrl: String?,
    val responseCount: Int = 0,
    val lastSubmissionAt: Long? = null,
    val questionCount: Int = 0,
    val schemaVersion: Int = 1,
    val publishedSchemaHash: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val formId: String?,
    val action: String, // IMPORT, PUBLISH, UPDATE, UNPUBLISH, ERROR, SHORTEN, EXPORT
    val status: String, // SUCCESS, WARNING, ERROR
    val message: String,
    val createdAt: Long = System.currentTimeMillis()
)
