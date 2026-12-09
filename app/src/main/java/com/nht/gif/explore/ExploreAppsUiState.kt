package com.nht.gif.explore

/** What the "Explore more apps" screen shows. */
sealed interface ExploreAppsUiState {

  /** The list is still being resolved. */
  data object Loading : ExploreAppsUiState

  /** Loading finished and there is nothing to show. */
  data object Empty : ExploreAppsUiState

  /** Loading finished with at least one app to show. */
  data class Apps(val apps: List<PromotedApp>) : ExploreAppsUiState
}
