package com.example.mathkids

import android.content.Context

// Профиль живёт отдельно от прогресса: его можно менять без сброса очков.
class ProfileStorage(context: Context) {
    private val preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): ChildProfile {
        val avatarName = preferences.getString(KEY_AVATAR, ChildAvatar.STAR.name)
        return ChildProfile(
            name = preferences.getString(KEY_NAME, DEFAULT_NAME).orEmpty().ifBlank { DEFAULT_NAME },
            avatar = ChildAvatar.entries.firstOrNull { it.name == avatarName } ?: ChildAvatar.STAR,
            avatarImageUri = preferences.getString(KEY_AVATAR_IMAGE_URI, null),
            darkThemeEnabled = preferences.getBoolean(KEY_DARK_THEME_ENABLED, false),
            soundEnabled = preferences.getBoolean(KEY_SOUND_ENABLED, true)
        )
    }

    fun save(profile: ChildProfile): ChildProfile {
        preferences.edit()
            .putString(KEY_NAME, profile.name.ifBlank { DEFAULT_NAME })
            .putString(KEY_AVATAR, profile.avatar.name)
            .putString(KEY_AVATAR_IMAGE_URI, profile.avatarImageUri)
            .putBoolean(KEY_DARK_THEME_ENABLED, profile.darkThemeEnabled)
            .putBoolean(KEY_SOUND_ENABLED, profile.soundEnabled)
            .apply()
        return load()
    }

    private companion object {
        const val PREFS_NAME = "math_kids_profile"
        const val KEY_NAME = "name"
        const val KEY_AVATAR = "avatar"
        const val KEY_AVATAR_IMAGE_URI = "avatar_image_uri"
        const val KEY_DARK_THEME_ENABLED = "dark_theme_enabled"
        const val KEY_SOUND_ENABLED = "sound_enabled"
        const val DEFAULT_NAME = "Юный математик"
    }
}
