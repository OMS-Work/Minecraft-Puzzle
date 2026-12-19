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
