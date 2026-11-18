package com.trama.fynova

import android.app.Application
import com.trama.fynova.di.AppContainer

class FynovaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
