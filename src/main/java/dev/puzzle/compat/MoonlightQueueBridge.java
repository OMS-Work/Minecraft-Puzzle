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

import java.lang.reflect.Method;

/** Invokes Moonlight's entry initialiser, skipping entries whose datapack holder is unbound. */
public final class MoonlightQueueBridge {

    private MoonlightQueueBridge() {
    }

    public static void initialize(Object holder, boolean flag) {
        try {
            for (Method method : holder.getClass().getDeclaredMethods()) {
                if ("puzzle$original$initialize".equals(method.getName())
                        && method.getParameterCount() == 1) {
                    method.setAccessible(true);
                    method.invoke(holder, flag);
                    return;
                }
            }
        } catch (Throwable failure) {
            Throwable cause = failure.getCause() == null ? failure : failure.getCause();
            if (!(cause instanceof IllegalStateException)) {
                System.out.println("[Puzzle] moonlight entry skipped: " + cause);
            }
        }
    }
}
