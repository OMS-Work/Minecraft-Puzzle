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
package net.fabricmc.fabric.impl.client.keybinding;

import net.minecraft.client.KeyMapping;

import java.util.ArrayList;
import java.util.List;

/** Deferred key-binding registry: mods register during client init, before {@code Minecraft} exists, so bindings are collected and merged into the options array later. */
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
