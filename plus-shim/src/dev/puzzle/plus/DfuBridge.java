/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package dev.puzzle.plus;

import java.util.Optional;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.DataResult;

/** DFU 6 {@code DataResult.get()} shim for cross-version mods (removed in DFU 8). */
public final class DfuBridge {

    private DfuBridge() {
    }

    public static Either<Object, Object> get(DataResult<?> result) {
        Optional<?> value = result.result();
        if (value.isPresent()) {
            // DFU 6 get() = Either<value, PartialResult>; Jade and friends read the left side.
            return Either.left(value.get());
        }
        Optional<? extends DataResult.Error<?>> error = result.error();
        return Either.right(error.isPresent() ? error.get().message() : "DFU error");
    }
}
