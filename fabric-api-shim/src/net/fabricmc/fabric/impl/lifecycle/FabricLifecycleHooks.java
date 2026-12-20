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
