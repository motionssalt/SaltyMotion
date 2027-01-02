package com.motionsalt.saltystudio.export

import java.io.OutputStream
import kotlin.math.roundToInt

/**
 * A small streaming GIF89a writer: one fixed palette (6 x 7 x 6 colours) with ordered dithering,
 * index 255 transparent, loops for ever. Frames are ARGB ints, top row first.
 */
class GifWriter(private val out: OutputStream, private val width: Int, private val height: Int, private val fps: Int) {
    private var frame = 0

    init {
        out.write("GIF89a".toByteArray())
        short(width); short(height)
        out.write(byteArrayOf(0xF7.toByte(), 0, 0)) // global table of 256 colours
        for (i in 0 until 256) {
            if (i < 252) { out.write(i / 42 * 255 / 5); out.write(i / 6 % 7 * 255 / 6); out.write(i % 6 * 255 / 5) }
            else repeat(3) { out.write(0) }
        }
        out.write(byteArrayOf(0x21, 0xFF.toByte(), 11)); out.write("NETSCAPE2.0".toByteArray())
        out.write(byteArrayOf(3, 1, 0, 0, 0))
    }

    private fun short(v: Int) { out.write(v and 255); out.write(v shr 8 and 255) }

    fun add(argb: IntArray) {
        require(argb.size == width * height)
        // Delays are whole centiseconds; spreading the rounding keeps the total length right.
        val delay = ((frame + 1) * 100.0 / fps).roundToInt() - (frame * 100.0 / fps).roundToInt()
        frame++
        out.write(byteArrayOf(0x21, 0xF9.toByte(), 4, 0x09)) // restore to background, has transparency
        short(delay); out.write(255); out.write(0)
        out.write(0x2C); short(0); short(0); short(width); short(height); out.write(0)
        lzw(ByteArray(argb.size) { index(argb[it], it % width, it / width).toByte() })
    }

    fun finish() { out.write(0x3B); out.flush() }

    private fun index(c: Int, x: Int, y: Int): Int {
        if (c ushr 24 < 128) return 255
        val d = (BAYER[(y and 3) * 4 + (x and 3)] + 0.5) / 16.0
        fun level(v: Int, steps: Int) = (v * steps / 255.0 + d).toInt().coerceIn(0, steps)
        return level(c shr 16 and 255, 5) * 42 + level(c shr 8 and 255, 6) * 6 + level(c and 255, 5)
    }

    private fun lzw(pixels: ByteArray) {
        out.write(8)
        val block = ByteArray(255)
        var used = 0
        var bits = 0
        var pending = 0
        var size = 9
        var next = 258
        val table = HashMap<Int, Int>(8192)
        fun flush() { if (used > 0) { out.write(used); out.write(block, 0, used); used = 0 } }
        fun emit(code: Int) {
            bits = bits or (code shl pending); pending += size
            while (pending >= 8) {
                block[used++] = bits.toByte(); bits = bits ushr 8; pending -= 8
                if (used == 255) flush()
            }
        }
        emit(256)
        var prefix = pixels[0].toInt() and 255
        for (i in 1 until pixels.size) {
            val k = pixels[i].toInt() and 255
            val key = prefix shl 8 or k
            val found = table[key]
            if (found != null) { prefix = found; continue }
            emit(prefix)
            if (next < 4096) {
                table[key] = next++
                // The decoder is one entry behind, so widen only after passing the limit.
                if (next > (1 shl size) && size < 12) size++
            } else {
                emit(256); table.clear(); next = 258; size = 9
            }
            prefix = k
        }
        emit(prefix)
        emit(257)
        if (pending > 0) block[used++] = bits.toByte()
        flush()
        out.write(0)
    }

    private companion object { val BAYER = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5) }
}
