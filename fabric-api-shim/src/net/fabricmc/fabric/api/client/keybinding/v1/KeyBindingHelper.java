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
