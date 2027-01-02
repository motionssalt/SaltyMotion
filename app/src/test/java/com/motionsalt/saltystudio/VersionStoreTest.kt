package com.motionsalt.saltystudio

import com.motionsalt.saltystudio.data.VersionStore
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class VersionStoreTest {
    @get:Rule val tmp = TemporaryFolder()
    private var now = 1000L
    private fun store(keep: Int = 2) = VersionStore(tmp.root, keep) { now++ }

    @Test fun snapshotSkipsUnchangedAutomaticCopies() {
        val s = store()
        assertNotNull(s.snapshot("p", "one"))
        assertNull(s.snapshot("p", "one"))
        assertNotNull(s.snapshot("p", "one", auto = false))
        assertEquals(2, s.list("p").size)
    }

    @Test fun pruneKeepsNewestAutomaticAndAllManual() {
        val s = store()
        s.snapshot("p", "m", auto = false, name = "Mine")
        for (i in 1..5) s.snapshot("p", "v$i")
        assertEquals(listOf("v5", "v4", "m"), s.list("p").map { it.file.readText() })
        assertEquals("Mine", s.list("p").last().name)
    }

    @Test fun restoreSavesTheCurrentStateFirst() {
        val s = store()
        val old = s.snapshot("p", "old")!!
        assertEquals("old", s.restore("p", old, "current"))
        val newest = s.list("p").first()
        assertEquals("current", newest.file.readText())
        assertFalse(newest.auto)
        assertEquals("Before restore", newest.name)
    }

    @Test fun renameAndDelete() {
        val s = store()
        val v = s.snapshot("p", "x")!!
        s.rename(v, "Draft")
        assertEquals("Draft", s.list("p").single().name)
        s.delete(s.list("p").single())
        assertTrue(s.list("p").isEmpty())
    }
}
