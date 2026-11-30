package com.aituner.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.media.AudioManager
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.core.view.WindowCompat

class MainActivity : ComponentActivity() {
    private lateinit var microphone: Microphone
    private val metronomeAudio = MetronomeAudio()
    private var metronome by mutableStateOf(MetronomeState())
    private val metronomePrefs by lazy { getSharedPreferences("metronome", MODE_PRIVATE) }
    private var state by mutableStateOf(TunerState())
    private val pitchHistory = PitchHistory()
    private var pitchTrace by mutableStateOf(PitchTrace())
    private var requestHadRationale = false
    private val permissionPrefs by lazy { getSharedPreferences("permissions", MODE_PRIVATE) }

    private val permissionRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted || requestHadRationale) {
            permissionPrefs.edit { putBoolean(PERMISSION_BLOCKED, !granted && !canExplainPermission()) }
        }
        refreshPermission()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.enableEdgeToEdge(window)
        val nightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = nightMode != Configuration.UI_MODE_NIGHT_YES
            isAppearanceLightNavigationBars = nightMode != Configuration.UI_MODE_NIGHT_YES
        }
        microphone = Microphone(checkNotNull(getSystemService(AudioManager::class.java)))
        requestHadRationale = savedInstanceState?.getBoolean("permissionRationale") ?: false
        state = state.copy(
            mode = Mode.entries.firstOrNull { it.name == savedInstanceState?.getString("mode") }
                ?: if (savedInstanceState?.getBoolean("pitchMode") == true) Mode.Pitch else Mode.Guitar,
            selectedString = Note.guitar.firstOrNull { it.midi == savedInstanceState?.getInt("selectedMidi") }
                ?: Note.guitar.last(),
        )
        microphone.mode = state.mode
        updateMetronome(MetronomeSettings(
            bpm = metronomePrefs.getInt("bpm", 120).coerceIn(MIN_BPM, MAX_BPM),
            beatsPerBar = metronomePrefs.getInt("beatsPerBar", 4).coerceIn(2, 4),
        ))
        savedInstanceState?.getBundle("pitchTrace")?.let { trace ->
            val times = trace.getLongArray("times") ?: LongArray(0)
            val positions = trace.getFloatArray("positions") ?: FloatArray(0)
            pitchTrace = PitchTrace(
                endMillis = trace.getLong("end"),
                durationMillis = trace.getLong("duration"),
                samples = List(minOf(times.size, positions.size)) { index ->
                    PitchSample(times[index], positions[index].takeUnless(Float::isNaN))
                },
            )
        }
        refreshPermission()
        setContent {
            TunerTheme {
                TunerScreen(
                    state = state,
                    pitchTrace = pitchTrace,
                    metronome = metronome,
                    onMetronomeSettings = ::updateMetronome,
                    onMode = ::showMode,
                    onString = { if (it != state.selectedString) state = state.copy(selectedString = it, pitch = null) },
                    onPermission = ::requestMicrophonePermission,
                    onToggle = { if (state.mode == Mode.Metronome) toggleMetronome() else toggleListening() },
                )
            }
        }
        if (savedInstanceState == null && state.permission == PermissionStatus.Request) {
            requestMicrophonePermission()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermission()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("permissionRationale", requestHadRationale)
        outState.putString("mode", state.mode.name)
        outState.putInt("selectedMidi", state.selectedString.midi)
        outState.putBundle("pitchTrace", Bundle().apply {
            putLong("end", pitchTrace.endMillis)
            putLong("duration", pitchTrace.durationMillis)
            putLongArray("times", pitchTrace.samples.map { it.timeMillis }.toLongArray())
            putFloatArray("positions", pitchTrace.samples.map { it.position ?: Float.NaN }.toFloatArray())
        })
        super.onSaveInstanceState(outState)
    }

    override fun onStop() {
        if (state.capture == CaptureStatus.Listening) stopListening()
        if (metronome.playing) stopMetronome()
        metronomePrefs.edit {
            putInt("bpm", metronome.settings.bpm)
            putInt("beatsPerBar", metronome.settings.beatsPerBar)
        }
        super.onStop()
    }

    override fun onDestroy() {
        microphone.close()
        metronomeAudio.close()
        super.onDestroy()
    }

    private fun canExplainPermission(): Boolean =
        shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)

    private fun refreshPermission() {
        val granted = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val blocked = permissionPrefs.getBoolean(PERMISSION_BLOCKED, false)
        if (granted && blocked) permissionPrefs.edit { remove(PERMISSION_BLOCKED) }
        state = state.copy(permission = when {
            granted -> PermissionStatus.Granted
            blocked && !canExplainPermission() -> PermissionStatus.Settings
            else -> PermissionStatus.Request
        })
    }

    private fun requestMicrophonePermission() {
        refreshPermission()
        when (state.permission) {
            PermissionStatus.Granted -> Unit
            PermissionStatus.Settings -> {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()))
            }
            PermissionStatus.Request -> {
                requestHadRationale = canExplainPermission()
                permissionRequest.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    private fun showMode(mode: Mode) {
        if (mode == state.mode) return
        if (metronome.playing) stopMetronome()
        if (mode == Mode.Metronome && state.capture == CaptureStatus.Listening) stopListening()
        microphone.mode = mode
        state = state.copy(mode = mode, pitch = null)
        if (mode == Mode.Pitch && state.capture == CaptureStatus.Listening && !pitchHistory.recording) {
            pitchTrace = pitchHistory.start(SystemClock.elapsedRealtime())
        }
    }

    private fun updateMetronome(settings: MetronomeSettings) {
        metronomeAudio.settings = settings
        val beat = metronome.beat.takeIf { settings.beatsPerBar == metronome.settings.beatsPerBar }
        metronome = metronome.copy(settings = settings, beat = beat)
    }

    private fun toggleMetronome() {
        if (metronome.playing) {
            stopMetronome()
            return
        }
        metronome = metronome.copy(playing = true, failed = false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        metronomeAudio.start(
            onBeat = { index -> metronome = metronome.copy(beat = index.takeIf { it < metronome.settings.beatsPerBar }) },
            onError = { stopMetronome(failed = true) },
        )
    }

    private fun stopMetronome(failed: Boolean = false) {
        metronomeAudio.stop()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        metronome = metronome.copy(playing = false, beat = null, failed = failed)
    }

    private fun toggleListening() {
        if (state.capture == CaptureStatus.Listening) {
            stopListening()
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestMicrophonePermission()
            return
        }
        state = state.copy(capture = CaptureStatus.Listening)
        if (state.mode == Mode.Pitch) pitchTrace = pitchHistory.start(SystemClock.elapsedRealtime())
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        microphone.start(
            onPitch = { frequency ->
                val pitchMode = state.mode == Mode.Pitch
                val reading = frequency?.takeIf { !pitchMode || pianoPitch(it) != null }
                state = state.withPitch(reading)
                pitchHistory.record(SystemClock.elapsedRealtime(), reading.takeIf { pitchMode })?.let {
                    pitchTrace = it
                }
            },
            onError = {
                stopListening(CaptureStatus.Error)
                refreshPermission()
            },
        )
    }

    private fun stopListening(status: CaptureStatus = CaptureStatus.Idle) {
        microphone.stop()
        pitchHistory.stop(SystemClock.elapsedRealtime())?.let { pitchTrace = it }
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        state = state.afterCapture(status)
    }

    private companion object {
        const val PERMISSION_BLOCKED = "microphone_blocked"
    }
}
