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
