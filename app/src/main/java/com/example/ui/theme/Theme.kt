package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.TabId
import com.example.model.ThemeMode

@Immutable
data class ZenColors(
    val isDark: Boolean,
    val canvas: Color,
    val card: Color,
    val cardSolid: Color,
    val dockGlass: Color,
    val sheetSurface: Color,
    val cardRimLight: Color,
    val cardRimDark: Color,
    val cardShadow: Color,
    val subtle: Color,
    val surfaceSoft: Color,
    val inkPrimary: Color,
    val inkMuted: Color,
    val border: Color,
    val pillActiveBg: Color,
    val pillActiveText: Color,
    val accentWork: Color,
    val accentPrivate: Color,
    val accentSelfCare: Color,
    val accentFitness: Color,
    val accentWater: Color,
    val accentFinance: Color,
    val dangerSoft: Color,
    val workSoft: Color,
    val pastelSage: Color,
    val pastelPeach: Color,
    val pastelLavender: Color,
    val pastelSky: Color,
    val pastelAmber: Color,
    val stoneInactiveFill: Color,
    val stoneInactiveStroke: Color
)

@Immutable
data class ModuleMoodPalette(
    val blob1: Color,
    val blob2: Color,
    val blob3: Color,
    val accent: Color,
    val softAccent: Color
)

val LightZenColors = ZenColors(
    isDark = false,
    canvas = Color(0xFFF6F4F9),
    card = Color(0xD6FFFFFF),
    cardSolid = Color(0xFFFFFFFF),
    dockGlass = Color(0xEBFFFFFF),
    sheetSurface = Color(0xF7FAF8FD),
    cardRimLight = Color(0xF2FFFFFF),
    cardRimDark = Color(0x183A334A),
    cardShadow = Color(0x1E6C6182),
    subtle = Color(0xFFECE8F2),
    surfaceSoft = Color(0xB8F3EFF8),
    inkPrimary = Color(0xFF1F1D26),
    inkMuted = Color(0xFF726D7E),
    border = Color(0x1A3A334A),
    pillActiveBg = Color(0xFF23202C),
    pillActiveText = Color(0xFFFFFFFF),
    accentWork = Color(0xFF4F8E6E),
    accentPrivate = Color(0xFFDB7C6B),
    accentSelfCare = Color(0xFF8C7AC9),
    accentFitness = Color(0xFFD69445),
    accentWater = Color(0xFF5695BC),
    accentFinance = Color(0xFF4F8D81),
    dangerSoft = Color(0xFFFDECE9),
    workSoft = Color(0xFFE7F5EE),
    pastelSage = Color(0xFFDDF2E7),
    pastelPeach = Color(0xFFFDE6DF),
    pastelLavender = Color(0xFFEBE4FA),
    pastelSky = Color(0xFFDEF0FA),
    pastelAmber = Color(0xFFFCF0DB),
    stoneInactiveFill = Color(0xFFEAE6F0),
    stoneInactiveStroke = Color(0xFFDAD4E3)
)

val DarkZenColors = ZenColors(
    isDark = true,
    canvas = Color(0xFF121118),
    card = Color(0xC9211F2B),
    cardSolid = Color(0xFF242230),
    dockGlass = Color(0xE0242130),
    sheetSurface = Color(0xF51C1A25),
    cardRimLight = Color(0x2BFFFFFF),
    cardRimDark = Color(0x0EFFFFFF),
    cardShadow = Color(0x4D04030A),
    subtle = Color(0xFF2D2A3A),
    surfaceSoft = Color(0xB8292636),
    inkPrimary = Color(0xFFF4F2F9),
    inkMuted = Color(0xFFA7A1B8),
    border = Color(0x22FFFFFF),
    pillActiveBg = Color(0xFF3E3A50),
    pillActiveText = Color(0xFFF7F5FC),
    accentWork = Color(0xFF76BA94),
    accentPrivate = Color(0xFFEC9484),
    accentSelfCare = Color(0xFFB3A2EC),
    accentFitness = Color(0xFFEBB469),
    accentWater = Color(0xFF79B9DF),
    accentFinance = Color(0xFF74B8AA),
    dangerSoft = Color(0xFF3B2425),
    workSoft = Color(0xFF20342A),
    pastelSage = Color(0xFF20362B),
    pastelPeach = Color(0xFF3B2625),
    pastelLavender = Color(0xFF2D2642),
    pastelSky = Color(0xFF1F313E),
    pastelAmber = Color(0xFF382E1E),
    stoneInactiveFill = Color(0xFF2B2836),
    stoneInactiveStroke = Color(0xFF3D394C)
)

fun moduleMoodPalette(tab: TabId, colors: ZenColors): ModuleMoodPalette {
    val dark = colors.isDark
    return when (tab) {
        TabId.TODAY -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF47376E) else Color(0xFFDCD0FF),
            blob2 = if (dark) Color(0xFF284B43) else Color(0xFFC5EBD9),
            blob3 = if (dark) Color(0xFF5A3736) else Color(0xFFFFD8CC),
            accent = colors.accentWork,
            softAccent = colors.pastelSage
        )
        TabId.WORK -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF234A3C) else Color(0xFFC0EAD4),
            blob2 = if (dark) Color(0xFF233E52) else Color(0xFFC7E7FA),
            blob3 = if (dark) Color(0xFF3B365C) else Color(0xFFE2DBFC),
            accent = colors.accentWork,
            softAccent = colors.pastelSage
        )
        TabId.CALENDAR -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF26405C) else Color(0xFFC4E4FF),
            blob2 = if (dark) Color(0xFF453366) else Color(0xFFE0D2FF),
            blob3 = if (dark) Color(0xFF254846) else Color(0xFFC8EFE7),
            accent = colors.accentWater,
            softAccent = colors.pastelSky
        )
        TabId.FINANCE -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF214B46) else Color(0xFFBFECE2),
            blob2 = if (dark) Color(0xFF4B3D24) else Color(0xFFFCE6BE),
            blob3 = if (dark) Color(0xFF2A3E58) else Color(0xFFCCE4FA),
            accent = colors.accentFinance,
            softAccent = colors.pastelSage
        )
        TabId.GROCERIES -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF2A4E3B) else Color(0xFFC8EED8),
            blob2 = if (dark) Color(0xFF544326) else Color(0xFFFFE7C2),
            blob3 = if (dark) Color(0xFF573837) else Color(0xFFFEDBD2),
            accent = colors.accentWork,
            softAccent = colors.pastelSage
        )
        TabId.SELFCARE -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF4A356E) else Color(0xFFE0D1FF),
            blob2 = if (dark) Color(0xFF5A3548) else Color(0xFFFFD4E5),
            blob3 = if (dark) Color(0xFF284259) else Color(0xFFCEE9FA),
            accent = colors.accentSelfCare,
            softAccent = colors.pastelLavender
        )
        TabId.FITNESS -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF573E23) else Color(0xFFFFE0B8),
            blob2 = if (dark) Color(0xFF5A3430) else Color(0xFFFFD2C7),
            blob3 = if (dark) Color(0xFF26493E) else Color(0xFFC9EEDB),
            accent = colors.accentFitness,
            softAccent = colors.pastelAmber
        )
        TabId.HABITS -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF264940) else Color(0xFFC6EFDF),
            blob2 = if (dark) Color(0xFF433468) else Color(0xFFDFD2FF),
            blob3 = if (dark) Color(0xFF524024) else Color(0xFFFDE8C4),
            accent = colors.accentWork,
            softAccent = colors.pastelSage
        )
        TabId.NOTES -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF443963) else Color(0xFFE3DAFA),
            blob2 = if (dark) Color(0xFF4F3E2D) else Color(0xFFFCE8D5),
            blob3 = if (dark) Color(0xFF294154) else Color(0xFFD1E8FA),
            accent = colors.accentSelfCare,
            softAccent = colors.pastelLavender
        )
    }
}

val LocalZenColors = staticCompositionLocalOf { LightZenColors }

val PlusJakartaDisplayFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val InterBodyFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val ZenTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = PlusJakartaDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = PlusJakartaDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaDisplayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaDisplayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaDisplayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = InterBodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = InterBodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = InterBodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = InterBodyFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = InterBodyFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = InterBodyFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

val ZenShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun ZenPlannerTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val zenColors = if (isDark) DarkZenColors else LightZenColors

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = zenColors.accentWork,
            onPrimary = Color.White,
            secondary = zenColors.accentPrivate,
            onSecondary = Color.White,
            tertiary = zenColors.accentSelfCare,
            background = zenColors.canvas,
            onBackground = zenColors.inkPrimary,
            surface = zenColors.cardSolid,
            onSurface = zenColors.inkPrimary,
            surfaceVariant = zenColors.surfaceSoft,
            onSurfaceVariant = zenColors.inkMuted,
            outline = zenColors.border
        )
    } else {
        lightColorScheme(
            primary = zenColors.accentWork,
            onPrimary = Color.White,
            secondary = zenColors.accentPrivate,
            onSecondary = Color.White,
            tertiary = zenColors.accentSelfCare,
            background = zenColors.canvas,
            onBackground = zenColors.inkPrimary,
            surface = zenColors.cardSolid,
            onSurface = zenColors.inkPrimary,
            surfaceVariant = zenColors.surfaceSoft,
            onSurfaceVariant = zenColors.inkMuted,
            outline = zenColors.border
        )
    }

    CompositionLocalProvider(LocalZenColors provides zenColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ZenTypography,
            shapes = ZenShapes,
            content = content
        )
    }
}

object ZenTheme {
    val colors: ZenColors
        @Composable
        get() = LocalZenColors.current
}
