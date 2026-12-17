package com.jondude1.rimplayer

import android.app.Application
import com.jondude1.rimplayer.data.Prefs
import com.jondude1.rimplayer.pilot.PilotService

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        PilotService.ensureChannel(this)
    }
}
