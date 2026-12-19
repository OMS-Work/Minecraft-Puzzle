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
