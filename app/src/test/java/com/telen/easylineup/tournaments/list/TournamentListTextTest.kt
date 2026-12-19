/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.tournaments.list

import android.app.Application
import android.view.ContextThemeWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import com.telen.easylineup.R
import com.telen.easylineup.compose.DugoutTheme
import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.Tournament
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** No text of the tournaments screen may break in the middle of a word, however small its room. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class TournamentListTextTest(screen: String, fontScale: Float) {
    init {
        RuntimeEnvironment.setQualifiers("fr-$screen")
        RuntimeEnvironment.setFontScale(fontScale)
    }

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun noWordIsCutInTwo() {
        composeTestRule.setContent {
            val themed = ContextThemeWrapper(LocalContext.current, R.style.AppTheme)
            CompositionLocalProvider(LocalContext provides themed) {
                DugoutTheme { Tournaments() }
            }
        }

        val layouts = composeTestRule
            .onAllNodes(SemanticsMatcher("has a text layout") { node ->
                SemanticsActions.GetTextLayoutResult in node.config
            }, useUnmergedTree = true)
            .fetchSemanticsNodes()
            .flatMap { node ->
                mutableListOf<TextLayoutResult>().also { results ->
                    node.config.getOrNull(SemanticsActions.GetTextLayoutResult)
                        ?.action?.invoke(results)
                }
            }

        assertTrue(layouts.any { it.layoutInput.text.text == "Test Tournament" })
        assertEquals(emptyList<String>(), layouts.flatMap { it.cutWords() })
    }

    /** The words a line ends in the middle of, as "Tourna|ment". */
    private fun TextLayoutResult.cutWords(): List<String> {
        val text = layoutInput.text.text
        return (0 until lineCount - 1)
            .map { getLineEnd(it) }
            .filter { end -> text[end - 1].isLetter() && text[end].isLetter() }
            .map { end -> text.substring(0, end) + "|" + text.substring(end) }
    }

    @Composable
    private fun Tournaments() {
        TournamentListScreen(
            state = TournamentListState(
                teamName = "Test Team",
                strategies = persistentMapOf(
                    PresetStrategies.CLASSIC.id to PresetStrategies.CLASSIC
                ),
                items = persistentListOf(
                    TournamentItem(
                        tournament = Tournament(
                            id = 1L,
                            name = "Test Tournament",
                            createdAt = 1L,
                            startTime = 1L,
                            endTime = 1L
                        ),
                        lineups = persistentListOf(
                            Lineup(
                                id = 1L,
                                name = "Test Lineup",
                                eventTimeInMillis = 1L,
                                strategyId = PresetStrategies.CLASSIC.id
                            )
                        )
                    )
                ),
                mapsByTournamentId = persistentMapOf(),
                searchQuery = ""
            ),
            onBackClick = {},
            onSearchQueryChanged = {},
            onCreateLineupClick = {},
            onLineupClick = {},
            onEditLineupClick = {},
            onStatsClick = {},
            onDeleteClick = {},
            onMapClick = {}
        )
    }

    companion object {
        /** A 640x360 dp phone in landscape leaves the screen 540 dp beside the navigation rail. */
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}, font x{1}")
        fun parameters(): List<Array<Any>> =
            listOf("w360dp-h640dp-port-xhdpi", "w540dp-h360dp-land-xhdpi").flatMap { screen ->
                listOf(1f, 1.3f).map { arrayOf(screen, it) }
            }
    }
}
