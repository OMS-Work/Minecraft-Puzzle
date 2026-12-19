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
package dev.puzzle.compat;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Registry-backed holder lookup for {@code Block.builtInRegistryHolder()}. This sits on a hot path ({@code BlockStateBase.is}, used by entity movement and worldgen). */
public final class BlockHolderBridge {

    private static final Map<Class<?>, Field> FIELD_CACHE = new ConcurrentHashMap<>();
    private static final Set<Class<?>> FIELD_MISSES = ConcurrentHashMap.newKeySet();

    private static final java.util.concurrent.atomic.AtomicBoolean DEBUG =
            new java.util.concurrent.atomic.AtomicBoolean(Boolean.getBoolean("puzzle.debug.blockholder"));
    private static final Map<ClassLoader, Object> REGISTRIES = new ConcurrentHashMap<>();
    private static volatile Field byValueField;

    private BlockHolderBridge() {
    }

    @SuppressWarnings("unchecked")
    public static Object holder(Object block) {
        try {
            Object registry = registry(block.getClass().getClassLoader());
            Map<?, ?> values = byValue(registry);
            if (values != null) {
                Object holder = values.get(block);
                if (holder != null) {
                    return holder;
                }
            }
            Field holderField = field(block.getClass(), "builtInRegistryHolder");
            if (holderField == null) {
                return null;
            }
            Object holder = holderField.get(block);
            if (holder != null) {
                try {
                    holder.getClass().getMethod("key").invoke(holder);
                } catch (java.lang.reflect.InvocationTargetException unbound) {
                    Optional<?> key = (Optional<?>) registry.getClass()
                            .getMethod("getResourceKey", Object.class).invoke(registry, block);
                    if (key.isPresent()) {
                        var bindKey = holder.getClass().getDeclaredMethod("bindKey",
                                Class.forName("net.minecraft.resources.ResourceKey", false,
                                        block.getClass().getClassLoader()));
                        bindKey.setAccessible(true);
                        bindKey.invoke(holder, key.get());
                    }
                }
            }
            if (holder == null && DEBUG.compareAndSet(true, false)) {
                new IllegalStateException("block holder unavailable: " + block).printStackTrace(System.out);
            }
            return holder;
        } catch (Throwable failure) {
            if (DEBUG.compareAndSet(true, false)) {
                failure.printStackTrace(System.out);
            }
            return null;
        }
    }

    private static Object registry(ClassLoader loader) throws ReflectiveOperationException {
        ClassLoader key = loader == null ? BlockHolderBridge.class.getClassLoader() : loader;
        Object cached = REGISTRIES.get(key);
        if (cached != null) {
            return cached;
        }
        Class<?> registries = Class.forName("net.minecraft.core.registries.BuiltInRegistries", false, key);
        Object registry = registries.getField("BLOCK").get(null);
        if (registry != null) {
            REGISTRIES.put(key, registry);
        }
        return registry;
    }

    private static Map<?, ?> byValue(Object registry) {
        try {
            Field field = byValueField;
            if (field == null) {
                field = field(registry.getClass(), "byValue");
                if (field == null) {
                    return null;
                }
                byValueField = field;
            }
            return (Map<?, ?>) field.get(registry);
        } catch (Throwable failure) {
            return null;
        }
    }

    private static Field field(Class<?> type, String name) {
        Field cached = FIELD_CACHE.get(type);
        if (cached != null) {
            return cached;
        }
        if (FIELD_MISSES.contains(type)) {
            return null;
        }
        Class<?> current = type;
        while (current != null) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                FIELD_CACHE.put(type, field);
                return field;
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        FIELD_MISSES.add(type);
        return null;
    }
}
