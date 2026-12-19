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
package dev.puzzle.boot;

/** Mod initialisation is deferred into vanilla's registry bootstrap window: registries are populated but not frozen yet, which is exactly where Fabric/NeoForge expect registry calls to happen. */
public final class ModBootstrap {

    private static Runnable task;
    private static Runnable enumTask;
    private static boolean enumDone;
    private static boolean done;
    private static boolean ran;

    private ModBootstrap() {
    }

    public static void schedule(Runnable runnable) {
        task = runnable;
    }

    /** NeoForge enum extensions must be materialised before vanilla's registry bootstrap touches any codec that captured {@code MobCategory.CODEC} / {@code Rarity.*} during its own static init. */
    public static void scheduleEnumExtensions(Runnable runnable) {
        enumTask = runnable;
    }

    public static synchronized void runEnumExtensionsIfPending() {
        if (enumDone || enumTask == null) {
            return;
        }
        enumDone = true;
        try {
            enumTask.run();
        } catch (Throwable t) {
            System.out.println("[Puzzle] enum extension failed: " + t);
            t.printStackTrace(System.out);
        }
    }

    public static synchronized boolean hasRun() {
        return ran;
    }

    public static synchronized void runIfPending() {
        if (done || task == null) {
            return;
        }
        done = true;
        ran = true;
        try {
            task.run();
        } catch (Throwable t) {
            System.out.println("[Puzzle] mod initialisation failed: " + t);
            t.printStackTrace(System.out);
        }
    }

    public static boolean scheduled() {
        return task != null;
    }

    public static boolean ran() {
        return ran;
    }
}
