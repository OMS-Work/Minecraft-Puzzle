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
