/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity;

import java.lang.reflect.Field;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/**
 * Entity attribute registration event. NeoForge lets mods supply the default {@link AttributeSupplier}
 * of their own entity types here; the vanilla {@link DefaultAttributes} cache is what {@code LivingEntity}
 * actually reads, so the entry has to be forwarded into it (the vanilla map is mutable thanks to
 * {@code DefaultAttributesCompat}).
 */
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
