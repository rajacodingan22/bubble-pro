package com.example.core

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri

/**
 * Real MediaPlayer engine. Sources are either real files from the device
 * MediaStore (preferred, loaded by the ViewModel) or bundled generated
 * audio in res/raw as a fallback when the device has no music / no permission.
 */
class BubbleMusicPlayer(private val context: Context) {

    private var player: MediaPlayer? = null
    private var currentKey: String? = null

    var onCompletion: (() -> Unit)? = null
    var onError: ((String) -> Unit)? = null

    val isPlaying: Boolean get() = runCatching { player?.isPlaying == true }.getOrDefault(false)
    val positionSec: Int get() = runCatching { (player?.currentPosition ?: 0) / 1000 }.getOrDefault(0)
    val durationSec: Int get() = runCatching {
        val d = player?.duration ?: 0
        if (d > 0) d / 1000 else 0
    }.getOrDefault(0)

    fun playRaw(resId: Int, key: String): Boolean {
        if (currentKey == key && player != null) return resume()
        return try {
            releasePlayer()
            val mp = MediaPlayer.create(context, resId) ?: return false
            attach(mp, key)
            mp.start()
            true
        } catch (e: Exception) {
            onError?.invoke(e.message ?: "Gagal memutar audio")
            false
        }
    }

    fun playUri(uri: Uri, key: String): Boolean {
        if (currentKey == key && player != null) return resume()
        return try {
            releasePlayer()
            val mp = MediaPlayer()
            mp.setDataSource(context, uri)
            mp.prepare()
            attach(mp, key)
            mp.start()
            true
        } catch (e: Exception) {
            onError?.invoke(e.message ?: "Gagal memutar audio")
            false
        }
    }

    private fun attach(mp: MediaPlayer, key: String) {
        player = mp
        currentKey = key
        mp.setOnCompletionListener { onCompletion?.invoke() }
        mp.setOnErrorListener { _, what, extra ->
            onError?.invoke("MediaPlayer error what=$what extra=$extra")
            true
        }
    }

    fun pause() {
        runCatching { if (player?.isPlaying == true) player?.pause() }
    }

    fun resume(): Boolean = try {
        if (player == null) {
            false
        } else {
            if (player?.isPlaying != true) player?.start()
            true
        }
    } catch (e: Exception) {
        onError?.invoke(e.message ?: "Gagal melanjutkan audio")
        false
    }

    fun seekTo(sec: Int) {
        runCatching { player?.seekTo(sec.coerceAtLeast(0) * 1000) }
    }

    fun release() {
        releasePlayer()
        currentKey = null
    }

    private fun releasePlayer() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
    }
}
