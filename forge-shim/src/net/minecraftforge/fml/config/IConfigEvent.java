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
