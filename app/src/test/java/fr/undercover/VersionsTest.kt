package fr.undercover.update

import org.junit.Assert.*
import org.junit.Test

class VersionsTest {
    @Test fun compare() {
        assertTrue(Versions.isNewer("v1.1.0", "1.0.0"))
        assertTrue(Versions.isNewer("1.10.0", "1.9.9"))
        assertTrue(Versions.isNewer("2.0", "1.9.9"))
        assertFalse(Versions.isNewer("1.0.0", "1.0.0"))
        assertFalse(Versions.isNewer("v1.0", "1.0.0"))
        assertFalse(Versions.isNewer("1.0.9", "1.1.0"))
        assertTrue(Versions.isNewer("1.0.1", "1.0"))
        assertEquals(0, Versions.compare("v1.2.0-beta", "1.2"))
    }
}
