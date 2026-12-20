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

import java.nio.file.Path;

/** NeoForge answers for GlitchCore's environment stubs. */
public final class GlitchCoreBridge {

    private GlitchCoreBridge() {
    }

    public static boolean isClient() {
        return "client".equals(System.getProperty("puzzle.side"));
    }

    public static Path configPath() {
        return Path.of(System.getProperty("puzzle.gameDir", ".")).toAbsolutePath().resolve("config");
    }

    public static boolean isModLoaded(String modId) {
        try {
            Class<?> modList = Class.forName("net.neoforged.fml.ModList", true,
                    GlitchCoreBridge.class.getClassLoader());
            Object instance = modList.getMethod("get").invoke(null);
            return Boolean.TRUE.equals(modList.getMethod("isLoaded", String.class)
                    .invoke(instance, modId));
        } catch (Throwable failure) {
            return false;
        }
    }
}
