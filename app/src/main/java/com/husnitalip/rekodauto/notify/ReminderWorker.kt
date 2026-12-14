package com.husnitalip.rekodauto.notify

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
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.husnitalip.rekodauto.MainActivity
import com.husnitalip.rekodauto.R
import com.husnitalip.rekodauto.data.repo.GarageRepository
import com.husnitalip.rekodauto.data.repo.SettingsRepository
import com.husnitalip.rekodauto.domain.DueState
import com.husnitalip.rekodauto.domain.ReminderStatus
import com.husnitalip.rekodauto.util.Fmt
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.LocalDate
import java.util.concurrent.TimeUnit

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WorkerEntryPoint {
    fun garage(): GarageRepository
    fun settings(): SettingsRepository
}

/** Daily check that notifies about due / overdue reminders (at most every 3 days each). */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ep = EntryPointAccessors.fromApplication(applicationContext, WorkerEntryPoint::class.java)
        if (!ep.settings().notificationsOn() || !canNotify(applicationContext)) return Result.success()
        val garage = ep.garage()
        val today = LocalDate.now().toEpochDay()
        for (r in garage.activeReminders()) {
            val vehicle = garage.getVehicle(r.vehicleId) ?: continue
            val s = ReminderStatus.of(r, vehicle.currentOdometer)
            if (s.state != DueState.OVERDUE && s.state != DueState.DUE_SOON) continue
            if (r.lastNotifiedDay != null && today - r.lastNotifiedDay < 3) continue
            val detail = listOfNotNull(s.daysLeft?.let { Fmt.daysPhrase(it) }, s.kmLeft?.let { Fmt.kmPhrase(it) })
                .joinToString(" · ")
            val title = if (s.state == DueState.OVERDUE) "${r.title} is overdue" else "${r.title} due soon"
            post(applicationContext, r.id.toInt(), title, "${vehicle.displayName} — $detail")
            garage.saveReminder(r.copy(lastNotifiedDay = today))
        }
        return Result.success()
    }

    companion object {
        const val CHANNEL = "reminders"

        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork("reminder-check", ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun createChannel(context: Context) {
            val ch = NotificationChannel(CHANNEL, context.getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = context.getString(R.string.channel_reminders_desc) }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }

        private fun canNotify(context: Context): Boolean =
            (Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
                NotificationManagerCompat.from(context).areNotificationsEnabled()

        @android.annotation.SuppressLint("MissingPermission")
        private fun post(context: Context, id: Int, title: String, text: String) {
            val intent = PendingIntent.getActivity(
                context, id, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val n = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_car)
                .setColor(0xFFF5B13D.toInt())
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(intent)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(id, n)
        }
    }
}
