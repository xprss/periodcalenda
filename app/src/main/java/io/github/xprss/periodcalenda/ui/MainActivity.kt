package io.github.xprss.periodcalenda.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.xprss.periodcalenda.data.PeriodRepository
import io.github.xprss.periodcalenda.ui.theme.CicloTheme
import java.time.LocalDate

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase, PeriodRepository.get(newBase).current.language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val repo = PeriodRepository.get(this)
        setContent {
            CicloTheme {
                CicloApp(repo)
            }
        }
    }
}

private enum class Screen { HOME, SETTINGS }

@Composable
fun CicloApp(repo: PeriodRepository) {
    val state by repo.state.collectAsStateWithLifecycle()
    var today by remember { mutableStateOf(LocalDate.now()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        today = LocalDate.now()
        repo.refresh()
    }
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    when (screen) {
        Screen.HOME -> HomeScreen(
            state = state,
            today = today,
            repo = repo,
            onOpenSettings = { screen = Screen.SETTINGS },
        )

        Screen.SETTINGS -> {
            BackHandler { screen = Screen.HOME }
            SettingsScreen(state = state, repo = repo, onBack = { screen = Screen.HOME })
        }
    }
}
