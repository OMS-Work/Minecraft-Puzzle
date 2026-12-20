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
package net.fabricmc.fabric.api.event.registry;

import java.util.EnumSet;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

public interface RegistryAttributeHolder {

    Map<ResourceKey<?>, RegistryAttributeHolder> ATTRIBUTES = new ConcurrentHashMap<>();

    static RegistryAttributeHolder get(ResourceKey<?> key) {
        return ATTRIBUTES.computeIfAbsent(key, ignored -> new Holder());
    }

    static RegistryAttributeHolder get(Registry<?> registry) {
        return get(registry.key());
    }

    RegistryAttributeHolder addAttribute(RegistryAttribute attribute);

    boolean hasAttribute(RegistryAttribute attribute);

    final class Holder implements RegistryAttributeHolder {

        private final EnumSet<RegistryAttribute> attributes = EnumSet.noneOf(RegistryAttribute.class);

        @Override
        public RegistryAttributeHolder addAttribute(RegistryAttribute attribute) {
            attributes.add(attribute);
            return this;
        }

        @Override
        public boolean hasAttribute(RegistryAttribute attribute) {
            return attributes.contains(attribute);
        }
    }
}