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
