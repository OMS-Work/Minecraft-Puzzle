/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
