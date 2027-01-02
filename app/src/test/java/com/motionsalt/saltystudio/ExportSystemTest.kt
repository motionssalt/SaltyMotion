package com.motionsalt.saltystudio

import com.motionsalt.saltystudio.export.ExportKind
import com.motionsalt.saltystudio.export.ExportNames
import com.motionsalt.saltystudio.export.GifWriter
import com.motionsalt.saltystudio.export.ProjectPackage
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files

class ExportSystemTest {
    @Test fun eachTypeHasItsFixedFolderAndName() {
        assertEquals("Movies/Salty Studio", ExportKind.VIDEO.folder)
        assertEquals("Music/Salty Studio", ExportKind.AUDIO.folder)
        assertEquals("Pictures/Salty Studio", ExportKind.FRAME.folder)
        assertEquals("Documents/Salty Studio", ExportKind.PACKAGE.folder)
        assertEquals("My_cut_.mp4", ExportNames.file("My/cut?", ExportKind.VIDEO))
        assertEquals("project.gif", ExportNames.file("   ", ExportKind.GIF))
        assertEquals("Pictures/Salty Studio/a 7", ExportNames.sequenceFolder("a", 7))
        assertEquals("a_00012.png", ExportNames.sequenceFile("a", 12))
    }

    /** Decodes our own LZW stream and checks every pixel, including a noisy frame that fills the code table. */
    @Test fun gifFramesDecodeToWhatWasEncoded() {
        val w = 160
        val h = 120
        val random = java.util.Random(1)
        // Pure palette corners survive dithering exactly.
        val colours = intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFF0000.toInt(), 0xFF00FF00.toInt(), 0xFF0000FF.toInt(), 0)
        val expected = intArrayOf(0, 251, 210, 36, 5, 255)
        val picks = IntArray(w * h) { random.nextInt(colours.size) }
        val bytes = ByteArrayOutputStream()
        GifWriter(bytes, w, h, 10).apply { add(IntArray(w * h) { colours[picks[it]] }); finish() }
        val data = bytes.toByteArray()
        assertEquals("GIF89a", String(data, 0, 6))
        var at = 13 + 768 + 19 + 8 + 10 // header, table, loop block, control block, image descriptor
        assertEquals(8, data[at++].toInt())
        val stream = ByteArrayOutputStream()
        while (data[at].toInt() != 0) {
            val n = data[at].toInt() and 255
            stream.write(data, at + 1, n)
            at += n + 1
        }
        val decoded = unlzw(stream.toByteArray())
        assertEquals(w * h, decoded.size)
        for (i in picks.indices) assertEquals("pixel $i", expected[picks[i]], decoded[i])
    }

    private fun unlzw(data: ByteArray): List<Int> {
        var bit = 0
        var size = 9
        fun read(): Int {
            var v = 0
            for (i in 0 until size) { v = v or ((data[bit / 8].toInt() shr (bit % 8) and 1) shl i); bit++ }
            return v
        }
        val table = ArrayList<List<Int>>()
        fun reset() { table.clear(); for (i in 0 until 258) table.add(listOf(i)); size = 9 }
        reset()
        val out = ArrayList<Int>()
        var previous: List<Int>? = null
        while (true) {
            val code = read()
            if (code == 256) { reset(); previous = null; continue }
            if (code == 257) return out
            val entry = if (code < table.size) table[code] else previous!! + previous!![0]
            out.addAll(entry)
            previous?.let { if (table.size < 4096) table.add(it + entry[0]) }
            if (table.size == (1 shl size) && size < 12) size++
            previous = entry
        }
    }

    @Test fun packageRoundTripsProjectAndMedia() {
        val json = """{"name":"n","media":[{"id":"m","name":"a.mp4","uri":"content://x/1","path":""}],"extra":5}"""
        val zip = ByteArrayOutputStream()
        ProjectPackage.write(json, zip, { ByteArrayInputStream(byteArrayOf(1, 2, 3)) })
        val dir = Files.createTempDirectory("pkg").toFile()
        val back = JSONObject(ProjectPackage.read(ByteArrayInputStream(zip.toByteArray()), dir) { "file://${it.path}" })
        val media = back.getJSONArray("media").getJSONObject(0)
        assertArrayEquals(byteArrayOf(1, 2, 3), File(media.getString("path")).readBytes())
        assertTrue(media.getString("uri").startsWith("file://"))
        assertEquals(5, back.getInt("extra"))
    }

    @Test fun packageRejectsPathsOutsideItsFolder() {
        val bytes = ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(bytes).use { it.putNextEntry(java.util.zip.ZipEntry("../evil")); it.write(1); it.closeEntry() }
        val dir = Files.createTempDirectory("pkg").toFile()
        assertThrows(java.io.IOException::class.java) { ProjectPackage.read(ByteArrayInputStream(bytes.toByteArray()), dir) { it.path } }
        assertFalse(File(dir.parentFile, "evil").exists())
    }
}
