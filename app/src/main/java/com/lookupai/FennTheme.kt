package com.lookupai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ------------------------------------------------------------
// FENN DESIGN SYSTEM
// One file holds the palette, the type scale, the spacing scale
// and the shape tokens. Screens read these tokens only.
// ------------------------------------------------------------

data class FennPalette(
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val surfaceElevated: Color,
    val border: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val accentAlt: Color,
    val onAccent: Color,
    val danger: Color,
    val isDark: Boolean
)

// Neutrals stay warm. Orange is the only accent colour in the brand.
val FennDarkPalette = FennPalette(
    background = Color(0xFF0B0A09),
    surface = Color(0xFF151311),
    surfaceHigh = Color(0xFF1E1A17),
    surfaceElevated = Color(0xFF181513),
    border = Color(0xFF2C2723),
    ink = Color(0xFFF6F1EA),
    muted = Color(0xFFA69C93),
    accent = Color(0xFFFF8A4C),
    accentAlt = Color(0xFFE2683A),
    onAccent = Color(0xFF1B0D04),
    danger = Color(0xFFF08A8A),
    isDark = true
)

val FennLightPalette = FennPalette(
    background = Color(0xFFFBF8F4),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFF4EFE9),
    surfaceElevated = Color(0xFFFFFFFF),
    border = Color(0xFFE8E1D8),
    ink = Color(0xFF1B1713),
    muted = Color(0xFF756D65),
    accent = Color(0xFFE4682A),
    accentAlt = Color(0xFFC24E1C),
    onAccent = Color(0xFFFFFFFF),
    danger = Color(0xFFB3403C),
    isDark = false
)

val LocalFennPalette = staticCompositionLocalOf { FennDarkPalette }

/** Brand colors. These names stay for older screens; they map to the dark palette. */
object FennColors {
    val Background = FennDarkPalette.background
    val Surface = FennDarkPalette.surface
    val SurfaceHigh = FennDarkPalette.surfaceHigh
    val SurfaceElevated = FennDarkPalette.surfaceElevated
    val Border = FennDarkPalette.border

    val Ink = FennDarkPalette.ink
    val Muted = FennDarkPalette.muted

    val Ember = FennDarkPalette.accent
    val Amber = FennDarkPalette.accentAlt
    val OnAccent = FennDarkPalette.onAccent

    val Danger = FennDarkPalette.danger

    val LightBackground = FennLightPalette.background
    val LightSurface = FennLightPalette.surface
    val LightSurfaceHigh = FennLightPalette.surfaceHigh
    val LightBorder = FennLightPalette.border
    val LightInk = FennLightPalette.ink
    val LightMuted = FennLightPalette.muted
}

/** Spacing scale: 4 / 8 / 12 / 16 / 24 / 32. */
object FennSpace {
    val Xs: Dp = 4.dp
    val Sm: Dp = 8.dp
    val Md: Dp = 12.dp
    val Lg: Dp = 16.dp
    val Xl: Dp = 24.dp
    val Xxl: Dp = 32.dp
}

/** Corner radii. */
object FennRadius {
    val Sm: Dp = 10.dp
    val Md: Dp = 14.dp
    val Lg: Dp = 18.dp
    val Xl: Dp = 24.dp
    val Xxl: Dp = 30.dp
    val Pill: Dp = 100.dp
}

object FennMotion {
    const val EnterMillis = 420
    const val QuickMillis = 180
}

/**
 * Type scale. UI text uses the platform sans. The display style uses the
 * platform serif for the greeting only. No font files are bundled.
 */
object FennType {
    private val Sans = FontFamily.SansSerif
    private val Serif = FontFamily.Serif

    val Display = TextStyle(
        fontFamily = Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 38.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.8).sp
    )

    val DisplaySmall = TextStyle(
        fontFamily = Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 30.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp
    )

    val TitleLarge = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    )

    val Title = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp
    )

    val Body = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp,
        letterSpacing = 0.sp
    )

    val BodyStrong = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 23.sp,
        letterSpacing = 0.sp
    )

    val Callout = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    )

    val Label = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    )

    val Caption = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp
    )

    val Eyebrow = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.3.sp
    )

    val Mono = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 19.sp
    )
}

@Composable
fun FennTheme(
    darkTheme: Boolean = true,
    accent: Color? = null,
    content: @Composable () -> Unit
) {
    val base = if (darkTheme) FennDarkPalette else FennLightPalette
    val palette = if (accent == null) {
        base
    } else {
        base.copy(accent = accent)
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.accentAlt,
            onSecondary = palette.onAccent,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceHigh,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            outlineVariant = palette.border,
            error = palette.danger
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.accentAlt,
            onSecondary = palette.onAccent,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceHigh,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            outlineVariant = palette.border,
            error = palette.danger
        )
    }

    val typography = Typography(
        displayMedium = FennType.Display,
        displaySmall = FennType.DisplaySmall,
        headlineSmall = FennType.TitleLarge,
        titleLarge = FennType.TitleLarge,
        titleMedium = FennType.Title,
        titleSmall = FennType.Label,
        bodyLarge = FennType.Body,
        bodyMedium = FennType.Callout,
        bodySmall = FennType.Caption,
        labelLarge = FennType.Label,
        labelMedium = FennType.Label,
        labelSmall = FennType.Caption
    )

    val shapes = Shapes(
        extraSmall = RoundedCornerShape(FennRadius.Sm),
        small = RoundedCornerShape(FennRadius.Md),
        medium = RoundedCornerShape(FennRadius.Lg),
        large = RoundedCornerShape(FennRadius.Xl),
        extraLarge = RoundedCornerShape(FennRadius.Xxl)
    )

    CompositionLocalProvider(LocalFennPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}

/** Fixed brand colors, so the mark looks the same in the dark and the light theme. */
val FennBrandCream = Color(0xFFF6F1EA)
val FennBrandInk = Color(0xFF14100D)
val FennBrandOrange = Color(0xFFFF8A4C)

/**
 * The Fenn logo mark: a cream rounded square with a bold "f" and an orange dot.
 * The shape is drawn in code, so it is the same on every phone and does not
 * depend on the font of the device.
 */
@Composable
fun FennLogo(
    logoSize: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(logoSize)) {
        val s = size.width
        val stroke = s * 0.150f

        drawRoundRect(
            color = FennBrandCream,
            cornerRadius = CornerRadius(s * 0.255f, s * 0.255f)
        )

        val stem = Path().apply {
            moveTo(s * 0.400f, s * 0.720f)
            lineTo(s * 0.400f, s * 0.350f)
            cubicTo(s * 0.400f, s * 0.250f, s * 0.445f, s * 0.228f, s * 0.520f, s * 0.228f)
        }
        drawPath(
            path = stem,
            color = FennBrandInk,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        drawLine(
            color = FennBrandInk,
            start = Offset(s * 0.195f, s * 0.470f),
            end = Offset(s * 0.545f, s * 0.470f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        drawCircle(
            color = FennBrandOrange,
            radius = s * 0.058f,
            center = Offset(s * 0.618f, s * 0.705f)
        )
    }
}

/**
 * A microphone icon drawn in code. No image asset is needed.
 */
@Composable
fun MicIcon(
    color: Color,
    iconSize: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.085f

        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.36f, h * 0.08f),
            size = Size(w * 0.28f, h * 0.50f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )

        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.22f, h * 0.30f),
            size = Size(w * 0.56f, h * 0.46f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        drawLine(
            color = color,
            start = Offset(w * 0.50f, h * 0.76f),
            end = Offset(w * 0.50f, h * 0.92f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        drawLine(
            color = color,
            start = Offset(w * 0.36f, h * 0.92f),
            end = Offset(w * 0.64f, h * 0.92f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

private fun fennVector(name: String, pathData: String): ImageVector {
    val nodes = PathParser().parsePathString(pathData).toNodes()
    return ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = nodes,
        fill = SolidColor(Color.Black)
    ).build()
}

/** Small set of line icons, drawn as vectors so no icon package is added. */
object FennIcons {
    val Chat: ImageVector = fennVector(
        "Chat",
        "M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2z" +
            "m0 14H6l-2 2V4h16v12z"
    )

    val ChatFilled: ImageVector = fennVector(
        "ChatFilled",
        "M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2z"
    )

    val Folder: ImageVector = fennVector(
        "Folder",
        "M20 6h-8l-2-2H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8" +
            "c0-1.1-.9-2-2-2zm0 12H4V8h16v10z"
    )

    val FolderFilled: ImageVector = fennVector(
        "FolderFilled",
        "M20 6h-8l-2-2H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8" +
            "c0-1.1-.9-2-2-2z"
    )

    val Bookmark: ImageVector = fennVector(
        "Bookmark",
        "M17 3H7c-1.1 0-2 .9-2 2v16l7-3 7 3V5c0-1.1-.9-2-2-2zm0 15l-5-2.18L7 18" +
            "V5h10v13z"
    )

    val BookmarkFilled: ImageVector = fennVector(
        "BookmarkFilled",
        "M17 3H7c-1.1 0-2 .9-2 2v16l7-3 7 3V5c0-1.1-.9-2-2-2z"
    )

    val Sparkle: ImageVector = fennVector(
        "Sparkle",
        "M12 2l2.4 6.6L21 11l-6.6 2.4L12 20l-2.4-6.6L3 11l6.6-2.4z"
    )

    val Pen: ImageVector = fennVector(
        "Pen",
        "M3 17.25V21h3.75L17.8 9.94l-3.75-3.75L3 17.25zM20.7 7.04c.39-.39.39-1.02" +
            " 0-1.41l-2.34-2.34c-.39-.39-1.02-.39-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z"
    )

    val Bulb: ImageVector = fennVector(
        "Bulb",
        "M9 21h6v-2H9v2zm3-19c-3.86 0-7 3.14-7 7 0 2.38 1.19 4.47 3 5.74V17h8" +
            "v-2.26c1.81-1.27 3-3.36 3-5.74 0-3.86-3.14-7-7-7z"
    )

    val Calendar: ImageVector = fennVector(
        "Calendar",
        "M19 3h-1V1h-2v2H8V1H6v2H5c-1.11 0-2 .9-2 2v14c0 1.1.89 2 2 2h14" +
            "c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm0 16H5V8h14v11z"
    )
}
