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
package dev.architectury.utils;

import dev.architectury.platform.Platform;
import net.neoforged.api.distmarker.Dist;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Side-aware executor: runs / resolves a supplier only on the matching physical environment.
 *
 * <p>Delegates side detection to {@link Platform} (which reads the {@code puzzle.side} property),
 * mirroring Architectury 13.x {@code dev.architectury.utils.EnvExecutor} semantics: a mismatched
 * side neither runs the runnable nor resolves the supplier.</p>
 */
public final class EnvExecutor {

    private EnvExecutor() {
    }

    /** Run the supplied runnable on the given NeoForge distribution side. */
    public static void runInEnv(Dist side, Supplier<Runnable> runnable) {
        if (side == Platform.getEnv()) {
            runnable.get().run();
        }
    }

    /** Run the supplied runnable on the given Architectury environment. */
    public static void runInEnv(Env env, Supplier<Runnable> runnable) {
        if (env == Platform.getEnvironment()) {
            runnable.get().run();
        }
    }

    /** Resolve a supplier only on the matching NeoForge side; empty otherwise. */
    public static <T> Optional<T> getInEnv(Dist side, Supplier<Supplier<T>> supplier) {
        return side == Platform.getEnv() ? Optional.ofNullable(supplier.get().get()) : Optional.empty();
    }

    /** Resolve a supplier only on the matching Architectury environment; empty otherwise. */
    public static <T> Optional<T> getInEnv(Env env, Supplier<Supplier<T>> supplier) {
        return env == Platform.getEnvironment() ? Optional.ofNullable(supplier.get().get()) : Optional.empty();
    }

    /**
     * Resolve the client supplier on a client environment, the dedicated-server supplier otherwise.
     */
    public static <T> T getEnvSpecific(Supplier<Supplier<T>> client, Supplier<Supplier<T>> dedicated) {
        return Platform.getEnvironment() == Env.CLIENT ? client.get().get() : dedicated.get().get();
    }
}
