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
