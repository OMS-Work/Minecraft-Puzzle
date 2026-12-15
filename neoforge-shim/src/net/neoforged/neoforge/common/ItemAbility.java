/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common;

/** Item ability token. */
public class ItemAbility {

    public static final com.mojang.serialization.Codec<ItemAbility> CODEC =
            com.mojang.serialization.Codec.STRING.xmap(ItemAbility::get, ItemAbility::name);

    private final String name;

    public ItemAbility(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    private static final java.util.Map<String, ItemAbility> BY_NAME = new java.util.concurrent.ConcurrentHashMap<>();

    public static ItemAbility get(String name) {
        return BY_NAME.computeIfAbsent(name, ItemAbility::new);
    }
}
