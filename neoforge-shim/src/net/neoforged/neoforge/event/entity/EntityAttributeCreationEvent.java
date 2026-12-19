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
