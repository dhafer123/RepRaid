package com.dhafer.repraid.history

import android.database.sqlite.SQLiteDatabaseCorruptException
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.TestApp
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.ui.theme.RepRaidTheme
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The list of past fights, opened from home like the player does. */
@RunWith(AndroidJUnit4::class)
class PastFightsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val phoneZone = TimeZone.getDefault()

    @Before
    fun setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"))
        HeroStore(compose.activity).hero = Hero.Male
    }

    @After
    fun tearDown() = TimeZone.setDefault(phoneZone)

    private val squats = FinishedFight(
        id = 1,
        finishedAt = ZonedDateTime.of(2024, 3, 15, 18, 5, 0, 0, ZoneId.of("Europe/Berlin")).toInstant().toEpochMilli(),
        bossId = "snooze-slime",
        exercise = Exercise.Squats,
        reps = 18,
        formScore = 97,
        bestCombo = 18,
    )
    private val pushUps =
        squats.copy(id = 2, finishedAt = squats.finishedAt + 86_400_000, exercise = Exercise.PushUps, reps = 1, formScore = 88)

    private val saved = MutableStateFlow(Result.success(emptyList<FinishedFight>()))

    private fun app(fights: Flow<Result<List<FinishedFight>>> = saved) = @Composable {
        RepRaidTheme { TestApp(fights = fights) { } }
    }

    private fun openPastFights() = compose.onNodeWithText("Past fights").performClick()

    @Test
    fun `each fight has its date, boss, reps and score, the newest first`() {
        saved.value = Result.success(listOf(pushUps, squats))
        compose.setContent(app())
        openPastFights()
        val newer = compose.onNode(
            hasText("Snooze Slime") and hasText("1 push-up") and hasText("88") and hasText("Mar 16, 2024", substring = true),
        ).assertIsDisplayed()
        val older = compose.onNode(
            hasText("Snooze Slime") and hasText("18 squats") and hasText("97") and
                hasText("Mar 15, 2024", substring = true) and hasText("6:05", substring = true),
        ).assertIsDisplayed()
        assertTrue(newer.getUnclippedBoundsInRoot().bottom <= older.getUnclippedBoundsInRoot().top)
    }

    @Test
    fun `a fight from this year has no year`() {
        SystemClock.setCurrentTimeMillis(pushUps.finishedAt)
        saved.value = Result.success(listOf(squats))
        compose.setContent(app())
        openPastFights()
        compose.onNodeWithText("Mar 15", substring = true).assertIsDisplayed()
        compose.onNodeWithText("2024", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a new player reads how to get a fight into the list`() {
        compose.setContent(app())
        openPastFights()
        compose.onNodeWithText("No fights yet", substring = true).assertIsDisplayed()

        saved.value = Result.success(listOf(squats))
        compose.onNodeWithText("18 squats").assertIsDisplayed()
        compose.onNodeWithText("No fights yet", substring = true).assertDoesNotExist()
    }

    @Test
    fun `fights that can't be read aren't called no fights`() {
        saved.value = Result.failure(SQLiteDatabaseCorruptException())
        compose.setContent(app())
        openPastFights()
        compose.onNodeWithText("can't be read", substring = true).assertIsDisplayed()
        compose.onNodeWithText("No fights yet", substring = true).assertDoesNotExist()
    }

    @Test
    fun `nothing is claimed while the fights are loading`() {
        compose.setContent(app(fights = emptyFlow()))
        openPastFights()
        compose.onNodeWithText("Past fights").assertIsDisplayed()
        compose.onNodeWithText("No fights yet", substring = true).assertDoesNotExist()
        compose.onNodeWithText("can't be read", substring = true).assertDoesNotExist()
    }

    @Test
    fun `turning the phone keeps the place in a long list, and back leads home`() {
        saved.value = Result.success(List(100) { squats.copy(id = 100L - it, reps = 100 - it) })
        // Like the real activity, which sets its content again after each turn.
        compose.activityRule.scenario.onActivity { it.setContent(content = app()) }
        openPastFights()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("40 squats"))
        val top = compose.onNodeWithText("40 squats").assertIsDisplayed().getUnclippedBoundsInRoot().top

        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { it.setContent(content = app()) }
        compose.onNodeWithText("40 squats").assertIsDisplayed().assertTopPositionInRootIsEqualTo(top)

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Fight").assertIsDisplayed()
    }
}
