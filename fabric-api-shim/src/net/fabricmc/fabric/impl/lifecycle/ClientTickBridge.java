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
package net.fabricmc.fabric.impl.lifecycle;

/**
 * Client tick bridge: forwards the vanilla {@code Minecraft.tick()} entry/exit patched by
 * {@code dev.puzzle.compat.TickEventsCompat} to both the NeoForge and the Forge tick events.
 */
public final class ClientTickBridge {

    private ClientTickBridge() {
    }

    public static void preClientTick() {
        net.neoforged.neoforge.event.tick.TickEventBridge.preClientTick();
        net.minecraftforge.impl.ForgeEvents.clientTickPre();
    }

    public static void postClientTick() {
        net.neoforged.neoforge.event.tick.TickEventBridge.postClientTick();
        net.minecraftforge.impl.ForgeEvents.clientTickPost();
    }
}
