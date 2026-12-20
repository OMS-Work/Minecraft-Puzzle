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
package dev.architectury.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Architectury {@code GameInstance}: access to the running game instance on the current side.
 *
 * <p>Delegates to the existing Forge-family lifecycle holder. {@link #getClient()} references the
 * client instance and must only be called on the client side; on a dedicated server the client
 * class is absent and the call follows the same lazy-resolution rules as the rest of the Forge
 * shim.</p>
 */
public final class GameInstance {

    private GameInstance() {
    }

    /** Client instance; valid only on the client side. */
    public static Minecraft getClient() {
        return Minecraft.getInstance();
    }

    /** Dedicated-server (or integrated-server) instance; {@code null} before server start / after stop. */
    public static MinecraftServer getServer() {
        return ServerLifecycleHooks.getCurrentServer();
    }
}
