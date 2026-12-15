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
    val solarGold: Color,
    val solarAmber: Color,
    val lunarSilver: Color,
    val lunarIndigo: Color,
    val horizonLine: Color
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
    canvas = Color(0xFFFAF6F0),
    card = Color(0xDEFFFFFF),
    cardSolid = Color(0xFFFFFFFF),
    dockGlass = Color(0xEEFFFDF9),
    sheetSurface = Color(0xFAFCF9F4),
    cardRimLight = Color(0xF5FFFFFF),
    cardRimDark = Color(0x185C4B3B),
    cardShadow = Color(0x1C8A6D4F),
    subtle = Color(0xFFF0E9DF),
    surfaceSoft = Color(0xC2F5EFE6),
    inkPrimary = Color(0xFF1E1B18),
    inkMuted = Color(0xFF6F675E),
    border = Color(0x1C5C4B3B),
    pillActiveBg = Color(0xFF231F1B),
    pillActiveText = Color(0xFFFFFCF7),
    accentWork = Color(0xFF3A7D62),
    accentPrivate = Color(0xFFD46A4C),
    accentSelfCare = Color(0xFF9C6B8E),
    accentFitness = Color(0xFFD98A2B),
    accentWater = Color(0xFF3E82A8),
    accentFinance = Color(0xFF2F7D73),
    dangerSoft = Color(0xFFFCEAE5),
    workSoft = Color(0xFFE3F2EB),
    pastelSage = Color(0xFFDDF0E7),
    pastelPeach = Color(0xFFFCE5DC),
    pastelLavender = Color(0xFFF4E6EE),
    pastelSky = Color(0xFFDDF0F8),
    pastelAmber = Color(0xFFFDF0D7),
    solarGold = Color(0xFFF4B649),
    solarAmber = Color(0xFFDF7934),
    lunarSilver = Color(0xFFDCE7FF),
    lunarIndigo = Color(0xFF4D64A3),
    horizonLine = Color(0x337A6855)
)

val DarkZenColors = ZenColors(
    isDark = true,
    canvas = Color(0xFF0F131D),
    card = Color(0xCC181E2E),
    cardSolid = Color(0xFF1C2335),
    dockGlass = Color(0xE6192030),
    sheetSurface = Color(0xF7141926),
    cardRimLight = Color(0x2BDFE9FF),
    cardRimDark = Color(0x0EFFFFFF),
    cardShadow = Color(0x59040710),
    subtle = Color(0xFF252E44),
    surfaceSoft = Color(0xB821293D),
    inkPrimary = Color(0xFFF4F1EA),
    inkMuted = Color(0xFF9BA6BF),
    border = Color(0x24CBD8F6),
    pillActiveBg = Color(0xFF2F3B57),
    pillActiveText = Color(0xFFF7F5F0),
    accentWork = Color(0xFF66B896),
    accentPrivate = Color(0xFFEB8B70),
    accentSelfCare = Color(0xFFD196BE),
    accentFitness = Color(0xFFF2B657),
    accentWater = Color(0xFF6DB4DC),
    accentFinance = Color(0xFF5FB8AC),
    dangerSoft = Color(0xFF3A2324),
    workSoft = Color(0xFF1B332C),
    pastelSage = Color(0xFF1B352D),
    pastelPeach = Color(0xFF3A2624),
    pastelLavender = Color(0xFF332333),
    pastelSky = Color(0xFF1A2F3F),
    pastelAmber = Color(0xFF3A2E1B),
    solarGold = Color(0xFFF7C96B),
    solarAmber = Color(0xFFEA8E48),
    lunarSilver = Color(0xFFE1EBFF),
    lunarIndigo = Color(0xFF7B94D6),
    horizonLine = Color(0x3DCBD8F6)
)

fun moduleMoodPalette(tab: TabId, colors: ZenColors): ModuleMoodPalette {
    val dark = colors.isDark
    return when (tab) {
        TabId.TODAY -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF263559) else Color(0xFFFFE5BD),
            blob2 = if (dark) Color(0xFF473326) else Color(0xFFFBD8C5),
            blob3 = if (dark) Color(0xFF1D3E39) else Color(0xFFCDE9DC),
            accent = colors.solarAmber,
            softAccent = colors.pastelAmber
        )
        TabId.WORK -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF1B3E36) else Color(0xFFC8EBD9),
            blob2 = if (dark) Color(0xFF1D3348) else Color(0xFFCFE8F7),
            blob3 = if (dark) Color(0xFF383024) else Color(0xFFF8E8CE),
            accent = colors.accentWork,
            softAccent = colors.pastelSage
        )
        TabId.CALENDAR -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF1E3752) else Color(0xFFC8E4F8),
            blob2 = if (dark) Color(0xFF2A3256) else Color(0xFFE6E4F5),
            blob3 = if (dark) Color(0xFF1D403D) else Color(0xFFCFECE5),
            accent = colors.accentWater,
            softAccent = colors.pastelSky
        )
        TabId.FINANCE -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF193F3C) else Color(0xFFC5EAE2),
            blob2 = if (dark) Color(0xFF433520) else Color(0xFFFBE4BE),
            blob3 = if (dark) Color(0xFF21344B) else Color(0xFFD2E5F6),
            accent = colors.accentFinance,
            softAccent = colors.pastelSage
        )
        TabId.GROCERIES -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF1F4232) else Color(0xFFCCEBD8),
            blob2 = if (dark) Color(0xFF463722) else Color(0xFFFCE6C3),
            blob3 = if (dark) Color(0xFF472E28) else Color(0xFFFBDAD0),
            accent = colors.accentWork,
            softAccent = colors.pastelSage
        )
        TabId.SELFCARE -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF3D283A) else Color(0xFFF5D8E6),
            blob2 = if (dark) Color(0xFF4A312D) else Color(0xFFFCE0D4),
            blob3 = if (dark) Color(0xFF1E374C) else Color(0xFFD4EAF8),
            accent = colors.accentSelfCare,
            softAccent = colors.pastelLavender
        )
        TabId.FITNESS -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF4C351E) else Color(0xFFFFDFB5),
            blob2 = if (dark) Color(0xFF4B2B25) else Color(0xFFFCD2C5),
            blob3 = if (dark) Color(0xFF1E4035) else Color(0xFFCCEBD9),
            accent = colors.accentFitness,
            softAccent = colors.pastelAmber
        )
        TabId.HABITS -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF1D3E38) else Color(0xFFCAEBE0),
            blob2 = if (dark) Color(0xFF3E3122) else Color(0xFFFCE4C4),
            blob3 = if (dark) Color(0xFF23334F) else Color(0xFFD6E7F9),
            accent = colors.accentWork,
            softAccent = colors.pastelSage
        )
        TabId.NOTES -> ModuleMoodPalette(
            blob1 = if (dark) Color(0xFF3C3328) else Color(0xFFF9E9D2),
            blob2 = if (dark) Color(0xFF342736) else Color(0xFFF3DEE8),
            blob3 = if (dark) Color(0xFF1E3449) else Color(0xFFD4E7F7),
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
