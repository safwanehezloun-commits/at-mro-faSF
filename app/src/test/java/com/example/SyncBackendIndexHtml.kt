package com.example

import com.example.core.util.ExportSanitizer
import com.example.data.remote.AppsScriptTemplates
import java.io.File

object SyncBackendIndexHtml {
    @JvmStatic
    fun main(args: Array<String>) {
        val html = AppsScriptTemplates.indexHtml
        val bytes = ExportSanitizer.toUtf8NoBomBytes(html)
        val targets = listOf(
            File("backend/Index.html"),
            File("app/src/main/assets/backend/Index.html")
        )
        targets.forEach { file ->
            file.parentFile?.mkdirs()
            file.writeBytes(bytes)
            println("Synced ${file.path} (${bytes.size} bytes)")
        }
    }
}
