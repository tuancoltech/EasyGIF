package com.nht.gif.explore

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.nht.gif.BuildConfig
import com.nht.gif.R
import com.nht.gif.ui.theme.EasyGifTheme

/**
 * Bottom sheet that lists the developer's other apps.
 *
 * Opens fully expanded. Tapping an app closes the sheet and opens that app's Google Play listing.
 * It builds its own data source, so any activity can show it with
 * `ExploreAppsSheet().show(supportFragmentManager, ExploreAppsSheet.TAG)`.
 */
class ExploreAppsSheet : BottomSheetDialogFragment() {

  private val viewModel by lazy {
    val repository = RemoteConfigPromotedAppsRepository(
      gateway = FirebaseRemoteConfigGateway(requireContext()),
      hostPackageId = BuildConfig.APPLICATION_ID,
    )
    ViewModelProvider(this, ExploreAppsViewModel.factory(repository))[ExploreAppsViewModel::class.java]
  }

  override fun getTheme() = R.style.ThemeOverlay_EasyGif_BottomSheetDialog

  override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
    (dialog as BottomSheetDialog).behavior.apply {
      state = BottomSheetBehavior.STATE_EXPANDED
      skipCollapsed = true
    }
    return ComposeView(requireContext()).apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
      setContent {
        EasyGifTheme {
          val state by viewModel.uiState.collectAsStateWithLifecycle()
          Column(modifier = Modifier.fillMaxWidth()) {
            DragHandle()
            ExploreAppsScreen(state = state, onAppClick = ::openListing)
          }
        }
      }
    }
  }

  /** Closes the sheet first, then opens the listing from the activity, which outlives the sheet. */
  private fun openListing(app: PromotedApp) {
    val activity = requireActivity()
    dismiss()
    activity.openPlayStoreListing(app.packageId)
  }

  companion object {
    /** Fragment tag to pass to `show`. */
    const val TAG = "ExploreAppsSheet"
  }
}

/** The bar at the top of the sheet that hints it can be dragged, tinted like the app's other sheets. */
@Composable
private fun DragHandle() {
  Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
    Box(
      modifier = Modifier
        .padding(vertical = 12.dp)
        .size(width = 32.dp, height = 4.dp)
        .clip(RoundedCornerShape(50))
        .background(MaterialTheme.colorScheme.tertiary),
    )
  }
}
