package ac.mdiq.podcini.ui.compose

import ac.mdiq.podcini.ui.sk.SkWhite
import ac.mdiq.podcini.ui.sk.SkBlack
import ac.mdiq.podcini.PodciniApp.Companion.appIOScope
import ac.mdiq.podcini.PodciniApp.Companion.getAppContext
import ac.mdiq.podcini.storage.database.appPrefsFlow
import ac.mdiq.podcini.storage.database.upsert
import ac.mdiq.podcini.ui.sk.SkFont
import ac.mdiq.podcini.ui.sk.SkFonts
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.SkSize
import ac.mdiq.podcini.ui.sk.SkTheme
import ac.mdiq.podcini.ui.sk.SkShareHost
import ac.mdiq.podcini.ui.sk.SkToastHost
import ac.mdiq.podcini.ui.sk.SkUi
import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
//import androidx.compose.ui.tooling.preview.Preview
//import androidx.compose.ui.tooling.preview.Wallpapers
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch

val CustomTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 30.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 16.sp),
    // Add other text styles as needed
)

object CustomTextStyles {
    // Reads the roles, so that every call site follows the UI page at once.
    val titleCustom: TextStyle
        get() = TextStyle(
            color = SkUi.color(SkRole.TEXT_HEADING),
            fontSize = 18.sp * (SkUi.size(SkSize.TEXT_SCALE) / 100f),
            fontWeight = FontWeight(SkUi.size(SkSize.HEADING_WEIGHT)),
            fontFamily = SkUi.fontRevision.let { SkFonts.family(getAppContext(), SkUi.font(SkFont.HEADING)) })
}

/** The frame of a pill, a field or a card upstream draws itself. */
val borderColor: Color
    get() = SkUi.color(SkRole.PILL_FRAME)

val borderWidthDp: Dp
    get() = SkUi.dp(SkSize.CARD_FRAME)

val textColor: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSurface

val buttonColor: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.tertiary

val Shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

enum class AppTheme {
    LIGHT, DARK, BLACK, SYSTEM
}

var appTheme: AppTheme
    get() = when (appPrefsFlow?.value?.theme) {
        "0" -> AppTheme.LIGHT
        "1" -> AppTheme.DARK
        "2" -> AppTheme.BLACK
        else -> AppTheme.SYSTEM
    }
    set(theme) {
        val t = when (theme) {
            AppTheme.LIGHT -> "0"
            AppTheme.DARK -> "1"
            AppTheme.BLACK -> "2"
            else -> "system"
        }
        if (appPrefsFlow != null) appIOScope.launch { upsert(appPrefsFlow!!.value) { it.theme = t } }
    }

class FieldBoundsTracker {
    val bounds = mutableMapOf<Any, Rect>()
    fun contains(p: Offset) = bounds.values.any { it.contains(p) }
}

val LocalFieldTracker = staticCompositionLocalOf { FieldBoundsTracker() }

fun Modifier.trackAsTextField(): Modifier = composed {
    val tracker = LocalFieldTracker.current
    val key = remember { Any() }
    DisposableEffect(key) { onDispose { tracker.bounds.remove(key) } }
    onGloballyPositioned { tracker.bounds[key] = it.boundsInRoot() }
}

@Composable
fun FocusClearingLayout(content: @Composable () -> Unit) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val tracker = remember { FieldBoundsTracker() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    CompositionLocalProvider(LocalFieldTracker provides tracker) {
        Box(Modifier.fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot() }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val down = event.changes.firstOrNull { it.changedToDown() }
                        if (down != null && !tracker.contains(down.position + origin)) {
                            focusManager.clearFocus()
                            keyboard?.hide()
                        }
                    }
                }
            }
        ) { content() }
    }
}

/**
 * The theme of every screen: black and yellow from the roles of the 白い熊 空中線 UI page
 * ([SkTheme]). Upstream's light, dark and dynamic themes are not offered in this fork, so
 * [forceTheme] and [useDynamic] change nothing; they stay for upstream's callers.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun PodciniTheme(forceTheme: AppTheme? = null, useDynamic: Boolean = false, content: @Composable () -> Unit) {
    val view = LocalView.current
    SkTheme {
        if (!view.isInEditMode) {
            val status = SkUi.color(SkRole.BAR_STATUS)
            val navigation = SkUi.color(SkRole.BAR_NAVIGATION)
            SideEffect {
                val window = (view.context as Activity).window
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = status.luminance() > 0.5f
                insetsController.isAppearanceLightNavigationBars = navigation.luminance() > 0.5f
            }
        }
        FocusClearingLayout { content() }
        SkToastHost()
        SkShareHost()
    }
}

/** The fork is dark by its roles; a light ground set on the UI page makes it a light one. */
fun isLightTheme(): Boolean = SkUi.color(SkRole.GROUND).luminance() > 0.5f

fun distinctColorOf(colorA: Color, colorB: Color): Color {
    val hslA = FloatArray(3)
    val hslB = FloatArray(3)
    val argbA = colorA.toArgb()
    val argbB = colorB.toArgb()

    ColorUtils.colorToHSL(argbA, hslA)
    ColorUtils.colorToHSL(argbB, hslB)

    val avgHue = (hslA[0] + hslB[0]) / 2f
    val avgSaturation = (hslA[1] + hslB[1]) / 2f
//    val avgLightness = (hslA[2] + hslB[2]) / 2f

    val targetHue = (avgHue + 180f) % 360f
    val targetSaturation = (1.0f - avgSaturation).coerceIn(0.3f, 0.9f)

    val lumA = ColorUtils.calculateLuminance(argbA)
    val lumB = ColorUtils.calculateLuminance(argbB)
    val avgLuminance = (lumA + lumB) / 2.0

    var currentLightness = if (avgLuminance < 0.5) 0.9f else 0.1f

    val targetColorHSL = floatArrayOf(targetHue, targetSaturation, currentLightness)
    var resultColor = ColorUtils.HSLToColor(targetColorHSL)

    val minContrast = 4.5f
    var attempts = 0

    while (attempts < 10) {
        val contrastA = ColorUtils.calculateContrast(resultColor, argbA)
        val contrastB = ColorUtils.calculateContrast(resultColor, argbB)
        if (contrastA >= minContrast && contrastB >= minContrast) break

        currentLightness = if (avgLuminance < 0.5) (currentLightness + 0.05f).coerceAtMost(1.0f) else (currentLightness - 0.05f).coerceAtLeast(0.0f)

        targetColorHSL[2] = currentLightness
        resultColor = ColorUtils.HSLToColor(targetColorHSL)
        attempts++
    }
    return Color(resultColor)
}

fun complementaryColorOf(color: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    hsv[0] = (hsv[0] + 180f) % 360f
    hsv[1] = if (hsv[1] < 0.5f) 0.7f else hsv[1]
    hsv[2] = if (hsv[2] > 0.5f) 0.2f else 0.9f
    return Color(android.graphics.Color.HSVToColor(hsv))
}

fun contrastColorOf(color: Color): Color {
    val luminance = (0.299 * color.red + 0.587 * color.green + 0.114 * color.blue)
    return if (luminance > 0.5) SkBlack else SkWhite
}

@Composable
fun ColorSchemePreview(scheme: ColorScheme = MaterialTheme.colorScheme) {
    val swatches = listOf(
        "primary" to scheme.primary,
        "onPrimary" to scheme.onPrimary,
        "primaryContainer" to scheme.primaryContainer,
        "onPrimaryContainer" to scheme.onPrimaryContainer,
        "secondary" to scheme.secondary,
        "onSecondary" to scheme.onSecondary,
        "secondaryContainer" to scheme.secondaryContainer,
        "onSecondaryContainer" to scheme.onSecondaryContainer,
        "tertiary" to scheme.tertiary,
        "onTertiary" to scheme.onTertiary,
        "tertiaryContainer" to scheme.tertiaryContainer,
        "onTertiaryContainer" to scheme.onTertiaryContainer,
        "surface" to scheme.surface,
        "surfaceContainerLow" to scheme.surfaceContainerLow,
        "surfaceContainer" to scheme.surfaceContainer,
        "surfaceContainerHigh" to scheme.surfaceContainerHigh,
        "surfaceContainerHighest" to scheme.surfaceContainerHighest,
        "onSurface" to scheme.onSurface,
        "onSurfaceVariant" to scheme.onSurfaceVariant,
        "outline" to scheme.outline,
        "outlineVariant" to scheme.outlineVariant,
        "inverseSurface" to scheme.inverseSurface,
        "inverseOnSurface" to scheme.inverseOnSurface,
        "inversePrimary" to scheme.inversePrimary,
    )
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(swatches) { [name, color] ->
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().background(color, RoundedCornerShape(8.dp)).border(1.dp, scheme.outlineVariant, RoundedCornerShape(8.dp)).padding(12.dp)) {
                val textColor = if (color.luminance() > 0.5f) SkBlack else SkWhite
                Text(name, color = textColor)
                Text("#${color.toArgb().toUInt().toString(16).uppercase().padStart(8, '0')}", color = textColor)
            }
        }
    }
}

//@Preview(name = "Red Dominated", wallpaper = Wallpapers.RED_DOMINATED_EXAMPLE, showBackground = true)
//@Preview(name = "Blue Dominated", wallpaper = Wallpapers.BLUE_DOMINATED_EXAMPLE, showBackground = true)
//@Preview(name = "Green Dominated", wallpaper = Wallpapers.GREEN_DOMINATED_EXAMPLE, showBackground = true)
//@Preview(name = "Yellow Dominated", wallpaper = Wallpapers.YELLOW_DOMINATED_EXAMPLE, showBackground = true)
//@Composable
//fun ThemePalettePreview() {
//    PodciniTheme(forceTheme = AppTheme.DARK, useDynamic = true) { ColorSchemePreview() }
//}