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
package net.neoforged.neoforge.event.entity;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Entity attribute modification event. */
public class EntityAttributeModificationEvent extends Event implements IModBusEvent {

    private static final List<Object[]> ADDITIONS = new ArrayList<>();

    public void add(EntityType<?> type, Object attribute, Object modifier) {
        if (type == null || !(attribute instanceof Holder)) {
            return;
        }
        double value = modifier instanceof Number number ? number.doubleValue() : 0.0;
        ADDITIONS.add(new Object[] {type, attribute, value});
    }

    public void add(EntityType<?> type, Holder<Attribute> attribute, double value) {
        if (type == null || attribute == null) {
            return;
        }
        ADDITIONS.add(new Object[] {type, attribute, value});
    }

    public void add(EntityType<?> type, Holder<Attribute> attribute) {
        if (type == null || attribute == null) {
            return;
        }
        double value = 0.0;
        try {
            value = attribute.value().getDefaultValue();
        } catch (Throwable ignored) {
            // attribute has no accessible default; keep 0.0
        }
        ADDITIONS.add(new Object[] {type, attribute, value});
    }

    @SuppressWarnings("unchecked")
    public List<EntityType<?>> getTypes() {
        List<EntityType<?>> types = new ArrayList<>();
        try {
            Field field = DefaultAttributes.class.getDeclaredField("SUPPLIERS");
            field.setAccessible(true);
            Map<?, ?> suppliers = (Map<?, ?>) field.get(null);
            for (Object key : suppliers.keySet()) {
                if (key instanceof EntityType<?> type) {
                    types.add(type);
                }
            }
        } catch (ReflectiveOperationException failure) {
            System.out.println("[Puzzle] entity attribute types unavailable: " + failure);
        }
        return types;
    }

    public static void addForAll(Holder<Attribute> attribute, double value) {
        if (attribute == null) {
            return;
        }
        for (EntityType<?> type : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE) {
            ADDITIONS.add(new Object[] {type, attribute, value});
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void applyAll() {
        if (ADDITIONS.isEmpty()) {
            return;
        }
        try {
            Field field = DefaultAttributes.class.getDeclaredField("SUPPLIERS");
            field.setAccessible(true);
            Map map = (Map) field.get(null);
            for (Object[] addition : ADDITIONS) {
                EntityType<?> type = (EntityType<?>) addition[0];
                Holder<Attribute> attribute = (Holder<Attribute>) addition[1];
                double value = (Double) addition[2];
                AttributeSupplier existing = (AttributeSupplier) map.get(type);
                if (existing == null) {
                    continue;
                }
                map.put(type, extend(existing, attribute, value));
            }
            System.out.println("[Puzzle] entity attribute modifications applied: " + ADDITIONS.size());
        } catch (ReflectiveOperationException failure) {
            System.out.println("[Puzzle] entity attribute modification unavailable: " + failure);
        } finally {
            ADDITIONS.clear();
        }
    }

    @SuppressWarnings("unchecked")
    private static AttributeSupplier extend(AttributeSupplier existing, Holder<Attribute> attribute,
                                            double value) {
        AttributeSupplier.Builder builder = AttributeSupplier.builder();
        try {
            Field field = AttributeSupplier.class.getDeclaredField("instances");
            field.setAccessible(true);
            Map<Holder<Attribute>, AttributeInstance> instances =
                    (Map<Holder<Attribute>, AttributeInstance>) field.get(existing);
            for (Map.Entry<Holder<Attribute>, AttributeInstance> entry : instances.entrySet()) {
                builder.add(entry.getKey(), entry.getValue().getBaseValue());
            }
        } catch (ReflectiveOperationException failure) {
            System.out.println("[Puzzle] cannot copy attribute supplier: " + failure);
        }
        builder.add(attribute, value);
        return builder.build();
    }
}
