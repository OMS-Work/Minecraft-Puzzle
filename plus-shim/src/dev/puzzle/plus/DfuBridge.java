/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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
