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

    public ModConfig(Type type, IConfigSpec spec, net.neoforged.fml.ModContainer container, String fileName,
                     java.util.concurrent.locks.ReentrantLock lock) {
        this(type, spec, container != null ? container.getModId() : "minecraft", fileName, lock);
    }

    public IConfigSpec.ILoadedConfig getLoadedConfig() {
        return loadedConfig;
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
