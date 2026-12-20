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
package net.minecraftforge.fml.config;

import net.minecraftforge.eventbus.api.Event;

/**
 * Forge config lifecycle event contract (mirrors {@code net.minecraftforge.fml.config.IConfigEvent}
 * from fmlcore-1.21.1-52.1.21.jar). Concrete events are {@code ModConfigEvent.Loading} /
 * {@code ModConfigEvent.Reloading}; the static factories exist for API parity.
 */
public interface IConfigEvent {

    ModConfig getConfig();

    static IConfigEvent loading(ModConfig config) {
        return new net.minecraftforge.fml.event.config.ModConfigEvent.Loading(config);
    }

    static IConfigEvent reloading(ModConfig config) {
        return new net.minecraftforge.fml.event.config.ModConfigEvent.Reloading(config);
    }

    static IConfigEvent unloading(ModConfig config) {
        return new net.minecraftforge.fml.event.config.ModConfigEvent.Reloading(config);
    }

    @SuppressWarnings("unchecked")
    default <T extends Event & IConfigEvent> T self() {
        return (T) this;
    }
}
