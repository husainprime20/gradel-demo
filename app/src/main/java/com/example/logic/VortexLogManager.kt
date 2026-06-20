package com.example.logic

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class VortexLog(
    val timestamp: String,
    val message: String,
    val type: LogType
)

enum class LogType {
    INFO, SUCCESS, ERROR, RECOGNITION
}

object VortexLogManager {
    private val _logs = MutableStateFlow<List<VortexLog>>(emptyList())
    val logs: StateFlow<List<VortexLog>> = _logs

    private val dateFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())

    fun log(message: String, type: LogType = LogType.INFO) {
        val timestamp = dateFormat.format(Date())
        val newLog = VortexLog(timestamp, message, type)
        _logs.update { (listOf(newLog) + it).take(100) } // Keep last 100 logs
    }

    fun clear() {
        _logs.value = emptyList()
    }
}
