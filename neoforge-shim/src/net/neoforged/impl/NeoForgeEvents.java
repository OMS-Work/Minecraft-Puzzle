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
package net.neoforged.impl;

import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.common.NeoForge;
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
}
