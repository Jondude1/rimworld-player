package com.jondude1.rimplayer.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import com.jondude1.rimplayer.data.RIMDROID_PACKAGE
import com.jondude1.rimplayer.pilot.PilotService
import com.jondude1.rimplayer.update.Updater

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { RimTheme { HomeScreen() } }
        handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        Updater.checkQuietly()
    }

    /** The home-screen shortcut: start Hermes and open the game in one tap. */
    private fun handle(intent: Intent?) {
        if (intent?.action == PilotService.ACTION_PLAY) {
            startPlaying(this)
            intent.action = null
        }
    }

    companion object {
        fun startPlaying(context: Context) {
            PilotService.send(context, PilotService.ACTION_PLAY)
            openRimDroid(context)
        }

        fun rimDroidInstalled(context: Context): Boolean =
            context.packageManager.getLaunchIntentForPackage(RIMDROID_PACKAGE) != null

        fun openRimDroid(context: Context) {
            val launch = context.packageManager.getLaunchIntentForPackage(RIMDROID_PACKAGE)
            if (launch == null) {
                Toast.makeText(context, "RimDroid isn't installed on this phone", Toast.LENGTH_LONG).show()
                return
            }
            try {
                context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(context, "Couldn't open RimDroid", Toast.LENGTH_LONG).show()
            }
        }

        fun canDrawOverGame(context: Context) = Settings.canDrawOverlays(context)

        fun overlaySettings(context: Context) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }

        fun notificationsAllowed(context: Context) = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }
}
