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

/** UI 偏好的读写，使用模块自己的 SharedPreferences。 */
object UiPrefs {
    private const val PREFS_NAME = "vipcrack_ui"
    private const val KEY_THEME_MODE = "theme_mode"

    fun load(context: Context): ThemeMode = ThemeMode.from(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME_MODE, null)
    )

    fun save(context: Context, mode: ThemeMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.storageValue)
            .apply()
    }
}
