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
