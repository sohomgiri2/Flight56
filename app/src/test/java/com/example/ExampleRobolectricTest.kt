package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SGDataVaultRepository
import com.example.data.SGDataVaultSerializer
import com.example.domain.model.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context is Flight56`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Flight56", appName)
    }

    @Test
    fun `sg datavault seeds defaults, exports, validates and restores`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SGDataVaultRepository(context)
        repo.ensureSeededDefaults()

        val initialProfile = repo.profileFlow.first()
        assertEquals("Pilot-56", initialProfile.playerName)

        // Modify profile & save custom level
        repo.saveProfile(initialProfile.copy(playerName = "SohomAce", totalCoins = 320, bestScore = 42))
        val level = CustomLevel(
            id = "test_lvl_1",
            name = "Test Runway",
            obstacles = listOf(LevelObstacle("o1", 500f, 0.5f, 0.25f))
        )
        repo.saveCustomLevel(level)

        // Create manual backup & export full JSON
        val backup = repo.createBackup("Unit Test Snapshot", isAuto = false)
        assertTrue(backup.sizeBytes > 100)
        val exportedJson = repo.exportFullVaultJson()
        assertTrue(exportedJson.contains("SG DataVault"))
        assertTrue(exportedJson.contains("SohomAce"))

        // Reject invalid/corrupted JSON
        val badResult = SGDataVaultSerializer.validateAndDeserializeVaultSnapshot("{not_valid")
        assertTrue(badResult.isFailure)

        // Clear and restore from backup
        repo.clearAllUserData()
        assertEquals("Pilot-56", repo.profileFlow.first().playerName)

        val restoreResult = repo.restoreFromJson(exportedJson)
        assertTrue(restoreResult.isSuccess)
        val restored = repo.profileFlow.first()
        assertEquals("SohomAce", restored.playerName)
        assertEquals(320, restored.totalCoins)
        assertEquals(42, restored.bestScore)

        // World Builder 3D & legacy profile backward compatibility
        val builtWorld = CustomLevel(
            id = "wb_test",
            name = "Volcano 3D",
            worldId = HoloWorld.VOLCANO_WORLD.id,
            is3D = true,
            lightingIntensity = 1.35f,
            propDensity = 1.4f
        )
        val decodedLevel = SGDataVaultSerializer.deserializeLevel(SGDataVaultSerializer.serializeLevel(builtWorld))
        assertEquals(HoloWorld.VOLCANO_WORLD.id, decodedLevel.worldId)
        assertEquals(1.35f, decodedLevel.lightingIntensity, 0.01f)

        val legacyProfile = SGDataVaultSerializer.deserializeProfile("""{"profileId":"old","playerName":"LegacyPilot","totalCoins":420}""")
        assertEquals("LegacyPilot", legacyProfile.playerName)
        assertEquals(420, legacyProfile.totalCoins)
    }
}
