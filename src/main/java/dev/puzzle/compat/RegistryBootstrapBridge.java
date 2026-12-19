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

/** Runs mod initialisation and flushes deferred registrations right before {@code bootStrap} returns. */
public final class RegistryBootstrapBridge {

    private static volatile ClassLoader gameLoader;

    private RegistryBootstrapBridge() {
    }

    /** Captured by {@link RegistryBootstrapCompat} while patching {@code BuiltInRegistries}. */
    public static void setGameLoader(ClassLoader loader) {
        gameLoader = loader;
    }

    /** Called at the head of {@code BuiltInRegistries.bootStrap()}, before vanilla registers entries (and initialises structure/biome codecs that capture enum codecs). */
    public static void onBootStrapStart() {
        try {
            dev.puzzle.boot.ModBootstrap.runEnumExtensionsIfPending();
        } catch (Throwable failure) {
            System.out.println("[Puzzle] early enum extension failed: " + failure);
        }
    }

    public static void onBootStrapEnd() {
        ClassLoader game = gameLoader != null ? gameLoader : Thread.currentThread().getContextClassLoader();
        try {
            dev.puzzle.boot.ModBootstrap.runIfPending();
        } catch (Throwable failure) {
            System.out.println("[Puzzle] mod initialisation failed: " + failure);
        }
        invokeFlush(game, "net.fabricmc.fabric.impl.registry.EarlyRegistryQueue", "early registry");
        invokeStatic(game, "net.neoforged.neoforge.registries.NewRegistryDriver", "fire", "new registries");
        invokeStatic(game, "net.neoforged.neoforge.registries.RegisterEventDriver", "fire", "register event");
        invokeStatic(game, "net.minecraftforge.impl.ForgeRegisterEventDriver", "fire", "forge register event");
        try {
            dev.puzzle.compat.ArgumentTypeCompat.repair();
        } catch (Throwable failure) {
            System.out.println("[Puzzle] command argument type repair failed: " + failure);
        }
        invokeFlush(game, "net.neoforged.neoforge.registries.DeferredRegister", "deferred registry");
        invokeStatic(game, "net.neoforged.fml.event.lifecycle.LifecycleEventDriver", "fire", "lifecycle events");
        invokeStatic(game, "net.minecraftforge.fml.event.lifecycle.ForgeLifecycleDriver", "fire", "forge lifecycle events");
        invokeFlush(game, "net.neoforged.neoforge.registries.DeferredRegister", "deferred registry");
    }

    private static void invokeFlush(ClassLoader game, String className, String label) {
        invokeStatic(game, className, "flushAll", label);
    }

    private static void invokeStatic(ClassLoader game, String className, String method, String label) {
        if (game == null) {
            return;
        }
        try {
            Class<?> type = Class.forName(className, true, game);
            type.getMethod(method).invoke(null);
        } catch (Throwable failure) {
            // During a forced shutdown the game class loader may already be closing; still worth a line.
            Throwable cause = failure.getCause() != null ? failure.getCause() : failure;
            System.out.println("[Puzzle] " + label + " flush failed: " + cause);
        }
    }
}
