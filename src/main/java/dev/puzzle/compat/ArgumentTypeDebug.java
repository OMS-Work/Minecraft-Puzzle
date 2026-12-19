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
