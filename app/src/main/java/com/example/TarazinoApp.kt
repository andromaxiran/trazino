package com.example

import android.app.Application
import com.example.data.local.TarazinoDatabase
import com.example.data.preferences.PreferencesManager
import com.example.data.repository.TarazinoRepository
import com.example.domain.FinancialAdvisorProvider
import com.example.domain.OfflineFinancialAdvisorEngine

class AppContainer(application: Application) {
    private val database: TarazinoDatabase by lazy { TarazinoDatabase.getInstance(application) }
    val repository: TarazinoRepository by lazy { TarazinoRepository(database.dao()) }
    val preferencesManager: PreferencesManager by lazy { PreferencesManager(application) }
    val advisorProvider: FinancialAdvisorProvider by lazy { OfflineFinancialAdvisorEngine() }
}

class TarazinoApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
