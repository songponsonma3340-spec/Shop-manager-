package com.example

import android.app.Application
import com.example.billing.PlayBillingManager
import com.example.data.local.AppDatabase
import com.example.data.local.SessionPreferences
import com.example.data.repository.MenuCostRepository
import com.example.data.repository.PdpaRepository
import com.example.data.repository.ShopOperationsRepository

class MenuCostApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val sessionPreferences: SessionPreferences by lazy { SessionPreferences(this) }
    val playBillingManager: PlayBillingManager by lazy { PlayBillingManager(this) }

    val operationsRepository: ShopOperationsRepository by lazy {
        ShopOperationsRepository(
            dao = database.menuCostDao(),
            opsDao = database.shopOperationsDao(),
            appContext = this
        )
    }

    val repository: MenuCostRepository by lazy {
        MenuCostRepository(
            dao = database.menuCostDao(),
            opsDao = database.shopOperationsDao(),
            sessionPrefs = sessionPreferences,
            operationsRepo = operationsRepository,
            appContext = this
        )
    }

    val pdpaRepository: PdpaRepository by lazy {
        PdpaRepository(
            appContext = this,
            dao = database.menuCostDao(),
            opsDao = database.shopOperationsDao(),
            sessionPrefs = sessionPreferences
        )
    }
}
