package com.example.presentation.screens.chat

import android.content.Context
import android.media.AudioManager
import io.livekit.android.LiveKit
import io.livekit.android.room.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MotorVoiceChatManager(
    private val appContext: Context
) {
    private var room: Room? = null
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var savedVoiceVolume: Int? = null

    suspend fun connect(serverUrl: String, token: String, enableMic: Boolean) {
        disconnect()
        val liveKitRoom = withContext(Dispatchers.IO) {
            val createdRoom = LiveKit.create(appContext)
            createdRoom.connect(serverUrl, token)
            createdRoom
        }
        room = liveKitRoom
        liveKitRoom.localParticipant.setMicrophoneEnabled(enableMic)
    }

    suspend fun setMicrophoneEnabled(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            room?.localParticipant?.setMicrophoneEnabled(enabled)
        }
    }

    fun setSpeakerMuted(muted: Boolean) {
        val stream = AudioManager.STREAM_VOICE_CALL
        if (muted) {
            if (savedVoiceVolume == null) {
                savedVoiceVolume = audioManager.getStreamVolume(stream)
            }
            audioManager.setStreamVolume(stream, 0, 0)
        } else {
            val restore = savedVoiceVolume ?: audioManager.getStreamMaxVolume(stream) / 2
            audioManager.setStreamVolume(stream, restore.coerceAtLeast(1), 0)
            savedVoiceVolume = null
        }
    }

    suspend fun disconnect() {
        withContext(Dispatchers.IO) {
            room?.disconnect()
        }
        room = null
        savedVoiceVolume = null
    }

    fun remoteParticipantCount(): Int = room?.remoteParticipants?.size ?: 0
}
