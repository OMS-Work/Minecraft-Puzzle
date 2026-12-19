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
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Entity attribute registration event. */
public class EntityAttributeCreationEvent extends Event implements IModBusEvent {

    private static boolean logged;

    public void put(EntityType<?> type, AttributeSupplier supplier) {
        if (type == null || supplier == null) {
            return;
        }
        try {
            Field suppliers = DefaultAttributes.class.getDeclaredField("SUPPLIERS");
            suppliers.setAccessible(true);
            Object map = suppliers.get(null);
            if (map instanceof Map raw) {
                raw.put(type, supplier);
            }
        } catch (ReflectiveOperationException failure) {
            if (!logged) {
                logged = true;
                System.out.println("[Puzzle] entity attribute registration unavailable: " + failure);
            }
            return;
        }
        if (Boolean.getBoolean("puzzle.debug.entityprobe")) {
            System.out.println("[Puzzle] entity attribute supplier registered: " + type);
        }
    }
}
