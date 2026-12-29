package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.DocumentService
import com.example.core.IsoDate
import com.example.core.SecurityManager
import com.example.data.CycleCareRepository
import com.example.data.db.AdminSettingKeys
import com.example.data.db.AppDatabase
import com.example.data.db.ReviewStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CycleCareRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: CycleCareRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = CycleCareRepository(db, DocumentService(context))
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun appNameMatchesCycleAndCare() {
        assertEquals("Cycle & Care", context.getString(R.string.app_name))
    }

    @Test
    fun seededContentMarkedPendingReviewAndGhana112() = runTest {
        repo.ensureSeeded()
        val articles = repo.articles.first()
        assertTrue(articles.isNotEmpty())
        assertTrue(articles.all { it.reviewStatus == ReviewStatus.PENDING })
        val adminSettings = repo.adminSettings.first()
        assertEquals("112", adminSettings[AdminSettingKeys.EMERGENCY_NUMBER])
        assertEquals("Ghana", adminSettings[AdminSettingKeys.EMERGENCY_COUNTRY])
    }

    @Test
    fun periodAndCheckInPersistenceAndDuplicateProtection() = runTest {
        repo.ensureSeeded()
        val start = IsoDate.today().minusDays(10)
        val end = IsoDate.today().minusDays(6)

        val addRes = repo.addPeriodRecord(start, null, "Medium", "First note")
        assertTrue(addRes.isSuccess)
        // Duplicate start date blocked
        assertTrue(repo.addPeriodRecord(start, end, "Light", "").isFailure)
        // Update end date separately
        val saved = addRes.getOrThrow()
        assertTrue(repo.updatePeriodRecord(saved, start, end, "Medium", "Updated").isSuccess)
        assertEquals(end.toIsoString(), repo.periods.first().first().endDate)

        // Check-in duplicate prompt enforcement
        val c1 = repo.saveDailyCheckIn(
            existingId = null, date = start, mood = "Calm", energyLevel = 3, wellbeing = "Good",
            symptoms = listOf("Cramps", "Fatigue"), discomfortLevel = 2, sleepQuality = "Good",
            observations = "", notes = "", allowOverwriteSameDate = false
        )
        assertTrue(c1.isSuccess)
        val dup = repo.saveDailyCheckIn(
            existingId = null, date = start, mood = "Happy", energyLevel = 4, wellbeing = "Great",
            symptoms = listOf("Bloating"), discomfortLevel = 1, sleepQuality = "Restful",
            observations = "", notes = "", allowOverwriteSameDate = false
        )
        assertTrue(dup.exceptionOrNull() is CycleCareRepository.DuplicateCheckInException)
        val overwrite = repo.saveDailyCheckIn(
            existingId = c1.getOrThrow().id, date = start, mood = "Happy", energyLevel = 4,
            wellbeing = "Great", symptoms = listOf("Bloating"), discomfortLevel = 1,
            sleepQuality = "Restful", observations = "", notes = "", allowOverwriteSameDate = true
        )
        assertTrue(overwrite.isSuccess)
        val allCheckIns = repo.checkIns.first()
        assertEquals(1, allCheckIns.size)
        assertEquals(listOf("Bloating"), allCheckIns.first().symptomNames)
    }

    @Test
    fun securityManagerHashesPinWithoutPlaintextAndLocksOut() {
        val sec = SecurityManager(context)
        sec.clearUserPin()
        assertFalse(sec.isUserPinEnabled())
        assertTrue(sec.setUserPin("123").isFailure) // too short
        assertTrue(sec.setUserPin("2580").isSuccess)
        assertTrue(sec.isUserPinEnabled())

        val prefs = context.getSharedPreferences("cycle_care_security", Context.MODE_PRIVATE)
        val storedValues = prefs.all.values.joinToString(" ")
        assertFalse("PIN must never be stored in plaintext", storedValues.contains("2580"))

        assertTrue(sec.verifyUserPin("2580") is SecurityManager.PinVerifyResult.Success)
        repeat(4) {
            assertTrue(sec.verifyUserPin("9999") is SecurityManager.PinVerifyResult.Invalid)
        }
        assertTrue(sec.verifyUserPin("9999") is SecurityManager.PinVerifyResult.LockedOut)
    }
}
