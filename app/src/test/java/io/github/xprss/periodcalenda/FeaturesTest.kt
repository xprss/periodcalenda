package io.github.xprss.periodcalenda

import android.content.Context
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.xprss.periodcalenda.core.Period
import io.github.xprss.periodcalenda.data.AppState
import io.github.xprss.periodcalenda.data.PeriodRepository
import io.github.xprss.periodcalenda.ui.AppLocale
import io.github.xprss.periodcalenda.widget.WidgetUpdater
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class FeaturesTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var repo: PeriodRepository

    @Before
    fun setUp() {
        repo = freshRepository()
    }

    @After
    fun restoreLocale() {
        AppLocale.wrap(context, "")
    }

    @Test
    fun descriptionIsSavedAndReloaded() {
        repo.toggleToday()
        repo.setNote(LocalDate.now(), "Mal di testa; flusso 3/5")
        PeriodRepository.resetForTests()
        assertEquals("Mal di testa; flusso 3/5", PeriodRepository.get(context).current.periods.single().note)
    }

    @Test
    fun forgottenPeriodEndsAfterTheSetLengthWhenAutoEndIsOn() {
        val start = LocalDate.now().minusDays(6)
        repo.update { it.copy(periods = listOf(Period(start))) }
        assertTrue(repo.current.periods.single().isOngoing)

        repo.update { it.copy(settings = it.settings.copy(periodLength = 4, autoEnd = true)) }
        assertEquals(start.plusDays(3), repo.current.periods.single().end)

        PeriodRepository.resetForTests()
        assertTrue(PeriodRepository.get(context).current.settings.autoEnd)
    }

    @Test
    fun chosenLanguageIsUsedEverywhere() {
        assertEquals("Inizio ciclo", AppLocale.wrap(context, "it").getString(R.string.action_start))
        assertEquals("Period started", AppLocale.wrap(context, "en").getString(R.string.action_start))

        val views = WidgetUpdater.buildViews(context, AppState(language = "it"), LocalDate.now())
        val root = views.apply(context, FrameLayout(context))
        assertEquals("Inizio ciclo", root.findViewById<TextView>(R.id.widget_button).text.toString())

        repo.update { it.copy(language = "it") }
        PeriodRepository.resetForTests()
        assertEquals("it", PeriodRepository.get(context).current.language)
    }
}
