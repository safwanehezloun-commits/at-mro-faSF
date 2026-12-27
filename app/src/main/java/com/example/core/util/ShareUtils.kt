package com.example.core.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.remote.BackendExportFile
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ShareUtils {
    fun copyToClipboard(
        context: Context,
        label: String,
        text: String,
        toastMessage: String = "تم النسخ إلى الحافظة",
        sanitize: Boolean = true
    ) {
        val out = if (sanitize) ExportSanitizer.clean(text) else text
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, out))
        Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
    }

    fun shareText(
        context: Context,
        title: String,
        text: String,
        sanitize: Boolean = true
    ) {
        val out = if (sanitize) ExportSanitizer.clean(text) else text
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, out)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun shareFile(
        context: Context,
        fileName: String,
        content: String,
        mimeType: String = "text/plain",
        sanitize: Boolean = true
    ) {
        val bytes = if (sanitize) ExportSanitizer.toUtf8NoBomBytes(content) else content.toByteArray(Charsets.UTF_8)
        shareBytesFile(context, fileName, bytes, mimeType)
    }

    fun shareBytesFile(
        context: Context,
        fileName: String,
        bytes: ByteArray,
        mimeType: String
    ) {
        runCatching {
            val safeName = fileName.replace(Regex("""[^a-zA-Z0-9._\-\u0600-\u06FF ]"""), "_").ifBlank { "export.bin" }
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val target = File(exportDir, safeName)
            target.writeBytes(bytes)

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_SUBJECT, safeName)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, safeName))
        }.onFailure {
            Toast.makeText(context, "تعذر مشاركة الملف.", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Packages backend files into a deterministic UTF-8 (no BOM, LF) ZIP archive.
     */
    fun buildBackendZipBytes(files: List<BackendExportFile>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            files.forEach { file ->
                val entry = ZipEntry(file.fileName).apply { time = 0L }
                zos.putNextEntry(entry)
                zos.write(file.utf8NoBomBytes)
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    fun openExternalUrl(context: Context, url: String) {
        runCatching {
            val uri = Uri.parse(url)
            if (uri.scheme == "https" || uri.scheme == "http") {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
            } else {
                Toast.makeText(context, "رابط غير مدعوم.", Toast.LENGTH_SHORT).show()
            }
        }.onFailure {
            Toast.makeText(context, "تعذر فتح الرابط في المتصفح.", Toast.LENGTH_SHORT).show()
        }
    }

    fun formatTimestamp(millis: Long?): String {
        if (millis == null || millis <= 0L) return "—"
        val formatter = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault())
        return formatter.format(Date(millis))
    }
}
