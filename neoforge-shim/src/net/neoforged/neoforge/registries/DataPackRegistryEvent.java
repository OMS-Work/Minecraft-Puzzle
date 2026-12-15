/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.registries;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Lets mods declare datapack registries (NeoForge's DataPackRegistryEvent). */
public abstract class DataPackRegistryEvent extends Event implements IModBusEvent {

    public static final class NewRegistry extends DataPackRegistryEvent {

        public record Entry<T>(ResourceKey<Registry<T>> key, Codec<T> codec, boolean synced) {
        }

        public static final List<Entry<?>> REGISTRATIONS = new CopyOnWriteArrayList<>();

        public <T> void dataPackRegistry(ResourceKey<Registry<T>> key, Codec<T> codec) {
            if (key != null && codec != null) {
                REGISTRATIONS.add(new Entry<>(key, codec, false));
            }
        }

        public <T> void dataPackRegistry(ResourceKey<Registry<T>> key, Codec<T> codec, Codec<T> networkCodec) {
            if (key != null && codec != null) {
                REGISTRATIONS.add(new Entry<>(key, codec, networkCodec != null));
            }
        }
    }
}
