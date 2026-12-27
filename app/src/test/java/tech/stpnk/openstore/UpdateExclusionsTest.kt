package tech.stpnk.openstore

import android.app.Application
import tech.stpnk.openstore.data.repository.UpdateExclusions
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class UpdateExclusionsTest {
    private lateinit var exclusions: UpdateExclusions

    @Before fun reset() {
        exclusions = UpdateExclusions(RuntimeEnvironment.getApplication())
        exclusions.preferences.edit().clear().commit()
    }

    @Test fun exclusionsSurviveReopeningAndKeepDisplayMetadata() {
        exclusions.add("example.app", "Example", "https://example.org/icon.png")
        val reopened = UpdateExclusions(RuntimeEnvironment.getApplication())
        assertTrue(reopened.contains("example.app"))
        assertEquals("Example", reopened.entries().single().name)
        assertEquals("https://example.org/icon.png", reopened.entries().single().iconUrl)
    }

    @Test fun removingOneExclusionRestoresOnlyThatApp() {
        exclusions.add("example.one", "One", null)
        exclusions.add("example.two", "Two", null)
        exclusions.remove("example.one")
        assertFalse(exclusions.contains("example.one"))
        assertTrue(exclusions.contains("example.two"))
        assertFalse(exclusions.preferences.contains("name:example.one"))
    }

    @Test fun duplicateExclusionsUpdateMetadataWithoutDuplicateRows() {
        exclusions.add("example.app", "Old name", null)
        exclusions.add("example.app", "New name", "https://example.org/new.png")
        assertEquals(1, exclusions.entries().size)
        assertEquals("New name", exclusions.entries().single().name)
    }

    @Test fun aPreviouslyReadPackageSetIsNotChangedByLaterWrites() {
        exclusions.add("example.one", "One", null)
        val previous = exclusions.packages
        exclusions.add("example.two", "Two", null)
        assertEquals(setOf("example.one"), previous)
        assertEquals(setOf("example.one", "example.two"), exclusions.packages)
    }
}
