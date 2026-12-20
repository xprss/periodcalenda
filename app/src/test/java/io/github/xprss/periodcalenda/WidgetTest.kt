package io.github.xprss.periodcalenda

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.xprss.periodcalenda.core.Period
import io.github.xprss.periodcalenda.data.AppState
import io.github.xprss.periodcalenda.data.PeriodRepository
import io.github.xprss.periodcalenda.receiver.ActionReceiver
import io.github.xprss.periodcalenda.widget.PeriodWidgetProvider
import io.github.xprss.periodcalenda.widget.WidgetUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class WidgetTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var repo: PeriodRepository

    @Before
    fun setUp() {
        repo = freshRepository()
    }

    private fun tapWidgetButton() {
        ActionReceiver().onReceive(
            context,
            Intent(context, ActionReceiver::class.java).setAction(ActionReceiver.ACTION_TOGGLE),
        )
    }

    @Test
    fun widgetButtonStartsAndEndsThePeriod() {
        tapWidgetButton()
        assertTrue(repo.current.periods.single().isOngoing)

        tapWidgetButton()
        assertEquals(LocalDate.now(), repo.current.periods.single().end)
    }

    @Test
    fun widgetShowsStatusAndButton() {
        val today = LocalDate.now()
        val views = WidgetUpdater.buildViews(context, AppState(periods = listOf(Period(today.minusDays(2)))), today)
        val root = views.apply(context, FrameLayout(context))
        assertEquals(
            context.getString(R.string.status_in_period_title, 3),
            root.findViewById<TextView>(R.id.widget_status).text.toString(),
        )
        assertEquals(
            context.getString(R.string.action_end),
            root.findViewById<TextView>(R.id.widget_button).text.toString(),
        )
    }

    @Test
    fun installedWidgetFollowsTheData() {
        val widgets = shadowOf(AppWidgetManager.getInstance(context))
        val id = widgets.createWidget(PeriodWidgetProvider::class.java, R.layout.widget_period)
        fun button() = widgets.getViewFor(id).findViewById<TextView>(R.id.widget_button).text.toString()

        assertEquals(context.getString(R.string.action_start), button())
        repo.toggleToday()
        assertEquals(context.getString(R.string.action_end), button())
    }
}
