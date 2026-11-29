package com.example.core

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class VoiceNoteAudioHelper(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var recordStartMs: Long = 0L

    private var player: MediaPlayer? = null
    private var playbackTempFile: File? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _playingMessageId = MutableStateFlow<String?>(null)
    val playingMessageId: StateFlow<String?> = _playingMessageId.asStateFlow()

    fun startRecording(): Boolean {
        stopRecordingInternal(discard = true)
        return try {
            val outFile = File(context.cacheDir, "nova_vn_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(16000)
            mr.setAudioEncodingBitRate(24000)
            mr.setMaxDuration(22_000)
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            recordingFile = outFile
            recordStartMs = System.currentTimeMillis()
            _isRecording.value = true
            true
        } catch (_: Exception) {
            stopRecordingInternal(discard = true)
            false
        }
    }

    /** Stops active recording and returns Pair(durationSec, base64String) if valid. */
    fun stopRecording(): Pair<Int, String>? {
        val file = recordingFile
        val elapsedSec = ((System.currentTimeMillis() - recordStartMs) / 1000L).toInt().coerceIn(1, 25)
        stopRecordingInternal(discard = false)
        if (file == null || !file.exists()) return null
        return try {
            val bytes = file.readBytes()
            file.delete()
            if (bytes.size < 256) return null
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (b64.length > 345_000) null else elapsedSec to b64
        } catch (_: Exception) {
            runCatching { file.delete() }
            null
        }
    }

    fun cancelRecording() {
        stopRecordingInternal(discard = true)
    }

    private fun stopRecordingInternal(discard: Boolean) {
        try {
            recorder?.apply {
                runCatching { stop() }
                runCatching { release() }
            }
        } catch (_: Exception) {
        } finally {
            recorder = null
            _isRecording.value = false
            if (discard) {
                runCatching { recordingFile?.delete() }
                recordingFile = null
            }
        }
    }

    fun playOrStopBase64(messageId: String, audioBase64: String?) {
        if (_playingMessageId.value == messageId) {
            stopPlayback()
            return
        }
        stopPlayback()
        if (audioBase64.isNullOrBlank()) return
        try {
            val bytes = Base64.decode(audioBase64, Base64.DEFAULT)
            val tmp = File(context.cacheDir, "nova_play_${messageId.take(24)}.m4a")
            tmp.writeBytes(bytes)
            playbackTempFile = tmp
            val mp = MediaPlayer().apply {
                setDataSource(tmp.absolutePath)
                setOnCompletionListener {
                    stopPlayback()
                }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    true
                }
                prepare()
                start()
            }
            player = mp
            _playingMessageId.value = messageId
        } catch (_: Exception) {
            stopPlayback()
        }
    }

    fun stopPlayback() {
        try {
            player?.apply {
                runCatching { if (isPlaying) stop() }
                runCatching { release() }
            }
        } catch (_: Exception) {
        } finally {
            player = null
            _playingMessageId.value = null
            runCatching { playbackTempFile?.delete() }
            playbackTempFile = null
        }
    }

    fun release() {
        stopRecordingInternal(discard = true)
        stopPlayback()
    }
}
