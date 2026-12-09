package com.nht.gif.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Holds the state of the "Explore more apps" screen.
 *
 * It loads the list once, when created, and keeps the result across configuration changes, so
 * rotating the device does not fetch again.
 *
 * @param repository where the list comes from.
 */
class ExploreAppsViewModel(
  private val repository: PromotedAppsRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow<ExploreAppsUiState>(ExploreAppsUiState.Loading)

  /** Starts as [ExploreAppsUiState.Loading] and ends as `Apps` or `Empty`; it never goes back. */
  val uiState: StateFlow<ExploreAppsUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      val apps = repository.getPromotedApps()
      _uiState.value = if (apps.isEmpty()) ExploreAppsUiState.Empty else ExploreAppsUiState.Apps(apps)
    }
  }

  companion object {
    /** Factory that builds an [ExploreAppsViewModel] over [repository]. */
    fun factory(repository: PromotedAppsRepository) = object : ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>): T = ExploreAppsViewModel(repository) as T
    }
  }
}
