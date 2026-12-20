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
