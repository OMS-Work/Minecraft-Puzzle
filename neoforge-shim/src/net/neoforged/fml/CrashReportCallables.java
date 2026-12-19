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
