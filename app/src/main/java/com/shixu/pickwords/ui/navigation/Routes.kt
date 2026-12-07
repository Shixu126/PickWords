package com.shixu.pickwords.ui.navigation

import com.shixu.pickwords.model.AnswerMode

object Routes {
    const val HOME = "home"
    const val BOOKS = "books"
    const val STATS = "stats"
    const val MY = "my"

    const val SETTINGS = "settings"
    const val SETTINGS_LEARNING = "settings/learning"
    const val SETTINGS_APPEARANCE = "settings/appearance"
    const val SETTINGS_DATA = "settings/data"
    const val ABOUT = "about"
    const val UPDATE = "update"

    const val TODAY_SESSION = "session/{mode}"
    const val WORD_DETAIL = "word/{wordId}"
    const val BOOK_DETAIL = "book/{bookId}"
    const val WRONG_BOOK = "wrong-book"
    const val FAVORITES = "favorites"
    const val CALENDAR = "calendar?date={date}"

    fun session(mode: AnswerMode): String = "session/${mode.name}"
    fun word(wordId: Long): String = "word/$wordId"
    fun book(bookId: Long): String = "book/$bookId"
    fun calendar(date: String? = null): String =
        "calendar?date=${date?.takeIf { it.isNotBlank() }.orEmpty()}"

    val topLevel: Set<String> = setOf(HOME, BOOKS, STATS, MY)
}