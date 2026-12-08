/*
 * Copyright (C) 2026  Shubham Gorai
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.shub39.rush.shared.core.listener

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import com.shub39.rush.shared.core.RushLogger
import com.shub39.rush.shared.core.dataclasses.SongMeta
import com.shub39.rush.shared.core.getMainArtist
import com.shub39.rush.shared.core.getMainTitle
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

actual object MediaListener {
    private var msm: MediaSessionManager? = null
    private var nls: ComponentName? = null
    private var activeMediaController: MediaController? = null

    // Tracks both controller and callback so stale callbacks can be unregistered cleanly.
    private val registeredSessions =
        mutableMapOf<MediaSession.Token, Pair<MediaController, MediaController.Callback>>()

    private var initialised = false
    private var coroutineScope = CoroutineScope(Dispatchers.IO)
    private var positionUpdateJob: Job? = null
    private var spotifyDelayJob: Job? = null

    // Tracks which Spotify session token has a pending delay so that repeated
    // onActiveSessionsChanged callbacks for the same session (Samsung behaviour) don't
    // reset the 2-second timer.
    private var pendingSpotifyToken: MediaSession.Token? = null

    actual val playbackSpeedFlow: MutableSharedFlow<Float> =
        MutableSharedFlow(replay = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    actual val songInfoFlow: MutableSharedFlow<SongMeta> =
        MutableSharedFlow(replay = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    actual val songPositionFlow: MutableSharedFlow<Long> =
        MutableSharedFlow(replay = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    actual fun startListening(context: Any?) {
        if (context !is Context) return

        try {
            val manager =
                context.getSystemService(MediaSessionManager::class.java)
                    ?: run {
                        RushLogger.e("MediaListener", "MediaSessionManager is null")
                        return
                    }
            val component = ComponentName(context, NotificationListener::class.java)

            if (!initialised) {
                manager.addOnActiveSessionsChangedListener(
                    { controllers -> onActiveSessionsChanged(controllers) },
                    component,
                )
                msm = manager
                nls = component
                initialised = true
                RushLogger.d("MediaListener", "init $manager")
            }

            // Always re-scan active sessions so sessions started in background are picked up.
            val sessions = manager.getActiveSessions(component)
            onActiveSessionsChanged(sessions)
        } catch (e: Exception) {
            RushLogger.e("MediaListener", "Exception $e")
        }
    }

    actual fun onSeekEagerly() {
        if (!initialised) return

        activeMediaController?.let { updateMetadata(it, it.metadata) }
    }

    actual fun seek(timeStamp: Long) {
        activeMediaController?.transportControls?.seekTo(timeStamp)
        activeMediaController?.transportControls?.play()
        coroutineScope.launch { songPositionFlow.emit(timeStamp) }
    }

    actual fun pauseOrResume(resume: Boolean) {
        if (resume) {
            activeMediaController?.transportControls?.play()
        } else {
            activeMediaController?.transportControls?.pause()
        }
    }

    actual fun playNext() {
        activeMediaController?.transportControls?.skipToNext()
    }

    actual fun playPrevious() {
        activeMediaController?.transportControls?.skipToPrevious()
    }

    private fun onActiveSessionsChanged(controllers: List<MediaController?>?) {
        val activeList = controllers?.filterNotNull().orEmpty()
        val activeTokens = activeList.mapTo(mutableSetOf()) { it.sessionToken }

        // Unregister callbacks for sessions that are no longer active
        val staleTokens = registeredSessions.keys.filter { it !in activeTokens }
        staleTokens.forEach { token ->
            registeredSessions.remove(token)?.let { (oldController, oldCallback) ->
                try {
                    oldController.unregisterCallback(oldCallback)
                } catch (_: Exception) {}
            }
        }

        activeList.forEach { controller ->
            RushLogger.d("MediaListener", "Session: $controller (${controller.sessionToken})")

            // Spotify's MediaSession is active before metadata is populated; delay to let it
            // settle. Avoid resetting the timer if the same Spotify token is already pending.
            if (controller.packageName.contains("spotify")) {
                if (
                    pendingSpotifyToken != controller.sessionToken ||
                        spotifyDelayJob?.isActive != true
                ) {
                    spotifyDelayJob?.cancel()
                    pendingSpotifyToken = controller.sessionToken
                    spotifyDelayJob =
                        coroutineScope.launch {
                            delay(2000.milliseconds)
                            pendingSpotifyToken = null
                            setActiveMediaSession(controller)
                        }
                }
            } else if (isActive(controller.playbackState)) {
                spotifyDelayJob?.cancel()
                pendingSpotifyToken = null
                setActiveMediaSession(controller)
            }

            if (!registeredSessions.containsKey(controller.sessionToken)) {
                val callback =
                    object : MediaController.Callback() {
                        override fun onPlaybackStateChanged(state: PlaybackState?) {
                            onPlaybackStateChanged(controller, state)
                        }

                        override fun onMetadataChanged(metadata: MediaMetadata?) {
                            updateMetadata(controller, metadata)
                        }
                    }

                controller.registerCallback(callback)
                registeredSessions[controller.sessionToken] = controller to callback
            }
        }
    }

    private fun isActive(playbackState: PlaybackState?): Boolean {
        if (playbackState == null) return false

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            playbackState.isActive
        } else {
            when (playbackState.state) {
                PlaybackState.STATE_FAST_FORWARDING,
                PlaybackState.STATE_REWINDING,
                PlaybackState.STATE_SKIPPING_TO_PREVIOUS,
                PlaybackState.STATE_SKIPPING_TO_NEXT,
                PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM,
                PlaybackState.STATE_BUFFERING,
                PlaybackState.STATE_CONNECTING,
                PlaybackState.STATE_PLAYING -> true

                else -> false
            }
        }
    }

    private fun onPlaybackStateChanged(controller: MediaController, state: PlaybackState?) {
        if (isActive(state)) {
            setActiveMediaSession(controller)
        } else {
            stopPositionUpdates()
            coroutineScope.launch {
                playbackSpeedFlow.emit(0f)
                state?.position?.let { songPositionFlow.emit(it) }
            }
        }
    }

    private fun setActiveMediaSession(newActive: MediaController) {
        activeMediaController = newActive
        updateMetadata(newActive, newActive.metadata)
        startPositionUpdates()
    }

    private fun startPositionUpdates() {
        positionUpdateJob?.cancel()
        positionUpdateJob =
            coroutineScope.launch {
                while (isActive) {
                    activeMediaController?.let { controller ->
                        if (isActive(controller.playbackState)) {
                            val position = controller.playbackState?.position ?: 0L
                            val speed = controller.playbackState?.playbackSpeed ?: 1f
                            songPositionFlow.emit(position)
                            playbackSpeedFlow.emit(speed)
                        }
                    }
                    delay(1000.milliseconds)
                }
            }
    }

    private fun stopPositionUpdates() {
        positionUpdateJob?.cancel()
        positionUpdateJob = null
    }

    private fun updateMetadata(controller: MediaController, metadata: MediaMetadata?) {
        if (controller.sessionToken != activeMediaController?.sessionToken) return

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: ""
        val artist =
            metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
        val album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)

        coroutineScope.launch {
            if (controller.playbackState?.let { isActive(it) } == true) {
                songInfoFlow.emit(
                    SongMeta(
                        title = getMainTitle(title),
                        artist = artist?.let { getMainArtist(it) },
                        album = album,
                        duration = duration,
                    )
                )
                playbackSpeedFlow.emit(controller.playbackState?.playbackSpeed ?: 1f)
                controller.playbackState?.position?.let { songPositionFlow.emit(it) }
            }
        }
    }
}
