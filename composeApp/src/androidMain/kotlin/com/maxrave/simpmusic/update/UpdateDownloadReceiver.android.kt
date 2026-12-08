package com.maxrave.simpmusic.update

import android.app.Activity
import android.app.DownloadManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle

private const val UPDATE_CHANNEL_ID = "earix_updates"
private const val UPDATE_NOTIFICATION_ID = 8176
private const val EXTRA_DOWNLOAD_ID = "earix_update_download_id"

/**
 * Turns a completed DownloadManager APK into a one-tap install notification.
 * Android still owns the final package-install confirmation screen.
 */
class UpdateDownloadReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
        val downloadId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
        if (downloadId < 0L) return

        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val query = DownloadManager.Query().setFilterById(downloadId)
        manager.query(query)?.use { cursor ->
            if (!cursor.moveToFirst()) return
            val statusColumn = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
            if (statusColumn < 0 ||
                cursor.getInt(statusColumn) != DownloadManager.STATUS_SUCCESSFUL
            ) return
        } ?: return

        val apkUri = manager.getUriForDownloadedFile(downloadId) ?: return
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(
            NotificationChannel(
                UPDATE_CHANNEL_ID,
                "Earix updates",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Download completion and installation of Earix updates"
            },
        )

        val installIntent =
            Intent(context, InstallDownloadedUpdateActivity::class.java).apply {
                putExtra(EXTRA_DOWNLOAD_ID, downloadId)
                data = Uri.parse("earix-update://install/$downloadId")
            }
        val pendingIntent =
            PendingIntent.getActivity(
                context,
                downloadId.toInt(),
                installIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val notification =
            Notification.Builder(context, UPDATE_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("Earix update downloaded")
                .setContentText("Tap here to install the update")
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_STATUS)
                .build()
        notificationManager.notify(UPDATE_NOTIFICATION_ID, notification)
    }
}

/** Opens Android's trusted package installer for the completed DownloadManager file. */
class InstallDownloadedUpdateActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val downloadId = intent.getLongExtra(EXTRA_DOWNLOAD_ID, -1L)
        if (downloadId >= 0L) {
            val manager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val apkUri = manager.getUriForDownloadedFile(downloadId)
            if (apkUri != null) {
                val installIntent =
                    Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(apkUri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                try {
                    startActivity(installIntent)
                } catch (_: Exception) {
                    // The system installer is the only supported installation path for normal apps.
                }
            }
        }
        finish()
    }
}
