package io.github.lucasbeluccibellini.nexora.launcher

import android.content.Context

/** Apps fixados, guardados só neste aparelho e na ordem em que foram fixados. */
class FavoritesStore(context: Context) {
    private val preferences = context.getSharedPreferences("favorites", Context.MODE_PRIVATE)

    fun read(): List<String> =
        preferences.getString(KEY, null)?.split('\n')?.filter { it.isNotBlank() }.orEmpty()

    fun write(ids: List<String>) {
        preferences.edit().putString(KEY, ids.joinToString("\n")).apply()
    }

    private companion object {
        const val KEY = "ids"
    }
}
