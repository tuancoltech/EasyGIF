package com.nht.gif.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

/** Mirrors the key values from Theme.EasyGif in themes.xml. Only colors needed by migrated
 *  Compose screens are defined here; the full XML theme remains the source of truth for the rest. */
private val EasyGifColorScheme = darkColorScheme(
    primary = Color(0xFF40A367),
    onPrimary = Color(0xFFF0F1ED),
    surface = Color(0xFF191C19),
    onSurface = Color(0xFFF0F1ED),
    background = Color(0xFF191C19),
    onBackground = Color(0xFFF0F1ED),
    surfaceVariant = Color(0xFF757874),
    outline = Color(0xFFF0F1ED),
    /** Matches @color/divider — used for hairline dividers and decorative borders. */
    outlineVariant = Color(0x80757874),
    /** Matches @color/green_light — used for accent highlights (drag handles, link text, slider ticks). */
    tertiary = Color(0xFF8FF2AF),
)

/**
 * Applies Easy GIF's dark color scheme to [content] and makes `onSurface` its default content color.
 *
 * Without that default, a `Text` or `Icon` that has no color of its own and no `Surface` or `Card`
 * around it is drawn black, which is unreadable on the app's dark background. A `Surface`, `Card`
 * or button inside [content] still sets its own content color.
 */
@Composable
fun EasyGifTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = EasyGifColorScheme) {
        CompositionLocalProvider(
            LocalContentColor provides EasyGifColorScheme.onSurface,
            content = content,
        )
    }
}
