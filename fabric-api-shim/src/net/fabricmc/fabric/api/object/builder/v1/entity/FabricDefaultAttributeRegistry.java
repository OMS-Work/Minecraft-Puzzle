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
