/*
 * Copyright (C) 2026  Shubham Gorai
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.shub39.rush.shared.logic.network

internal object GeniusLyricsFormatter {
    private val nonLyrics =
        listOf(
            Regex("^\\d+\\s*Contributors?.*"),
            Regex("(?i)^Translations\\b.*"),
            Regex("(?i)^Read More.*"),
            Regex("(?i)^.*\\bLyrics$"),
        )
    private val lonelyInstrumental = Regex("(?i)^\\[?\\s*instrumental\\s*]?$")

    /** Marks a real instrumental. The casing differs from the placeholder older versions saved. */
    const val INSTRUMENTAL = "[Instrumental]"

    /** Turns the raw page text into lyrics, with one blank line before each section header. */
    fun format(raw: String): String {
        val lines =
            raw.lineSequence()
                .map { it.trim() }
                .dropWhile { line -> line.isEmpty() || nonLyrics.any { it.matches(line) } }
                .toList()
                .dropLastWhile { it.isEmpty() }

        val formatted =
            buildString {
                    var previousBlank = true
                    lines.forEach { line ->
                        val isSection = line.startsWith("[") && line.endsWith("]")
                        if (line.isEmpty()) {
                            if (!previousBlank) append('\n')
                            previousBlank = true
                            return@forEach
                        }
                        if (isSection && !previousBlank) append('\n')
                        append(line).append('\n')
                        previousBlank = false
                    }
                }
                .trim()

        return if (lonelyInstrumental.matches(formatted)) INSTRUMENTAL else formatted
    }
}
