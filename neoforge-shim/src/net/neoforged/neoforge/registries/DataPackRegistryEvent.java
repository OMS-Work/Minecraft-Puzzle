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
