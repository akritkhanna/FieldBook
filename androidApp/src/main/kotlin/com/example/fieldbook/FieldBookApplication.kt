package com.example.fieldbook

import android.app.Application
import com.example.fieldbook.core.database.getDatabaseBuilder
import com.example.fieldbook.di.initKoin

class FieldBookApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin(getDatabaseBuilder(this))
    }
}
