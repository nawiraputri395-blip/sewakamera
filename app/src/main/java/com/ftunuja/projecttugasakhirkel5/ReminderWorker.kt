package com.ftunuja.projecttugasakhirkel5

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.text.SimpleDateFormat
import java.util.*

class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val now = Calendar.getInstance()
        val hour = now.get(Calendar.HOUR_OF_DAY)
        
        // Hanya jalan pada jam 6 pagi atau jam 12 siang
        if (hour != 6 && hour != 12) {
            return Result.success()
        }

        val prefs = applicationContext.getSharedPreferences("reminder_prefs", Context.MODE_PRIVATE)
        val todayStr = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(now.time)
        val lastNotifKey = "last_notif_${todayStr}_$hour"
        
        if (prefs.getBoolean(lastNotifKey, false)) {
            return Result.success()
        }

        TransactionRepository.init(applicationContext)
        val transactions = TransactionRepository.getTransactions()
        
        val calToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val calTomorrow = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }

        val formats = arrayOf("dd/MM/yyyy", "d/M/yyyy", "dd-MM-yyyy", "yyyy-MM-dd")
        val dueToday = mutableListOf<Transaction>()
        val dueTomorrow = mutableListOf<Transaction>()

        transactions.forEach { t ->
            val status = t.status?.uppercase()?.trim() ?: ""
            if (status != "BERLANGSUNG" && status != "PROSES") return@forEach
            
            for (format in formats) {
                try {
                    val sdf = SimpleDateFormat(format, Locale.getDefault())
                    val dateStr = t.endDate ?: ""
                    if (dateStr.isEmpty()) continue
                    val date = sdf.parse(dateStr)
                    if (date != null) {
                        val endCal = Calendar.getInstance().apply { time = date; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
                        
                        if (endCal.timeInMillis == calToday.timeInMillis) {
                            dueToday.add(t)
                            break
                        } else if (endCal.timeInMillis == calTomorrow.timeInMillis) {
                            dueTomorrow.add(t)
                            break
                        }
                    }
                } catch (e: Exception) {}
            }
        }

        if (dueToday.isNotEmpty() || dueTomorrow.isNotEmpty()) {
            showDetailedNotification(dueToday, dueTomorrow)
            prefs.edit().putBoolean(lastNotifKey, true).apply()
        }

        return Result.success()
    }

    private fun showDetailedNotification(today: List<Transaction>, tomorrow: List<Transaction>) {
        val channelId = "rental_reminder_channel"
        createNotificationChannel(channelId)

        val intent = Intent(applicationContext, DashboardActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(applicationContext, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        val sb = StringBuilder()
        if (today.isNotEmpty()) {
            sb.append("HARI INI: ")
            sb.append(today.joinToString(", ") { "${it.cameraName} (${it.customerName})" })
        }
        if (tomorrow.isNotEmpty()) {
            if (sb.isNotEmpty()) sb.append("\n")
            sb.append("BESOK: ")
            sb.append(tomorrow.joinToString(", ") { "${it.cameraName} (${it.customerName})" })
        }

        val message = sb.toString()
        val builder = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle("Jadwal Pengembalian Kamera")
            .setContentText(if (today.isNotEmpty()) "Ada kamera kembali hari ini!" else "Ada kamera kembali besok!")
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        with(NotificationManagerCompat.from(applicationContext)) {
            try { notify(101, builder.build()) } catch (e: SecurityException) {}
        }
    }

    private fun createNotificationChannel(channelId: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Pengingat Rental"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(channelId, name, importance).apply {
                description = "Channel notifikasi pengembalian kamera"
            }
            val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}
