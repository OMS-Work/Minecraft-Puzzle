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

import net.minecraft.core.IdMap;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** NeoForge keeps entity data serializers in its own registry ({@code neoforge:entity_data_serializers}), while vanilla's {@code SynchedEntityData} looks ids up in a private {@link IdMap}. */
public final class PuzzleEntityDataSerializers {

    private static final int OFFSET = 1000;
    private static IdMap<EntityDataSerializer<?>> vanillaRegistry;

    private PuzzleEntityDataSerializers() {
    }

    @SuppressWarnings("unchecked")
    private static IdMap<EntityDataSerializer<?>> vanilla() {
        if (vanillaRegistry == null) {
            try {
                Class<?> holders = Class.forName("net.minecraft.network.syncher.EntityDataSerializers");
                for (java.lang.reflect.Field field : holders.getDeclaredFields()) {
                    if (IdMap.class.isAssignableFrom(field.getType())) {
                        field.setAccessible(true);
                        vanillaRegistry = (IdMap<EntityDataSerializer<?>>) field.get(null);
                        break;
                    }
                }
            } catch (Throwable ignored) {
                // Vanilla lookup stays unavailable; only modded ids are served in that case.
            }
        }
        return vanillaRegistry;
    }

    public static int serializedId(EntityDataSerializer<?> serializer) {
        IdMap<EntityDataSerializer<?>> vanilla = vanilla();
        if (vanilla != null) {
            int id = vanilla.getId(serializer);
            if (id >= 0) {
                return id;
            }
        }
        int id = NeoForgeRegistries.ENTITY_DATA_SERIALIZERS.getId(serializer);
        return id < 0 ? -1 : OFFSET + id;
    }

    public static EntityDataSerializer<?> byId(int id) {
        if (id >= OFFSET) {
            return (EntityDataSerializer<?>) NeoForgeRegistries.ENTITY_DATA_SERIALIZERS.byId(id - OFFSET);
        }
        IdMap<EntityDataSerializer<?>> vanilla = vanilla();
        return vanilla == null ? null : vanilla.byId(id);
    }
}
