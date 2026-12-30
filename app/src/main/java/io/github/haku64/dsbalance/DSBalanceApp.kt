package io.github.haku64.dsbalance

import android.app.Application

class DSBalanceApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
