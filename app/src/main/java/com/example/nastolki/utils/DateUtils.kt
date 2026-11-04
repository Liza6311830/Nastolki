package com.example.nastolki.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Форматирование дат для интерфейса.
 *
 * Экземпляр [SimpleDateFormat] создаётся на каждый вызов сознательно: класс
 * не потокобезопасен, а общий объект пришлось бы синхронизировать. Строк на
 * экране немного, так дешевле и безопаснее.
 */
object DateUtils {

    private val RUSSIAN = Locale("ru")

    /** «14 сентября, 19:30» — для истории партий. */
    fun formatDateTime(millis: Long): String =
        SimpleDateFormat("d MMMM, HH:mm", RUSSIAN).format(Date(millis))

    /** «14 сентября 2026» — для формы партии. */
    fun formatDate(millis: Long): String =
        SimpleDateFormat("d MMMM yyyy", RUSSIAN).format(Date(millis))
}
