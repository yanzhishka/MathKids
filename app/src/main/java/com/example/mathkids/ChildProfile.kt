package com.example.mathkids

data class ChildProfile(
    val name: String = "Юный математик",
    val avatar: ChildAvatar = ChildAvatar.STAR,
    val avatarImageUri: String? = null,
    val darkThemeEnabled: Boolean = false,
    val soundEnabled: Boolean = true
)

enum class ChildAvatar(
    val title: String,
    val badge: String
) {
    STAR("Звезда", "★"),
    ROCKET("Ракета", "▲"),
    BLOCK("Кубик", "■"),
    HEART("Сердце", "♥");
}
