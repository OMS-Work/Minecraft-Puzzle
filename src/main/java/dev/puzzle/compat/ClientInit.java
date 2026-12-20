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

/** Runs mod client entrypoints during {@code Minecraft.<init>}, before entity renderers are built. */
public final class ClientInit {
    private static volatile Runnable earlyHook;
    private static volatile boolean earlyRan;
    private static volatile Runnable hook;
    private static volatile boolean ran;

    private ClientInit() {
    }

    public static void setEarlyHook(Runnable value) {
        earlyHook = value;
    }

    public static void runEarly() {
        if (earlyRan) {
            return;
        }
        earlyRan = true;
        Runnable value = earlyHook;
        if (value == null) {
            return;
        }
        try {
            value.run();
        } catch (Throwable failure) {
            System.out.println("[Puzzle] early client init failed: " + failure);
        }
    }

    public static void setHook(Runnable value) {
        hook = value;
    }

    public static void run() {
        if (ran) {
            return;
        }
        ran = true;
        Runnable value = hook;
        if (value == null) {
            return;
        }
        try {
            value.run();
        } catch (Throwable failure) {
            System.out.println("[Puzzle] client init failed: " + failure);
        }
    }
}
