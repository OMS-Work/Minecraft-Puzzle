/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Iterator;

/**
 * Keeps {@code Block.BLOCK_STATE_REGISTRY} in sync when blocks are created late (deferred replay,
 * cross-version bridges). A block state that is missing from that {@link net.minecraft.core.IdMapper}
 * cannot be encoded in {@code block_update}, which disconnects the player the moment they place it.
 */
public final class BlockStateIdsBridge {

    private static long lastRun;
    private static int added;
    private static ClassLoader loader;
    private static boolean logged;
    private static boolean errorLogged;

    private BlockStateIdsBridge() {
    }

    public static void updateLoader(ClassLoader classLoader) {
        loader = classLoader;
    }

    private static void log(int addedNow, int total) {
        if (logged && addedNow == 0) {
            return;
        }
        logged = true;
        System.out.println("[Puzzle] block state ids: +" + addedNow + " (total " + total + ")");
    }

    public static void ensureAll() {
        long now = System.nanoTime();
        if (now - lastRun < 1_000_000_000L) {
            return;
        }
        lastRun = now;
        try {
            ClassLoader loader = BlockStateIdsBridge.loader;
            if (loader == null) {
                loader = Thread.currentThread().getContextClassLoader();
            }
            Class<?> blockCls = Class.forName("net.minecraft.world.level.block.Block", false, loader);
            Field regField = blockCls.getDeclaredField("BLOCK_STATE_REGISTRY");
            regField.setAccessible(true);
            Object mapper = regField.get(null);
            if (mapper == null) {
                return;
            }
            Class<?> idMapper = Class.forName("net.minecraft.core.IdMapper", false, loader);
            Method add = idMapper.getDeclaredMethod("add", Object.class);
            add.setAccessible(true);
            Method getId = idMapper.getDeclaredMethod("getId", Object.class);
            getId.setAccessible(true);
            Class<?> bir = Class.forName("net.minecraft.core.registries.BuiltInRegistries", false, loader);
            Object blockRegistry = bir.getField("BLOCK").get(null);
            int missing = 0;
            if (blockRegistry instanceof Iterable<?> iterable) {
                Iterator<?> blocks = iterable.iterator();
                while (blocks.hasNext()) {
                    Object block = blocks.next();
                    if (block == null) {
                        continue;
                    }
                    Object definition = blockCls.getMethod("getStateDefinition").invoke(block);
                    Object states = definition.getClass().getMethod("getPossibleStates").invoke(definition);
                    if (!(states instanceof Collection<?> collection)) {
                        continue;
                    }
                    for (Object state : collection) {
                        int id = (int) getId.invoke(mapper, state);
                        if (id < 0) {
                            add.invoke(mapper, state);
                            missing++;
                        }
                    }
                }
            }
            if (missing > 0) {
                added += missing;
                System.out.println("[Puzzle] block state ids registered late: " + missing
                        + " (total " + added + ")");
            }
        } catch (Throwable failure) {
            if (!errorLogged) {
                errorLogged = true;
                System.out.println("[Puzzle] block state ids guard failed: " + failure);
            }
        }
    }
}
