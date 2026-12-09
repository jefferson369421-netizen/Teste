package com.example.data.services

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.repositories.SettingsRepository
import com.example.domain.entities.BeepSoundProfile
import com.example.domain.entities.HardwareScannerBeepMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Serviço nativo de áudio sintetizado (7 perfis) e vibração tátil.
 * Respeita o modo de compatibilidade para leitores Bluetooth/USB HID (Zebra, Honeywell, Elgin, Datalogic).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AndroidFeedbackService(
    context: Context,
    settingsRepository: SettingsRepository,
) : FeedbackService {

    private val appContext = context.applicationContext
    private val settingsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val audioDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val audioScope = CoroutineScope(SupervisorJob() + audioDispatcher)

    @Volatile
    private var soundEnabled: Boolean = true

    @Volatile
    private var vibrationEnabled: Boolean = true

    @Volatile
    private var beepSoundProfile: BeepSoundProfile = BeepSoundProfile.BIP_CAIXA

    @Volatile
    private var hardwareScannerBeepMode: HardwareScannerBeepMode = HardwareScannerBeepMode.READER_ONLY

    init {
        settingsScope.launch {
            settingsRepository.settings.collectLatest { settings ->
                soundEnabled = settings.soundEnabled
                vibrationEnabled = settings.vibrationEnabled
                beepSoundProfile = settings.beepSoundProfile
                hardwareScannerBeepMode = settings.hardwareScannerBeepMode
            }
        }
    }

    override fun trigger(tone: FeedbackTone, source: FeedbackSource) {
        if (vibrationEnabled) {
            vibrateForTone(tone)
        }

        if (shouldPlayAppAudio(source)) {
            val activeProfile = beepSoundProfile
            audioScope.launch {
                playToneSequence(profile = activeProfile, tone = tone)
            }
        }
    }

    override fun previewProfile(profile: BeepSoundProfile, tone: FeedbackTone) {
        if (vibrationEnabled) {
            vibrateForTone(tone)
        }
        audioScope.launch {
            playToneSequence(profile = profile, tone = tone)
        }
    }

    private fun shouldPlayAppAudio(source: FeedbackSource): Boolean {
        if (!soundEnabled) return false
        return when (hardwareScannerBeepMode) {
            HardwareScannerBeepMode.MUTE_ALL -> false
            HardwareScannerBeepMode.READER_ONLY -> source != FeedbackSource.PHYSICAL_READER
            HardwareScannerBeepMode.APP_ONLY,
            HardwareScannerBeepMode.BOTH,
            -> true
        }
    }

    private fun vibrateForTone(tone: FeedbackTone) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }

            if (vibrator == null || !vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = when (tone) {
                    FeedbackTone.OK -> VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
                    FeedbackTone.DUPLICATE -> VibrationEffect.createWaveform(longArrayOf(0L, 65L, 50L, 65L), -1)
                    FeedbackTone.NOT_FOUND -> VibrationEffect.createOneShot(380L, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                when (tone) {
                    FeedbackTone.OK -> vibrator.vibrate(45L)
                    FeedbackTone.DUPLICATE -> vibrator.vibrate(longArrayOf(0L, 65L, 50L, 65L), -1)
                    FeedbackTone.NOT_FOUND -> vibrator.vibrate(380L)
                }
            }
        }
    }

    private fun playToneSequence(profile: BeepSoundProfile, tone: FeedbackTone) {
        runCatching {
            when (tone) {
                FeedbackTone.OK -> playOkBeep(profile)
                FeedbackTone.DUPLICATE -> playDuplicateBeep(profile)
                FeedbackTone.NOT_FOUND -> playNotFoundBeep(profile)
            }
        }
    }

    private fun playOkBeep(profile: BeepSoundProfile) {
        when (profile) {
            BeepSoundProfile.BIP_CAIXA ->
                playSynthesizedWave(startFreqHz = 1280.0, endFreqHz = 1280.0, durationMs = 100, harmonicGain = 0.25f)
            BeepSoundProfile.BIP_MERCADO ->
                playSynthesizedWave(startFreqHz = 1860.0, endFreqHz = 1860.0, durationMs = 105, harmonicGain = 0.15f)
            BeepSoundProfile.BIP_SCANNER_LASER ->
                playSynthesizedWave(startFreqHz = 1480.0, endFreqHz = 2350.0, durationMs = 110, harmonicGain = 0.20f)
            BeepSoundProfile.BIP_CURTO ->
                playSynthesizedWave(startFreqHz = 1400.0, endFreqHz = 1400.0, durationMs = 82, harmonicGain = 0.05f)
            BeepSoundProfile.BIP_METALICO ->
                playSynthesizedWave(
                    startFreqHz = 1640.0,
                    endFreqHz = 1640.0,
                    durationMs = 110,
                    harmonicGain = 0.55f,
                    metallicRatio = 2.41,
                )
            BeepSoundProfile.BIP_MODERNO ->
                playSynthesizedWave(startFreqHz = 1046.5, endFreqHz = 1318.5, durationMs = 115, harmonicGain = 0.12f)
            BeepSoundProfile.BIP_INDUSTRIAL ->
                playSynthesizedWave(
                    startFreqHz = 1120.0,
                    endFreqHz = 1120.0,
                    durationMs = 115,
                    harmonicGain = 0.45f,
                    amplitude = 0.50f,
                )
        }
    }

    private fun playDuplicateBeep(profile: BeepSoundProfile) {
        val baseFreq = when (profile) {
            BeepSoundProfile.BIP_CAIXA -> 920.0
            BeepSoundProfile.BIP_MERCADO -> 1240.0
            BeepSoundProfile.BIP_SCANNER_LASER -> 1520.0
            BeepSoundProfile.BIP_CURTO -> 980.0
            BeepSoundProfile.BIP_METALICO -> 1320.0
            BeepSoundProfile.BIP_MODERNO -> 880.0
            BeepSoundProfile.BIP_INDUSTRIAL -> 820.0
        }
        val harmonic = if (profile == BeepSoundProfile.BIP_METALICO) 0.5f else 0.2f
        val metallic = if (profile == BeepSoundProfile.BIP_METALICO) 2.35 else 2.0

        playSynthesizedWave(
            startFreqHz = baseFreq,
            endFreqHz = baseFreq,
            durationMs = 85,
            harmonicGain = harmonic,
            metallicRatio = metallic,
        )
        Thread.sleep(55)
        playSynthesizedWave(
            startFreqHz = baseFreq * 0.92,
            endFreqHz = baseFreq * 0.92,
            durationMs = 85,
            harmonicGain = harmonic,
            metallicRatio = metallic,
        )
    }

    /**
     * Bip alterado de código não encontrado: alerta grave descendente em dois estágios (320→260 Hz e 210→150 Hz)
     * com harmônicos encorpados de erro para diferenciação clara.
     */
    private fun playNotFoundBeep(profile: BeepSoundProfile) {
        val (firstStart, firstEnd, secondStart, secondEnd, harmonic, amp) = when (profile) {
            BeepSoundProfile.BIP_CAIXA -> ErrorToneSpec(320.0, 260.0, 210.0, 155.0, 0.36f, 0.44f)
            BeepSoundProfile.BIP_MERCADO -> ErrorToneSpec(340.0, 275.0, 225.0, 165.0, 0.32f, 0.44f)
            BeepSoundProfile.BIP_SCANNER_LASER -> ErrorToneSpec(360.0, 250.0, 200.0, 145.0, 0.40f, 0.46f)
            BeepSoundProfile.BIP_CURTO -> ErrorToneSpec(300.0, 250.0, 200.0, 160.0, 0.28f, 0.44f)
            BeepSoundProfile.BIP_METALICO -> ErrorToneSpec(330.0, 270.0, 215.0, 160.0, 0.52f, 0.46f)
            BeepSoundProfile.BIP_MODERNO -> ErrorToneSpec(310.0, 246.9, 196.0, 146.8, 0.26f, 0.42f)
            BeepSoundProfile.BIP_INDUSTRIAL -> ErrorToneSpec(290.0, 230.0, 185.0, 135.0, 0.58f, 0.54f)
        }
        val ratio = if (profile == BeepSoundProfile.BIP_METALICO) 2.25 else 1.5
        playSynthesizedWave(
            startFreqHz = firstStart,
            endFreqHz = firstEnd,
            durationMs = 125,
            harmonicGain = harmonic,
            metallicRatio = ratio,
            amplitude = amp,
        )
        Thread.sleep(45)
        playSynthesizedWave(
            startFreqHz = secondStart,
            endFreqHz = secondEnd,
            durationMs = 270,
            harmonicGain = harmonic,
            metallicRatio = ratio,
            amplitude = amp,
        )
    }

    private data class ErrorToneSpec(
        val firstStartHz: Double,
        val firstEndHz: Double,
        val secondStartHz: Double,
        val secondEndHz: Double,
        val harmonic: Float,
        val amplitude: Float,
    )

    private fun playSynthesizedWave(
        startFreqHz: Double,
        endFreqHz: Double,
        durationMs: Int,
        harmonicGain: Float = 0.2f,
        metallicRatio: Double = 2.0,
        amplitude: Float = 0.38f,
    ) {
        val sampleRate = 22_050
        val count = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(1)
        val samples = ShortArray(count)
        val fadeSamples = (count * 0.12f).toInt().coerceAtLeast(1)

        var phase = 0.0
        var harmPhase = 0.0

        for (i in 0 until count) {
            val progress = i.toDouble() / count.toDouble()
            val freq = startFreqHz + (endFreqHz - startFreqHz) * progress
            val phaseStep = 2.0 * PI * freq / sampleRate
            phase += phaseStep
            harmPhase += phaseStep * metallicRatio

            val envelope = when {
                i < fadeSamples -> i.toFloat() / fadeSamples
                i > count - fadeSamples -> (count - i).toFloat() / fadeSamples
                else -> 1f
            }

            val rawWave = sin(phase) + (sin(harmPhase) * harmonicGain)
            val normFactor = 1.0 + harmonicGain
            val sampleVal = ((rawWave / normFactor) * envelope * amplitude * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[i] = sampleVal.toShort()
        }

        val minBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(2)
        val rawBytes = samples.size * 2
        val targetBytes = maxOf(rawBytes, minBytes)
        val bufferSamples = if (targetBytes > rawBytes) {
            ShortArray((targetBytes + 1) / 2).also { padded ->
                samples.copyInto(padded)
            }
        } else {
            samples
        }

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(bufferSamples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        try {
            track.write(bufferSamples, 0, bufferSamples.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 15L)
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }
}
