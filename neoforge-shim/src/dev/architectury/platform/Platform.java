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
package dev.architectury.platform;

import net.neoforged.api.distmarker.Dist;

import java.nio.file.Path;

/** Minimal Architectury platform facade used by cross-platform mods. */
public final class Platform {

    private Platform() {
    }

    public static Dist getEnv() {
        return "client".equals(System.getProperty("puzzle.side")) ? Dist.CLIENT : Dist.DEDICATED_SERVER;
    }

    public static dev.architectury.utils.Env getEnvironment() {
        return "client".equals(System.getProperty("puzzle.side"))
                ? dev.architectury.utils.Env.CLIENT : dev.architectury.utils.Env.SERVER;
    }

    public static boolean isDevelopmentEnvironment() {
        return false;
    }

    public static boolean isModLoaded(String modId) {
        return net.neoforged.fml.ModList.get().isLoaded(modId);
    }

    public static java.util.Optional<Mod> getOptionalMod(String modId) {
        for (net.neoforged.fml.ModContainer container : net.neoforged.fml.ModList.get().getMods()) {
            if (container.getModId().equals(modId)) {
                return java.util.Optional.of(new Handle(container));
            }
        }
        return java.util.Optional.empty();
    }

    public static Mod getMod(String modId) {
        return getOptionalMod(modId).orElseThrow(() -> new java.util.NoSuchElementException("mod not found: " + modId));
    }

    public static java.util.Collection<Mod> getMods() {
        java.util.List<Mod> mods = new java.util.ArrayList<>();
        for (net.neoforged.fml.ModContainer container : net.neoforged.fml.ModList.get().getMods()) {
            mods.add(new Handle(container));
        }
        return mods;
    }

    public record Handle(net.neoforged.fml.ModContainer container) implements Mod {

        @Override
        public String getModId() {
            return container.getModId();
        }

        @Override
        public String getVersion() {
            return container.getVersion().toString();
        }

        @Override
        public String getName() {
            return container.getModInfo().getDisplayName();
        }

        @Override
        public String getDescription() {
            return "";
        }

        @Override
        public java.util.List<String> getAuthors() {
            return java.util.List.of();
        }

        @Override
        public Path getFilePath() {
            return getModsFolder().resolve(getModId() + ".jar");
        }

        @Override
        public java.util.Map<String, String> getMetadata() {
            return java.util.Map.of();
        }
    }

    public static boolean isNeoForge() {
        return true;
    }

    public static boolean isForge() {
        return true;
    }

    public static boolean isFabric() {
        return false;
    }

    /** Whether this runtime is any Forge-like (Forge / NeoForge) family. */
    public static boolean isForgeLike() {
        return true;
    }

    /** Whether this runtime is vanilla Minecraft Forge specifically (false on the NeoForge family). */
    public static boolean isMinecraftForge() {
        return false;
    }

    /** Ids of the mods loaded in this runtime. */
    public static java.util.Collection<String> getModIds() {
        return net.neoforged.fml.ModList.get().getMods().stream()
                .map(net.neoforged.fml.ModContainer::getModId)
                .toList();
    }

    public static Path getGameFolder() {
        return Path.of(System.getProperty("puzzle.gameDir", "."));
    }

    public static Path getConfigFolder() {
        return getGameFolder().resolve("config");
    }

    public static Path getModsFolder() {
        return getGameFolder().resolve("mods");
    }

    /** DragonLib and friends call this during startup; architectury's real API exposes it too. */
    public static String getMinecraftVersion() {
        return "1.21.1";
    }

    public static String getModVersion(String modId) {
        return getOptionalMod(modId).map(mod -> mod.getVersion()).orElse("");
    }
}
