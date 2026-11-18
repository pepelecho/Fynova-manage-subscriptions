package com.trama.fynova

import android.app.Application
import com.trama.fynova.di.AppContainer
import com.trama.fynova.notifications.ReminderNotifier

class FynovaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderNotifier.createChannel(this)
        container.startReminderSync()
    }
}
