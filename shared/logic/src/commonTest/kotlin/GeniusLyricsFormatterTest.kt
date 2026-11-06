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

import kotlin.test.Test
import kotlin.test.assertEquals

class GeniusLyricsFormatterTest {
    @Test
    fun `drops the page header and spaces out sections`() {
        val raw =
            "12 Contributors\nTranslations Deutsch\nSong Title Lyrics\n[Verse 1]\nline one\nline two\n[Chorus]\nline three\n\n"

        assertEquals(
            "[Verse 1]\nline one\nline two\n\n[Chorus]\nline three",
            GeniusLyricsFormatter.format(raw),
        )
    }

    @Test
    fun `keeps lyric lines that look like headers past the top`() {
        assertEquals(
            "first line\nThese are my Lyrics",
            GeniusLyricsFormatter.format("first line\nThese are my Lyrics"),
        )
    }

    @Test
    fun `collapses repeated blank lines`() {
        assertEquals("one\n\ntwo", GeniusLyricsFormatter.format("one\n\n\n\ntwo"))
    }

    @Test
    fun `normalises a lone instrumental marker`() {
        assertEquals(
            GeniusLyricsFormatter.INSTRUMENTAL,
            GeniusLyricsFormatter.format("[INSTRUMENTAL]"),
        )
    }

    @Test
    fun `blank input stays blank`() {
        assertEquals("", GeniusLyricsFormatter.format(" \n \n"))
    }
}
