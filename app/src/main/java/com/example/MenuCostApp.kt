package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.SessionPreferences
import com.example.data.repository.MenuCostRepository

class MenuCostApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val sessionPreferences: SessionPreferences by lazy { SessionPreferences(this) }
    val repository: MenuCostRepository by lazy {
        MenuCostRepository(
            dao = database.menuCostDao(),
            sessionPrefs = sessionPreferences
        )
    }
}
