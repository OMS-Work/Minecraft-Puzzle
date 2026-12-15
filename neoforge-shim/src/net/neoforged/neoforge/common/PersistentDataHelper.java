/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

/** NeoForge's per-entity persistent data tag, which vanilla entities do not have. */
public final class PersistentDataHelper {
    private static final Map<Entity, CompoundTag> TAGS = new WeakHashMap<>();

    private PersistentDataHelper() {
    }

    public static CompoundTag get(Entity entity) {
        return TAGS.computeIfAbsent(entity, ignored -> new CompoundTag());
    }

    public static void set(Entity entity, CompoundTag tag) {
        TAGS.put(entity, tag);
    }
}
