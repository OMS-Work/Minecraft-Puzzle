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
package net.neoforged.fml.util.thread;

/** Which logical side the current thread is effectively running on. Mods compare the result with {@code LogicalSide.CLIENT}/{@code SERVER}, so the return type is NeoForge's enum, not ours. */
public final class EffectiveSide {

    private EffectiveSide() {
    }

    public static net.neoforged.fml.LogicalSide get() {
        return isClient() ? net.neoforged.fml.LogicalSide.CLIENT : net.neoforged.fml.LogicalSide.SERVER;
    }

    public static boolean isClient() {
        return "client".equals(System.getProperty("puzzle.side"));
    }
}
