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
