package de.heldenakte.htbah

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.PowerManager

/** Keep only the user-initiated WebRTC session active when Android backgrounds the UI. */
class TableService : Service() {
    private var lock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val session = LiveTable.connection
        if (intent?.action == "leave" || session == null) {
            session?.leave()
            stopSelf(startId)
            return START_NOT_STICKY
        }
        val channel = "live-table"
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(channel, "master-mind", NotificationManager.IMPORTANCE_LOW)
        )
        val open = PendingIntent.getActivity(this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE)
        val leave = PendingIntent.getService(this, 1,
            Intent(this, TableService::class.java).setAction("leave"), PendingIntent.FLAG_IMMUTABLE)
        startForeground(8787, Notification.Builder(this, channel)
            .setSmallIcon(R.drawable.ic_hero)
            .setContentTitle("Hero Dossier · master-mind")
            .setContentText(tr("Direkte Tischverbindung aktiv", "Direct table session active"))
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, tr("Tisch verlassen", "Leave table"), leave).build())
            .build())
        // Bound battery use even if the device loses connectivity without a native callback.
        if (lock == null) {
            lock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "HeroDossier:LiveTable")
                .apply { acquire(4 * 60 * 60 * 1000L) }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        lock?.takeIf { it.isHeld }?.release()
        lock = null
        super.onDestroy()
    }
}
