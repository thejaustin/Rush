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

import com.shub39.rush.shared.core.Result
import com.shub39.rush.shared.core.SourceError
import org.koin.core.annotation.Single

@Single
actual class GeniusPageFetcher {
    actual suspend fun fetchLyrics(url: String): Result<String, SourceError> =
        Result.Error(
            SourceError.Network.REQUEST_FAILED,
            "Reading Genius pages is not available on this platform",
        )
}
