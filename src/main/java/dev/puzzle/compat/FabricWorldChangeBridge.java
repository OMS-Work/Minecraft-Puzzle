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

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/** Runtime side of {@link FabricWorldChangeCompat}. */
public final class FabricWorldChangeBridge {

    private static final Map<Object, Object> ORIGINS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile boolean warned;
    private static volatile Method afterPlayer;
    private static volatile Method afterEntity;

    private static final Method NONE = sentinel();

    private static Method sentinel() {
        try {
            return Object.class.getMethod("hashCode");
        } catch (NoSuchMethodException impossible) {
            throw new ExceptionInInitializerError(impossible);
        }
    }

    private static final ClassValue<Method> LEVEL_METHOD = new ClassValue<>() {
        @Override
        protected Method computeValue(Class<?> type) {
            try {
                return type.getMethod("level");
            } catch (Throwable ignored) {
                return NONE;
            }
        }
    };

    private FabricWorldChangeBridge() {
    }

    public static void beforePlayerChange(Object player) {
        storeOrigin(player);
    }

    public static void beforeEntityChange(Object entity) {
        storeOrigin(entity);
    }

    public static void afterPlayerChange(Object player) {
        Object origin = ORIGINS.remove(player);
        if (origin == null || player == null) {
            return;
        }
        Object destination = levelOf(player);
        if (destination == null || destination == origin) {
            return;
        }
        try {
            Method method = afterPlayer;
            if (method == null) {
                method = afterPlayer = resolve("afterPlayerChange");
            }
            method.invoke(null, player, origin, destination);
        } catch (Throwable failure) {
            warn(failure);
        }
    }

    public static void afterEntityChange(Object newEntity, Object original) {
        Object origin = ORIGINS.remove(original);
        if (origin == null || newEntity == null) {
            return;
        }
        Object destination = levelOf(newEntity);
        if (destination == null || destination == origin) {
            return;
        }
        try {
            Method method = afterEntity;
            if (method == null) {
                method = afterEntity = resolve("afterEntityChange");
            }
            method.invoke(null, original, newEntity, origin, destination);
        } catch (Throwable failure) {
            warn(failure);
        }
    }

    private static void storeOrigin(Object entity) {
        if (entity == null) {
            return;
        }
        Object level = levelOf(entity);
        if (level != null) {
            ORIGINS.put(entity, level);
        }
    }

    private static Object levelOf(Object entity) {
        if (entity == null) {
            return null;
        }
        try {
            Method method = LEVEL_METHOD.get(entity.getClass());
            if (method == NONE) {
                return null;
            }
            Object level = method.invoke(entity);
            if (level != null && level.getClass().getName().equals("net.minecraft.server.level.ServerLevel")) {
                return level;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Method resolve(String name) throws Exception {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        if (loader == null) {
            loader = FabricWorldChangeBridge.class.getClassLoader();
        }
        Class<?> hooks = Class.forName("net.fabricmc.fabric.impl.entity.FabricEntityWorldChangeHooks",
                true, loader);
        Class<?> player = Class.forName("net.minecraft.server.level.ServerPlayer", false, loader);
        Class<?> entity = Class.forName("net.minecraft.world.entity.Entity", false, loader);
        Class<?> level = Class.forName("net.minecraft.server.level.ServerLevel", false, loader);
        if ("afterPlayerChange".equals(name)) {
            return hooks.getMethod(name, player, level, level);
        }
        return hooks.getMethod(name, entity, entity, level, level);
    }

    private static void warn(Throwable failure) {
        if (!warned) {
            warned = true;
            System.out.println("[Puzzle] Fabric world change hook failed: " + failure);
        }
    }
}
