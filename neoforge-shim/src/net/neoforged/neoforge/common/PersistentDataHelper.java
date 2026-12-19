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
