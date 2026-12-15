package com.example.gestionbudget

import android.app.Application

/**
 * The Application object is created before any screen and lives as long as the app.
 * It's registered in AndroidManifest.xml (android:name=".GestionBudgetApplication"),
 * and it's the natural home for the AppContainer.
 */
class GestionBudgetApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
