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
