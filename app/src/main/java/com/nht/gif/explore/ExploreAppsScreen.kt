package com.nht.gif.explore

import android.content.Context
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.bumptech.glide.Glide
import com.nht.gif.R
import com.nht.gif.ui.theme.EasyGifTheme

/** Edge of a tile's icon. */
private val IconSize = 56.dp

/** Rounded corners shared by a tile's icon and its pressed highlight. */
private val TileShape = RoundedCornerShape(12.dp)

/**
 * Content of the "Explore more apps" sheet: a title and, below it, a spinner, a message or a grid of
 * apps, depending on [state].
 *
 * Stateless, so the host decides where [state] comes from. It must be shown inside
 * [EasyGifTheme]. The grid scrolls when the apps need more height than the host allows.
 *
 * @param state what to show.
 * @param onAppClick called once for each tap on an app's tile, with that app.
 */
@Composable
fun ExploreAppsScreen(
  state: ExploreAppsUiState,
  onAppClick: (PromotedApp) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Box(
      contentAlignment = Alignment.CenterStart,
      modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 24.dp),
    ) {
      Text(
        text = stringResource(R.string.explore_apps_sheet_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { heading() },
      )
    }
    when (state) {
      ExploreAppsUiState.Loading -> Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().padding(24.dp),
      ) {
        CircularProgressIndicator(modifier = Modifier.size(48.dp))
      }

      ExploreAppsUiState.Empty -> Text(
        text = stringResource(R.string.explore_apps_empty),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(24.dp),
      )

      is ExploreAppsUiState.Apps -> LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        items(state.apps, key = { it.packageId }) { app -> AppTile(app, onAppClick) }
      }
    }
  }
}

/**
 * One app: its icon above its name. The whole tile is a single button for TalkBack, which reads the
 * name once and offers "Open in Google Play" as the click action.
 */
@Composable
private fun AppTile(app: PromotedApp, onAppClick: (PromotedApp) -> Unit) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier
      .fillMaxWidth()
      .clip(TileShape)
      .clickable(
        onClickLabel = stringResource(R.string.explore_apps_open_in_play),
        role = Role.Button,
        onClick = { onAppClick(app) },
      )
      .padding(vertical = 12.dp),
  ) {
    AppIcon(app.iconUrl, Modifier.size(IconSize).clip(TileShape))
    Spacer(Modifier.height(8.dp))
    Text(
      text = app.title,
      style = MaterialTheme.typography.labelMedium,
      textAlign = TextAlign.Center,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * Shows the icon at [iconUrl], or the generic apps icon while it loads, when it fails to load and
 * when [iconUrl] is blank.
 *
 * Glide loads the image into a plain `ImageView`. Studio previews cannot load anything, so they
 * show the generic icon.
 */
@Composable
private fun AppIcon(iconUrl: String, modifier: Modifier = Modifier) {
  val fallbackColor = MaterialTheme.colorScheme.surfaceVariant
  if (LocalInspectionMode.current) {
    Image(
      painter = painterResource(R.drawable.ic_apps_24),
      contentDescription = null,
      colorFilter = ColorFilter.tint(fallbackColor),
      modifier = modifier,
    )
    return
  }
  val context = LocalContext.current
  val fallback = remember(fallbackColor) { fallbackIcon(context, fallbackColor) }
  AndroidView(
    factory = { viewContext ->
      ImageView(viewContext).apply {
        scaleType = ImageView.ScaleType.FIT_CENTER
        importantForAccessibility = ImageView.IMPORTANT_FOR_ACCESSIBILITY_NO
      }
    },
    update = { view ->
      Glide.with(view)
        .load(iconUrl.ifBlank { null })
        .placeholder(fallback)
        .error(fallback)
        .fallback(fallback)
        .into(view)
    },
    modifier = modifier,
  )
}

/** The generic apps icon in [color], as a drawable of its own that can be tinted without side effects. */
private fun fallbackIcon(context: Context, color: Color): Drawable? =
  ContextCompat.getDrawable(context, R.drawable.ic_apps_24)?.mutate()?.also {
    DrawableCompat.setTint(it, color.toArgb())
  }

/** Seven apps without icons, enough to fill three rows. */
private val PreviewApps = listOf(
  "StandBy: Clock & Screen Saver", "TrackPix: Running Photo Editor", "Ru — Voice Book",
  "Lunar Almanac: Lịch Vạn Niên", "Sudoku: Brain Training Puzzle", "Gõ Mõ Tụng Kinh",
  "Tinh: Meditation & Mindfulness",
).mapIndexed { index, title -> PromotedApp("app.$index", title, "") }

@Preview(showBackground = true, backgroundColor = 0xFF191C19)
@Composable
private fun ExploreAppsScreenLoadingPreview() {
  EasyGifTheme { ExploreAppsScreen(ExploreAppsUiState.Loading, onAppClick = {}) }
}

@Preview(showBackground = true, backgroundColor = 0xFF191C19)
@Composable
private fun ExploreAppsScreenEmptyPreview() {
  EasyGifTheme { ExploreAppsScreen(ExploreAppsUiState.Empty, onAppClick = {}) }
}

@Preview(showBackground = true, backgroundColor = 0xFF191C19)
@Composable
private fun ExploreAppsScreenAppsPreview() {
  EasyGifTheme { ExploreAppsScreen(ExploreAppsUiState.Apps(PreviewApps), onAppClick = {}) }
}
