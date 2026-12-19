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
package net.neoforged.neoforge.client.event;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/** Factories registered through {@link RegisterClientTooltipComponentFactoriesEvent}. */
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
