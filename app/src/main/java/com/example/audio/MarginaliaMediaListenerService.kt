package com.example.audio

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class MarginaliaMediaListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        MediaSessionMonitor.notifyListenerStateChanged()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        MediaSessionMonitor.notifyListenerStateChanged()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        MediaSessionMonitor.notifyListenerStateChanged()
    }
}
