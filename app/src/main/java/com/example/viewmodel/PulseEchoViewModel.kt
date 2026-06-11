package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.api.Content
import com.example.api.GeminiClient
import com.example.api.GenerateContentRequest
import com.example.api.Part
import com.example.bluetooth.BLEManager
import com.example.bluetooth.BleConnectionState
import com.example.bluetooth.BleDevice
import com.example.classifier.BeatClassifier
import com.example.data.AppDatabase
import com.example.data.SessionEntity
import com.example.data.SessionRepository
import com.example.dsp.ECGDSP
import com.example.dsp.ECGGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class ConnectionStatus {
    object Disconnected : ConnectionStatus()
    object Scanning : ConnectionStatus()
    object Connected : ConnectionStatus()
    object Syncing : ConnectionStatus()
}

class PulseEchoViewModel(application: Application) : AndroidViewModel(application) {

    private val bleManager = BLEManager(application)
    val bleDiscoveredDevices: StateFlow<List<BleDevice>> = bleManager.discoveredDevices
    val bleConnectionState: StateFlow<BleConnectionState> = bleManager.connectionState
    val bleConnectedDevice: StateFlow<BleDevice?> = bleManager.connectedDevice

    fun startBleScan() {
        bleManager.startScan()
    }

    fun stopBleScan() {
        bleManager.stopScan()
    }

    fun connectBleDevice(device: BleDevice) {
        bleManager.connectDevice(device) {
            _status.value = ConnectionStatus.Connected
        }
    }

    fun disconnectBleDevice() {
        bleManager.disconnectDevice()
        _status.value = ConnectionStatus.Disconnected
    }

    fun hasBlePermissions(): Boolean {
        return bleManager.hasBluetoothPermissions()
    }

    private val repository: SessionRepository
    private val sharedPrefs = application.getSharedPreferences("pulseecho_prefs", Context.MODE_PRIVATE)

    // Reactive lists from DB
    val allSessions: StateFlow<List<SessionEntity>>

    // Active state flows
    private val _status = MutableStateFlow<ConnectionStatus>(ConnectionStatus.Disconnected)
    val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _timeLeft = MutableStateFlow(0)
    val timeLeft: StateFlow<Int> = _timeLeft.asStateFlow()

    private val _selectedSessionLength = MutableStateFlow(30) // seconds (default 30s)
    val selectedSessionLength: StateFlow<Int> = _selectedSessionLength.asStateFlow()

    private val _activeSessionSamples = MutableStateFlow<List<Float>>(emptyList())
    val activeSessionSamples: StateFlow<List<Float>> = _activeSessionSamples.asStateFlow()

    private val _generatingReport = MutableStateFlow(false)
    val generatingReport: StateFlow<Boolean> = _generatingReport.asStateFlow()

    private val _apiKey = MutableStateFlow("")
    val apiKey: StateFlow<String> = _apiKey.asStateFlow()

    private val _selectedSession = MutableStateFlow<SessionEntity?>(null)
    val selectedSession: StateFlow<SessionEntity?> = _selectedSession.asStateFlow()

    private val _activeTab = MutableStateFlow("dashboard") // "dashboard", "history", "report"
    val activeTab: StateFlow<String> = _activeTab.asStateFlow()

    private var samplingJob: Job? = null
    private var timerJob: Job? = null
    private var phaseIndex = 0L

    init {
        val database = AppDatabase.getDatabase(application)
        repository = SessionRepository(database.sessionDao())

        allSessions = repository.allSessions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        _apiKey.value = sharedPrefs.getString("GEMINI_API_KEY", "") ?: ""
    }

    fun setActiveTab(tabName: String) {
        _activeTab.value = tabName
    }

    fun setSelectedSession(session: SessionEntity?) {
        _selectedSession.value = session
    }

    fun setSessionLength(seconds: Int) {
        _selectedSessionLength.value = seconds
    }

    fun saveApiKey(key: String) {
        _apiKey.value = key
        sharedPrefs.edit().putString("GEMINI_API_KEY", key).apply()
    }

    fun startSession() {
        if (_isRunning.value) return

        _activeSessionSamples.value = emptyList()
        _timeLeft.value = _selectedSessionLength.value
        _status.value = ConnectionStatus.Scanning
        phaseIndex = 0L

        viewModelScope.launch {
            if (bleConnectedDevice.value == null) {
                // Auto connect virtual simulator link if no hardware paired
                connectBleDevice(BleDevice("PulseECG Simulator Link", "00:11:22:33:44:55", -30, isMock = true))
                delay(800)
            }
            _status.value = ConnectionStatus.Connected
            _isRunning.value = true

            // Launch 250Hz sampling stream in background
            startSamplingStream()
            
            // Launch timer countdown
            startTimerCountdown()
        }
    }

    private fun startSamplingStream() {
        samplingJob?.cancel()
        samplingJob = viewModelScope.launch(Dispatchers.Default) {
            val fs = 250f
            val updateIntervalMs = 100L // update block every 100ms
            val samplesPerBlock = (fs * (updateIntervalMs / 1000f)).toInt() // 25 samples

            while (_isRunning.value) {
                val block = ECGGenerator.generateBlock(samplesPerBlock, phaseIndex, fs)
                phaseIndex += samplesPerBlock
                
                withContext(Dispatchers.Main) {
                    _activeSessionSamples.value = _activeSessionSamples.value + block
                }
                delay(updateIntervalMs)
            }
        }
    }

    private fun startTimerCountdown() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_isRunning.value && _timeLeft.value > 0) {
                delay(1000)
                _timeLeft.value -= 1
                if (_timeLeft.value <= 0) {
                    stopSession(aborted = false)
                }
            }
        }
    }

    fun stopSession(aborted: Boolean = false) {
        _isRunning.value = false
        samplingJob?.cancel()
        timerJob?.cancel()

        if (aborted || _activeSessionSamples.value.isEmpty()) {
            _status.value = ConnectionStatus.Disconnected
            return
        }

        _status.value = ConnectionStatus.Syncing
        processCapturedData()
    }

    private fun processCapturedData() = viewModelScope.launch(Dispatchers.Default) {
        val rawSignals = _activeSessionSamples.value
        if (rawSignals.size < 250) {
            withContext(Dispatchers.Main) {
                _status.value = ConnectionStatus.Disconnected
                android.widget.Toast.makeText(
                    getApplication(),
                    "Telemetry collection was too brief (needs at least 250 readings or 1s to process).",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
            return@launch
        }

        // Apply DSP high-pass/low-pass filter on background thread
        val cleanSignal = ECGDSP.applyBandpassFilter(rawSignals)
        
        // Find R peaks
        val rPeaks = ECGDSP.detectRPeaks(cleanSignal)
        val hrv = ECGDSP.calculateRMSSD(rPeaks)
        
        // Calculate heart rate (bpm)
        val durationSec = rawSignals.size.toFloat() / 250f
        val bpm = if (rPeaks.isNotEmpty() && durationSec > 0f) {
            (rPeaks.size.toFloat() / durationSec) * 60f
        } else {
            0f
        }

        // Run multi-class morphological beat classification
        val metrics = BeatClassifier.classifyBeats(cleanSignal, rPeaks)

        var newSession = SessionEntity(
            timestamp = System.currentTimeMillis(),
            duration = Math.round(durationSec),
            avgBpm = bpm.toDouble(),
            hrvRmssd = hrv,
            normalCount = metrics.normalCount,
            svebCount = metrics.svebCount,
            vebCount = metrics.vebCount,
            fusionCount = metrics.fusionCount,
            gemmaReport = null,
            rawSignal = cleanSignal
        )

        // Attempt markdown report generation using Gemini API
        val currentKey = _apiKey.value.trim()
        val defaultKey = com.example.BuildConfig.GEMINI_API_KEY.trim()
        val apiKeyToUse = if (currentKey.isNotEmpty()) currentKey else defaultKey

        if (apiKeyToUse.isNotEmpty() && apiKeyToUse != "MY_GEMINI_API_KEY") {
            _generatingReport.value = true
            try {
                val promptText = buildReportPrompt(newSession)
                val request = GenerateContentRequest(
                    contents = listOf(Content(parts = listOf(Part(text = promptText))))
                )
                val response = GeminiClient.apiService.generateContent(apiKeyToUse, request)
                val reportContent = response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text
                newSession = newSession.copy(gemmaReport = reportContent)
            } catch (e: Exception) {
                newSession = newSession.copy(
                    gemmaReport = """
                        ### AI Clinical Generation Failed
                        
                        Unable to assemble clinical evaluation. Details: `${e.localizedMessage}`.
                        
                        To get a full report:
                        1. Make sure your device is connected to the Internet.
                        2. Setup a valid Gemini API Key in the **Google AI Studio** sidebar or in the **Setup** section of this App.
                    """.trimIndent()
                )
            } finally {
                _generatingReport.value = false
            }
        } else {
            // Save empty report with a prompt to set API key
            newSession = newSession.copy(
                gemmaReport = """
                    ### AI Clinical Report Pending
                    
                    No Gemini API Key detected! Please enter your key in the **Google AI Studio** sidebar or in the **Google AI Studio Setup** panel of the Dashboard to review clinical analysis.
                """.trimIndent()
            )
        }

        // Save session details to local SQLite database
        val generatedId = repository.insertSession(newSession)
        val finalSession = newSession.copy(id = generatedId.toInt())

        withContext(Dispatchers.Main) {
            _selectedSession.value = finalSession
            _status.value = ConnectionStatus.Disconnected
            _activeTab.value = "report" // auto navigate to report
        }
    }

    private fun buildReportPrompt(session: SessionEntity): String {
        return """
            You are an expert AI Cardiology Assistant. Analyze the provided 1-lead telemetry matrix and explain the metrics clearly in structured Markdown.

            CRITICAL INSTRUCTIONS:
            - You must explain that this is a 1-lead screen, not a definitive 12-lead diagnosis.
            - Emphasize safety and advise appropriate actions (such as consulting a physician or specialist) if abnormal metrics or ectopic beats are identified.
            - Focus strictly on rhythm trends, signal quality bounds, and autonomic markers. Use bullet points and appropriate headings.

            TELEMETRY MATRIX SUMMARY:
            - Capture Duration: ${session.duration} seconds
            - Average Heart Rate: ${String.format("%.1f", session.avgBpm)} BPM
            - Autonomic HRV (RMSSD): ${String.format("%.1f", session.hrvRmssd)} ms
            - Beat Morphology Distribution:
              * Normal (N): ${session.normalCount} beats
              * Supraventricular Ectopic (S): ${session.svebCount} beats
              * Ventricular Ectopic (V): ${session.vebCount} beats
              * Fusion / Paced (F): ${session.fusionCount} beats
        """.trimIndent()
    }

    fun refreshGemmaReportForSelected() {
        val session = _selectedSession.value ?: return
        val currentKey = _apiKey.value.trim()
        val defaultKey = com.example.BuildConfig.GEMINI_API_KEY.trim()
        val apiKeyToUse = if (currentKey.isNotEmpty()) currentKey else defaultKey

        if (apiKeyToUse.isEmpty() || apiKeyToUse == "MY_GEMINI_API_KEY") {
            viewModelScope.launch {
                _selectedSession.value = session.copy(
                    gemmaReport = "### Setup Required\n\nPlease enter a valid Gemini API Key first!"
                )
            }
            return
        }

        _generatingReport.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val promptText = buildReportPrompt(session)
                val request = GenerateContentRequest(
                    contents = listOf(Content(parts = listOf(Part(text = promptText))))
                )
                val response = GeminiClient.apiService.generateContent(apiKeyToUse, request)
                val reportContent = response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text
                val updatedSession = session.copy(gemmaReport = reportContent)
                
                repository.insertSession(updatedSession) // insert or replace

                withContext(Dispatchers.Main) {
                    _selectedSession.value = updatedSession
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _selectedSession.value = session.copy(
                        gemmaReport = "### AI Clinical Generation Failed\n\nUnable to assemble clinical evaluation. Details: `${e.localizedMessage}`"
                    )
                }
            } finally {
                withContext(Dispatchers.Main) {
                    _generatingReport.value = false
                }
            }
        }
    }

    fun deleteSession(session: SessionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSessionById(session.id)
            withContext(Dispatchers.Main) {
                if (_selectedSession.value?.id == session.id) {
                    _selectedSession.value = null
                }
            }
        }
    }

    fun clearDatabase() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAll()
            withContext(Dispatchers.Main) {
                _selectedSession.value = null
                _activeTab.value = "dashboard"
            }
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PulseEchoViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return PulseEchoViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
