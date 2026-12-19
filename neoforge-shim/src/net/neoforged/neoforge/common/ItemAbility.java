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
package net.neoforged.neoforge.common;

/** Item ability token. */
public class ItemAbility {

    public static final com.mojang.serialization.Codec<ItemAbility> CODEC =
            com.mojang.serialization.Codec.STRING.xmap(ItemAbility::get, ItemAbility::name);

    private final String name;

    public ItemAbility(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    private static final java.util.Map<String, ItemAbility> BY_NAME = new java.util.concurrent.ConcurrentHashMap<>();

    public static ItemAbility get(String name) {
        return BY_NAME.computeIfAbsent(name, ItemAbility::new);
    }
}
