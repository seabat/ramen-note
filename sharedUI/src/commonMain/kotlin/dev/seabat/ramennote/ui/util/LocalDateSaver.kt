package dev.seabat.ramennote.ui.util

import androidx.compose.runtime.saveable.Saver
import kotlinx.datetime.LocalDate

/**
 * rememberSaveable で LocalDate を保存するための Saver。
 * ISO 形式（例: 2026-12-27）の文字列として保存し、復元時に解析する。
 */
val LocalDateSaver: Saver<LocalDate, String> =
    Saver(
        save = { it.toString() },
        restore = { LocalDate.parse(it) }
    )
