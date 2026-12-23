package com.example.data.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns

/**
 * Lightweight on-device MediaPlayer wrapper for the Focus goal audio playlist.
 * Only plays real audio files explicitly selected by the user via the system picker.
 */
class GoalAudioPlayer {
    private var mediaPlayer: MediaPlayer? = null
    private var loadedUri: String? = null

    fun play(
        context: Context,
        uriString: String,
        onCompleted: () -> Unit,
        onError: (String) -> Unit,
    ) {
        stop()
        runCatching {
            val uri = Uri.parse(uriString)
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                setDataSource(context.applicationContext, uri)
                setOnPreparedListener { mp ->
                    runCatching { mp.start() }.onFailure { err ->
                        onError(err.message ?: "Unable to play audio")
                    }
                }
                setOnCompletionListener {
                    onCompleted()
                }
                setOnErrorListener { _, _, _ ->
                    onError("Unable to play selected audio file")
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
            loadedUri = uriString
        }.onFailure { err ->
            stop()
            onError(err.message ?: "Audio file unavailable")
        }
    }

    fun pause() {
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.pause()
            }
        }
    }

    fun resume(
        context: Context,
        uriString: String,
        onCompleted: () -> Unit,
        onError: (String) -> Unit,
    ): Boolean {
        val mp = mediaPlayer
        return if (mp != null && loadedUri == uriString) {
            runCatching {
                mp.start()
                true
            }.getOrElse {
                play(context, uriString, onCompleted, onError)
                true
            }
        } else {
            play(context, uriString, onCompleted, onError)
            true
        }
    }

    fun stop() {
        val old = mediaPlayer
        mediaPlayer = null
        loadedUri = null
        if (old != null) {
            runCatching {
                old.setOnPreparedListener(null)
                old.setOnCompletionListener(null)
                old.setOnErrorListener(null)
                if (old.isPlaying) old.stop()
                old.reset()
                old.release()
            }
        }
    }
}

fun resolveAudioDisplayName(context: Context, uri: Uri): String {
    val queried = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        }
    }.getOrNull()
    val rawName = queried?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        ?: "Audio Track"
    val dotIdx = rawName.lastIndexOf('.')
    return if (dotIdx > 0 && dotIdx >= rawName.length - 5) {
        rawName.substring(0, dotIdx)
    } else {
        rawName
    }
}
