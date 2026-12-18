/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.impl.lifecycle;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;

/**
 * Called by Puzzle's internal mixin; fans out to the Fabric lifecycle events.
 *
 * <p>When a real Fabric API is on the classpath its {@code fabric-lifecycle-events-v1} mixins fire
 * the very same event objects, so the shim only dispatches when that module is absent — otherwise
 * every listener (and every NeoForge bridge) runs twice per lifecycle step or per tick.
 */
public final class FabricLifecycleHooks {

    private static volatile MinecraftServer startedServer;

    private FabricLifecycleHooks() {
    }

    /** True when the real module's mixins are applying and therefore dispatch these events. */
    private static boolean realModule() {
        return dev.puzzle.mixin.MixinEngine.isApplied("fabric-lifecycle-events-v1.mixins.json");
    }

    public static void serverStarting(MinecraftServer server) {
        net.neoforged.impl.NeoForgeEvents.serverAboutToStart(server);
        if (!realModule()) {
            ServerLifecycleEvents.SERVER_STARTING.invoker().onServerStarting(server);
        }
        net.neoforged.impl.NeoForgeEvents.serverStarting(server);
    }

    public static void serverStopping(MinecraftServer server) {
        if (!realModule()) {
            ServerLifecycleEvents.SERVER_STOPPING.invoker().onServerStopping(server);
        }
        net.neoforged.impl.NeoForgeEvents.serverStopping(server);
    }

    public static void serverStopped(MinecraftServer server) {
        startedServer = null;
        if (!realModule()) {
            ServerLifecycleEvents.SERVER_STOPPED.invoker().onServerStopped(server);
        }
        net.neoforged.impl.NeoForgeEvents.serverStopped(server);
    }

    public static void onTick(MinecraftServer server) {
        if (startedServer != server) {
            startedServer = server;
            if (!realModule()) {
                ServerLifecycleEvents.SERVER_STARTED.invoker().onServerStarted(server);
            }
            net.neoforged.impl.NeoForgeEvents.serverStarted(server);
        }
        if (!realModule()) {
            ServerTickEvents.END_SERVER_TICK.invoker().onEndTick(server);
        }
    }
}