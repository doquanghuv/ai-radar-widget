package com.airadar.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.work.WorkInfo
import androidx.work.WorkManager

class MainActivity : AppCompatActivity() {

    private lateinit var editFeedUrl: EditText
    private lateinit var btnSaveSync: Button
    private lateinit var txtSyncStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        editFeedUrl = findViewById(R.id.edit_feed_url)
        btnSaveSync = findViewById(R.id.btn_save_sync)
        txtSyncStatus = findViewById(R.id.txt_sync_status)

        editFeedUrl.setText(RadarPrefs.getFeedUrl(this))
        refreshStatusText()

        RadarSyncWorker.schedulePeriodicSync(this)

        btnSaveSync.setOnClickListener {
            val url = editFeedUrl.text.toString().trim()
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                Toast.makeText(this, "URL phải bắt đầu bằng https:// hoặc http://", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            RadarPrefs.setFeedUrl(this, url)
            RadarSyncWorker.schedulePeriodicSync(this)

            btnSaveSync.isEnabled = false
            txtSyncStatus.text = "Đang đồng bộ dữ liệu..."

            val workRequest = RadarSyncWorker.enqueueOneTimeSync(this)
            WorkManager.getInstance(this)
                .getWorkInfoByIdLiveData(workRequest.id)
                .observe(this) { info ->
                    if (info != null && info.state.isFinished) {
                        btnSaveSync.isEnabled = true
                        refreshStatusText()
                        if (info.state == WorkInfo.State.SUCCEEDED) {
                            Toast.makeText(this, "Đã đồng bộ AI Radar!", Toast.LENGTH_SHORT).show()
                        }
                    }
                }

            val appWidgetId = intent?.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
            ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                setResult(RESULT_OK, resultValue)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatusText()
    }

    private fun refreshStatusText() {
        val status = RadarPrefs.getLastSyncStatus(this)
        txtSyncStatus.text = status.ifBlank { getString(R.string.config_status_empty) }
    }
}
