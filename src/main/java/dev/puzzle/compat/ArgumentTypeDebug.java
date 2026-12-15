/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

/** Diagnostic only: enabled with -Dpuzzle.debug.commands=true. */
public final class ArgumentTypeDebug {

    private ArgumentTypeDebug() {
    }

    public static void serialize(int id, Object buffer, Object info) {
        if (id >= 0) {
            return;
        }
        int size = -1;
        try {
            Class<?> registries = Class.forName("net.minecraft.core.registries.BuiltInRegistries",
                    false, info.getClass().getClassLoader());
            Object registry = registries.getField("COMMAND_ARGUMENT_TYPE").get(null);
            size = (int) registry.getClass().getMethod("size").invoke(registry);
        } catch (ReflectiveOperationException ignored) {
        }
        System.out.println("[Puzzle] argument type id " + id + " for "
                + (info == null ? "null" : info.getClass().getName())
                + " registrySize=" + size
                + " infoLoader=" + (info == null ? "?" : info.getClass().getClassLoader())
                + " registryLoader=" + loaderOf(size));
    }

    private static int bootstrapCount;

    private static String loaderOf(int ignored) {
        try {
            Class<?> registries = Class.forName("net.minecraft.core.registries.BuiltInRegistries");
            return String.valueOf(Class.forName("net.minecraft.commands.synchronization.ArgumentTypeInfos")
                    .getClassLoader());
        } catch (ClassNotFoundException notFound) {
            return "?";
        }
    }

    public static void bootstrap() {
        bootstrapCount++;
        if (Boolean.getBoolean("puzzle.debug.commands")) {
            System.out.println("[Puzzle] ArgumentTypeInfos.bootstrap call #" + bootstrapCount);
            for (StackTraceElement element : new Throwable().getStackTrace()) {
                System.out.println("[Puzzle]   at " + element);
            }
        }
    }

    public static void unpack(Object argument) {
        if (Boolean.getBoolean("puzzle.debug.commands")) {
            System.out.println("[Puzzle] unpack argument " + argument.getClass().getName());
        }
    }
}
