package com.example.simplebudget.ui.theme

internal enum class AppearanceMode {
    Light,
    Dim,
    Dark;

    fun toStoredName(): String = name.lowercase()

    companion object {
        fun fromStored(raw: String?): AppearanceMode =
            when (raw?.lowercase()) {
                Dim.toStoredName() -> Dim
                Dark.toStoredName() -> Dark
                else -> Light
            }
    }
}
