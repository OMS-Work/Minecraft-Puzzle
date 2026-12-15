/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.api.client.keybinding.v1;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.impl.client.keybinding.KeyBindingRegistryImpl;
import net.minecraft.client.KeyMapping;

import java.lang.reflect.Field;
import java.util.Objects;

/** Minimal Fabric key-binding API backed by {@link KeyBindingRegistryImpl}. */
public final class KeyBindingHelper {

    private KeyBindingHelper() {
    }

    public static KeyMapping registerKeyBinding(KeyMapping binding) {
        Objects.requireNonNull(binding, "key binding cannot be null");
        return KeyBindingRegistryImpl.registerKeyBinding(binding);
    }

    public static InputConstants.Key getBoundKeyOf(KeyMapping binding) {
        Objects.requireNonNull(binding, "key binding cannot be null");
        try {
            Field key = KeyMapping.class.getDeclaredField("key");
            key.setAccessible(true);
            Object value = key.get(binding);
            if (value instanceof InputConstants.Key result) {
                return result;
            }
        } catch (Throwable ignored) {
        }
        return binding.getDefaultKey() != null ? binding.getDefaultKey() : InputConstants.UNKNOWN;
    }
}
