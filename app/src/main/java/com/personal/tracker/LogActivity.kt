package com.personal.tracker

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class LogActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_log)

        findViewById<com.google.android.material.button.MaterialButton>(R.id.btnRefresh).setOnClickListener {
            loadLogs()
        }
        loadLogs()
    }

    private fun loadLogs() {
        val db = DataRepository(this)
        val sb = StringBuilder()
        db.allKeys().forEach { sb.append("${it.ts}  [${it.app}]\n${it.content}\n\n") }
        db.allGps().forEach {
            val p = it.content.split(",")
            if (p.size >= 2) {
                sb.append("${it.ts}  GPS  ${p[0]}, ${p[1]} (precisión ${p.getOrNull(2) ?: "-"} m)\n")
            }
        }
        findViewById<android.widget.TextView>(R.id.tvLogs).text =
            sb.toString().ifEmpty { "(sin registros todavía)" }
    }
}