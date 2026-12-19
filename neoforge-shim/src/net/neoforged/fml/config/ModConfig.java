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
package net.neoforged.fml.config;

public final class ModConfig {

    private final Type type;

    /** Present for binary compatibility; NeoForge exposes the currently loaded config here. */
    public LoadedConfig loadedConfig;

    /** Legacy view expected by ForgeConfigAPIPort-based code. */
    public net.minecraftforge.fml.config.ModConfig modConfig;
    private final IConfigSpec spec;
    private final String modId;
    private final String fileName;

    public ModConfig(Type type, IConfigSpec spec, String modId, String fileName,
                     java.util.concurrent.locks.ReentrantLock lock) {
        this.type = type;
        this.spec = spec;
        this.modId = modId;
        this.fileName = fileName;
    }

    /** Reflection target used by mods (for example moonlight) that wrap the loaded config. */
    public void setConfig(LoadedConfig config, java.util.function.Function<ModConfig, LoadedConfig> loader) {
        this.loadedConfig = loader != null ? loader.apply(this) : config;
    }

    public void setConfig(LoadedConfig config, java.util.function.Consumer<ModConfig> listener) {
        this.loadedConfig = config;
        if (listener != null) {
            listener.accept(this);
        }
    }

    public Type getType() {
        return type;
    }

    public IConfigSpec getSpec() {
        return spec;
    }

    public String getModId() {
        return modId;
    }

    public String getFileName() {
        return fileName;
    }

    public java.nio.file.Path getFullPath() {
        return java.nio.file.Path.of(System.getProperty("puzzle.gameDir", "."),
                "config", modId + "-" + fileName + ".toml");
    }

    public enum Type {

        COMMON,
        CLIENT,
        SERVER,
        STARTUP;

        public String extension() {
            return switch (this) {
                case COMMON -> "common";
                case CLIENT -> "client";
                case SERVER -> "server";
                case STARTUP -> "startup";
            };
        }
    }
}
