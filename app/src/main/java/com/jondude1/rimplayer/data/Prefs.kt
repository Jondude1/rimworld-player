package com.jondude1.rimplayer.data

import android.content.Context
import android.content.SharedPreferences
import com.jondude1.rimplayer.brain.HermesConfig

/** Hermes on Athena over Tailscale: the address ATLAS uses. */
const val DEFAULT_HERMES_URL = "http://100.67.98.121:8642/v1"
/** RIMAPI's default address inside the game on this phone. */
const val DEFAULT_GAME_URL = "http://127.0.0.1:8765"
const val RIMDROID_PACKAGE = "com.rimdroid"

object Prefs {
    private lateinit var sp: SharedPreferences

    fun init(context: Context) {
        sp = context.applicationContext.getSharedPreferences("rimplayer", Context.MODE_PRIVATE)
    }

    private fun str(key: String, def: String) = sp.getString(key, def) ?: def
    private fun put(key: String, v: String) = sp.edit().putString(key, v).apply()

    var gameUrl: String
        get() = str("gameUrl", DEFAULT_GAME_URL)
        set(v) = put("gameUrl", v.trim())
    var hermesUrl: String
        get() = str("hermesUrl", DEFAULT_HERMES_URL)
        set(v) = put("hermesUrl", v.trim())
    var hermesKey: String
        get() = str("hermesKey", "")
        set(v) = put("hermesKey", v.trim())
    var hermesModel: String
        get() = str("hermesModel", "hermes-agent")
        set(v) = put("hermesModel", v.trim())
    var goals: String
        get() = str("goals", "")
        set(v) = put("goals", v)

    /** Seconds between Hermes's turns. */
    var turnSeconds: Int
        get() = sp.getInt("turnSeconds", 45)
        set(v) = sp.edit().putInt("turnSeconds", v.coerceIn(MIN_TURN, MAX_TURN)).apply()
    var showPanel: Boolean
        get() = sp.getBoolean("showPanel", true)
        set(v) = sp.edit().putBoolean("showPanel", v).apply()
    var announceInGame: Boolean
        get() = sp.getBoolean("announceInGame", true)
        set(v) = sp.edit().putBoolean("announceInGame", v).apply()
    var allowCamera: Boolean
        get() = sp.getBoolean("allowCamera", true)
        set(v) = sp.edit().putBoolean("allowCamera", v).apply()
    var panelX: Int
        get() = sp.getInt("panelX", 24)
        set(v) = sp.edit().putInt("panelX", v).apply()
    var panelY: Int
        get() = sp.getInt("panelY", 120)
        set(v) = sp.edit().putInt("panelY", v).apply()
    var lastUpdateCheck: Long
        get() = sp.getLong("lastUpdateCheck", 0)
        set(v) = sp.edit().putLong("lastUpdateCheck", v).apply()

    fun hermes() = HermesConfig(hermesUrl, hermesKey, hermesModel)

    const val MIN_TURN = 20
    const val MAX_TURN = 300
}
