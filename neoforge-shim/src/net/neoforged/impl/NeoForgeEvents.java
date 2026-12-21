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
package net.neoforged.impl;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Bridges Puzzle lifecycle hooks into the NeoForge game bus. */
public final class NeoForgeEvents {

    private NeoForgeEvents() {
    }

    public static void serverAboutToStart(Object server) {
        NeoForge.EVENT_BUS.post(new ServerAboutToStartEvent((MinecraftServer) server));
    }

    public static void serverStarting(Object server) {
        ServerLifecycleHooks.handleServerStarted((MinecraftServer) server);
        NeoForge.EVENT_BUS.post(new ServerStartingEvent((MinecraftServer) server));
    }

    public static void serverStarted(Object server) {
        NeoForge.EVENT_BUS.post(new ServerStartedEvent((MinecraftServer) server));
    }

    public static void serverStopping(Object server) {
        ServerLifecycleHooks.handleServerStopping((MinecraftServer) server);
        NeoForge.EVENT_BUS.post(new ServerStoppingEvent((MinecraftServer) server));
    }

    public static void serverStopped(Object server) {
        ServerLifecycleHooks.handleServerStopped((MinecraftServer) server);
        NeoForge.EVENT_BUS.post(new ServerStoppedEvent((MinecraftServer) server));
    }

    /** Posts the NeoForge player login event to the NeoForge game bus (mirrors the Forge bridge). */
    public static void playerLoggedIn(ServerPlayer player) {
        if (player != null) {
            NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedInEvent(player));
        }
    }

    /** Posts the NeoForge player logout event to the NeoForge game bus (mirrors the Forge bridge). */
    public static void playerLoggedOut(ServerPlayer player) {
        if (player != null) {
            NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(player));
        }
    }
}
