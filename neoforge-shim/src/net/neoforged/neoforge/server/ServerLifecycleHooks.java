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
package net.neoforged.neoforge.server;

import net.minecraft.server.MinecraftServer;

/** Server lifecycle access. */
public class ServerLifecycleHooks {

    private static volatile MinecraftServer currentServer;

    public static MinecraftServer getCurrentServer() {
        return currentServer;
    }

    public static void handleServerStarted(MinecraftServer server) {
        currentServer = server;
    }

    public static void handleServerStopping(MinecraftServer server) {
        // keep currentServer until stopped, matching NeoForge semantics
    }

    public static void handleServerStopped(MinecraftServer server) {
        currentServer = null;
    }
}
