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
package dev.puzzle.compat;

/** Hook point expected by mods that mixin into {@code net.minecraft.server.Main.main} looking for a Fabric-launcher style {@code startServer(File, Object)} call. */
public final class ServerMainBridge {

    private ServerMainBridge() {
    }

    public static void startServer(java.io.File file, Object server) {
        // Intentionally empty: only the call site matters.
    }
}
