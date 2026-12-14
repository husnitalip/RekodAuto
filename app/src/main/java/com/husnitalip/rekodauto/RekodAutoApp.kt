package com.husnitalip.rekodauto

import android.app.Application
import com.husnitalip.rekodauto.notify.ReminderWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class RekodAutoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ReminderWorker.createChannel(this)
        ReminderWorker.schedule(this)
    }
}
