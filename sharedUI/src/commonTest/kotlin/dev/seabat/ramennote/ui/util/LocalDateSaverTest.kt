package dev.seabat.ramennote.ui.util

import androidx.compose.runtime.saveable.SaverScope
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class LocalDateSaverTest {
    private val scope = SaverScope { true }

    @Test
    fun 保存した日付はISO形式の文字列になる() {
        val saved = with(LocalDateSaver) { scope.save(LocalDate(2026, 12, 27)) }
        assertEquals("2026-12-27", saved)
    }

    @Test
    fun 保存した値から同じ日付を復元できる() {
        val date = LocalDate(2026, 1, 5)
        val saved = with(LocalDateSaver) { scope.save(date) }!!
        assertEquals(date, LocalDateSaver.restore(saved))
    }
}
