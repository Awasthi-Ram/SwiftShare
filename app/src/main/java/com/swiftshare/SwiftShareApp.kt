package com.swiftshare

import android.app.Application
import com.swiftshare.di.AppContainer

/**
 * SwiftShare Application class.
 * Holds the singleton AppContainer for DI.
 */
class SwiftShareApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
