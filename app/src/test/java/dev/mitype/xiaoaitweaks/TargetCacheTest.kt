package dev.mitype.xiaoaitweaks

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TargetCacheTest {
    @Test fun hostCodeNameAndReinstallEachInvalidateTheCache() {
        val version = TargetCache.version(21571, "0.2.1571", 100)
        assertNotEquals(version, TargetCache.version(21572, "0.2.1571", 100))
        assertNotEquals(version, TargetCache.version(21571, "0.2.1572", 100))
        assertNotEquals(version, TargetCache.version(21571, "0.2.1571", 101))
    }

    @Test fun sameVersionReusesValidatedResult() {
        val first = TargetCache("v1", emptyMap<String, String>())
        assertEquals("a", first.resolve("rounded", { "a" }) { it })
        assertTrue(first.changed)
        val next = TargetCache("v1", first.snapshot)
        assertEquals("a", next.resolve("rounded", { error("unexpected scan") }) { it })
        assertFalse(next.changed)
    }

    @Test fun upgradeAndDowngradeReplaceOldEntriesEvenWhenTheyStillBind() {
        var saved = mapOf("version" to "v1", "material" to "old", "removed" to "obsolete")
        for (version in listOf("v2", "v1")) {
            val cache = TargetCache(version, saved)
            val result = cache.resolve("material", { "new-$version" }) { it }
            assertEquals("new-$version", result)
            assertEquals(mapOf("version" to version, "material" to result), cache.snapshot)
            saved = cache.snapshot
        }
    }

    @Test fun staleDescriptorOnlyRescansItsOwnFeature() {
        val cache = TargetCache("v1", mapOf("version" to "v1", "rounded" to "stale", "material" to "ok"))
        assertEquals("ok", cache.resolve("material", { error("unexpected scan") }) { it })
        assertEquals("fixed", cache.resolve("rounded", { "fixed" }) {
            if (it == "stale") throw NoSuchMethodException()
            it
        })
        assertEquals("fixed", cache.snapshot["rounded"])
        assertEquals("ok", cache.snapshot["material"])
    }

    @Test fun failedResolutionIsRetriedOnNextLoad() {
        val cache = TargetCache("v2", mapOf("version" to "v1", "asr_extras" to "old"))
        assertThrows(NoSuchFieldException::class.java) {
            cache.resolve("asr_extras", { "broken" }) { throw NoSuchFieldException() }
        }
        assertFalse(cache.snapshot.containsKey("asr_extras"))
        val next = TargetCache("v2", cache.snapshot)
        assertEquals("fixed", next.resolve("asr_extras", { "fixed" }) { it })
    }
}
