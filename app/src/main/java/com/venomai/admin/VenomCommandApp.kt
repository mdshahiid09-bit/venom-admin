package com.venomai.admin

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.database.FirebaseDatabase

class VenomCommandApp : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
            if (FirebaseApp.getApps(this).isNotEmpty()) {
                FirebaseDatabase.getInstance(BuildConfig.RTDB_URL).setPersistenceEnabled(true)
            }
        } catch (_: Throwable) {
            // Firebase google-services.json not yet configured; Auth screen displays clear real status.
        }
    }
}
