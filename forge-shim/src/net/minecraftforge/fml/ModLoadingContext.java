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
package net.minecraftforge.fml;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Supplier;
import net.minecraftforge.fml.config.IConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.impl.ForgeConfigRegistry;

/** Minimal Forge ModLoadingContext: tracks the container being constructed on this thread. */
public class ModLoadingContext {

    private static final ThreadLocal<ModContainer> ACTIVE = new ThreadLocal<>();
    private static final List<String> REGISTERED_CONFIGS = new ArrayList<>();

    private final ModContainer container;

    public ModLoadingContext(ModContainer container) {
        this.container = container;
    }

    public static ModLoadingContext get() {
        ModContainer active = ACTIVE.get();
        return new ModLoadingContext(active);
    }

    public static void setActiveContainer(ModContainer container) {
        if (container == null) {
            ACTIVE.remove();
        } else {
            ACTIVE.set(container);
        }
    }

    public ModContainer getContainer() {
        return container;
    }

    public ModContainer getActiveContainer() {
        return container;
    }

    public String getActiveNamespace() {
        return container == null ? "minecraft" : container.getModId();
    }

    /**
     * Registers a Forge config spec for the active mod. The spec is recorded in
     * {@link ForgeConfigRegistry} and loaded from {@code config/<modid>-<type>.toml} right before
     * {@code FMLCommonSetupEvent}.
     */
    public void registerConfig(ModConfig.Type type, IConfigSpec<?> spec) {
        registerConfig(type, spec, null);
    }

    public void registerConfig(ModConfig.Type type, IConfigSpec<?> spec, String fileName) {
        String owner = getActiveNamespace();
        ModConfig.Type effectiveType = type == null ? ModConfig.Type.COMMON : type;
        String name = fileName == null || fileName.isBlank()
                ? owner + "-" + effectiveType.extension() + ".toml"
                : fileName;
        synchronized (REGISTERED_CONFIGS) {
            REGISTERED_CONFIGS.add(owner + ":" + type + ":" + name);
        }
        ForgeConfigRegistry.register(owner, effectiveType, spec, name);
        if (Boolean.getBoolean("puzzle.debug.events") || Boolean.getBoolean("puzzle.debug.forge")) {
            System.out.println("[Puzzle] accepted Forge config " + name + " (" + type + ") for " + owner);
        }
    }

    public static List<String> registeredConfigs() {
        synchronized (REGISTERED_CONFIGS) {
            return new ArrayList<>(REGISTERED_CONFIGS);
        }
    }

    /**
     * Forge 1.21.1 extension point registration ({@code <T extends Record & IExtensionPoint<T>>}).
     * Delegated to the active container; extension points beyond display tests are not acted on
     * by the loader yet.
     */
    public <T extends Record & IExtensionPoint<T>> void registerExtensionPoint(
            Class<? extends IExtensionPoint<T>> extensionPointClass,
            Supplier<T> extensionSupplier) {
        if (container != null) {
            container.registerExtensionPoint(extensionPointClass, extensionSupplier);
        }
    }

    public void registerDisplayTest(IExtensionPoint.DisplayTest displayTest) {
        if (container != null) {
            container.registerDisplayTest(displayTest);
        }
    }

    public void registerDisplayTest(Supplier<IExtensionPoint.DisplayTest> displayTest) {
        if (container != null) {
            container.registerDisplayTest(displayTest);
        }
    }

    public void registerDisplayTest(String version, BiPredicate<String, Boolean> remoteVersionTest) {
        if (container != null) {
            container.registerDisplayTest(version, remoteVersionTest);
        }
    }

    public void registerDisplayTest(Supplier<String> suppliedVersion, BiPredicate<String, Boolean> remoteVersionTest) {
        if (container != null) {
            container.registerDisplayTest(suppliedVersion, remoteVersionTest);
        }
    }

    @SuppressWarnings("unchecked")
    public <T> T extension() {
        return container == null ? null : (T) container.getCustomExtension(IExtensionPoint.DisplayTest.class)
                .orElse(null);
    }
}
