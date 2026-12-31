package com.fuck.vipcrack.ui

import android.content.Context

/** 外观模式：跟随系统 / 亮色 / 暗色。 */
enum class ThemeMode(val storageValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun from(value: String?): ThemeMode =
            entries.firstOrNull { it.storageValue == value } ?: SYSTEM
    }
}

/** 底栏样式：悬浮（FloatingBottomBar）/ 经典（BottomBar）。 */
enum class BottomBarStyle(val storageValue: String) {
    FLOATING("floating"),
    CLASSIC("classic");

    companion object {
        fun from(value: String?): BottomBarStyle =
            entries.firstOrNull { it.storageValue == value } ?: FLOATING
    }
}

/** UI 偏好的读写，使用模块自己的 SharedPreferences。 */
object UiPrefs {
    private const val PREFS_NAME = "vipcrack_ui"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_BOTTOM_BAR_STYLE = "bottom_bar_style"

    fun load(context: Context): ThemeMode = ThemeMode.from(
        prefs(context).getString(KEY_THEME_MODE, null)
    )

    fun save(context: Context, mode: ThemeMode) {
        prefs(context).edit().putString(KEY_THEME_MODE, mode.storageValue).apply()
    }

    fun loadBottomBarStyle(context: Context): BottomBarStyle = BottomBarStyle.from(
        prefs(context).getString(KEY_BOTTOM_BAR_STYLE, null)
    )

    fun saveBottomBarStyle(context: Context, style: BottomBarStyle) {
        prefs(context).edit().putString(KEY_BOTTOM_BAR_STYLE, style.storageValue).apply()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
