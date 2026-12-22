package io.github.lucasbeluccibellini.nexora.launcher

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class LauncherFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun text(id: Int) = rule.activity.getString(id)

    private fun openDrawerWith(query: String) {
        rule.onNodeWithText(text(R.string.all_apps)).performClick()
        rule.onNode(hasSetTextAction()).performTextInput(query)
    }

    @Test
    fun buscaSemResultadoAvisa() {
        openDrawerWith("zzzzzz")
        rule.waitUntilAtLeastOneExists(hasText(text(R.string.no_results)), TIMEOUT)
    }

    @Test
    fun fixarUmAppMostraNaTelaInicial() {
        val settings = rule.activity.packageManager
            .getApplicationLabel(rule.activity.packageManager.getApplicationInfo("com.android.settings", 0))
            .toString()
        val tile = hasText(settings) and !hasSetTextAction()

        openDrawerWith(settings)
        rule.waitUntilAtLeastOneExists(tile, TIMEOUT)
        rule.onNode(tile).performTouchInput { longClick() }
        rule.onNodeWithText(text(R.string.pin)).performClick()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

        rule.onNodeWithText(text(R.string.all_apps)).assertExists()
        rule.waitUntilAtLeastOneExists(tile, TIMEOUT)
    }

    private companion object {
        const val TIMEOUT = 20_000L
    }
}
