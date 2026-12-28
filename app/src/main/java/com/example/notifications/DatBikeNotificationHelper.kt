package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.AlertSeverity
import com.example.model.BikeAlertItem
import com.example.model.NavigationStep
import java.util.Calendar
import java.util.Locale

class DatBikeNotificationHelper(
    private val context: Context,
) {
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val navChannel = NotificationChannel(
                CHANNEL_NAVIGATION,
                "Chỉ đường đồng bộ lên xe",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Hiển thị hướng rẽ và khoảng cách đang đồng bộ sang màn hình xe Dat Bike."
                setShowBadge(false)
            }

            val alertChannel = NotificationChannel(
                CHANNEL_ALERTS,
                "Cảnh báo vận hành Dat Bike",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Cảnh báo pin yếu, nhiệt độ cao, vượt tốc độ và cảnh báo lộ trình."
                enableVibration(true)
            }

            notificationManager.createNotificationChannel(navChannel)
            notificationManager.createNotificationChannel(alertChannel)
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNavigationNotification(
        destination: String,
        step: NavigationStep,
        syncedToBike: Boolean,
    ) {
        if (!hasNotificationPermission()) return

        val distanceStr = formatDistanceMeters(step.distanceMeters)
        val syncTag = if (syncedToBike) "Đã đồng bộ lên xe" else "Chưa kết nối xe"
        val title = "${step.maneuver.labelVi} · $distanceStr"
        val body = buildString {
            if (step.roadName.isNotBlank()) {
                append(step.roadName)
                append(" · ")
            }
            if (destination.isNotBlank()) {
                append("Đích: ")
                append(destination)
                append(" · ")
            }
            append(syncTag)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_NAVIGATION)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setContentIntent(createLaunchPendingIntent())
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_NAV, notification)
        } catch (_: SecurityException) {
        }
    }

    fun cancelNavigationNotification() {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_NAV)
    }

    fun showAlertNotification(
        alert: BikeAlertItem,
        quietHoursEnabled: Boolean,
    ) {
        if (!hasNotificationPermission()) return
        val inQuietHours = quietHoursEnabled && isNightQuietHours()
        val syncSuffix = if (alert.syncedToBike) " · Đã đồng bộ lên xe" else ""

        val priority = when {
            inQuietHours && alert.severity != AlertSeverity.CRITICAL -> NotificationCompat.PRIORITY_LOW
            alert.severity == AlertSeverity.CRITICAL -> NotificationCompat.PRIORITY_MAX
            alert.severity == AlertSeverity.WARNING -> NotificationCompat.PRIORITY_HIGH
            else -> NotificationCompat.PRIORITY_DEFAULT
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(alert.title)
            .setContentText("${alert.message}$syncSuffix")
            .setStyle(NotificationCompat.BigTextStyle().bigText("${alert.message}$syncSuffix"))
            .setPriority(priority)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(createLaunchPendingIntent())

        if (inQuietHours && alert.severity != AlertSeverity.CRITICAL) {
            builder.setSilent(true)
        }

        try {
            val notifyId = (NOTIFICATION_ID_ALERT_BASE + (alert.id % 500)).toInt()
            NotificationManagerCompat.from(context).notify(notifyId, builder.build())
        } catch (_: SecurityException) {
        }
    }

    private fun createLaunchPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun isNightQuietHours(): Boolean {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return hour >= 22 || hour < 6
    }

    companion object {
        const val CHANNEL_NAVIGATION = "datbike_nav_channel"
        const val CHANNEL_ALERTS = "datbike_alert_channel"
        private const val NOTIFICATION_ID_NAV = 1001
        private const val NOTIFICATION_ID_ALERT_BASE = 2000

        fun formatDistanceMeters(meters: Int): String {
            return if (meters >= 1000) {
                String.format(Locale.forLanguageTag("vi-VN"), "%.1f km", meters / 1000f)
            } else {
                "$meters m"
            }
        }
    }
}
