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

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;

/** Called by Puzzle's internal mixin; fans out to the Fabric lifecycle events. */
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
        net.minecraftforge.impl.ForgeEvents.serverAboutToStart(server);
        if (!realModule()) {
            ServerLifecycleEvents.SERVER_STARTING.invoker().onServerStarting(server);
        }
        net.neoforged.impl.NeoForgeEvents.serverStarting(server);
        net.minecraftforge.impl.ForgeEvents.serverStarting(server);
    }

    public static void serverStopping(MinecraftServer server) {
        if (!realModule()) {
            ServerLifecycleEvents.SERVER_STOPPING.invoker().onServerStopping(server);
        }
        net.neoforged.impl.NeoForgeEvents.serverStopping(server);
        net.minecraftforge.impl.ForgeEvents.serverStopping(server);
    }

    public static void serverStopped(MinecraftServer server) {
        startedServer = null;
        if (!realModule()) {
            ServerLifecycleEvents.SERVER_STOPPED.invoker().onServerStopped(server);
        }
        net.neoforged.impl.NeoForgeEvents.serverStopped(server);
        net.minecraftforge.impl.ForgeEvents.serverStopped(server);
    }

    public static void onTick(MinecraftServer server) {
        if (startedServer != server) {
            startedServer = server;
            if (!realModule()) {
                ServerLifecycleEvents.SERVER_STARTED.invoker().onServerStarted(server);
            }
            net.neoforged.impl.NeoForgeEvents.serverStarted(server);
            net.minecraftforge.impl.ForgeEvents.serverStarted(server);
        }
        if (!realModule()) {
            ServerTickEvents.END_SERVER_TICK.invoker().onEndTick(server);
        }
    }
}
