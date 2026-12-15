/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.event;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/**
 * Factories registered through {@link RegisterClientTooltipComponentFactoriesEvent}. The vanilla
 * {@code ClientTooltipComponent.create(TooltipComponent)} method is patched to ask this class
 * first, so custom tooltip components render instead of throwing.
 */
public final class ClientTooltipFactories {
    private static final Map<Class<?>, Function<?, ClientTooltipComponent>> FACTORIES = new ConcurrentHashMap<>();

    private ClientTooltipFactories() {
    }

    public static <T> void register(Class<T> type, Function<T, ClientTooltipComponent> factory) {
        FACTORIES.put(type, factory);
    }

    public static int size() {
        return FACTORIES.size();
    }

    /** Called from the patched vanilla method; returns null when no factory matches. */
    @SuppressWarnings("unchecked")
    public static ClientTooltipComponent create(TooltipComponent component) {
        if (component == null || FACTORIES.isEmpty()) {
            return null;
        }
        try {
            Class<?> cls = component.getClass();
            for (int depth = 0; depth < 8 && cls != null && cls != Object.class; depth++) {
                Function<Object, ClientTooltipComponent> factory =
                        (Function<Object, ClientTooltipComponent>) FACTORIES.get(cls);
                if (factory != null) {
                    return factory.apply(component);
                }
                for (Class<?> itf : cls.getInterfaces()) {
                    Function<Object, ClientTooltipComponent> viaInterface =
                            (Function<Object, ClientTooltipComponent>) FACTORIES.get(itf);
                    if (viaInterface != null) {
                        return viaInterface.apply(component);
                    }
                }
                cls = cls.getSuperclass();
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] tooltip factory failed: " + failure);
        }
        return null;
    }
}
