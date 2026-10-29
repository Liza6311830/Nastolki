package com.example.nastolki.utils

import android.content.Context
import com.example.nastolki.R

/**
 * Обложка игры хранится в базе как *имя* ресурса (например
 * "cover_carcassonne"), а не как числовой id: id меняется при каждой сборке,
 * а имя остаётся. Если ресурса с таким именем нет, показывается заглушка.
 */
object CoverImageResolver {

    fun resolve(context: Context, resName: String?): Int {
        if (resName.isNullOrBlank()) return R.drawable.ic_game_placeholder
        val id = context.resources.getIdentifier(resName, "drawable", context.packageName)
        return if (id != 0) id else R.drawable.ic_game_placeholder
    }
}
