package com.personal.tracker

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LogEntry(val id: Long, val ts: String, val app: String, val content: String)

class DataRepository(context: Context) : SQLiteOpenHelper(context, "tracker.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE keys_log (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "ts TEXT NOT NULL," +
                "app TEXT," +
                "content TEXT NOT NULL," +
                "sent INTEGER DEFAULT 0)"
        )
        db.execSQL(
            "CREATE TABLE gps_log (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "ts TEXT NOT NULL," +
                "lat REAL NOT NULL," +
                "lon REAL NOT NULL," +
                "acc REAL," +
                "sent INTEGER DEFAULT 0)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun insertKey(app: String, content: String) {
        val cv = ContentValues().apply {
            put("ts", now())
            put("app", app)
            put("content", content)
        }
        writableDatabase.insert("keys_log", null, cv)
    }

    fun insertGps(lat: Double, lon: Double, acc: Float) {
        val cv = ContentValues().apply {
            put("ts", now())
            put("lat", lat)
            put("lon", lon)
            put("acc", acc)
        }
        writableDatabase.insert("gps_log", null, cv)
    }

    fun pendingKeys(limit: Int = 200): List<LogEntry> = query("keys_log", limit)
    fun pendingGps(limit: Int = 100): List<LogEntry> = query("gps_log", limit)

    private fun query(table: String, limit: Int): List<LogEntry> {
        val out = mutableListOf<LogEntry>()
        val c = readableDatabase.rawQuery(
            "SELECT id, ts, app, content FROM $table WHERE sent = 0 ORDER BY id ASC LIMIT $limit",
            null
        )
        c.use {
            val iId = it.getColumnIndexOrThrow("id")
            val iTs = it.getColumnIndexOrThrow("ts")
            val iApp = it.getColumnIndexOrThrow("app")
            val iContent = it.getColumnIndexOrThrow("content")
            while (it.moveToNext()) {
                out.add(LogEntry(it.getLong(iId), it.getString(iTs), it.getString(iApp), it.getString(iContent)))
            }
        }
        return out
    }

    fun markSent(table: String, ids: List<Long>) {
        if (ids.isEmpty()) return
        val db = writableDatabase
        val placeholders = ids.joinToString(",") { "?" }
        db.execSQL("UPDATE $table SET sent = 1 WHERE id IN ($placeholders)", ids.toTypedArray())
    }

    fun deleteOld(days: Int = 14) {
        val cutoff = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(System.currentTimeMillis() - days * 86400000L))
        writableDatabase.execSQL("DELETE FROM keys_log WHERE ts < ?", arrayOf(cutoff))
        writableDatabase.execSQL("DELETE FROM gps_log WHERE ts < ?", arrayOf(cutoff))
    }

    fun allKeys(): List<LogEntry> = queryAll("keys_log")
    fun allGps(): List<LogEntry> = queryAll("gps_log")

    private fun queryAll(table: String): List<LogEntry> {
        val out = mutableListOf<LogEntry>()
        val c = readableDatabase.rawQuery(
            "SELECT id, ts, app, content FROM $table ORDER BY id DESC LIMIT 2000", null
        )
        c.use {
            val iId = it.getColumnIndexOrThrow("id")
            val iTs = it.getColumnIndexOrThrow("ts")
            val iApp = it.getColumnIndexOrThrow("app")
            val iContent = it.getColumnIndexOrThrow("content")
            while (it.moveToNext()) {
                out.add(LogEntry(it.getLong(iId), it.getString(iTs), it.getString(iApp), it.getString(iContent)))
            }
        }
        return out
    }

    fun exportCsv(file: File): File {
        file.parentFile?.mkdirs()
        file.bufferedWriter().use { w ->
            w.write("tipo,fecha,aplicacion,contenido\n")
            allKeys().reversed().forEach { w.write("teclado,${it.ts},${csv(it.app)},${csv(it.content)}\n") }
            allGps().reversed().forEach {
                w.write("gps,${it.ts},${it.app},${it.content}\n")
            }
        }
        return file
    }

    private fun csv(s: String?): String = "\"" + (s ?: "").replace("\"", "\"\"") + "\""

    private fun now(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
}