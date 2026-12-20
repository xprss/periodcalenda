package io.github.xprss.periodcalenda

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.xprss.periodcalenda.data.PeriodRepository
import io.github.xprss.periodcalenda.ui.CicloApp
import io.github.xprss.periodcalenda.ui.theme.CicloTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var repo: PeriodRepository

    @Before
    fun setUp() {
        repo = freshRepository()
        compose.setContent { CicloTheme { CicloApp(repo) } }
    }

    @Test
    fun bigButtonStartsAndEndsThePeriod() {
        compose.onNodeWithText(context.getString(R.string.status_no_data_title)).assertIsDisplayed()

        compose.onNodeWithText(context.getString(R.string.action_start)).performClick()
        compose.waitForIdle()
        compose.onNodeWithText(context.getString(R.string.status_in_period_title, 1)).assertIsDisplayed()
        assertTrue(repo.current.periods.single().isOngoing)

        compose.onNodeWithText(context.getString(R.string.action_end)).performClick()
        compose.waitForIdle()
        assertEquals(LocalDate.now(), repo.current.periods.single().end)
    }

    @Test
    fun descriptionCanBeAddedToTheOngoingPeriod() {
        compose.onNodeWithText(context.getString(R.string.action_start)).performClick()
        // Let the "start saved" snackbar go away: it sits over the bottom of the screen.
        compose.mainClock.advanceTimeBy(15_000)
        compose.waitForIdle()
        compose.onNodeWithText(context.getString(R.string.note_add)).performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText(context.getString(R.string.note_hint)).assertExists()
        compose.onNode(hasSetTextAction()).performTextInput("Crampi forti")
        compose.onNodeWithText(context.getString(R.string.save)).performClick()
        compose.waitForIdle()
        assertEquals("Crampi forti", repo.current.periods.single().note)
        // Shown under the big button and in the history.
        compose.onAllNodesWithText("Crampi forti").assertCountEquals(2)
        compose.onAllNodesWithText("Crampi forti")[0].performScrollTo().assertIsDisplayed()
    }

    @Test
    fun settingsScreenOpens() {
        compose.onNodeWithContentDescription(context.getString(R.string.settings_title)).performClick()
        compose.waitForIdle()
        compose.onNodeWithText(context.getString(R.string.settings_cycle_length)).assertIsDisplayed()
    }
}
