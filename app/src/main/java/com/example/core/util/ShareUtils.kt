package com.example.core.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ShareUtils {
    fun copyToClipboard(context: Context, label: String, text: String, toastMessage: String = "تم النسخ إلى الحافظة") {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
    }

    fun shareText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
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
