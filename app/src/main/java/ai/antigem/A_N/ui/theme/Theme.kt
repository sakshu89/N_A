package ai.antigem.A_N.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.readOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// AMOLED Black theme colors
val DarkBackground = Color(0xFF000000)
val SurfaceDark = Color(0xFF121212)
val SurfaceElevated = Color(0xFF1E1E1E)
val GlassPanelColor = Color(0x801A1A1A)
val NeonPurple = Color(0xFF6C5ECF)
val NeonCyan = Color(0xFF00D4FF)
val NeonGreen = Color(0xFF00FF88)
val NeonYellow = Color(0xFFFFD700)
val NeonRed = Color(0xFFFF4444)
val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFFB0B0B0)
val TextMuted = Color(0xFF666666)
val BorderColor = Color(0xFF2A2A2A)
val ChatUserBubble = Color(0xFF6C5ECF)
val ChatAssistantBubble = Color(0xFF1A1A2E)

val DarkTheme = darkColorScheme(
    background = DarkBackground,
    surface = SurfaceDark,
    surfaceVariant = SurfaceElevated,
    primary = NeonPurple,
    onPrimary = TextPrimary,
    secondary = NeonCyan,
    onSecondary = Color(0xFF000000),
)

@Composable
fun A_NTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkTheme else lightColorScheme(
            background = Color(0xFFF5F5F5),
            surface = Color(0xFFFFFFFF),
            primary = NeonPurple,
        ),
        content = content
    )
}

@Composable
fun NeonCard(
    modifier: Modifier = Modifier,
    glowColor: Color = NeonPurple,
    content: @Composable () -> Unit
) {
    androidx.compose.material3.Surface(
        modifier = modifier
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(SurfaceElevated, SurfaceDark)
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = 1.dp,
                color = glowColor.copy(alpha = 0.3f),
                shape = RoundedCornerShape(16.dp)
            ),
        color = Color.Transparent,
        content = content
    )
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    androidx.compose.material3.Surface(
        modifier = modifier
            .background(
                color = GlassPanelColor,
                shape = RoundedCornerShape(16.dp)
            ),
        color = Color.Transparent,
        content = content
    )
}

@Composable
fun SectionTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            modifier = Modifier
        )
        if (subtitle != null) {
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = NeonGreen
            )
        }
    }
}