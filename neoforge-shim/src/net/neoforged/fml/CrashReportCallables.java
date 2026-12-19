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
package net.neoforged.fml;

/** Registers NeoForge crash-report callables. */
public final class CrashReportCallables {

    private CrashReportCallables() {
    }

    public static void register() {
    }

    public static void registerCrashCallable(String name, java.util.function.Supplier<String> supplier) {
        CRASH_VALUES.put(name, supplier);
    }

    public static void registerCrashCallable(String name, java.util.function.Supplier<String> supplier,
                                             java.util.function.BooleanSupplier enabled) {
        // Crash report integration is best-effort: the value is only consulted on a crash.
        CRASH_VALUES.put(name, supplier);
    }

    private static final java.util.Map<String, java.util.function.Supplier<String>> CRASH_VALUES =
            new java.util.concurrent.ConcurrentHashMap<>();

    public static void registerHeader(ICrashReportHeader header) {
    }

    public static void registerCallable(String name, java.util.concurrent.Callable<String> callable) {
    }
}
