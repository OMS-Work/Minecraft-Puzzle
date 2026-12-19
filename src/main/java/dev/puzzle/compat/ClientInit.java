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

/** Runs mod client entrypoints during {@code Minecraft.<init>}, before entity renderers are built. */
public final class ClientInit {
    private static volatile Runnable hook;
    private static volatile boolean ran;

    private ClientInit() {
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
