package id.antasari.p06.wargahub.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Light = lightColorScheme(
    primary = Color(0xFF006A67),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF9FF2EA),
    onPrimaryContainer = Color(0xFF00201E),
    secondary = Color(0xFF455D7A),
    secondaryContainer = Color(0xFFD5E3FF),
    onSecondaryContainer = Color(0xFF10243A),
    background = Color(0xFFF4F7F7),
    surface = Color(0xFFF4F7F7),
    surfaceVariant = Color(0xFFDAE5E3),
    onSurface = Color(0xFF152322),
    onSurfaceVariant = Color(0xFF3F4948),
    outline = Color(0xFF6F7977),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFEDF4F2),
    surfaceContainer = Color(0xFFEAF1EF),
    surfaceContainerHigh = Color(0xFFE4ECE9),
    surfaceContainerHighest = Color(0xFFDEE7E4)
)

private val Dark = darkColorScheme(
    primary = Color(0xFF80D5CF),
    onPrimary = Color(0xFF003735),
    primaryContainer = Color(0xFF00504C),
    onPrimaryContainer = Color(0xFFA0F2EA),
    secondary = Color(0xFFAFC7E8),
    secondaryContainer = Color(0xFF2B435F),
    onSecondaryContainer = Color(0xFFD5E3FF),
    background = Color(0xFF101D1C),
    surface = Color(0xFF101D1C),
    surfaceVariant = Color(0xFF3F4948),
    onSurface = Color(0xFFDCE5E2),
    onSurfaceVariant = Color(0xFFBEC9C6),
    outline = Color(0xFF899391),
    surfaceContainerLowest = Color(0xFF0B1816),
    surfaceContainerLow = Color(0xFF182523),
    surfaceContainer = Color(0xFF1C2927),
    surfaceContainerHigh = Color(0xFF263330),
    surfaceContainerHighest = Color(0xFF303D3A)
)

private val AppType = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 26.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )
)

@Composable
fun WargaTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) Dark else Light,
        typography = AppType,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(28.dp)
        ),
        content = content
    )
}
