package io.github.haku64.dsbalance.domain

import io.github.haku64.dsbalance.domain.model.VersionComparer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparerTest {

    @Test
    fun newerVersions_areDetected() {
        assertTrue(VersionComparer.isNewer("1.0.1", "1.0.0"))
        assertTrue(VersionComparer.isNewer("1.1.0", "1.0.9"))
        assertTrue(VersionComparer.isNewer("2.0.0", "1.9.9"))
        assertTrue(VersionComparer.isNewer("v1.2.0", "1.1.0"))
        assertTrue(VersionComparer.isNewer("1.0.0.1", "1.0.0"))
        assertTrue(VersionComparer.isNewer("1.0.10", "1.0.9"))
    }

    @Test
    fun sameOrOlderVersions_areNotNewer() {
        assertFalse(VersionComparer.isNewer("1.0.0", "1.0.0"))
        assertFalse(VersionComparer.isNewer("v1.0.0", "1.0.0"))
        assertFalse(VersionComparer.isNewer("0.9.9", "1.0.0"))
        assertFalse(VersionComparer.isNewer("1.0", "1.0.0"))
        assertFalse(VersionComparer.isNewer("1.0.0", "1.0"))
    }

    @Test
    fun prereleaseTags_areNotOfferedAsUpdates() {
        assertFalse(VersionComparer.isNewer("1.2.0-beta1", "1.0.0"))
        assertFalse(VersionComparer.isNewer("v2.0.0-rc.1", "1.0.0"))
    }

    @Test
    fun invalidInputs_doNotCrash() {
        assertFalse(VersionComparer.isNewer("", "1.0.0"))
        assertFalse(VersionComparer.isNewer("latest", "1.0.0"))
        assertFalse(VersionComparer.isNewer("1.0.x", "1.0.0"))
        assertFalse(VersionComparer.isNewer("1.0.1", "dev"))
    }

    @Test
    fun normalize_stripsLeadingV() {
        assertTrue(VersionComparer.normalize(" v1.2.3 ") == "1.2.3")
        assertTrue(VersionComparer.normalize("V2.0.0") == "2.0.0")
    }
}
