package com.personal.tracker

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object Sender {

    private fun post(url: String, body: String): Boolean {
        return try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.outputStream.use { it.write(body.toByteArray(StandardCharsets.UTF_8)) }
            val ok = conn.responseCode in 200..299
            conn.disconnect()
            ok
        } catch (e: Exception) {
            false
        }
    }

    private fun telegramSend(token: String, chatId: String, text: String): Boolean {
        return try {
            val url = "https://api.telegram.org/bot$token/sendMessage" +
                "?chat_id=" + URLEncoder.encode(chatId, "UTF-8") +
                "&text=" + URLEncoder.encode(text, "UTF-8")
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            val ok = conn.responseCode in 200..299
            conn.disconnect()
            ok
        } catch (e: Exception) {
            false
        }
    }

    private fun jsonKeys(entries: List<LogEntry>): JSONArray {
        val arr = JSONArray()
        entries.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("fecha", it.ts)
                    .put("aplicacion", it.app)
                    .put("contenido", it.content)
            )
        }
        return arr
    }

    private fun jsonGps(entries: List<LogEntry>): JSONArray {
        val arr = JSONArray()
        entries.forEach {
            val parts = it.content.split(",")
            if (parts.size >= 2) {
                arr.put(
                    JSONObject()
                        .put("id", it.id)
                        .put("fecha", it.ts)
                        .put("lat", parts[0].toDoubleOrNull() ?: 0.0)
                        .put("lon", parts[1].toDoubleOrNull() ?: 0.0)
                        .put("acc", parts.getOrNull(2)?.toDoubleOrNull() ?: 0.0)
                )
            }
        }
        return arr
    }

    private fun buildText(keys: List<LogEntry>, gps: List<LogEntry>): String {
        val sb = StringBuilder()
        keys.forEach { sb.append("[${it.ts}] ${it.app}: ${it.content}\n") }
        gps.forEach {
            val p = it.content.split(",")
            if (p.size >= 2) {
                sb.append("[${it.ts}] GPS: https://maps.google.com/?q=${p[0]},${p[1]}\n")
            }
        }
        return sb.toString().ifEmpty { "(sin registros nuevos)" }
    }

    data class SendResult(val sentKeys: List<Long>, val sentGps: List<Long>, val via: String, val ok: Boolean)

    fun sendPending(context: Context): SendResult {
        val db = DataRepository(context)
        val keys = db.pendingKeys()
        val gps = db.pendingGps()
        val sentKeys = keys.map { it.id }
        val sentGps = gps.map { it.id }

        val url = Prefs.serverUrl(context)
        val token = Prefs.telegramToken(context)
        val chat = Prefs.chatId(context)

        var ok = false
        var via = "nada configurado"

        if (url.isNotBlank()) {
            val body = JSONObject()
                .put("tipo", "registro")
                .put("teclado", jsonKeys(keys))
                .put("gps", jsonGps(gps))
                .toString()
            via = "servidor"
            ok = post(url, body)
        }
        if (!ok && token.isNotBlank() && chat.isNotBlank()) {
            via = "telegram"
            ok = telegramSend(token, chat, buildText(keys, gps))
        }

        if (ok) {
            db.markSent("keys_log", sentKeys)
            db.markSent("gps_log", sentGps)
        }
        return SendResult(sentKeys, sentGps, via, ok)
    }

    fun shareByEmail(context: Context) {
        val db = DataRepository(context)
        val file = File(context.getExternalFilesDir(null), "registros.csv")
        db.exportCsv(file)

        val uri: Uri? = try {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (e: Exception) {
            null
        }

        val body = buildText(db.allKeys(), db.allGps())

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (uri != null) "text/csv" else "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Mis registros Mi Tracker")
            putExtra(Intent.EXTRA_TEXT, body)
            if (uri != null) {
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(Intent.createChooser(intent, "Enviar mis registros"))
    }
}