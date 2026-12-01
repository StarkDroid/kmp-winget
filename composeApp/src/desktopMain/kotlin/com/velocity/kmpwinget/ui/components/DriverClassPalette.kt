package com.velocity.kmpwinget.ui.components

import androidx.compose.ui.graphics.Color
import com.velocity.kmpwinget.domain.model.DriverClass

/**
 * Per-class color coding for the Drivers tab.
 *
 * Colors are intentionally scoped to driver classes only: the rest of the app keeps
 * the restrained Velocity Jade palette. Foreground/background pairs are chosen to
 * keep badge text at or above a 4.5:1 contrast ratio in both themes.
 */
internal data class DriverClassPalette(
    val badgeBackground: Color,
    val badgeText: Color,
    val gradientStart: Color,
    val gradientEnd: Color
)

internal fun driverClassPalette(driverClass: DriverClass, isDarkMode: Boolean): DriverClassPalette {
    return when (driverClass) {
        DriverClass.DISPLAY -> if (isDarkMode) {
            DriverClassPalette(
                badgeBackground = Color(0xFF3B0764),
                badgeText = Color(0xFFC084FC),
                gradientStart = Color(0xFF7C3AED),
                gradientEnd = Color(0xFF5B21B6)
            )
        } else {
            DriverClassPalette(
                badgeBackground = Color(0xFFF3E8FF),
                badgeText = Color(0xFF7E22CE),
                gradientStart = Color(0xFF7C3AED),
                gradientEnd = Color(0xFF5B21B6)
            )
        }

        DriverClass.NETWORK -> if (isDarkMode) {
            DriverClassPalette(
                badgeBackground = Color(0xFF064E3B),
                badgeText = Color(0xFF34D399),
                gradientStart = Color(0xFF059669),
                gradientEnd = Color(0xFF047857)
            )
        } else {
            DriverClassPalette(
                badgeBackground = Color(0xFFECFDF5),
                badgeText = Color(0xFF047857),
                gradientStart = Color(0xFF059669),
                gradientEnd = Color(0xFF047857)
            )
        }

        DriverClass.AUDIO -> if (isDarkMode) {
            DriverClassPalette(
                badgeBackground = Color(0xFF4C0519),
                badgeText = Color(0xFFFB7185),
                gradientStart = Color(0xFFDB2777),
                gradientEnd = Color(0xFFBE185D)
            )
        } else {
            DriverClassPalette(
                badgeBackground = Color(0xFFFFE4E6),
                badgeText = Color(0xFFBE123C),
                gradientStart = Color(0xFFDB2777),
                gradientEnd = Color(0xFFBE185D)
            )
        }

        DriverClass.BLUETOOTH -> if (isDarkMode) {
            DriverClassPalette(
                badgeBackground = Color(0xFF0C4A6E),
                badgeText = Color(0xFF7DD3FC),
                gradientStart = Color(0xFF2563EB),
                gradientEnd = Color(0xFF1D4ED8)
            )
        } else {
            DriverClassPalette(
                badgeBackground = Color(0xFFE0F2FE),
                badgeText = Color(0xFF0369A1),
                gradientStart = Color(0xFF2563EB),
                gradientEnd = Color(0xFF1D4ED8)
            )
        }

        DriverClass.SYSTEM -> if (isDarkMode) {
            DriverClassPalette(
                badgeBackground = Color(0xFF451A03),
                badgeText = Color(0xFFFBBF24),
                gradientStart = Color(0xFFEA580C),
                gradientEnd = Color(0xFFC2410C)
            )
        } else {
            DriverClassPalette(
                badgeBackground = Color(0xFFFEF3C7),
                badgeText = Color(0xFFB45309),
                gradientStart = Color(0xFFEA580C),
                gradientEnd = Color(0xFFC2410C)
            )
        }

        DriverClass.PERIPHERALS -> if (isDarkMode) {
            DriverClassPalette(
                badgeBackground = Color(0xFF164E63),
                badgeText = Color(0xFF22D3EE),
                gradientStart = Color(0xFF0891B2),
                gradientEnd = Color(0xFF0E7490)
            )
        } else {
            DriverClassPalette(
                badgeBackground = Color(0xFFCFFAFE),
                badgeText = Color(0xFF0E7490),
                gradientStart = Color(0xFF0891B2),
                gradientEnd = Color(0xFF0E7490)
            )
        }

        DriverClass.OTHER -> if (isDarkMode) {
            DriverClassPalette(
                badgeBackground = Color(0xFF1F2937),
                badgeText = Color(0xFF9CA3AF),
                gradientStart = Color(0xFF475569),
                gradientEnd = Color(0xFF334155)
            )
        } else {
            DriverClassPalette(
                badgeBackground = Color(0xFFF3F4F6),
                badgeText = Color(0xFF4B5563),
                gradientStart = Color(0xFF475569),
                gradientEnd = Color(0xFF334155)
            )
        }
    }
}
