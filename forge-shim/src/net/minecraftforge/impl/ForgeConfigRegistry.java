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
package net.minecraftforge.impl;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.config.IConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Runtime registry for Forge {@code ForgeConfigSpec}s.
 *
 * <p>{@code ModLoadingContext.registerConfig} records every spec here. Before
 * {@code FMLCommonSetupEvent} the lifecycle driver calls {@link #loadAll()} (or {@link #loadFor}
 * for mods constructed late, e.g. client-only mods built during {@code Minecraft.<init>}): each
 * config is loaded from {@code config/<fileName>} through NightConfig, corrected/validated by the
 * spec, attached to the spec via {@code acceptConfig}, saved back to disk, and finally announced
 * with a {@link ModConfigEvent.Loading} on the owning mod's event bus.</p>
 */
public final class ForgeConfigRegistry {

    private static final class Entry {
        final String modId;
        final ModConfig.Type type;
        final IConfigSpec<?> spec;
        final String fileName;
        final ModConfig modConfig;
        boolean loaded;
        /** Whether the entry was actually loaded on this side (false when skipped by side isolation). */
        boolean active;

        Entry(String modId, ModConfig.Type type, IConfigSpec<?> spec, String fileName) {
            this.modId = modId;
            this.type = type;
            this.spec = spec;
            this.fileName = fileName;
            this.modConfig = new ModConfig(type, modId, fileName);
        }
    }

    private static final Map<String, List<Entry>> BY_MOD = new LinkedHashMap<>();
    private static boolean lifecycleReached;

    private ForgeConfigRegistry() {
    }

    /** Records a config registration; loads it immediately if the lifecycle already ran. */
    public static synchronized void register(String modId, ModConfig.Type type,
                                             IConfigSpec<?> spec, String fileName) {
        if (spec == null) {
            return;
        }
        if (modId == null || modId.isBlank()) {
            modId = "minecraft";
        }
        if (type == null) {
            type = ModConfig.Type.COMMON;
        }
        String extension = type.extension();
        String name = fileName == null || fileName.isBlank()
                ? modId + "-" + extension + ".toml"
                : fileName;
        if (!name.toLowerCase(Locale.ROOT).endsWith(".toml")) {
            name = name + ".toml";
        }
        List<Entry> entries = BY_MOD.computeIfAbsent(modId, k -> new ArrayList<>());
        for (Entry existing : entries) {
            if (existing.type == type && existing.fileName.equals(name)) {
                return;
            }
        }
        Entry entry = new Entry(modId, type, spec, name);
        entries.add(entry);
        if (Boolean.getBoolean("puzzle.debug.events") || Boolean.getBoolean("puzzle.debug.forge")) {
            System.out.println("[Puzzle] registered Forge config " + name + " (" + type + ") for " + modId);
        }
        if (lifecycleReached) {
            loadEntry(entry);
        }
    }

    /** Loads every registered config (called once before FMLCommonSetupEvent). */
    public static synchronized void loadAll() {
        lifecycleReached = true;
        for (List<Entry> entries : BY_MOD.values()) {
            for (Entry entry : entries) {
                loadEntry(entry);
            }
        }
    }

    /** Loads any not-yet-loaded configs registered by {@code container}'s mod (late containers). */
    public static synchronized void loadFor(ModContainer container) {
        if (container == null) {
            return;
        }
        List<Entry> entries = BY_MOD.get(container.getModId());
        if (entries == null) {
            return;
        }
        for (Entry entry : entries) {
            loadEntry(entry);
        }
    }

    /**
     * Re-reads an already-loaded config from disk and announces a {@link ModConfigEvent.Reloading}
     * on its owning mod bus. Returns {@code false} when the mod/type is unknown or the entry was
     * skipped by side isolation (nothing to reload).
     */
    public static synchronized boolean reloadRegistered(String modId, ModConfig.Type type) {
        List<Entry> entries = BY_MOD.get(modId);
        if (entries == null) {
            return false;
        }
        for (Entry entry : entries) {
            if (entry.type != type) {
                continue;
            }
            if (!entry.active) {
                return false;
            }
            applyEntry(entry);
            postEvent(entry, true);
            return true;
        }
        return false;
    }

    /**
     * Human-readable snapshot of the configs a mod actually loaded on this side, as
     * {@code <TYPE>:<fileName>} entries (used by probes / self-tests to assert side isolation).
     */
    public static synchronized List<String> loadedConfigs(String modId) {
        List<String> out = new ArrayList<>();
        List<Entry> entries = BY_MOD.get(modId);
        if (entries == null) {
            return out;
        }
        for (Entry entry : entries) {
            if (entry.active) {
                out.add(entry.type + ":" + entry.fileName);
            }
        }
        return out;
    }

    private static boolean loadEntry(Entry entry) {
        if (entry.loaded) {
            return entry.active;
        }
        entry.loaded = true;
        String side = System.getProperty("puzzle.side", "server");
        boolean clientSide = "client".equals(side);
        // Forge never loads CLIENT configs on a dedicated server; SERVER configs belong to the
        // server side and are not loaded on the client (ADR-0009 阶段 G 遗留 2 / 档位隔离).
        boolean skipped = (entry.type == ModConfig.Type.CLIENT && !clientSide)
                || (entry.type == ModConfig.Type.SERVER && clientSide);
        if (skipped) {
            System.out.println("[Puzzle] config " + entry.fileName + " (" + entry.type
                    + ") skipped on " + side);
            return false;
        }
        entry.active = true;
        int corrections = applyEntry(entry);
        System.out.println("[Puzzle] loaded Forge config " + entry.fileName + " for " + entry.modId
                + " (" + entry.type + ", corrections=" + corrections + ")");
        postEvent(entry, false);
        return true;
    }

    private static int applyEntry(Entry entry) {
        Path file = FMLPaths.CONFIGDIR.get().resolve(entry.fileName);
        CommentedFileConfig fileConfig = null;
        CommentedConfig config;
        try {
            Files.createDirectories(file.getParent());
            fileConfig = CommentedFileConfig.builder(file).preserveInsertionOrder().sync().build();
            if (Files.exists(file)) {
                fileConfig.load();
            }
            config = fileConfig;
        } catch (Throwable failure) {
            System.err.println("[Puzzle] failed to read Forge config " + file + ": " + failure);
            config = CommentedConfig.inMemory();
            fileConfig = null;
        }
        int corrections = 0;
        try {
            corrections = entry.spec.correct(config);
            entry.spec.acceptConfig(config);
            entry.spec.afterReload();
        } catch (Throwable failure) {
            System.err.println("[Puzzle] failed to apply Forge config " + entry.fileName
                    + " for " + entry.modId + ": " + failure);
            try {
                entry.spec.acceptConfig(config);
                entry.spec.afterReload();
            } catch (Throwable ignored) {
            }
        }
        if (fileConfig != null) {
            try {
                fileConfig.save();
            } catch (Throwable failure) {
                System.err.println("[Puzzle] failed to save Forge config " + file + ": " + failure);
            }
        }
        return corrections;
    }

    private static void postEvent(Entry entry, boolean reloading) {
        IEventBus bus = null;
        ModContainer container = null;
        try {
            container = ModList.get().getModContainerById(entry.modId).orElse(null);
            bus = container == null ? null : container.getEventBus();
        } catch (Throwable ignored) {
        }
        if (container != null) {
            container.addConfig(entry.modConfig);
        }
        if (bus == null) {
            return;
        }
        try {
            if (reloading) {
                bus.post(new ModConfigEvent.Reloading(entry.modConfig));
            } else {
                bus.post(new ModConfigEvent.Loading(entry.modConfig));
            }
        } catch (Throwable failure) {
            System.err.println("[Puzzle] ModConfigEvent." + (reloading ? "Reloading" : "Loading")
                    + " failed for " + entry.modId + ": " + failure);
        }
    }
}
