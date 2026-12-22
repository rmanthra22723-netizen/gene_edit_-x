package com.helix.genomics

import android.app.Application
import com.helix.genomics.data.api.ApiClient
import com.helix.genomics.data.prefs.SessionManager

class HelixApp : Application() {
    lateinit var sessionManager: SessionManager
        private set

    override fun onCreate() {
        super.onCreate()
        sessionManager = SessionManager(this)
        ApiClient.init(sessionManager)
    }
}
