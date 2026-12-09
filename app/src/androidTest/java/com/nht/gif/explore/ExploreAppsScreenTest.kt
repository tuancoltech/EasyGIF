package com.nht.gif.explore

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nht.gif.R
import com.nht.gif.ui.theme.EasyGifTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies on a device what [ExploreAppsScreen] renders for each [ExploreAppsUiState], that a tap on
 * a tile reports exactly one app, and the semantics TalkBack relies on.
 *
 * Every app here has no icon address, so nothing is loaded from the network.
 */
@RunWith(AndroidJUnit4::class)
class ExploreAppsScreenTest {

  @get:Rule
  val composeRule = createComposeRule()

  private val context = InstrumentationRegistry.getInstrumentation().targetContext
  private val one = PromotedApp("a.one", "One", "")
  private val two = PromotedApp("a.two", "Two", "")
  private val three = PromotedApp("a.three", "Three", "")

  /** Shows the screen for [state] in the app theme and passes every tapped app to [onAppClick]. */
  private fun show(state: ExploreAppsUiState, onAppClick: (PromotedApp) -> Unit = {}) {
    composeRule.setContent { EasyGifTheme { ExploreAppsScreen(state, onAppClick) } }
  }

  /** Matches a node that has the button role, which every tile has and nothing else here does. */
  private val isButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

  @Test
  fun loadingShowsTitleAndSpinner() {
    show(ExploreAppsUiState.Loading)

    composeRule.onNodeWithText(context.getString(R.string.explore_apps_sheet_title)).assertIsDisplayed()
    composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
      .assertCountEquals(1)
  }

  @Test
  fun emptyShowsMessageAndNoTiles() {
    show(ExploreAppsUiState.Empty)

    composeRule.onNodeWithText(context.getString(R.string.explore_apps_empty)).assertIsDisplayed()
    composeRule.onAllNodes(isButton).assertCountEquals(0)
  }

  @Test
  fun appsShowOneTilePerApp() {
    show(ExploreAppsUiState.Apps(listOf(one, two, three)))

    composeRule.onAllNodes(isButton).assertCountEquals(3)
    listOf(one, two, three).forEach { composeRule.onNodeWithText(it.title).assertIsDisplayed() }
  }

  @Test
  fun tapReportsOnlyTheTappedAppOnce() {
    val tapped = mutableListOf<PromotedApp>()
    show(ExploreAppsUiState.Apps(listOf(one, two, three)), onAppClick = { tapped += it })

    composeRule.onNodeWithText(two.title).performClick()

    assertEquals(listOf(two), tapped)
  }

  @Test
  fun tileIsOneButtonWithTheOpenInPlayLabelAndNoExtraDescription() {
    show(ExploreAppsUiState.Apps(listOf(one)))

    composeRule.onNodeWithText(one.title)
      .assert(isButton)
      .assert(
        SemanticsMatcher("click label is \"Open in Google Play\"") {
          it.config[SemanticsActions.OnClick].label == context.getString(R.string.explore_apps_open_in_play)
        },
      )
      .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
  }

  @Test
  fun titleIsAHeading() {
    show(ExploreAppsUiState.Empty)

    composeRule.onNodeWithText(context.getString(R.string.explore_apps_sheet_title))
      .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
  }
}
