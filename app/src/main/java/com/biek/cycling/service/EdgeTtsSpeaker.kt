package com.biek.cycling.service

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Natural Vietnamese Neural Voice via Microsoft Edge Read-Aloud WebSocket (vi-VN-HoaiMyNeural).
 * Supports automatic Sec-MS-GEC token generation & server Date clock-skew adjustment.
 */
class EdgeTtsSpeaker(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .build()

    private var mediaPlayer: MediaPlayer? = null
    @Volatile
    private var clockSkewSeconds: Double = 0.0

    suspend fun speak(
        text: String,
        voice: String = DEFAULT_VOICE,
        rate: String = "+4%"
    ): Boolean = withContext(Dispatchers.IO) {
        val mp3Bytes = fetchAudioWithRetry(text, voice, rate)
        if (mp3Bytes == null || mp3Bytes.size < 256) {
            return@withContext false
        }
        playMp3Bytes(mp3Bytes)
    }

    private suspend fun fetchAudioWithRetry(
        text: String,
        voice: String,
        rate: String
    ): ByteArray? {
        val first = fetchAudioOnce(text, voice, rate)
        if (first.audio != null) return first.audio
        if (first.shouldRetryWithNewSkew) {
            val second = fetchAudioOnce(text, voice, rate)
            return second.audio
        }
        return null
    }

    private data class FetchResult(
        val audio: ByteArray? = null,
        val shouldRetryWithNewSkew: Boolean = false
    )

    private suspend fun fetchAudioOnce(
        text: String,
        voice: String,
        rate: String
    ): FetchResult {
        val deferred = CompletableDeferred<FetchResult>()
        val audioBuffer = ByteArrayOutputStream()
        val connId = randomHex32()
        val reqId = randomHex32()
        val secMsGec = generateSecMsGec()

        val url = "wss://speech.platform.bing.com/consumer/speech/synthesize/readaloud/edge/v1" +
            "?TrustedClientToken=$TRUSTED_CLIENT_TOKEN" +
            "&Sec-MS-GEC=$secMsGec" +
            "&Sec-MS-GEC-Version=$SEC_MS_GEC_VERSION" +
            "&ConnectionId=$connId"

        val request = Request.Builder()
            .url(url)
            .header("Pragma", "no-cache")
            .header("Cache-Control", "no-cache")
            .header("Origin", "chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold")
            .header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$CHROMIUM_MAJOR.0.0.0 Safari/537.36 Edg/$CHROMIUM_MAJOR.0.0.0"
            )
            .header("Accept-Encoding", "gzip, deflate, br")
            .header("Accept-Language", "vi-VN,vi;q=0.9,en-US;q=0.8")
            .header("Cookie", "muid=${randomHex32().uppercase(Locale.US)}")
            .build()

        val ws = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val ts = jsTimestamp()
                val configMsg =
                    "X-Timestamp:$ts\r\n" +
                        "Content-Type:application/json; charset=utf-8\r\n" +
                        "Path:speech.config\r\n\r\n" +
                        "{\"context\":{\"synthesis\":{\"audio\":{\"metadataoptions\":{\"sentenceBoundaryEnabled\":\"false\",\"wordBoundaryEnabled\":\"false\"},\"outputFormat\":\"audio-24khz-48kbitrate-mono-mp3\"}}}}\r\n"
                webSocket.send(configMsg)

                val escaped = escapeXml(text)
                val ssml =
                    "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='vi-VN'>" +
                        "<voice name='$voice'>" +
                        "<prosody pitch='+0Hz' rate='$rate' volume='+0%'>$escaped</prosody>" +
                        "</voice></speak>"

                val ssmlMsg =
                    "X-RequestId:$reqId\r\n" +
                        "Content-Type:application/ssml+xml\r\n" +
                        "X-Timestamp:${ts}Z\r\n" +
                        "Path:ssml\r\n\r\n" +
                        ssml
                webSocket.send(ssmlMsg)
            }

            override fun onMessage(webSocket: WebSocket, textMsg: String) {
                if (textMsg.contains("Path:turn.end")) {
                    webSocket.close(1000, "done")
                    if (!deferred.isCompleted) {
                        deferred.complete(FetchResult(audio = audioBuffer.toByteArray()))
                    }
                }
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                val raw = bytes.toByteArray()
                if (raw.size < 2) return
                val headerLen = ((raw[0].toInt() and 0xFF) shl 8) or (raw[1].toInt() and 0xFF)
                val dataStart = 2 + headerLen
                if (dataStart <= raw.size) {
                    val headerStr = String(raw, 2, headerLen, Charsets.UTF_8)
                    if (headerStr.contains("Path:audio")) {
                        audioBuffer.write(raw, dataStart, raw.size - dataStart)
                    }
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                var retry = false
                if (response?.code == 403) {
                    val dateHdr = response.header("Date")
                    if (!dateHdr.isNullOrBlank()) {
                        retry = adjustClockSkew(dateHdr)
                    }
                }
                Log.w(TAG, "EdgeTTS failed (code=${response?.code}): ${t.message}")
                if (!deferred.isCompleted) {
                    deferred.complete(FetchResult(audio = null, shouldRetryWithNewSkew = retry))
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (!deferred.isCompleted) {
                    val data = audioBuffer.toByteArray()
                    deferred.complete(FetchResult(audio = if (data.size >= 256) data else null))
                }
            }
        })

        val result = withTimeoutOrNull(9000L) { deferred.await() }
        if (result == null) {
            ws.cancel()
            return FetchResult(audio = null)
        }
        return result
    }

    private fun playMp3Bytes(mp3Bytes: ByteArray): Boolean {
        return try {
            val outFile = File(context.cacheDir, "edge_tts_announce.mp3")
            outFile.writeBytes(mp3Bytes)

            synchronized(this) {
                try {
                    mediaPlayer?.stop()
                    mediaPlayer?.release()
                } catch (_: Exception) {
                }
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setDataSource(outFile.absolutePath)
                    setOnCompletionListener { player ->
                        try {
                            player.release()
                        } catch (_: Exception) {
                        }
                    }
                    prepare()
                    start()
                }
                mediaPlayer = mp
            }
            true
        } catch (e: Exception) {
            Log.w(TAG, "MediaPlayer playback failed: ${e.message}")
            false
        }
    }

    private fun generateSecMsGec(): String {
        var secs = (System.currentTimeMillis() / 1000.0) + clockSkewSeconds + WIN_EPOCH
        secs -= (secs % 300.0)
        val ticks = (secs * 10_000_000.0).toLong()
        val input = "$ticks$TRUSTED_CLIENT_TOKEN"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.US_ASCII))
        return digest.joinToString("") { "%02X".format(it) }
    }

    private fun adjustClockSkew(serverDateHeader: String): Boolean {
        return try {
            val fmt = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("GMT")
            }
            val serverDate = fmt.parse(serverDateHeader) ?: return false
            val serverSec = serverDate.time / 1000.0
            val localSec = System.currentTimeMillis() / 1000.0
            clockSkewSeconds = serverSec - localSec
            Log.d(TAG, "Adjusted EdgeTTS clockSkewSeconds=$clockSkewSeconds")
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun jsTimestamp(): String {
        val fmt = SimpleDateFormat("EEE MMM dd yyyy HH:mm:ss 'GMT+0000 (Coordinated Universal Time)'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date())
    }

    private fun randomHex32(): String = UUID.randomUUID().toString().replace("-", "")

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    companion object {
        private const val TAG = "EdgeTtsSpeaker"
        const val DEFAULT_VOICE = "vi-VN-HoaiMyNeural"
        private const val TRUSTED_CLIENT_TOKEN = "6A5AA1D4EAFF4E9FB37E23D68491D6F4"
        private const val CHROMIUM_MAJOR = "143"
        private const val CHROMIUM_FULL_VERSION = "143.0.3650.75"
        private const val SEC_MS_GEC_VERSION = "1-$CHROMIUM_FULL_VERSION"
        private const val WIN_EPOCH = 11_644_473_600.0
    }
}
