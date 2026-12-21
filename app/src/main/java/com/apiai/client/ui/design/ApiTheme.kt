package com.apiai.client.ui.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.apiai.client.data.repository.Appearance
import kotlinx.coroutines.flow.StateFlow

internal val ExpandedWidth = 760.dp
internal val SideWidth = 280.dp
internal val ReadingWidth = 800.dp
internal val PageSpace = 20.dp
internal val TouchTarget = 48.dp
internal val PanelShape = RoundedCornerShape(16.dp)
internal val DialogShape = RoundedCornerShape(24.dp)
internal val ComposerShape = RoundedCornerShape(24.dp)

internal object Motion {
    const val Route = 220
    const val Message = 140
    const val List = 160
    const val Theme = 180
    const val ScrollFade = 180
}

private val light = lightColorScheme(
    primary = Color(0xFF365E9D), onPrimary = Color.White,
    primaryContainer = Color(0xFFE0ECFF), onPrimaryContainer = Color(0xFF18212D),
    background = Color(0xFFF7F8FA), onBackground = Color(0xFF18212D),
    surface = Color.White, onSurface = Color(0xFF18212D),
    surfaceVariant = Color(0xFFEDF1F6), onSurfaceVariant = Color(0xFF586476),
    outline = Color(0xFF788499), outlineVariant = Color(0xFFE4E7EC),
)

private val dark = darkColorScheme(
    primary = Color(0xFFA9CBFF), onPrimary = Color(0xFF142B48),
    primaryContainer = Color(0xFF263B59), onPrimaryContainer = Color(0xFFE8EDF5),
    background = Color(0xFF101318), onBackground = Color(0xFFE8EDF5),
    surface = Color(0xFF191E26), onSurface = Color(0xFFE8EDF5),
    surfaceVariant = Color(0xFF222A36), onSurfaceVariant = Color(0xFFA6AFBF),
    outline = Color(0xFF8491A5), outlineVariant = Color(0xFF303846),
)

@Composable
internal fun ApiTheme(preference: StateFlow<Appearance>, content: @Composable () -> Unit) {
    val appearance by preference.collectAsStateWithLifecycle()
    val isDark = when (appearance) {
        Appearance.SYSTEM -> isSystemInDarkTheme()
        Appearance.LIGHT -> false
        Appearance.DARK -> true
    }
    val target = if (isDark) dark else light
    // Compose animation primitives honor the platform animator duration scale.
    val background by animateColorAsState(target.background, tween(Motion.Theme), label = "background")
    val surface by animateColorAsState(target.surface, tween(Motion.Theme), label = "surface")
    MaterialTheme(
        colorScheme = target.copy(background = background, surface = surface),
        shapes = Shapes(medium = PanelShape, large = PanelShape, extraLarge = DialogShape),
        content = content,
    )
}
