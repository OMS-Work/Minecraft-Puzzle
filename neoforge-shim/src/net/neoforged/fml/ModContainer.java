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
package net.neoforged.fml;

import net.neoforged.fml.config.ConfigTracker;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;

import java.util.ArrayList;
import java.util.List;

/** Minimal mod container: the piece mods use to register configs. Also exposes itself as an {@code IModInfo} (NeoForge's {@code ModContainer implements IModInfo}). */
public class ModContainer implements net.neoforged.neoforgespi.language.IModInfo {

    public String getNamespace() {
        String id = getModId();
        return id == null ? "minecraft" : id;
    }

    private net.neoforged.bus.api.IEventBus eventBus;

    private String version = "0.0.0";

    public void setVersion(String version) {
        this.version = version == null ? "0.0.0" : version;
    }

    @Override
    public org.apache.maven.artifact.versioning.ArtifactVersion getVersion() {
        return new org.apache.maven.artifact.versioning.DefaultArtifactVersion(version);
    }

    @Override
    public String getDisplayName() {
        return modId;
    }

    public net.neoforged.neoforgespi.language.IModInfo getModInfo() {
        return this;
    }

    public net.neoforged.bus.api.IEventBus getEventBus() {
        if (eventBus == null) {
            eventBus = new net.neoforged.bus.api.EventBus();
        }
        return eventBus;
    }

    public void setEventBus(net.neoforged.bus.api.IEventBus eventBus) {
        this.eventBus = eventBus;
    }

    public <T extends net.neoforged.fml.IExtensionPoint> void registerExtensionPoint(Class<T> type, T point) {
        if (type != null && point != null) {
            extensionPoints.put(type, point);
        }
    }

    public <T extends net.neoforged.fml.IExtensionPoint> void registerExtensionPoint(
            Class<T> type, java.util.function.Supplier<? extends T> factory) {
        if (type != null && factory != null) {
            extensionPoints.put(type, new ExtensionSupplier(factory));
        }
    }

    @SuppressWarnings("unchecked")
    public <T> java.util.Optional<T> getCustomExtension(Class<T> type) {
        Object value = extensionPoints.get(type);
        if (value instanceof ExtensionSupplier supplier) {
            Object resolved = supplier.factory.get();
            if (resolved != null) {
                extensionPoints.put(type, resolved);
            }
            value = resolved;
        }
        return value != null && type.isInstance(value) ? java.util.Optional.of((T) value)
                : java.util.Optional.empty();
    }

    @SuppressWarnings("unchecked")
    public <T> void registerExtensionPointRaw(Class<T> type, T point, boolean unused) {
        if (type != null && point != null) {
            extensionPoints.put(type, point);
        }
    }

    private record ExtensionSupplier(java.util.function.Supplier<?> factory) {
    }

    private final String modId;
    private final java.util.Map<Class<?>, Object> extensionPoints = new java.util.concurrent.ConcurrentHashMap<>();
    private final List<IConfigSpec> configs = new ArrayList<>();

    public ModContainer(String modId) {
        this.modId = modId;
    }

    public ModContainer(net.neoforged.neoforgespi.language.IModInfo info) {
        this.modId = info.getModId();
        if (info.getVersion() != null) {
            this.version = info.getVersion().toString();
        }
    }

    @Override
    public String getModId() {
        return modId;
    }

    public void registerConfig(ModConfig.Type type, IConfigSpec spec) {
        registerConfig(type, spec, null);
    }

    public void registerConfig(ModConfig.Type type, IConfigSpec spec, String fileName) {
        configs.add(spec);
        ConfigTracker.INSTANCE.registerConfig(type, spec, this, fileName);
        System.out.println("[Puzzle] config registered for " + modId + " (" + type + ")");
    }

    public List<IConfigSpec> getConfigs() {
        return configs;
    }
}
