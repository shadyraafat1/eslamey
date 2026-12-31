package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.UserPersona

private val LuxuryShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val KidsShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun SakinaTheme(
    persona: UserPersona = UserPersona.YOUTH,
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when (persona) {
        UserPersona.YOUTH -> if (darkTheme) YouthDarkColorScheme else YouthLightColorScheme
        UserPersona.GIRL -> if (darkTheme) GirlDarkColorScheme else GirlLightColorScheme
        UserPersona.KIDS -> if (darkTheme) KidsDarkColorScheme else KidsLightColorScheme
    }

    val shapes = if (persona == UserPersona.KIDS) KidsShapes else LuxuryShapes

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SakinaTypography,
            shapes = shapes,
            content = content
        )
    }
}
