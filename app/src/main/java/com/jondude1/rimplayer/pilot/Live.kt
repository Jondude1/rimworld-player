package com.jondude1.rimplayer.pilot

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

sealed interface Status {
    data object Off : Status
    data class Waiting(val text: String) : Status
    data object Paused : Status
    data object Thinking : Status
    data class Playing(val nextTurnAt: Long) : Status
    data class Problem(val text: String, val retryAt: Long) : Status
}

/** Shared state between the service, the panel over the game and the app screen. */
object Live {
    private val _status = MutableStateFlow<Status>(Status.Off)
    val status: StateFlow<Status> = _status

    private val _playing = MutableStateFlow(true)
    /** Jon's choice: true = Hermes takes turns, false = paused. */
    val playing: StateFlow<Boolean> = _playing

    private val _log = MutableStateFlow<List<LogEntry>>(emptyList())
    val log: StateFlow<List<LogEntry>> = _log

    private val _gameOpen = MutableStateFlow(false)
    val gameOpen: StateFlow<Boolean> = _gameOpen

    fun setStatus(s: Status) { _status.value = s }
    fun setPlaying(p: Boolean) { _playing.value = p }
    fun setGameOpen(open: Boolean) { _gameOpen.value = open }

    fun add(entry: LogEntry) = _log.update { (listOf(entry) + it).take(MAX_LOG) }
    fun clearLog() { _log.value = emptyList() }

    const val MAX_LOG = 100
}
