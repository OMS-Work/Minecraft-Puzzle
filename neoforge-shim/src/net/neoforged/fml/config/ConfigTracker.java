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

import net.neoforged.fml.ModContainer;

/** Tracks loaded configs; Puzzle keeps configs in memory for now. */
public final class ConfigTracker {

    public static final ConfigTracker INSTANCE = new ConfigTracker();

    /** Referenced reflectively by moonlight's ConfigHacks.replaceStaticField(ConfigTracker.class, "LOGGER", ...). */
    public static org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("ConfigTracker");

    final java.util.concurrent.ConcurrentHashMap<String, ModConfig> fileMap = new java.util.concurrent.ConcurrentHashMap<>();

    final java.util.EnumMap<ModConfig.Type, java.util.Set<ModConfig>> configSets = new java.util.EnumMap<>(ModConfig.Type.class);

    final java.util.concurrent.ConcurrentHashMap<String, java.util.List<ModConfig>> configsByMod = new java.util.concurrent.ConcurrentHashMap<>();

    public ConfigTracker() {
        for (ModConfig.Type type : ModConfig.Type.values()) {
            configSets.put(type, java.util.concurrent.ConcurrentHashMap.newKeySet());
        }
    }

    public ModConfig registerConfig(ModConfig.Type type, IConfigSpec spec, ModContainer container, String fileName) {
        ModConfig config = new ModConfig(type, spec, container.getModId(), fileName, new java.util.concurrent.locks.ReentrantLock());
        trackConfig(config);
        return config;
    }

    private void trackConfig(ModConfig config) {
        com.electronwill.nightconfig.core.CommentedConfig data = com.electronwill.nightconfig.core.CommentedConfig.inMemory();
        try {
            config.getSpec().correct(data);
            config.getSpec().acceptConfig(new LoadedConfig(data, config.getFullPath(), config));
        } catch (Throwable failure) {
            System.out.println("[Puzzle] config load failed for " + config.getModId() + "/" + config.getFileName() + ": " + failure);
        }
        config.loadedConfig = new LoadedConfig(data, config.getFullPath(), config);
        fileMap.put(config.getModId() + "/" + String.valueOf(config.getFileName()), config);
        configSets.get(config.getType()).add(config);
        configsByMod.computeIfAbsent(config.getModId(), k -> new java.util.concurrent.CopyOnWriteArrayList<>()).add(config);
    }

    public ModConfig registerConfig(ModConfig.Type type, IConfigSpec spec, ModContainer container) {
        return registerConfig(type, spec, container, null);
    }

    public ModConfig registerConfig(ModConfig.Type type, IConfigSpec spec, String modId, String fileName) {
        ModConfig config = new ModConfig(type, spec, modId, fileName, new java.util.concurrent.locks.ReentrantLock());
        trackConfig(config);
        return config;
    }

    /** Called by NeoForge/moonlight during config loading; Puzzle keeps configs in memory. */
    public void loadConfigs(ModConfig.Type type, java.nio.file.Path configDir) {
    }

    public void loadConfigs(ModConfig.Type type, java.nio.file.Path configDir, java.nio.file.Path configFile) {
    }

    /**
     * Reflective target used by Moonlight's ForgeConfigHolder. NeoForge keeps this
     * method package-private; matching its erased signature is what matters here.
     */
    public static void loadConfig(ModConfig config, java.nio.file.Path path,
                                  java.util.function.Function<ModConfig, ?> eventFactory) {
        com.electronwill.nightconfig.core.CommentedConfig data = com.electronwill.nightconfig.core.CommentedConfig.inMemory();
        try {
            config.getSpec().correct(data);
            config.getSpec().acceptConfig(new LoadedConfig(data, path, config));
        } catch (Throwable failure) {
            System.out.println("[Puzzle] config force-load failed for " + config.getModId() + "/" + config.getFileName() + ": " + failure);
        }
        config.loadedConfig = new LoadedConfig(data, path, config);
        if (eventFactory != null) {
            try {
                eventFactory.apply(config);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] config event factory failed for " + config.getModId() + "/" + config.getFileName() + ": " + failure);
            }
        }
    }

    public ModConfig registerConfig(ModConfig.Type type, IConfigSpec spec, String fileName) {
        return registerConfig(type, spec, "minecraft", fileName);
    }

    public java.util.List<ModConfig> getModConfigs(String modId) {
        return java.util.Collections.unmodifiableList(configsByMod.getOrDefault(modId, java.util.List.of()));
    }

    public java.util.Set<ModConfig> getConfigSet(ModConfig.Type type) {
        return java.util.Collections.unmodifiableSet(configSets.getOrDefault(type, java.util.Set.of()));
    }

    public java.util.Map<String, ModConfig> getFileMap() {
        return java.util.Collections.unmodifiableMap(fileMap);
    }
}
