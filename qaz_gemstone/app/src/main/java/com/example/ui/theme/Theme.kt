package com.example.ui.theme

import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.qaz.contracts.QazCyberdeckColorTokens
import com.example.qaz.contracts.QazCyberdeckThemeMode
import com.example.qaz.contracts.QazNeuralCyberdeckDesignSystem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Global reactive store for the QAZ Neural Cyberdeck theme mode.
 * Synchronizes `MainActivity`, the Global Command Palette, Settings, and Phase 8 Studio Card
 * with immediate zero-restart theme switching and SharedPreferences persistence.
 */
object QazCyberdeckThemeStore {
    private const val PREFS_NAME = "qaz_cyberdeck_theme_prefs"
    private const val KEY_THEME_MODE = "cyberdeck_theme_mode"

    private val _themeMode = MutableStateFlow(QazCyberdeckThemeMode.NEURAL_GRAPHITE)
    val themeMode: StateFlow<QazCyberdeckThemeMode> = _themeMode.asStateFlow()

    fun hydrate(context: Context) {
        val saved = runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_THEME_MODE, null)
        }.getOrNull()
        val parsed = QazCyberdeckThemeMode.entries.firstOrNull { it.id == saved }
            ?: QazCyberdeckThemeMode.NEURAL_GRAPHITE
        _themeMode.value = parsed
    }

    fun setThemeMode(context: Context?, mode: QazCyberdeckThemeMode) {
        _themeMode.value = mode
        if (context != null) {
            runCatching {
                context.applicationContext
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_THEME_MODE, mode.id)
                    .apply()
            }
        }
    }

    fun toggleThemeMode(context: Context?): QazCyberdeckThemeMode {
        val next = if (_themeMode.value == QazCyberdeckThemeMode.HIGH_CONTRAST_DECK) {
            QazCyberdeckThemeMode.NEURAL_GRAPHITE
        } else {
            QazCyberdeckThemeMode.HIGH_CONTRAST_DECK
        }
        setThemeMode(context, next)
        return next
    }

    fun isHighContrast(): Boolean = _themeMode.value == QazCyberdeckThemeMode.HIGH_CONTRAST_DECK
}

val LocalQazCyberdeckTokens = staticCompositionLocalOf<QazCyberdeckColorTokens> {
    QazNeuralCyberdeckDesignSystem.NEURAL_GRAPHITE_TOKENS
}

private val QazNeuralGraphiteColorScheme = darkColorScheme(
    primary = Color(QazNeuralCyberdeckDesignSystem.NEURAL_GRAPHITE_TOKENS.accentCyanArgb),
    onPrimary = Color(QazNeuralCyberdeckDesignSystem.NEURAL_GRAPHITE_TOKENS.foundationBgArgb),
    secondary = Color(QazNeuralCyberdeckDesignSystem.NEURAL_GRAPHITE_TOKENS.accentMagentaArgb),
    onSecondary = Color(QazNeuralCyberdeckDesignSystem.NEURAL_GRAPHITE_TOKENS.foundationBgArgb),
    tertiary = Color(QazNeuralCyberdeckDesignSystem.NEURAL_GRAPHITE_TOKENS.accentVioletArgb),
    onTertiary = Color(QazNeuralCyberdeckDesignSystem.NEURAL_GRAPHITE_TOKENS.foundationBgArgb),
    background = Color(QazNeuralCyberdeckDesignSystem.NEURAL_GRAPHITE_TOKENS.foundationBgArgb),
    onBackground = Color(QazNeuralCyberdeckDesignSystem.NEURAL_GRAPHITE_TOKENS.primaryTextArgb),
    surface = Color(QazNeuralCyberdeckDesignSystem.NEURAL_GRAPHITE_TOKENS.surfaceArgb),
    onSurface = Color(QazNeuralCyberdeckDesignSystem.NEURAL_GRAPHITE_TOKENS.primaryTextArgb),
    surfaceVariant = Color(QazNeuralCyberdeckDesignSystem.NEURAL_GRAPHITE_TOKENS.surfaceElevatedArgb),
    onSurfaceVariant = Color(QazNeuralCyberdeckDesignSystem.NEURAL_GRAPHITE_TOKENS.secondaryTextArgb),
    outline = QazBorder,
    error = Color(QazNeuralCyberdeckDesignSystem.NEURAL_GRAPHITE_TOKENS.statusErrorCoralArgb),
    onError = Color(QazNeuralCyberdeckDesignSystem.NEURAL_GRAPHITE_TOKENS.foundationBgArgb),
)

private val QazHighContrastColorScheme = darkColorScheme(
    primary = Color(QazNeuralCyberdeckDesignSystem.HIGH_CONTRAST_TOKENS.accentCyanArgb),
    onPrimary = Color(QazNeuralCyberdeckDesignSystem.HIGH_CONTRAST_TOKENS.foundationBgArgb),
    secondary = Color(QazNeuralCyberdeckDesignSystem.HIGH_CONTRAST_TOKENS.accentMagentaArgb),
    onSecondary = Color(QazNeuralCyberdeckDesignSystem.HIGH_CONTRAST_TOKENS.foundationBgArgb),
    tertiary = Color(QazNeuralCyberdeckDesignSystem.HIGH_CONTRAST_TOKENS.accentVioletArgb),
    onTertiary = Color(QazNeuralCyberdeckDesignSystem.HIGH_CONTRAST_TOKENS.foundationBgArgb),
    background = Color(QazNeuralCyberdeckDesignSystem.HIGH_CONTRAST_TOKENS.foundationBgArgb),
    onBackground = Color(QazNeuralCyberdeckDesignSystem.HIGH_CONTRAST_TOKENS.primaryTextArgb),
    surface = Color(QazNeuralCyberdeckDesignSystem.HIGH_CONTRAST_TOKENS.surfaceArgb),
    onSurface = Color(QazNeuralCyberdeckDesignSystem.HIGH_CONTRAST_TOKENS.primaryTextArgb),
    surfaceVariant = Color(QazNeuralCyberdeckDesignSystem.HIGH_CONTRAST_TOKENS.surfaceElevatedArgb),
    onSurfaceVariant = Color(QazNeuralCyberdeckDesignSystem.HIGH_CONTRAST_TOKENS.secondaryTextArgb),
    outline = Color(QazNeuralCyberdeckDesignSystem.HIGH_CONTRAST_TOKENS.accentCyanArgb),
    error = Color(QazNeuralCyberdeckDesignSystem.HIGH_CONTRAST_TOKENS.statusErrorCoralArgb),
    onError = Color(QazNeuralCyberdeckDesignSystem.HIGH_CONTRAST_TOKENS.foundationBgArgb),
)

private val QazShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun QazGemstoneTheme(
    themeMode: QazCyberdeckThemeMode? = null,
    content: @Composable () -> Unit,
) {
    val storeMode by QazCyberdeckThemeStore.themeMode.collectAsState()
    val effectiveMode = themeMode ?: storeMode
    val tokens = QazNeuralCyberdeckDesignSystem.tokensFor(effectiveMode)
    val colorScheme = when (effectiveMode) {
        QazCyberdeckThemeMode.NEURAL_GRAPHITE -> QazNeuralGraphiteColorScheme
        QazCyberdeckThemeMode.HIGH_CONTRAST_DECK -> QazHighContrastColorScheme
    }
    CompositionLocalProvider(LocalQazCyberdeckTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = QazShapes,
            content = content,
        )
    }
}

