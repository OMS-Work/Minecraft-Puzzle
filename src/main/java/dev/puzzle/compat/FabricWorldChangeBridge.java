/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Runtime side of {@link FabricWorldChangeCompat}. Kept free of direct Fabric/NMS types because
 * the Fabric API shim classes are loaded child-first in the game class loader; the actual event
 * dispatch is done by {@code net.fabricmc.fabric.impl.entity.FabricEntityWorldChangeHooks}.
 */
public final class FabricWorldChangeBridge {

    private static final Map<Object, Object> ORIGINS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile boolean warned;
    private static volatile Method afterPlayer;
    private static volatile Method afterEntity;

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
            Object level = entity.getClass().getMethod("level").invoke(entity);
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