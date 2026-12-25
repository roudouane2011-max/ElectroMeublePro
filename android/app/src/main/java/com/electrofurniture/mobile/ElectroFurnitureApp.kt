package com.electrofurniture.mobile

import android.app.Application
import com.electrofurniture.mobile.data.db.AppDatabase

class ElectroFurnitureApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Pre-initialize Room Database
        AppDatabase.getInstance(this)
    }
}
