/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
