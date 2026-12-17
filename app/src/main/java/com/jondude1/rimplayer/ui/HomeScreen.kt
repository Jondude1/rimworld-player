package com.jondude1.rimplayer.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jondude1.rimplayer.BuildConfig
import com.jondude1.rimplayer.brain.HermesBrain
import com.jondude1.rimplayer.data.Prefs
import com.jondude1.rimplayer.game.GameStatus
import com.jondude1.rimplayer.game.RimApi
import com.jondude1.rimplayer.net.UrlHttp
import com.jondude1.rimplayer.pilot.Live
import com.jondude1.rimplayer.pilot.LogEntry
import com.jondude1.rimplayer.pilot.PilotService
import com.jondude1.rimplayer.pilot.Status
import com.jondude1.rimplayer.update.UpdateState
import com.jondude1.rimplayer.update.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun HomeScreen() {
    val log by Live.log.collectAsState()
    LazyColumn(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Spacer(Modifier.height(4.dp)) }
        item { UpdateBanner() }
        item { StatusCard() }
        item { GoalsCard() }
        item { SetupCard() }
        item { SectionTitle("What Hermes did") }
        if (log.isEmpty()) {
            item { Text("Moves show up here, newest first, with Hermes's reason for each.", color = Muted) }
        } else {
            items(log) { LogCard(it) }
        }
        item { SettingsCard() }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun SectionTitle(text: String) =
    Text(text, style = MaterialTheme.typography.titleMedium, color = Amber, fontWeight = FontWeight.SemiBold)

@Composable
private fun Section(content: @Composable () -> Unit) = Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = Panel),
) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() } }

@Composable
private fun StatusCard() {
    val context = LocalContext.current
    val status by Live.status.collectAsState()
    val playing by Live.playing.collectAsState()
    Section {
        Text("RimWorld Player", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(PilotService.textFor(status), color = when (status) {
            is Status.Problem -> Bad
            is Status.Playing, Status.Thinking -> Good
            else -> Muted
        })
        if (status == Status.Thinking) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (status == Status.Off) {
            Button(onClick = { MainActivity.startPlaying(context) }, modifier = Modifier.fillMaxWidth()) {
                Text("Play RimWorld with Hermes")
            }
            Text("Opens RimDroid. Hermes takes over once a colony is loaded.", color = Muted, fontSize = 13.sp)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    PilotService.send(context, if (playing) PilotService.ACTION_PAUSE else PilotService.ACTION_RESUME)
                }) { Text(if (playing) "Pause Hermes" else "Let Hermes play") }
                OutlinedButton(onClick = { PilotService.send(context, PilotService.ACTION_STOP) }) { Text("Stop") }
            }
            OutlinedButton(onClick = { MainActivity.openRimDroid(context) }) { Text("Go to the game") }
        }
    }
}

@Composable
private fun GoalsCard() {
    var goals by remember { mutableStateOf(Prefs.goals) }
    Section {
        SectionTitle("What should Hermes aim for?")
        OutlinedTextField(
            value = goals,
            onValueChange = { goals = it; Prefs.goals = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("For example: a cozy stone base, keep everyone fed, no hunting") },
            minLines = 2,
        )
        Text("Hermes reads this every turn, so you can change it while it plays.", color = Muted, fontSize = 13.sp)
    }
}

@Composable
private fun SetupCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var gameCheck by remember { mutableStateOf<String?>(null) }
    var hermesCheck by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    val notifyAsk = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    LaunchedEffect(Unit) { while (true) { delay(2_000); refresh++ } }

    val hasRimDroid = remember(refresh) { MainActivity.rimDroidInstalled(context) }
    val canDraw = remember(refresh) { MainActivity.canDrawOverGame(context) }
    val canNotify = remember(refresh) { MainActivity.notificationsAllowed(context) }

    Section {
        SectionTitle("Setup")
        Step(hasRimDroid, "RimDroid is installed", if (hasRimDroid) null else "Install RimDroid and set up RimWorld 1.5 or 1.6 in it.")
        Step(gameCheck?.startsWith("✓") == true, "The game answers",
            gameCheck ?: "In RimDroid's Mods screen, download and turn on Harmony and RIMAPI 1.12, then open RimWorld.")
        OutlinedButton(onClick = {
            gameCheck = "Checking…"
            scope.launch {
                val s = withContext(Dispatchers.IO) { RimApi(UrlHttp) { Prefs.gameUrl }.status() }
                gameCheck = when (s) {
                    GameStatus.NotRunning -> "No answer. Open RimWorld in RimDroid with Harmony and RIMAPI 1.12 turned on."
                    GameStatus.NoColony -> "✓ The game answers. Load a colony for Hermes to play."
                    is GameStatus.Colony -> "✓ Colony found with ${s.colonists} colonists."
                }
            }
        }) { Text("Check the game") }

        Step(hermesCheck?.startsWith("✓") == true, "Hermes on Athena answers",
            hermesCheck ?: if (Prefs.hermesKey.isBlank()) "Add Hermes's key in Settings below, then check." else "Tailscale has to be on.")
        OutlinedButton(onClick = {
            hermesCheck = "Asking Hermes…"
            scope.launch {
                hermesCheck = try {
                    "✓ Hermes says: " + withContext(Dispatchers.IO) { HermesBrain.ping(UrlHttp, Prefs.hermes()) }.take(80)
                } catch (e: Exception) {
                    "No answer: ${e.message ?: "couldn't reach Athena"}. Is Tailscale on?"
                }
            }
        }) { Text("Check Hermes") }

        Step(canDraw, "The panel can show over the game", if (canDraw) null else "Lets you watch Hermes's moves without leaving RimWorld.")
        if (!canDraw) OutlinedButton(onClick = { MainActivity.overlaySettings(context) }) { Text("Allow the panel") }

        if (Build.VERSION.SDK_INT >= 33) {
            Step(canNotify, "Notifications are on", if (canNotify) null else "Lets you pause or stop Hermes from the notification.")
            if (!canNotify) OutlinedButton(onClick = { notifyAsk.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Allow notifications") }
        }
    }
}

@Composable
private fun Step(done: Boolean, title: String, detail: String?) {
    Row(verticalAlignment = Alignment.Top) {
        Text(if (done) "✓" else "○", color = if (done) Good else Muted, fontSize = 18.sp, modifier = Modifier.width(26.dp))
        Column {
            Text(title, fontWeight = FontWeight.Medium)
            if (detail != null) Text(detail, color = Muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun LogCard(e: LogEntry) {
    var open by remember { mutableStateOf(false) }
    val time = remember(e.at) { DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(e.at)) }
    Card(
        modifier = Modifier.fillMaxWidth().clickable { open = !open },
        colors = CardDefaults.cardColors(containerColor = Panel),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(time, color = Muted, fontSize = 12.sp)
            when {
                e.problem != null -> Text(e.problem, color = Bad)
                e.thought.isNotBlank() -> Text(e.thought)
                else -> Text("No change this turn.", color = Muted)
            }
            e.lines.forEach { l ->
                Text((if (l.ok) "✓ " else "✗ ") + l.text, color = if (l.ok) Good else Bad, fontSize = 14.sp)
                if (open) {
                    if (l.why.isNotBlank()) Text("Why: ${l.why}", color = Muted, fontSize = 13.sp)
                    if (!l.ok || l.detail != "Done") Text(l.detail, color = Muted, fontSize = 13.sp)
                }
            }
            if (e.lines.isNotEmpty() && !open) Text("Tap for reasons", color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SettingsCard() {
    var gameUrl by remember { mutableStateOf(Prefs.gameUrl) }
    var hermesUrl by remember { mutableStateOf(Prefs.hermesUrl) }
    var hermesKey by remember { mutableStateOf(Prefs.hermesKey) }
    var model by remember { mutableStateOf(Prefs.hermesModel) }
    var seconds by remember { mutableFloatStateOf(Prefs.turnSeconds.toFloat()) }
    var panel by remember { mutableStateOf(Prefs.showPanel) }
    var announce by remember { mutableStateOf(Prefs.announceInGame) }
    var camera by remember { mutableStateOf(Prefs.allowCamera) }
    val update by Updater.state.collectAsState()
    val context = LocalContext.current

    Section {
        SectionTitle("Settings")
        OutlinedTextField(hermesUrl, { hermesUrl = it; Prefs.hermesUrl = it }, Modifier.fillMaxWidth(),
            label = { Text("Hermes address") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
        OutlinedTextField(hermesKey, { hermesKey = it; Prefs.hermesKey = it }, Modifier.fillMaxWidth(),
            label = { Text("Hermes key") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
        OutlinedTextField(model, { model = it; Prefs.hermesModel = it }, Modifier.fillMaxWidth(),
            label = { Text("Hermes model name") }, singleLine = true)
        OutlinedTextField(gameUrl, { gameUrl = it; Prefs.gameUrl = it }, Modifier.fillMaxWidth(),
            label = { Text("Game address (RIMAPI)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))

        Text("Hermes takes a turn every ${seconds.toInt()} seconds")
        Slider(
            value = seconds,
            onValueChange = { seconds = it },
            onValueChangeFinished = { Prefs.turnSeconds = seconds.toInt() },
            valueRange = Prefs.MIN_TURN.toFloat()..Prefs.MAX_TURN.toFloat(),
        )
        Toggle("Show the panel over the game", panel) { panel = it; Prefs.showPanel = it }
        Toggle("Show Hermes's thoughts inside RimWorld", announce) { announce = it; Prefs.announceInGame = it }
        Toggle("Let Hermes move the camera", camera) { camera = it; Prefs.allowCamera = it }

        Spacer(Modifier.height(4.dp))
        Text("Version ${BuildConfig.VERSION_NAME}", color = Muted)
        when (val u = update) {
            is UpdateState.Available -> Button(onClick = { Updater.downloadAndInstall(context, u.release) }) { Text("Install ${u.release.tag}") }
            is UpdateState.Downloading -> LinearProgressIndicator(progress = { u.progress }, modifier = Modifier.fillMaxWidth())
            else -> OutlinedButton(onClick = { Updater.check() }, enabled = u !is UpdateState.Checking) {
                Text(if (u is UpdateState.Checking) "Checking…" else "Check for updates")
            }
        }
        when (val u = update) {
            UpdateState.UpToDate -> Text("You have the newest version.", color = Muted, fontSize = 13.sp)
            is UpdateState.Error -> Text(u.message, color = Bad, fontSize = 13.sp)
            else -> {}
        }
    }
}

@Composable
private fun Toggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = value, onCheckedChange = onChange)
    }
}

@Composable
private fun UpdateBanner() {
    val state by Updater.state.collectAsState()
    val dismissed by Updater.dismissedTag.collectAsState()
    val context = LocalContext.current
    val s = state
    val release = when (s) {
        is UpdateState.Available -> s.release
        is UpdateState.Downloading -> s.release
        else -> null
    } ?: return
    if (dismissed == release.tag && s !is UpdateState.Downloading) return
    Card(colors = CardDefaults.cardColors(containerColor = Amber)) {
        Column(Modifier.padding(14.dp)) {
            Text("Update available: ${release.tag}", color = Night, fontWeight = FontWeight.Bold)
            if (s is UpdateState.Downloading) {
                LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            } else {
                Row {
                    TextButton(onClick = { Updater.later(release.tag) }) { Text("Later", color = Night) }
                    TextButton(onClick = { Updater.downloadAndInstall(context, release) }) { Text("Update", color = Night) }
                }
            }
        }
    }
}
