package com.shadowstudiolabs.valentinecountdown

import android.app.Application

class ValentineApplication : Application() {

    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
