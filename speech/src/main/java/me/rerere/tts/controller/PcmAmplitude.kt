package me.rerere.tts.controller

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/** Read a duplicate only: metering must never consume or modify the decoder's PCM. */
internal fun decodedPcmAmplitude(buffer: ByteBuffer, encoding: Int): Float {
    val data = buffer.asReadOnlyBuffer().order(ByteOrder.LITTLE_ENDIAN)
    if (!data.hasRemaining()) return 0f
    var squares = 0.0
    var count = 0
    when (encoding) {
        2 -> while (data.remaining() >= 2) {
            val sample = data.short.toDouble() / 32768.0
            squares += sample * sample
            count++
        }
        4 -> while (data.remaining() >= 4) {
            val sample = data.float.takeIf { it.isFinite() }?.coerceIn(-1f, 1f)?.toDouble() ?: 0.0
            squares += sample * sample
            count++
        }
        else -> return 0.5f
    }
    return if (count == 0) 0f else sqrt(squares / count).toFloat().coerceIn(0f, 1f)
}
