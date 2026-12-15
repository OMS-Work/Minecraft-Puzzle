/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.impl.client.keybinding;

import net.minecraft.client.KeyMapping;

import java.util.ArrayList;
import java.util.List;

/**
 * Deferred key-binding registry: mods register during client init, before {@code Minecraft} exists,
 * so bindings are collected and merged into the options array later.
 */
public final class KeyBindingRegistryImpl {

    private static final List<KeyMapping> MODDED_KEY_BINDINGS = new ArrayList<>();

    private KeyBindingRegistryImpl() {
    }

    public static boolean addCategory(String category) {
        return true;
    }

    public static KeyMapping registerKeyBinding(KeyMapping binding) {
        if (binding != null) {
            MODDED_KEY_BINDINGS.add(binding);
        }
        return binding;
    }

    public static void process(net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent event) {
        for (KeyMapping binding : MODDED_KEY_BINDINGS) {
            event.register(binding);
        }
    }

    public static KeyMapping[] process(KeyMapping[] keys) {
        if (MODDED_KEY_BINDINGS.isEmpty()) {
            return keys;
        }
        List<KeyMapping> merged = new ArrayList<>(MODDED_KEY_BINDINGS.size() + keys.length);
        merged.addAll(MODDED_KEY_BINDINGS);
        merged.addAll(List.of(keys));
        return merged.toArray(new KeyMapping[0]);
    }
}
