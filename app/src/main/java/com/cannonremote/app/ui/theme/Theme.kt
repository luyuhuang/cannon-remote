package com.cannonremote.app.ui.theme

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import com.cannonremote.app.R
import com.cannonremote.app.data.ThemeMode

/** Material 色板之外的颜色角色 */
@Immutable
data class ExtendedColors(
    val success: Color, // 已连接 / 已保存的绿
    val inactive: Color, // 未连接时按钮内容的灰
)

val LocalExtendedColors = staticCompositionLocalOf { ExtendedColors(Color.Unspecified, Color.Unspecified) }

/** 用法同 MaterialTheme.colorScheme，例如 MaterialTheme.extended.success */
val MaterialTheme.extended: ExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColors.current

// —— 深色（相机遥控场景的默认观感） ——
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF4B44), // 快门红
    onPrimary = Color.White,
    secondary = Color(0xFF8AB4F8), // 蓝牙蓝
    onSecondary = Color(0xFF101828),
    secondaryContainer = Color(0xFF0F4C81), // 分段按钮选中态等
    onSecondaryContainer = Color(0xFFD3E3FD),
    tertiary = Color(0xFFFFB300), // 倒计时琥珀色
    onTertiary = Color(0xFF101828),
    background = Color(0xFF121212),
    onBackground = Color(0xFFE6E1E5),
    surface = Color(0xFF1C1C21),
    onSurface = Color(0xFFE6E1E5),
    surfaceVariant = Color(0xFF2A2A31),
    onSurfaceVariant = Color(0xFFCAC4D0),
    error = Color(0xFFFF7A6E),
    outline = Color(0xFF3A3A42),
)

private val DarkExtended = ExtendedColors(
    success = Color(0xFF4ADE80),
    inactive = Color(0xFF55555C),
)

// —— 浅色：品牌色加深到白底可读，中性色取 Material 3 基线 ——
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFD93A30), // 快门红（加深）
    onPrimary = Color.White,
    secondary = Color(0xFF1565C0), // 蓝牙蓝（加深）
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3E3FD),
    onSecondaryContainer = Color(0xFF0F4C81),
    tertiary = Color(0xFFFFB300),
    onTertiary = Color(0xFF101828),
    background = Color(0xFFF7F7FA),
    onBackground = Color(0xFF1A1B1F),
    surface = Color.White,
    onSurface = Color(0xFF1A1B1F),
    surfaceVariant = Color(0xFFE6E6EB),
    onSurfaceVariant = Color(0xFF49454F),
    error = Color(0xFFB3261E),
    outline = Color(0xFF79747E),
)

private val LightExtended = ExtendedColors(
    success = Color(0xFF15803D),
    inactive = Color(0xFFA9A9B0),
)

/** 跟随系统时取系统夜间模式，否则取指定模式 */
fun ThemeMode.isDarkTheme(systemInDark: Boolean): Boolean = when (this) {
    ThemeMode.SYSTEM -> systemInDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * Activity 启动时的主题接入：窗口背景与系统栏图标明暗按应用实际主题设置。
 * 库的 enableEdgeToEdge 默认只看系统夜间模式，应用内强制浅色/深色时对不上。
 */
fun ComponentActivity.applyWindowTheme(themeMode: ThemeMode) {
    val darkTheme = themeMode.isDarkTheme(isSystemNightMode())
    window.setBackgroundDrawableResource(
        if (darkTheme) R.color.window_background_dark else R.color.window_background_light
    )
    enableEdgeToEdgeThemed(darkTheme)
}

/** 边到边显示（透明状态栏/导航栏），系统栏图标明暗按 darkTheme；可重复调用以跟随主题切换 */
private fun ComponentActivity.enableEdgeToEdgeThemed(darkTheme: Boolean) {
    val barStyle = if (darkTheme) {
        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
    } else {
        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
    }
    enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
}

/**
 * 应用主题。themeMode 来自偏好（默认跟随系统）：切换时整棵 Compose 树即时重绘，
 * 无需重建 Activity；系统栏图标明暗也随之同步。
 */
@Composable
fun CanonRemoteTheme(themeMode: ThemeMode, content: @Composable () -> Unit) {
    val darkTheme = themeMode.isDarkTheme(isSystemInDarkTheme())

    val activity = LocalView.current.context.findActivity()
    if (activity != null) {
        // enableEdgeToEdge 会把明暗缓存进 insets 监听器，所以切换后要带新样式重新调用，
        // 而不是只改一次控制器标志（键盘弹出等触发的 insets 分发会把它重置回去）
        LaunchedEffect(activity, darkTheme) {
            activity.enableEdgeToEdgeThemed(darkTheme)
        }
    }

    CompositionLocalProvider(
        LocalExtendedColors provides if (darkTheme) DarkExtended else LightExtended,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            content = content,
        )
    }
}

private fun Context.isSystemNightMode(): Boolean =
    (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

private fun Context.findActivity(): ComponentActivity? {
    var ctx: Context = this
    while (ctx is ContextWrapper) {
        if (ctx is ComponentActivity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
