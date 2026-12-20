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
