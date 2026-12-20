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
import dev.puzzle.platform.forge.family.config.ConfigSyncMessage;
import dev.puzzle.platform.forge.family.config.ConfigSyncService;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.config.IConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraft.server.level.ServerPlayer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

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

    /** Keys ({@code modId/type/fileName}) whose synced snapshot has already been applied once. */
    private static final Set<String> SYNC_APPLIED = new LinkedHashSet<>();

    static {
        // Plug the receive-side applicator onto the family config-sync channel: an inbound synced
        // snapshot is applied to the matching local spec and announced with a config event.
        ConfigSyncService.setApplicator((message, context) -> applySyncMessage(message));
        ConfigSyncService.registerMessages();
    }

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

    // ------------------------------------------------------------------ SERVER -> CLIENT sync

    /**
     * Exports the active SERVER configs on this side as neutral sync messages (Forge semantics: the
     * dedicated server pushes its SERVER spec values to joining clients). Only loaded/active entries
     * are exported; skipped side-isolated entries are omitted.
     */
    public static synchronized List<ConfigSyncMessage> exportServerSyncMessages() {
        List<ConfigSyncMessage> out = new ArrayList<>();
        for (List<Entry> entries : BY_MOD.values()) {
            for (Entry entry : entries) {
                if (!entry.active || entry.type != ModConfig.Type.SERVER) {
                    continue;
                }
                Map<String, String> snapshot = ConfigSyncMessage.newSnapshot();
                if (entry.spec instanceof ForgeConfigSpec spec) {
                    for (ForgeConfigSpec.ConfigValue<?> value : spec.values()) {
                        Object raw = value.get();
                        snapshot.put(String.join(".", value.getPath()),
                                raw == null ? "" : String.valueOf(raw));
                    }
                }
                out.add(new ConfigSyncMessage(entry.modId, entry.type.name(), entry.fileName, snapshot));
            }
        }
        return out;
    }

    /**
     * Applies an inbound synced snapshot to the matching local spec (client side). The snapshot is
     * attached in memory only — it is not written to disk, mirroring real Forge SERVER config sync.
     * A first application announces {@link ModConfigEvent.Loading}; later applications announce
     * {@link ModConfigEvent.Reloading}.
     *
     * @return {@code true} when an entry matched and the snapshot was applied; {@code false} when
     *         no matching mod/type/file is registered locally.
     */
    public static synchronized boolean applySyncMessage(ConfigSyncMessage message) {
        if (message == null) {
            return false;
        }
        ModConfig.Type type;
        try {
            type = ModConfig.Type.valueOf(message.type());
        } catch (IllegalArgumentException unknownType) {
            return false;
        }
        Entry target = null;
        List<Entry> entries = BY_MOD.get(message.modId());
        if (entries != null) {
            for (Entry entry : entries) {
                if (entry.type == type && entry.fileName.equals(message.fileName())) {
                    target = entry;
                    break;
                }
            }
        }
        if (target == null) {
            return false;
        }

        CommentedConfig config = CommentedConfig.inMemory();
        Map<String, String> snapshot = message.snapshot();
        if (target.spec instanceof ForgeConfigSpec spec) {
            for (ForgeConfigSpec.ConfigValue<?> value : spec.values()) {
                String key = String.join(".", value.getPath());
                if (!snapshot.containsKey(key)) {
                    continue;
                }
                config.set(value.getPath(), coerce(value, snapshot.get(key)));
            }
        }
        int corrections = target.spec.correct(config);
        target.spec.acceptConfig(config);
        target.spec.afterReload();
        target.active = true;

        String syncKey = message.modId() + "/" + message.type() + "/" + message.fileName();
        boolean reloading = !SYNC_APPLIED.add(syncKey);
        System.out.println("[Puzzle] applied synced Forge config " + message.fileName() + " for "
                + message.modId() + " (" + message.type() + ", corrections=" + corrections + ")");
        postEvent(target, reloading);
        return true;
    }

    /**
     * Login trigger: export this side's active SERVER configs and broadcast them to the joining
     * player over the family S2C channel. Per-player routing over the live Minecraft connection is
     * still a documented gap; here the family transport degrades to the loopback queue.
     */
    public static void syncServerConfigsToPlayer(ServerPlayer player) {
        List<ConfigSyncMessage> messages = exportServerSyncMessages();
        ConfigSyncService.broadcastServerSync(messages);
    }

    /** Coerce a synced string value to the spec value's default type (falls back to the default). */
    private static Object coerce(ForgeConfigSpec.ConfigValue<?> value, String text) {
        Object def = value.getDefault();
        String trimmed = text == null ? "" : text.trim();
        try {
            if (def instanceof Boolean) {
                return Boolean.parseBoolean(trimmed);
            }
            if (def instanceof Integer) {
                return trimmed.isEmpty() ? def : Integer.parseInt(trimmed);
            }
            if (def instanceof Long) {
                return trimmed.isEmpty() ? def : Long.parseLong(trimmed);
            }
            if (def instanceof Double) {
                return trimmed.isEmpty() ? def : Double.parseDouble(trimmed);
            }
            if (def instanceof Float) {
                return trimmed.isEmpty() ? def : Float.parseFloat(trimmed);
            }
        } catch (NumberFormatException invalid) {
            return def;
        }
        return trimmed;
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
