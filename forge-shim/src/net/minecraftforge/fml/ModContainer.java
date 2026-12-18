/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.minecraftforge.fml;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.config.IConfigEvent;
import net.minecraftforge.fml.config.ModConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;
import java.util.function.Supplier;

/**
 * Minimal Forge mod container: mod id, its own event bus and the constructed mod instance.
 *
 * <p>Unlike real Forge, this shim deliberately does <em>not</em> implement
 * {@code net.minecraftforge.forgespi.language.IModInfo}: that interface pulls in Maven
 * {@code ArtifactVersion}, {@code IConfigurable} and {@code ForgeFeature.Bound} types that are not
 * on the shim compilation class path. The commonly queried metadata fields are exposed as plain
 * getters instead. Extension points, display tests and configs are recorded on the container; the
 * per-stage parallel dispatch and config-handler wiring of real Forge are not modelled here.</p>
 */
public class ModContainer {

    private final String modId;
    private IEventBus eventBus;
    private Object mod;
    private String displayName;
    private String versionString = "1.0.0";
    private String description = "";
    private ModLoadingStage stage = ModLoadingStage.CONSTRUCT;

    private final Map<Class<? extends IExtensionPoint<?>>, Supplier<?>> extensionPoints =
            new ConcurrentHashMap<>();
    private final List<ModConfig> configs = new ArrayList<>();

    public ModContainer(String modId, IEventBus eventBus) {
        this.modId = modId;
        this.eventBus = eventBus;
    }

    public String getModId() {
        return modId;
    }

    public String getNamespace() {
        return modId;
    }

    public String getDisplayName() {
        return displayName == null || displayName.isEmpty() ? modId : displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getVersionString() {
        return versionString;
    }

    public void setVersionString(String versionString) {
        if (versionString != null && !versionString.isEmpty()) {
            this.versionString = versionString;
        }
    }

    public String getDescription() {
        return description == null ? "" : description;
    }

    public void setDescription(String description) {
        this.description = description == null ? "" : description;
    }

    /**
     * Shim placeholder for the owning mod metadata. Real Forge returns an {@code IModInfo} here;
     * the type is not modelled in this shim, so callers must null-check.
     */
    public Object getModInfo() {
        return null;
    }

    /** Shim placeholder for the owning file info (real Forge returns {@code IModFileInfo}); null. */
    public Object getOwningFile() {
        return null;
    }

    public IEventBus getEventBus() {
        return eventBus;
    }

    public void setEventBus(IEventBus eventBus) {
        this.eventBus = eventBus;
    }

    public Object getMod() {
        return mod;
    }

    public void setMod(Object mod) {
        this.mod = mod;
    }

    /** Best-effort loading stage of this container (real Forge tracks it through each transition). */
    public ModLoadingStage getCurrentState() {
        return stage;
    }

    public void setCurrentState(ModLoadingStage stage) {
        if (stage != null) {
            this.stage = stage;
        }
    }

    /**
     * Registers an extension point on this container (Forge 1.21.1 shape). Stored for later lookup
     * via {@link #getCustomExtension(Class)}; extension points beyond display tests are not acted
     * on by the loader yet.
     */
    public <T extends Record & IExtensionPoint<T>> void registerExtensionPoint(
            Class<? extends IExtensionPoint<T>> extensionPointClass, Supplier<T> extensionSupplier) {
        if (extensionPointClass != null && extensionSupplier != null) {
            extensionPoints.put(extensionPointClass, extensionSupplier);
        }
    }

    @SuppressWarnings("unchecked")
    public <T extends Record> Optional<T> getCustomExtension(Class<? extends IExtensionPoint<T>> type) {
        Supplier<?> supplier = extensionPoints.get(type);
        if (supplier == null) {
            return Optional.empty();
        }
        Object resolved = supplier.get();
        if (resolved != null) {
            extensionPoints.put((Class<? extends IExtensionPoint<?>>) type, () -> resolved);
        }
        return resolved != null && type.isInstance(resolved) ? Optional.of((T) resolved)
                : Optional.empty();
    }

    public void registerDisplayTest(IExtensionPoint.DisplayTest displayTest) {
        if (displayTest != null) {
            extensionPoints.put(IExtensionPoint.DisplayTest.class, () -> displayTest);
        }
    }

    public void registerDisplayTest(Supplier<IExtensionPoint.DisplayTest> displayTest) {
        if (displayTest != null) {
            extensionPoints.put(IExtensionPoint.DisplayTest.class, displayTest);
        }
    }

    public void registerDisplayTest(String version, BiPredicate<String, Boolean> remoteVersionTest) {
        registerDisplayTest(new IExtensionPoint.DisplayTest(version, remoteVersionTest));
    }

    public void registerDisplayTest(Supplier<String> suppliedVersion,
                                    BiPredicate<String, Boolean> remoteVersionTest) {
        registerDisplayTest(new IExtensionPoint.DisplayTest(suppliedVersion, remoteVersionTest));
    }

    /** Records a config on this container (real Forge also attaches a config handler). */
    public void addConfig(ModConfig config) {
        if (config != null && !configs.contains(config)) {
            configs.add(config);
        }
    }

    public List<ModConfig> getConfigs() {
        return new ArrayList<>(configs);
    }

    /**
     * Dispatches a config lifecycle event to this container's config handler. The shim records
     * configs but does not keep a registered handler; this method is kept for API parity.
     */
    public void dispatchConfigEvent(IConfigEvent event) {
        // No-op: config handler consumer is not wired in this lane.
    }

    /** Real Forge matches a container against its constructed mod instance. */
    public boolean matches(Object other) {
        return mod != null && mod.equals(other);
    }
}
