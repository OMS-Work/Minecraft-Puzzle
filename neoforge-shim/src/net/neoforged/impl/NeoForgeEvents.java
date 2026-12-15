/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
