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
package net.fabricmc.fabric.api.object.builder.v1.entity;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;

/** Fabric API entity attribute registration. Vanilla's {@code DefaultAttributes.SUPPLIERS} table is made mutable by {@code DefaultAttributesCompat}, so entries are written there directly. */
public final class FabricDefaultAttributeRegistry {

    private FabricDefaultAttributeRegistry() {
    }

    public static void register(EntityType<? extends LivingEntity> type, AttributeSupplier supplier) {
        put(type, supplier);
    }

    public static void register(EntityType<? extends LivingEntity> type, AttributeSupplier.Builder builder) {
        if (type == null || builder == null) {
            return;
        }
        put(type, builder.build());
    }

    public static void register(EntityType<? extends LivingEntity> type,
            Supplier<AttributeSupplier.Builder> builder) {
        if (type == null || builder == null) {
            return;
        }
        AttributeSupplier.Builder built = builder.get();
        if (built != null) {
            put(type, built.build());
        }
    }

    public static boolean hasRegistration(EntityType<? extends LivingEntity> type) {
        return type != null && lookup(type) != null;
    }

    private static AttributeSupplier lookup(EntityType<?> type) {
        try {
            Field field = DefaultAttributes.class.getDeclaredField("SUPPLIERS");
            field.setAccessible(true);
            Object map = field.get(null);
            if (map instanceof Map raw) {
                Object supplier = raw.get(type);
                if (supplier instanceof AttributeSupplier attributes) {
                    return attributes;
                }
            }
        } catch (ReflectiveOperationException ignored) {
            // Fall through: no registration known.
        }
        return null;
    }

    private static void put(EntityType<?> type, AttributeSupplier supplier) {
        if (type == null || supplier == null) {
            return;
        }
        try {
            Field field = DefaultAttributes.class.getDeclaredField("SUPPLIERS");
            field.setAccessible(true);
            Object map = field.get(null);
            if (map instanceof Map raw) {
                raw.put(type, supplier);
                return;
            }
        } catch (ReflectiveOperationException ignored) {
            // Fall through to the warning below.
        }
        System.out.println("[Puzzle] FabricDefaultAttributeRegistry: unable to register attributes for " + type);
    }
}
