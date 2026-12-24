package com.example.audio

import android.app.Application
import android.content.Context
import android.util.Log
import com.example.BuildConfig
import im.zego.zegoexpress.ZegoExpressEngine
import im.zego.zegoexpress.callback.IZegoEventHandler
import im.zego.zegoexpress.constants.ZegoRoomStateChangedReason
import im.zego.zegoexpress.constants.ZegoScenario
import im.zego.zegoexpress.constants.ZegoUpdateType
import im.zego.zegoexpress.entity.ZegoEngineProfile
import im.zego.zegoexpress.entity.ZegoRoomConfig
import im.zego.zegoexpress.entity.ZegoStream
import im.zego.zegoexpress.entity.ZegoUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

enum class ZegoConnectionState {
    NOT_CONFIGURED,
    IDLE,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class ZegoLiveStatus(
    val configured: Boolean = false,
    val state: ZegoConnectionState = ZegoConnectionState.NOT_CONFIGURED,
    val currentRoomId: String = "",
    val publishing: Boolean = false,
    val remoteStreamCount: Int = 0,
    val remoteSpeaking: Boolean = false,
    val lastErrorCode: Int = 0
)

/**
 * Production ZegoCloud Express Audio engine bridge for multi-user live voice party rooms.
 * Reads ZEGO_APP_ID and ZEGO_APP_SIGN securely via BuildConfig (injected by Secrets Gradle Plugin).
 */
class ZegoVoiceEngineManager(
    private val context: Context,
    private val onCapturedSoundLevel: (Float) -> Unit
) {
    private val tag = "ZegoVoiceEngine"

    private val appId: Long = BuildConfig.ZEGO_APP_ID.trim().toLongOrNull() ?: 0L
    private val appSign: String = BuildConfig.ZEGO_APP_SIGN.trim()
    val isConfigured: Boolean =
        appId > 0L && appSign.isNotBlank() && appSign != "ZEGO_APP_SIGN_PLACEHOLDER"

    private val _liveStatus = MutableStateFlow(
        ZegoLiveStatus(
            configured = isConfigured,
            state = if (isConfigured) ZegoConnectionState.IDLE else ZegoConnectionState.NOT_CONFIGURED
        )
    )
    val liveStatus: StateFlow<ZegoLiveStatus> = _liveStatus.asStateFlow()

    private var engine: ZegoExpressEngine? = null
    private val activeRemoteStreamIds = LinkedHashSet<String>()
    private var joinedRoomId: String = ""

    private fun ensureEngine(): ZegoExpressEngine? {
        if (!isConfigured) return null
        engine?.let { return it }

        return try {
            val app = context.applicationContext as? Application ?: return null
            val profile = ZegoEngineProfile().apply {
                this.appID = this@ZegoVoiceEngineManager.appId
                this.appSign = this@ZegoVoiceEngineManager.appSign
                this.scenario = ZegoScenario.HIGH_QUALITY_CHATROOM
                this.application = app
            }

            val created = ZegoExpressEngine.createEngine(profile, object : IZegoEventHandler() {
                override fun onRoomStateChanged(
                    roomID: String,
                    reason: ZegoRoomStateChangedReason,
                    errorCode: Int,
                    extendedData: JSONObject?
                ) {
                    val nextState = when (reason) {
                        ZegoRoomStateChangedReason.LOGINING,
                        ZegoRoomStateChangedReason.RECONNECTING -> ZegoConnectionState.CONNECTING
                        ZegoRoomStateChangedReason.LOGINED,
                        ZegoRoomStateChangedReason.RECONNECTED -> ZegoConnectionState.CONNECTED
                        ZegoRoomStateChangedReason.LOGIN_FAILED,
                        ZegoRoomStateChangedReason.RECONNECT_FAILED,
                        ZegoRoomStateChangedReason.KICK_OUT,
                        ZegoRoomStateChangedReason.LOGOUT_FAILED -> ZegoConnectionState.ERROR
                        ZegoRoomStateChangedReason.LOGOUT -> ZegoConnectionState.IDLE
                    }
                    _liveStatus.value = _liveStatus.value.copy(
                        state = nextState,
                        lastErrorCode = errorCode
                    )
                    if (errorCode != 0) {
                        Log.w(tag, "Zego room state changed reason=$reason error=$errorCode")
                    }
                }

                override fun onRoomStreamUpdate(
                    roomID: String,
                    updateType: ZegoUpdateType,
                    streamList: ArrayList<ZegoStream>,
                    extendedData: JSONObject?
                ) {
                    val eng = engine ?: return
                    if (updateType == ZegoUpdateType.ADD) {
                        for (stream in streamList) {
                            if (activeRemoteStreamIds.add(stream.streamID)) {
                                eng.startPlayingStream(stream.streamID)
                            }
                        }
                    } else if (updateType == ZegoUpdateType.DELETE) {
                        for (stream in streamList) {
                            activeRemoteStreamIds.remove(stream.streamID)
                            eng.stopPlayingStream(stream.streamID)
                        }
                    }
                    _liveStatus.value = _liveStatus.value.copy(
                        remoteStreamCount = activeRemoteStreamIds.size
                    )
                }

                override fun onCapturedSoundLevelUpdate(soundLevel: Float) {
                    val normalized = (soundLevel / 100f).coerceIn(0f, 1f)
                    if (_liveStatus.value.publishing) {
                        onCapturedSoundLevel(normalized)
                    }
                }

                override fun onRemoteSoundLevelUpdate(soundLevels: HashMap<String, Float>?) {
                    val speaking = soundLevels?.values?.any { it > 8f } == true
                    _liveStatus.value = _liveStatus.value.copy(remoteSpeaking = speaking)
                }
            })

            created?.apply {
                enableAEC(true)
                enableANS(true)
                enableAGC(true)
                startSoundLevelMonitor(150)
            }
            engine = created
            created
        } catch (e: Exception) {
            Log.e(tag, "Failed to initialize ZegoExpressEngine: ${e.message}", e)
            _liveStatus.value = _liveStatus.value.copy(state = ZegoConnectionState.ERROR)
            null
        }
    }

    fun joinRoom(roomId: String, userId: String, userName: String) {
        if (!isConfigured || roomId.isBlank() || userId.isBlank()) return
        if (joinedRoomId == roomId && _liveStatus.value.state == ZegoConnectionState.CONNECTED) return

        val eng = ensureEngine() ?: return
        if (joinedRoomId.isNotBlank() && joinedRoomId != roomId) {
            leaveRoom()
        }

        joinedRoomId = roomId
        _liveStatus.value = _liveStatus.value.copy(
            state = ZegoConnectionState.CONNECTING,
            currentRoomId = roomId,
            lastErrorCode = 0
        )

        val zegoUser = ZegoUser(userId, userName.ifBlank { userId })
        val config = ZegoRoomConfig().apply {
            isUserStatusNotify = true
        }
        eng.loginRoom(roomId, zegoUser, config) { errorCode, _ ->
            if (errorCode == 0) {
                _liveStatus.value = _liveStatus.value.copy(
                    state = ZegoConnectionState.CONNECTED,
                    lastErrorCode = 0
                )
            } else {
                Log.w(tag, "Zego loginRoom failed code=$errorCode")
                _liveStatus.value = _liveStatus.value.copy(
                    state = ZegoConnectionState.ERROR,
                    lastErrorCode = errorCode
                )
            }
        }
    }

    fun startPublishing(roomId: String, userId: String) {
        if (!isConfigured || roomId.isBlank() || userId.isBlank()) return
        val eng = ensureEngine() ?: return
        val safeStreamId = "${roomId}_${userId}".replace(Regex("[^a-zA-Z0-9_-]"), "_").take(64)
        eng.mutePublishStreamAudio(false)
        eng.startPublishingStream(safeStreamId)
        _liveStatus.value = _liveStatus.value.copy(publishing = true)
    }

    fun stopPublishing() {
        val eng = engine ?: return
        try {
            eng.mutePublishStreamAudio(true)
            eng.stopPublishingStream()
        } catch (_: Exception) {
        }
        _liveStatus.value = _liveStatus.value.copy(publishing = false)
    }

    fun setDeafened(deafened: Boolean) {
        val eng = engine ?: return
        try {
            eng.muteAllPlayAudioStreams(deafened)
        } catch (_: Exception) {
        }
    }

    fun leaveRoom() {
        val eng = engine
        val room = joinedRoomId
        joinedRoomId = ""
        stopPublishing()
        if (eng != null) {
            try {
                for (streamId in activeRemoteStreamIds) {
                    eng.stopPlayingStream(streamId)
                }
                activeRemoteStreamIds.clear()
                if (room.isNotBlank()) {
                    eng.logoutRoom(room)
                } else {
                    eng.logoutRoom()
                }
            } catch (_: Exception) {
            }
        } else {
            activeRemoteStreamIds.clear()
        }
        _liveStatus.value = _liveStatus.value.copy(
            state = if (isConfigured) ZegoConnectionState.IDLE else ZegoConnectionState.NOT_CONFIGURED,
            currentRoomId = "",
            publishing = false,
            remoteStreamCount = 0,
            remoteSpeaking = false
        )
    }

    fun release() {
        leaveRoom()
        if (engine != null) {
            try {
                engine?.stopSoundLevelMonitor()
                ZegoExpressEngine.destroyEngine(null)
            } catch (_: Exception) {
            }
            engine = null
        }
    }
}
