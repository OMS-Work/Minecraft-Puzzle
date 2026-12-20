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
