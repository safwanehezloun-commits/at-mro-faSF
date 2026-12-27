package com.example

import android.app.Application
import com.example.data.local.FormStudioDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.remote.AppsScriptClient
import com.example.data.remote.GoogleFormsParser
import com.example.data.repository.FormStudioRepository

class FormStudioApp : Application() {
    lateinit var repository: FormStudioRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = FormStudioDatabase.getInstance(this)
        val settingsStore = SettingsDataStore(this)
        repository = FormStudioRepository(
            projectDao = database.formProjectDao(),
            auditLogDao = database.auditLogDao(),
            settingsStore = settingsStore,
            parser = GoogleFormsParser(),
            appsScriptClient = AppsScriptClient()
        )
    }
}
