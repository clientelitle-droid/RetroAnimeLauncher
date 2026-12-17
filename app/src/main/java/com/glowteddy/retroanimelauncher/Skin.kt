package com.glowteddy.retroanimelauncher

import android.content.Context

enum class Skin(val title: String, val subtitle: String, val background: Int, val surface: Int, val accent: Int, val text: Int) {
    SAKURA("Sakura Dream", "Rosa pastel · lavanda · shōjo", 0xFFFFF0F6.toInt(), 0xFFFFDCEB.toInt(), 0xFFCF6D9D.toInt(), 0xFF51283D.toInt()),
    MAGICAL("Magical Pop", "Turquesa · coral · estrellas", 0xFFEFFFFB.toInt(), 0xFFD0F6EF.toInt(), 0xFFEF7D79.toInt(), 0xFF204A48.toInt()),
    SHONEN("Neo Shōnen", "Azul · negro · energía", 0xFF101B2D.toInt(), 0xFF1D304A.toInt(), 0xFF48A7F5.toInt(), 0xFFF2F6FF.toInt()),
    CYBER("Cyber Ronin", "Morado · rojo · cyberpunk", 0xFF171222.toInt(), 0xFF2B1E3D.toInt(), 0xFFFF526D.toInt(), 0xFFF7EEFF.toInt()),
    DARK("Dark Classic", "Oscuro · grafito · minimalista", 0xFF17191D.toInt(), 0xFF292D33.toInt(), 0xFFB0B8C4.toInt(), 0xFFF1F3F5.toInt());

    companion object {
        private const val PREFS = "launcher_settings"
        private const val KEY_SKIN = "skin"
        fun current(context: Context): Skin {
            val name = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SKIN, DARK.name)
            return values().firstOrNull { it.name == name } ?: DARK
        }
        fun save(context: Context, skin: Skin) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_SKIN, skin.name).apply()
        }
    }
}
